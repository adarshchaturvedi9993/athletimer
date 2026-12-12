package com.luckydev.athletimer.location

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * Pure-Kotlin GPS coordinate filtering, spike rejection, ZUPT zero-drift clamping,
 * footstrike cadence estimation, heading fusion, and auto-resume motion detection
 * with zero Android framework dependencies.
 */
class GpsSensorFusionFilter {

    var sensorFusionActive: Boolean = false
        private set
    var smoothedSpeedMps: Float = 0f
    var imuVelocityMps: Float = 0f
    var calibratedStrideMeters: Float = DEFAULT_STRIDE_LENGTH_METERS
        private set
    var stepsAtLastGpsAnchor: Int = 0
    var stationaryStreakMs: Long = 0L
        private set
    var activeMotionStreakMs: Long = 0L
        private set
    var stationaryDurationMs: Long = 0L
    var lastMotionSampleAtMs: Long = 0L
        private set
    var lastStationaryCheckTsMs: Long = 0L
    var lastStepTimestampMs: Long = 0L
        private set
    var lastActiveGpsTimestampMs: Long = 0L
    var stepsCount: Int = 0
        private set
    var cadenceSpm: Int = 0
        private set

    var smoothedLat: Double? = null
    var smoothedLon: Double? = null
    var currentLat: Double? = null
    var currentLon: Double? = null
    var currentBearingDeg: Float = 0f
    var smoothedCompassDeg: Float? = null
    var lastCompassPublishAtMs: Long = 0L
    var lastPublishedCompassBearingDeg: Float = Float.NaN

    private var inStridePeak: Boolean = false
    private val recentStepTimestamps = ArrayDeque<Long>()

    // Auto-resume monitoring state (active only when auto-paused)
    var isResumeMonitoring: Boolean = false
        private set
    var shouldAutoResume: Boolean = false
        private set
    private var resumeAnchorLat: Double? = null
    private var resumeAnchorLon: Double? = null
    private var resumeLastGpsSample: GpsSample? = null
    private var resumeGpsMovingStreakCount: Int = 0
    private var resumeActiveMotionStreakMs: Long = 0L
    private var resumeInStridePeak: Boolean = false
    private var resumeLastStepTsMs: Long = 0L
    private val resumeStepTimestamps = ArrayDeque<Long>()

    fun setSensorFusionActive(active: Boolean) {
        sensorFusionActive = active
    }

    fun resetSession() {
        smoothedLat = null
        smoothedLon = null
        smoothedSpeedMps = 0f
        imuVelocityMps = 0f
        calibratedStrideMeters = DEFAULT_STRIDE_LENGTH_METERS
        stepsAtLastGpsAnchor = 0
        stationaryStreakMs = 0L
        activeMotionStreakMs = 0L
        stationaryDurationMs = 0L
        lastMotionSampleAtMs = 0L
        lastStationaryCheckTsMs = 0L
        inStridePeak = false
        lastStepTimestampMs = 0L
        lastActiveGpsTimestampMs = 0L
        stepsCount = 0
        cadenceSpm = 0
        recentStepTimestamps.clear()
        clearResumeMonitor()
    }

    fun pauseSession(monitorForAutoResume: Boolean) {
        smoothedLat = null
        smoothedLon = null
        smoothedSpeedMps = 0f
        imuVelocityMps = 0f
        stepsAtLastGpsAnchor = stepsCount
        stationaryStreakMs = 0L
        activeMotionStreakMs = 0L
        stationaryDurationMs = 0L
        lastMotionSampleAtMs = 0L
        lastStationaryCheckTsMs = 0L
        inStridePeak = false
        cadenceSpm = 0
        recentStepTimestamps.clear()

        clearResumeMonitor()
        if (monitorForAutoResume) {
            isResumeMonitoring = true
            resumeAnchorLat = currentLat
            resumeAnchorLon = currentLon
        }
    }

    fun resumeSession() {
        smoothedLat = null
        smoothedLon = null
        imuVelocityMps = 0f
        stepsAtLastGpsAnchor = stepsCount
        stationaryStreakMs = 0L
        activeMotionStreakMs = 0L
        stationaryDurationMs = 0L
        lastMotionSampleAtMs = 0L
        lastStationaryCheckTsMs = 0L
        inStridePeak = false
        clearResumeMonitor()
    }

    fun clearResumeMonitor() {
        isResumeMonitoring = false
        shouldAutoResume = false
        resumeAnchorLat = null
        resumeAnchorLon = null
        resumeLastGpsSample = null
        resumeGpsMovingStreakCount = 0
        resumeActiveMotionStreakMs = 0L
        resumeInStridePeak = false
        resumeLastStepTsMs = 0L
        resumeStepTimestamps.clear()
    }

    fun updatePassiveOrPausedMarker(sample: GpsSample) {
        val prevLat = currentLat
        val prevLon = currentLon
        if (prevLat != null && prevLon != null) {
            val dist = GpsDistancePaceCalculator.haversineMeters(
                prevLat,
                prevLon,
                sample.latitude,
                sample.longitude
            )
            if (dist >= 25.0) {
                currentLat = sample.latitude
                currentLon = sample.longitude
            } else if (dist >= 0.4) {
                currentLat = prevLat + 0.45 * (sample.latitude - prevLat)
                currentLon = prevLon + 0.45 * (sample.longitude - prevLon)
            }
        } else {
            currentLat = sample.latitude
            currentLon = sample.longitude
        }
        if (sample.bearingDeg != null && (sample.speedMps ?: 0f) >= COMPASS_HANDOFF_SPEED_MPS) {
            currentBearingDeg = blendBearingDeg(currentBearingDeg, sample.bearingDeg, 0.45f)
        }
    }

    /**
     * Updates smoothed compass heading and returns true if UI bearing should be published.
     */
    fun processCompassHeading(
        azimuthDeg: Float,
        timestampMs: Long,
        isTrackingActive: Boolean
    ): Boolean {
        val normalized = ((azimuthDeg % 360f) + 360f) % 360f
        val filtered = smoothedCompassDeg?.let { blendBearingDeg(it, normalized, 0.30f) } ?: normalized
        smoothedCompassDeg = filtered

        val isFastRunning = isTrackingActive &&
            maxOf(smoothedSpeedMps, imuVelocityMps) >= COMPASS_HANDOFF_SPEED_MPS &&
            lastActiveGpsTimestampMs > 0L &&
            (timestampMs - lastActiveGpsTimestampMs) <= GPS_COAST_WINDOW_MS

        if (isFastRunning) return false

        currentBearingDeg = filtered
        val deltaFromPublished = if (lastPublishedCompassBearingDeg.isNaN()) {
            360f
        } else {
            absAngleDiffDeg(lastPublishedCompassBearingDeg, filtered)
        }
        return if (deltaFromPublished >= 0.8f && (timestampMs - lastCompassPublishAtMs) >= MOTION_PUBLISH_INTERVAL_MS) {
            lastCompassPublishAtMs = timestampMs
            lastPublishedCompassBearingDeg = filtered
            true
        } else {
            false
        }
    }

    fun recordActiveHardwareStep(timestampMs: Long): Boolean {
        if (lastStepTimestampMs != 0L && (timestampMs - lastStepTimestampMs) < STEP_REFRACTORY_MS) {
            return false
        }
        lastStepTimestampMs = timestampMs
        stepsCount += 1
        stationaryDurationMs = 0L
        stationaryStreakMs = 0L
        activeMotionStreakMs = SUSTAINED_MOTION_RESET_MS
        recentStepTimestamps.addLast(timestampMs)
        pruneAndComputeCadence(timestampMs)
        return true
    }

    fun recordResumeStep(timestampMs: Long): Boolean {
        if (resumeLastStepTsMs != 0L && (timestampMs - resumeLastStepTsMs) < STEP_REFRACTORY_MS) {
            return false
        }
        resumeLastStepTsMs = timestampMs
        resumeStepTimestamps.addLast(timestampMs)
        while (resumeStepTimestamps.isNotEmpty() &&
            (timestampMs - resumeStepTimestamps.first()) > RESUME_STEP_WINDOW_MS
        ) {
            resumeStepTimestamps.removeFirst()
        }
        if (resumeStepTimestamps.size >= RESUME_MIN_STEPS) {
            shouldAutoResume = true
            return true
        }
        return false
    }

    fun processPausedMotion(
        linearAccelMagnitudeMps2: Float,
        dtSec: Double,
        timestampMs: Long
    ): Boolean {
        if (!isResumeMonitoring) return false
        val mag = abs(linearAccelMagnitudeMps2)
        val safeDtSec = dtSec.coerceIn(0.005, 0.25)
        val dtMs = (safeDtSec * 1000.0).roundToLong().coerceAtLeast(1L)
        sensorFusionActive = true

        if (!resumeInStridePeak && mag >= STRIDE_PEAK_THRESHOLD_MPS2) {
            resumeInStridePeak = true
            recordResumeStep(timestampMs)
        } else if (resumeInStridePeak && mag < STRIDE_VALLEY_THRESHOLD_MPS2) {
            resumeInStridePeak = false
        }

        if (mag >= RESUME_ACTIVE_ACCEL_MPS2) {
            resumeActiveMotionStreakMs += dtMs
            if (resumeActiveMotionStreakMs >= RESUME_ACTIVE_MOTION_STREAK_MS) {
                shouldAutoResume = true
            }
        } else if (mag < ZUPT_ACCEL_THRESHOLD_MPS2) {
            resumeActiveMotionStreakMs = (resumeActiveMotionStreakMs - dtMs * 2L).coerceAtLeast(0L)
        }
        return shouldAutoResume
    }

    /**
     * Integrates active IMU motion with ZUPT clamping and returns delta micro-displacement (in meters).
     */
    fun processActiveMotion(
        linearAccelMagnitudeMps2: Float,
        dtSec: Double,
        timestampMs: Long
    ): Double {
        val mag = abs(linearAccelMagnitudeMps2)
        val safeDtSec = dtSec.coerceIn(0.005, 0.25)
        val dtMs = (safeDtSec * 1000.0).roundToLong().coerceAtLeast(1L)

        sensorFusionActive = true
        lastMotionSampleAtMs = timestampMs
        lastStationaryCheckTsMs = timestampMs

        val hasActiveGpsMotion = smoothedSpeedMps >= MIN_RUNNING_SPEED_MPS &&
            lastActiveGpsTimestampMs > 0L &&
            (timestampMs - lastActiveGpsTimestampMs) <= GPS_COAST_WINDOW_MS

        // 1. ZUPT stationary lock + hysteresis inactivity tracker
        if (mag < ZUPT_ACCEL_THRESHOLD_MPS2) {
            stationaryStreakMs += dtMs
            if (stationaryStreakMs >= ZUPT_HOLD_MS) {
                activeMotionStreakMs = 0L
                imuVelocityMps = 0f
            } else {
                activeMotionStreakMs = (activeMotionStreakMs - dtMs).coerceAtLeast(0L)
            }
            if (hasActiveGpsMotion) {
                stationaryDurationMs = 0L
            } else {
                stationaryDurationMs += dtMs
            }
        } else {
            stationaryStreakMs = 0L
            if (mag >= ACTIVE_MOTION_THRESHOLD_MPS2) {
                activeMotionStreakMs += dtMs
                if (activeMotionStreakMs >= SUSTAINED_MOTION_RESET_MS ||
                    mag >= STRIDE_PEAK_THRESHOLD_MPS2 ||
                    hasActiveGpsMotion
                ) {
                    stationaryDurationMs = 0L
                } else {
                    stationaryDurationMs += dtMs
                }
            } else {
                activeMotionStreakMs = (activeMotionStreakMs - dtMs).coerceAtLeast(0L)
                if (hasActiveGpsMotion) {
                    stationaryDurationMs = 0L
                } else {
                    stationaryDurationMs += dtMs
                }
            }
        }

        // 2. Footstrike peak detection with refractory period + hysteresis
        if (!inStridePeak && mag >= STRIDE_PEAK_THRESHOLD_MPS2) {
            if (lastStepTimestampMs == 0L || (timestampMs - lastStepTimestampMs) >= STEP_REFRACTORY_MS) {
                inStridePeak = true
                lastStepTimestampMs = timestampMs
                stepsCount += 1
                stationaryDurationMs = 0L
                activeMotionStreakMs = SUSTAINED_MOTION_RESET_MS
                recentStepTimestamps.addLast(timestampMs)
            }
        } else if (inStridePeak && mag < STRIDE_VALLEY_THRESHOLD_MPS2) {
            inStridePeak = false
        }

        pruneAndComputeCadence(timestampMs)

        // 3. 1-cm micro-displacement integration (gated behind ZUPT + verified stride/GPS motion)
        val hasRecentStep = lastStepTimestampMs > 0L && (timestampMs - lastStepTimestampMs) <= STEP_MOTION_WINDOW_MS
        var deltaMeters = 0.0

        if (stationaryStreakMs < ZUPT_HOLD_MS && (hasRecentStep || hasActiveGpsMotion)) {
            val targetSpeed = when {
                smoothedSpeedMps >= MIN_RUNNING_SPEED_MPS -> smoothedSpeedMps
                cadenceSpm > 0 -> ((cadenceSpm / 60f) * calibratedStrideMeters).coerceIn(0.65f, 4.5f)
                else -> (((mag - ZUPT_ACCEL_THRESHOLD_MPS2) * 0.65f) + 0.70f).coerceIn(0.65f, 3.2f)
            }
            imuVelocityMps = imuVelocityMps * 0.72f + targetSpeed * 0.28f
            deltaMeters = imuVelocityMps * safeDtSec
            if (deltaMeters > 0.0) {
                advanceVisualDeadReckoning(deltaMeters)
            }
        } else if (stationaryStreakMs >= ZUPT_HOLD_MS) {
            imuVelocityMps = 0f
        } else {
            imuVelocityMps *= 0.85f
        }

        return deltaMeters
    }

    fun calibrateStride(stepMeters: Double) {
        val deltaSteps = stepsCount - stepsAtLastGpsAnchor
        if (stepMeters >= 8.0 && deltaSteps >= 3) {
            val observedStride = (stepMeters / deltaSteps).toFloat().coerceIn(0.55f, 1.40f)
            calibratedStrideMeters = (calibratedStrideMeters * 0.70f + observedStride * 0.30f)
                .coerceIn(0.55f, 1.40f)
        }
        stepsAtLastGpsAnchor = stepsCount
    }

    fun pullVisualMarkerTo(filteredLat: Double, filteredLon: Double) {
        val prevVisLat = currentLat
        val prevVisLon = currentLon
        if (prevVisLat != null && prevVisLon != null) {
            val visGap = GpsDistancePaceCalculator.haversineMeters(
                prevVisLat,
                prevVisLon,
                filteredLat,
                filteredLon
            )
            val pullAlpha = if (visGap > 4.0) 1.0 else 0.65
            currentLat = prevVisLat + pullAlpha * (filteredLat - prevVisLat)
            currentLon = prevVisLon + pullAlpha * (filteredLon - prevVisLon)
        } else {
            currentLat = filteredLat
            currentLon = filteredLon
        }
    }

    fun evaluatePausedGpsAutoResume(sample: GpsSample) {
        if (!isResumeMonitoring || !isAcceptableAccuracy(sample.accuracyMeters)) return
        val anchorLat = resumeAnchorLat ?: sample.latitude.also { resumeAnchorLat = it }
        val anchorLon = resumeAnchorLon ?: sample.longitude.also { resumeAnchorLon = it }
        val reportedSpeed = sample.speedMps?.takeIf { it >= 0f }
        val distFromAnchor = GpsDistancePaceCalculator.haversineMeters(
            anchorLat,
            anchorLon,
            sample.latitude,
            sample.longitude
        )

        val prevPaused = resumeLastGpsSample
        val impliedSpeed = if (prevPaused != null) {
            val dtSec = ((sample.elapsedRealtimeNanos - prevPaused.elapsedRealtimeNanos) / 1_000_000_000.0)
                .coerceAtLeast(0.05)
            val step = GpsDistancePaceCalculator.haversineMeters(
                prevPaused.latitude,
                prevPaused.longitude,
                sample.latitude,
                sample.longitude
            )
            (step / dtSec).toFloat()
        } else {
            0f
        }

        if (impliedSpeed <= MAX_HUMAN_SPEED_MPS || prevPaused == null) {
            val dopplerMoving = reportedSpeed != null && reportedSpeed >= RESUME_GPS_SPEED_MPS
            val displacementMoving = distFromAnchor >= maxOf(6.0, sample.accuracyMeters * 0.75) &&
                impliedSpeed in MIN_RESUME_IMPLIED_SPEED_MPS..MAX_HUMAN_SPEED_MPS

            if (dopplerMoving || displacementMoving) {
                resumeGpsMovingStreakCount += 1
                if (resumeGpsMovingStreakCount >= 2 ||
                    (dopplerMoving && distFromAnchor >= 4.0) ||
                    (distFromAnchor >= 10.0 && sample.accuracyMeters <= 15f && impliedSpeed >= RESUME_GPS_SPEED_MPS)
                ) {
                    shouldAutoResume = true
                }
            } else {
                resumeGpsMovingStreakCount = 0
            }
            resumeLastGpsSample = sample
        }
    }

    private fun advanceVisualDeadReckoning(deltaMeters: Double) {
        val anchorLat = smoothedLat ?: return
        val anchorLon = smoothedLon ?: return
        val baseLat = currentLat ?: anchorLat
        val baseLon = currentLon ?: anchorLon
        val rad = Math.toRadians(currentBearingDeg.toDouble())
        val cosAnchorLat = cos(Math.toRadians(anchorLat)).coerceAtLeast(0.2)
        val candidateLat = baseLat + (deltaMeters * cos(rad)) / METERS_PER_DEGREE_LAT
        val candidateLon = baseLon + (deltaMeters * sin(rad)) / (METERS_PER_DEGREE_LAT * cosAnchorLat)
        val offsetFromAnchor = GpsDistancePaceCalculator.haversineMeters(
            anchorLat,
            anchorLon,
            candidateLat,
            candidateLon
        )
        if (offsetFromAnchor <= MAX_VISUAL_DEAD_RECKONING_RADIUS_METERS) {
            currentLat = candidateLat
            currentLon = candidateLon
        } else if (offsetFromAnchor > 0.001) {
            val scale = MAX_VISUAL_DEAD_RECKONING_RADIUS_METERS / offsetFromAnchor
            currentLat = anchorLat + (candidateLat - anchorLat) * scale
            currentLon = anchorLon + (candidateLon - anchorLon) * scale
        }
    }

    private fun pruneAndComputeCadence(timestampMs: Long) {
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
    }

    companion object {
        const val METERS_PER_DEGREE_LAT = 111_320.0
        const val MAX_ACCEPTABLE_ACCURACY_METERS = 25f
        const val MAX_HUMAN_SPEED_MPS = 13.5f
        const val MIN_RUNNING_SPEED_MPS = 0.60f
        const val COMPASS_HANDOFF_SPEED_MPS = 1.35f

        const val ZUPT_ACCEL_THRESHOLD_MPS2 = 0.42f
        const val ACTIVE_MOTION_THRESHOLD_MPS2 = 0.75f
        const val SUSTAINED_MOTION_RESET_MS = 350L
        const val ZUPT_HOLD_MS = 220L
        const val STRIDE_PEAK_THRESHOLD_MPS2 = 2.20f
        const val STRIDE_VALLEY_THRESHOLD_MPS2 = 1.30f
        const val STEP_REFRACTORY_MS = 260L
        const val STEP_MOTION_WINDOW_MS = 1050L
        const val GPS_COAST_WINDOW_MS = 2400L
        const val CADENCE_WINDOW_MS = 8000L
        const val RESUME_STEP_WINDOW_MS = 2600L
        const val RESUME_MIN_STEPS = 2
        const val RESUME_ACTIVE_ACCEL_MPS2 = 1.30f
        const val RESUME_ACTIVE_MOTION_STREAK_MS = 1100L
        const val RESUME_GPS_SPEED_MPS = 1.35f
        const val MIN_RESUME_IMPLIED_SPEED_MPS = 1.10f
        const val DEFAULT_STRIDE_LENGTH_METERS = 0.72f
        const val MAX_VISUAL_DEAD_RECKONING_RADIUS_METERS = 3.5
        const val MOTION_PUBLISH_INTERVAL_MS = 45L

        fun isAcceptableAccuracy(accuracyMeters: Float): Boolean {
            return accuracyMeters in 0f..MAX_ACCEPTABLE_ACCURACY_METERS
        }

        fun isTeleportSpike(stepMeters: Double, deltaTimeSec: Double): Boolean {
            val safeDt = deltaTimeSec.coerceAtLeast(0.05)
            val impliedSpeedMps = (stepMeters / safeDt).toFloat()
            return impliedSpeedMps > MAX_HUMAN_SPEED_MPS && stepMeters > 10.0
        }

        fun computeCoordinateAlpha(accuracyMeters: Float): Double {
            return (1.0 - ((accuracyMeters - 4f).coerceIn(0f, 20f) / 45.0))
                .coerceIn(0.55, 0.92)
        }

        fun filterCoordinates(
            prevLat: Double,
            prevLon: Double,
            sampleLat: Double,
            sampleLon: Double,
            accuracyMeters: Float
        ): Pair<Double, Double> {
            val alpha = computeCoordinateAlpha(accuracyMeters)
            return (prevLat + alpha * (sampleLat - prevLat)) to (prevLon + alpha * (sampleLon - prevLon))
        }

        fun computeMovementDeadband(
            prevAccuracyMeters: Float,
            currAccuracyMeters: Float,
            reportedSpeedMps: Float?
        ): Double {
            val pairedAcc = (prevAccuracyMeters + currAccuracyMeters) * 0.5f
            if (reportedSpeedMps != null && reportedSpeedMps >= 1.1f && pairedAcc <= 16f) {
                return 1.0
            }
            return (pairedAcc * 0.30).coerceIn(1.2, 4.5)
        }

        fun blendBearingDeg(fromDeg: Float, toDeg: Float, alpha: Float): Float {
            var diff = ((toDeg - fromDeg) % 360f + 540f) % 360f - 180f
            if (diff < -180f) diff += 360f
            return ((fromDeg + diff * alpha) % 360f + 360f) % 360f
        }

        fun absAngleDiffDeg(a: Float, b: Float): Float {
            var diff = ((b - a) % 360f + 540f) % 360f - 180f
            if (diff < -180f) diff += 360f
            return abs(diff)
        }
    }
}
