package com.luckydev.athletimer.location

import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.domain.model.RunSplit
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
    val timestampMs: Long,
    val bearingDeg: Float? = null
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
    private var smoothedLat: Double? = null
    private var smoothedLon: Double? = null
    private var lastAnchorAltitude: Double? = null
    private val altitudeWindow = ArrayDeque<Double>()
    private var lastRecordedRoutePoint: RoutePoint? = null

    private var rawDistanceMeters = 0.0
    private var microImuOffsetMeters = 0.0
    private var fusedHighWaterMeters = 0.0

    private var smoothedSpeedMps = 0f
    private var topSpeedKmh = 0f
    private var elevationGainMeters = 0.0
    private var nextSplitTargetMeters = SPLIT_STEP_METERS
    private var lastSplitElapsedMs = 0L

    // IMU ZUPT + footstrike cadence + dynamic stride calibration + auto-pause/resume state
    private var sensorFusionActive = false
    private var imuVelocityMps = 0f
    private var calibratedStrideMeters = DEFAULT_STRIDE_LENGTH_METERS
    private var stepsAtLastGpsAnchor = 0
    private var stationaryStreakMs = 0L
    private var activeMotionStreakMs = 0L
    private var stationaryDurationMs = 0L
    private var lastMotionSampleAtMs = 0L
    private var lastStationaryCheckTsMs = 0L
    private var inStridePeak = false
    private var lastStepTimestampMs = 0L
    private var lastActiveGpsTimestampMs = 0L
    private var stepsCount = 0
    private var cadenceSpm = 0
    private var lastUiMotionPublishAtMs = 0L
    private var lastUiPublishedCm = -1L
    private val recentStepTimestamps = ArrayDeque<Long>()

    // Auto-resume monitoring state (active only when auto-paused)
    private var isResumeMonitoring = false
    private var shouldAutoResume = false
    private var resumeAnchorLat: Double? = null
    private var resumeAnchorLon: Double? = null
    private var resumeLastGpsSample: GpsSample? = null
    private var resumeGpsMovingStreakCount = 0
    private var resumeActiveMotionStreakMs = 0L
    private var resumeInStridePeak = false
    private var resumeLastStepTsMs = 0L
    private val resumeStepTimestamps = ArrayDeque<Long>()

    private val routePoints = mutableListOf<RoutePoint>()
    private val splits = mutableListOf<RunSplit>()
    private var currentLat: Double? = null
    private var currentLon: Double? = null
    private var currentBearingDeg: Float = 0f
    private var smoothedCompassDeg: Float? = null
    private var lastCompassPublishAtMs: Long = 0L
    private var lastPublishedCompassBearingDeg: Float = Float.NaN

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
            smoothedLat = null
            smoothedLon = null
            lastAnchorAltitude = null
            altitudeWindow.clear()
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
            lastUiMotionPublishAtMs = 0L
            lastUiPublishedCm = -1L
            recentStepTimestamps.clear()

            clearResumeMonitorLocked()

            routePoints.clear()
            splits.clear()

            val currentPerm = _telemetry.value.hasPermission
            _telemetry.value = GpsRunTelemetry(
                hasPermission = currentPerm,
                sensorFusionActive = sensorFusionActive,
                currentLatitude = currentLat,
                currentLongitude = currentLon,
                currentBearingDeg = currentBearingDeg
            )
        }
    }

    fun pauseSession(monitorForAutoResume: Boolean = false) {
        synchronized(lock) {
            isTrackingActive = false
            // Clear GPS anchor & zero IMU velocity so resuming later won't integrate gaps
            lastAcceptedSample = null
            smoothedLat = null
            smoothedLon = null
            altitudeWindow.clear()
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

            clearResumeMonitorLocked()
            if (monitorForAutoResume) {
                isResumeMonitoring = true
                resumeAnchorLat = currentLat
                resumeAnchorLon = currentLon
            }

            val current = _telemetry.value
            _telemetry.value = current.copy(
                currentSpeedMps = 0f,
                currentPaceSecPerKm = 0,
                cadenceSpm = 0,
                stationaryDurationMs = 0L,
                shouldAutoResume = false
            )
        }
    }

    fun resumeSession() {
        synchronized(lock) {
            isTrackingActive = true
            lastAcceptedSample = null
            smoothedLat = null
            smoothedLon = null
            altitudeWindow.clear()
            imuVelocityMps = 0f
            stepsAtLastGpsAnchor = stepsCount
            stationaryStreakMs = 0L
            activeMotionStreakMs = 0L
            stationaryDurationMs = 0L
            lastMotionSampleAtMs = 0L
            lastStationaryCheckTsMs = 0L
            inStridePeak = false
            clearResumeMonitorLocked()
            _telemetry.value = _telemetry.value.copy(
                stationaryDurationMs = 0L,
                shouldAutoResume = false
            )
        }
    }

    fun reset() {
        synchronized(lock) {
            isTrackingActive = false
            lastAcceptedSample = null
            smoothedLat = null
            smoothedLon = null
            lastAnchorAltitude = null
            altitudeWindow.clear()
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
            lastUiMotionPublishAtMs = 0L
            lastUiPublishedCm = -1L
            recentStepTimestamps.clear()
            clearResumeMonitorLocked()

            routePoints.clear()
            splits.clear()
            val currentPerm = _telemetry.value.hasPermission
            _telemetry.value = GpsRunTelemetry(
                hasPermission = currentPerm,
                sensorFusionActive = sensorFusionActive,
                currentLatitude = currentLat,
                currentLongitude = currentLon,
                currentBearingDeg = currentBearingDeg
            )
        }
    }

    private fun clearResumeMonitorLocked() {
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

    fun snapshot(): GpsRunTelemetry = synchronized(lock) { _telemetry.value }

    /**
     * Seeds initial map camera coordinate without affecting GPS lock, accuracy, or distance.
     */
    fun onMapSeedCoordinate(latitude: Double, longitude: Double) {
        synchronized(lock) {
            if (currentLat != null && currentLon != null) return
            currentLat = latitude
            currentLon = longitude
            _telemetry.value = _telemetry.value.copy(
                currentLatitude = latitude,
                currentLongitude = longitude
            )
        }
    }

    /**
     * Updates passive GPS readiness before Start is pressed so the runner can see satellite lock
     * without idle multipath scatter shaking the 3m drone camera.
     */
    fun onPassiveSignalSample(sample: GpsSample) {
        synchronized(lock) {
            if (isTrackingActive) return
            val prevLat = currentLat
            val prevLon = currentLon
            if (prevLat != null && prevLon != null) {
                val dist = haversineMeters(prevLat, prevLon, sample.latitude, sample.longitude)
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
            val current = _telemetry.value
            _telemetry.value = current.copy(
                hasFix = sample.accuracyMeters <= 50f,
                accuracyMeters = sample.accuracyMeters,
                lastFixTimestampMs = sample.timestampMs,
                currentLatitude = currentLat,
                currentLongitude = currentLon,
                currentBearingDeg = currentBearingDeg
            )
        }
    }

    /**
     * Feeds real-time tilt-compensated device compass heading.
     * Controls drone & runner facing direction when standing, turning, or moving slowly (< 1.35 m/s),
     * and smoothly yields to authoritative GPS/path course at running speed.
     */
    fun onCompassHeading(azimuthDeg: Float, timestampMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            val normalized = ((azimuthDeg % 360f) + 360f) % 360f
            val filtered = smoothedCompassDeg?.let { blendBearingDeg(it, normalized, 0.30f) } ?: normalized
            smoothedCompassDeg = filtered

            val isFastRunning = isTrackingActive &&
                maxOf(smoothedSpeedMps, imuVelocityMps) >= COMPASS_HANDOFF_SPEED_MPS &&
                lastActiveGpsTimestampMs > 0L &&
                (timestampMs - lastActiveGpsTimestampMs) <= GPS_COAST_WINDOW_MS

            if (isFastRunning) return

            currentBearingDeg = filtered
            val deltaFromPublished = if (lastPublishedCompassBearingDeg.isNaN()) {
                360f
            } else {
                absAngleDiffDeg(lastPublishedCompassBearingDeg, filtered)
            }
            if (deltaFromPublished >= 0.8f && (timestampMs - lastCompassPublishAtMs) >= MOTION_PUBLISH_INTERVAL_MS) {
                lastCompassPublishAtMs = timestampMs
                lastPublishedCompassBearingDeg = filtered
                _telemetry.value = _telemetry.value.copy(currentBearingDeg = filtered)
            }
        }
    }

    /**
     * Supplements IMU peak detection with Android hardware TYPE_STEP_DETECTOR events
     * when ACTIVITY_RECOGNITION permission is granted.
     */
    fun onHardwareStepSample(timestampMs: Long) {
        synchronized(lock) {
            if (isTrackingActive) {
                if (lastStepTimestampMs == 0L || (timestampMs - lastStepTimestampMs) >= STEP_REFRACTORY_MS) {
                    lastStepTimestampMs = timestampMs
                    stepsCount += 1
                    stationaryDurationMs = 0L
                    stationaryStreakMs = 0L
                    activeMotionStreakMs = SUSTAINED_MOTION_RESET_MS
                    recentStepTimestamps.addLast(timestampMs)
                    while (recentStepTimestamps.isNotEmpty() &&
                        (timestampMs - recentStepTimestamps.first()) > CADENCE_WINDOW_MS
                    ) {
                        recentStepTimestamps.removeFirst()
                    }
                    if (recentStepTimestamps.size >= 2) {
                        val spanMs = (recentStepTimestamps.last() - recentStepTimestamps.first()).coerceAtLeast(300L)
                        cadenceSpm = (((recentStepTimestamps.size - 1) * 60_000.0) / spanMs)
                            .roundToInt()
                            .coerceIn(30, 240)
                    }
                    _telemetry.value = _telemetry.value.copy(
                        stepsCount = stepsCount,
                        cadenceSpm = cadenceSpm,
                        stationaryDurationMs = stationaryDurationMs
                    )
                }
            } else if (isResumeMonitoring) {
                if (recordResumeStepLocked(timestampMs)) {
                    _telemetry.value = _telemetry.value.copy(shouldAutoResume = true)
                }
            }
        }
    }

    private fun recordResumeStepLocked(timestampMs: Long): Boolean {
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

    /**
     * Processes a 20-50 Hz linear acceleration magnitude sample during an active run for
     * 1-cm (0.01 m) micro-displacement interpolation, ZUPT zero-drift locking, and cadence.
     * When auto-paused, monitors for renewed running steps or sustained motion to auto-resume.
     */
    fun onMotionSample(
        linearAccelMagnitudeMps2: Float,
        dtSec: Double,
        timestampMs: Long,
        elapsedRunMs: Long
    ): GpsRunTelemetry {
        synchronized(lock) {
            val mag = kotlin.math.abs(linearAccelMagnitudeMps2)
            val safeDtSec = dtSec.coerceIn(0.005, 0.25)
            val dtMs = (safeDtSec * 1000.0).roundToLong().coerceAtLeast(1L)

            if (!isTrackingActive) {
                if (!isResumeMonitoring) return _telemetry.value
                sensorFusionActive = true

                // Detect footstrike peaks while auto-paused without counting paused steps
                if (!resumeInStridePeak && mag >= STRIDE_PEAK_THRESHOLD_MPS2) {
                    resumeInStridePeak = true
                    recordResumeStepLocked(timestampMs)
                } else if (resumeInStridePeak && mag < STRIDE_VALLEY_THRESHOLD_MPS2) {
                    resumeInStridePeak = false
                }

                // Detect sustained running acceleration even if peaks are damped (e.g. chest/armband)
                if (mag >= RESUME_ACTIVE_ACCEL_MPS2) {
                    resumeActiveMotionStreakMs += dtMs
                    if (resumeActiveMotionStreakMs >= RESUME_ACTIVE_MOTION_STREAK_MS) {
                        shouldAutoResume = true
                    }
                } else if (mag < ZUPT_ACCEL_THRESHOLD_MPS2) {
                    resumeActiveMotionStreakMs = (resumeActiveMotionStreakMs - dtMs * 2L).coerceAtLeast(0L)
                }

                if (shouldAutoResume && !_telemetry.value.shouldAutoResume) {
                    _telemetry.value = _telemetry.value.copy(shouldAutoResume = true)
                }
                return _telemetry.value
            }

            sensorFusionActive = true
            lastMotionSampleAtMs = timestampMs
            lastStationaryCheckTsMs = timestampMs

            val hasActiveGpsMotion = smoothedSpeedMps >= MIN_RUNNING_SPEED_MPS &&
                lastActiveGpsTimestampMs > 0L &&
                (timestampMs - lastActiveGpsTimestampMs) <= GPS_COAST_WINDOW_MS

            // 1. ZUPT stationary lock + hysteresis inactivity tracker (decay instead of instant reset on stride crossings)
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

            if (stationaryStreakMs < ZUPT_HOLD_MS && (hasRecentStep || hasActiveGpsMotion)) {
                val targetSpeed = when {
                    smoothedSpeedMps >= MIN_RUNNING_SPEED_MPS -> smoothedSpeedMps
                    cadenceSpm > 0 -> ((cadenceSpm / 60f) * calibratedStrideMeters)
                        .coerceIn(0.65f, 4.5f)
                    else -> (((mag - ZUPT_ACCEL_THRESHOLD_MPS2) * 0.65f) + 0.70f)
                        .coerceIn(0.65f, 3.2f)
                }
                imuVelocityMps = imuVelocityMps * 0.72f + targetSpeed * 0.28f
                val deltaMeters = imuVelocityMps * safeDtSec
                if (deltaMeters > 0.0) {
                    val leadCap = if (lastAcceptedSample == null) {
                        MAX_PRE_GPS_IMU_LEAD_METERS
                    } else {
                        MAX_MICRO_IMU_LEAD_METERS
                    }
                    microImuOffsetMeters = (microImuOffsetMeters + deltaMeters)
                        .coerceAtMost(leadCap)

                    // Advance visual head coordinate along active heading (bounded within 3.5m of GPS anchor)
                    val anchorLat = smoothedLat
                    val anchorLon = smoothedLon
                    if (anchorLat != null && anchorLon != null) {
                        val baseLat = currentLat ?: anchorLat
                        val baseLon = currentLon ?: anchorLon
                        val rad = Math.toRadians(currentBearingDeg.toDouble())
                        val cosAnchorLat = cos(Math.toRadians(anchorLat)).coerceAtLeast(0.2)
                        val candidateLat = baseLat + (deltaMeters * cos(rad)) / METERS_PER_DEGREE_LAT
                        val candidateLon = baseLon + (deltaMeters * sin(rad)) / (METERS_PER_DEGREE_LAT * cosAnchorLat)
                        val offsetFromAnchor = haversineMeters(anchorLat, anchorLon, candidateLat, candidateLon)
                        if (offsetFromAnchor <= MAX_VISUAL_DEAD_RECKONING_RADIUS_METERS) {
                            currentLat = candidateLat
                            currentLon = candidateLon
                        } else if (offsetFromAnchor > 0.001) {
                            val scale = MAX_VISUAL_DEAD_RECKONING_RADIUS_METERS / offsetFromAnchor
                            currentLat = anchorLat + (candidateLat - anchorLat) * scale
                            currentLon = anchorLon + (candidateLon - anchorLon) * scale
                        }
                    }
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
            val stationaryJustReset = stationaryDurationMs == 0L && _telemetry.value.stationaryDurationMs > 0L
            val shouldPublish = exactCm != lastUiPublishedCm ||
                stationaryJustReset ||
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
                smoothedLat = sample.latitude
                smoothedLon = sample.longitude
                currentLat = sample.latitude
                currentLon = sample.longitude
                stepsAtLastGpsAnchor = stepsCount
                lastStationaryCheckTsMs = sample.timestampMs
                if (sample.altitudeMeters != 0.0) {
                    altitudeWindow.addLast(sample.altitudeMeters)
                    if (lastAnchorAltitude == null) {
                        lastAnchorAltitude = sample.altitudeMeters
                    }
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
                if (sample.bearingDeg != null && speedMps >= COMPASS_HANDOFF_SPEED_MPS) {
                    currentBearingDeg = blendBearingDeg(currentBearingDeg, sample.bearingDeg, 0.50f)
                }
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

            // Mild accuracy-weighted coordinate EMA suppresses multipath scatter while tracking true corners
            val prevLat = smoothedLat ?: previous.latitude
            val prevLon = smoothedLon ?: previous.longitude
            val coordAlpha = (1.0 - ((sample.accuracyMeters - 4f).coerceIn(0f, 20f) / 45.0))
                .coerceIn(0.55, 0.92)
            val filteredLat = prevLat + coordAlpha * (sample.latitude - prevLat)
            val filteredLon = prevLon + coordAlpha * (sample.longitude - prevLon)

            val stepMeters = haversineMeters(
                prevLat,
                prevLon,
                filteredLat,
                filteredLon
            )

            val impliedSpeedMps = (stepMeters / deltaTimeSec).toFloat()

            // Reject impossible GPS teleport spikes
            if (impliedSpeedMps > MAX_HUMAN_SPEED_MPS && stepMeters > 10.0) {
                return current
            }

            val reportedSpeed = sample.speedMps?.takeIf { it >= 0f }
            val minMovementThreshold = computeMovementDeadband(
                prevAccuracyMeters = previous.accuracyMeters,
                currAccuracyMeters = sample.accuracyMeters,
                reportedSpeedMps = reportedSpeed
            )

            val gpsDtMs = if (lastStationaryCheckTsMs > 0L && sample.timestampMs > lastStationaryCheckTsMs) {
                (sample.timestampMs - lastStationaryCheckTsMs).coerceIn(0L, 5_000L)
            } else {
                0L
            }
            lastStationaryCheckTsMs = sample.timestampMs

            if (stepMeters >= minMovementThreshold) {
                rawDistanceMeters += stepMeters
                // Calibrate dynamic stride length from real GPS progress vs detected footstrikes
                val deltaSteps = stepsCount - stepsAtLastGpsAnchor
                if (stepMeters >= 8.0 && deltaSteps >= 3) {
                    val observedStride = (stepMeters / deltaSteps).toFloat().coerceIn(0.55f, 1.40f)
                    calibratedStrideMeters = (calibratedStrideMeters * 0.70f + observedStride * 0.30f)
                        .coerceIn(0.55f, 1.40f)
                }
                stepsAtLastGpsAnchor = stepsCount

                // Re-anchor IMU micro-offset strictly against authoritative GPS step
                microImuOffsetMeters = (microImuOffsetMeters - stepMeters)
                    .coerceIn(0.0, MAX_MICRO_IMU_LEAD_METERS)
                fusedHighWaterMeters = maxOf(fusedHighWaterMeters, rawDistanceMeters + microImuOffsetMeters)

                lastAcceptedSample = sample
                smoothedLat = filteredLat
                smoothedLon = filteredLon
                val prevVisLat = currentLat
                val prevVisLon = currentLon
                if (prevVisLat != null && prevVisLon != null) {
                    val visGap = haversineMeters(prevVisLat, prevVisLon, filteredLat, filteredLon)
                    val pullAlpha = if (visGap > 4.0) 1.0 else 0.65
                    currentLat = prevVisLat + pullAlpha * (filteredLat - prevVisLat)
                    currentLon = prevVisLon + pullAlpha * (filteredLon - prevVisLon)
                } else {
                    currentLat = filteredLat
                    currentLon = filteredLon
                }
                val measuredSpeed = (reportedSpeed ?: impliedSpeedMps).coerceIn(0f, MAX_HUMAN_SPEED_MPS)
                val gpsCourseDeg = when {
                    sample.bearingDeg != null && measuredSpeed >= COMPASS_HANDOFF_SPEED_MPS -> sample.bearingDeg
                    stepMeters >= 1.5 -> computeBearingDegrees(prevLat, prevLon, filteredLat, filteredLon)
                    else -> null
                }
                if (gpsCourseDeg != null) {
                    currentBearingDeg = blendBearingDeg(currentBearingDeg, gpsCourseDeg, 0.45f)
                }
                lastActiveGpsTimestampMs = sample.timestampMs
                val hasRecentStep = lastStepTimestampMs > 0L && (sample.timestampMs - lastStepTimestampMs) <= 2500L
                if (measuredSpeed >= MIN_RUNNING_SPEED_MPS || !sensorFusionActive || hasRecentStep) {
                    stationaryDurationMs = 0L
                }

                // Elevation gain with 3-sample smoothing & anti-noise hysteresis
                if (sample.altitudeMeters != 0.0) {
                    altitudeWindow.addLast(sample.altitudeMeters)
                    if (altitudeWindow.size > 3) {
                        altitudeWindow.removeFirst()
                    }
                    val smoothedAlt = altitudeWindow.average()
                    val anchorAlt = lastAnchorAltitude
                    if (anchorAlt == null) {
                        lastAnchorAltitude = smoothedAlt
                    } else {
                        val altDiff = smoothedAlt - anchorAlt
                        if (altDiff >= ELEVATION_GAIN_HYSTERESIS_METERS) {
                            elevationGainMeters += altDiff
                            lastAnchorAltitude = smoothedAlt
                        } else if (altDiff <= -ELEVATION_GAIN_HYSTERESIS_METERS) {
                            lastAnchorAltitude = smoothedAlt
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
                        filteredLat,
                        filteredLon
                    )
                }
                if (distFromLastPoint >= ROUTE_POINT_MIN_SPACING_METERS) {
                    val newPoint = RoutePoint(
                        latitude = filteredLat,
                        longitude = filteredLon,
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

                smoothedSpeedMps = if (smoothedSpeedMps <= 0.1f) {
                    measuredSpeed
                } else {
                    smoothedSpeedMps * 0.55f + measuredSpeed * 0.45f
                }
            } else {
                // Runner is inside GPS distance deadband: keep distance invariant while gently gliding visual reticle when moving
                val prevVisLat = currentLat
                val prevVisLon = currentLon
                if (prevVisLat != null && prevVisLon != null &&
                    ((reportedSpeed != null && reportedSpeed >= 0.8f) || imuVelocityMps >= 0.8f)
                ) {
                    currentLat = prevVisLat + 0.28 * (filteredLat - prevVisLat)
                    currentLon = prevVisLon + 0.28 * (filteredLon - prevVisLon)
                }
                if (sample.bearingDeg != null && (reportedSpeed ?: 0f) >= COMPASS_HANDOFF_SPEED_MPS) {
                    currentBearingDeg = blendBearingDeg(currentBearingDeg, sample.bearingDeg, 0.35f)
                }
                smoothedSpeedMps = (smoothedSpeedMps * 0.6f).let { if (it < 0.25f) 0f else it }

                // GPS-assisted stationary clock when IMU isn't emitting or runner is still
                val imuSilent = !sensorFusionActive ||
                    lastMotionSampleAtMs == 0L ||
                    (sample.timestampMs - lastMotionSampleAtMs) > 1200L
                val isGpsStill = (reportedSpeed ?: 0f) < MIN_RUNNING_SPEED_MPS && imuVelocityMps < MIN_RUNNING_SPEED_MPS
                if (imuSilent && isGpsStill && gpsDtMs > 0L) {
                    stationaryDurationMs += gpsDtMs
                }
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

    /**
     * Monitors GPS movement while auto-paused without mutating run distance, splits, or route.
     */
    fun onPausedGpsSample(sample: GpsSample): GpsRunTelemetry {
        synchronized(lock) {
            // Keep map marker fresh without adding distance
            val prevLat = currentLat
            val prevLon = currentLon
            if (prevLat != null && prevLon != null) {
                val dist = haversineMeters(prevLat, prevLon, sample.latitude, sample.longitude)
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

            if (isResumeMonitoring && sample.accuracyMeters <= MAX_ACCEPTABLE_ACCURACY_METERS) {
                val anchorLat = resumeAnchorLat ?: sample.latitude.also { resumeAnchorLat = it }
                val anchorLon = resumeAnchorLon ?: sample.longitude.also { resumeAnchorLon = it }
                val reportedSpeed = sample.speedMps?.takeIf { it >= 0f }
                val distFromAnchor = haversineMeters(anchorLat, anchorLon, sample.latitude, sample.longitude)

                val prevPaused = resumeLastGpsSample
                val impliedSpeed = if (prevPaused != null) {
                    val dtSec = ((sample.elapsedRealtimeNanos - prevPaused.elapsedRealtimeNanos) / 1_000_000_000.0)
                        .coerceAtLeast(0.05)
                    val step = haversineMeters(prevPaused.latitude, prevPaused.longitude, sample.latitude, sample.longitude)
                    (step / dtSec).toFloat()
                } else {
                    0f
                }

                // Ignore impossible teleport spikes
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

            val updated = _telemetry.value.copy(
                hasFix = sample.accuracyMeters <= 50f,
                accuracyMeters = sample.accuracyMeters,
                lastFixTimestampMs = sample.timestampMs,
                currentLatitude = currentLat,
                currentLongitude = currentLon,
                currentBearingDeg = currentBearingDeg,
                shouldAutoResume = shouldAutoResume
            )
            _telemetry.value = updated
            return updated
        }
    }

    /**
     * Advances stationary duration if neither motion sensors nor GPS have delivered fresh updates
     * recently while running (e.g., phone placed motionless on a bench or GPS paused indoors).
     */
    fun advanceStationaryClockIfIdle(nowTimestampMs: Long): GpsRunTelemetry {
        synchronized(lock) {
            if (!isTrackingActive) return _telemetry.value
            val current = _telemetry.value
            if (!current.hasFix && !sensorFusionActive) return current

            val latestSignal = maxOf(lastMotionSampleAtMs, lastStationaryCheckTsMs)
            if (latestSignal == 0L) {
                lastStationaryCheckTsMs = nowTimestampMs
                return current
            }
            val gapMs = nowTimestampMs - latestSignal
            if (gapMs >= 900L && imuVelocityMps < MIN_RUNNING_SPEED_MPS && smoothedSpeedMps < MIN_RUNNING_SPEED_MPS) {
                val delta = gapMs.coerceAtMost(6_000L)
                stationaryDurationMs += delta
                lastStationaryCheckTsMs = nowTimestampMs
                val updated = current.copy(stationaryDurationMs = stationaryDurationMs)
                _telemetry.value = updated
                return updated
            }
            return current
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
            shouldAutoResume = shouldAutoResume,
            routePoints = routePoints.toList(),
            splits = splits.toList(),
            lastFixTimestampMs = timestampMs,
            currentLatitude = currentLat,
            currentLongitude = currentLon,
            currentBearingDeg = currentBearingDeg
        )
        _telemetry.value = updated
        return updated
    }

    private fun computeMovementDeadband(
        prevAccuracyMeters: Float,
        currAccuracyMeters: Float,
        reportedSpeedMps: Float?
    ): Double {
        val pairedAcc = (prevAccuracyMeters + currAccuracyMeters) * 0.5f
        // If GPS Doppler confirms active running speed with good lock, trust steps down to 1.0m
        if (reportedSpeedMps != null && reportedSpeedMps >= 1.1f && pairedAcc <= 16f) {
            return 1.0
        }
        return (pairedAcc * 0.30).coerceIn(1.2, 4.5)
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

    private fun blendBearingDeg(fromDeg: Float, toDeg: Float, alpha: Float): Float {
        var diff = ((toDeg - fromDeg) % 360f + 540f) % 360f - 180f
        if (diff < -180f) diff += 360f
        return ((fromDeg + diff * alpha) % 360f + 360f) % 360f
    }

    private fun absAngleDiffDeg(a: Float, b: Float): Float {
        var diff = ((b - a) % 360f + 540f) % 360f - 180f
        if (diff < -180f) diff += 360f
        return kotlin.math.abs(diff)
    }

    companion object {
        private const val EARTH_RADIUS_METERS = 6_371_000.0
        private const val METERS_PER_DEGREE_LAT = 111_320.0
        private const val MAX_ACCEPTABLE_ACCURACY_METERS = 25f
        private const val MAX_HUMAN_SPEED_MPS = 13.5f // ~48.6 km/h ceiling rejects vehicle/GPS jumps
        private const val MIN_RUNNING_SPEED_MPS = 0.60f
        private const val COMPASS_HANDOFF_SPEED_MPS = 1.35f
        private const val ELEVATION_GAIN_HYSTERESIS_METERS = 2.5
        private const val ROUTE_POINT_MIN_SPACING_METERS = 3.0
        private const val MAX_ROUTE_POINTS = 600
        private const val SPLIT_STEP_METERS = 500

        // 1cm ZUPT & stride cadence + auto-pause/resume constants
        private const val ZUPT_ACCEL_THRESHOLD_MPS2 = 0.42f
        private const val ACTIVE_MOTION_THRESHOLD_MPS2 = 0.75f
        private const val SUSTAINED_MOTION_RESET_MS = 350L
        private const val ZUPT_HOLD_MS = 220L
        private const val STRIDE_PEAK_THRESHOLD_MPS2 = 2.20f
        private const val STRIDE_VALLEY_THRESHOLD_MPS2 = 1.30f
        private const val STEP_REFRACTORY_MS = 260L
        private const val STEP_MOTION_WINDOW_MS = 1050L
        private const val GPS_COAST_WINDOW_MS = 2400L
        private const val CADENCE_WINDOW_MS = 8000L
        private const val RESUME_STEP_WINDOW_MS = 2600L
        private const val RESUME_MIN_STEPS = 2
        private const val RESUME_ACTIVE_ACCEL_MPS2 = 1.30f
        private const val RESUME_ACTIVE_MOTION_STREAK_MS = 1100L
        private const val RESUME_GPS_SPEED_MPS = 1.35f
        private const val MIN_RESUME_IMPLIED_SPEED_MPS = 1.10f
        private const val DEFAULT_STRIDE_LENGTH_METERS = 0.72f
        private const val MAX_MICRO_IMU_LEAD_METERS = 1.5
        private const val MAX_PRE_GPS_IMU_LEAD_METERS = 2.2
        private const val MAX_VISUAL_DEAD_RECKONING_RADIUS_METERS = 3.5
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
