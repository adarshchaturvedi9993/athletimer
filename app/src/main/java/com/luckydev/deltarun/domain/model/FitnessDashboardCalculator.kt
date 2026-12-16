package com.luckydev.deltarun.domain.model

import com.luckydev.deltarun.health.DailyFitnessBucket
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.health.SyncedWorkoutSummary
import com.luckydev.deltarun.ui.components.AthleteAnalyticsCalculator
import com.luckydev.deltarun.ui.components.AthleteAnalyticsSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToInt

enum class FitnessChartMetric(val label: String, val unit: String) {
    STEPS("Steps", "steps"),
    DISTANCE("Distance", "km"),
    CALORIES("Calories", "kcal"),
    ACTIVE_MINUTES("Active", "min")
}

data class RunCategoryStat(
    val distance: SprintDistance,
    val label: String,
    val sessionCount: Int,
    val totalMeters: Long,
    val totalDurationMs: Long,
    val shareFraction: Float
)

data class UnifiedWorkoutItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val timestampMs: Long,
    val durationMs: Long,
    val distanceMeters: Int,
    val caloriesKcal: Int,
    val avgPaceSecPerKm: Int,
    val isFromHealthConnectExternal: Boolean,
    val sessionId: Long? = null
)

data class FitnessDashboardUiModel(
    val timeframe: StatsTimeframe,
    val isHealthConnectLive: Boolean,
    val todaySteps: Long,
    val todayDistanceMeters: Int,
    val todayCaloriesKcal: Int,
    val todayActiveCaloriesKcal: Int,
    val todayActiveMinutes: Int,
    val todayElevationGainMeters: Int,
    val todayHydrationMl: Int,
    val stepsGoalProgress: Float,
    val distanceGoalProgress: Float,
    val caloriesGoalProgress: Float,
    val activeMinutesGoalProgress: Float,
    val hydrationGoalProgress: Float,
    val periodSteps: Long,
    val periodDistanceMeters: Long,
    val periodCaloriesKcal: Int,
    val periodActiveCaloriesKcal: Int,
    val periodActiveMinutes: Int,
    val periodElevationGainMeters: Int,
    val periodWorkoutsCount: Int,
    val avgDailySteps: Long,
    val avgDailyDistanceMeters: Int,
    val avgDailyCaloriesKcal: Int,
    val avgDailyActiveMinutes: Int,
    val avgPaceSecPerKm: Int,
    val peakSpeedKmh: Float,
    val avgCadenceSpm: Int,
    val activeStreakDays: Int,
    val chartBuckets: List<DailyFitnessBucket>,
    val categoryBreakdown: List<RunCategoryStat>,
    val analyticsSummary: AthleteAnalyticsSummary,
    val unifiedWorkouts: List<UnifiedWorkoutItem>,
    val runningProgress: RunningProgressSummary = RunningProgressSummary(),
    val todayWorkoutsCount: Int = 0
)

object FitnessDashboardCalculator {

    fun compute(
        timeframe: StatsTimeframe,
        healthState: HealthConnectUiState,
        sessions: List<StopwatchSession>,
        settings: AppSettings,
        best100m: StopwatchSession? = null,
        best200m: StopwatchSession? = null,
        best400m: StopwatchSession? = null,
        localTodayHydrationMl: Int = 0,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMs: Long = System.currentTimeMillis()
    ): FitnessDashboardUiModel {
        val daysToInclude = timeframe.daysCount.coerceAtLeast(1)
        val totalWindowDays = 30

        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val shortFmt = SimpleDateFormat("EEE", Locale.getDefault()).apply { this.timeZone = timeZone }
        val fullFmt = SimpleDateFormat("MMM d", Locale.getDefault()).apply { this.timeZone = timeZone }

        val todayCal = startOfDayCalendar(nowMs, timeZone)
        val todayIso = isoFmt.format(Date(todayCal.timeInMillis))

        val start30Cal = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -(totalWindowDays - 1))
        }

        // Group local Room sessions by yyyy-MM-dd in the target TimeZone
        val localSessionsByIso = mutableMapOf<String, MutableList<StopwatchSession>>()
        sessions.forEach { session ->
            val sessionIso = isoFmt.format(Date(session.sessionTimestamp))
            localSessionsByIso.getOrPut(sessionIso) { mutableListOf() }.add(session)
        }

        val hcByIso = healthState.dailyBuckets.associateBy { it.dateIso }
        val isHcLive = healthState.hasAnyReadPermission && healthState.dailyBuckets.isNotEmpty()

        // Build full 30-day merged daily buckets (never mixing ungranted HC metrics with fake data)
        val cursorCal = start30Cal.clone() as Calendar
        val merged30Days = (0 until totalWindowDays).map {
            val dayDate = Date(cursorCal.timeInMillis)
            val iso = isoFmt.format(dayDate)
            val hc = hcByIso[iso]
            val localForDay = localSessionsByIso[iso].orEmpty()

            val localSteps = localForDay.sumOf { it.stepsCount.toLong() }
            val localMeters = localForDay.sumOf { effectiveMetersOf(it) }
            val localCalories = localForDay.sumOf { effectiveCaloriesOf(it) }
            val localActiveMinutes = (localForDay.sumOf { it.elapsedTimeMs } / 60_000L).toInt()
            val localElevation = localForDay.sumOf { it.elevationGainMeters.coerceAtLeast(0) }
            val localWorkouts = localForDay.size

            val steps = if (isHcLive && healthState.canReadSteps && hc != null) {
                max(hc.steps, localSteps)
            } else {
                localSteps
            }
            val distanceM = if (isHcLive && healthState.canReadDistance && hc != null) {
                max(hc.distanceMeters, localMeters)
            } else {
                localMeters
            }
            val totalCal = if (isHcLive && healthState.canReadCalories && hc != null) {
                max(hc.totalCaloriesKcal, localCalories)
            } else {
                localCalories
            }
            val activeCal = if (isHcLive && healthState.canReadCalories && hc != null) {
                max(hc.activeCaloriesKcal, localCalories)
            } else {
                localCalories
            }
            val activeMin = if (isHcLive && healthState.canReadExercise && hc != null) {
                max(hc.activeMinutes, localActiveMinutes)
            } else {
                localActiveMinutes
            }
            val elevationM = if (isHcLive && healthState.canReadElevation && hc != null) {
                max(hc.elevationGainMeters, localElevation)
            } else {
                localElevation
            }
            val hcHydration = if (isHcLive && healthState.canReadHydration && hc != null) {
                hc.hydrationMl
            } else {
                0
            }
            val hydrationMl = if (iso == todayIso) {
                max(hcHydration, localTodayHydrationMl.coerceAtLeast(0))
            } else {
                hcHydration
            }
            val workoutsCount = if (isHcLive && healthState.canReadExercise && hc != null) {
                max(hc.workoutsCount, localWorkouts)
            } else {
                localWorkouts
            }

            val bucket = DailyFitnessBucket(
                dateIso = iso,
                shortLabel = if (iso == todayIso) "TODAY" else shortFmt.format(dayDate).uppercase(Locale.getDefault()),
                fullLabel = fullFmt.format(dayDate),
                steps = steps,
                distanceMeters = distanceM,
                totalCaloriesKcal = totalCal,
                activeCaloriesKcal = activeCal,
                activeMinutes = activeMin,
                elevationGainMeters = elevationM,
                hydrationMl = hydrationMl,
                workoutsCount = workoutsCount
            )
            cursorCal.add(Calendar.DAY_OF_YEAR, 1)
            bucket
        }

        val todayBucket = merged30Days.last()
        val periodBuckets = merged30Days.takeLast(daysToInclude)

        // Sessions inside selected timeframe [periodStartMs, todayEndExclusiveMs)
        val periodStartMs = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -(daysToInclude - 1))
        }.timeInMillis
        val todayEndExclusiveMs = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val periodSessions = sessions.filter { s ->
            s.sessionTimestamp in periodStartMs until todayEndExclusiveMs
        }

        val periodSteps = periodBuckets.sumOf { it.steps }
        val periodDistanceMeters = periodBuckets.sumOf { it.distanceMeters.toLong() }
        val periodCaloriesKcal = periodBuckets.sumOf { it.totalCaloriesKcal }
        val periodActiveCaloriesKcal = periodBuckets.sumOf { it.activeCaloriesKcal }
        val periodActiveMinutes = periodBuckets.sumOf { it.activeMinutes }
        val periodElevationGainMeters = periodBuckets.sumOf { it.elevationGainMeters }
        val periodWorkoutsCount = periodBuckets.sumOf { it.workoutsCount }

        val divisor = daysToInclude.toLong()
        val avgDailySteps = periodSteps / divisor
        val avgDailyDistanceMeters = (periodDistanceMeters / divisor).toInt()
        val avgDailyCaloriesKcal = periodCaloriesKcal / daysToInclude
        val avgDailyActiveMinutes = periodActiveMinutes / daysToInclude

        // Pace, Speed & Cadence across local runs in selected timeframe
        val paceSamples = periodSessions.mapNotNull { s ->
            if (s.avgPaceSecPerKm > 0) s.avgPaceSecPerKm
            else {
                val m = effectiveMetersOf(s)
                if (m >= 50 && s.elapsedTimeMs >= 1_000L) {
                    ((s.elapsedTimeMs / 1000.0) * (1000.0 / m)).roundToInt().coerceIn(60, 3599)
                } else null
            }
        }
        val avgPaceSecPerKm = if (paceSamples.isNotEmpty()) paceSamples.average().roundToInt() else 0

        val peakSpeedKmh = periodSessions.maxOfOrNull { s ->
            if (s.topSpeedKmh > 0.5f) s.topSpeedKmh
            else {
                val m = effectiveMetersOf(s)
                val sec = s.elapsedTimeMs / 1000.0
                if (m > 0 && sec > 0.4) ((m / sec) * 3.6).toFloat().coerceIn(1f, 45f) else 0f
            }
        } ?: 0f

        val cadenceSamples = periodSessions.mapNotNull { s -> s.cadenceSpm.takeIf { it > 0 } }
        val avgCadenceSpm = if (cadenceSamples.isNotEmpty()) cadenceSamples.average().roundToInt() else 0

        // Active streak (counting backwards from today; allows today to still be in progress if yesterday was active)
        var streak = 0
        val reversed = merged30Days.asReversed()
        for ((idx, b) in reversed.withIndex()) {
            val isActive = b.workoutsCount > 0 || b.steps >= 3_000L || b.distanceMeters >= 1_000
            if (isActive) {
                streak += 1
            } else if (idx == 0) {
                // Today hasn't reached active threshold yet — check yesterday before breaking
                continue
            } else {
                break
            }
        }

        // Category breakdown across periodSessions
        val totalPeriodLocalMeters = periodSessions.sumOf { effectiveMetersOf(it).toLong() }.coerceAtLeast(1L)
        val totalPeriodLocalCount = periodSessions.size.coerceAtLeast(1)
        val categoryBreakdown = SprintDistance.entries.mapNotNull { dist ->
            val group = periodSessions.filter { it.distance == dist }
            if (group.isEmpty()) null
            else {
                val meters = group.sumOf { effectiveMetersOf(it).toLong() }
                val dur = group.sumOf { it.elapsedTimeMs }
                val share = if (totalPeriodLocalMeters > 0L && meters > 0L) {
                    (meters.toFloat() / totalPeriodLocalMeters.toFloat()).coerceIn(0.05f, 1f)
                } else {
                    (group.size.toFloat() / totalPeriodLocalCount.toFloat()).coerceIn(0.05f, 1f)
                }
                RunCategoryStat(
                    distance = dist,
                    label = when (dist) {
                        SprintDistance.D100M -> "100M Sprint"
                        SprintDistance.D200M -> "200M Sprint"
                        SprintDistance.D400M -> "400M Sprint"
                        SprintDistance.CUSTOM -> "Target Run"
                        SprintDistance.LONG_RUN -> "Long Run"
                    },
                    sessionCount = group.size,
                    totalMeters = meters,
                    totalDurationMs = dur,
                    shareFraction = share
                )
            }
        }.sortedByDescending { it.totalMeters }

        // Unified workout feed (DeltaRun Room sessions + external Health Connect sessions)
        val localUnified = periodSessions.map { s ->
            val m = effectiveMetersOf(s)
            val title = when (s.distance) {
                SprintDistance.LONG_RUN -> "Long Run"
                SprintDistance.CUSTOM -> when {
                    s.targetMeters > 0 -> "Target ${s.targetMeters}m Run"
                    s.targetTimeSeconds > 0 -> "Target ${com.luckydev.deltarun.util.TimeFormatter.formatDurationCompact(s.targetTimeSeconds * 1000L)} Run"
                    else -> "Target Run"
                }
                else -> "${s.distance.code} Sprint"
            }
            UnifiedWorkoutItem(
                id = "local_${s.id}",
                title = title,
                subtitle = "DeltaRun",
                timestampMs = s.sessionTimestamp,
                durationMs = s.elapsedTimeMs,
                distanceMeters = m,
                caloriesKcal = effectiveCaloriesOf(s),
                avgPaceSecPerKm = s.avgPaceSecPerKm,
                isFromHealthConnectExternal = false,
                sessionId = s.id
            )
        }
        val externalHcUnified = healthState.recentWorkouts
            .filter { !it.isFromDeltaRun && it.startTimeMs >= periodStartMs }
            .map { hcWorkout ->
                toUnifiedExternalWorkout(hcWorkout)
            }
        val unifiedWorkouts = (localUnified + externalHcUnified)
            .sortedByDescending { it.timestampMs }
            .take(15)

        val resolvedBest100 = best100m ?: sessions.filter { it.distance == SprintDistance.D100M }.minByOrNull { it.elapsedTimeMs }
        val resolvedBest200 = best200m ?: sessions.filter { it.distance == SprintDistance.D200M }.minByOrNull { it.elapsedTimeMs }
        val resolvedBest400 = best400m ?: sessions.filter { it.distance == SprintDistance.D400M }.minByOrNull { it.elapsedTimeMs }

        val analytics = AthleteAnalyticsCalculator.compute(
            sessions = sessions,
            best100m = resolvedBest100,
            best200m = resolvedBest200,
            best400m = resolvedBest400,
            nowMs = nowMs
        )
        val runningProgress = RunningProgressCalculator.compute(
            sessions = sessions,
            healthState = healthState,
            settings = settings,
            timeZone = timeZone,
            nowMs = nowMs
        )

        return FitnessDashboardUiModel(
            timeframe = timeframe,
            isHealthConnectLive = isHcLive,
            todaySteps = todayBucket.steps,
            todayDistanceMeters = todayBucket.distanceMeters,
            todayCaloriesKcal = todayBucket.totalCaloriesKcal,
            todayActiveCaloriesKcal = todayBucket.activeCaloriesKcal,
            todayActiveMinutes = todayBucket.activeMinutes,
            todayElevationGainMeters = todayBucket.elevationGainMeters,
            todayHydrationMl = todayBucket.hydrationMl,
            stepsGoalProgress = (todayBucket.steps.toFloat() / settings.dailyStepsGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
            distanceGoalProgress = (todayBucket.distanceMeters.toFloat() / settings.dailyDistanceGoalMeters.coerceAtLeast(1)).coerceIn(0f, 1f),
            caloriesGoalProgress = (todayBucket.totalCaloriesKcal.toFloat() / settings.dailyCaloriesGoalKcal.coerceAtLeast(1)).coerceIn(0f, 1f),
            activeMinutesGoalProgress = (todayBucket.activeMinutes.toFloat() / settings.dailyActiveMinutesGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
            hydrationGoalProgress = (todayBucket.hydrationMl.toFloat() / settings.dailyHydrationGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f),
            periodSteps = periodSteps,
            periodDistanceMeters = periodDistanceMeters,
            periodCaloriesKcal = periodCaloriesKcal,
            periodActiveCaloriesKcal = periodActiveCaloriesKcal,
            periodActiveMinutes = periodActiveMinutes,
            periodElevationGainMeters = periodElevationGainMeters,
            periodWorkoutsCount = periodWorkoutsCount,
            avgDailySteps = avgDailySteps,
            avgDailyDistanceMeters = avgDailyDistanceMeters,
            avgDailyCaloriesKcal = avgDailyCaloriesKcal,
            avgDailyActiveMinutes = avgDailyActiveMinutes,
            avgPaceSecPerKm = avgPaceSecPerKm,
            peakSpeedKmh = peakSpeedKmh,
            avgCadenceSpm = avgCadenceSpm,
            activeStreakDays = streak,
            chartBuckets = if (daysToInclude == 1) merged30Days.takeLast(7) else periodBuckets,
            categoryBreakdown = categoryBreakdown,
            analyticsSummary = analytics,
            unifiedWorkouts = unifiedWorkouts,
            runningProgress = runningProgress,
            todayWorkoutsCount = todayBucket.workoutsCount
        )
    }

    private fun startOfDayCalendar(epochMs: Long, timeZone: TimeZone): Calendar =
        Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun effectiveMetersOf(s: StopwatchSession): Int = when {
        s.distanceMeters > 0 -> s.distanceMeters
        s.effectiveDistanceCm > 0L -> (s.effectiveDistanceCm / 100L).toInt()
        s.distance == SprintDistance.D100M -> 100
        s.distance == SprintDistance.D200M -> 200
        s.distance == SprintDistance.D400M -> 400
        s.distance == SprintDistance.CUSTOM -> s.targetMeters
        else -> 0
    }

    private fun effectiveCaloriesOf(s: StopwatchSession): Int {
        if (s.caloriesKcal > 0) return s.caloriesKcal
        val meters = effectiveMetersOf(s)
        return (meters * 0.065).roundToInt()
    }

    private fun toUnifiedExternalWorkout(w: SyncedWorkoutSummary): UnifiedWorkoutItem {
        val originName = when {
            w.dataOriginPackage.contains("fit", ignoreCase = true) -> "Google Fit"
            w.dataOriginPackage.contains("samsung", ignoreCase = true) -> "Samsung Health"
            w.dataOriginPackage.contains("garmin", ignoreCase = true) -> "Garmin Connect"
            w.dataOriginPackage.contains("strava", ignoreCase = true) -> "Strava"
            w.dataOriginPackage.contains("fitbit", ignoreCase = true) -> "Fitbit"
            else -> "Health Connect"
        }
        return UnifiedWorkoutItem(
            id = "hc_${w.id}_${w.startTimeMs}",
            title = w.title,
            subtitle = "${w.exerciseTypeLabel} · $originName",
            timestampMs = w.startTimeMs,
            durationMs = w.durationMs,
            distanceMeters = 0,
            caloriesKcal = 0,
            avgPaceSecPerKm = 0,
            isFromHealthConnectExternal = true
        )
    }
}
