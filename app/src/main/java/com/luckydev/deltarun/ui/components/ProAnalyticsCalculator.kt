package com.luckydev.deltarun.ui.components

import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class TrendBarPoint(
    val label: String,
    val speedKmh: Float,
    val normalized: Float
)

data class RacePrediction(
    val distanceLabel: String,
    val distanceMeters: Int,
    val predictedMs: Long,
    val paceSecPerKm: Int
)

data class AthleteAnalyticsSummary(
    val totalSessions: Int = 0,
    val weeklySessions: Int = 0,
    val totalDistanceMeters: Long = 0L,
    val weeklyDistanceMeters: Long = 0L,
    val totalCaloriesKcal: Int = 0,
    val consistencyScore: Int = 0,
    val peakSpeedKmh: Float = 0f,
    val estimatedVo2Max: Int = 0,
    val fitnessTier: String = "BASELINE READY",
    val recoveryHoursRecommended: Int = 12,
    val trendBars: List<TrendBarPoint> = emptyList(),
    val racePredictions: List<RacePrediction> = emptyList(),
    val speed100Mps: Double? = null,
    val split200Per100Sec: Double? = null,
    val split400Per100Sec: Double? = null,
    val avgSpeedKmh: Float = 0f,
    val avgPaceSecPerKm: Int = 0,
    val recentFormDeltaPercent: Int = 0,
    val sprintSessionsCount: Int = 0,
    val enduranceSessionsCount: Int = 0
)

object AthleteAnalyticsCalculator {

    private const val WEEK_MS = 7L * 24L * 3_600_000L

    fun compute(
        sessions: List<StopwatchSession>,
        best100m: StopwatchSession?,
        best200m: StopwatchSession?,
        best400m: StopwatchSession?,
        nowMs: Long = System.currentTimeMillis()
    ): AthleteAnalyticsSummary {
        if (sessions.isEmpty()) {
            return AthleteAnalyticsSummary()
        }

        val weeklyCutOff = nowMs - WEEK_MS
        val weeklyList = sessions.filter { it.sessionTimestamp >= weeklyCutOff }

        fun sessionDistanceMeters(s: StopwatchSession): Int = when (s.distance) {
            SprintDistance.D100M -> 100
            SprintDistance.D200M -> 200
            SprintDistance.D400M -> 400
            SprintDistance.CUSTOM -> if (s.distanceMeters > 0) s.distanceMeters else s.targetMeters
            SprintDistance.LONG_RUN -> s.distanceMeters
        }

        fun sessionSpeedKmh(s: StopwatchSession): Float {
            if (s.topSpeedKmh > 0.5f) return s.topSpeedKmh
            val meters = sessionDistanceMeters(s)
            val sec = s.elapsedTimeMs / 1000.0
            return if (meters > 0 && sec > 0.4) {
                ((meters / sec) * 3.6).toFloat().coerceIn(1f, 45f)
            } else {
                0f
            }
        }

        val totalMeters = sessions.sumOf { sessionDistanceMeters(it).toLong() }
        val weeklyMeters = weeklyList.sumOf { sessionDistanceMeters(it).toLong() }
        val totalCalories = sessions.sumOf {
            if (it.caloriesKcal > 0) it.caloriesKcal else (sessionDistanceMeters(it) * 0.065).roundToInt()
        }

        val speeds = sessions.map(::sessionSpeedKmh).filter { it > 0.5f }
        val peakSpeed = speeds.maxOrNull() ?: 0f
        val avgSpeed = if (speeds.isNotEmpty()) speeds.average().toFloat() else 0f
        val avgPace = if (avgSpeed > 0.5f) {
            (3600f / avgSpeed).roundToInt().coerceIn(60, 3599)
        } else {
            0
        }
        val sprintCount = sessions.count {
            sessionDistanceMeters(it) <= 400 && !it.distance.isGpsTracked
        }
        val enduranceCount = (sessions.size - sprintCount).coerceAtLeast(0)

        val consistency = if (speeds.size <= 1) {
            100
        } else {
            val mean = speeds.average()
            val variance = speeds.sumOf { (it - mean) * (it - mean) } / speeds.size
            val cv = (sqrt(variance) / mean).coerceIn(0.0, 0.8)
            (100.0 - cv * 110.0).roundToInt().coerceIn(42, 99)
        }

        // VO2max approximation using Cooper/Daniels style speed reserve
        val enduranceSpeedMpm = sessions
            .filter { sessionDistanceMeters(it) >= 400 && it.elapsedTimeMs >= 30_000L }
            .maxOfOrNull { s ->
                val meters = sessionDistanceMeters(s)
                meters / (s.elapsedTimeMs / 60_000.0)
            } ?: (peakSpeed * 1000.0 / 60.0 * 0.72)

        val vo2 = if (enduranceSpeedMpm > 40.0) {
            (enduranceSpeedMpm * 0.2 + 3.5).roundToInt().coerceIn(28, 82)
        } else {
            0
        }

        val tier = when {
            peakSpeed >= 29f && totalMeters >= 3000 -> "ELITE HYBRID"
            peakSpeed >= 27f -> "SPRINT EXPLOSIVE"
            weeklyMeters >= 10_000L -> "ROAD ENDURANCE"
            sessions.size >= 5 -> "TRACK ALL-ROUNDER"
            else -> "RISING ATHLETE"
        }

        val recent = sessions.sortedBy { it.sessionTimestamp }.takeLast(7)
        val recentMaxSpeed = recent.maxOfOrNull(::sessionSpeedKmh)?.coerceAtLeast(1f) ?: 1f
        val trendBars = recent.map { s ->
            val spd = sessionSpeedKmh(s)
            TrendBarPoint(
                label = if (s.distance == SprintDistance.CUSTOM) "C${s.targetMeters}" else s.distance.code,
                speedKmh = spd,
                normalized = (spd / recentMaxSpeed).coerceIn(0.18f, 1f)
            )
        }
        val recentFormDelta = if (recent.size >= 4) {
            val splitIdx = recent.size / 2
            val earlierSpeeds = recent.take(splitIdx).map(::sessionSpeedKmh).filter { it > 0.5f }
            val latestSpeeds = recent.drop(splitIdx).map(::sessionSpeedKmh).filter { it > 0.5f }
            if (earlierSpeeds.isNotEmpty() && latestSpeeds.isNotEmpty()) {
                val baseAvg = earlierSpeeds.average()
                val latestAvg = latestSpeeds.average()
                (((latestAvg - baseAvg) / baseAvg) * 100.0).roundToInt().coerceIn(-50, 50)
            } else {
                0
            }
        } else {
            0
        }

        // Anchor Riegel predictor on best valid run (>= 100m & >= 6s)
        val anchor = listOfNotNull(best400m, best200m, best100m).firstOrNull {
            it.elapsedTimeMs >= 6_000L
        } ?: sessions.firstOrNull { sessionDistanceMeters(it) >= 100 && it.elapsedTimeMs >= 6_000L }

        val predictions = if (anchor != null) {
            val d1 = sessionDistanceMeters(anchor).toDouble().coerceAtLeast(100.0)
            val t1 = anchor.elapsedTimeMs.toDouble()
            listOf(
                "100M" to 100,
                "200M" to 200,
                "400M" to 400,
                "800M" to 800,
                "1500M" to 1500,
                "5K" to 5000
            ).map { (label, d2) ->
                val t2Ms = (t1 * (d2 / d1).pow(1.06)).toLong().coerceAtLeast(1_000L)
                val pace = ((t2Ms / 1000.0) * (1000.0 / d2)).roundToInt().coerceIn(60, 1800)
                RacePrediction(label, d2, t2Ms, pace)
            }
        } else {
            emptyList()
        }

        val recoveryHours = when {
            weeklyMeters >= 20_000L -> 36
            weeklyMeters >= 8_000L -> 24
            else -> 12
        }

        return AthleteAnalyticsSummary(
            totalSessions = sessions.size,
            weeklySessions = weeklyList.size,
            totalDistanceMeters = totalMeters,
            weeklyDistanceMeters = weeklyMeters,
            totalCaloriesKcal = totalCalories,
            consistencyScore = consistency,
            peakSpeedKmh = peakSpeed,
            estimatedVo2Max = vo2,
            fitnessTier = tier,
            recoveryHoursRecommended = recoveryHours,
            trendBars = trendBars,
            racePredictions = predictions,
            speed100Mps = best100m?.takeIf { it.elapsedTimeMs > 0 }?.let { 100.0 / (it.elapsedTimeMs / 1000.0) },
            split200Per100Sec = best200m?.takeIf { it.elapsedTimeMs > 0 }?.let { it.elapsedTimeMs / 2000.0 },
            split400Per100Sec = best400m?.takeIf { it.elapsedTimeMs > 0 }?.let { it.elapsedTimeMs / 4000.0 },
            avgSpeedKmh = avgSpeed,
            avgPaceSecPerKm = avgPace,
            recentFormDeltaPercent = recentFormDelta,
            sprintSessionsCount = sprintCount,
            enduranceSessionsCount = enduranceCount
        )
    }
}
