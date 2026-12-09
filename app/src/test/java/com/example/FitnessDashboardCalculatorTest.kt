package com.example

import com.example.domain.model.AppSettings
import com.example.domain.model.FitnessDashboardCalculator
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.health.DailyFitnessBucket
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectUiState
import com.example.health.StatsTimeframe
import com.example.health.SyncedWorkoutSummary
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
    fun `merges Health Connect daily buckets and deduplicates Athletimer vs external workouts`() {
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
                    title = "Athletimer Long Run",
                    exerciseTypeLabel = "Running",
                    startTimeMs = epochAtDay(today, 7),
                    durationMs = 1_800_000L,
                    dataOriginPackage = "com.luckydev.stopwatch",
                    isFromAthletimer = true
                ),
                SyncedWorkoutSummary(
                    id = "hc_2",
                    title = "Evening Cycling",
                    exerciseTypeLabel = "Cycling",
                    startTimeMs = epochAtDay(yesterday, 18),
                    durationMs = 2_400_000L,
                    dataOriginPackage = "com.strava",
                    isFromAthletimer = false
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

        // Athletimer workout from HC should NOT duplicate localRun; Strava cycling MUST appear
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
}
