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
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class TrainingDayEntry(
    val dayLetter: String,
    val dateIso: String,
    val shortDateLabel: String,
    val distanceMeters: Int,
    val durationMs: Long,
    val caloriesKcal: Int,
    val elevationGainMeters: Int,
    val relativeEffort: Int,
    val runsCount: Int,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class WeeklyProgressPoint(
    val weekIndex: Int, // 0 = oldest (11 weeks ago), 11 = current week
    val weekStartMs: Long,
    val weekEndMs: Long,
    val rangeLabel: String,
    val shortRangeLabel: String,
    val monthTag: String?,
    val distanceMeters: Long,
    val durationMs: Long,
    val elevationGainMeters: Int,
    val caloriesKcal: Int,
    val avgPaceSecPerKm: Int,
    val runsCount: Int,
    val relativeEffort: Int,
    val dailyEntries: List<TrainingDayEntry>
)

data class MonthCalendarDot(
    val dayOfMonth: Int,
    val isActive: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class DistanceRacePrediction(
    val distanceLabel: String, // "5K", "10K"
    val distanceMeters: Int,
    val predictedMs: Long,
    val paceSecPerKm: Int,
    val deltaFromBaselineMs: Long? // positive = faster improvement (green down arrow), negative = slower
)

data class BestEffortEntry(
    val id: String,
    val title: String,
    val badgeCode: String, // "PR", "2", "100", "200", "400", "MAX"
    val isGoldPr: Boolean,
    val achievedTimestampMs: Long,
    val dateLabel: String,
    val formattedValue: String,
    val distanceMeters: Int,
    val sessionId: Long
)

data class RunningAchievement(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeShort: String,
    val currentText: String,
    val progressFraction: Float,
    val isUnlocked: Boolean,
    val unlockedTimestampMs: Long? = null
)

data class RunningProgressSummary(
    val weeklyPoints12W: List<WeeklyProgressPoint> = emptyList(),
    val currentWeek: WeeklyProgressPoint? = null,
    val previousWeek: WeeklyProgressPoint? = null,
    val weeklyStreakCount: Int = 0,
    val longestWeeklyStreak: Int = 0,
    val monthLabel: String = "This month",
    val monthLeadingBlanks: Int = 0,
    val monthDots: List<MonthCalendarDot> = emptyList(),
    val racePredictions5k10k: List<DistanceRacePrediction> = emptyList(),
    val bestEfforts: List<BestEffortEntry> = emptyList(),
    val weeklyRunsCompleted: Int = 0,
    val weeklyRunsGoal: Int = 4,
    val weeklyRunsProgress: Float = 0f,
    val weeklyDistanceMeters: Long = 0L,
    val weeklyDistanceGoalMeters: Int = 20_000,
    val weeklyDistanceProgress: Float = 0f,
    val currentWeekEffort: Int = 0,
    val previousWeekEffort: Int = 0,
    val effortDeltaPercent: Int? = null,
    val distanceDeltaPercent: Int? = null,
    val achievements: List<RunningAchievement> = emptyList(),
    val unlockedAchievementsCount: Int = 0
)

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
        val predictions = compute5k10kPredictions(sessions, nowMs)

        // 5K, 10K, Sprint & Longest Best Efforts
        val bestEfforts = computeBestEfforts(sessions, monthDayYearFmt)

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
        val achievements = computeAchievements(sessions, longestStreak)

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

    private fun compute5k10kPredictions(
        sessions: List<StopwatchSession>,
        nowMs: Long
    ): List<DistanceRacePrediction> {
        val candidates = sessions.filter { s ->
            val m = effectiveMetersOf(s)
            m >= 200 && s.elapsedTimeMs >= 20_000L
        }
        if (candidates.isEmpty()) return emptyList()

        val recentCutoff = nowMs - 90L * DAY_MS
        val recentPool = candidates.filter { it.sessionTimestamp >= recentCutoff }
        val activePool = if (recentPool.isNotEmpty()) recentPool else candidates

        fun predictFromPool(pool: List<StopwatchSession>, targetMeters: Int): Pair<Long, Int>? {
            // Prefer endurance anchors (>= 800m) when available so 100m sprints don't skew marathon pace
            val endurance = pool.filter { effectiveMetersOf(it) >= 800 && it.elapsedTimeMs >= 120_000L }
            val chosenPool = if (endurance.isNotEmpty()) endurance else pool
            val bestTimeMs = chosenPool.minOfOrNull { s ->
                val d1 = effectiveMetersOf(s).toDouble().coerceAtLeast(200.0)
                val t1 = s.elapsedTimeMs.toDouble()
                (t1 * (targetMeters / d1).pow(1.06)).roundToLong()
            } ?: return null
            val safeMs = bestTimeMs.coerceIn(60_000L, 14_400_000L)
            val pace = ((safeMs / 1000.0) * (1000.0 / targetMeters)).roundToInt().coerceIn(90, 1800)
            return safeMs to pace
        }

        // Baseline pool: sessions strictly older than 14 days (or all except newest run if span >= 1 day)
        val olderThan14d = candidates.filter { it.sessionTimestamp < nowMs - 14L * DAY_MS }
        val baselinePool = when {
            olderThan14d.isNotEmpty() -> olderThan14d
            candidates.size >= 2 -> {
                val sortedByTime = candidates.sortedBy { it.sessionTimestamp }
                val latestTs = sortedByTime.last().sessionTimestamp
                val withoutLatest = sortedByTime.dropLast(1)
                if (latestTs - withoutLatest.first().sessionTimestamp >= DAY_MS) withoutLatest else emptyList()
            }
            else -> emptyList()
        }

        return listOf("5K" to 5_000, "10K" to 10_000).mapNotNull { (label, meters) ->
            val (curMs, pace) = predictFromPool(activePool, meters) ?: return@mapNotNull null
            val baselineMs = if (baselinePool.isNotEmpty()) predictFromPool(baselinePool, meters)?.first else null
            val delta = baselineMs?.let { it - curMs }
            DistanceRacePrediction(
                distanceLabel = label,
                distanceMeters = meters,
                predictedMs = curMs,
                paceSecPerKm = pace,
                deltaFromBaselineMs = delta
            )
        }
    }

    private fun computeBestEfforts(
        sessions: List<StopwatchSession>,
        dateFmt: SimpleDateFormat
    ): List<BestEffortEntry> {
        if (sessions.isEmpty()) return emptyList()
        val result = mutableListOf<BestEffortEntry>()

        // 5K Best Efforts (runs >= 5,000m, prorated to exact 5,000m effort time)
        val qualifying5k = sessions
            .mapNotNull { s ->
                val m = effectiveMetersOf(s)
                if (m >= 5_000 && s.elapsedTimeMs >= 300_000L) {
                    val norm5kMs = (s.elapsedTimeMs * (5_000.0 / m)).roundToLong()
                    s to norm5kMs
                } else null
            }
            .sortedBy { it.second }

        qualifying5k.firstOrNull()?.let { (s, ms) ->
            result.add(
                BestEffortEntry(
                    id = "best_5k_1",
                    title = "5K PR",
                    badgeCode = "PR",
                    isGoldPr = true,
                    achievedTimestampMs = s.sessionTimestamp,
                    dateLabel = dateFmt.format(Date(s.sessionTimestamp)),
                    formattedValue = formatRaceTime(ms),
                    distanceMeters = 5_000,
                    sessionId = s.id
                )
            )
        }
        qualifying5k.getOrNull(1)?.let { (s, ms) ->
            result.add(
                BestEffortEntry(
                    id = "best_5k_2",
                    title = "2nd-fastest 5K",
                    badgeCode = "2",
                    isGoldPr = false,
                    achievedTimestampMs = s.sessionTimestamp,
                    dateLabel = dateFmt.format(Date(s.sessionTimestamp)),
                    formattedValue = formatRaceTime(ms),
                    distanceMeters = 5_000,
                    sessionId = s.id
                )
            )
        }

        // 10K Best Efforts
        val qualifying10k = sessions
            .mapNotNull { s ->
                val m = effectiveMetersOf(s)
                if (m >= 10_000 && s.elapsedTimeMs >= 900_000L) {
                    val norm10kMs = (s.elapsedTimeMs * (10_000.0 / m)).roundToLong()
                    s to norm10kMs
                } else null
            }
            .sortedBy { it.second }

        qualifying10k.firstOrNull()?.let { (s, ms) ->
            result.add(
                BestEffortEntry(
                    id = "best_10k_1",
                    title = "10K PR",
                    badgeCode = "PR",
                    isGoldPr = true,
                    achievedTimestampMs = s.sessionTimestamp,
                    dateLabel = dateFmt.format(Date(s.sessionTimestamp)),
                    formattedValue = formatRaceTime(ms),
                    distanceMeters = 10_000,
                    sessionId = s.id
                )
            )
        }
        qualifying10k.getOrNull(1)?.let { (s, ms) ->
            result.add(
                BestEffortEntry(
                    id = "best_10k_2",
                    title = "2nd-fastest 10K",
                    badgeCode = "2",
                    isGoldPr = false,
                    achievedTimestampMs = s.sessionTimestamp,
                    dateLabel = dateFmt.format(Date(s.sessionTimestamp)),
                    formattedValue = formatRaceTime(ms),
                    distanceMeters = 10_000,
                    sessionId = s.id
                )
            )
        }

        // Track Sprint PRs (100M / 200M / 400M) + Longest Run
        sessions.filter { it.distance == SprintDistance.D400M && it.elapsedTimeMs > 0L }
            .minByOrNull { it.elapsedTimeMs }?.let { s ->
                result.add(
                    BestEffortEntry(
                        id = "best_400m",
                        title = "400M PR",
                        badgeCode = "400",
                        isGoldPr = true,
                        achievedTimestampMs = s.sessionTimestamp,
                        dateLabel = dateFmt.format(Date(s.sessionTimestamp)),
                        formattedValue = formatSprintTime(s.elapsedTimeMs),
                        distanceMeters = 400,
                        sessionId = s.id
                    )
                )
            }
        sessions.filter { it.distance == SprintDistance.D200M && it.elapsedTimeMs > 0L }
            .minByOrNull { it.elapsedTimeMs }?.let { s ->
                result.add(
                    BestEffortEntry(
                        id = "best_200m",
                        title = "200M PR",
                        badgeCode = "200",
                        isGoldPr = true,
                        achievedTimestampMs = s.sessionTimestamp,
                        dateLabel = dateFmt.format(Date(s.sessionTimestamp)),
                        formattedValue = formatSprintTime(s.elapsedTimeMs),
                        distanceMeters = 200,
                        sessionId = s.id
                    )
                )
            }
        sessions.filter { it.distance == SprintDistance.D100M && it.elapsedTimeMs > 0L }
            .minByOrNull { it.elapsedTimeMs }?.let { s ->
                result.add(
                    BestEffortEntry(
                        id = "best_100m",
                        title = "100M PR",
                        badgeCode = "100",
                        isGoldPr = true,
                        achievedTimestampMs = s.sessionTimestamp,
                        dateLabel = dateFmt.format(Date(s.sessionTimestamp)),
                        formattedValue = formatSprintTime(s.elapsedTimeMs),
                        distanceMeters = 100,
                        sessionId = s.id
                    )
                )
            }

        sessions.maxByOrNull { effectiveMetersOf(it) }?.let { s ->
            val m = effectiveMetersOf(s)
            if (m >= 500) {
                val kmText = String.format(Locale.US, "%.2f km", m / 1000.0)
                result.add(
                    BestEffortEntry(
                        id = "best_longest",
                        title = "Longest Run",
                        badgeCode = "MAX",
                        isGoldPr = false,
                        achievedTimestampMs = s.sessionTimestamp,
                        dateLabel = dateFmt.format(Date(s.sessionTimestamp)),
                        formattedValue = "$kmText · ${formatRaceTime(s.elapsedTimeMs)}",
                        distanceMeters = m,
                        sessionId = s.id
                    )
                )
            }
        }

        return result
    }

    private fun computeAchievements(
        sessions: List<StopwatchSession>,
        longestWeeklyStreak: Int
    ): List<RunningAchievement> {
        val sorted = sessions.sortedBy { it.sessionTimestamp }
        val totalRuns = sorted.size
        val maxSingleMeters = sorted.maxOfOrNull { effectiveMetersOf(it) } ?: 0

        var runningDist = 0L
        var dist50kTs: Long? = null
        var runningCal = 0
        var cal2500Ts: Long? = null
        var runningElev = 0
        var elev250Ts: Long? = null

        sorted.forEach { s ->
            runningDist += effectiveMetersOf(s)
            if (dist50kTs == null && runningDist >= 50_000L) dist50kTs = s.sessionTimestamp
            runningCal += effectiveCaloriesOf(s)
            if (cal2500Ts == null && runningCal >= 2_500) cal2500Ts = s.sessionTimestamp
            runningElev += s.elevationGainMeters.coerceAtLeast(0)
            if (elev250Ts == null && runningElev >= 250) elev250Ts = s.sessionTimestamp
        }

        val first5kTs = sorted.firstOrNull { effectiveMetersOf(it) >= 5_000 }?.sessionTimestamp
        val first10kTs = sorted.firstOrNull { effectiveMetersOf(it) >= 10_000 }?.sessionTimestamp

        return listOf(
            RunningAchievement(
                id = "first_stride",
                title = "First Stride",
                subtitle = "Record your first run",
                badgeShort = "1ST",
                currentText = "${totalRuns.coerceAtMost(1)}/1",
                progressFraction = if (totalRuns >= 1) 1f else 0f,
                isUnlocked = totalRuns >= 1,
                unlockedTimestampMs = sorted.firstOrNull()?.sessionTimestamp
            ),
            RunningAchievement(
                id = "finisher_5k",
                title = "5K Finisher",
                subtitle = "Complete a 5 km run",
                badgeShort = "5K",
                currentText = "${String.format(Locale.US, "%.1f", (maxSingleMeters.coerceAtMost(5_000) / 1000.0))}/5.0 km",
                progressFraction = (maxSingleMeters / 5_000f).coerceIn(0f, 1f),
                isUnlocked = maxSingleMeters >= 5_000,
                unlockedTimestampMs = first5kTs
            ),
            RunningAchievement(
                id = "conqueror_10k",
                title = "10K Conqueror",
                subtitle = "Complete a 10 km run",
                badgeShort = "10K",
                currentText = "${String.format(Locale.US, "%.1f", (maxSingleMeters.coerceAtMost(10_000) / 1000.0))}/10.0 km",
                progressFraction = (maxSingleMeters / 10_000f).coerceIn(0f, 1f),
                isUnlocked = maxSingleMeters >= 10_000,
                unlockedTimestampMs = first10kTs
            ),
            RunningAchievement(
                id = "streak_3w",
                title = "3-Week Flame",
                subtitle = "Run 3 consecutive weeks",
                badgeShort = "3W",
                currentText = "${longestWeeklyStreak.coerceAtMost(3)}/3 wks",
                progressFraction = (longestWeeklyStreak / 3f).coerceIn(0f, 1f),
                isUnlocked = longestWeeklyStreak >= 3
            ),
            RunningAchievement(
                id = "club_50k",
                title = "50 km Club",
                subtitle = "Run 50 km cumulative",
                badgeShort = "50K",
                currentText = "${String.format(Locale.US, "%.1f", (runningDist.coerceAtMost(50_000L) / 1000.0))}/50 km",
                progressFraction = (runningDist / 50_000f).coerceIn(0f, 1f),
                isUnlocked = runningDist >= 50_000L,
                unlockedTimestampMs = dist50kTs
            ),
            RunningAchievement(
                id = "calorie_torch",
                title = "Calorie Torch",
                subtitle = "Burn 2,500 kcal running",
                badgeShort = "KCAL",
                currentText = "${runningCal.coerceAtMost(2_500)}/2,500",
                progressFraction = (runningCal / 2_500f).coerceIn(0f, 1f),
                isUnlocked = runningCal >= 2_500,
                unlockedTimestampMs = cal2500Ts
            ),
            RunningAchievement(
                id = "hill_climber",
                title = "Hill Climber",
                subtitle = "Climb 250 m elevation",
                badgeShort = "250M",
                currentText = "${runningElev.coerceAtMost(250)}/250 m",
                progressFraction = (runningElev / 250f).coerceIn(0f, 1f),
                isUnlocked = runningElev >= 250,
                unlockedTimestampMs = elev250Ts
            ),
            RunningAchievement(
                id = "veteran_10",
                title = "10 Sessions",
                subtitle = "Log 10 timed workouts",
                badgeShort = "10X",
                currentText = "${totalRuns.coerceAtMost(10)}/10",
                progressFraction = (totalRuns / 10f).coerceIn(0f, 1f),
                isUnlocked = totalRuns >= 10,
                unlockedTimestampMs = sorted.getOrNull(9)?.sessionTimestamp
            )
        )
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

    fun formatRaceTime(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    private fun formatSprintTime(ms: Long): String {
        val totalSec = (ms / 1000L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        val centi = (ms % 1000L) / 10L
        return if (mins > 0L) {
            String.format(Locale.US, "%d:%02d.%02d", mins, secs, centi)
        } else {
            String.format(Locale.US, "%d.%02ds", secs, centi)
        }
    }
}
