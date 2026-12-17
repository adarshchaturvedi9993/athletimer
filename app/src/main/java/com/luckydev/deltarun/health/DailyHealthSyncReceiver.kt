package com.luckydev.deltarun.health

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.luckydev.deltarun.DeltaRunApp
import com.luckydev.deltarun.util.DeltaRunLog
import com.luckydev.deltarun.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Triggered daily around 11:00 PM local time to upload any unsynced workouts to Health Connect
 * and reschedule the next day's 11:00 PM sync window.
 */
class DailyHealthSyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        // Always schedule tomorrow's 11:00 PM alarm first.
        DailyHealthSyncScheduler.scheduleDailySyncAt11Pm(appContext)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val app = appContext as? DeltaRunApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val container = app.container
                val sessions = container.historyRepository.allSessions.first()
                container.healthConnectManager.syncPendingAndAllSessionsSuspend(
                    sessions = sessions,
                    forceAllIfNonePending = false
                )
                container.preferencesRepository.setLastDailyHealthSyncEpochMs(System.currentTimeMillis())
                WidgetUpdater.updateAll(appContext)
            } catch (t: Throwable) {
                DeltaRunLog.w("DailyHealthSyncReceiver", "Daily 11 PM Health Connect sync failed", t)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
