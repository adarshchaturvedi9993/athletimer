package com.example.location

import com.example.domain.model.GpsRunTelemetry
import com.example.domain.model.RoutePoint
import com.example.domain.model.RunSplit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

data class GpsSample(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double,
    val accuracyMeters: Float,
    val speedMps: Float?,
    val elapsedRealtimeNanos: Long,
    val timestampMs: Long
)

/**
 * Pure-Kotlin 1-cm (0.01 m) GPS + IMU complementary sensor-fusion run tracker with:
 * - Zero-Velocity Update (ZUPT) clamping so standing/desk rest adds 0 cm drift
 * - Real footstrike peak detector for live Cadence (SPM) and Step Count
 * - Monotonic centimetre micro-displacement calibrated back onto authoritative GPS fixes
 * - Accuracy gate, anti-drift deadband, anti-teleport spike rejection, elevation hysteresis,
 *   500m/1km split capture, and compact route polyline downsampling.
 */
class GpsRunTracker {

    private val lock = Any()
    private val _telemetry = MutableStateFlow(GpsRunTelemetry())
    val telemetry: StateFlow<GpsRunTelemetry> = _telemetry.asStateFlow()

    private var isTrackingActive = false
    private var lastAcceptedSample: GpsSample? = null
    private var lastAnchorAltitude: Double? = null
    private var lastRecordedRoutePoint: RoutePoint? = null

    private var rawDistanceMeters = 0.0
    private var microImuOffsetMeters = 0.0
    private var fusedHighWaterMeters = 0.0

    private var smoothedSpeedMps = 0f
    private var topSpeedKmh = 0f
    private var elevationGainMeters = 0.0
    private var nextSplitTargetMeters = SPLIT_STEP_METERS
    private var lastSplitElapsedMs = 0L

    // IMU ZUPT + footstrike cadence state
    private var sensorFusionActive = false
    private var imuVelocityMps = 0f
    private var stationaryStreakMs = 0L
    private var stationaryDurationMs = 0L
    private var inStridePeak = false
    private var lastStepTimestampMs = 0L
    private var lastActiveGpsTimestampMs = 0L
    private var stepsCount = 0
    private var cadenceSpm = 0
    private var lastUiMotionPublishAtMs = 0L
    private var lastUiPublishedCm = -1L
    private val recentStepTimestamps = ArrayDeque<Long>()

    private val routePoints = mutableListOf<RoutePoint>()
    private val splits = mutableListOf<RunSplit>()

    fun setPermissionState(granted: Boolean) {
        synchronized(lock) {
            _telemetry.value = _telemetry.value.copy(hasPermission = granted)
        }
    }

    fun setSensorFusionActive(active: Boolean) {
        synchronized(lock) {
            sensorFusionActive = active
            _telemetry.value = _telemetry.value.copy(sensorFusionActive = active)
        }
    }

    fun startNewSession() {
        synchronized(lock) {
            isTrackingActive = true
            lastAcceptedSample = null
            lastAnchorAltitude = null
            lastRecordedRoutePoint = null
            rawDistanceMeters = 0.0
            microImuOffsetMeters = 0.0
            fusedHighWaterMeters = 0.0
            smoothedSpeedMps = 0f
            topSpeedKmh = 0f
            elevationGainMeters = 0.0
            nextSplitTargetMeters = SPLIT_STEP_METERS
            lastSplitElapsedMs = 0L

            imuVelocityMps = 0f
            stationaryStreakMs = 0L
            stationaryDurationMs = 0L
            inStridePeak = false
            lastStepTimestampMs = 0L
            lastActiveGpsTimestampMs = 0L
            stepsCount = 0
            cadenceSpm = 0
            lastUiMotionPublishAtMs = 0L
            lastUiPublishedCm = -1L
            recentStepTimestamps.clear()

            routePoints.clear()
            splits.clear()

            val currentPerm = _telemetry.value.hasPermission
            _telemetry.value = GpsRunTelemetry(
                hasPermission = currentPerm,
                sensorFusionActive = sensorFusionActive
            )
        }
    }

    fun pauseSession() {
        synchronized(lock) {
            isTrackingActive = false
            // Clear GPS anchor & zero IMU velocity so resuming later won't integrate gaps
            lastAcceptedSample = null
            smoothedSpeedMps = 0f
            imuVelocityMps = 0f
            stationaryStreakMs = 0L
            stationaryDurationMs = 0L
            inStridePeak = false
            cadenceSpm = 0
            recentStepTimestamps.clear()

            val current = _telemetry.value
            _telemetry.value = current.copy(
                currentSpeedMps = 0f,
                currentPaceSecPerKm = 0,
                cadenceSpm = 0,
                stationaryDurationMs = 0L
            )
        }
    }

    fun resumeSession() {
        synchronized(lock) {
            isTrackingActive = true
            lastAcceptedSample = null
            imuVelocityMps = 0f
            stationaryStreakMs = 0L
            stationaryDurationMs = 0L
            inStridePeak = false
        }
    }

    fun reset() {
        synchronized(lock) {
            isTrackingActive = false
            lastAcceptedSample = null
            lastAnchorAltitude = null
            lastRecordedRoutePoint = null
            rawDistanceMeters = 0.0
            microImuOffsetMeters = 0.0
            fusedHighWaterMeters = 0.0
            smoothedSpeedMps = 0f
            topSpeedKmh = 0f
            elevationGainMeters = 0.0
            nextSplitTargetMeters = SPLIT_STEP_METERS
            lastSplitElapsedMs = 0L

            imuVelocityMps = 0f
            stationaryStreakMs = 0L
            stationaryDurationMs = 0L
            inStridePeak = false
            lastStepTimestampMs = 0L
            lastActiveGpsTimestampMs = 0L
            stepsCount = 0
            cadenceSpm = 0
            lastUiMotionPublishAtMs = 0L
            lastUiPublishedCm = -1L
            recentStepTimestamps.clear()

            routePoints.clear()
            splits.clear()
            val currentPerm = _telemetry.value.hasPermission
            _telemetry.value = GpsRunTelemetry(
                hasPermission = currentPerm,
                sensorFusionActive = sensorFusionActive
            )
        }
    }

    fun snapshot(): GpsRunTelemetry = synchronized(lock) { _telemetry.value }

    /**
     * Updates passive GPS readiness before Start is pressed so the runner can see satellite lock.
     */
    fun onPassiveSignalSample(sample: GpsSample) {
        synchronized(lock) {
            if (isTrackingActive) return
            val current = _telemetry.value
            _telemetry.value = current.copy(
                hasFix = sample.accuracyMeters <= 50f,
                accuracyMeters = sample.accuracyMeters,
                lastFixTimestampMs = sample.timestampMs
            )
        }
    }

    /**
     * Processes a 20-50 Hz linear acceleration magnitude sample during an active run for
     * 1-cm (0.01 m) micro-displacement interpolation, ZUPT zero-drift locking, and cadence.
     */
    fun onMotionSample(
        linearAccelMagnitudeMps2: Float,
        dtSec: Double,
        timestampMs: Long,
        elapsedRunMs: Long
    ): GpsRunTelemetry {
        synchronized(lock) {
            if (!isTrackingActive) return _telemetry.value

            sensorFusionActive = true
            val mag = kotlin.math.abs(linearAccelMagnitudeMps2)
            val safeDtSec = dtSec.coerceIn(0.005, 0.25)
            val dtMs = (safeDtSec * 1000.0).roundToLong().coerceAtLeast(1L)

            // 1. ZUPT stationary lock + inactivity tracker
            if (mag < ZUPT_ACCEL_THRESHOLD_MPS2) {
                stationaryStreakMs += dtMs
                stationaryDurationMs += dtMs
                if (stationaryStreakMs >= ZUPT_HOLD_MS) {
                    imuVelocityMps = 0f
                }
            } else {
                stationaryStreakMs = 0L
                if (mag >= ACTIVE_MOTION_THRESHOLD_MPS2) {
                    stationaryDurationMs = 0L
                } else {
                    stationaryDurationMs += dtMs
                }
            }

            // 2. Footstrike peak detection with refractory period + hysteresis
            if (!inStridePeak && mag >= STRIDE_PEAK_THRESHOLD_MPS2) {
                if (lastStepTimestampMs == 0L || (timestampMs - lastStepTimestampMs) >= STEP_REFRACTORY_MS) {
                    inStridePeak = true
                    lastStepTimestampMs = timestampMs
                    stepsCount += 1
                    stationaryDurationMs = 0L
                    recentStepTimestamps.addLast(timestampMs)
                }
            } else if (inStridePeak && mag < STRIDE_VALLEY_THRESHOLD_MPS2) {
                inStridePeak = false
            }

            while (recentStepTimestamps.isNotEmpty() &&
                (timestampMs - recentStepTimestamps.first()) > CADENCE_WINDOW_MS
            ) {
                recentStepTimestamps.removeFirst()
            }

            cadenceSpm = if (recentStepTimestamps.size >= 2) {
                val spanMs = (recentStepTimestamps.last() - recentStepTimestamps.first()).coerceAtLeast(300L)
                (((recentStepTimestamps.size - 1) * 60_000.0) / spanMs)
                    .roundToInt()
                    .coerceIn(30, 240)
            } else if (lastStepTimestampMs > 0L && (timestampMs - lastStepTimestampMs) <= 2200L) {
                cadenceSpm
            } else {
                0
            }

            // 3. 1-cm micro-displacement integration (strictly gated behind ZUPT + verified stride/GPS motion)
            val hasRecentStep = lastStepTimestampMs > 0L && (timestampMs - lastStepTimestampMs) <= STEP_MOTION_WINDOW_MS
            val hasActiveGpsMotion = smoothedSpeedMps >= MIN_RUNNING_SPEED_MPS &&
                lastActiveGpsTimestampMs > 0L &&
                (timestampMs - lastActiveGpsTimestampMs) <= GPS_COAST_WINDOW_MS

            if (stationaryStreakMs < ZUPT_HOLD_MS && (hasRecentStep || hasActiveGpsMotion)) {
                val targetSpeed = when {
                    smoothedSpeedMps >= MIN_RUNNING_SPEED_MPS -> smoothedSpeedMps
                    cadenceSpm > 0 -> ((cadenceSpm / 60f) * DEFAULT_STRIDE_LENGTH_METERS)
                        .coerceIn(0.65f, 4.5f)
                    else -> (((mag - ZUPT_ACCEL_THRESHOLD_MPS2) * 0.65f) + 0.70f)
                        .coerceIn(0.65f, 3.2f)
                }
                imuVelocityMps = imuVelocityMps * 0.72f + targetSpeed * 0.28f
                val deltaMeters = imuVelocityMps * safeDtSec
                if (deltaMeters > 0.0) {
                    microImuOffsetMeters = (microImuOffsetMeters + deltaMeters)
                        .coerceAtMost(MAX_MICRO_IMU_LEAD_METERS)
                }
            } else if (stationaryStreakMs >= ZUPT_HOLD_MS) {
                imuVelocityMps = 0f
            } else {
                imuVelocityMps *= 0.85f
            }

            val totalFused = maxOf(fusedHighWaterMeters, rawDistanceMeters + microImuOffsetMeters)
            fusedHighWaterMeters = totalFused
            captureSplitsLocked(elapsedRunMs)

            val exactCm = (fusedHighWaterMeters * 100.0).roundToLong().coerceAtLeast(0L)
            val shouldPublish = exactCm != lastUiPublishedCm ||
                (timestampMs - lastUiMotionPublishAtMs) >= MOTION_PUBLISH_INTERVAL_MS

            if (!shouldPublish) {
                return _telemetry.value
            }

            lastUiPublishedCm = exactCm
            lastUiMotionPublishAtMs = timestampMs

            val effectiveSpeed = if (smoothedSpeedMps >= MIN_RUNNING_SPEED_MPS) {
                smoothedSpeedMps
            } else {
                imuVelocityMps
            }

            val current = _telemetry.value
            return publishTelemetryLocked(
                hasFix = current.hasFix,
                accuracyMeters = current.accuracyMeters,
                instantSpeedMps = effectiveSpeed,
                elapsedRunMs = elapsedRunMs,
                timestampMs = current.lastFixTimestampMs.takeIf { it > 0L } ?: timestampMs
            )
        }
    }

    /**
     * Processes a live GPS sample during an active run with exact elapsed timer ms.
     */
    fun onActiveSample(sample: GpsSample, elapsedRunMs: Long): GpsRunTelemetry {
        synchronized(lock) {
            val current = _telemetry.value
            // Reject unusable fixes
            if (sample.accuracyMeters > MAX_ACCEPTABLE_ACCURACY_METERS) {
                val updated = current.copy(
                    accuracyMeters = sample.accuracyMeters,
                    lastFixTimestampMs = sample.timestampMs
                )
                _telemetry.value = updated
                return updated
            }

            val previous = lastAcceptedSample
            if (previous == null) {
                lastAcceptedSample = sample
                if (sample.altitudeMeters != 0.0 && lastAnchorAltitude == null) {
                    lastAnchorAltitude = sample.altitudeMeters
                }
                val startPoint = RoutePoint(
                    latitude = sample.latitude,
                    longitude = sample.longitude,
                    altitudeMeters = sample.altitudeMeters,
                    cumulativeMeters = fusedHighWaterMeters
                )
                if (routePoints.isEmpty()) {
                    routePoints.add(startPoint)
                    lastRecordedRoutePoint = startPoint
                }
                val speedMps = (sample.speedMps ?: 0f).coerceIn(0f, MAX_HUMAN_SPEED_MPS)
                if (speedMps >= MIN_RUNNING_SPEED_MPS) {
                    lastActiveGpsTimestampMs = sample.timestampMs
                    stationaryDurationMs = 0L
                }
                return publishTelemetryLocked(
                    hasFix = true,
                    accuracyMeters = sample.accuracyMeters,
                    instantSpeedMps = speedMps,
                    elapsedRunMs = elapsedRunMs,
                    timestampMs = sample.timestampMs
                )
            }

            val deltaTimeSec = ((sample.elapsedRealtimeNanos - previous.elapsedRealtimeNanos) / 1_000_000_000.0)
                .coerceAtLeast(0.05)

            val stepMeters = haversineMeters(
                previous.latitude,
                previous.longitude,
                sample.latitude,
                sample.longitude
            )

            val impliedSpeedMps = (stepMeters / deltaTimeSec).toFloat()

            // Reject impossible GPS teleport spikes
            if (impliedSpeedMps > MAX_HUMAN_SPEED_MPS && stepMeters > 12.0) {
                return current
            }

            val reportedSpeed = sample.speedMps?.takeIf { it >= 0f }
            val minMovementThreshold = computeMovementDeadband(
                accuracyMeters = sample.accuracyMeters,
                reportedSpeedMps = reportedSpeed
            )

            if (stepMeters >= minMovementThreshold) {
                rawDistanceMeters += stepMeters
                // Re-anchor IMU micro-offset against authoritative GPS step to avoid double counting
                microImuOffsetMeters = (microImuOffsetMeters - stepMeters).coerceAtLeast(0.0)
                fusedHighWaterMeters = maxOf(fusedHighWaterMeters, rawDistanceMeters + microImuOffsetMeters)

                lastAcceptedSample = sample
                lastActiveGpsTimestampMs = sample.timestampMs
                stationaryDurationMs = 0L

                // Elevation gain with anti-noise hysteresis
                if (sample.altitudeMeters != 0.0) {
                    val anchorAlt = lastAnchorAltitude
                    if (anchorAlt == null) {
                        lastAnchorAltitude = sample.altitudeMeters
                    } else {
                        val altDiff = sample.altitudeMeters - anchorAlt
                        if (altDiff >= ELEVATION_GAIN_HYSTERESIS_METERS) {
                            elevationGainMeters += altDiff
                            lastAnchorAltitude = sample.altitudeMeters
                        } else if (altDiff <= -ELEVATION_GAIN_HYSTERESIS_METERS) {
                            lastAnchorAltitude = sample.altitudeMeters
                        }
                    }
                }

                // Append route point if moved enough to avoid bloated polylines
                val lastPoint = lastRecordedRoutePoint
                val distFromLastPoint = if (lastPoint == null) {
                    Double.MAX_VALUE
                } else {
                    haversineMeters(
                        lastPoint.latitude,
                        lastPoint.longitude,
                        sample.latitude,
                        sample.longitude
                    )
                }
                if (distFromLastPoint >= ROUTE_POINT_MIN_SPACING_METERS) {
                    val newPoint = RoutePoint(
                        latitude = sample.latitude,
                        longitude = sample.longitude,
                        altitudeMeters = sample.altitudeMeters,
                        cumulativeMeters = fusedHighWaterMeters
                    )
                    routePoints.add(newPoint)
                    lastRecordedRoutePoint = newPoint
                    if (routePoints.size > MAX_ROUTE_POINTS) {
                        downsampleRoutePointsLocked()
                    }
                }

                captureSplitsLocked(elapsedRunMs)

                val measuredSpeed = (reportedSpeed ?: impliedSpeedMps).coerceIn(0f, MAX_HUMAN_SPEED_MPS)
                smoothedSpeedMps = if (smoothedSpeedMps <= 0.1f) {
                    measuredSpeed
                } else {
                    smoothedSpeedMps * 0.55f + measuredSpeed * 0.45f
                }
            } else {
                // Runner is stationary or moving inside GPS noise floor; decay current speed gently
                smoothedSpeedMps = (smoothedSpeedMps * 0.6f).let { if (it < 0.25f) 0f else it }
            }

            return publishTelemetryLocked(
                hasFix = true,
                accuracyMeters = sample.accuracyMeters,
                instantSpeedMps = maxOf(smoothedSpeedMps, imuVelocityMps),
                elapsedRunMs = elapsedRunMs,
                timestampMs = sample.timestampMs
            )
        }
    }

    private fun captureSplitsLocked(elapsedRunMs: Long) {
        while (fusedHighWaterMeters >= nextSplitTargetMeters) {
            val splitElapsed = (elapsedRunMs - lastSplitElapsedMs).coerceAtLeast(1000L)
            val paceSecPerKm = ((splitElapsed / 1000.0) / (SPLIT_STEP_METERS / 1000.0)).roundToInt()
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

    private fun publishTelemetryLocked(
        hasFix: Boolean,
        accuracyMeters: Float?,
        instantSpeedMps: Float,
        elapsedRunMs: Long,
        timestampMs: Long
    ): GpsRunTelemetry {
        val exactDistanceCm = (fusedHighWaterMeters * 100.0).roundToLong().coerceAtLeast(0L)
        val exactMeters = (exactDistanceCm / 100L).toInt().coerceAtLeast(0)

        val currentKmh = instantSpeedMps * 3.6f
        if (currentKmh > topSpeedKmh && fusedHighWaterMeters >= 5.0) {
            topSpeedKmh = currentKmh
        }

        val currentPaceSec = if (instantSpeedMps >= MIN_RUNNING_SPEED_MPS) {
            (1000.0 / instantSpeedMps).roundToInt().coerceIn(60, 2400)
        } else {
            0
        }

        val avgPaceSec = if (fusedHighWaterMeters >= 10.0 && elapsedRunMs >= 1000L) {
            val secPerKm = (elapsedRunMs / 1000.0) / (fusedHighWaterMeters / 1000.0)
            secPerKm.roundToInt().coerceIn(60, 3599)
        } else {
            0
        }

        // Standard running energy estimate (~68 kg default runner -> ~65 kcal per km)
        val calories = ((fusedHighWaterMeters / 1000.0) * 65.0).roundToInt().coerceAtLeast(0)

        val updated = GpsRunTelemetry(
            hasPermission = _telemetry.value.hasPermission,
            hasFix = hasFix,
            accuracyMeters = accuracyMeters,
            exactMeters = exactMeters,
            exactDistanceCm = exactDistanceCm,
            rawDistanceMeters = fusedHighWaterMeters,
            currentSpeedMps = instantSpeedMps,
            topSpeedKmh = topSpeedKmh,
            currentPaceSecPerKm = currentPaceSec,
            avgPaceSecPerKm = avgPaceSec,
            elevationGainMeters = elevationGainMeters.roundToInt().coerceAtLeast(0),
            caloriesKcal = calories,
            cadenceSpm = cadenceSpm,
            stepsCount = stepsCount,
            sensorFusionActive = sensorFusionActive,
            stationaryDurationMs = stationaryDurationMs,
            routePoints = routePoints.toList(),
            splits = splits.toList(),
            lastFixTimestampMs = timestampMs
        )
        _telemetry.value = updated
        return updated
    }

    private fun computeMovementDeadband(accuracyMeters: Float, reportedSpeedMps: Float?): Double {
        // If GPS Doppler confirms active running speed, trust smaller steps down to 1.0m
        if (reportedSpeedMps != null && reportedSpeedMps >= 1.1f && accuracyMeters <= 20f) {
            return 1.0
        }
        return (accuracyMeters * 0.25).coerceIn(1.2, 4.5)
    }

    private fun downsampleRoutePointsLocked() {
        if (routePoints.size <= 4) return
        val compacted = mutableListOf<RoutePoint>()
        for (i in routePoints.indices) {
            if (i == 0 || i == routePoints.lastIndex || i % 2 == 0) {
                compacted.add(routePoints[i])
            }
        }
        routePoints.clear()
        routePoints.addAll(compacted)
    }

    companion object {
        private const val EARTH_RADIUS_METERS = 6_371_000.0
        private const val MAX_ACCEPTABLE_ACCURACY_METERS = 40f
        private const val MAX_HUMAN_SPEED_MPS = 13.5f // ~48.6 km/h ceiling rejects vehicle/GPS jumps
        private const val MIN_RUNNING_SPEED_MPS = 0.45f
        private const val ELEVATION_GAIN_HYSTERESIS_METERS = 2.5
        private const val ROUTE_POINT_MIN_SPACING_METERS = 3.0
        private const val MAX_ROUTE_POINTS = 600
        private const val SPLIT_STEP_METERS = 500

        // 1cm ZUPT & stride cadence constants
        private const val ZUPT_ACCEL_THRESHOLD_MPS2 = 0.42f
        private const val ACTIVE_MOTION_THRESHOLD_MPS2 = 0.75f
        private const val ZUPT_HOLD_MS = 220L
        private const val STRIDE_PEAK_THRESHOLD_MPS2 = 2.20f
        private const val STRIDE_VALLEY_THRESHOLD_MPS2 = 1.30f
        private const val STEP_REFRACTORY_MS = 260L
        private const val STEP_MOTION_WINDOW_MS = 1050L
        private const val GPS_COAST_WINDOW_MS = 2400L
        private const val CADENCE_WINDOW_MS = 8000L
        private const val DEFAULT_STRIDE_LENGTH_METERS = 0.72f
        private const val MAX_MICRO_IMU_LEAD_METERS = 12.0
        private const val MAX_PRE_GPS_IMU_LEAD_METERS = 4.0
        private const val MOTION_PUBLISH_INTERVAL_MS = 45L

        fun haversineMeters(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Double {
            val dLat = (lat2 - lat1) * PI / 180.0
            val dLon = (lon2 - lon1) * PI / 180.0
            val rLat1 = lat1 * PI / 180.0
            val rLat2 = lat2 * PI / 180.0
            val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
                cos(rLat1) * cos(rLat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
            val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
            return EARTH_RADIUS_METERS * c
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
