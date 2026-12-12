package com.luckydev.athletimer.domain.model

import com.luckydev.athletimer.health.DailyFitnessBucket
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.util.AthletimerLog
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object RunningProgressCalculator {

    private const val DAY_MS = 24L * 3_600_000L
    private const val WEEK_COUNT = 12
    private val DAY_LETTERS = listOf("M", "T", "W", "T", "F", "S", "S")

    fun compute(
        sessions: List<StopwatchSession>,
        healthState: HealthConnectUiState,
        settings: AppSettings,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMs: Long = System.currentTimeMillis()
    ): RunningProgressSummary {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val monthDayFmt = SimpleDateFormat("MMM d", Locale.US).apply { this.timeZone = timeZone }
        val monthDayYearFmt = SimpleDateFormat("MMM d, yyyy", Locale.US).apply { this.timeZone = timeZone }
        val yearFmt = SimpleDateFormat("yyyy", Locale.US).apply { this.timeZone = timeZone }
        val monthUpperFmt = SimpleDateFormat("MMM", Locale.US).apply { this.timeZone = timeZone }
        val monthHeaderFmt = SimpleDateFormat("MMM yyyy", Locale.US).apply { this.timeZone = timeZone }

        val todayCal = startOfDay(nowMs, timeZone)
        val todayIso = isoFmt.format(Date(todayCal.timeInMillis))
        val todayEndExclusiveMs = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis

        // Current Monday..Sunday week bounds
        val currentMondayCal = startOfMondayWeek(nowMs, timeZone)
        val hcByIso = healthState.dailyBuckets.associateBy { it.dateIso }
        val useHcDistance = healthState.hasAnyReadPermission && healthState.canReadDistance
        val useHcExercise = healthState.hasAnyReadPermission && healthState.canReadExercise
        val useHcElevation = healthState.hasAnyReadPermission && healthState.canReadElevation
        val useHcCalories = healthState.hasAnyReadPermission && healthState.canReadCalories

        // Group local sessions by day ISO and week Monday ISO
        val sessionsByIso = mutableMapOf<String, MutableList<StopwatchSession>>()
        val activeWeekStartMsSet = HashSet<Long>()
        val activeDayIsoSet = HashSet<String>()

        sessions.forEach { s ->
            val iso = isoFmt.format(Date(s.sessionTimestamp))
            sessionsByIso.getOrPut(iso) { mutableListOf() }.add(s)
            activeDayIsoSet.add(iso)
            activeWeekStartMsSet.add(startOfMondayWeek(s.sessionTimestamp, timeZone).timeInMillis)
        }
        healthState.dailyBuckets.forEach { b ->
            if (b.workoutsCount > 0 || b.distanceMeters >= 1_000) {
                activeDayIsoSet.add(b.dateIso)
                try {
                    isoFmt.parse(b.dateIso)?.let { d ->
                        activeWeekStartMsSet.add(startOfMondayWeek(d.time, timeZone).timeInMillis)
                    }
                } catch (e: ParseException) {
                    AthletimerLog.w("RunningProgressCalculator", "Failed to parse bucket dateIso=${b.dateIso}", e)
                }
            }
        }

        // Build 12 weeks (oldest at index 0 .. current week at index 11)
        val weekStartCal = (currentMondayCal.clone() as Calendar).apply {
            add(Calendar.WEEK_OF_YEAR, -(WEEK_COUNT - 1))
        }
        var lastMonthMarker = -1
        val weeklyPoints = (0 until WEEK_COUNT).map { wIdx ->
            val wStartMs = weekStartCal.timeInMillis
            val weekEndCal = (weekStartCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
            val wEndInclusiveMs = weekEndCal.timeInMillis + DAY_MS - 1L

            val dayEntries = (0 until 7).map { dIdx ->
                val dayCal = (weekStartCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dIdx) }
                val dayMs = dayCal.timeInMillis
                val iso = isoFmt.format(Date(dayMs))
                val localList = sessionsByIso[iso].orEmpty()
                val hc: DailyFitnessBucket? = hcByIso[iso]

                val localDist = localList.sumOf { effectiveMetersOf(it) }
                val localDur = localList.sumOf { it.elapsedTimeMs }
                val localCal = localList.sumOf { effectiveCaloriesOf(it) }
                val localElev = localList.sumOf { it.elevationGainMeters.coerceAtLeast(0) }
                val localEffort = localList.sumOf { calculateSessionEffort(it) }
                val localRuns = localList.size

                val dist = if (useHcDistance && hc != null) maxOf(hc.distanceMeters, localDist) else localDist
                val dur = if (useHcExercise && hc != null) maxOf(hc.activeMinutes * 60_000L, localDur) else localDur
                val cal = if (useHcCalories && hc != null) maxOf(hc.totalCaloriesKcal, localCal) else localCal
                val elev = if (useHcElevation && hc != null) maxOf(hc.elevationGainMeters, localElev) else localElev
                val runs = if (useHcExercise && hc != null) maxOf(hc.workoutsCount, localRuns) else localRuns
                val effort = if (localEffort > 0) {
                    localEffort
                } else if (runs > 0 && dur > 0L) {
                    calculateBucketFallbackEffort(dist, dur, elev)
                } else {
                    0
                }

                TrainingDayEntry(
                    dayLetter = DAY_LETTERS[dIdx],
                    dateIso = iso,
                    shortDateLabel = monthDayFmt.format(Date(dayMs)),
                    distanceMeters = dist,
                    durationMs = dur,
                    caloriesKcal = cal,
                    elevationGainMeters = elev,
                    relativeEffort = effort,
                    runsCount = runs,
                    isToday = iso == todayIso,
                    isFuture = dayMs >= todayEndExclusiveMs
                )
            }

            val weekDist = dayEntries.sumOf { it.distanceMeters.toLong() }
            val weekDur = dayEntries.sumOf { it.durationMs }
            val weekElev = dayEntries.sumOf { it.elevationGainMeters }
            val weekCal = dayEntries.sumOf { it.caloriesKcal }
            val weekRuns = dayEntries.sumOf { it.runsCount }
            val weekEffort = dayEntries.sumOf { it.relativeEffort }
            val weekPace = if (weekDist >= 50L && weekDur >= 1_000L) {
                ((weekDur / 1000.0) * (1000.0 / weekDist.toDouble())).roundToInt().coerceIn(60, 3599)
            } else {
                0
            }

            val startDate = Date(wStartMs)
            val endDate = Date(weekEndCal.timeInMillis)
            val sameMonth = weekStartCal.get(Calendar.MONTH) == weekEndCal.get(Calendar.MONTH)
            val rangeLabel = if (sameMonth) {
                "${monthDayFmt.format(startDate)} - ${monthDayFmt.format(endDate)}, ${yearFmt.format(endDate)}"
            } else {
                "${monthDayFmt.format(startDate)} - ${monthDayYearFmt.format(endDate)}"
            }
            val shortRange = "${monthDayFmt.format(startDate)} - ${monthDayFmt.format(endDate)}"

            val midWeekCal = (weekStartCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 3) }
            val midMonth = midWeekCal.get(Calendar.MONTH)
            val monthTag = if (midMonth != lastMonthMarker) {
                lastMonthMarker = midMonth
                monthUpperFmt.format(midWeekCal.time).uppercase(Locale.US)
            } else {
                null
            }

            weekStartCal.add(Calendar.WEEK_OF_YEAR, 1)

            WeeklyProgressPoint(
                weekIndex = wIdx,
                weekStartMs = wStartMs,
                weekEndMs = wEndInclusiveMs,
                rangeLabel = rangeLabel,
                shortRangeLabel = shortRange,
                monthTag = monthTag,
                distanceMeters = weekDist,
                durationMs = weekDur,
                elevationGainMeters = weekElev,
                caloriesKcal = weekCal,
                avgPaceSecPerKm = weekPace,
                runsCount = weekRuns,
                relativeEffort = weekEffort,
                dailyEntries = dayEntries
            )
        }

        val currentWeek = weeklyPoints.lastOrNull()
        val previousWeek = weeklyPoints.getOrNull(weeklyPoints.lastIndex - 1)

        // Weekly Streak calculation (consecutive Monday-Sunday weeks with >=1 recorded run)
        val weeklyStreak = computeCurrentWeeklyStreak(activeWeekStartMsSet, currentMondayCal, timeZone)
        val longestStreak = computeLongestWeeklyStreak(activeWeekStartMsSet, timeZone)

        // Month calendar dot grid (Monday-first alignment)
        val firstOfMonthCal = (todayCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val daysInMonth = firstOfMonthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val leadingBlanks = mondayBasedDayIndex(firstOfMonthCal)
        val monthDots = (1..daysInMonth).map { day ->
            val dCal = (firstOfMonthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }
            val iso = isoFmt.format(dCal.time)
            MonthCalendarDot(
                dayOfMonth = day,
                isActive = activeDayIsoSet.contains(iso),
                isToday = iso == todayIso,
                isFuture = dCal.timeInMillis >= todayEndExclusiveMs
            )
        }

        // Dynamic 5K & 10K Race Predictions + Progress Comparison
        val predictions = RunningProgressPredictionsAndAchievements.compute5k10kPredictions(sessions, nowMs)

        // 5K, 10K, Sprint & Longest Best Efforts
        val bestEfforts = RunningProgressPredictionsAndAchievements.computeBestEfforts(sessions, monthDayYearFmt)

        // Weekly Goals & Relative Effort deltas
        val weeklyRunsCompleted = currentWeek?.runsCount ?: 0
        val weeklyDistance = currentWeek?.distanceMeters ?: 0L
        val currentEffort = currentWeek?.relativeEffort ?: 0
        val prevEffort = previousWeek?.relativeEffort ?: 0
        val effortDeltaPct = if (prevEffort > 0) {
            (((currentEffort - prevEffort).toDouble() / prevEffort) * 100.0).roundToInt()
        } else {
            null
        }
        val prevDist = previousWeek?.distanceMeters ?: 0L
        val distDeltaPct = if (prevDist > 0L) {
            (((weeklyDistance - prevDist).toDouble() / prevDist) * 100.0).roundToInt()
        } else {
            null
        }

        // Achievements computed strictly from real historical records
        val achievements = RunningProgressPredictionsAndAchievements.computeAchievements(sessions, longestStreak)

        return RunningProgressSummary(
            weeklyPoints12W = weeklyPoints,
            currentWeek = currentWeek,
            previousWeek = previousWeek,
            weeklyStreakCount = weeklyStreak,
            longestWeeklyStreak = longestStreak,
            monthLabel = monthHeaderFmt.format(firstOfMonthCal.time),
            monthLeadingBlanks = leadingBlanks,
            monthDots = monthDots,
            racePredictions5k10k = predictions,
            bestEfforts = bestEfforts,
            weeklyRunsCompleted = weeklyRunsCompleted,
            weeklyRunsGoal = settings.weeklyRunsGoal,
            weeklyRunsProgress = (weeklyRunsCompleted.toFloat() / settings.weeklyRunsGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
            weeklyDistanceMeters = weeklyDistance,
            weeklyDistanceGoalMeters = settings.weeklyDistanceGoalMeters,
            weeklyDistanceProgress = (weeklyDistance.toFloat() / settings.weeklyDistanceGoalMeters.coerceAtLeast(1)).coerceIn(0f, 1f),
            currentWeekEffort = currentEffort,
            previousWeekEffort = prevEffort,
            effortDeltaPercent = effortDeltaPct,
            distanceDeltaPercent = distDeltaPct,
            achievements = achievements,
            unlockedAchievementsCount = achievements.count { it.isUnlocked }
        )
    }

    internal fun calculateSessionEffort(s: StopwatchSession): Int {
        if (s.elapsedTimeMs < 3_000L) return 0
        val meters = effectiveMetersOf(s)
        val durationMin = (s.elapsedTimeMs / 60_000.0).coerceAtLeast(0.25)
        val speedMps = if (meters > 0) (meters / (s.elapsedTimeMs / 1000.0)) else 2.4
        val intensity = (speedMps / 2.8).coerceIn(0.65, 2.35)
        val elevFactor = 1.0 + (s.elevationGainMeters.coerceAtLeast(0) / 300.0).coerceAtMost(0.6)
        return (durationMin * intensity * intensity * elevFactor * 2.2)
            .roundToInt()
            .coerceAtLeast(2)
    }

    private fun calculateBucketFallbackEffort(distanceMeters: Int, durationMs: Long, elevM: Int): Int {
        val durationMin = (durationMs / 60_000.0).coerceAtLeast(1.0)
        val speedMps = if (distanceMeters > 0) (distanceMeters / (durationMs / 1000.0)) else 2.4
        val intensity = (speedMps / 2.8).coerceIn(0.65, 2.2)
        val elevFactor = 1.0 + (elevM.coerceAtLeast(0) / 300.0).coerceAtMost(0.6)
        return (durationMin * intensity * intensity * elevFactor * 2.2).roundToInt().coerceAtLeast(3)
    }

    private fun computeCurrentWeeklyStreak(
        activeWeekStarts: Set<Long>,
        currentMondayCal: Calendar,
        timeZone: TimeZone
    ): Int {
        if (activeWeekStarts.isEmpty()) return 0
        val cursor = currentMondayCal.clone() as Calendar
        var streak = 0
        if (!activeWeekStarts.contains(cursor.timeInMillis)) {
            // Allow current week to be in progress if previous week was active
            cursor.add(Calendar.WEEK_OF_YEAR, -1)
            if (!activeWeekStarts.contains(cursor.timeInMillis)) {
                return 0
            }
        }
        while (activeWeekStarts.contains(cursor.timeInMillis)) {
            streak += 1
            cursor.add(Calendar.WEEK_OF_YEAR, -1)
            if (streak >= 520) break
        }
        @Suppress("UNUSED_VARIABLE")
        val unusedTz = timeZone
        return streak
    }

    private fun computeLongestWeeklyStreak(
        activeWeekStarts: Set<Long>,
        timeZone: TimeZone
    ): Int {
        if (activeWeekStarts.isEmpty()) return 0
        val sorted = activeWeekStarts.sorted()
        val cal = Calendar.getInstance(timeZone)
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            cal.timeInMillis = sorted[i - 1]
            cal.add(Calendar.WEEK_OF_YEAR, 1)
            if (cal.timeInMillis == sorted[i]) {
                current += 1
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    internal fun effectiveMetersOf(s: StopwatchSession): Int = when {
        s.distanceMeters > 0 -> s.distanceMeters
        s.effectiveDistanceCm > 0L -> (s.effectiveDistanceCm / 100L).toInt()
        s.distance == SprintDistance.D100M -> 100
        s.distance == SprintDistance.D200M -> 200
        s.distance == SprintDistance.D400M -> 400
        s.distance == SprintDistance.CUSTOM -> s.targetMeters
        else -> 0
    }

    internal fun effectiveCaloriesOf(s: StopwatchSession): Int {
        if (s.caloriesKcal > 0) return s.caloriesKcal
        return (effectiveMetersOf(s) * 0.065).roundToInt()
    }

    private fun startOfDay(epochMs: Long, timeZone: TimeZone): Calendar =
        Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun startOfMondayWeek(epochMs: Long, timeZone: TimeZone): Calendar =
        startOfDay(epochMs, timeZone).apply {
            val offset = mondayBasedDayIndex(this)
            add(Calendar.DAY_OF_YEAR, -offset)
        }

    private fun mondayBasedDayIndex(cal: Calendar): Int = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        else -> 6
    }

    fun formatRaceTime(ms: Long): String =
        RunningProgressPredictionsAndAchievements.formatRaceTime(ms)
}
