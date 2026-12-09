package com.calendyear.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.ZoneId

/**
 * Schedules an alarm shortly after the next midnight so the highlighted day
 * moves forward. Uses an inexact, doze-friendly alarm: it needs no special
 * permission and may be delayed a few minutes when the device is idle.
 */
object DailyScheduler {

    private const val REQUEST_CODE = 1

    fun scheduleNext(context: Context) {
        val zone = ZoneId.systemDefault()
        val triggerAt = LocalDate.now(zone).plusDays(1)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli() + 5_000 // a few seconds after midnight
        alarmManager(context).setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent(context),
        )
    }

    fun cancel(context: Context) {
        alarmManager(context).cancel(pendingIntent(context))
    }

    private fun alarmManager(context: Context) =
        context.getSystemService(AlarmManager::class.java)

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, UpdateReceiver::class.java)
            .setAction(UpdateReceiver.ACTION_DAILY_UPDATE)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
