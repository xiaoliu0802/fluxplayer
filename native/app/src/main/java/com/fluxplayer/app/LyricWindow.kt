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
import android.widget.FrameLayout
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
 * 桌面悬浮歌词：只有一行，换句时旧句向上滚走、新句从下面补上来。
 * 宽度、左右位置、字号、底色都跟播放页歌词设置分开存，拖动可上下挪。
 */
class LyricWindowService : Service() {

    companion object {
        @Volatile
        var running = false
    }

    private lateinit var wm: WindowManager
    private lateinit var root: LinearLayout
    private lateinit var box: FrameLayout
    private lateinit var first: TextView
    private lateinit var second: TextView
    private lateinit var front: TextView
    private var params: WindowManager.LayoutParams? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var lines: List<LyricLine> = emptyList()
    private var loadedId: String? = null
    private var styleKey = ""
    private var shownLine = ""
    private var marq: android.animation.ObjectAnimator? = null
    private var marqText = ""
    private var touchOn = false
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

    /** 平时不给触摸（点穿到下面 App），只有“拖动调整”时才短暂可触摸。 */
    private fun flagsForTouch(on: Boolean): Int =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            (if (on) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)

    private fun syncTouch(pr: WindowManager.LayoutParams) {
        val want = AppSettings.ovDrag
        if (want == touchOn) return
        touchOn = want
        pr.flags = flagsForTouch(want)
        runCatching { wm.updateViewLayout(root, pr) }
    }

    private fun bgColor(): Int =
        AColor.argb((AppSettings.ovAlpha * 2.55f).roundToInt().coerceIn(0, 255), 0, 0, 0)

    private fun makeLine(): TextView = TextView(this).apply {
        setTextColor(AColor.WHITE)
        setShadowLayer(6f, 0f, 1f, AColor.BLACK)
        maxLines = 1
        // 长句显示不完就自己左右跑，不截尾
        ellipsize = null
        gravity = Gravity.CENTER
        visibility = View.INVISIBLE
    }

    private fun build() {
        box = FrameLayout(this).apply { clipChildren = true }
        first = makeLine()
        second = makeLine()
        box.addView(first)
        box.addView(second)
        front = first

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16f), dp(9f), dp(16f), dp(9f))
            background = GradientDrawable().apply {
                cornerRadius = dp(16f).toFloat()
                setColor(bgColor())
            }
            addView(box)
        }

        val sw = resources.displayMetrics.widthPixels
        val wpx = dp(AppSettings.ovW.toFloat()).coerceIn(dp(60f), sw - dp(8f))
        touchOn = AppSettings.ovDrag
        val p = WindowManager.LayoutParams(
            wpx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flagsForTouch(touchOn),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = ((sw - wpx) * AppSettings.ovX / 100f).roundToInt()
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
                    // 拖完就恢复“不挡触摸”，避免常驻拦截下面 App 的点击
                    AppSettings.ovDrag = false
                    AppSettings.persist()
                    if (pr != null) syncTouch(pr)
                }
            }
            true
        }

        shownLine = Now.title
        first.text = Now.title
        first.setTextColor(AppSettings.ovColor)
        second.setTextColor(AppSettings.ovColor)
        first.visibility = View.VISIBLE
    }

    /** 一行歌词：旧句向上滚出去，新句从下面滚进来。 */
    private fun showLine(text: String, animate: Boolean) {
        if (text == shownLine) return
        marq?.cancel()
        marq = null
        val from = front
        val to = if (from === first) second else first
        val h = if (box.height > 0) box.height.toFloat() else dp(26f).toFloat()
        to.text = text
        to.translationX = 0f
        to.gravity = Gravity.CENTER
        to.visibility = View.VISIBLE
        front = to
        shownLine = text
        if (!animate) {
            to.translationY = 0f
            to.alpha = 1f
            from.visibility = View.INVISIBLE
            box.postDelayed({ if (front === to) runMarquee(to) }, 60L)
            return
        }
        to.translationY = h
        to.alpha = 0f
        to.animate().translationY(0f).alpha(1f).setDuration(260L).start()
        from.animate().translationY(-h).alpha(0f).setDuration(260L)
            .withEndAction {
                from.visibility = View.INVISIBLE
                from.translationY = 0f
                from.alpha = 1f
            }
            .start()
        box.postDelayed({ if (front === to) runMarquee(to) }, 320L)
    }

    /**
     * 悬浮窗拿不到焦点，TextView 自带 MARQUEE 不生效，所以自己做：
     * 1) 先按设定字号排，放不下就往小缩，最多缩到七成，缩到能放下就不动；
     * 2) 缩到下限还放不下，才单向慢速滚一遍，到尾停一下再回开头重来（不倒着走）。
     */
    private fun runMarquee(tv: TextView) {
        marq?.cancel()
        marq = null
        tv.translationX = 0f
        tv.gravity = Gravity.CENTER
        val text = tv.text?.toString().orEmpty()
        marqText = text
        val avail = box.width - root.paddingLeft - root.paddingRight
        if (avail <= 0 || text.isEmpty()) return

        val base = AppSettings.ovSize.toFloat()
        var size = base
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        var textW = tv.paint.measureText(text)
        while (textW > avail - dp(4f) && size > base * 0.7f) {
            size -= 0.5f
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            textW = tv.paint.measureText(text)
        }
        if (textW <= avail - dp(4f)) return

        tv.gravity = Gravity.START or Gravity.CENTER_VERTICAL
        val shift = textW - avail + dp(10f)
        val anim = android.animation.ObjectAnimator.ofFloat(tv, "translationX", 0f, -shift.toFloat())
        anim.duration = ((shift / 55f) * 1000f).toLong().coerceIn(2200L, 20000L)
        anim.startDelay = 1300L
        anim.repeatMode = android.animation.ObjectAnimator.RESTART
        anim.repeatCount = android.animation.ObjectAnimator.INFINITE
        anim.interpolator = android.view.animation.LinearInterpolator()
        anim.start()
        marq = anim
    }

    private fun applyStyle() {
        first.setTextSize(TypedValue.COMPLEX_UNIT_SP, AppSettings.ovSize.toFloat())
        second.setTextSize(TypedValue.COMPLEX_UNIT_SP, AppSettings.ovSize.toFloat())
        first.setTextColor(AppSettings.ovColor)
        second.setTextColor(AppSettings.ovColor)
        runCatching { (root.background as? GradientDrawable)?.setColor(bgColor()) }
        val pr = params ?: return
        val sw = resources.displayMetrics.widthPixels
        val wpx = dp(AppSettings.ovW.toFloat()).coerceIn(dp(60f), sw - dp(8f))
        pr.width = wpx
        pr.x = ((sw - wpx) * AppSettings.ovX / 100f).roundToInt()
        runCatching { wm.updateViewLayout(root, pr) }
        // 字号/宽度变了重新算要不要跑
        marqText = ""
        box.postDelayed({ runMarquee(front) }, 120L)
    }

    private fun tick() {
        if (!running) return
        val visible = AppSettings.ovOn && !OverlayState.playerOpen && Now.title.isNotEmpty()
        if (!visible) {
            root.visibility = View.GONE
            marq?.cancel()
            marq = null
            return
        }
        root.visibility = View.VISIBLE
        params?.let { syncTouch(it) }

        val key = "${AppSettings.ovSize}|${AppSettings.ovAlpha}|${AppSettings.ovW}|${AppSettings.ovX}|${AppSettings.ovColor}"
        if (key != styleKey) {
            styleKey = key
            applyStyle()
        }

        val id = Now.mediaId
        if (id != loadedId) {
            loadedId = id
            lines = emptyList()
            shownLine = ""
            showLine(Now.title, animate = false)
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
        val target = cur ?: Now.title
        showLine(target, animate = cur != null)
        // 窗口刚从隐藏切回来时补一次
        if (marq == null && marqText != target) runMarquee(front)
    }
}
