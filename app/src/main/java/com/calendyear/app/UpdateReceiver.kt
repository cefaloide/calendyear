package com.calendyear.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Refreshes the lock screen calendar at midnight, after a reboot, after an
 * app update, and when the user changes the date, time or time zone.
 */
class UpdateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        val appContext = context.applicationContext
        if (!Settings(appContext).autoUpdate) return

        val pending = goAsync()
        Thread {
            try {
                val result = LockScreenWallpaper.apply(appContext)
                if (result !is LockScreenWallpaper.Result.Success) {
                    Log.w(TAG, "Wallpaper update failed: $result")
                }
                DailyScheduler.scheduleNext(appContext)
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        const val ACTION_DAILY_UPDATE = "com.calendyear.app.ACTION_DAILY_UPDATE"
        private const val TAG = "CalendYear"

        private val HANDLED_ACTIONS = setOf(
            ACTION_DAILY_UPDATE,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
