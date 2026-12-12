package com.luckydev.athletimer.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.luckydev.athletimer.MainActivity
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.navigation.ROUTE_HISTORY
import com.luckydev.athletimer.ui.navigation.ROUTE_HOME
import com.luckydev.athletimer.ui.navigation.ROUTE_STATS
import com.luckydev.athletimer.util.TimeFormatter
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

internal object WidgetTelemetryRemoteViews {

    fun openAppPendingIntent(
        context: Context,
        requestCode: Int,
        distanceCode: String? = null,
        openRoute: String? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (distanceCode != null) {
                putExtra(MainActivity.EXTRA_SELECT_DISTANCE, distanceCode)
            }
            if (openRoute != null) {
                putExtra(MainActivity.EXTRA_OPEN_ROUTE, openRoute)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildRacePredictorViews(
        context: Context,
        snapshot: WidgetTelemetrySnapshot
    ): RemoteViews {
        val rp = snapshot.dashboard.runningProgress
        val pred5k = rp.racePredictions5k10k.firstOrNull { it.distanceLabel == "5K" }
        val pred10k = rp.racePredictions5k10k.firstOrNull { it.distanceLabel == "10K" }
        val analytics = snapshot.dashboard.analyticsSummary

        return build4CellViews(
            context = context,
            requestCode = 4501,
            title = "5K & 10K PREDICTOR",
            subtitle = "BASED ON ${analytics.totalSessions} RECORDED RUNS",
            ctaText = "OPEN",
            c1Label = "5K EST",
            c1Value = pred5k?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: "--:--",
            c1Sub = pred5k?.let { "${TimeFormatter.formatPace(it.paceSecPerKm)}/km" } ?: "Need 200m+",
            c2Label = "10K EST",
            c2Value = pred10k?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: "--:--",
            c2Sub = pred10k?.let { "${TimeFormatter.formatPace(it.paceSecPerKm)}/km" } ?: "Need 200m+",
            c3Label = "VO2MAX",
            c3Value = if (analytics.estimatedVo2Max > 0) "${analytics.estimatedVo2Max}" else "--",
            c3Sub = "ml/kg/min",
            c4Label = "FORM",
            c4Value = "${analytics.consistencyScore}",
            c4Sub = "/100 score",
            openRoute = ROUTE_STATS
        )
    }

    fun buildRoadPrsViews(
        context: Context,
        snapshot: WidgetTelemetrySnapshot
    ): RemoteViews {
        val totalRuns = snapshot.sessions.size
        return build4CellViews(
            context = context,
            requestCode = 4502,
            title = "ROAD & DISTANCE PRS",
            subtitle = "$totalRuns TOTAL SESSIONS RECORDED",
            ctaText = "HISTORY",
            c1Label = "1K PR",
            c1Value = snapshot.best1kText,
            c1Sub = "prorated",
            c2Label = "5K PR",
            c2Value = snapshot.best5kText,
            c2Sub = "best effort",
            c3Label = "10K PR",
            c3Value = snapshot.best10kText,
            c3Sub = "best effort",
            c4Label = "LONGEST",
            c4Value = snapshot.longestRunText,
            c4Sub = "max distance",
            openRoute = ROUTE_HISTORY
        )
    }

    fun buildCadenceSpeedViews(
        context: Context,
        snapshot: WidgetTelemetrySnapshot
    ): RemoteViews {
        val d = snapshot.dashboard
        val paceStr = if (d.avgPaceSecPerKm > 0) TimeFormatter.formatPace(d.avgPaceSecPerKm) else "--:--"
        val peakStr = if (d.peakSpeedKmh > 0.1f) String.format(Locale.US, "%.1f", d.peakSpeedKmh) else "0.0"
        val cadStr = if (d.avgCadenceSpm > 0) "${d.avgCadenceSpm}" else "--"

        return build4CellViews(
            context = context,
            requestCode = 4503,
            title = "CADENCE & SPEED",
            subtitle = "7-DAY ATHLETE BIOMECHANICS",
            ctaText = "RUN",
            c1Label = "AVG PACE",
            c1Value = paceStr,
            c1Sub = "/km",
            c2Label = "TOP SPEED",
            c2Value = peakStr,
            c2Sub = "km/h",
            c3Label = "CADENCE",
            c3Value = cadStr,
            c3Sub = "spm",
            c4Label = "7D RUNS",
            c4Value = "${d.periodWorkoutsCount}",
            c4Sub = "${d.activeStreakDays}d streak"
        )
    }

    fun buildRecoveryVitalsViews(
        context: Context,
        snapshot: WidgetTelemetrySnapshot
    ): RemoteViews {
        val hc = snapshot.healthState
        val rhr = if (hc.latestRestingHeartRateBpm > 0) "${hc.latestRestingHeartRateBpm}" else "--"
        val sleepHrs = hc.lastNightSleepMinutes / 60
        val sleepRem = hc.lastNightSleepMinutes % 60
        val sleepStr = if (hc.lastNightSleepMinutes > 0) "${sleepHrs}h${sleepRem}m" else "--"
        val avgHr = if (hc.todayAvgHeartRateBpm > 0) "${hc.todayAvgHeartRateBpm}" else "--"
        val weightStr = if (hc.latestWeightKg > 1f) String.format(Locale.US, "%.1f", hc.latestWeightKg) else "--"

        return build4CellViews(
            context = context,
            requestCode = 4504,
            title = "RECOVERY & VITALS",
            subtitle = if (hc.hasAnyReadPermission) "HEALTH CONNECT LIVE" else "TAP TO CONNECT HEALTH",
            ctaText = "STATS",
            c1Label = "REST HR",
            c1Value = rhr,
            c1Sub = "bpm",
            c2Label = "SLEEP",
            c2Value = sleepStr,
            c2Sub = "last night",
            c3Label = "AVG HR",
            c3Value = avgHr,
            c3Sub = "today bpm",
            c4Label = "WEIGHT",
            c4Value = weightStr,
            c4Sub = "kg",
            openRoute = ROUTE_STATS
        )
    }

    fun buildLastRunViews(
        context: Context,
        snapshot: WidgetTelemetrySnapshot
    ): RemoteViews {
        val s = snapshot.lastSession
        if (s == null) {
            return build4CellViews(
                context = context,
                requestCode = 4505,
                title = "LATEST RUN",
                subtitle = "NO RUNS RECORDED YET",
                ctaText = "START",
                c1Label = "DISTANCE",
                c1Value = "0 m",
                c1Sub = "ready",
                c2Label = "TIME",
                c2Value = "00:00",
                c2Sub = "elapsed",
                c3Label = "PACE",
                c3Value = "--:--",
                c3Sub = "/km",
                c4Label = "BURN",
                c4Value = "0",
                c4Sub = "kcal"
            )
        }
        val meters = AthletimerWidgetCatalog.effectiveMeters(s)
        val distStr = if (meters >= 1000) String.format(Locale.US, "%.2f km", meters / 1000.0) else "$meters m"
        val timeStr = TimeFormatter.formatDurationCompact(s.elapsedTimeMs)
        val paceStr = if (s.avgPaceSecPerKm > 0) TimeFormatter.formatPace(s.avgPaceSecPerKm) else "--:--"
        val cal = s.caloriesKcal.coerceAtLeast(((meters / 1000.0) * 65).roundToInt())
        val dateStr = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(s.sessionTimestamp))

        return build4CellViews(
            context = context,
            requestCode = 4505,
            title = "LATEST · ${s.distance.code}",
            subtitle = dateStr.uppercase(),
            ctaText = "OPEN",
            c1Label = "DISTANCE",
            c1Value = distStr,
            c1Sub = if (snapshot.lastSessionIsPersonalBest) "PR!" else "recorded",
            c2Label = "DURATION",
            c2Value = timeStr,
            c2Sub = "elapsed",
            c3Label = "AVG PACE",
            c3Value = paceStr,
            c3Sub = "/km",
            c4Label = "ENERGY",
            c4Value = "$cal",
            c4Sub = "+${s.elevationGainMeters}m",
            openRoute = ROUTE_HISTORY
        )
    }

    fun buildTodaySummaryViews(
        context: Context,
        snapshot: WidgetTelemetrySnapshot
    ): RemoteViews {
        val d = snapshot.dashboard
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val distMeters = d.todayDistanceMeters.coerceAtLeast(0)
        val distStr = if (distMeters >= 1000) {
            String.format(Locale.US, "%.2f km", distMeters / 1000.0)
        } else {
            "$distMeters m"
        }
        val stepsPct = (d.stepsGoalProgress * 100f).roundToInt().coerceIn(0, 100)
        val distPct = (d.distanceGoalProgress * 100f).roundToInt().coerceIn(0, 100)

        return build4CellViews(
            context = context,
            requestCode = 4506,
            title = context.getString(R.string.widget_preview_today_summary),
            subtitle = context.getString(
                R.string.widget_preview_runs_today_format,
                d.todayWorkoutsCount,
                d.todayActiveMinutes
            ),
            ctaText = context.getString(R.string.widget_preview_action_stats),
            c1Label = context.getString(R.string.widget_preview_today_steps),
            c1Value = nf.format(d.todaySteps),
            c1Sub = "$stepsPct% goal",
            c2Label = context.getString(R.string.widget_preview_today_dist),
            c2Value = distStr,
            c2Sub = "$distPct% goal",
            c3Label = context.getString(R.string.widget_preview_today_runs),
            c3Value = "${d.todayWorkoutsCount}",
            c3Sub = "${d.todayActiveMinutes} min",
            c4Label = context.getString(R.string.widget_preview_today_cal),
            c4Value = nf.format(d.todayCaloriesKcal),
            c4Sub = context.getString(R.string.unit_kcal_short),
            openRoute = ROUTE_STATS
        )
    }

    private fun build4CellViews(
        context: Context,
        requestCode: Int,
        title: String,
        subtitle: String,
        ctaText: String,
        c1Label: String,
        c1Value: String,
        c1Sub: String,
        c2Label: String,
        c2Value: String,
        c2Sub: String,
        c3Label: String,
        c3Value: String,
        c3Sub: String,
        c4Label: String,
        c4Value: String,
        c4Sub: String,
        openRoute: String = ROUTE_HOME
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_pro_4cell)
        views.setTextViewText(R.id.widget_4cell_title, title)
        views.setTextViewText(R.id.widget_4cell_subtitle, subtitle)
        views.setTextViewText(R.id.widget_4cell_cta_btn, ctaText)

        views.setTextViewText(R.id.widget_cell1_label, c1Label)
        views.setTextViewText(R.id.widget_cell1_value, c1Value)
        views.setTextViewText(R.id.widget_cell1_sub, c1Sub)

        views.setTextViewText(R.id.widget_cell2_label, c2Label)
        views.setTextViewText(R.id.widget_cell2_value, c2Value)
        views.setTextViewText(R.id.widget_cell2_sub, c2Sub)

        views.setTextViewText(R.id.widget_cell3_label, c3Label)
        views.setTextViewText(R.id.widget_cell3_value, c3Value)
        views.setTextViewText(R.id.widget_cell3_sub, c3Sub)

        views.setTextViewText(R.id.widget_cell4_label, c4Label)
        views.setTextViewText(R.id.widget_cell4_value, c4Value)
        views.setTextViewText(R.id.widget_cell4_sub, c4Sub)

        val openIntent = openAppPendingIntent(context, requestCode, openRoute = openRoute)
        views.setOnClickPendingIntent(R.id.widget_4cell_root, openIntent)
        views.setOnClickPendingIntent(R.id.widget_4cell_cta_btn, openIntent)
        return views
    }
}
