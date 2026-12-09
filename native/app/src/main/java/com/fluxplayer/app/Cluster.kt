package com.fluxplayer.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.Log
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.lang.reflect.Proxy
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * 车机数据桥，两条通道并存：
 *
 * 1. Adayo 分享通道（桌面音乐卡片）——framework 里的 ShareDataManager，全系固件都有：
 *    sendShareData(0, json) 推曲目，json 键 name/album/artist/status/durationTime/albumPath/play_mode/path；
 *    sendShareData(0x13, {"currentTime":"mm:ss"}) 推进度。桌面上的"音乐卡片"分组件的监听器就吃这条。
 *
 * 2. 安波福多屏通道（仪表盘）——只在装了 aptiv.core 共享库的固件上有，Adayo/华阳这套没有：
 *    反射 MultiDisplayInterface → connect → getManager → notifyValue(键, 数据类型对象)。
 *    拿不到类就静默关掉，不影响第 1 条。
 */
object ClusterBridge {

    private const val TAG = "FluxCluster"

    /** 数据类型里的音源号，仪表盘靠它认"第三方媒体"。 */
    private const val SOURCE = 14

    private const val K_SOURCE = 1
    private const val K_STATUS = 17
    private const val K_TRACK = 18
    private const val K_TIME = 19
    private const val K_COVER = 113

    /** 封面落盘用的仪表侧 FTP（QNX 那一半系统）。 */
    private const val FTP_HOST = "192.168.10.1"
    private const val FTP_PORT = 21
    private const val FTP_USER = "qnxuser"
    private const val FTP_PASS = "qnxuser"

    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "flux-cluster") }
    private val coverSeq = AtomicInteger(1)

    @Volatile private var appCtx: Context? = null
    @Volatile private var mgr: Any? = null
    @Volatile private var connecting = false
    @Volatile private var lastTryAt = 0L
    @Volatile private var dead = false
    @Volatile private var unsupported = false

    private var lastTrack: String? = null
    private var lastStatus: Int? = null
    private var lastTimeAt = 0L

    /** Adayo 分享通道的状态（跟 aptiv 那条完全独立）。 */
    private const val SD_MUSIC = 0
    private const val SD_TIME = 0x13

    @Volatile private var shareRef: Any? = null
    @Volatile private var shareDead = false
    @Volatile private var cardCoverPath: String? = null
    private var cardKey: String? = null
    private var cardStatus: Int? = null
    private var cardCover: String? = null
    private var cardSec = -1L

    fun attach(context: Context) {
        appCtx = context.applicationContext
    }

    fun forgetTrack() {
        lastTrack = null
    }

    // ---------------- 对外 ----------------

    fun pushTrack(title: String, artist: String, album: String, artworkUrl: String?) {
        val m = ensure() ?: return
        val fingerprint = "$title|$artist|$album"
        if (fingerprint == lastTrack) return
        lastTrack = fingerprint
        val id = coverSeq.incrementAndGet()
        try {
            val info = newData("MediaTrackInfo")
            if (info != null) {
                setInt(info, "setSourceType", SOURCE)
                setStr(info, "setSongName", title)
                setStr(info, "setArtistName", artist)
                setStr(info, "setAlbumName", album)
                setInt(info, "setAlbumFileID", id)
                notify(m, K_TRACK, info)
            }
        } catch (t: Throwable) {
            markDead(t)
        }
        if (!artworkUrl.isNullOrBlank()) {
            io.execute { deliverCover(id, artworkUrl) }
        }
    }

    /** 2 播放 / 1 暂停。 */
    fun pushStatus(state: Int) {
        if (state == lastStatus) return
        val m = ensure() ?: return
        lastStatus = state
        try {
            val info = newData("MediaPlayStatus")
            if (info != null) {
                setInt(info, "setSourceType", SOURCE)
                setInt(info, "setPlayStatus", state)
                notify(m, K_STATUS, info)
            }
        } catch (t: Throwable) {
            markDead(t)
        }
    }

    fun pushTime(positionMs: Long, durationMs: Long) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTimeAt < 1000) return
        lastTimeAt = now
        val m = ensure() ?: return
        try {
            val info = newData("MediaPlayTime")
            if (info != null) {
                setInt(info, "setSourceType", SOURCE)
                setInt(info, "setPlayTime", positionMs.coerceAtLeast(0L).toInt())
                setInt(info, "setTotalTime", durationMs.coerceAtLeast(0L).toInt())
                notify(m, K_TIME, info)
            }
        } catch (t: Throwable) {
            markDead(t)
        }
    }

    // ---------------- Adayo 分享通道（桌面音乐卡片） ----------------

    /**
     * 桌面卡片：曲目变了、播放状态变了、封面变成可用了，就把整条送一次；进度每秒送一次。
     * 字段和取值格式都是照 USB 音乐服务 sendCurrentSourceInfo() 原样来的，时间统一 "mm:ss"。
     */
    fun pushCard(
        title: String,
        artist: String,
        album: String,
        artworkUrl: String?,
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
    ) {
        val mgr = shareManager() ?: return
        val key = "$title|$artist|$album"
        val status = if (playing) 1 else 0
        val cover = cardCoverPath
        val url = artworkUrl.orEmpty()
        if (key != cardKey || status != cardStatus || cover != cardCover) {
            val first = key != cardKey
            cardKey = key
            cardStatus = status
            cardCover = cover
            sendMusic(mgr, title, artist, album, cover, playing, durationMs)
            if (first && url.isNotEmpty()) {
                cardCoverPath = null
                io.execute { cacheCardCover(key, url) }
            }
        }
        val sec = (positionMs / 1000).coerceAtLeast(0L)
        if (sec != cardSec) {
            cardSec = sec
            sendTime(mgr, positionMs)
        }
    }

    private fun shareManager(): Any? {
        shareRef?.let { return it }
        if (shareDead) return null
        return try {
            val cls = Class.forName("com.adayo.proxy.infrastructure.share.ShareDataManager")
            val inst = cls.getMethod("getShareDataManager").invoke(null)
            shareRef = inst
            if (inst == null) Log.w(TAG, "ShareDataManager 为空")
            inst
        } catch (t: Throwable) {
            shareDead = true
            Log.i(TAG, "本机没有 Adayo 分享服务：${t.javaClass.simpleName}")
            null
        }
    }

    private fun sendMusic(
        mgr: Any,
        title: String,
        artist: String,
        album: String,
        cover: String?,
        playing: Boolean,
        durationMs: Long,
    ) {
        val json = JSONObject()
        json.put("name", title)
        json.put("album", album)
        json.put("artist", artist)
        json.put("status", if (playing) "playing" else "pause")
        json.put("durationTime", mmss(durationMs))
        json.put("albumPath", cover ?: "")
        json.put("albumPicPath", cover ?: "")
        json.put("play_mode", 0)
        json.put("path", "")
        sendShare(mgr, SD_MUSIC, json.toString())
    }

    private fun sendTime(mgr: Any, positionMs: Long) {
        val json = JSONObject()
        json.put("currentTime", mmss(positionMs))
        sendShare(mgr, SD_TIME, json.toString())
    }

    private fun sendShare(mgr: Any, id: Int, text: String) {
        try {
            mgr.javaClass
                .getMethod("sendShareData", Int::class.javaPrimitiveType, String::class.java)
                .invoke(mgr, id, text)
        } catch (t: Throwable) {
            shareDead = true
            shareRef = null
            Log.w(TAG, "分享推送失败：${t.javaClass.simpleName} ${t.message}")
        }
    }

    /** 和 UsbMusicService 的 drationToMintime 一致：毫秒 → "mm:ss"，分钟不足两位补 0。 */
    private fun mmss(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0L)
        val min = total / 60
        val sec = total % 60
        return "%02d:%02d".format(min, sec)
    }

    /**
     * 卡片封面只能给文件路径，所以把封面缩到 480 落成 App 外部目录里的一张 jpg。
     *
     * 文件名必须是"每首歌都不一样"的：AAOP_DeviceService 里 HS5003A_MeterDeviceFunc 的
     * copyMyPic2Ota() 会把这张图拷到 /mnt/ota/media/N.png 再交给仪表，但它在拷之前先比
     * mediaPicStr 和 albumpic 是否相同，相同就跳过 —— 固定叫 cover.jpg 的话只有第一首歌
     * 的图会被送上去，后面所有歌都还是默认唱片。改名后每首歌都会重新拷一次。
     */
    private fun cacheCardCover(key: String, url: String) {
        val bytes = loadCover(url) ?: return
        val dir = appCtx?.getExternalFilesDir("card") ?: return
        val seq = coverSeq.incrementAndGet()
        val file = File(dir, "cover_$seq.jpg")
        if (!runCatching { file.writeBytes(bytes) }.isSuccess) return
        // 系统进程（AAOP_DeviceService）要以自己的 uid 读这张图，显式放开读权限
        runCatching { file.setReadable(true, false) }
        if (cardKey == key) cardCoverPath = file.absolutePath
        // 只留最近 8 张，免得外部目录越堆越多
        runCatching {
            dir.listFiles { f -> f.isFile && f.name.startsWith("cover_") && f.name.endsWith(".jpg") }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(8)
                ?.forEach { it.delete() }
        }
    }

    // ---------------- 连接 ----------------

    /** 拿到 manager；没连上按 10 秒间隔重试，系统里没有这套类就彻底放弃。 */
    private fun ensure(): Any? {
        val cached = mgr
        if (cached != null && !dead) return cached
        if (unsupported || connecting) return null
        if (SystemClock.elapsedRealtime() - lastTryAt < 10_000) return null
        lastTryAt = SystemClock.elapsedRealtime()
        val ctx = appCtx ?: return null
        connecting = true
        try {
            val ifaceCls = Class.forName("aptiv.multidisplay.MultiDisplayInterface")
            val cbCls = Class.forName("aptiv.multidisplay.MultiDisplayInterface\$ConnectionCallback")
            val callback = Proxy.newProxyInstance(cbCls.classLoader, arrayOf(cbCls)) { _, method, _ ->
                when (method.name) {
                    "onConncted" -> {
                        dead = false
                        lastStatus = null
                        lastTrack = null
                        lastTimeAt = 0
                        onConnected()
                        null
                    }
                    "onDisconnect" -> {
                        dead = true
                        null
                    }
                    else -> null
                }
            }
            val inst = ifaceCls.getConstructor(Context::class.java).newInstance(ctx)
            ifaceCls.getMethod("connect", cbCls).invoke(inst, callback)
            val manager = ifaceCls.getMethod("getManager").invoke(inst)
            mgr = manager
            if (manager != null) {
                dead = false
                onConnected()
            } else {
                Log.w(TAG, "getManager() 返回空")
            }
            return manager
        } catch (t: Throwable) {
            mgr = null
            if (t is ClassNotFoundException) {
                unsupported = true
                Log.i(TAG, "本机没有 aptiv 多屏服务，仪表盘推送关闭")
            } else {
                Log.w(TAG, "连接失败：${t.javaClass.simpleName} ${t.message}")
            }
            return null
        } finally {
            connecting = false
        }
    }

    /** 连上先报一次音源，仪表盘才会把这块卡切成"第三方媒体"。 */
    private fun onConnected() {
        val m = mgr ?: return
        try {
            val info = newData("InfotainmentCurrentSource") ?: return
            setInt(info, "setCurrentSource", SOURCE)
            setInt(info, "setSourceAction", 1)
            notify(m, K_SOURCE, info)
        } catch (t: Throwable) {
            markDead(t)
        }
    }

    private fun markDead(t: Throwable) {
        dead = true
        mgr = null
        Log.w(TAG, "推送失败：${t.javaClass.simpleName} ${t.message}")
    }

    // ---------------- 封面 ----------------

    private fun deliverCover(id: Int, url: String) {
        val bytes = loadCover(url)
        if (bytes == null) {
            Log.i(TAG, "封面取不到，跳过")
            return
        }
        val remote = "s14_f$id"
        val m = ensure()
        if (m == null) return
        // 先发"占位"，传完再发"就绪"
        try {
            val req = newFtr(id, bytes.size, 1, remote)
            if (req != null) notify(m, K_COVER, req)
        } catch (t: Throwable) {
            markDead(t)
            return
        }
        if (!ftpStore(remote, bytes)) {
            Log.w(TAG, "封面上传失败：$remote")
            return
        }
        try {
            val req = newFtr(id, bytes.size, 3, remote)
            if (req != null) notify(m, K_COVER, req)
        } catch (t: Throwable) {
            markDead(t)
        }
    }

    private fun loadCover(url: String): ByteArray? {
        val raw = try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 4_000
            conn.readTimeout = 6_000
            conn.instanceFollowRedirects = true
            conn.inputStream.use { BitmapFactory.decodeStream(it) }
        } catch (t: Throwable) {
            null
        } ?: return null
        val max = maxOf(raw.width, raw.height)
        val bmp = if (max > 480) {
            val ratio = 480f / max
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * ratio).toInt().coerceAtLeast(1),
                (raw.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            raw
        }
        val bos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 88, bos)
        return bos.toByteArray()
    }

    /** 极简 FTP：登录 → TYPE I → PASV/EPSV → STOR → QUIT。 */
    private fun ftpStore(remote: String, data: ByteArray): Boolean {
        try {
            Socket().use { ctrl ->
                ctrl.connect(InetSocketAddress(FTP_HOST, FTP_PORT), 3_000)
                ctrl.soTimeout = 4_000
                val ins: InputStream = ctrl.getInputStream()
                val outs: OutputStream = ctrl.getOutputStream()
                readReply(ins)
                sendLine(outs, ins, "USER $FTP_USER")
                if (!sendLine(outs, ins, "PASS $FTP_PASS").startsWith("230")) {
                    Log.w(TAG, "FTP 登录被拒")
                    return false
                }
                sendLine(outs, ins, "TYPE I")
                var host = FTP_HOST
                var port = 0
                val pasv = sendLine(outs, ins, "PASV")
                if (pasv.startsWith("227")) {
                    val parts = pasv.substringAfter('(').substringBefore(')').split(',')
                    if (parts.size == 6) {
                        host = parts.take(4).joinToString(".")
                        port = parts[4].trim().toInt() * 256 + parts[5].trim().toInt()
                    }
                }
                if (port == 0) {
                    val epsv = sendLine(outs, ins, "EPSV")
                    if (epsv.startsWith("229")) {
                        port = epsv.substringAfterLast('(').substringBefore(')').trim().toInt()
                    }
                }
                if (port == 0) {
                    Log.w(TAG, "FTP 被动模式协商失败：$pasv")
                    return false
                }
                val started = sendLine(outs, ins, "STOR $remote")
                if (!started.startsWith("1")) {
                    Log.w(TAG, "STOR 被拒：$started")
                    return false
                }
                Socket().use { dataSock ->
                    dataSock.connect(InetSocketAddress(host, port), 3_000)
                    dataSock.soTimeout = 4_000
                    dataSock.getOutputStream().use {
                        it.write(data)
                        it.flush()
                    }
                }
                readReply(ins)
                runCatching { sendLine(outs, ins, "QUIT") }
                return true
            }
        } catch (t: Throwable) {
            Log.w(TAG, "FTP 出错：${t.javaClass.simpleName} ${t.message}")
            return false
        }
    }

    private fun readReply(ins: InputStream): String {
        val sb = StringBuilder()
        while (true) {
            val ch = ins.read()
            if (ch == -1) break
            sb.append(ch.toChar())
            if (ch == '\n'.code) break
        }
        return sb.toString().trim()
    }

    private fun sendLine(outs: OutputStream, ins: InputStream, line: String): String {
        outs.write((line + "\r\n").toByteArray())
        outs.flush()
        return readReply(ins)
    }

    // ---------------- 反射小工具 ----------------

    private fun newData(name: String): Any? {
        return try {
            val cls = Class.forName("aptiv.multidisplay.MultiDisplayDataType\$$name")
            cls.getDeclaredConstructor().apply { isAccessible = true }.newInstance()
        } catch (t: Throwable) {
            Log.w(TAG, "构造 $name 失败：${t.javaClass.simpleName}")
            null
        }
    }

    private fun setInt(target: Any, name: String, value: Int) {
        runCatching { target.javaClass.getMethod(name, Int::class.javaPrimitiveType).invoke(target, value) }
    }

    private fun setStr(target: Any, name: String, value: String) {
        runCatching { target.javaClass.getMethod(name, String::class.java).invoke(target, value) }
    }

    private fun notify(m: Any, key: Int, data: Any) {
        m.javaClass
            .getMethod("notifyValue", Int::class.javaPrimitiveType, Any::class.java)
            .invoke(m, key, data)
    }

    private fun newFtr(fileId: Int, size: Int, kind: Int, remote: String): Any? {
        return try {
            val cls = Class.forName("aptiv.multidisplay.MultiDisplayDataType\$FileTransferRequest")
            val ctor = cls.getDeclaredConstructor(
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                String::class.java,
            )
            ctor.isAccessible = true
            ctor.newInstance(SOURCE, fileId, size, kind, remote)
        } catch (t: Throwable) {
            Log.w(TAG, "构造封面请求失败：${t.javaClass.simpleName}")
            null
        }
    }
}
