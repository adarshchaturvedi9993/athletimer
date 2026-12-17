package com.luckydev.deltarun.health

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.luckydev.deltarun.util.DeltaRunLog
import java.util.Calendar
import java.util.TimeZone

/**
 * Schedules a daily 11:00 PM (23:00) local-time alarm to sync any unsynced workouts to
 * Health Connect using [AlarmManager.setAndAllowWhileIdle] (no restricted exact-alarm
 * permissions required).
 */
object DailyHealthSyncScheduler {
    const val ACTION_DAILY_HEALTH_SYNC = "com.luckydev.deltarun.action.DAILY_HEALTH_SYNC"
    private const val REQUEST_CODE_DAILY_SYNC = 2300

    fun computeNext11PmEpochMs(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMs) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun scheduleDailySyncAt11Pm(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val nextTriggerMs = computeNext11PmEpochMs(nowMs = nowMs)
        val pendingIntent = buildPendingIntent(appContext)
        runCatching {
            alarmManager.cancel(pendingIntent)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nextTriggerMs,
                pendingIntent
            )
        }.onFailure { err ->
            DeltaRunLog.w("DailyHealthSync", "Failed scheduling daily 11 PM sync", err)
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyHealthSyncReceiver::class.java).apply {
            action = ACTION_DAILY_HEALTH_SYNC
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY_SYNC,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
