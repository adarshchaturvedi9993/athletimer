package com.luckydev.athletimer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.luckydev.athletimer.AthletimerApp
import com.luckydev.athletimer.MainActivity
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.util.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AthletimerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val app = context.applicationContext as? AthletimerApp ?: return
        val coordinator = app.container.stopwatchCoordinator

        when (intent.action) {
            ACTION_START_OR_RESUME -> {
                coordinator.startOrResume(fromVolume = false)
                WidgetUpdater.updateAll(context)
            }
            ACTION_PAUSE -> {
                coordinator.pause(fromVolume = false)
                WidgetUpdater.updateAll(context)
            }
            ACTION_STOP -> {
                val saveJob = coordinator.requestStop(fromVolume = false, respectConfirmation = false)
                WidgetUpdater.updateAll(context)
                if (saveJob != null) {
                    val pendingResult = goAsync()
                    receiverScope.launch {
                        try {
                            saveJob.join()
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
            ACTION_CYCLE_DISTANCE -> {
                coordinator.cycleDistanceFromWidget()
                WidgetUpdater.updateAll(context)
            }
        }
    }

    companion object {
        const val ACTION_START_OR_RESUME = "com.luckydev.stopwatch.widget.ACTION_START_OR_RESUME"
        const val ACTION_PAUSE = "com.luckydev.stopwatch.widget.ACTION_PAUSE"
        const val ACTION_STOP = "com.luckydev.stopwatch.widget.ACTION_STOP"
        const val ACTION_CYCLE_DISTANCE = "com.luckydev.stopwatch.widget.ACTION_CYCLE_DISTANCE"
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, AthletimerWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val app = context.applicationContext as? AthletimerApp
            val snapshot = app?.container?.stopwatchEngine?.snapshot()
            val status = snapshot?.status ?: StopwatchStatus.READY
            val distanceCode = snapshot?.distance?.code ?: "100M"
            val elapsedMs = snapshot?.elapsedMs ?: 0L

            val views = RemoteViews(context.packageName, R.layout.widget_athletimer)
            views.setTextViewText(R.id.widget_distance_chip, distanceCode)
            views.setTextViewText(R.id.widget_status_text, status.name)

            when (status) {
                StopwatchStatus.RUNNING -> {
                    views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_time_text, View.GONE)
                    val base = SystemClock.elapsedRealtime() - elapsedMs
                    views.setChronometer(R.id.widget_chronometer, base, null, true)

                    views.setTextViewText(R.id.widget_start_pause_btn, "PAUSE")
                    views.setOnClickPendingIntent(
                        R.id.widget_start_pause_btn,
                        actionPendingIntent(context, ACTION_PAUSE, 102)
                    )
                    views.setViewVisibility(R.id.widget_stop_btn, View.VISIBLE)
                    views.setOnClickPendingIntent(
                        R.id.widget_stop_btn,
                        actionPendingIntent(context, ACTION_STOP, 103)
                    )
                }

                StopwatchStatus.PAUSED -> {
                    views.setChronometer(R.id.widget_chronometer, SystemClock.elapsedRealtime(), null, false)
                    views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                    views.setViewVisibility(R.id.widget_time_text, View.VISIBLE)
                    views.setTextViewText(R.id.widget_time_text, TimeFormatter.formatStopwatch(elapsedMs, true))

                    views.setTextViewText(R.id.widget_start_pause_btn, "RESUME")
                    views.setOnClickPendingIntent(
                        R.id.widget_start_pause_btn,
                        actionPendingIntent(context, ACTION_START_OR_RESUME, 101)
                    )
                    views.setViewVisibility(R.id.widget_stop_btn, View.VISIBLE)
                    views.setOnClickPendingIntent(
                        R.id.widget_stop_btn,
                        actionPendingIntent(context, ACTION_STOP, 103)
                    )
                }

                StopwatchStatus.READY, StopwatchStatus.COMPLETED -> {
                    views.setChronometer(R.id.widget_chronometer, SystemClock.elapsedRealtime(), null, false)
                    views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                    views.setViewVisibility(R.id.widget_time_text, View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_time_text,
                        if (status == StopwatchStatus.COMPLETED) {
                            TimeFormatter.formatStopwatch(elapsedMs, true)
                        } else {
                            "00:00.00"
                        }
                    )

                    views.setTextViewText(R.id.widget_start_pause_btn, "START RUN")
                    views.setOnClickPendingIntent(
                        R.id.widget_start_pause_btn,
                        actionPendingIntent(context, ACTION_START_OR_RESUME, 101)
                    )
                    views.setViewVisibility(R.id.widget_stop_btn, View.GONE)
                }
            }

            // Distance chip cycles 100M / 200M / 400M when ready/completed
            views.setOnClickPendingIntent(
                R.id.widget_distance_chip,
                actionPendingIntent(context, ACTION_CYCLE_DISTANCE, 104)
            )

            // Tapping the timer area opens the full Athletimer app
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_timer_area, openAppPending)
            views.setOnClickPendingIntent(R.id.widget_header_row, openAppPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun actionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, AthletimerWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
