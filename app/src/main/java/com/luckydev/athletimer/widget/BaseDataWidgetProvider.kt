package com.luckydev.athletimer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.luckydev.athletimer.AthletimerApp
import com.luckydev.athletimer.MainActivity
import com.luckydev.athletimer.R
import com.luckydev.athletimer.config.FeatureFlags
import com.luckydev.athletimer.ui.navigation.ROUTE_HISTORY
import com.luckydev.athletimer.ui.navigation.ROUTE_HOME
import com.luckydev.athletimer.ui.navigation.ROUTE_STATS
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.util.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

abstract class BaseDataWidgetProvider(
    private val specId: String
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        scope.launch {
            try {
                updateIds(context, appWidgetManager, appWidgetIds, specId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val DAY_VIEW_IDS = intArrayOf(
            R.id.widget_day_0,
            R.id.widget_day_1,
            R.id.widget_day_2,
            R.id.widget_day_3,
            R.id.widget_day_4,
            R.id.widget_day_5,
            R.id.widget_day_6
        )

        fun updateForProvider(
            context: Context,
            providerClass: Class<out AppWidgetProvider>,
            specId: String
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
            if (ids.isEmpty()) return
            scope.launch {
                updateIds(context, manager, ids, specId)
            }
        }

        private suspend fun updateIds(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            specId: String
        ) {
            val app = context.applicationContext as? AthletimerApp ?: return
            val spec = AthletimerWidgetCatalog.findById(specId) ?: return
            val snapshot = AthletimerWidgetCatalog.loadTelemetrySnapshot(app)
            for (widgetId in appWidgetIds) {
                val views = buildRemoteViews(context, spec, snapshot)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        fun buildRemoteViews(
            context: Context,
            spec: AthletimerWidgetSpec,
            snapshot: WidgetTelemetrySnapshot
        ): RemoteViews {
            val isEnabled = FeatureFlags.isWidgetEnabled(spec.id)
            val isUnlocked = isEnabled && AthletimerWidgetCatalog.isWidgetUnlocked(spec, snapshot.unlockedProWidgetIds)
            if (!isUnlocked) {
                return buildLockedRemoteViews(context, spec)
            }

            return when (spec.id) {
                AthletimerWidgetCatalog.ID_WEEKLY_GOAL -> buildWeeklyGoalViews(context, snapshot)
                AthletimerWidgetCatalog.ID_WEEKLY_STREAK -> buildWeeklyStreakViews(context, snapshot)
                AthletimerWidgetCatalog.ID_HYDRATION -> buildHydrationViews(context, snapshot)

                AthletimerWidgetCatalog.ID_DAILY_STEPS -> buildDailyStepsViews(context, snapshot)
                AthletimerWidgetCatalog.ID_CALORIES_BURN -> buildCaloriesViews(context, snapshot)
                AthletimerWidgetCatalog.ID_RELATIVE_EFFORT -> buildRelativeEffortViews(context, snapshot)
                AthletimerWidgetCatalog.ID_ELEVATION_CLIMB -> buildElevationViews(context, snapshot)
                AthletimerWidgetCatalog.ID_ACHIEVEMENTS -> buildAchievementsViews(context, snapshot)

                AthletimerWidgetCatalog.ID_RACE_PREDICTOR -> buildRacePredictorViews(context, snapshot)
                AthletimerWidgetCatalog.ID_ROAD_PRS -> buildRoadPrsViews(context, snapshot)
                AthletimerWidgetCatalog.ID_CADENCE_SPEED -> buildCadenceSpeedViews(context, snapshot)
                AthletimerWidgetCatalog.ID_RECOVERY_VITALS -> buildRecoveryVitalsViews(context, snapshot)
                AthletimerWidgetCatalog.ID_LAST_RUN -> buildLastRunViews(context, snapshot)
                else -> buildLockedRemoteViews(context, spec)
            }
        }

        private fun buildLockedRemoteViews(
            context: Context,
            spec: AthletimerWidgetSpec
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_pro_locked)
            views.setTextViewText(R.id.widget_locked_title, context.getString(spec.titleRes))
            views.setTextViewText(R.id.widget_locked_desc, context.getString(spec.descriptionRes))

            val unlockIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_UNLOCK_WIDGET_ID, spec.id)
            }
            val pending = PendingIntent.getActivity(
                context,
                5000 + spec.id.hashCode().and(0x0FFF),
                unlockIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_locked_root, pending)
            views.setOnClickPendingIntent(R.id.widget_locked_unlock_btn, pending)
            return views
        }

        private fun openAppPendingIntent(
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

        private fun buildWeeklyGoalViews(
            context: Context,
            snapshot: WidgetTelemetrySnapshot
        ): RemoteViews {
            val progress = snapshot.dashboard.runningProgress
            val kmDone = progress.weeklyDistanceMeters / 1000.0
            val kmGoal = progress.weeklyDistanceGoalMeters / 1000.0
            val pct = (progress.weeklyDistanceProgress * 100f).roundToInt().coerceIn(0, 100)

            val views = RemoteViews(context.packageName, R.layout.widget_pro_progress_wide)
            views.setTextViewText(R.id.widget_wide_title, "WEEKLY GOAL")
            views.setTextViewText(
                R.id.widget_wide_subtitle,
                "${progress.weeklyRunsCompleted}/${progress.weeklyRunsGoal} RUNS THIS WEEK"
            )
            views.setTextViewText(R.id.widget_wide_hero_value, String.format(Locale.US, "%.1f km", kmDone))
            views.setTextViewText(R.id.widget_wide_hero_target, String.format(Locale.US, "/ %.1f km target", kmGoal))
            views.setTextViewText(R.id.widget_wide_percent_pill, "$pct%")
            views.setProgressBar(R.id.widget_wide_progress, 100, pct, false)

            views.setViewVisibility(R.id.widget_wide_btn_secondary, View.GONE)
            views.setViewVisibility(R.id.widget_wide_btn_primary, View.VISIBLE)
            views.setTextViewText(R.id.widget_wide_btn_primary, "RUN")
            views.setViewVisibility(R.id.widget_wide_days_row, View.VISIBLE)
            views.setViewVisibility(R.id.widget_wide_footer_text, View.GONE)

            val days = progress.currentWeek?.dailyEntries.orEmpty()
            val letters = listOf("M", "T", "W", "T", "F", "S", "S")
            for (i in DAY_VIEW_IDS.indices) {
                val entry = days.getOrNull(i)
                val active = (entry?.runsCount ?: 0) > 0 || (entry?.distanceMeters ?: 0) >= 500
                views.setTextViewText(DAY_VIEW_IDS[i], entry?.dayLetter ?: letters[i])
                views.setInt(
                    DAY_VIEW_IDS[i],
                    "setBackgroundResource",
                    if (active) R.drawable.widget_pill_day_active else R.drawable.widget_pill_day_idle
                )
                views.setTextColor(
                    DAY_VIEW_IDS[i],
                    Color.parseColor(if (active) "#FBF7F0" else "#6E474F")
                )
            }

            val openIntent = openAppPendingIntent(context, 4100, SprintDistance.LONG_RUN.code)
            views.setOnClickPendingIntent(R.id.widget_wide_root, openIntent)
            views.setOnClickPendingIntent(R.id.widget_wide_btn_primary, openIntent)
            return views
        }

        private fun buildWeeklyStreakViews(
            context: Context,
            snapshot: WidgetTelemetrySnapshot
        ): RemoteViews {
            val progress = snapshot.dashboard.runningProgress
            val streakWks = progress.weeklyStreakCount
            val bestWks = progress.longestWeeklyStreak
            val activeMonthDays = progress.monthDots.count { it.isActive }
            val pct = if (bestWks > 0) ((streakWks.toFloat() / bestWks) * 100f).roundToInt().coerceIn(0, 100) else 0

            val views = RemoteViews(context.packageName, R.layout.widget_pro_progress_wide)
            views.setTextViewText(R.id.widget_wide_title, "WEEKLY STREAK")
            views.setTextViewText(R.id.widget_wide_subtitle, "${progress.monthLabel.uppercase()} · $activeMonthDays ACTIVE DAYS")
            views.setTextViewText(R.id.widget_wide_hero_value, "$streakWks WK${if (streakWks == 1) "" else "S"}")
            views.setTextViewText(R.id.widget_wide_hero_target, "Best streak: $bestWks wks")
            views.setTextViewText(R.id.widget_wide_percent_pill, "$activeMonthDays DAYS")
            views.setProgressBar(R.id.widget_wide_progress, 100, pct, false)

            views.setViewVisibility(R.id.widget_wide_btn_secondary, View.GONE)
            views.setViewVisibility(R.id.widget_wide_btn_primary, View.VISIBLE)
            views.setTextViewText(R.id.widget_wide_btn_primary, "STATS")
            views.setViewVisibility(R.id.widget_wide_days_row, View.VISIBLE)
            views.setViewVisibility(R.id.widget_wide_footer_text, View.GONE)

            val days = progress.currentWeek?.dailyEntries.orEmpty()
            val letters = listOf("M", "T", "W", "T", "F", "S", "S")
            for (i in DAY_VIEW_IDS.indices) {
                val entry = days.getOrNull(i)
                val active = (entry?.runsCount ?: 0) > 0 || (entry?.distanceMeters ?: 0) > 0
                views.setTextViewText(DAY_VIEW_IDS[i], entry?.dayLetter ?: letters[i])
                views.setInt(
                    DAY_VIEW_IDS[i],
                    "setBackgroundResource",
                    if (active) R.drawable.widget_pill_day_active else R.drawable.widget_pill_day_idle
                )
                views.setTextColor(
                    DAY_VIEW_IDS[i],
                    Color.parseColor(if (active) "#FBF7F0" else "#6E474F")
                )
            }

            val openIntent = openAppPendingIntent(context, 4200, openRoute = ROUTE_STATS)
            views.setOnClickPendingIntent(R.id.widget_wide_root, openIntent)
            views.setOnClickPendingIntent(R.id.widget_wide_btn_primary, openIntent)
            return views
        }

        private fun buildHydrationViews(
            context: Context,
            snapshot: WidgetTelemetrySnapshot
        ): RemoteViews {
            val logged = snapshot.todayHydrationMl
            val goal = snapshot.settings.dailyHydrationGoalMl.coerceAtLeast(500)
            val pct = ((logged.toFloat() / goal) * 100f).roundToInt().coerceIn(0, 100)
            val remaining = (goal - logged).coerceAtLeast(0)

            val views = RemoteViews(context.packageName, R.layout.widget_pro_progress_wide)
            views.setTextViewText(R.id.widget_wide_title, "HYDRATION")
            views.setTextViewText(R.id.widget_wide_subtitle, "TODAY FLUID INTAKE")
            views.setTextViewText(R.id.widget_wide_hero_value, "$logged ml")
            views.setTextViewText(R.id.widget_wide_hero_target, "/ $goal ml goal")
            views.setTextViewText(R.id.widget_wide_percent_pill, "$pct%")
            views.setProgressBar(R.id.widget_wide_progress, 100, pct, false)

            views.setViewVisibility(R.id.widget_wide_days_row, View.GONE)
            views.setViewVisibility(R.id.widget_wide_footer_text, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_wide_footer_text,
                if (remaining == 0) "Daily hydration goal reached!" else "$remaining ml remaining today"
            )

            views.setViewVisibility(R.id.widget_wide_btn_secondary, View.VISIBLE)
            views.setTextViewText(R.id.widget_wide_btn_secondary, "+250 ML")
            views.setViewVisibility(R.id.widget_wide_btn_primary, View.VISIBLE)
            views.setTextViewText(R.id.widget_wide_btn_primary, "+500 ML")

            val add250 = PendingIntent.getBroadcast(
                context,
                4301,
                Intent(context, HydrationWidgetProvider::class.java).apply {
                    action = HydrationWidgetProvider.ACTION_ADD_250ML
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val add500 = PendingIntent.getBroadcast(
                context,
                4302,
                Intent(context, HydrationWidgetProvider::class.java).apply {
                    action = HydrationWidgetProvider.ACTION_ADD_500ML
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_wide_btn_secondary, add250)
            views.setOnClickPendingIntent(R.id.widget_wide_btn_primary, add500)
            views.setOnClickPendingIntent(
                R.id.widget_wide_root,
                openAppPendingIntent(context, 4300, openRoute = ROUTE_STATS)
            )
            return views
        }

        private fun buildDailyStepsViews(
            context: Context,
            snapshot: WidgetTelemetrySnapshot
        ): RemoteViews {
            val steps = snapshot.dashboard.todaySteps
            val goal = snapshot.settings.dailyStepsGoal.coerceAtLeast(1)
            val pct = (snapshot.dashboard.stepsGoalProgress * 100f).roundToInt().coerceIn(0, 100)
            val nf = NumberFormat.getIntegerInstance(Locale.US)
            return buildCompactViews(
                context = context,
                requestCode = 4401,
                title = "DAILY STEPS",
                badge = "$pct%",
                eyebrow = "TODAY STEPS",
                value = nf.format(steps),
                subtitle = "of ${nf.format(goal)} goal",
                progressPct = pct,
                footer = "7D TOTAL: ${nf.format(snapshot.dashboard.periodSteps)}"
            )
        }

        private fun buildCaloriesViews(
            context: Context,
            snapshot: WidgetTelemetrySnapshot
        ): RemoteViews {
            val kcal = snapshot.dashboard.todayCaloriesKcal
            val goal = snapshot.settings.dailyCaloriesGoalKcal.coerceAtLeast(1)
            val pct = (snapshot.dashboard.caloriesGoalProgress * 100f).roundToInt().coerceIn(0, 100)
            return buildCompactViews(
                context = context,
                requestCode = 4402,
                title = "CALORIES BURN",
                badge = "$pct%",
                eyebrow = "TODAY KCAL",
                value = "$kcal",
                subtitle = "of $goal kcal goal",
                progressPct = pct,
                footer = "${snapshot.dashboard.todayActiveMinutes} MIN ACTIVE · 7D ${snapshot.dashboard.periodCaloriesKcal}"
            )
        }

        private fun buildRelativeEffortViews(
            context: Context,
            snapshot: WidgetTelemetrySnapshot
        ): RemoteViews {
            val rp = snapshot.dashboard.runningProgress
            val delta = rp.effortDeltaPercent
            val deltaStr = when {
                delta == null -> "WEEKLY LOAD"
                delta >= 0 -> "+$delta% vs last wk"
                else -> "$delta% vs last wk"
            }
            val pct = ((rp.currentWeekEffort / 200f) * 100f).roundToInt().coerceIn(0, 100)
            return buildCompactViews(
                context = context,
                requestCode = 4403,
                title = "RELATIVE EFFORT",
                badge = if (delta != null) "${if (delta >= 0) "+" else ""}$delta%" else "SCORE",
                eyebrow = "THIS WEEK",
                value = "${rp.currentWeekEffort}",
                subtitle = deltaStr,
                progressPct = pct,
                footer = "PREV WEEK: ${rp.previousWeekEffort} EFFORT"
            )
        }

        private fun buildElevationViews(
            context: Context,
            snapshot: WidgetTelemetrySnapshot
        ): RemoteViews {
            val weekElev = snapshot.dashboard.periodElevationGainMeters
            val todayElev = snapshot.dashboard.todayElevationGainMeters
            val pct = ((weekElev / 500f) * 100f).roundToInt().coerceIn(0, 100)
            return buildCompactViews(
                context = context,
                requestCode = 4404,
                title = "ELEVATION CLIMB",
                badge = "+$todayElev m",
                eyebrow = "7-DAY GAIN",
                value = "+$weekElev m",
                subtitle = "Today +$todayElev m climbed",
                progressPct = pct,
                footer = "${snapshot.dashboard.periodWorkoutsCount} WORKOUTS IN 7D"
            )
        }

        private fun buildAchievementsViews(
            context: Context,
            snapshot: WidgetTelemetrySnapshot
        ): RemoteViews {
            val rp = snapshot.dashboard.runningProgress
            val unlocked = rp.unlockedAchievementsCount
            val total = rp.achievements.size.coerceAtLeast(1)
            val pct = ((unlocked.toFloat() / total) * 100f).roundToInt().coerceIn(0, 100)
            val nextBadge = rp.achievements.firstOrNull { !it.isUnlocked } ?: rp.achievements.lastOrNull()
            return buildCompactViews(
                context = context,
                requestCode = 4405,
                title = "ACHIEVEMENTS",
                badge = "$pct%",
                eyebrow = "UNLOCKED BADGES",
                value = "$unlocked / $total",
                subtitle = nextBadge?.title ?: "Track Milestones",
                progressPct = pct,
                footer = nextBadge?.currentText ?: "All badges tracked locally"
            )
        }

        private fun buildCompactViews(
            context: Context,
            requestCode: Int,
            title: String,
            badge: String,
            eyebrow: String,
            value: String,
            subtitle: String,
            progressPct: Int,
            footer: String,
            openRoute: String = ROUTE_STATS
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_pro_compact)
            views.setTextViewText(R.id.widget_compact_title, title)
            views.setTextViewText(R.id.widget_compact_badge, badge)
            views.setTextViewText(R.id.widget_compact_eyebrow, eyebrow)
            views.setTextViewText(R.id.widget_compact_value, value)
            views.setTextViewText(R.id.widget_compact_subtitle, subtitle)
            views.setProgressBar(R.id.widget_compact_progress, 100, progressPct.coerceIn(0, 100), false)
            views.setTextViewText(R.id.widget_compact_footer, footer)
            views.setOnClickPendingIntent(
                R.id.widget_compact_root,
                openAppPendingIntent(context, requestCode, openRoute = openRoute)
            )
            return views
        }

        private fun buildRacePredictorViews(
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

        private fun buildRoadPrsViews(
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

        private fun buildCadenceSpeedViews(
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

        private fun buildRecoveryVitalsViews(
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

        private fun buildLastRunViews(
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
}
