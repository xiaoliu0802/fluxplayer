package com.fluxplayer.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * 搜索结果：歌曲、专辑、艺术家三组。
 */
data class SearchHit(
    val songs: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
) {
    val isEmpty: Boolean get() = songs.isEmpty() && albums.isEmpty() && artists.isEmpty()
}

/**
 * Subsonic / Navidrome 客户端。
 * 认证：用户名 + 口令摘要 + 一次性随机串，三个参数一起带在查询串里。
 */
class Subsonic(server: String, private val user: String, private val pass: String) {

    private val base: String = normalize(server)
    private val nonce = "sw" + System.currentTimeMillis().toString(16)
    private val token = md5(pass + nonce)

    init {
        if (base.isEmpty()) throw IOException("服务器地址无效")
    }

    suspend fun ping() {
        io { call("ping") }
    }

    suspend fun albums(limit: Int = 100, offset: Int = 0): List<Album> = io {
        val r = call(
            "getAlbumList2",
            "type" to "alphabeticalByName",
            "size" to limit.toString(),
            "offset" to offset.toString(),
        )
        val arr = r.optJSONObject("albumList2")?.optJSONArray("album") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toAlbum) }
    }

    suspend fun playlists(): List<Playlist> = io {
        val r = call("getPlaylists")
        val arr = r.optJSONObject("playlists")?.optJSONArray("playlist") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            Playlist(
                id = o.optString("id"),
                name = o.optString("name", "未命名歌单"),
                count = o.optInt("songCount"),
                coverId = o.optString("coverArt").takeIf { it.isNotEmpty() } ?: o.optString("id"),
            )
        }
    }

    suspend fun starred(): List<Album> = io {
        val r = call("getStarred2")
        val arr = r.optJSONObject("starred2")?.optJSONArray("album") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toAlbum) }
    }

    suspend fun starredSongs(): List<Track> = io {
        val r = call("getStarred2")
        val arr = r.optJSONObject("starred2")?.optJSONArray("song") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toTrack) }
    }

    suspend fun artists(): List<Artist> = io {
        val r = call("getArtists")
        val indexes = r.optJSONObject("artists")?.optJSONArray("index") ?: JSONArray()
        val out = ArrayList<Artist>()
        for (i in 0 until indexes.length()) {
            val arr = indexes.optJSONObject(i)?.optJSONArray("artist") ?: continue
            for (j in 0 until arr.length()) {
                val o = arr.optJSONObject(j) ?: continue
                val id = o.optString("id")
                out.add(
                    Artist(
                        id = id,
                        name = o.optString("name", "未命名"),
                        count = o.optInt("albumCount"),
                        coverId = o.optString("coverArt").takeIf { it.isNotEmpty() } ?: id,
                    )
                )
            }
        }
        out
    }

    suspend fun artistAlbums(id: String): List<Album> = io {
        val r = call("getArtist", "id" to id)
        val arr = r.optJSONObject("artist")?.optJSONArray("album") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toAlbum) }
    }

    suspend fun albumSongs(id: String): List<Track> = io {
        val r = call("getAlbum", "id" to id)
        val arr = r.optJSONObject("album")?.optJSONArray("song") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toTrack) }
    }

    /** Navidrome 原生接口是否还能用；一次失败就不再试，这次连接直接走按专辑的老路。 */
    @Volatile
    var nativeOk = true
        private set

    /** 原生接口要的是登录换来的 Bearer 令牌，不是 Subsonic 的 u/t/s；拿不到就退回老路。 */
    private val nativeAuth: String? by lazy {
        runCatching {
            val conn = URL(base + "/auth/login").openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(JSONObject().put("username", user).put("password", pass).toString().toByteArray()) }
            if (conn.responseCode >= 400) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body).optString("token").ifEmpty { null }
        }.getOrNull()
    }

    /**
     * 批量取歌（Navidrome 原生 /api/song）。
     * 一首一首按专辑要，600 张专辑就是 600 次请求；这个接口一次给 500 首，两次就能把曲库拿完。
     * 服务器不认（不是 Navidrome、密码是 API key）返回 null，调用方退回按专辑取。
     */
    suspend fun nativeSongs(offset: Int, size: Int): List<Track>? = io {
        if (!nativeOk) return@io null
        val bearer = nativeAuth
        if (bearer == null) {
            nativeOk = false
            return@io null
        }
        val url = base + "/api/song?_start=" + offset + "&_end=" + (offset + size) +
            "&_sort=title&_order=ASC"
        val body = try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 9000
            conn.readTimeout = 20000
            conn.setRequestProperty("x-nd-authorization", "Bearer $bearer")
            conn.setRequestProperty("x-nd-client-unique-id", "FluxPlayer")
            val code = conn.responseCode
            if (code >= 400) null else conn.inputStream.bufferedReader().use { it.readText() }
        } catch (t: Throwable) {
            null
        }
        if (body.isNullOrBlank()) {
            nativeOk = false
            return@io null
        }
        val arr = runCatching { JSONArray(body) }.getOrNull()
        if (arr == null) {
            nativeOk = false
            return@io null
        }
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            if (id.isEmpty()) return@mapNotNull null
            val albumId = o.optString("albumId").ifEmpty { null }
            Track(
                id = id,
                title = o.optString("title", "未命名"),
                artist = o.optString("artist"),
                album = o.optString("album"),
                duration = o.optDouble("duration", 0.0).toInt(),
                coverId = o.optString("coverArtId").ifEmpty { albumId ?: "" }.ifEmpty { null },
                albumId = albumId,
                suffix = o.optString("suffix").ifEmpty { "" },
            )
        }
    }

    suspend fun playlistSongs(id: String): List<Track> = io {
        val r = call("getPlaylist", "id" to id)
        val arr = r.optJSONObject("playlist")?.optJSONArray("entry") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toTrack) }
    }

    /** 按名字找专辑（用于“更多”菜单里点专辑跳转）。 */
    suspend fun findAlbum(name: String): Album? = io {
        val r = runCatching {
            call("search3", "query" to name, "songCount" to "0", "artistCount" to "0", "albumCount" to "20", "albumOffset" to "0")
        }.getOrNull() ?: return@io null
        val arr = r.optJSONObject("searchResult3")?.optJSONArray("album") ?: JSONArray()
        val list = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toAlbum) }
        list.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: list.firstOrNull { it.name.contains(name, ignoreCase = true) }
            ?: list.firstOrNull()
    }

    /** 按名字找艺术家（用于“更多”菜单里点艺术家跳转）。 */
    suspend fun findArtist(name: String): Artist? = io {
        val r = runCatching {
            call("search3", "query" to name, "songCount" to "0", "albumCount" to "0", "artistCount" to "20", "artistOffset" to "0")
        }.getOrNull() ?: return@io null
        val arr = r.optJSONObject("searchResult3")?.optJSONArray("artist") ?: JSONArray()
        val list = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            Artist(
                id = id,
                name = o.optString("name", name),
                count = o.optInt("albumCount"),
                coverId = o.optString("coverArt").takeIf { it.isNotEmpty() } ?: id,
            )
        }
        list.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: list.firstOrNull { it.name.contains(name, ignoreCase = true) }
            ?: list.firstOrNull()
    }

    /** 全量搜索：歌曲 + 专辑 + 艺术家。 */
    suspend fun search(q: String): SearchHit = io {
        val r = call(
            "search3",
            "query" to q,
            "songCount" to "40",
            "albumCount" to "20",
            "artistCount" to "20",
        )
        val res = r.optJSONObject("searchResult3")
        val songs = res?.optJSONArray("song")?.let { arr ->
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toTrack) }
        } ?: emptyList()
        val albums = res?.optJSONArray("album")?.let { arr ->
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toAlbum) }
        } ?: emptyList()
        val artists = res?.optJSONArray("artist")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id")
                Artist(
                    id = id,
                    name = o.optString("name", "未命名"),
                    count = o.optInt("albumCount"),
                    coverId = o.optString("coverArt").takeIf { it.isNotEmpty() } ?: id,
                )
            }
        } ?: emptyList()
        SearchHit(songs, albums, artists)
    }

    /** 服务器上的流派分类（带专辑数、歌曲数）。 */
    suspend fun genres(): List<Genre> = io {
        val arr = call("getGenres").optJSONObject("genres")?.optJSONArray("genre") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = o.optString("value").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Genre(
                name = name,
                songCount = o.optInt("songCount"),
                albumCount = o.optInt("albumCount"),
            )
        }
    }

    suspend fun star(id: String) = io {
        call("star", "id" to id)
        Unit
    }

    suspend fun unstar(id: String) = io {
        call("unstar", "id" to id)
        Unit
    }

    fun downloadUrl(id: String): String = build("download", "id" to id)

    suspend fun randomSongs(size: Int = 60): List<Track> = io {
        val arr = call("getRandomSongs", "size" to size.toString())
            .optJSONObject("randomSongs")?.optJSONArray("song") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toTrack) }
    }

    /** 按流派取歌：分页取全，避免列表和数量对不上。 */
    suspend fun songsByGenre(genre: String, size: Int = 5000): List<Track> = io {
        val page = 200
        val direct = ArrayList<Track>()
        var offset = 0
        while (direct.size < size) {
            val batch = runCatching {
                val arr = call("getSongsByGenre", "genre" to genre, "count" to page.toString(), "offset" to offset.toString())
                    .optJSONObject("songs")?.optJSONArray("song") ?: JSONArray()
                (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toTrack) }
            }.getOrDefault(emptyList())
            if (batch.isEmpty()) break
            direct.addAll(batch)
            offset += batch.size
            if (batch.size < page) break
        }
        if (direct.isNotEmpty()) return@io direct

        // 有的服务器（Navidrome 常见）不实现 getSongsByGenre，改按流派取专辑再展开
        val out = ArrayList<Track>()
        var albumOffset = 0
        while (out.size < size) {
            val albums = runCatching {
                val arr = call(
                    "getAlbumList2",
                    "type" to "byGenre",
                    "genre" to genre,
                    "size" to "100",
                    "offset" to albumOffset.toString(),
                ).optJSONObject("albumList2")?.optJSONArray("album") ?: JSONArray()
                (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::toAlbum) }
            }.getOrDefault(emptyList())
            if (albums.isEmpty()) break
            for (a in albums) {
                if (out.size >= size) break
                runCatching {
                    val arr = call("getAlbum", "id" to a.id).optJSONObject("album")?.optJSONArray("song") ?: JSONArray()
                    for (j in 0 until arr.length()) {
                        if (out.size >= size) break
                        arr.optJSONObject(j)?.let { out.add(toTrack(it)) }
                    }
                }
            }
            albumOffset += albums.size
            if (albums.size < 100) break
        }
        out
    }

    /** 单曲详情，用于恢复上次队列里不在“全部歌曲”缓存中的歌（比如歌单里的）。 */
    suspend fun song(id: String): Track? = io {
        val r = runCatching { call("getSong", "id" to id) }.getOrNull() ?: return@io null
        r.optJSONObject("song")?.let(::toTrack)
    }

    /** 先试 OpenSubsonic 的结构化歌词，再退回 getLyrics 的纯文本/LRC。 */
    suspend fun lyrics(id: String, artist: String, title: String, durationMs: Long = 0L): List<LyricLine> = io {
        val structured = runCatching {
            val r = call("getLyricsBySongId", "id" to id)
            val list = r.optJSONObject("lyricsList")?.optJSONArray("structuredLyrics")
            val groups = ArrayList<List<LyricLine>>()
            if (list != null) {
                for (g in 0 until list.length()) {
                    val lines = list.optJSONObject(g)?.optJSONArray("line")
                    if (lines == null || lines.length() == 0) continue
                    val parsed = (0 until lines.length()).mapNotNull { i ->
                        val o = lines.optJSONObject(i) ?: return@mapNotNull null
                        val text = cleanLyricText(o.optString("value").ifEmpty { o.optString("text") })
                        if (text.isEmpty() || isJunkLyricText(text)) return@mapNotNull null
                        LyricLine(o.optLong("start").coerceAtLeast(0L), text)
                    }
                    if (parsed.isNotEmpty()) groups.add(parsed)
                }
            }
            // 同一首歌可能同时有原文和翻译，优先选带时间轴、行数多的那一组
            groups.maxWithOrNull(
                compareBy({ g -> if (g.any { it.timeMs > 0L }) 1 else 0 }, { g -> g.size }),
            ) ?: emptyList()
        }.getOrDefault(emptyList())
        if (structured.isNotEmpty()) return@io distributeLyrics(structured, durationMs)

        val plain = runCatching {
            val tries = ArrayList<Array<Pair<String, String>>>()
            val a = artist.trim()
            val t = title.trim()
            if (a.isNotEmpty() && t.isNotEmpty()) tries.add(arrayOf("artist" to a, "title" to t))
            if (t.isNotEmpty()) tries.add(arrayOf("title" to t))
            var text = ""
            for (kv in tries) {
                text = call("getLyrics", *kv).optJSONObject("lyrics")?.optString("value").orEmpty()
                if (text.isNotBlank()) break
            }
            text
        }.getOrDefault("")
        if (plain.isBlank()) {
            emptyList()
        } else {
            parseLrc(plain, durationMs).ifEmpty {
                val cleaned = plain.lines().map { cleanLyricText(it) }.filter { it.isNotEmpty() && !isJunkLyricText(it) }
                distributeLyrics(cleaned.map { LyricLine(0L, it) }, durationMs)
            }
        }
    }

    suspend fun addToPlaylist(playlistId: String, songId: String) = io {
        call("updatePlaylist", "playlistId" to playlistId, "songIdToAdd" to songId)
        Unit
    }

    fun streamUrl(track: Track): String = streamUrl(track.id)

    fun streamUrl(id: String): String {
        val extra = ArrayList<Pair<String, String?>>()
        if (AppSettings.bitrate > 0) extra.add("maxBitRate" to AppSettings.bitrate.toString())
        if (AppSettings.forceMp3) extra.add("format" to "mp3")
        return build("stream", "id" to id, *extra.toTypedArray())
    }

    fun coverUrl(coverId: String?, size: Int = 480): String? =
        if (coverId.isNullOrEmpty()) null else build("getCoverArt", "id" to coverId, "size" to size.toString())

    // ---------------- 内部 ----------------

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun build(method: String, vararg kv: Pair<String, String?>): String {
        val sb = StringBuilder()
        sb.append(base).append("/rest/").append(method)
            .append("?u=").append(enc(user))
            .append("&t=").append(token)
            .append("&s=").append(nonce)
            .append("&v=1.16.1&c=FluxPlayer&f=json")
        kv.forEach { (k, v) -> if (v != null) sb.append('&').append(k).append('=').append(enc(v)) }
        return sb.toString()
    }

    private fun call(method: String, vararg kv: Pair<String, String?>): JSONObject {
        // 不调 disconnect()：一旦断开，下次请求又要重新做 TLS 握手，
        // 几百次请求就慢在这里。读完流后交给 HttpURLConnection 的连接池复用。
        val conn = URL(build(method, *kv)).openConnection() as HttpURLConnection
        conn.connectTimeout = 9000
        conn.readTimeout = 15000
        conn.setRequestProperty("User-Agent", "FluxPlayer/2.0")
        val code = conn.responseCode
        val stream = if (code >= 400) conn.errorStream else conn.inputStream
        val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
        val root = runCatching { JSONObject(body) }.getOrElse {
            throw IOException(
                when {
                    code == 401 || code == 403 -> "服务器拒绝了认证（HTTP $code），检查用户名和密码"
                    body.isBlank() -> "服务器没有返回数据（HTTP $code）"
                    else -> "服务器返回的不是 Subsonic 数据（HTTP $code），可能被反向代理或网关拦住了"
                },
            )
        }
        val r = root.optJSONObject("subsonic-response")
            ?: throw IOException("这个地址看起来不是 Subsonic 服务")
        if (r.optString("status") != "ok") {
            val err = r.optJSONObject("error")
            val msg = err?.optString("message")?.takeIf { it.isNotEmpty() } ?: "认证失败"
            val codeText = if (err != null) " (${err.optInt("code")})" else ""
            throw IOException(msg + codeText)
        }
        return r
    }

    private fun toAlbum(o: JSONObject): Album {
        val cover = o.optString("coverArt").takeIf { it.isNotEmpty() }
            ?: o.optString("id").takeIf { it.isNotEmpty() }
        return Album(
            id = o.optString("id"),
            name = o.optString("name", "未命名专辑"),
            artist = o.optString("artist").takeIf { it.isNotEmpty() }
                ?: o.optString("albumArtist"),
            count = o.optInt("songCount"),
            coverId = cover,
        )
    }

    private fun toTrack(o: JSONObject): Track {
        val cover = o.optString("coverArt").takeIf { it.isNotEmpty() }
        return Track(
            id = o.optString("id"),
            title = o.optString("title", "未命名"),
            artist = o.optString("artist"),
            album = o.optString("album"),
            duration = o.optInt("duration"),
            coverId = cover,
            albumId = o.optString("albumId").takeIf { it.isNotEmpty() },
            suffix = o.optString("suffix"),
        )
    }

    companion object {
        private fun enc(v: String): String = try {
            URLEncoder.encode(v, "UTF-8")
        } catch (e: Exception) {
            v
        }

        private fun normalize(server: String): String {
            var b = server.trim()
            if (b.isEmpty()) return ""
            if (!b.startsWith("http://") && !b.startsWith("https://")) b = "http://$b"
            while (b.endsWith("/")) b = b.dropLast(1)
            if (b.endsWith("/rest")) b = b.dropLast(5)
            return b
        }

        fun md5(s: String): String {
            val md = MessageDigest.getInstance("MD5")
            val bytes = md.digest(s.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(bytes.size * 2)
            bytes.forEach { b ->
                val v = b.toInt() and 0xFF
                if (v < 16) sb.append('0')
                sb.append(Integer.toHexString(v))
            }
            return sb.toString()
        }
    }
}
