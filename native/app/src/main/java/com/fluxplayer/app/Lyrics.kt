package com.fluxplayer.app

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

data class LyricLine(val timeMs: Long, val text: String)

private val TimeTag = Regex("\\[(\\d{1,2}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
private val MetaTag = Regex("\\[(ti|ar|al|by|offset|re|ve|length|tr|la|#\\w+):[^]]*]", RegexOption.IGNORE_CASE)
private val OffsetTag = Regex("\\[offset:(-?\\d+)]", RegexOption.IGNORE_CASE)
private val WordTag = Regex("<\\d{1,2}:\\d{1,2}(?:[.:]\\d{1,3})?>|<\\d{1,2}:\\d{1,2}:\\d{1,3}>|<\\d+,(-?\\d+)>")
private val JunkTag = Regex("\\[(awlrc|kugou|qqmusic|kgmusic|yylyric)[^]]*]", RegexOption.IGNORE_CASE)

/** 内嵌歌词常见的垃圾块，比如 [awlrc:lrc:BASE64...]、整段 base64、加密头。 */
fun isJunkLyricText(raw: String): Boolean {
    val t = raw.trim()
    if (t.isEmpty()) return true
    if (t.contains("awlrc", true)) return true
    // 只有整行都是 ASCII 码字符时，才可能是一段 base64/十六进制串
    if (t.length >= 40 && t.all { it.code < 128 && !it.isWhitespace() }) {
        val code = t.count { it.isLetterOrDigit() || it == '+' || it == '/' || it == '=' }
        if (code >= t.length * 0.9) return true
    }
    return false
}

/** 去掉增强歌词的逐字标签，保留可显示文本。 */
fun cleanLyricText(raw: String): String =
    WordTag.replace(JunkTag.replace(MetaTag.replace(raw, ""), ""), "").trim()

/** 结构化歌词里整段都是 0 时间戳时，按总时长均摊；拿不到时长就按 3 秒一行排。 */
fun distributeLyrics(lines: List<LyricLine>, durationMs: Long): List<LyricLine> {
    if (lines.size < 3 || lines.any { it.timeMs > 0L }) return lines
    if (durationMs < 3000) {
        return lines.mapIndexed { i, l -> LyricLine(i * 3000L, l.text) }
    }
    val span = durationMs - 1500L
    return lines.mapIndexed { i, l ->
        LyricLine(span * i / (lines.size - 1), l.text)
    }
}

/** 解析 LRC，兼容 [mm:ss]、[mm:ss.x]、[mm:ss.xx]、[mm:ss.xxx] 与 [offset:]。 */
fun parseLrc(raw: String, durationMs: Long = 0L): List<LyricLine> {
    val out = ArrayList<LyricLine>()
    val plain = ArrayList<String>()
    var offset = 0L

    raw.lineSequence().forEach { rawLine ->
        var line = rawLine
        OffsetTag.find(line)?.let { offset = it.groupValues[1].toLongOrNull() ?: 0L }
        line = MetaTag.replace(line, "")
        line = JunkTag.replace(line, "")
        line = WordTag.replace(line, "")
        val matches = TimeTag.findAll(line).toList()
        if (matches.isEmpty()) {
            val t = line.trim()
            if (t.isNotEmpty() && !isJunkLyricText(t)) plain.add(t)
            return@forEach
        }
        val text = cleanLyricText(TimeTag.replace(line, ""))
        if (text.isEmpty() || isJunkLyricText(text)) return@forEach
        matches.forEach { m ->
            val min = m.groupValues[1].toLongOrNull() ?: 0L
            val sec = m.groupValues[2].toLongOrNull() ?: 0L
            val frac = m.groupValues[3]
            val fracMs = when (frac.length) {
                0 -> 0L
                1 -> (frac.toLongOrNull() ?: 0L) * 100L
                2 -> (frac.toLongOrNull() ?: 0L) * 10L
                else -> frac.take(3).toLongOrNull() ?: 0L
            }
            val at = min * 60_000L + sec * 1_000L + fracMs - offset
            out.add(LyricLine(at.coerceAtLeast(0L), text))
        }
    }

    val timed = out.distinctBy { it.timeMs }.sortedBy { it.timeMs }
    if (timed.isNotEmpty()) return timed
    return distributeLyrics(plain.map { LyricLine(0L, it) }, durationMs)
}

object LyricBook {

    private val cache = HashMap<String, List<LyricLine>>()

    suspend fun load(
        api: Subsonic?,
        id: String,
        artist: String,
        title: String,
        durationMs: Long = 0L,
    ): List<LyricLine> {
        if (id.isEmpty() || id.startsWith("demo")) return emptyList()
        cache[id]?.let { return it }
        val server = runCatching { api?.lyrics(id, artist, title, durationMs) }.getOrNull().orEmpty()
        val synced = server.size >= 2 && server.any { it.timeMs > 0L }
        val lines = if (synced) {
            server
        } else {
            // 服务器只有无时间轴的歌词时，用在线歌词库补一份带时间轴的
            val online = Lrclib.fetch(artist, title, durationMs)
            if (online.isNotEmpty()) online else server
        }
        if (lines.isNotEmpty()) cache[id] = lines
        return lines
    }

    fun clear() = cache.clear()
}

/** 歌词兜底源：lrclib.net，公开、免密钥，按歌手+歌名+时长匹配带时间轴的 LRC。 */
object Lrclib {

    private const val UA = "FluxPlayer/1.6.7 (https://github.com/xiaoliu0802/fluxplayer)"

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    suspend fun fetch(artist: String, title: String, durationMs: Long): List<LyricLine> =
        withContext(Dispatchers.IO) {
            val a = artist.trim()
            val t = title.trim()
            if (t.isEmpty()) return@withContext emptyList()
            runCatching {
                val url = buildString {
                    append("https://lrclib.net/api/search?track_name=").append(enc(t))
                    if (a.isNotEmpty()) append("&artist_name=").append(enc(a))
                }
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 6000
                conn.readTimeout = 9000
                conn.setRequestProperty("User-Agent", UA)
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(body)
                var bestScore = Long.MAX_VALUE
                var best: String? = null
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val syncedText = o.optString("syncedLyrics")
                    if (syncedText.isBlank()) continue
                    val d = o.optLong("duration")
                    val score = if (durationMs > 0 && d > 0) kotlin.math.abs(d * 1000L - durationMs) else 0L
                    if (score < bestScore) {
                        bestScore = score
                        best = syncedText
                    }
                }
                val text = best ?: return@runCatching emptyList<LyricLine>()
                // 时长差超过 20 秒就认为不是同一首，宁可不用
                if (durationMs > 0 && bestScore > 20_000L) return@runCatching emptyList<LyricLine>()
                parseLrc(text, durationMs)
            }.getOrDefault(emptyList())
        }
}
