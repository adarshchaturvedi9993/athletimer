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
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.util.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LongRunTelemetryWidgetProvider : AppWidgetProvider() {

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
            ACTION_START_LONG_RUN -> {
                val snap = coordinator.engine.snapshot()
                if (snap.status == StopwatchStatus.READY || snap.status == StopwatchStatus.COMPLETED) {
                    coordinator.selectDistance(SprintDistance.LONG_RUN)
                }
                coordinator.startOrResume(fromVolume = false)
                WidgetUpdater.updateAll(context)
            }
            ACTION_PAUSE_LONG_RUN -> {
                coordinator.pause(fromVolume = false)
                WidgetUpdater.updateAll(context)
            }
            ACTION_STOP_LONG_RUN -> {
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
        }
    }

    companion object {
        const val ACTION_START_LONG_RUN = "com.luckydev.stopwatch.widget.ACTION_START_LONG_RUN"
        const val ACTION_PAUSE_LONG_RUN = "com.luckydev.stopwatch.widget.ACTION_PAUSE_LONG_RUN"
        const val ACTION_STOP_LONG_RUN = "com.luckydev.stopwatch.widget.ACTION_STOP_LONG_RUN"
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, LongRunTelemetryWidgetProvider::class.java)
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
            val telemetry = app?.container?.gpsRunTracker?.snapshot()

            val status = snapshot?.status ?: StopwatchStatus.READY
            val elapsedMs = snapshot?.elapsedMs ?: 0L
            val exactMeters = telemetry?.exactMeters ?: 0
            val exactDistanceCm = telemetry?.exactDistanceCm ?: 0L
            val avgPaceSec = telemetry?.avgPaceSecPerKm ?: 0
            val speedKmh = (telemetry?.currentSpeedMps ?: 0f) * 3.6f
            val elevGain = telemetry?.elevationGainMeters ?: 0
            val hasPerm = telemetry?.hasPermission ?: false
            val hasFix = telemetry?.hasFix ?: false

            val views = RemoteViews(context.packageName, R.layout.widget_long_run_telemetry)
            views.setTextViewText(R.id.telemetry_distance_meters, TimeFormatter.formatCentimeterDistance(exactDistanceCm))
            views.setTextViewText(R.id.telemetry_distance_km, TimeFormatter.formatKilometers(exactMeters))
            views.setTextViewText(R.id.telemetry_pace_text, TimeFormatter.formatPace(avgPaceSec))
            views.setTextViewText(R.id.telemetry_speed_text, TimeFormatter.formatSpeedKmh(speedKmh))
            views.setTextViewText(R.id.telemetry_elevation_pill, "+$elevGain m")

            val gpsTag = when {
                !hasPerm -> "TAP TO ENABLE GPS"
                hasFix -> "GPS LOCKED"
                else -> "GPS STANDBY"
            }
            views.setTextViewText(R.id.telemetry_status_text, "${status.name} · $gpsTag")

            when (status) {
                StopwatchStatus.RUNNING -> {
                    views.setViewVisibility(R.id.telemetry_chronometer, View.VISIBLE)
                    views.setViewVisibility(R.id.telemetry_duration_text, View.GONE)
                    views.setChronometer(
                        R.id.telemetry_chronometer,
                        SystemClock.elapsedRealtime() - elapsedMs,
                        null,
                        true
                    )
                    views.setTextViewText(R.id.telemetry_start_pause_btn, "PAUSE")
                    views.setOnClickPendingIntent(
                        R.id.telemetry_start_pause_btn,
                        actionPendingIntent(context, ACTION_PAUSE_LONG_RUN, 202)
                    )
                    views.setViewVisibility(R.id.telemetry_stop_btn, View.VISIBLE)
                    views.setOnClickPendingIntent(
                        R.id.telemetry_stop_btn,
                        actionPendingIntent(context, ACTION_STOP_LONG_RUN, 203)
                    )
                }

                StopwatchStatus.PAUSED -> {
                    views.setChronometer(R.id.telemetry_chronometer, SystemClock.elapsedRealtime(), null, false)
                    views.setViewVisibility(R.id.telemetry_chronometer, View.GONE)
                    views.setViewVisibility(R.id.telemetry_duration_text, View.VISIBLE)
                    views.setTextViewText(
                        R.id.telemetry_duration_text,
                        TimeFormatter.formatDurationCompact(elapsedMs)
                    )
                    views.setTextViewText(R.id.telemetry_start_pause_btn, "RESUME")
                    views.setOnClickPendingIntent(
                        R.id.telemetry_start_pause_btn,
                        actionPendingIntent(context, ACTION_START_LONG_RUN, 201)
                    )
                    views.setViewVisibility(R.id.telemetry_stop_btn, View.VISIBLE)
                    views.setOnClickPendingIntent(
                        R.id.telemetry_stop_btn,
                        actionPendingIntent(context, ACTION_STOP_LONG_RUN, 203)
                    )
                }

                StopwatchStatus.READY, StopwatchStatus.COMPLETED -> {
                    views.setChronometer(R.id.telemetry_chronometer, SystemClock.elapsedRealtime(), null, false)
                    views.setViewVisibility(R.id.telemetry_chronometer, View.GONE)
                    views.setViewVisibility(R.id.telemetry_duration_text, View.VISIBLE)
                    views.setTextViewText(
                        R.id.telemetry_duration_text,
                        if (status == StopwatchStatus.COMPLETED) {
                            TimeFormatter.formatDurationCompact(elapsedMs)
                        } else {
                            "00:00"
                        }
                    )
                    views.setTextViewText(R.id.telemetry_start_pause_btn, "START LONG RUN")
                    views.setOnClickPendingIntent(
                        R.id.telemetry_start_pause_btn,
                        actionPendingIntent(context, ACTION_START_LONG_RUN, 201)
                    )
                    views.setViewVisibility(R.id.telemetry_stop_btn, View.GONE)
                }
            }

            val openLongRunIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_SELECT_DISTANCE, SprintDistance.LONG_RUN.code)
            }
            val openPending = PendingIntent.getActivity(
                context,
                210,
                openLongRunIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.telemetry_header_row, openPending)
            views.setOnClickPendingIntent(R.id.telemetry_metrics_area, openPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun actionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, LongRunTelemetryWidgetProvider::class.java).apply {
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
