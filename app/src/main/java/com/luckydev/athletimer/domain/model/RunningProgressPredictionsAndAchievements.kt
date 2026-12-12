package com.luckydev.athletimer.domain.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal object RunningProgressPredictionsAndAchievements {

    private const val DAY_MS = 24L * 3_600_000L

    fun compute5k10kPredictions(
        sessions: List<StopwatchSession>,
        nowMs: Long
    ): List<DistanceRacePrediction> {
        val candidates = sessions.filter { s ->
            val m = RunningProgressCalculator.effectiveMetersOf(s)
            m >= 200 && s.elapsedTimeMs >= 20_000L
        }
        if (candidates.isEmpty()) return emptyList()

        val recentCutoff = nowMs - 90L * DAY_MS
        val recentPool = candidates.filter { it.sessionTimestamp >= recentCutoff }
        val activePool = if (recentPool.isNotEmpty()) recentPool else candidates

        fun predictFromPool(pool: List<StopwatchSession>, targetMeters: Int): Pair<Long, Int>? {
            // Prefer endurance anchors (>= 800m) when available so 100m sprints don't skew marathon pace
            val endurance = pool.filter {
                RunningProgressCalculator.effectiveMetersOf(it) >= 800 && it.elapsedTimeMs >= 120_000L
            }
            val chosenPool = if (endurance.isNotEmpty()) endurance else pool
            val bestTimeMs = chosenPool.minOfOrNull { s ->
                val d1 = RunningProgressCalculator.effectiveMetersOf(s).toDouble().coerceAtLeast(200.0)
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

    fun computeBestEfforts(
        sessions: List<StopwatchSession>,
        dateFmt: SimpleDateFormat
    ): List<BestEffortEntry> {
        if (sessions.isEmpty()) return emptyList()
        val result = mutableListOf<BestEffortEntry>()

        // 5K Best Efforts (runs >= 5,000m, prorated to exact 5,000m effort time)
        val qualifying5k = sessions
            .mapNotNull { s ->
                val m = RunningProgressCalculator.effectiveMetersOf(s)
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
                val m = RunningProgressCalculator.effectiveMetersOf(s)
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

        sessions.maxByOrNull { RunningProgressCalculator.effectiveMetersOf(it) }?.let { s ->
            val m = RunningProgressCalculator.effectiveMetersOf(s)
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

    fun computeAchievements(
        sessions: List<StopwatchSession>,
        longestWeeklyStreak: Int
    ): List<RunningAchievement> {
        val sorted = sessions.sortedBy { it.sessionTimestamp }
        val totalRuns = sorted.size
        val maxSingleMeters = sorted.maxOfOrNull { RunningProgressCalculator.effectiveMetersOf(it) } ?: 0

        var runningDist = 0L
        var dist50kTs: Long? = null
        var runningCal = 0
        var cal2500Ts: Long? = null
        var runningElev = 0
        var elev250Ts: Long? = null

        sorted.forEach { s ->
            runningDist += RunningProgressCalculator.effectiveMetersOf(s)
            if (dist50kTs == null && runningDist >= 50_000L) dist50kTs = s.sessionTimestamp
            runningCal += RunningProgressCalculator.effectiveCaloriesOf(s)
            if (cal2500Ts == null && runningCal >= 2_500) cal2500Ts = s.sessionTimestamp
            runningElev += s.elevationGainMeters.coerceAtLeast(0)
            if (elev250Ts == null && runningElev >= 250) elev250Ts = s.sessionTimestamp
        }

        val first5kTs = sorted.firstOrNull { RunningProgressCalculator.effectiveMetersOf(it) >= 5_000 }?.sessionTimestamp
        val first10kTs = sorted.firstOrNull { RunningProgressCalculator.effectiveMetersOf(it) >= 10_000 }?.sessionTimestamp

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
