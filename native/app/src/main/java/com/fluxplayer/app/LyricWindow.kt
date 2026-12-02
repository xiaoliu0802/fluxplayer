package com.fluxplayer.app

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color as AColor
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 全屏播放页是否开着：开着时悬浮歌词自动隐藏。 */
object OverlayState {
    var playerOpen by mutableStateOf(false)
}

/** 悬浮窗歌词的统一入口：开关、授权、启停都从这里走。 */
object LyricWindow {

    fun allowed(ctx: Context): Boolean = runCatching { Settings.canDrawOverlays(ctx) }.getOrDefault(false)

    fun sync(ctx: Context) {
        val want = AppSettings.ovOn && allowed(ctx) && Now.title.isNotEmpty()
        val running = LyricWindowService.running
        if (want && !running) {
            runCatching { ctx.startService(Intent(ctx, LyricWindowService::class.java)) }
        } else if (!want && running) {
            runCatching { ctx.stopService(Intent(ctx, LyricWindowService::class.java)) }
        }
    }

    /** 去系统里打开「显示在其他应用的上层」。 */
    fun requestPermission(ctx: Context) {
        runCatching {
            val i = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${ctx.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        }
    }
}

/**
 * 桌面悬浮歌词：一条两行的黑色半透明胶囊，当前句大字、下一句小字。
 * 拖动可以上下调位置，位置和字号/透明度都跟播放页歌词设置分开存。
 */
class LyricWindowService : Service() {

    companion object {
        @Volatile
        var running = false
    }

    private lateinit var wm: WindowManager
    private lateinit var root: LinearLayout
    private lateinit var mainText: TextView
    private lateinit var subText: TextView
    private var params: WindowManager.LayoutParams? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var lines: List<LyricLine> = emptyList()
    private var loadedId: String? = null
    private var styleKey = ""
    private var downRawY = 0f
    private var downY = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        build()
        scope.launch {
            while (isActive) {
                runCatching { tick() }
                delay(200)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        running = false
        scope.cancel()
        runCatching { if (::root.isInitialized) wm.removeView(root) }
        super.onDestroy()
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).roundToInt()

    private fun bgColor(): Int =
        AColor.argb((AppSettings.ovAlpha * 2.55f).roundToInt().coerceIn(0, 255), 0, 0, 0)

    private fun build() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16f), dp(9f), dp(16f), dp(9f))
            background = GradientDrawable().apply {
                cornerRadius = dp(16f).toFloat()
                setColor(bgColor())
            }
        }
        mainText = TextView(this).apply {
            setTextColor(AColor.WHITE)
            setShadowLayer(6f, 0f, 1f, AColor.BLACK)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        subText = TextView(this).apply {
            setTextColor(AColor.argb(190, 255, 255, 255))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(2f), 0, 0)
        }
        root.addView(mainText)
        root.addView(subText)
        mainText.text = Now.title
        subText.text = Now.artist

        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP
            x = 0
            y = if (AppSettings.ovY >= 0) AppSettings.ovY else dp(120f)
        }
        params = p
        runCatching { wm.addView(root, p) }.onFailure { stopSelf() }

        root.setOnTouchListener { _, e ->
            val pr = params
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawY = e.rawY
                    downY = pr?.y ?: 0
                }

                MotionEvent.ACTION_MOVE -> if (pr != null) {
                    pr.y = (downY + (e.rawY - downRawY)).toInt().coerceAtLeast(0)
                    runCatching { wm.updateViewLayout(root, pr) }
                }

                MotionEvent.ACTION_UP -> {
                    AppSettings.ovY = pr?.y ?: AppSettings.ovY
                    AppSettings.persist()
                }
            }
            true
        }
    }

    private fun tick() {
        if (!running) return
        val visible = AppSettings.ovOn && !OverlayState.playerOpen && Now.title.isNotEmpty()
        root.visibility = if (visible) View.VISIBLE else View.GONE
        if (!visible) return

        val key = "${AppSettings.ovSize}|${AppSettings.ovAlpha}"
        if (key != styleKey) {
            styleKey = key
            mainText.setTextSize(TypedValue.COMPLEX_UNIT_SP, AppSettings.ovSize.toFloat())
            subText.setTextSize(TypedValue.COMPLEX_UNIT_SP, AppSettings.ovSize * 0.8f)
            runCatching { (root.background as? GradientDrawable)?.setColor(bgColor()) }
        }

        val id = Now.mediaId
        if (id != loadedId) {
            loadedId = id
            lines = emptyList()
            mainText.text = Now.title
            subText.text = Now.artist
            if (!id.isNullOrEmpty()) {
                val artist = Now.artist
                val title = Now.title
                val dur = Now.duration
                scope.launch {
                    val l = runCatching { LyricBook.load(Repo.api, id, artist, title, dur) }
                        .getOrDefault(emptyList())
                    if (loadedId == id) lines = l
                }
            }
            return
        }

        val idx = lines.indexOfLast { it.timeMs <= Now.position + AppSettings.lyricOffsetMs }
        val cur = lines.getOrNull(idx)?.text?.takeIf { it.isNotBlank() }
        mainText.text = cur ?: Now.title
        subText.text = lines.getOrNull(idx + 1)?.text.orEmpty()
    }
}
