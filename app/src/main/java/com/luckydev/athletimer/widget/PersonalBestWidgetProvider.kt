package com.luckydev.athletimer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.luckydev.athletimer.AthletimerApp
import com.luckydev.athletimer.MainActivity
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.navigation.ROUTE_HISTORY
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.util.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PersonalBestWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        updateWidgetsAsync(context, appWidgetManager, appWidgetIds, pendingResult = goAsync())
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_QUICK_START) {
            val app = context.applicationContext as? AthletimerApp ?: return
            app.container.stopwatchCoordinator.startOrResume(fromVolume = false)
            WidgetUpdater.updateAll(context)
        }
    }

    companion object {
        const val ACTION_QUICK_START = "com.luckydev.stopwatch.widget.ACTION_PB_QUICK_START"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, PersonalBestWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            updateWidgetsAsync(context, manager, ids)
        }

        private fun updateWidgetsAsync(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            pendingResult: BroadcastReceiver.PendingResult? = null
        ) {
            val app = context.applicationContext as? AthletimerApp
            if (app == null) {
                pendingResult?.finish()
                return
            }
            val repo = app.container.historyRepository
            scope.launch {
                try {
                    val pb100 = repo.getPersonalBest(SprintDistance.D100M).first()
                    val pb200 = repo.getPersonalBest(SprintDistance.D200M).first()
                    val pb400 = repo.getPersonalBest(SprintDistance.D400M).first()
                    val longest = repo.longestRunSession.first()
                    val count = repo.totalSessionCount.first()

                    for (id in appWidgetIds) {
                        val views = RemoteViews(context.packageName, R.layout.widget_personal_best)
                        views.setTextViewText(
                            R.id.pb_100m_value,
                            pb100?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, true) } ?: "--:--"
                        )
                        views.setTextViewText(
                            R.id.pb_200m_value,
                            pb200?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, true) } ?: "--:--"
                        )
                        views.setTextViewText(
                            R.id.pb_400m_value,
                            pb400?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, true) } ?: "--:--"
                        )
                        views.setTextViewText(
                            R.id.pb_long_value,
                            longest?.let {
                                val meters = it.distanceMeters.coerceAtLeast((it.effectiveDistanceCm / 100L).toInt())
                                TimeFormatter.formatExactMeters(meters)
                            } ?: "0 m"
                        )
                        views.setTextViewText(
                            R.id.pb_total_runs_text,
                            if (count > 0) "$count RECORDED SESSIONS" else "PERSONAL RECORDS"
                        )

                        val startIntent = Intent(context, PersonalBestWidgetProvider::class.java).apply {
                            action = ACTION_QUICK_START
                        }
                        val startPending = PendingIntent.getBroadcast(
                            context,
                            301,
                            startIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.pb_start_run_btn, startPending)

                        val openAppIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra(MainActivity.EXTRA_OPEN_ROUTE, ROUTE_HISTORY)
                        }
                        val openPending = PendingIntent.getActivity(
                            context,
                            300,
                            openAppIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.pb_header_area, openPending)
                        views.setOnClickPendingIntent(R.id.pb_records_area, openPending)

                        appWidgetManager.updateAppWidget(id, views)
                    }
                } finally {
                    pendingResult?.finish()
                }
            }
        }
    }
}
