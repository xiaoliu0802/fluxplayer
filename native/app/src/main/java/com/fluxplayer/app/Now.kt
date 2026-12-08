package com.fluxplayer.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController

data class QueueEntry(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val album: String = "",
    val artwork: String? = null,
)

/** 播放状态的唯一可信源，UI 只读这里。 */
object Now {

    var mediaId by mutableStateOf<String?>(null)
    var title by mutableStateOf("")
    var artist by mutableStateOf("")
    var album by mutableStateOf("")
    var artwork by mutableStateOf<String?>(null)
    var playing by mutableStateOf(false)
    var buffering by mutableStateOf(false)
    var position by mutableLongStateOf(0L)
    var duration by mutableLongStateOf(0L)
    var repeatMode by mutableIntStateOf(Player.REPEAT_MODE_OFF)
    var shuffle by mutableStateOf(false)
    var hasNext by mutableStateOf(false)
    var hasPrev by mutableStateOf(false)
    var index by mutableIntStateOf(0)
    var speed by mutableFloatStateOf(1f)
    var queue by mutableStateOf<List<QueueEntry>>(emptyList())
    var sleepUntil by mutableStateOf<Long?>(null)

    /** 跳转后短时间锁住进度显示，避免进度条被旧位置拽回去。 */
    var seekTarget by mutableStateOf<Long?>(null)
    var seekAt by mutableLongStateOf(0L)

    fun markSeek(target: Long) {
        seekTarget = target
        seekAt = System.currentTimeMillis()
        position = target
    }

    private var boundTo: MediaController? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            sync(player)
        }
    }

    fun bind(c: MediaController) {
        if (boundTo === c) {
            sync(c)
            return
        }
        boundTo?.let { old -> runCatching { old.removeListener(listener) } }
        boundTo = c
        c.addListener(listener)
        sync(c)
        c.setPlaybackSpeed(AppSettings.speed)
    }

    fun sync(player: Player) {
        val md = player.mediaMetadata
        title = baseTitleOf(md)
        artist = baseArtistOf(md)
        album = md.albumTitle?.toString().orEmpty()
        artwork = md.artworkUri?.toString()
        playing = player.isPlaying
        buffering = player.playbackState == Player.STATE_BUFFERING
        duration = player.duration.coerceAtLeast(0L)
        position = player.currentPosition.coerceAtLeast(0L)
        repeatMode = player.repeatMode
        shuffle = player.shuffleModeEnabled
        index = player.currentMediaItemIndex
        hasNext = player.hasNextMediaItem()
        hasPrev = player.hasPreviousMediaItem()
        speed = player.playbackParameters.speed
        mediaId = player.currentMediaItem?.mediaId
        queue = (0 until player.mediaItemCount).map { i ->
            val item = player.getMediaItemAt(i)
            QueueEntry(
                id = item.mediaId,
                title = baseTitleOf(item.mediaMetadata),
                artist = baseArtistOf(item.mediaMetadata),
                durationMs = 0L,
                album = item.mediaMetadata.albumTitle?.toString().orEmpty(),
                artwork = item.mediaMetadata.artworkUri?.toString(),
            )
        }
    }

    /** 车载歌词把 title 换成了歌词行，界面仍要显示歌名：从 extras 里取回原值。 */
    private fun baseTitleOf(md: MediaMetadata): String {
        if (md.extras?.getBoolean("flux.lyric") == true) {
            md.extras?.getString("flux.baseTitle")?.let { return it }
        }
        return md.title?.toString().orEmpty()
    }

    private fun baseArtistOf(md: MediaMetadata): String {
        if (md.extras?.getBoolean("flux.lyric") == true) {
            md.extras?.getString("flux.baseArtist")?.let { return it }
        }
        return md.artist?.toString().orEmpty()
    }

    fun resetPosition() {
        position = 0L
        duration = 0L
    }
}
