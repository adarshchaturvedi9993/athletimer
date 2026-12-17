package com.luckydev.deltarun

import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.FitnessDashboardCalculator
import com.luckydev.deltarun.domain.model.RunningProgressCalculator
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.health.DailyFitnessBucket
import com.luckydev.deltarun.health.HealthConnectAvailability
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.ui.components.AthleteAnalyticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.TimeZone

class AnalyticsAndProgressTest {

    private val utcZone = ZoneOffset.UTC
    private val utcTz: TimeZone = TimeZone.getTimeZone("UTC")

    private fun epochAt(date: LocalDate, hour: Int = 8): Long =
        date.atTime(hour, 0).toInstant(utcZone).toEpochMilli()

    @Test
    fun `athlete analytics calculator outputs consistency trend bars vo2max splits and predictions`() {
        val now = 1_700_000_000_000L
        val s100 = StopwatchSession(
            id = 1L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_400L,
            sessionDate = "2026-12-06",
            sessionTimestamp = now - 3_600_000L,
            createdAt = now - 3_600_000L,
            distanceMeters = 100
        )
        val s200 = StopwatchSession(
            id = 2L,
            distance = SprintDistance.D200M,
            elapsedTimeMs = 23_600L,
            sessionDate = "2026-12-06",
            sessionTimestamp = now - 7_200_000L,
            createdAt = now - 7_200_000L,
            distanceMeters = 200
        )
        val s400 = StopwatchSession(
            id = 3L,
            distance = SprintDistance.D400M,
            elapsedTimeMs = 52_000L,
            sessionDate = "2026-12-06",
            sessionTimestamp = now - 10_800_000L,
            createdAt = now - 10_800_000L,
            distanceMeters = 400
        )
        val longRun = StopwatchSession(
            id = 4L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_200_000L,
            sessionDate = "2026-12-05",
            sessionTimestamp = now - 86_400_000L,
            createdAt = now - 86_400_000L,
            distanceMeters = 5000,
            caloriesKcal = 340,
            topSpeedKmh = 18.4f
        )

        val analytics = AthleteAnalyticsCalculator.compute(
            sessions = listOf(s100, s200, s400, longRun),
            best100m = s100,
            best200m = s200,
            best400m = s400,
            nowMs = now
        )
        assertEquals(4, analytics.totalSessions)
        assertTrue(analytics.consistencyScore in 1..100)
        assertTrue(analytics.estimatedVo2Max > 20)
        assertTrue(analytics.avgSpeedKmh > 0f)
        assertTrue(analytics.avgPaceSecPerKm > 0)
        assertEquals(3, analytics.sprintSessionsCount)
        assertEquals(1, analytics.enduranceSessionsCount)
        assertTrue(analytics.trendBars.isNotEmpty())
        assertTrue(analytics.racePredictions.isNotEmpty())
        assertNotNull(analytics.speed100Mps)
        assertNotNull(analytics.split200Per100Sec)
        assertNotNull(analytics.split400Per100Sec)
    }

    @Test
    fun `fitness dashboard calculator merges local today hydration with empty health connect state`() {
        val model = FitnessDashboardCalculator.compute(
            timeframe = StatsTimeframe.WEEK_7D,
            healthState = HealthConnectUiState(),
            sessions = emptyList(),
            settings = AppSettings(dailyHydrationGoalMl = 2500),
            localTodayHydrationMl = 1250
        )

        assertEquals(1250, model.todayHydrationMl)
        assertEquals(0.5f, model.hydrationGoalProgress, 0.01f)
    }

    @Test
    fun `running progress calculator computes 12 week volume streaks race predictions best efforts and achievements`() {
        // Wednesday 2026-06-10
        val today = LocalDate.of(2026, 6, 10)
        val nowMs = epochAt(today, 18)

        // Baseline run 21 days ago (faster/slower comparison for race prediction delta)
        val oldRun = StopwatchSession(
            id = 1L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_620_000L, // 27:00 for 5K
            sessionDate = today.minusDays(21).toString(),
            sessionTimestamp = epochAt(today.minusDays(21)),
            createdAt = epochAt(today.minusDays(21)),
            distanceMeters = 5_000,
            distanceCm = 500_000L,
            elevationGainMeters = 40,
            caloriesKcal = 340
        )
        // Last week run (1 consecutive week before current week)
        val lastWeekRun = StopwatchSession(
            id = 2L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_560_000L, // 26:00 for 5K
            sessionDate = today.minusWeeks(1).toString(),
            sessionTimestamp = epochAt(today.minusWeeks(1)),
            createdAt = epochAt(today.minusWeeks(1)),
            distanceMeters = 5_000,
            distanceCm = 500_000L,
            elevationGainMeters = 60,
            caloriesKcal = 350
        )
        // Current week 10K PR (faster, improves prediction delta) + Sprint PR
        val current10kPr = StopwatchSession(
            id = 3L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 2_800_000L, // 46:40 for 10K
            sessionDate = today.minusDays(1).toString(),
            sessionTimestamp = epochAt(today.minusDays(1)),
            createdAt = epochAt(today.minusDays(1)),
            distanceMeters = 10_000,
            distanceCm = 1_000_000L,
            elevationGainMeters = 180,
            caloriesKcal = 710
        )
        val currentSprint100 = StopwatchSession(
            id = 4L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_350L,
            sessionDate = today.toString(),
            sessionTimestamp = epochAt(today, 7),
            createdAt = epochAt(today, 7)
        )

        val settings = AppSettings(weeklyRunsGoal = 4, weeklyDistanceGoalMeters = 20_000)
        val summary = RunningProgressCalculator.compute(
            sessions = listOf(oldRun, lastWeekRun, current10kPr, currentSprint100),
            healthState = HealthConnectUiState(),
            settings = settings,
            timeZone = utcTz,
            nowMs = nowMs
        )

        assertEquals(12, summary.weeklyPoints12W.size)
        val currentWeek = requireNotNull(summary.currentWeek)
        assertEquals(2, currentWeek.runsCount)
        assertEquals(10_100L, currentWeek.distanceMeters)
        assertTrue(currentWeek.relativeEffort > 0)

        // Last week + current week = 2 consecutive active weeks
        assertEquals(2, summary.weeklyStreakCount)
        assertEquals(2, summary.longestWeeklyStreak)

        // Race predictions for 5K & 10K with positive improvement delta over older baseline
        assertEquals(2, summary.racePredictions5k10k.size)
        val pred5k = summary.racePredictions5k10k.first { it.distanceLabel == "5K" }
        assertTrue(pred5k.predictedMs > 0L)
        assertTrue((pred5k.deltaFromBaselineMs ?: -1L) > 0L)

        // Best efforts contain 5K PR, 10K PR, 100M PR, and Longest Run
        assertTrue(summary.bestEfforts.any { it.id == "best_5k_1" })
        assertTrue(summary.bestEfforts.any { it.id == "best_10k_1" })
        assertTrue(summary.bestEfforts.any { it.id == "best_100m" })
        assertTrue(summary.bestEfforts.any { it.id == "best_longest" && it.distanceMeters == 10_000 })

        // Achievements unlock First Stride, 5K Finisher, 10K Conqueror, Hill Climber (40+60+180 = 280 >= 250)
        val unlockedIds = summary.achievements.filter { it.isUnlocked }.map { it.id }.toSet()
        assertTrue("first_stride" in unlockedIds)
        assertTrue("finisher_5k" in unlockedIds)
        assertTrue("conqueror_10k" in unlockedIds)
        assertTrue("hill_climber" in unlockedIds)

        // Month calendar dots mark today as active and tomorrow as future
        assertEquals(today.lengthOfMonth(), summary.monthDots.size)
        val todayDot = summary.monthDots.first { it.isToday }
        assertTrue(todayDot.isActive)
        val tomorrowDot = summary.monthDots.first { it.dayOfMonth == today.dayOfMonth + 1 }
        assertTrue(tomorrowDot.isFuture)

        assertEquals("46:40", RunningProgressCalculator.formatRaceTime(2_800_000L))
        assertEquals("1:05:00", RunningProgressCalculator.formatRaceTime(3_900_000L))
    }

    @Test
    fun `running progress calculator merges Health Connect daily buckets when granted`() {
        val today = LocalDate.of(2026, 6, 10)
        val nowMs = epochAt(today, 15)
        val hcState = HealthConnectUiState(
            availability = HealthConnectAvailability.AVAILABLE,
            hasAnyReadPermission = true,
            canReadDistance = true,
            canReadExercise = true,
            canReadCalories = true,
            canReadElevation = true,
            dailyBuckets = listOf(
                DailyFitnessBucket(
                    dateIso = today.toString(),
                    shortLabel = "Wed",
                    fullLabel = "Jun 10",
                    distanceMeters = 8_500,
                    activeMinutes = 42,
                    totalCaloriesKcal = 520,
                    elevationGainMeters = 90,
                    workoutsCount = 1
                )
            )
        )

        val summary = RunningProgressCalculator.compute(
            sessions = emptyList(),
            healthState = hcState,
            settings = AppSettings(weeklyRunsGoal = 4, weeklyDistanceGoalMeters = 20_000),
            timeZone = utcTz,
            nowMs = nowMs
        )

        assertEquals(1, summary.weeklyRunsCompleted)
        assertEquals(8_500L, summary.weeklyDistanceMeters)
        assertEquals(1, summary.weeklyStreakCount)
    }
}
