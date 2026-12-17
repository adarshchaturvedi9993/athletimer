package com.luckydev.deltarun

import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.FitnessDashboardCalculator
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.health.DailyFitnessBucket
import com.luckydev.deltarun.health.HealthConnectAvailability
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.health.SyncedWorkoutSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.TimeZone

class FitnessDashboardCalculatorTest {

    private val zone = ZoneOffset.UTC
    private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")
    private val today = LocalDate.of(2026, 5, 15)

    private fun epochAtDay(date: LocalDate, hour: Int = 9): Long =
        date.atTime(hour, 0).toInstant(zone).toEpochMilli()

    @Test
    fun `falls back to local workout totals when Health Connect is disconnected`() {
        val sessions = listOf(
            StopwatchSession(
                id = 1L,
                distance = SprintDistance.LONG_RUN,
                elapsedTimeMs = 1_800_000L, // 30 min
                sessionDate = "2026-05-15",
                sessionTimestamp = epochAtDay(today, 7),
                createdAt = epochAtDay(today, 7),
                distanceMeters = 5_000,
                distanceCm = 500_000L,
                avgPaceSecPerKm = 360,
                topSpeedKmh = 14.5f,
                elevationGainMeters = 45,
                caloriesKcal = 320,
                cadenceSpm = 172,
                stepsCount = 5_400
            ),
            StopwatchSession(
                id = 2L,
                distance = SprintDistance.D100M,
                elapsedTimeMs = 12_500L,
                sessionDate = "2026-05-14",
                sessionTimestamp = epochAtDay(today.minusDays(1), 17),
                createdAt = epochAtDay(today.minusDays(1), 17)
            )
        )

        val settings = AppSettings(
            dailyStepsGoal = 10_000,
            dailyDistanceGoalMeters = 5_000,
            dailyCaloriesGoalKcal = 500,
            dailyActiveMinutesGoal = 60
        )

        val model = FitnessDashboardCalculator.compute(
            timeframe = StatsTimeframe.WEEK_7D,
            healthState = HealthConnectUiState(availability = HealthConnectAvailability.NOT_SUPPORTED),
            sessions = sessions,
            settings = settings,
            timeZone = utcTimeZone,
            nowMs = epochAtDay(today, 12)
        )

        assertFalse(model.isHealthConnectLive)
        assertEquals(5_400L, model.todaySteps)
        assertEquals(5_000, model.todayDistanceMeters)
        assertEquals(320, model.todayCaloriesKcal)
        assertEquals(30, model.todayActiveMinutes)
        assertEquals(1, model.todayWorkoutsCount)
        assertEquals(0.54f, model.stepsGoalProgress, 0.01f)
        assertEquals(1.0f, model.distanceGoalProgress, 0.001f)
        assertEquals(0.64f, model.caloriesGoalProgress, 0.01f)
        assertEquals(0.50f, model.activeMinutesGoalProgress, 0.01f)

        // 7D includes both 5,000m long run and 100m sprint
        assertEquals(5_100L, model.periodDistanceMeters)
        assertEquals(2, model.periodWorkoutsCount)
        assertEquals(2, model.activeStreakDays)
        assertEquals(2, model.categoryBreakdown.size)
    }

    @Test
    fun `merges Health Connect daily buckets and deduplicates DeltaRun vs external workouts`() {
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)

        val hcState = HealthConnectUiState(
            availability = HealthConnectAvailability.AVAILABLE,
            hasAnyReadPermission = true,
            canReadSteps = true,
            canReadDistance = true,
            canReadCalories = true,
            canReadExercise = true,
            canReadElevation = true,
            canReadHydration = true,
            dailyBuckets = listOf(
                DailyFitnessBucket(
                    dateIso = twoDaysAgo.toString(),
                    shortLabel = "WED",
                    fullLabel = "May 13",
                    steps = 8_200L,
                    distanceMeters = 6_100,
                    totalCaloriesKcal = 420,
                    activeCaloriesKcal = 380,
                    activeMinutes = 40,
                    elevationGainMeters = 20,
                    hydrationMl = 1_800,
                    workoutsCount = 1
                ),
                DailyFitnessBucket(
                    dateIso = yesterday.toString(),
                    shortLabel = "THU",
                    fullLabel = "May 14",
                    steps = 11_000L,
                    distanceMeters = 8_500,
                    totalCaloriesKcal = 610,
                    activeCaloriesKcal = 550,
                    activeMinutes = 55,
                    elevationGainMeters = 65,
                    hydrationMl = 2_400,
                    workoutsCount = 2
                ),
                DailyFitnessBucket(
                    dateIso = today.toString(),
                    shortLabel = "TODAY",
                    fullLabel = "May 15",
                    steps = 12_500L,
                    distanceMeters = 9_200,
                    totalCaloriesKcal = 680,
                    activeCaloriesKcal = 610,
                    activeMinutes = 50,
                    elevationGainMeters = 80,
                    hydrationMl = 2_000,
                    workoutsCount = 1
                )
            ),
            recentWorkouts = listOf(
                SyncedWorkoutSummary(
                    id = "hc_1",
                    title = "DeltaRun Long Run",
                    exerciseTypeLabel = "Running",
                    startTimeMs = epochAtDay(today, 7),
                    durationMs = 1_800_000L,
                    dataOriginPackage = "com.luckydev.deltarun",
                    isFromDeltaRun = true
                ),
                SyncedWorkoutSummary(
                    id = "hc_2",
                    title = "Evening Cycling",
                    exerciseTypeLabel = "Cycling",
                    startTimeMs = epochAtDay(yesterday, 18),
                    durationMs = 2_400_000L,
                    dataOriginPackage = "com.strava",
                    isFromDeltaRun = false
                )
            )
        )

        val localRun = StopwatchSession(
            id = 10L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_800_000L,
            sessionDate = today.toString(),
            sessionTimestamp = epochAtDay(today, 7),
            createdAt = epochAtDay(today, 7),
            distanceMeters = 5_000,
            distanceCm = 500_000L,
            caloriesKcal = 350,
            stepsCount = 5_200
        )

        val weekModel = FitnessDashboardCalculator.compute(
            timeframe = StatsTimeframe.WEEK_7D,
            healthState = hcState,
            sessions = listOf(localRun),
            settings = AppSettings(dailyHydrationGoalMl = 2_500),
            timeZone = utcTimeZone,
            nowMs = epochAtDay(today, 14)
        )

        assertTrue(weekModel.isHealthConnectLive)
        assertEquals(12_500L, weekModel.todaySteps)
        assertEquals(2_000, weekModel.todayHydrationMl)
        assertEquals(0.8f, weekModel.hydrationGoalProgress, 0.001f)
        assertEquals(31_700L, weekModel.periodSteps)
        assertEquals(23_800L, weekModel.periodDistanceMeters)
        assertEquals(1_710, weekModel.periodCaloriesKcal)
        assertEquals(3, weekModel.activeStreakDays)

        // DeltaRun workout from HC should NOT duplicate localRun; Strava cycling MUST appear
        assertEquals(2, weekModel.unifiedWorkouts.size)
        assertTrue(weekModel.unifiedWorkouts.any { it.isFromHealthConnectExternal && it.title == "Evening Cycling" })
        assertTrue(weekModel.unifiedWorkouts.any { !it.isFromHealthConnectExternal && it.title == "Long Run" })

        val todayOnlyModel = FitnessDashboardCalculator.compute(
            timeframe = StatsTimeframe.TODAY,
            healthState = hcState,
            sessions = listOf(localRun),
            settings = AppSettings(),
            timeZone = utcTimeZone,
            nowMs = epochAtDay(today, 14)
        )
        assertEquals(12_500L, todayOnlyModel.periodSteps)
        assertEquals(1, todayOnlyModel.unifiedWorkouts.size)
        assertEquals(7, todayOnlyModel.chartBuckets.size)
    }

    @Test
    fun `computes 12-week progress, weekly streaks, 5K and 10K PRs, predictions, relative effort, and achievements from real sessions`() {
        // 2026-05-15 is a Friday. Current week Monday is 2026-05-11.
        val sessions = listOf(
            // 2 weeks ago (2026-05-01, Friday): slower 5K baseline (30:00)
            StopwatchSession(
                id = 101L,
                distance = SprintDistance.LONG_RUN,
                elapsedTimeMs = 1_800_000L,
                sessionDate = "2026-05-01",
                sessionTimestamp = epochAtDay(today.minusDays(14), 7),
                createdAt = epochAtDay(today.minusDays(14), 7),
                distanceMeters = 5_000,
                distanceCm = 500_000L,
                elevationGainMeters = 35,
                caloriesKcal = 310
            ),
            // Last week (2026-05-07, Thursday): 10K run (58:00)
            StopwatchSession(
                id = 102L,
                distance = SprintDistance.LONG_RUN,
                elapsedTimeMs = 3_480_000L,
                sessionDate = "2026-05-07",
                sessionTimestamp = epochAtDay(today.minusDays(8), 7),
                createdAt = epochAtDay(today.minusDays(8), 7),
                distanceMeters = 10_000,
                distanceCm = 1_000_000L,
                elevationGainMeters = 90,
                caloriesKcal = 640
            ),
            // This week (2026-05-13, Wednesday): faster 5.5K run (27:30 => 25:00 normalized 5K PR!)
            StopwatchSession(
                id = 103L,
                distance = SprintDistance.LONG_RUN,
                elapsedTimeMs = 1_650_000L,
                sessionDate = "2026-05-13",
                sessionTimestamp = epochAtDay(today.minusDays(2), 6),
                createdAt = epochAtDay(today.minusDays(2), 6),
                distanceMeters = 5_500,
                distanceCm = 550_000L,
                elevationGainMeters = 45,
                caloriesKcal = 360
            ),
            // This week (today 2026-05-15, Friday): 3.7K tempo
            StopwatchSession(
                id = 104L,
                distance = SprintDistance.LONG_RUN,
                elapsedTimeMs = 1_080_000L,
                sessionDate = "2026-05-15",
                sessionTimestamp = epochAtDay(today, 6),
                createdAt = epochAtDay(today, 6),
                distanceMeters = 3_700,
                distanceCm = 370_000L,
                elevationGainMeters = 25,
                caloriesKcal = 240
            )
        )

        val settings = AppSettings(
            weeklyRunsGoal = 4,
            weeklyDistanceGoalMeters = 20_000
        )

        val model = FitnessDashboardCalculator.compute(
            timeframe = StatsTimeframe.MONTH_30D,
            healthState = HealthConnectUiState(availability = HealthConnectAvailability.NOT_SUPPORTED),
            sessions = sessions,
            settings = settings,
            timeZone = utcTimeZone,
            nowMs = epochAtDay(today, 12)
        )

        val rp = model.runningProgress
        assertEquals(12, rp.weeklyPoints12W.size)
        assertEquals(3, rp.weeklyStreakCount)
        assertEquals(3, rp.longestWeeklyStreak)

        // Current week distance = 5,500 + 3,700 = 9,200m across 2 runs
        assertEquals(9_200L, rp.weeklyDistanceMeters)
        assertEquals(2, rp.weeklyRunsCompleted)
        assertEquals(0.5f, rp.weeklyRunsProgress, 0.01f)
        assertEquals(0.46f, rp.weeklyDistanceProgress, 0.01f)

        // Relative effort is positive for both current and previous weeks
        assertTrue(rp.currentWeekEffort > 0)
        assertTrue(rp.previousWeekEffort > 0)

        // Best Efforts: 5K PR, 2nd-fastest 5K (from 10K & 5K), 10K PR, Longest Run
        assertTrue(rp.bestEfforts.any { it.title == "5K PR" && it.formattedValue == "25:00" })
        assertTrue(rp.bestEfforts.any { it.title == "2nd-fastest 5K" })
        assertTrue(rp.bestEfforts.any { it.title == "10K PR" && it.formattedValue == "58:00" })

        // Dynamic 5K & 10K predictions should show improvement (positive delta) vs older baseline
        val pred5k = requireNotNull(rp.racePredictions5k10k.firstOrNull { it.distanceLabel == "5K" })
        val pred10k = requireNotNull(rp.racePredictions5k10k.firstOrNull { it.distanceLabel == "10K" })
        assertTrue(pred5k.predictedMs in 1_300_000L..1_600_000L)
        val pred5kDelta = pred5k.deltaFromBaselineMs
        assertTrue(pred5kDelta != null && pred5kDelta > 0L)
        assertTrue(pred10k.predictedMs > pred5k.predictedMs)

        // Month calendar active dots match sessions in May (1st, 7th, 13th, 15th)
        val activeDays = rp.monthDots.filter { it.isActive }.map { it.dayOfMonth }.toSet()
        assertEquals(setOf(1, 7, 13, 15), activeDays)
        assertTrue(rp.monthDots.first { it.dayOfMonth == 15 }.isToday)

        // Achievements unlocked dynamically
        assertTrue(rp.achievements.first { it.id == "first_stride" }.isUnlocked)
        assertTrue(rp.achievements.first { it.id == "finisher_5k" }.isUnlocked)
        assertTrue(rp.achievements.first { it.id == "conqueror_10k" }.isUnlocked)
        assertTrue(rp.achievements.first { it.id == "streak_3w" }.isUnlocked)
        assertFalse(rp.achievements.first { it.id == "club_50k" }.isUnlocked)
    }

    @Test
    fun `computes 7D and 30D period goals, analytics deltas, synced badges, and enriched external workouts`() {
        // Today = 2026-05-15. Current 7D = May 9..15, Prior 7D = May 2..8
        val currentRun1 = StopwatchSession(
            id = 201L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_500_000L, // 25 min -> 5 km @ 5:00/km
            sessionDate = "2026-05-15",
            sessionTimestamp = epochAtDay(today, 7),
            createdAt = epochAtDay(today, 7),
            distanceMeters = 5_000,
            distanceCm = 500_000L,
            avgPaceSecPerKm = 300,
            topSpeedKmh = 13.8f,
            caloriesKcal = 350,
            cadenceSpm = 176,
            stepsCount = 4_800,
            routePoints = listOf(
                com.luckydev.deltarun.domain.model.RoutePoint(12.9716, 77.5946, cumulativeMeters = 0.0),
                com.luckydev.deltarun.domain.model.RoutePoint(12.9726, 77.5956, cumulativeMeters = 150.0)
            )
        )
        val currentRun2 = StopwatchSession(
            id = 202L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 2_400_000L, // 40 min -> 7 km
            sessionDate = "2026-05-12",
            sessionTimestamp = epochAtDay(today.minusDays(3), 7),
            createdAt = epochAtDay(today.minusDays(3), 7),
            distanceMeters = 7_000,
            distanceCm = 700_000L,
            avgPaceSecPerKm = 342,
            topSpeedKmh = 12.6f,
            caloriesKcal = 480,
            stepsCount = 6_700
        )
        val priorWeekRun = StopwatchSession(
            id = 203L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_800_000L, // 30 min -> 4 km (so current 7D 12km vs prior 7D 4km = +200%)
            sessionDate = "2026-05-05",
            sessionTimestamp = epochAtDay(today.minusDays(10), 7),
            createdAt = epochAtDay(today.minusDays(10), 7),
            distanceMeters = 4_000,
            distanceCm = 400_000L,
            avgPaceSecPerKm = 450,
            caloriesKcal = 280,
            stepsCount = 4_000
        )

        val settings = AppSettings(
            dailyStepsGoal = 10_000,
            dailyDistanceGoalMeters = 5_000,
            dailyCaloriesGoalKcal = 500,
            dailyActiveMinutesGoal = 45
        )
        val hcExternal = SyncedWorkoutSummary(
            id = "ext_1",
            title = "Trail Recovery",
            exerciseTypeLabel = "Hiking",
            startTimeMs = epochAtDay(today.minusDays(1), 18),
            durationMs = 1_200_000L, // 20 min
            dataOriginPackage = "com.garmin.connect",
            isFromDeltaRun = false,
            distanceMeters = 2_000,
            caloriesKcal = 180,
            avgHeartRateBpm = 132,
            notes = "Easy evening hike"
        )
        val hcState = HealthConnectUiState(
            availability = HealthConnectAvailability.AVAILABLE,
            hasAnyReadPermission = true,
            canReadExercise = true,
            recentWorkouts = listOf(hcExternal)
        )

        val model7d = FitnessDashboardCalculator.compute(
            timeframe = StatsTimeframe.WEEK_7D,
            healthState = hcState,
            sessions = listOf(currentRun1, currentRun2, priorWeekRun),
            settings = settings,
            timeZone = utcTimeZone,
            nowMs = epochAtDay(today, 12),
            syncedSessionIds = setOf("201")
        )

        // Period-scaled goals for 7 days
        assertEquals(70_000L, model7d.periodStepsGoal)
        assertEquals(35_000L, model7d.periodDistanceGoalMeters)
        assertEquals(3_500, model7d.periodCaloriesGoalKcal)
        assertEquals(315, model7d.periodActiveMinutesGoal)

        // Period deep analytics
        assertEquals(7_000, model7d.periodLongestRunMeters)
        assertEquals(300, model7d.periodFastestPaceSecPerKm)
        assertTrue(model7d.periodAvgSpeedKmh > 0f)
        assertTrue(model7d.periodBurnRateKcalPerMin > 0f)
        assertEquals(2, model7d.periodActiveDaysCount)
        assertTrue(model7d.periodTotalEffort > 0)
        assertEquals(200, model7d.periodDistanceDeltaPercent)
        assertEquals(100, model7d.periodWorkoutsDeltaPercent)

        // Sync tracking: 201 is synced, 202 and 203 are not synced -> 2 unsynced local runs
        assertEquals(2, model7d.unsyncedLocalWorkoutsCount)
        val item201 = model7d.unifiedWorkouts.first { it.sessionId == 201L }
        val item202 = model7d.unifiedWorkouts.first { it.sessionId == 202L }
        val itemExt = model7d.unifiedWorkouts.first { it.isFromHealthConnectExternal && it.title == "Trail Recovery" }
        assertTrue(item201.isSyncedToHealthConnect)
        assertEquals(2, item201.routePointsCount)
        assertFalse(item202.isSyncedToHealthConnect)
        assertEquals(2_000, itemExt.distanceMeters)
        assertEquals(180, itemExt.caloriesKcal)
        assertEquals(132, itemExt.avgHeartRateBpm)
        assertEquals("Easy evening hike", itemExt.notes)

        val model30d = FitnessDashboardCalculator.compute(
            timeframe = StatsTimeframe.MONTH_30D,
            healthState = hcState,
            sessions = listOf(currentRun1, currentRun2, priorWeekRun),
            settings = settings,
            timeZone = utcTimeZone,
            nowMs = epochAtDay(today, 12),
            syncedSessionIds = setOf("201")
        )
        assertEquals(30, model30d.chartBuckets.size)
        assertEquals(300_000L, model30d.periodStepsGoal)
        assertEquals(150_000L, model30d.periodDistanceGoalMeters)
        assertEquals(16_000L, model30d.periodDistanceMeters)
        assertEquals(4, model30d.unifiedWorkouts.size)
    }
}
