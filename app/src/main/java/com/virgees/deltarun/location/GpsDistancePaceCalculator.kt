package com.virgees.deltarun.location

import com.virgees.deltarun.domain.model.RoutePoint
import com.virgees.deltarun.domain.model.RunSplit
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin distance, pace, elevation hysteresis, split capture, and polyline codec
 * extracted from [GpsRunTracker] with zero Android framework dependencies.
 */
class GpsDistancePaceCalculator {

    private val altitudeWindow = ArrayDeque<Double>()
    private var lastAnchorAltitude: Double? = null
    private var lastRecordedRoutePoint: RoutePoint? = null

    var rawDistanceMeters: Double = 0.0
        private set
    var microImuOffsetMeters: Double = 0.0
        private set
    var fusedHighWaterMeters: Double = 0.0
        private set
    var topSpeedKmh: Float = 0f
        private set
    var elevationGainMeters: Double = 0.0
        private set
    private var nextSplitTargetMeters: Int = SPLIT_STEP_METERS
    private var lastSplitElapsedMs: Long = 0L

    private val routePoints = mutableListOf<RoutePoint>()
    private val splits = mutableListOf<RunSplit>()

    fun reset() {
        altitudeWindow.clear()
        lastAnchorAltitude = null
        lastRecordedRoutePoint = null
        rawDistanceMeters = 0.0
        microImuOffsetMeters = 0.0
        fusedHighWaterMeters = 0.0
        topSpeedKmh = 0f
        elevationGainMeters = 0.0
        nextSplitTargetMeters = SPLIT_STEP_METERS
        lastSplitElapsedMs = 0L
        routePoints.clear()
        splits.clear()
    }

    fun clearTransientWindowsOnPauseOrResume() {
        altitudeWindow.clear()
    }

    fun updateMicroImuOffset(deltaMeters: Double, hasGpsAnchor: Boolean): Double {
        if (deltaMeters > 0.0) {
            val leadCap = if (!hasGpsAnchor) {
                MAX_PRE_GPS_IMU_LEAD_METERS
            } else {
                MAX_MICRO_IMU_LEAD_METERS
            }
            microImuOffsetMeters = (microImuOffsetMeters + deltaMeters).coerceAtMost(leadCap)
        }
        fusedHighWaterMeters = maxOf(fusedHighWaterMeters, rawDistanceMeters + microImuOffsetMeters)
        return fusedHighWaterMeters
    }

    fun addAcceptedGpsStep(stepMeters: Double) {
        rawDistanceMeters += stepMeters
        microImuOffsetMeters = (microImuOffsetMeters - stepMeters)
            .coerceIn(0.0, MAX_MICRO_IMU_LEAD_METERS)
        fusedHighWaterMeters = maxOf(fusedHighWaterMeters, rawDistanceMeters + microImuOffsetMeters)
    }

    fun restoreDistanceCm(distanceCm: Long) {
        if (distanceCm <= 0L) return
        val meters = distanceCm / 100.0
        rawDistanceMeters = meters
        microImuOffsetMeters = 0.0
        fusedHighWaterMeters = maxOf(fusedHighWaterMeters, meters)
        nextSplitTargetMeters = ((meters.toInt() / SPLIT_STEP_METERS) + 1) * SPLIT_STEP_METERS
    }

    fun seedInitialAltitudeAndRoutePoint(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double,
        hasAltitude: Boolean = altitudeMeters != 0.0
    ) {
        if (hasAltitude && altitudeMeters.isFinite()) {
            altitudeWindow.addLast(altitudeMeters)
            if (lastAnchorAltitude == null) {
                lastAnchorAltitude = altitudeMeters
            }
        }
        val startPoint = RoutePoint(
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = if (altitudeMeters.isFinite()) altitudeMeters else 0.0,
            cumulativeMeters = fusedHighWaterMeters
        )
        if (routePoints.isEmpty()) {
            routePoints.add(startPoint)
            lastRecordedRoutePoint = startPoint
        }
    }

    fun recordElevationSample(
        altitudeMeters: Double,
        hasAltitude: Boolean = altitudeMeters != 0.0,
        verticalAccuracyMeters: Float? = null
    ) {
        if (!hasAltitude || !altitudeMeters.isFinite()) return
        if (verticalAccuracyMeters != null && verticalAccuracyMeters > MAX_ACCEPTABLE_VERTICAL_ACCURACY_METERS) {
            return
        }
        val currentAnchor = lastAnchorAltitude
        if (currentAnchor != null &&
            abs(altitudeMeters - currentAnchor) > MAX_SINGLE_SAMPLE_ALTITUDE_JUMP_METERS
        ) {
            return
        }
        altitudeWindow.addLast(altitudeMeters)
        if (altitudeWindow.size > 3) {
            altitudeWindow.removeFirst()
        }
        val smoothedAlt = altitudeWindow.average()
        val hysteresisMeters = if (verticalAccuracyMeters != null && verticalAccuracyMeters <= 5f) {
            TIGHT_ELEVATION_GAIN_HYSTERESIS_METERS
        } else {
            ELEVATION_GAIN_HYSTERESIS_METERS
        }
        if (currentAnchor == null) {
            lastAnchorAltitude = smoothedAlt
        } else {
            val altDiff = smoothedAlt - currentAnchor
            if (altDiff >= hysteresisMeters) {
                elevationGainMeters += altDiff
                lastAnchorAltitude = smoothedAlt
            } else if (altDiff <= -hysteresisMeters) {
                lastAnchorAltitude = smoothedAlt
            }
        }
    }

    fun maybeAppendRoutePoint(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double
    ) {
        val lastPoint = lastRecordedRoutePoint
        val distFromLastPoint = if (lastPoint == null) {
            Double.MAX_VALUE
        } else {
            haversineMeters(
                lastPoint.latitude,
                lastPoint.longitude,
                latitude,
                longitude
            )
        }
        if (distFromLastPoint >= ROUTE_POINT_MIN_SPACING_METERS) {
            val newPoint = RoutePoint(
                latitude = latitude,
                longitude = longitude,
                altitudeMeters = altitudeMeters,
                cumulativeMeters = fusedHighWaterMeters
            )
            routePoints.add(newPoint)
            lastRecordedRoutePoint = newPoint
            if (routePoints.size > MAX_ROUTE_POINTS) {
                downsampleRoutePointsLocked()
            }
        }
    }

    fun finalizeEndRoutePoint(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double
    ) {
        val lastPoint = lastRecordedRoutePoint
        if (lastPoint == null) {
            seedInitialAltitudeAndRoutePoint(latitude, longitude, altitudeMeters)
            return
        }
        val distFromLast = haversineMeters(
            lastPoint.latitude,
            lastPoint.longitude,
            latitude,
            longitude
        )
        val minEndDelta = if (routePoints.size == 1) 0.1 else 0.35
        if (distFromLast >= minEndDelta) {
            val endPoint = RoutePoint(
                latitude = latitude,
                longitude = longitude,
                altitudeMeters = altitudeMeters,
                cumulativeMeters = fusedHighWaterMeters
            )
            routePoints.add(endPoint)
            lastRecordedRoutePoint = endPoint
            if (routePoints.size > MAX_ROUTE_POINTS) {
                downsampleRoutePointsLocked()
            }
        }
    }

    fun captureSplits(elapsedRunMs: Long) {
        while (fusedHighWaterMeters >= nextSplitTargetMeters) {
            val splitElapsed = (elapsedRunMs - lastSplitElapsedMs).coerceAtLeast(1000L)
            val paceSecPerKm = computeSplitPaceSecPerKm(splitElapsed, SPLIT_STEP_METERS)
            splits.add(
                RunSplit(
                    splitIndex = splits.size + 1,
                    distanceMeters = nextSplitTargetMeters,
                    splitTimeMs = splitElapsed,
                    paceSecPerKm = paceSecPerKm
                )
            )
            lastSplitElapsedMs = elapsedRunMs
            nextSplitTargetMeters += SPLIT_STEP_METERS
        }
    }

    fun updateTopSpeedIfHigher(instantSpeedMps: Float): Float {
        val currentKmh = instantSpeedMps * 3.6f
        if (currentKmh > topSpeedKmh && fusedHighWaterMeters >= 5.0) {
            topSpeedKmh = currentKmh
        }
        return topSpeedKmh
    }

    fun exactDistanceCm(): Long = (fusedHighWaterMeters * 100.0).roundToLong().coerceAtLeast(0L)

    fun exactMeters(): Int = (exactDistanceCm() / 100L).toInt().coerceAtLeast(0)

    fun routePointsSnapshot(): List<RoutePoint> = routePoints.toList()

    fun splitsSnapshot(): List<RunSplit> = splits.toList()

    private fun downsampleRoutePointsLocked() {
        val compacted = downsampleRoutePoints(routePoints)
        if (compacted !== routePoints) {
            routePoints.clear()
            routePoints.addAll(compacted)
        }
    }

    companion object {
        const val EARTH_RADIUS_METERS = 6_371_000.0
        const val MIN_RUNNING_SPEED_MPS = 0.60f
        const val ELEVATION_GAIN_HYSTERESIS_METERS = 2.5
        const val TIGHT_ELEVATION_GAIN_HYSTERESIS_METERS = 1.5
        const val MAX_ACCEPTABLE_VERTICAL_ACCURACY_METERS = 12f
        const val MAX_SINGLE_SAMPLE_ALTITUDE_JUMP_METERS = 15.0
        const val ROUTE_POINT_MIN_SPACING_METERS = 3.0
        const val MAX_ROUTE_POINTS = 600
        const val SPLIT_STEP_METERS = 500
        const val MAX_MICRO_IMU_LEAD_METERS = 0.85
        const val MAX_PRE_GPS_IMU_LEAD_METERS = 1.25

        fun haversineMeters(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Double {
            if (!lat1.isFinite() || !lon1.isFinite() || !lat2.isFinite() || !lon2.isFinite()) {
                return 0.0
            }
            val dLat = (lat2 - lat1) * PI / 180.0
            val dLon = (lon2 - lon1) * PI / 180.0
            val rLat1 = lat1 * PI / 180.0
            val rLat2 = lat2 * PI / 180.0
            val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
                cos(rLat1) * cos(rLat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
            val clampedA = a.coerceIn(0.0, 1.0)
            val c = 2.0 * atan2(sqrt(clampedA), sqrt((1.0 - clampedA).coerceAtLeast(0.0)))
            return EARTH_RADIUS_METERS * c
        }

        fun computeBearingDegrees(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Float {
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)
            val dLon = Math.toRadians(lon2 - lon1)
            val y = sin(dLon) * cos(rLat2)
            val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLon)
            val deg = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
            return deg.toFloat()
        }

        fun computeCurrentPaceSecPerKm(instantSpeedMps: Float): Int {
            return if (instantSpeedMps >= MIN_RUNNING_SPEED_MPS) {
                (1000.0 / instantSpeedMps).roundToInt().coerceIn(60, 2400)
            } else {
                0
            }
        }

        fun computeAveragePaceSecPerKm(distanceMeters: Double, elapsedRunMs: Long): Int {
            return if (distanceMeters >= 10.0 && elapsedRunMs >= 1000L) {
                val secPerKm = (elapsedRunMs / 1000.0) / (distanceMeters / 1000.0)
                secPerKm.roundToInt().coerceIn(60, 3599)
            } else {
                0
            }
        }

        fun computeSplitPaceSecPerKm(splitElapsedMs: Long, splitDistanceMeters: Int): Int {
            if (splitDistanceMeters <= 0) return 0
            val safeElapsed = splitElapsedMs.coerceAtLeast(1000L)
            return ((safeElapsed / 1000.0) / (splitDistanceMeters / 1000.0)).roundToInt()
        }

        fun computeCaloriesKcal(distanceMeters: Double): Int {
            return ((distanceMeters / 1000.0) * 65.0).roundToInt().coerceAtLeast(0)
        }

        fun downsampleRoutePoints(points: List<RoutePoint>): List<RoutePoint> {
            if (points.size <= 4) return points
            val compacted = ArrayList<RoutePoint>((points.size / 2) + 2)
            for (i in points.indices) {
                if (i == 0 || i == points.lastIndex || i % 2 == 0) {
                    compacted.add(points[i])
                }
            }
            return compacted
        }

        fun encodeRoutePoints(points: List<RoutePoint>): String? {
            if (points.isEmpty()) return null
            return points.joinToString(separator = ";") { point ->
                String.format(
                    Locale.US,
                    "%.6f,%.6f,%.1f,%.1f",
                    point.latitude,
                    point.longitude,
                    point.altitudeMeters,
                    point.cumulativeMeters
                )
            }
        }

        fun decodeRoutePoints(raw: String?): List<RoutePoint> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(";").mapNotNull { token ->
                val parts = token.split(",")
                if (parts.size < 2) return@mapNotNull null
                val lat = parts[0].toDoubleOrNull() ?: return@mapNotNull null
                val lng = parts[1].toDoubleOrNull() ?: return@mapNotNull null
                val alt = parts.getOrNull(2)?.toDoubleOrNull() ?: 0.0
                val cum = parts.getOrNull(3)?.toDoubleOrNull() ?: 0.0
                RoutePoint(
                    latitude = lat,
                    longitude = lng,
                    altitudeMeters = alt,
                    cumulativeMeters = cum
                )
            }
        }
    }
}
