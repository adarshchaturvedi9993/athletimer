package com.luckydev.athletimer.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.luckydev.athletimer.MainActivity
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.ui.navigation.ROUTE_STATS
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

internal object WidgetProgressRemoteViews {

    private val DAY_VIEW_IDS = intArrayOf(
        R.id.widget_day_0,
        R.id.widget_day_1,
        R.id.widget_day_2,
        R.id.widget_day_3,
        R.id.widget_day_4,
        R.id.widget_day_5,
        R.id.widget_day_6
    )

    fun buildLockedRemoteViews(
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

    fun buildWeeklyGoalViews(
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

        val openIntent = WidgetTelemetryRemoteViews.openAppPendingIntent(context, 4100, SprintDistance.LONG_RUN.code)
        views.setOnClickPendingIntent(R.id.widget_wide_root, openIntent)
        views.setOnClickPendingIntent(R.id.widget_wide_btn_primary, openIntent)
        return views
    }

    fun buildWeeklyStreakViews(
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

        val openIntent = WidgetTelemetryRemoteViews.openAppPendingIntent(context, 4200, openRoute = ROUTE_STATS)
        views.setOnClickPendingIntent(R.id.widget_wide_root, openIntent)
        views.setOnClickPendingIntent(R.id.widget_wide_btn_primary, openIntent)
        return views
    }

    fun buildHydrationViews(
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
            WidgetTelemetryRemoteViews.openAppPendingIntent(context, 4300, openRoute = ROUTE_STATS)
        )
        return views
    }

    fun buildTodayDistanceRunsViews(
        context: Context,
        snapshot: WidgetTelemetrySnapshot
    ): RemoteViews {
        val d = snapshot.dashboard
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val kmDone = d.todayDistanceMeters.coerceAtLeast(0) / 1000.0
        val kmGoal = snapshot.settings.dailyDistanceGoalMeters.coerceAtLeast(500) / 1000.0
        val pct = (d.distanceGoalProgress * 100f).roundToInt().coerceIn(0, 100)

        val views = RemoteViews(context.packageName, R.layout.widget_pro_progress_wide)
        views.setTextViewText(R.id.widget_wide_title, context.getString(R.string.widget_preview_today_dist))
        views.setTextViewText(
            R.id.widget_wide_subtitle,
            context.getString(
                R.string.widget_preview_runs_today_format,
                d.todayWorkoutsCount,
                d.todayActiveMinutes
            )
        )
        views.setTextViewText(R.id.widget_wide_hero_value, String.format(Locale.US, "%.2f km", kmDone))
        views.setTextViewText(R.id.widget_wide_hero_target, String.format(Locale.US, "/ %.1f km target", kmGoal))
        views.setTextViewText(R.id.widget_wide_percent_pill, "$pct%")
        views.setProgressBar(R.id.widget_wide_progress, 100, pct, false)

        views.setViewVisibility(R.id.widget_wide_days_row, View.GONE)
        views.setViewVisibility(R.id.widget_wide_footer_text, View.VISIBLE)
        views.setTextViewText(
            R.id.widget_wide_footer_text,
            context.getString(
                R.string.widget_preview_kcal_today_footer_format,
                nf.format(d.todayCaloriesKcal),
                "${nf.format(d.todaySteps)} steps"
            )
        )

        views.setViewVisibility(R.id.widget_wide_btn_secondary, View.GONE)
        views.setViewVisibility(R.id.widget_wide_btn_primary, View.VISIBLE)
        views.setTextViewText(R.id.widget_wide_btn_primary, context.getString(R.string.widget_preview_action_run))

        val openIntent = WidgetTelemetryRemoteViews.openAppPendingIntent(context, 4310, SprintDistance.LONG_RUN.code)
        views.setOnClickPendingIntent(R.id.widget_wide_root, openIntent)
        views.setOnClickPendingIntent(R.id.widget_wide_btn_primary, openIntent)
        return views
    }

    fun buildTodayStepsBurnViews(
        context: Context,
        snapshot: WidgetTelemetrySnapshot
    ): RemoteViews {
        val d = snapshot.dashboard
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val steps = d.todaySteps
        val goal = snapshot.settings.dailyStepsGoal.coerceAtLeast(1)
        val pct = (d.stepsGoalProgress * 100f).roundToInt().coerceIn(0, 100)
        val distMeters = d.todayDistanceMeters.coerceAtLeast(0)
        val distStr = if (distMeters >= 1000) {
            String.format(Locale.US, "%.2f km", distMeters / 1000.0)
        } else {
            "$distMeters m"
        }

        return buildCompactViews(
            context = context,
            requestCode = 4406,
            title = context.getString(R.string.widget_preview_today_steps),
            badge = "$pct%",
            eyebrow = context.getString(
                R.string.widget_preview_runs_today_format,
                d.todayWorkoutsCount,
                d.todayActiveMinutes
            ),
            value = nf.format(steps),
            subtitle = context.getString(R.string.widget_preview_of_goal_format, nf.format(goal)),
            progressPct = pct,
            footer = context.getString(
                R.string.widget_preview_kcal_today_footer_format,
                nf.format(d.todayCaloriesKcal),
                distStr
            )
        )
    }

    fun buildDailyStepsViews(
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

    fun buildCaloriesViews(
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

    fun buildRelativeEffortViews(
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

    fun buildElevationViews(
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

    fun buildAchievementsViews(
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
            WidgetTelemetryRemoteViews.openAppPendingIntent(context, requestCode, openRoute = openRoute)
        )
        return views
    }
}
