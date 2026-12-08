package com.fluxplayer.app

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 全部可调项集中在这里，改完即写盘。 */
object AppSettings {

    private const val FILE = "sw"
    private var prefs: SharedPreferences? = null

    // 账号
    var server by mutableStateOf("")
    var user by mutableStateOf("")
    var pass by mutableStateOf("")
    var demo by mutableStateOf(false)

    // 用户界面
    var themeMode by mutableIntStateOf(0)      // 0 跟随系统 / 1 浅色 / 2 深色
    var accentIndex by mutableIntStateOf(0)
    var coverRadius by mutableIntStateOf(14)
    var gridColumns by mutableIntStateOf(2)
    var showMiniPlayer by mutableStateOf(true)
    var miniLyric by mutableStateOf(true)
    var carMode by mutableStateOf(false)
    var carAuto by mutableStateOf(true)
    var showSpectrum by mutableStateOf(false)

    // 歌词
    var lyricSize by mutableIntStateOf(17)
    var lyricCenter by mutableStateOf(false)
    var lyricOffsetMs by mutableIntStateOf(0)
    var showLyricPanel by mutableStateOf(true)
    var lyricColorIndex by mutableIntStateOf(0)
    var lyricWeight by mutableIntStateOf(400)
    var lyricBlur by mutableStateOf(true)
    var lyricStagger by mutableStateOf(false)
    var lyricLineSpacing by mutableFloatStateOf(1.6f)
    var lyricCurrentScale by mutableFloatStateOf(1.25f)
    var lyricKaraoke by mutableStateOf(true)

    // 播放记忆
    var autoResume by mutableStateOf(false)
    var resumeIds by mutableStateOf("")
    var resumeIndex by mutableIntStateOf(0)
    var resumePos by mutableLongStateOf(0L)
    var resumeQueue by mutableStateOf("")

    // 音质
    var bitrate by mutableIntStateOf(0)        // kbps，0 表示不转码
    var forceMp3 by mutableStateOf(false)

    // 播放
    var speed by mutableFloatStateOf(1f)
    var seekStep by mutableIntStateOf(10)
    var noisyPause by mutableStateOf(true)
    var focusResume by mutableStateOf(true)
    var fade by mutableStateOf(true)
    var gapless by mutableStateOf(true)
    var balance by mutableStateOf(false)
    var pauseAfterTrack by mutableStateOf(false)
    var mixWithOthers by mutableStateOf(false)
    var carLyric by mutableStateOf(false)     // 车载歌词：把当前歌词行写进媒体会话，HUD 才读得到
    var clusterPush by mutableStateOf(true)   // 仪表盘卡片：把歌名/歌手/封面/进度推给车机仪表
    var bootAuto by mutableStateOf(false)     // 开机自启：车机开机后自动打开界面
    var eqOn by mutableStateOf(false)
    var eqGains by mutableStateOf("")

    // 悬浮窗歌词（和播放页歌词设置完全分开）
    var ovOn by mutableStateOf(false)
    var ovSize by mutableIntStateOf(16)
    var ovAlpha by mutableIntStateOf(55)
    var ovW by mutableIntStateOf(300)      // 宽度 dp
    var ovX by mutableIntStateOf(50)       // 左右位置 %
    var ovColor by mutableIntStateOf(-1)   // 歌词颜色，-1 = 纯白
    var ovDrag by mutableStateOf(false)    // 临时可拖动，拖完自动关
    var ovY by mutableIntStateOf(-1)      // -1 表示用默认位置

    fun init(ctx: Context) {
        if (prefs != null) return
        val p = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = p
        server = p.getString("server", "").orEmpty()
        user = p.getString("user", "").orEmpty()
        pass = p.getString("pass", "").orEmpty()
        demo = p.getBoolean("demo", false)
        themeMode = p.getInt("ui.theme", 0)
        accentIndex = p.getInt("ui.accent", 0)
        coverRadius = p.getInt("ui.radius", 14)
        gridColumns = p.getInt("ui.columns", 2)
        showMiniPlayer = p.getBoolean("ui.mini", true)
        miniLyric = p.getBoolean("ui.minilyric", true)
        carMode = p.getBoolean("ui.car", false)
        carAuto = p.getBoolean("ui.car.auto", true)
        showSpectrum = p.getBoolean("ui.spectrum", false)
        lyricSize = p.getInt("ly.size", 17)
        lyricCenter = p.getBoolean("ly.center", false)
        lyricOffsetMs = p.getInt("ly.offset", 0)
        showLyricPanel = p.getBoolean("ly.panel", true)
        lyricColorIndex = p.getInt("ly.color", 0)
        lyricWeight = p.getInt("ly.weight", 400)
        lyricBlur = p.getBoolean("ly.blur", true)
        lyricStagger = p.getBoolean("ly.stagger", false)
        lyricLineSpacing = p.getFloat("ly.linespace", 1.6f)
        lyricCurrentScale = p.getFloat("ly.scale", 1.25f)
        lyricKaraoke = p.getBoolean("ly.karaoke", true)
        autoResume = p.getBoolean("pb.autoresume", false)
        resumeIds = p.getString("rs.ids", "").orEmpty()
        resumeIndex = p.getInt("rs.idx", 0)
        resumePos = p.getLong("rs.pos", 0L)
        resumeQueue = p.getString("rs.q", "").orEmpty()
        bitrate = p.getInt("au.bitrate", 0)
        forceMp3 = p.getBoolean("au.mp3", false)
        speed = p.getFloat("pb.speed", 1f)
        seekStep = p.getInt("pb.step", 10)
        noisyPause = p.getBoolean("pb.noisy", true)
        focusResume = p.getBoolean("pb.focus", true)
        fade = p.getBoolean("pb.fade", true)
        gapless = p.getBoolean("pb.gapless", true)
        balance = p.getBoolean("pb.balance", false)
        pauseAfterTrack = p.getBoolean("pb.pauseafter", false)
        mixWithOthers = p.getBoolean("pb.mix", false)
        carLyric = p.getBoolean("pb.carlyric", false)
        clusterPush = p.getBoolean("pb.cluster", true)
        bootAuto = p.getBoolean("ui.boot", false)
        eqOn = p.getBoolean("eq.on", false)
        eqGains = p.getString("eq.gains", "").orEmpty()
        ovOn = p.getBoolean("ov.on", false)
        ovSize = p.getInt("ov.size", 16)
        ovAlpha = p.getInt("ov.alpha", 55)
        ovW = p.getInt("ov.w", 300)
        ovX = p.getInt("ov.x", 50)
        ovColor = p.getInt("ov.color", -1)
        ovY = p.getInt("ov.y", -1)
    }

    fun persist() {
        prefs?.edit()
            ?.putString("server", server)
            ?.putString("user", user)
            ?.putString("pass", pass)
            ?.putBoolean("demo", demo)
            ?.putInt("ui.theme", themeMode)
            ?.putInt("ui.accent", accentIndex)
            ?.putInt("ui.radius", coverRadius)
            ?.putInt("ui.columns", gridColumns)
            ?.putBoolean("ui.mini", showMiniPlayer)
            ?.putBoolean("ui.minilyric", miniLyric)
            ?.putBoolean("ui.car", carMode)
            ?.putBoolean("ui.car.auto", carAuto)
            ?.putBoolean("ui.spectrum", showSpectrum)
            ?.putInt("ly.size", lyricSize)
            ?.putBoolean("ly.center", lyricCenter)
            ?.putInt("ly.offset", lyricOffsetMs)
            ?.putBoolean("ly.panel", showLyricPanel)
            ?.putInt("ly.color", lyricColorIndex)
            ?.putInt("ly.weight", lyricWeight)
            ?.putBoolean("ly.blur", lyricBlur)
            ?.putBoolean("ly.stagger", lyricStagger)
            ?.putFloat("ly.linespace", lyricLineSpacing)
            ?.putFloat("ly.scale", lyricCurrentScale)
            ?.putBoolean("ly.karaoke", lyricKaraoke)
            ?.putBoolean("pb.autoresume", autoResume)
            ?.putString("rs.ids", resumeIds)
            ?.putInt("rs.idx", resumeIndex)
            ?.putLong("rs.pos", resumePos)
            ?.putString("rs.q", resumeQueue)
            ?.putInt("au.bitrate", bitrate)
            ?.putBoolean("au.mp3", forceMp3)
            ?.putFloat("pb.speed", speed)
            ?.putInt("pb.step", seekStep)
            ?.putBoolean("pb.noisy", noisyPause)
            ?.putBoolean("pb.focus", focusResume)
            ?.putBoolean("pb.fade", fade)
            ?.putBoolean("pb.gapless", gapless)
            ?.putBoolean("pb.balance", balance)
            ?.putBoolean("pb.pauseafter", pauseAfterTrack)
            ?.putBoolean("pb.mix", mixWithOthers)
            ?.putBoolean("pb.carlyric", carLyric)
            ?.putBoolean("pb.cluster", clusterPush)
            ?.putBoolean("ui.boot", bootAuto)
            ?.putBoolean("eq.on", eqOn)
            ?.putString("eq.gains", eqGains)
            ?.putBoolean("ov.on", ovOn)
            ?.putInt("ov.size", ovSize)
            ?.putInt("ov.alpha", ovAlpha)
            ?.putInt("ov.w", ovW)
            ?.putInt("ov.x", ovX)
            ?.putInt("ov.color", ovColor)
            ?.putInt("ov.y", ovY)
            ?.apply()
    }

    fun bitrateText(): String = if (bitrate <= 0) "原始" else "${bitrate}k"

    /** 只写播放记忆，避免每次都全量落盘。 */
    fun saveResume(ids: List<String>, index: Int, pos: Long) {
        resumeIds = ids.joinToString("|")
        resumeIndex = index
        resumePos = pos
        prefs?.edit()
            ?.putString("rs.ids", resumeIds)
            ?.putInt("rs.idx", index)
            ?.putLong("rs.pos", pos)
            ?.apply()
    }

    /**
     * 连队列元数据一起落盘：恢复时不必依赖“全部歌曲”缓存或服务器回查，
     * 歌单哪怕有歌查不到详情也能一样接着原位置播。
     */
    fun saveResumeQueue(entries: List<QueueEntry>, index: Int, pos: Long) {
        val text = entries.joinToString("\n") { e ->
            listOf(
                Uri.encode(e.id),
                Uri.encode(e.title),
                Uri.encode(e.artist),
                Uri.encode(e.album),
                Uri.encode(e.artwork.orEmpty()),
            ).joinToString("|")
        }
        resumeQueue = text
        saveResume(entries.map { it.id }, index, pos)
        prefs?.edit()?.putString("rs.q", text)?.apply()
    }

    /** 读回上次队列（元数据齐全），没有就返回空。 */
    fun readResumeQueue(): List<QueueEntry> {
        if (resumeQueue.isBlank()) return emptyList()
        return resumeQueue.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 3) return@mapNotNull null
            val id = Uri.decode(parts[0])
            if (id.isBlank()) return@mapNotNull null
            QueueEntry(
                id = id,
                title = Uri.decode(parts[1]),
                artist = Uri.decode(parts[2]),
                durationMs = 0L,
                album = parts.getOrNull(3)?.let { Uri.decode(it) }.orEmpty(),
                artwork = parts.getOrNull(4)?.takeIf { it.isNotBlank() }?.let { Uri.decode(it) },
            )
        }
    }
}

/** 音质选项。 */
val BitrateOptions = listOf(0 to "原始", 320 to "320k", 192 to "192k", 128 to "128k")
val SpeedOptions = listOf(0.8f, 1.0f, 1.25f, 1.5f, 2.0f)
val SeekStepOptions = listOf(5, 10, 15, 30)

/** 当前是否用大屏/车机排版：由屏幕宽度自动判断，也可以手动强制打开。 */
object UiMode {
    var car by mutableStateOf(false)

    /** 屏幕够宽就以车机方式排版，换手机换车都不用再手调。 */
    fun shouldUseCar(cfg: android.content.res.Configuration): Boolean =
        AppSettings.carMode || (AppSettings.carAuto && cfg.smallestScreenWidthDp >= 600)
}
