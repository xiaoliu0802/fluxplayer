package com.fluxplayer.app

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Media3 播放服务：ExoPlayer + MediaSession，通知栏与锁屏控制由 Media3 接管。 */
class PlaybackService : MediaSessionService() {

    companion object {
        const val ACTION_RELOAD = "com.fluxplayer.app.RELOAD_SETTINGS"
    }

    private var session: MediaSession? = null
    private var playerRef: ExoPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var fadeJob: Job? = null
    private var fadingOut = false

    // 车载歌词：媒体会话里那一格文字位（title）被当前歌词行占用，HUD 才读得到
    private var lyricLines: List<LyricLine> = emptyList()
    private var lyricFor: String? = null
    private var lyricJob: Job? = null
    private var baseMeta: MediaMetadata? = null
    private var appliedLine: String? = null
    private var songKey: String? = null
    // 改写前那一份原始元数据（封面、专辑都靠它），换歌回来时才能找回正确的
    private val metaCache = HashMap<String, MediaMetadata>()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            applySettings()
        }
    }

    private val fadeListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val p = playerRef ?: return
            if (isPlaying) {
                if (AppSettings.fade && p.volume < 1f) fadeTo(1f, 500)
            } else {
                p.volume = 1f
                fadingOut = false
            }
            castState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // 自己改写歌词元数据也会走这里：只有同一首歌、同一个 id 才是自改，其余都当换歌
            val marked = mediaItem?.mediaMetadata?.extras?.getBoolean("flux.lyric") == true
            if (marked && mediaItem?.mediaId == songKey) {
                castState()
                return
            }
            fadingOut = false
            val p = playerRef ?: return
            if (!marked) {
                if (AppSettings.fade) {
                    p.volume = 0f
                    fadeTo(1f, 700)
                } else {
                    p.volume = 1f
                }
            }
            // 换歌（包括切回之前播过、文字位已被改过的歌）都要重新认一首歌词
            songKey = null
            baseMeta = null
            appliedLine = null
            lyricLines = emptyList()
            lyricFor = null
            ensureSong(p)
            castState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                playerRef?.volume = 1f
                fadingOut = false
            }
            // 音频会话到这时才有，音量平衡/均衡器在这里补挂
            val p = playerRef ?: return
            if (playbackState == Player.STATE_READY) {
                Eq.attach(p.audioSessionId)
                if (AppSettings.carLyric) ensureSong(p)
            }
            if (AppSettings.balance) VolumeBalance.apply(p, true)
            castState()
        }
    }

    override fun onCreate() {
        super.onCreate()
        AppSettings.init(applicationContext)
        ClusterBridge.attach(applicationContext)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                20_000,   // 最短缓冲
                90_000,   // 最长缓冲
                800,      // 够播就立刻出声（默认 2s，网络歌等太久）
                2_000,    // 掉线后回填门槛
            )
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                !AppSettings.mixWithOthers,
            )
            .setLoadControl(loadControl)
            .setSeekParameters(SeekParameters.CLOSEST_SYNC)
            .setHandleAudioBecomingNoisy(AppSettings.noisyPause)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(AppSettings.seekStep * 1000L)
            .setSeekForwardIncrementMs(AppSettings.seekStep * 1000L)
            .build()

        playerRef = player
        player.addListener(fadeListener)
        player.skipSilenceEnabled = AppSettings.gapless
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(open)
            .build()

        val filter = IntentFilter(ACTION_RELOAD)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }

        applySettings()
        startFadeWatch()
    }

    /** 车机多媒体面板：有些车机不读 MediaSession，只听老式 com.android.music.* 广播，这里一并播出去。 */
    private fun castState() {
        val p = playerRef ?: return
        val md = p.currentMediaItem?.mediaMetadata ?: return
        val dur = if (p.duration > 0) p.duration else -1L
        val extras = android.os.Bundle().apply {
            putString("track", md.title?.toString())
            putString("artist", md.artist?.toString())
            putString("album", md.albumTitle?.toString())
            putLong("duration", dur)
            putLong("position", p.currentPosition)
            putBoolean("playing", p.isPlaying)
        }
        for (action in arrayOf("com.android.music.metachanged", "com.android.music.playstatechanged")) {
            runCatching { sendBroadcast(Intent(action).putExtras(extras)) }
        }
    }

    // ---- 车载歌词 ----

    /** 换歌后把这一首的歌词取回（服务自己取，界面关掉也能继续推）。 */
    private fun loadLyrics(base: MediaMetadata) {
        val p = playerRef ?: return
        val item = p.currentMediaItem ?: return
        val id = item.mediaId
        lyricJob?.cancel()
        lyricLines = emptyList()
        lyricFor = id
        appliedLine = null
        if (!AppSettings.carLyric) return
        val artist = base.artist?.toString().orEmpty()
        val title = base.title?.toString().orEmpty()
        val dur = if (p.duration > 0) p.duration else 0L
        lyricJob = scope.launch {
            val lines = runCatching { LyricBook.load(Repo.api, id, artist, title, dur) }.getOrNull().orEmpty()
            if (lyricFor == id) lyricLines = lines
        }
    }

    /** 当前这首的原始元数据：没被改过就直接用并记住；被改过的从缓存或 extras 里拼回来。 */
    private fun originalMeta(item: MediaItem): MediaMetadata {
        val md = item.mediaMetadata
        if (md.extras?.getBoolean("flux.lyric") != true) {
            if (metaCache.size > 300) metaCache.clear()
            metaCache[item.mediaId] = md
            return md
        }
        metaCache[item.mediaId]?.let { return it }
        return md.buildUpon()
            .setTitle(md.extras?.getString("flux.baseTitle"))
            .setArtist(md.extras?.getString("flux.baseArtist"))
            .setAlbumTitle(md.extras?.getString("flux.baseAlbum"))
            .setArtworkUri(md.extras?.getString("flux.baseArt")?.let { android.net.Uri.parse(it) })
            .build()
    }

    /** 打完一拍先确认状态跟的是现在这首，不然会拿着上一首的封面和歌词去写。 */
    private fun ensureSong(p: ExoPlayer) {
        val item = p.currentMediaItem ?: return
        val key = item.mediaId
        if (key == songKey) return
        songKey = key
        val base = originalMeta(item)
        baseMeta = base
        appliedLine = null
        loadLyrics(base)
    }

    /** 250ms 一拍，当前行变了就把文字位换掉。 */
    private fun tickLyric(p: ExoPlayer) {
        ensureSong(p)
        if (!AppSettings.carLyric) {
            restoreMeta()
            return
        }
        if (!p.isPlaying || lyricLines.isEmpty()) return
        val pos = p.currentPosition + AppSettings.lyricOffsetMs
        val idx = lyricLines.indexOfLast { it.timeMs <= pos }
        if (idx < 0) return
        val text = lyricLines[idx].text.trim()
        if (text.isEmpty() || text == appliedLine) return
        applyLine(text, p)
    }

    private fun applyLine(text: String, p: ExoPlayer) {
        val item = p.currentMediaItem ?: return
        if (baseMeta == null) baseMeta = originalMeta(item)
        val base = baseMeta ?: return
        val extras = android.os.Bundle(base.extras ?: android.os.Bundle()).apply {
            putBoolean("flux.lyric", true)
            putString("flux.baseTitle", base.title?.toString())
            putString("flux.baseArtist", base.artist?.toString())
            putString("flux.baseAlbum", base.albumTitle?.toString())
            putString("flux.baseArt", base.artworkUri?.toString())
        }
        val md = base.buildUpon().setTitle(text).setExtras(extras).build()
        runCatching {
            p.replaceMediaItem(p.currentMediaItemIndex, item.buildUpon().setMediaMetadata(md).build())
        }
        appliedLine = text
    }

    /** 关掉开关或停播时把歌名放回去。 */
    private fun restoreMeta() {
        if (appliedLine == null) return
        appliedLine = null
        val p = playerRef ?: return
        val base = baseMeta ?: return
        val item = p.currentMediaItem ?: return
        if (item.mediaMetadata.title?.toString() == base.title?.toString()) return
        val extras = android.os.Bundle(base.extras ?: android.os.Bundle()).apply {
            putBoolean("flux.lyric", true)
        }
        val md = base.buildUpon().setExtras(extras).build()
        runCatching {
            p.replaceMediaItem(p.currentMediaItemIndex, item.buildUpon().setMediaMetadata(md).build())
        }
    }

    // ---- 仪表盘 ----

    private var clusterSong: String? = null

    /** 仪表盘那块多媒体卡：歌名/歌手/专辑（用原始元数据，别把歌词当成歌名）、播放状态、进度、封面。 */
    private fun clusterTick(p: ExoPlayer) {
        if (!AppSettings.clusterPush) return
        val item = p.currentMediaItem ?: return
        if (songKey != item.mediaId || baseMeta == null) ensureSong(p)
        val base = baseMeta ?: return
        if (item.mediaId != clusterSong) {
            clusterSong = item.mediaId
            ClusterBridge.pushTrack(
                base.title?.toString().orEmpty(),
                base.artist?.toString().orEmpty(),
                base.albumTitle?.toString().orEmpty(),
                base.artworkUri?.toString(),
            )
        }
        ClusterBridge.pushStatus(if (p.isPlaying) 2 else 1)
        val dur = if (p.duration > 0L && p.duration != C.TIME_UNSET) p.duration else 0L
        ClusterBridge.pushTime(p.currentPosition, dur)
        // 桌面音乐卡片走 Adayo 分享通道，字段格式跟原厂 USB 音乐一致
        ClusterBridge.pushCard(
            base.title?.toString().orEmpty(),
            base.artist?.toString().orEmpty(),
            base.albumTitle?.toString().orEmpty(),
            base.artworkUri?.toString(),
            p.isPlaying,
            p.currentPosition,
            dur,
        )
    }

    private fun applySettings() {
        val p = playerRef ?: return
        p.skipSilenceEnabled = AppSettings.gapless
        p.pauseAtEndOfMediaItems = AppSettings.pauseAfterTrack
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            !AppSettings.mixWithOthers,
        )
        VolumeBalance.apply(p, AppSettings.balance)
        Eq.apply()
        if (!AppSettings.fade) p.volume = 1f
        if (AppSettings.carLyric) {
            ensureSong(p)
        } else {
            restoreMeta()
        }
    }

    private fun startFadeWatch() {
        scope.launch {
            var tick = 0
            while (true) {
                delay(250)
                val p = playerRef ?: continue
                // 每 1 秒补一次状态，车机进度条才走得动
                if (p.isPlaying) {
                    tick++
                    if (tick % 4 == 0) castState()
                } else {
                    tick = 0
                }
                tickLyric(p)
                clusterTick(p)
                if (!AppSettings.fade || !p.isPlaying || fadingOut) continue
                val dur = p.duration
                if (dur <= 0 || dur == C.TIME_UNSET) continue
                val left = dur - p.currentPosition
                if (left in 1..1200L) {
                    fadingOut = true
                    fadeTo(0.06f, left)
                }
            }
        }
    }

    private fun fadeTo(target: Float, ms: Long) {
        val p = playerRef ?: return
        fadeJob?.cancel()
        fadeJob = scope.launch {
            val from = p.volume
            val steps = 12
            val stepMs = (ms / steps).coerceAtLeast(15)
            for (i in 1..steps) {
                p.volume = from + (target - from) * (i.toFloat() / steps)
                delay(stepMs)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null ||
            !player.playWhenReady ||
            player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(receiver) }
        scope.cancel()
        Eq.release()
        VolumeBalance.release()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
