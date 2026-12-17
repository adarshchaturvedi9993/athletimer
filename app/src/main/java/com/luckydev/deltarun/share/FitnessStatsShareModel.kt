package com.luckydev.deltarun.share

import android.content.Context
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.FitnessDashboardUiModel
import com.luckydev.deltarun.health.DailyFitnessBucket
import com.luckydev.deltarun.health.StatsTimeframe
import java.text.NumberFormat
import java.util.Locale

data class FitnessStatsShareData(
    val timeframe: StatsTimeframe,
    val isHealthConnectLive: Boolean,
    val steps: Long,
    val distanceMeters: Long,
    val caloriesKcal: Int,
    val activeMinutes: Int,
    val workoutsCount: Int,
    val elevationGainMeters: Int,
    val stepsGoalProgress: Float,
    val distanceGoalProgress: Float,
    val caloriesGoalProgress: Float,
    val activeMinutesGoalProgress: Float,
    val avgPaceSecPerKm: Int,
    val peakSpeedKmh: Float,
    val activeStreakDays: Int,
    val estimatedVo2Max: Int,
    val fitnessTier: String,
    val chartBuckets: List<DailyFitnessBucket>,
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun defaultHeadline(): String = when (timeframe) {
        StatsTimeframe.TODAY -> "DAILY FITNESS SNAPSHOT"
        StatsTimeframe.WEEK_7D -> "7-DAY TRAINING PULSE"
        StatsTimeframe.MONTH_30D -> "30-DAY FITNESS REPORT"
    }

    fun defaultHeadline(context: Context): String = when (timeframe) {
        StatsTimeframe.TODAY -> context.getString(R.string.share_img_stats_headline_today)
        StatsTimeframe.WEEK_7D -> context.getString(R.string.share_img_stats_headline_7d)
        StatsTimeframe.MONTH_30D -> context.getString(R.string.share_img_stats_headline_30d)
    }

    companion object {
        fun fromDashboard(
            timeframe: StatsTimeframe,
            dashboard: FitnessDashboardUiModel,
            nowMs: Long = System.currentTimeMillis()
        ): FitnessStatsShareData {
            return FitnessStatsShareData(
                timeframe = timeframe,
                isHealthConnectLive = dashboard.isHealthConnectLive,
                steps = dashboard.periodSteps,
                distanceMeters = dashboard.periodDistanceMeters,
                caloriesKcal = dashboard.periodCaloriesKcal,
                activeMinutes = dashboard.periodActiveMinutes,
                workoutsCount = dashboard.periodWorkoutsCount,
                elevationGainMeters = dashboard.periodElevationGainMeters,
                stepsGoalProgress = dashboard.periodStepsGoalProgress,
                distanceGoalProgress = dashboard.periodDistanceGoalProgress,
                caloriesGoalProgress = dashboard.periodCaloriesGoalProgress,
                activeMinutesGoalProgress = dashboard.periodActiveMinutesGoalProgress,
                avgPaceSecPerKm = dashboard.avgPaceSecPerKm,
                peakSpeedKmh = dashboard.peakSpeedKmh,
                activeStreakDays = dashboard.activeStreakDays,
                estimatedVo2Max = dashboard.periodAnalytics.estimatedVo2Max,
                fitnessTier = dashboard.periodAnalytics.fitnessTier,
                chartBuckets = dashboard.chartBuckets,
                timestampMs = nowMs
            )
        }
    }
}

fun buildFitnessStatsShareCaption(
    data: FitnessStatsShareData,
    headline: String
): String {
    val cleanTitle = headline.trim().ifEmpty { data.defaultHeadline() }
    val numFmt = NumberFormat.getIntegerInstance(Locale.US)
    val distKm = String.format(Locale.US, "%.2f km", data.distanceMeters / 1000.0)
    return buildString {
        append(cleanTitle)
        append(" (")
        append(data.timeframe.label)
        append(")\n")
        append(numFmt.format(data.steps))
        append(" steps · ")
        append(distKm)
        append(" · ")
        append(numFmt.format(data.caloriesKcal))
        append(" kcal · ")
        append(data.activeMinutes)
        append(" active min")
        if (data.activeStreakDays > 0) {
            append(" · ")
            append(data.activeStreakDays)
            append("d streak")
        }
        append("\nTracked on Android with DeltaRun")
        if (data.isHealthConnectLive) {
            append(" · Synced with Health Connect")
        }
        append("\n#DeltaRun #FitnessStats #RunWithDeltaRun")
    }
}
