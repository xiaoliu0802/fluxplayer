package com.tencent.wecarflow

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.fluxplayer.app.MainActivity

/**
 * 原厂爱趣听的"最后一首歌"入口服务。左侧系统栏那个音乐键不是直接 startActivity，
 * 而是先让 SourceMng 切到 wecarflow 音源（AdayoSourceMng.conf 里 SourceID=49、
 * ServiceName=com.adayo.txadapter、ServiceAction=com.adayo.action.LastModeService），
 * 再由 TxAdapter 的 LastModeService 做这一句：
 *
 *   Intent().setAction("com.tencent.wecarflow.action.LAST_MODE")
 *           .setComponent(ComponentName("com.tencent.wecarflow",
 *                                       "com.tencent.wecarflow.LastModeService"))
 *           .putExtra("auto_play"/"request_focus"/"use_last_state"/"auto_login")
 *   context.startForegroundService(intent)
 *
 * 我们借了 com.tencent.wecarflow 这个包名，但从来没声明过这个组件，于是这条链路
 * setComponent 找不到目标 -> 按钮点了没有任何反应。补上这个服务，把界面拉到前台即可。
 */
class LastModeService : Service() {

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "onCreate")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val autoPlay = intent?.getBooleanExtra("auto_play", false) == true
        Log.i(
            TAG,
            "onStartCommand lastMode=${intent?.getStringExtra("lastMode")} autoPlay=$autoPlay " +
                "action=${intent?.action}",
        )
        // 前台服务：TxAdapter 是用 startForegroundService 拉起来的，不挂通知会被系统掐掉
        runCatching {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
                    )
                    putExtra("flux.last_mode", true)
                    putExtra("flux.auto_play", autoPlay)
                },
            )
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(): android.app.Notification {
        val channelId = "flux_last_mode"
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(android.app.NotificationManager::class.java)
            if (nm != null && nm.getNotificationChannel(channelId) == null) {
                nm.createNotificationChannel(
                    android.app.NotificationChannel(
                        channelId,
                        "爱趣听入口",
                        android.app.NotificationManager.IMPORTANCE_MIN,
                    ),
                )
            }
        }
        val builder = if (android.os.Build.VERSION.SDK_INT >= 26) {
            android.app.Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(this)
        }
        return builder
            .setContentTitle("爱趣听")
            .setContentText("正在打开播放器")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(false)
            .build()
    }

    companion object {
        private const val TAG = "FluxLastMode"
        private const val NOTIFICATION_ID = 0x1F10
    }
}
