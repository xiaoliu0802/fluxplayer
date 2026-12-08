package com.fluxplayer.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 开机自启：车机开机后按开关把界面拉起来。 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != "android.intent.action.HTC_QUICKBOOT_POWERON"
        ) {
            return
        }
        AppSettings.init(context.applicationContext)
        if (!AppSettings.bootAuto) return
        runCatching {
            context.startActivity(
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }
    }
}
