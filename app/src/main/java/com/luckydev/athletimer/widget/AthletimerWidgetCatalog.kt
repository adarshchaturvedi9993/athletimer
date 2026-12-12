package com.luckydev.athletimer.widget

import android.appwidget.AppWidgetProvider
import androidx.annotation.StringRes
import com.luckydev.athletimer.AthletimerApp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.config.DefaultFeatureFlagsProvider
import com.luckydev.athletimer.config.FeatureFlagsProvider
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.FitnessDashboardCalculator
import com.luckydev.athletimer.domain.model.FitnessDashboardUiModel
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.health.StatsTimeframe
import com.luckydev.athletimer.util.TimeFormatter
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class WidgetTier {
    FREE,
    PRO_AD_UNLOCKED
}

data class AthletimerWidgetSpec(
    val id: String,
    val providerClass: Class<out AppWidgetProvider>,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val tier: WidgetTier,
    val isCompact2x2: Boolean,
    val testTag: String
) {
    val isFree: Boolean
        get() = tier == WidgetTier.FREE
}

data class WidgetTelemetrySnapshot(
    val sessions: List<StopwatchSession>,
    val settings: AppSettings,
    val healthState: HealthConnectUiState,
    val dashboard: FitnessDashboardUiModel,
    val todayHydrationMl: Int,
    val unlockedProWidgetIds: Set<String>,
    val best1kText: String,
    val best5kText: String,
    val best10kText: String,
    val longestRunText: String,
    val lastSession: StopwatchSession?,
    val lastSessionIsPersonalBest: Boolean = false
)

object AthletimerWidgetCatalog {

    const val ID_TRACK_CHRONO = "track_chrono"
    const val ID_LIVE_LONG_RUN = "live_long_run"
    const val ID_TROPHY_BOARD = "trophy_board"
    const val ID_WEEKLY_GOAL = "weekly_goal"
    const val ID_TODAY_SUMMARY = "today_summary"
    const val ID_TODAY_DISTANCE_RUNS = "today_distance_runs"
    const val ID_TODAY_STEPS_BURN = "today_steps_burn"

    const val ID_DAILY_STEPS = "daily_steps"
    const val ID_CALORIES_BURN = "calories_burn"
    const val ID_RELATIVE_EFFORT = "relative_effort"
    const val ID_ELEVATION_CLIMB = "elevation_climb"
    const val ID_ACHIEVEMENTS = "achievements_board"
    const val ID_RACE_PREDICTOR = "race_predictor"
    const val ID_WEEKLY_STREAK = "weekly_streak"
    const val ID_ROAD_PRS = "road_prs"
    const val ID_CADENCE_SPEED = "cadence_speed"
    const val ID_HYDRATION = "hydration_tracker"
    const val ID_RECOVERY_VITALS = "recovery_vitals"
    const val ID_LAST_RUN = "last_run_card"

    val allWidgets: List<AthletimerWidgetSpec> = listOf(
        // 4 FREE WIDGETS
        AthletimerWidgetSpec(
            id = ID_TRACK_CHRONO,
            providerClass = AthletimerWidgetProvider::class.java,
            titleRes = R.string.widget_compact_name,
            descriptionRes = R.string.widget_description,
            tier = WidgetTier.FREE,
            isCompact2x2 = false,
            testTag = "add_widget_button"
        ),
        AthletimerWidgetSpec(
            id = ID_LIVE_LONG_RUN,
            providerClass = LongRunTelemetryWidgetProvider::class.java,
            titleRes = R.string.widget_telemetry_name,
            descriptionRes = R.string.widget_telemetry_description,
            tier = WidgetTier.FREE,
            isCompact2x2 = false,
            testTag = "add_telemetry_widget_button"
        ),
        AthletimerWidgetSpec(
            id = ID_TROPHY_BOARD,
            providerClass = PersonalBestWidgetProvider::class.java,
            titleRes = R.string.widget_pb_name,
            descriptionRes = R.string.widget_pb_description,
            tier = WidgetTier.FREE,
            isCompact2x2 = false,
            testTag = "add_pb_widget_button"
        ),
        AthletimerWidgetSpec(
            id = ID_WEEKLY_GOAL,
            providerClass = WeeklyGoalWidgetProvider::class.java,
            titleRes = R.string.widget_weekly_goal_name,
            descriptionRes = R.string.widget_weekly_goal_desc,
            tier = WidgetTier.FREE,
            isCompact2x2 = false,
            testTag = "add_weekly_goal_widget_button"
        ),

        // 15 REWARDED-AD PRO WIDGETS
        AthletimerWidgetSpec(
            id = ID_TODAY_SUMMARY,
            providerClass = TodaySummaryWidgetProvider::class.java,
            titleRes = R.string.widget_today_summary_name,
            descriptionRes = R.string.widget_today_summary_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = false,
            testTag = "pro_widget_today_summary"
        ),
        AthletimerWidgetSpec(
            id = ID_TODAY_DISTANCE_RUNS,
            providerClass = TodayDistanceRunsWidgetProvider::class.java,
            titleRes = R.string.widget_today_distance_runs_name,
            descriptionRes = R.string.widget_today_distance_runs_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = false,
            testTag = "pro_widget_today_distance_runs"
        ),
        AthletimerWidgetSpec(
            id = ID_TODAY_STEPS_BURN,
            providerClass = TodayStepsBurnWidgetProvider::class.java,
            titleRes = R.string.widget_today_steps_burn_name,
            descriptionRes = R.string.widget_today_steps_burn_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = true,
            testTag = "pro_widget_today_steps_burn"
        ),
        AthletimerWidgetSpec(
            id = ID_DAILY_STEPS,
            providerClass = DailyStepsWidgetProvider::class.java,
            titleRes = R.string.widget_daily_steps_name,
            descriptionRes = R.string.widget_daily_steps_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = true,
            testTag = "pro_widget_daily_steps"
        ),
        AthletimerWidgetSpec(
            id = ID_CALORIES_BURN,
            providerClass = CaloriesBurnWidgetProvider::class.java,
            titleRes = R.string.widget_calories_burn_name,
            descriptionRes = R.string.widget_calories_burn_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = true,
            testTag = "pro_widget_calories_burn"
        ),
        AthletimerWidgetSpec(
            id = ID_RELATIVE_EFFORT,
            providerClass = RelativeEffortWidgetProvider::class.java,
            titleRes = R.string.widget_relative_effort_name,
            descriptionRes = R.string.widget_relative_effort_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = true,
            testTag = "pro_widget_relative_effort"
        ),
        AthletimerWidgetSpec(
            id = ID_ELEVATION_CLIMB,
            providerClass = ElevationClimbWidgetProvider::class.java,
            titleRes = R.string.widget_elevation_climb_name,
            descriptionRes = R.string.widget_elevation_climb_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = true,
            testTag = "pro_widget_elevation_climb"
        ),
        AthletimerWidgetSpec(
            id = ID_ACHIEVEMENTS,
            providerClass = AchievementsWidgetProvider::class.java,
            titleRes = R.string.widget_achievements_name,
            descriptionRes = R.string.widget_achievements_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = true,
            testTag = "pro_widget_achievements"
        ),
        AthletimerWidgetSpec(
            id = ID_RACE_PREDICTOR,
            providerClass = RacePredictorWidgetProvider::class.java,
            titleRes = R.string.widget_race_predictor_name,
            descriptionRes = R.string.widget_race_predictor_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = false,
            testTag = "pro_widget_race_predictor"
        ),
        AthletimerWidgetSpec(
            id = ID_WEEKLY_STREAK,
            providerClass = WeeklyStreakWidgetProvider::class.java,
            titleRes = R.string.widget_weekly_streak_name,
            descriptionRes = R.string.widget_weekly_streak_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = false,
            testTag = "pro_widget_weekly_streak"
        ),
        AthletimerWidgetSpec(
            id = ID_ROAD_PRS,
            providerClass = RoadPrsWidgetProvider::class.java,
            titleRes = R.string.widget_road_prs_name,
            descriptionRes = R.string.widget_road_prs_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = false,
            testTag = "pro_widget_road_prs"
        ),
        AthletimerWidgetSpec(
            id = ID_CADENCE_SPEED,
            providerClass = CadenceSpeedWidgetProvider::class.java,
            titleRes = R.string.widget_cadence_speed_name,
            descriptionRes = R.string.widget_cadence_speed_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = false,
            testTag = "pro_widget_cadence_speed"
        ),
        AthletimerWidgetSpec(
            id = ID_HYDRATION,
            providerClass = HydrationWidgetProvider::class.java,
            titleRes = R.string.widget_hydration_name,
            descriptionRes = R.string.widget_hydration_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = false,
            testTag = "pro_widget_hydration"
        ),
        AthletimerWidgetSpec(
            id = ID_RECOVERY_VITALS,
            providerClass = RecoveryVitalsWidgetProvider::class.java,
            titleRes = R.string.widget_recovery_vitals_name,
            descriptionRes = R.string.widget_recovery_vitals_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = false,
            testTag = "pro_widget_recovery_vitals"
        ),
        AthletimerWidgetSpec(
            id = ID_LAST_RUN,
            providerClass = LastRunWidgetProvider::class.java,
            titleRes = R.string.widget_last_run_name,
            descriptionRes = R.string.widget_last_run_desc,
            tier = WidgetTier.PRO_AD_UNLOCKED,
            isCompact2x2 = false,
            testTag = "pro_widget_last_run"
        )
    )

    val freeWidgets: List<AthletimerWidgetSpec>
        get() = allWidgets.filter { it.isFree }

    val proWidgets: List<AthletimerWidgetSpec>
        get() = allWidgets.filter { !it.isFree }

    fun enabledProWidgets(
        featureFlags: FeatureFlagsProvider = DefaultFeatureFlagsProvider
    ): List<AthletimerWidgetSpec> = proWidgets.filter { featureFlags.isProWidgetEnabled(it.id) }

    fun findById(id: String): AthletimerWidgetSpec? = allWidgets.firstOrNull { it.id == id }

    fun isWidgetUnlocked(spec: AthletimerWidgetSpec, unlockedIds: Set<String>): Boolean {
        return spec.isFree || unlockedIds.contains(spec.id)
    }

    suspend fun loadTelemetrySnapshot(app: AthletimerApp): WidgetTelemetrySnapshot {
        val nowMs = System.currentTimeMillis()
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
        val container = app.container
        val sessions = container.historyRepository.allSessions.first()
        val settings = container.preferencesRepository.settingsFlow.first()
        val unlockedIds = container.preferencesRepository.getUnlockedProWidgets()
        val localHydrationMl = container.preferencesRepository.readTodayLocalHydrationMl(todayIso)
        val healthState = container.healthConnectManager.uiState.value

        return buildTelemetrySnapshot(
            sessions = sessions,
            settings = settings,
            healthState = healthState,
            localTodayHydrationMl = localHydrationMl,
            unlockedProWidgetIds = unlockedIds,
            nowMs = nowMs
        )
    }

    fun buildTelemetrySnapshot(
        sessions: List<StopwatchSession>,
        settings: AppSettings,
        healthState: HealthConnectUiState,
        localTodayHydrationMl: Int,
        unlockedProWidgetIds: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): WidgetTelemetrySnapshot {
        val dashboard = FitnessDashboardCalculator.compute(
            timeframe = StatsTimeframe.WEEK_7D,
            healthState = healthState,
            sessions = sessions,
            settings = settings,
            localTodayHydrationMl = localTodayHydrationMl,
            nowMs = nowMs
        )

        fun proratedBest(targetMeters: Int, minTimeMs: Long): String {
            val bestMs = sessions.mapNotNull { s ->
                val m = effectiveMeters(s)
                if (m >= targetMeters && s.elapsedTimeMs >= minTimeMs) {
                    (s.elapsedTimeMs * (targetMeters.toDouble() / m)).roundToLong()
                } else null
            }.minOrNull() ?: return "--:--"
            return TimeFormatter.formatDurationCompact(bestMs)
        }

        val longest = sessions.maxByOrNull { effectiveMeters(it) }?.let { s ->
            val m = effectiveMeters(s)
            if (m >= 1000) String.format(Locale.US, "%.2f km", m / 1000.0) else "${m} m"
        } ?: "0 m"

        val latest = sessions.maxByOrNull { it.sessionTimestamp }
        val latestIsPb = if (latest != null) {
            val sameDist = sessions.filter { it.distance == latest.distance }
            when (latest.distance) {
                SprintDistance.LONG_RUN -> sameDist.maxByOrNull { effectiveMeters(it) }?.id == latest.id
                else -> sameDist.minByOrNull { it.elapsedTimeMs }?.id == latest.id
            }
        } else {
            false
        }

        return WidgetTelemetrySnapshot(
            sessions = sessions,
            settings = settings,
            healthState = healthState,
            dashboard = dashboard,
            todayHydrationMl = maxOf(dashboard.todayHydrationMl, localTodayHydrationMl),
            unlockedProWidgetIds = unlockedProWidgetIds,
            best1kText = proratedBest(1_000, 90_000L),
            best5kText = proratedBest(5_000, 300_000L),
            best10kText = proratedBest(10_000, 900_000L),
            longestRunText = longest,
            lastSession = latest,
            lastSessionIsPersonalBest = latestIsPb
        )
    }

    fun effectiveMeters(s: StopwatchSession): Int {
        val fromCm = (s.effectiveDistanceCm / 100L).toInt()
        val nominal = when (s.distance) {
            SprintDistance.D100M -> 100
            SprintDistance.D200M -> 200
            SprintDistance.D400M -> 400
            SprintDistance.CUSTOM -> s.targetMeters
            SprintDistance.LONG_RUN -> 0
        }
        return maxOf(s.distanceMeters, fromCm, nominal)
    }
}
