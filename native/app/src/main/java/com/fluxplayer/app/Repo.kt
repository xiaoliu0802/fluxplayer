package com.fluxplayer.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** 全局曲库状态（内存缓存，不做离线存储）。 */
object Repo {

    var api: Subsonic? = null
    var demo by mutableStateOf(false)
    var loading by mutableStateOf(false)
    var loaded by mutableStateOf(false)

    val albums = mutableStateListOf<Album>()
    val playlists = mutableStateListOf<Playlist>()
    val starred = mutableStateListOf<Album>()
    val starredSongs = mutableStateListOf<Track>()
    val artists = mutableStateListOf<Artist>()

    /** 全部歌曲：先把专辑列表分页拉完，再按专辑逐批取歌，保证不是“随机一百首”。 */
    val songs = mutableStateListOf<Track>()
    var songsTotal by mutableIntStateOf(0)
    var songsDone by mutableStateOf(false)
    var songsLoading by mutableStateOf(false)
    var songsExpected by mutableIntStateOf(0)
    var songsFailed by mutableIntStateOf(0)
    private var songsCursor = 0

    private val songCache = HashMap<String, List<Track>>()
    private val artistCache = HashMap<String, List<Album>>()

    private var albumOffset = 0
    private var albumsDone = false
    private var loadingMore = false

    /** 专辑分页是否已经拉到底（曲库索引命中后仍需要把专辑列表补全）。 */
    val albumsComplete: Boolean get() = albumsDone

    /** 曲库索引落盘用的文件，由 App 启动时注入。 */
    private var cacheFile: File? = null

    fun attachCache(f: File) {
        cacheFile = f
    }

    /** 读本地曲库索引：第二次起进 App 直接就有完整列表，不用再扫一遍服务器。 */
    fun loadCache() {
        val f = cacheFile ?: return
        if (!f.isFile) return
        runCatching {
            val body = f.readText()
            if (body.isBlank()) return
            val root = runCatching { JSONObject(body) }.getOrNull()
            val arr = root?.optJSONArray("songs") ?: runCatching { JSONArray(body) }.getOrNull() ?: return
            if (arr.length() == 0) return
            val done = root?.optBoolean("done", false) ?: false
            val out = ArrayList<Track>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                if (id.isEmpty()) continue
                out.add(
                    Track(
                        id = id,
                        title = o.optString("t"),
                        artist = o.optString("ar"),
                        album = o.optString("al"),
                        duration = o.optInt("du"),
                        coverId = o.optString("c").ifEmpty { null },
                        albumId = o.optString("ai").ifEmpty { null },
                        suffix = o.optString("sf"),
                    )
                )
            }
            if (out.isEmpty()) return
            songs.clear()
            songs.addAll(out)
            songsDone = done
            songsLoading = false
            songsFailed = 0
        }
    }

    /** 把已读到的曲库索引写盘，下次启动直接拿来用。 */
    fun saveCache() {
        val f = cacheFile ?: return
        if (songs.isEmpty()) return
        runCatching {
            val arr = JSONArray()
            songs.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("t", s.title)
                        put("ar", s.artist)
                        put("al", s.album)
                        put("du", s.duration)
                        put("c", s.coverId ?: "")
                        put("ai", s.albumId ?: "")
                        put("sf", s.suffix)
                    }
                )
            }
            val root = JSONObject().apply {
                put("done", songsDone)
                put("songs", arr)
            }
            val tmp = File(f.parentFile, f.name + ".tmp")
            tmp.writeText(root.toString())
            if (f.exists()) f.delete()
            tmp.renameTo(f)
        }
    }

    fun reset() {
        albums.clear()
        playlists.clear()
        starred.clear()
        starredSongs.clear()
        artists.clear()
        songCache.clear()
        artistCache.clear()
        genreCache.clear()
        songs.clear()
        songsTotal = 0
        songsExpected = 0
        songsFailed = 0
        songsDone = false
        songsLoading = false
        songsCursor = 0
        albumOffset = 0
        albumsDone = false
        loadingMore = false
        loaded = false
        loading = false
        runCatching { cacheFile?.delete() }
    }

    /** 一次拉一批专辑里的歌，边拉边显示，不阻塞首页其它 tab。 */
    /** 批量接口拿全曲库：Navidrome 一次给几百首，两三次请求就完事；服务器不认则返回 false。 */
    private suspend fun bulkLoad(client: Subsonic): Boolean {
        val all = ArrayList<Track>()
        var offset = 0
        while (true) {
            val batch = client.nativeSongs(offset, 500) ?: return false
            if (batch.isEmpty()) break
            all.addAll(batch)
            offset += batch.size
            if (batch.size < 500) break
            if (all.size >= 30_000) break
        }
        if (all.isEmpty()) return false
        songs.clear()
        songs.addAll(all)
        songsDone = true
        songsFailed = 0
        songsExpected = all.size
        songsTotal = if (albums.isEmpty()) all.size else albums.size
        songsCursor = 0
        saveCache()
        return true
    }

    suspend fun loadAllSongs() {
        val client = api ?: return
        if (demo || songsLoading) return
        if (songsDone) {
            // 本地索引已经完整：歌曲不用再要，但专辑分页得拉全，否则重进 App 只有首屏 200 张
            var misses = 0
            while (!albumsDone) {
                delay(60)
                if (loadMoreAlbums()) {
                    misses = 0
                } else if (++misses >= 4) {
                    break
                }
            }
            songsTotal = albums.size
            if (songsExpected == 0) songsExpected = albums.sumOf { it.count }
            return
        }
        songsLoading = true
        try {
            if (albums.isEmpty()) load()
            // 优先批量接口：一次几百首，界面马上就有完整列表
            val bulkOk = bulkLoad(client)
            if (!bulkOk) {
                // 老路：先把专辑分页全部拉完，否则只会拿到前 100 张专辑的歌
                // 网络抖一下不能当成“拉完了”，否则曲库会永远停在两百首
                var misses = 0
                while (!albumsDone) {
                    delay(60)
                    if (loadMoreAlbums()) {
                        misses = 0
                    } else if (++misses >= 4) {
                        break
                    }
                }
                val list = albums.toList()
                songsTotal = list.size
                songsExpected = list.sumOf { it.count }
                // 本地索引里已有的先留着，重扫只补缺的，避免重复行
                val seen = songs.mapTo(HashSet()) { it.id }
                var cursor = songsCursor
                while (cursor < list.size) {
                    val batch = list.subList(cursor, minOf(cursor + BATCH, list.size))
                    val fetched = coroutineScope {
                        batch.map { al ->
                            async(Dispatchers.IO) {
                                var got = runCatching { client.albumSongs(al.id) }.getOrDefault(emptyList())
                                // 少给了就再要，Navidrome 偶尔会漏行、偶发超时
                                var tries = 0
                                while (al.count > 0 && got.size < al.count && tries < 2) {
                                    tries++
                                    delay(if (tries == 1) 150L else 400L)
                                    val again = runCatching { client.albumSongs(al.id) }.getOrDefault(emptyList())
                                    if (again.size > got.size) got = again
                                }
                                got
                            }
                        }.awaitAll()
                    }
                    fetched.forEach { got -> got.forEach { if (seen.add(it.id)) songs.add(it) } }
                    for (i in batch.indices) {
                        val expect = batch[i].count
                        if (expect > 0 && fetched[i].size < expect) songsFailed++
                    }
                    cursor += batch.size
                    songsCursor = cursor
                    saveCache()
                }
                // 专辑没拉全就别标记读完，下次进来接着拉
                songsDone = albumsDone
            }
            // 歌有了，专辑列表在后台继续补全（专辑 tab 才完整）
            var misses = 0
            while (!albumsDone) {
                delay(60)
                if (loadMoreAlbums()) {
                    misses = 0
                } else if (++misses >= 4) {
                    break
                }
            }
            songsTotal = albums.size
            if (songsExpected == 0) songsExpected = albums.sumOf { it.count }
            // 专辑补全了就说明“按专辑取歌”也走完了，标记读完，下次不用重扫
            if (albumsDone && songs.isNotEmpty()) songsDone = true
            saveCache()
        } catch (c: CancellationException) {
            // 切走 tab 会取消协程，这里不能把“读完”钉死，回来还要接着拉
            throw c
        } catch (e: Exception) {
            // 网络断了不标记完成，下次进入还会从游标继续
        } finally {
            songsLoading = false
        }
    }

    /** 清掉重扫，给“有专辑没读全”兜底。 */
    fun retrySongs() {
        if (demo) return
        songs.clear()
        songsFailed = 0
        songsDone = false
        songsCursor = 0
        songsLoading = false
    }

    suspend fun load() {
        val client = api ?: return
        if (loading) return
        loading = true
        try {
            val a = client.albums(PAGE)
            val p = client.playlists()
            val s = client.starred()
            val ss = runCatching { client.starredSongs() }.getOrDefault(emptyList())
            val ar = runCatching { client.artists() }.getOrDefault(emptyList())
            albums.clear()
            albums.addAll(a)
            albumOffset = a.size
            albumsDone = a.size < PAGE
            songsTotal = albums.size
            playlists.clear()
            playlists.addAll(p)
            starred.clear()
            starred.addAll(s)
            starredSongs.clear()
            starredSongs.addAll(ss)
            artists.clear()
            artists.addAll(ar)
            loaded = true
        } finally {
            loading = false
        }
    }

    /** 滚到底自动续页，一次 200 张专辑；失败返回 false，交给调用方重试。 */
    suspend fun loadMoreAlbums(): Boolean {
        val client = api ?: return false
        if (loadingMore || albumsDone || demo) return false
        loadingMore = true
        try {
            var tries = 0
            while (tries < 3) {
                tries++
                val more = runCatching { client.albums(PAGE, albumOffset) }.getOrNull()
                if (more == null) {
                    delay(500L * tries)
                    continue
                }
                if (more.isNotEmpty()) {
                    albums.addAll(more)
                    albumOffset += more.size
                    songsTotal = albums.size
                }
                if (more.size < PAGE) albumsDone = true
                return true
            }
            return false
        } finally {
            loadingMore = false
        }
    }

    private const val PAGE = 200
    private const val BATCH = 20

    fun cachedSongs(playlist: Boolean, id: String): List<Track>? = songCache[key(playlist, id)]

    suspend fun songs(playlist: Boolean, id: String): List<Track> {
        val k = key(playlist, id)
        songCache[k]?.let { return it }
        val client = api ?: return emptyList()
        val list = if (playlist) client.playlistSongs(id) else client.albumSongs(id)
        songCache[k] = list
        return list
    }

    fun cachedArtistAlbums(id: String): List<Album>? = artistCache[id]

    suspend fun artistAlbums(id: String): List<Album> {
        artistCache[id]?.let { return it }
        val client = api ?: return emptyList()
        val list = runCatching { client.artistAlbums(id) }.getOrDefault(emptyList())
        artistCache[id] = list
        return list
    }

    fun streamUrl(track: Track): String? = api?.streamUrl(track)

    /** 名字 → 专辑：先查已加载的专辑列表，查不到再走服务器搜索。 */
    suspend fun findAlbum(name: String): Album? {
        albums.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it }
        return runCatching { api?.findAlbum(name) }.getOrNull()
    }

    /** 名字 → 艺术家：同上。 */
    suspend fun findArtist(name: String): Artist? {
        artists.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it }
        return runCatching { api?.findArtist(name) }.getOrNull()
    }

    fun streamUrlById(id: String): String? = api?.streamUrl(id)

    /** 全量搜索：服务器不支持 search3 时返回空结果，不抛异常。 */
    suspend fun search(q: String): SearchHit {
        val a = api ?: return SearchHit()
        return runCatching { a.search(q) }.getOrDefault(SearchHit())
    }

    suspend fun genreList(): List<Genre> {
        val a = api ?: return emptyList()
        return runCatching { a.genres() }.getOrDefault(emptyList())
    }

    /** 收藏状态在本地立刻翻转，避免 UI 等一圈网络。 */
    suspend fun toggleStar(track: Track): Boolean {
        val a = api ?: return false
        val on = starredSongs.any { it.id == track.id }
        if (on) a.unstar(track.id) else a.star(track.id)
        starredSongs.removeAll { it.id == track.id }
        if (!on) starredSongs.add(track)
        return !on
    }

    fun downloadUrl(track: Track): String? = api?.downloadUrl(track.id)

    suspend fun randomSongs(size: Int = 60): List<Track> {
        val a = api ?: return emptyList()
        return runCatching { a.randomSongs(size) }.getOrDefault(emptyList())
    }

    suspend fun songsByGenre(genre: String): List<Track> {
        val a = api ?: return emptyList()
        return runCatching { a.songsByGenre(genre) }
            .getOrDefault(emptyList())
            .ifEmpty { runCatching { a.search(genre) }.getOrNull()?.songs.orEmpty() }
    }

    /** 流派歌单缓存：列表页和详情页用同一份，数量才不会前后不一致。 */
    private val genreCache = HashMap<String, List<Track>>()

    suspend fun genreSongs(genre: String): List<Track> {
        genreCache[genre]?.let { return it }
        val list = songsByGenre(genre)
        if (list.isNotEmpty()) genreCache[genre] = list
        return list
    }

    fun cachedGenreSongs(genre: String): List<Track>? = genreCache[genre]

    fun coverUrl(coverId: String?): String? = api?.coverUrl(coverId, 480)

    private fun key(playlist: Boolean, id: String) = (if (playlist) "p:" else "a:") + id

    // ---------------- 演示数据 ----------------

    fun fillDemo() {
        reset()
        api = null
        demo = true
        loaded = true
        val names = listOf("夜航", "墨", "黄昏以后", "潮汐线", "黑点", "雾中来信")
        val artistNames = listOf("北岸乐队", "林砚", "黄昏以后", "潮汐线", "黑点乐队", "雾中来信")
        val covers = intArrayOf(
            R.drawable.cover1, R.drawable.cover2, R.drawable.cover3,
            R.drawable.cover4, R.drawable.cover5, R.drawable.cover6,
        )
        for (i in 0 until 6) {
            albums.add(
                Album(
                    id = "demo-a$i",
                    name = names[i],
                    artist = artistNames[i],
                    count = 10 + i,
                    coverId = null,
                    demoRes = covers[i],
                )
            )
        }
        val plNames = listOf("深夜循环", "通勤 30 分钟", "最近常听")
        val plCovers = intArrayOf(covers[1], covers[2], covers[5])
        val plCounts = intArrayOf(18, 12, 9)
        for (i in 0 until 3) {
            playlists.add(
                Playlist(
                    id = "demo-p$i",
                    name = plNames[i],
                    count = plCounts[i],
                    coverId = null,
                    demoRes = plCovers[i],
                )
            )
        }
        for (i in 0 until 6) {
            artists.add(
                Artist(
                    id = "demo-ar$i",
                    name = artistNames[i],
                    count = 1 + i % 3,
                    coverId = null,
                    demoRes = covers[i],
                )
            )
        }
        starred.add(albums[0])
        starred.add(albums[3])
        songs.clear()
        for (i in 0 until 3) songs.addAll(demoSongs(names[i], artistNames[i], covers[i]))
        starredSongs.clear()
        starredSongs.addAll(songs.take(8))
        songsDone = true
        songsExpected = songs.size
        songsFailed = 0
        songsTotal = albums.size
    }

    fun demoSongs(title: String, artist: String, demoRes: Int?): List<Track> {
        val tracks = listOf("Intro", "城市边缘", "旧磁带", "午夜电台", "回声", "Outro")
        val durs = intArrayOf(186, 241, 205, 268, 233, 178)
        return tracks.mapIndexed { i, t ->
            Track(
                id = "demo-$i",
                title = t,
                artist = artist.ifEmpty { "演示数据" },
                album = title,
                duration = durs[i],
                coverId = null,
                albumId = null,
                demoRes = demoRes,
            )
        }
    }
}

