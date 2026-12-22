package com.virgees.deltarun.location

import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.RoutePoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GpsSample(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double,
    val accuracyMeters: Float,
    val speedMps: Float?,
    val elapsedRealtimeNanos: Long,
    val timestampMs: Long,
    val bearingDeg: Float? = null,
    val hasAltitude: Boolean = altitudeMeters != 0.0,
    val verticalAccuracyMeters: Float? = null,
    val speedAccuracyMps: Float? = null,
    val bearingAccuracyDeg: Float? = null
)

/**
 * Thread-safe tracking state machine coordinating [Kalman2DPositionFilter],
 * [GpsSensorFusionFilter], and [GpsDistancePaceCalculator] to emit 1-cm [GpsRunTelemetry].
 */
class GpsRunTracker {

    private val lock = Any()
    private val _telemetry = MutableStateFlow(GpsRunTelemetry())
    val telemetry: StateFlow<GpsRunTelemetry> = _telemetry.asStateFlow()

    private val distanceCalculator = GpsDistancePaceCalculator()
    private val fusionFilter = GpsSensorFusionFilter()
    private val kalmanFilter = Kalman2DPositionFilter()
    private var latestGnss = GnssDiagnosticsSnapshot()

    private var isTrackingActive = false
    private var lastAcceptedSample: GpsSample? = null
    private var lastUiMotionPublishAtMs = 0L
    private var lastUiPublishedCm = -1L

    fun setPermissionState(granted: Boolean) {
        synchronized(lock) {
            _telemetry.value = _telemetry.value.copy(hasPermission = granted)
        }
    }

    fun setSensorFusionActive(active: Boolean) {
        synchronized(lock) {
            fusionFilter.setSensorFusionActive(active)
            _telemetry.value = _telemetry.value.copy(sensorFusionActive = active)
        }
    }

    fun onGnssDiagnostics(snapshot: GnssDiagnosticsSnapshot) {
        synchronized(lock) {
            latestGnss = snapshot
            _telemetry.value = _telemetry.value.copy(
                satellitesUsed = snapshot.satellitesUsed,
                satellitesVisible = snapshot.satellitesVisible,
                meanCn0DbHz = snapshot.meanCn0DbHz,
                hasDualFrequencyL5 = snapshot.hasDualFrequencyL5,
                hasCarrierPhaseAdr = snapshot.hasCarrierPhaseAdr,
                constellationCount = snapshot.constellationCount,
                rawMeasurementsSupported = snapshot.rawMeasurementsSupported,
                gnssCorrectionMode = snapshot.buildCorrectionMode()
            )
        }
    }

    fun startNewSession() {
        synchronized(lock) {
            isTrackingActive = true
            lastAcceptedSample = null
            lastUiMotionPublishAtMs = 0L
            lastUiPublishedCm = -1L
            distanceCalculator.reset()
            fusionFilter.resetSession()
            kalmanFilter.reset()

            val currentPerm = _telemetry.value.hasPermission
            _telemetry.value = GpsRunTelemetry(
                hasPermission = currentPerm,
                sensorFusionActive = fusionFilter.sensorFusionActive,
                currentLatitude = fusionFilter.currentLat,
                currentLongitude = fusionFilter.currentLon,
                currentBearingDeg = fusionFilter.currentBearingDeg,
                satellitesUsed = latestGnss.satellitesUsed,
                satellitesVisible = latestGnss.satellitesVisible,
                meanCn0DbHz = latestGnss.meanCn0DbHz,
                hasDualFrequencyL5 = latestGnss.hasDualFrequencyL5,
                hasCarrierPhaseAdr = latestGnss.hasCarrierPhaseAdr,
                constellationCount = latestGnss.constellationCount,
                rawMeasurementsSupported = latestGnss.rawMeasurementsSupported,
                gnssCorrectionMode = latestGnss.buildCorrectionMode()
            )
        }
    }

    fun pauseSession(monitorForAutoResume: Boolean = false) {
        synchronized(lock) {
            isTrackingActive = false
            lastAcceptedSample = null
            distanceCalculator.clearTransientWindowsOnPauseOrResume()
            fusionFilter.pauseSession(monitorForAutoResume)
            kalmanFilter.reset()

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
            distanceCalculator.clearTransientWindowsOnPauseOrResume()
            fusionFilter.resumeSession()
            kalmanFilter.reset()
            _telemetry.value = _telemetry.value.copy(
                stationaryDurationMs = 0L,
                shouldAutoResume = false
            )
        }
    }

    fun restoreAccumulatedDistanceCm(distanceCm: Long) {
        synchronized(lock) {
            if (distanceCm <= 0L) return
            distanceCalculator.restoreDistanceCm(distanceCm)
            val current = _telemetry.value
            val restoredCm = distanceCalculator.exactDistanceCm()
            val restoredMeters = distanceCalculator.exactMeters()
            val restoredDouble = distanceCalculator.fusedHighWaterMeters
            _telemetry.value = current.copy(
                exactDistanceCm = restoredCm,
                exactMeters = restoredMeters,
                rawDistanceMeters = restoredDouble,
                caloriesKcal = GpsDistancePaceCalculator.computeCaloriesKcal(restoredDouble)
            )
        }
    }

    fun finalizeSessionRoute() {
        synchronized(lock) {
            val endLat = fusionFilter.currentLat ?: fusionFilter.smoothedLat ?: lastAcceptedSample?.latitude
            val endLon = fusionFilter.currentLon ?: fusionFilter.smoothedLon ?: lastAcceptedSample?.longitude
            if (endLat != null && endLon != null) {
                val endAlt = lastAcceptedSample?.altitudeMeters ?: 0.0
                distanceCalculator.finalizeEndRoutePoint(endLat, endLon, endAlt)
                _telemetry.value = _telemetry.value.copy(
                    routePoints = distanceCalculator.routePointsSnapshot()
                )
            }
        }
    }

    fun reset() {
        synchronized(lock) {
            isTrackingActive = false
            lastAcceptedSample = null
            lastUiMotionPublishAtMs = 0L
            lastUiPublishedCm = -1L
            distanceCalculator.reset()
            fusionFilter.resetSession()
            kalmanFilter.reset()

            val currentPerm = _telemetry.value.hasPermission
            _telemetry.value = GpsRunTelemetry(
                hasPermission = currentPerm,
                sensorFusionActive = fusionFilter.sensorFusionActive,
                currentLatitude = fusionFilter.currentLat,
                currentLongitude = fusionFilter.currentLon,
                currentBearingDeg = fusionFilter.currentBearingDeg,
                satellitesUsed = latestGnss.satellitesUsed,
                satellitesVisible = latestGnss.satellitesVisible,
                meanCn0DbHz = latestGnss.meanCn0DbHz,
                hasDualFrequencyL5 = latestGnss.hasDualFrequencyL5,
                hasCarrierPhaseAdr = latestGnss.hasCarrierPhaseAdr,
                constellationCount = latestGnss.constellationCount,
                rawMeasurementsSupported = latestGnss.rawMeasurementsSupported,
                gnssCorrectionMode = latestGnss.buildCorrectionMode()
            )
        }
    }

    fun snapshot(): GpsRunTelemetry = synchronized(lock) { _telemetry.value }

    /**
     * Seeds initial map camera coordinate without affecting GPS lock, accuracy, or distance.
     */
    fun onMapSeedCoordinate(latitude: Double, longitude: Double) {
        synchronized(lock) {
            if (fusionFilter.currentLat != null && fusionFilter.currentLon != null) return
            fusionFilter.currentLat = latitude
            fusionFilter.currentLon = longitude
            _telemetry.value = _telemetry.value.copy(
                currentLatitude = latitude,
                currentLongitude = longitude
            )
        }
    }

    /**
     * Updates passive GPS readiness before Start is pressed.
     */
    fun onPassiveSignalSample(sample: GpsSample) {
        synchronized(lock) {
            if (isTrackingActive || !LocationTrackingClient.isValidCoordinate(sample.latitude, sample.longitude)) return
            fusionFilter.updatePassiveOrPausedMarker(sample)
            val current = _telemetry.value
            _telemetry.value = current.copy(
                hasFix = sample.accuracyMeters <= 50f,
                accuracyMeters = sample.accuracyMeters,
                lastFixTimestampMs = sample.timestampMs,
                currentLatitude = fusionFilter.currentLat,
                currentLongitude = fusionFilter.currentLon,
                currentBearingDeg = fusionFilter.currentBearingDeg
            )
        }
    }

    /**
     * Feeds real-time tilt-compensated device compass heading.
     */
    fun onCompassHeading(azimuthDeg: Float, timestampMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            val shouldPublish = fusionFilter.processCompassHeading(
                azimuthDeg = azimuthDeg,
                timestampMs = timestampMs,
                isTrackingActive = isTrackingActive
            )
            if (shouldPublish) {
                _telemetry.value = _telemetry.value.copy(currentBearingDeg = fusionFilter.currentBearingDeg)
            }
        }
    }

    /**
     * Supplements IMU peak detection with Android hardware TYPE_STEP_DETECTOR events.
     */
    fun onHardwareStepSample(timestampMs: Long) {
        synchronized(lock) {
            if (isTrackingActive) {
                if (fusionFilter.recordActiveHardwareStep(timestampMs)) {
                    _telemetry.value = _telemetry.value.copy(
                        stepsCount = fusionFilter.stepsCount,
                        cadenceSpm = fusionFilter.cadenceSpm,
                        stationaryDurationMs = fusionFilter.stationaryDurationMs
                    )
                }
            } else if (fusionFilter.isResumeMonitoring) {
                if (fusionFilter.recordResumeStep(timestampMs)) {
                    _telemetry.value = _telemetry.value.copy(shouldAutoResume = true)
                }
            }
        }
    }

    /**
     * Processes a 20-50 Hz linear acceleration magnitude sample during an active or auto-paused run.
     */
    fun onMotionSample(
        linearAccelMagnitudeMps2: Float,
        dtSec: Double,
        timestampMs: Long,
        elapsedRunMs: Long
    ): GpsRunTelemetry {
        synchronized(lock) {
            if (!isTrackingActive) {
                if (!fusionFilter.isResumeMonitoring) return _telemetry.value
                val shouldResume = fusionFilter.processPausedMotion(
                    linearAccelMagnitudeMps2 = linearAccelMagnitudeMps2,
                    dtSec = dtSec,
                    timestampMs = timestampMs
                )
                if (shouldResume && !_telemetry.value.shouldAutoResume) {
                    _telemetry.value = _telemetry.value.copy(shouldAutoResume = true)
                }
                return _telemetry.value
            }

            val deltaMeters = fusionFilter.processActiveMotion(
                linearAccelMagnitudeMps2 = linearAccelMagnitudeMps2,
                dtSec = dtSec,
                timestampMs = timestampMs
            )

            if (fusionFilter.stationaryStreakMs >= GpsSensorFusionFilter.ZUPT_HOLD_MS && kalmanFilter.isReady()) {
                kalmanFilter.applyStationaryZeroVelocityUpdate()
            }

            distanceCalculator.updateMicroImuOffset(
                deltaMeters = deltaMeters,
                hasGpsAnchor = lastAcceptedSample != null
            )
            distanceCalculator.captureSplits(elapsedRunMs)

            val exactCm = distanceCalculator.exactDistanceCm()
            val stationaryJustReset = fusionFilter.stationaryDurationMs == 0L &&
                _telemetry.value.stationaryDurationMs > 0L
            val shouldPublish = exactCm != lastUiPublishedCm ||
                stationaryJustReset ||
                (timestampMs - lastUiMotionPublishAtMs) >= GpsSensorFusionFilter.MOTION_PUBLISH_INTERVAL_MS

            if (!shouldPublish) {
                return _telemetry.value
            }

            lastUiPublishedCm = exactCm
            lastUiMotionPublishAtMs = timestampMs

            val effectiveSpeed = if (fusionFilter.smoothedSpeedMps >= GpsSensorFusionFilter.MIN_RUNNING_SPEED_MPS) {
                fusionFilter.smoothedSpeedMps
            } else {
                fusionFilter.imuVelocityMps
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
            if (!LocationTrackingClient.isValidCoordinate(sample.latitude, sample.longitude)) {
                return current
            }
            if (!GpsSensorFusionFilter.isAcceptableAccuracy(sample.accuracyMeters)) {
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
                kalmanFilter.initialize(
                    lat = sample.latitude,
                    lon = sample.longitude,
                    horizontalAccuracyMeters = sample.accuracyMeters,
                    elapsedNanos = sample.elapsedRealtimeNanos
                )
                if (sample.speedMps != null && sample.bearingDeg != null) {
                    kalmanFilter.updateVelocityDoppler(
                        speedMps = sample.speedMps,
                        bearingDeg = sample.bearingDeg,
                        speedAccuracyMps = sample.speedAccuracyMps,
                        bearingAccuracyDeg = sample.bearingAccuracyDeg
                    )
                }
                fusionFilter.smoothedLat = sample.latitude
                fusionFilter.smoothedLon = sample.longitude
                fusionFilter.currentLat = sample.latitude
                fusionFilter.currentLon = sample.longitude
                fusionFilter.stepsAtLastGpsAnchor = fusionFilter.stepsCount
                fusionFilter.lastStationaryCheckTsMs = sample.timestampMs
                distanceCalculator.seedInitialAltitudeAndRoutePoint(
                    latitude = sample.latitude,
                    longitude = sample.longitude,
                    altitudeMeters = sample.altitudeMeters,
                    hasAltitude = sample.hasAltitude
                )
                val speedMps = (sample.speedMps ?: 0f).coerceIn(0f, GpsSensorFusionFilter.MAX_HUMAN_SPEED_MPS)
                if (sample.bearingDeg != null && speedMps >= GpsSensorFusionFilter.COMPASS_HANDOFF_SPEED_MPS) {
                    fusionFilter.currentBearingDeg = GpsSensorFusionFilter.blendBearingDeg(
                        fusionFilter.currentBearingDeg,
                        sample.bearingDeg,
                        0.50f
                    )
                }
                if (speedMps >= GpsSensorFusionFilter.MIN_RUNNING_SPEED_MPS) {
                    fusionFilter.lastActiveGpsTimestampMs = sample.timestampMs
                    fusionFilter.stationaryDurationMs = 0L
                }
                return publishTelemetryLocked(
                    hasFix = true,
                    accuracyMeters = sample.accuracyMeters,
                    verticalAccuracyMeters = sample.verticalAccuracyMeters,
                    instantSpeedMps = speedMps,
                    elapsedRunMs = elapsedRunMs,
                    timestampMs = sample.timestampMs
                )
            }

            if (sample.elapsedRealtimeNanos > 0L &&
                previous.elapsedRealtimeNanos > 0L &&
                sample.elapsedRealtimeNanos < previous.elapsedRealtimeNanos
            ) {
                return current
            }

            val deltaTimeSec = ((sample.elapsedRealtimeNanos - previous.elapsedRealtimeNanos) / 1_000_000_000.0)
                .coerceAtLeast(0.05)

            val prevLat = fusionFilter.smoothedLat ?: previous.latitude
            val prevLon = fusionFilter.smoothedLon ?: previous.longitude
            val rawJumpMeters = GpsDistancePaceCalculator.haversineMeters(
                prevLat,
                prevLon,
                sample.latitude,
                sample.longitude
            )
            if (GpsSensorFusionFilter.isTeleportSpike(rawJumpMeters, deltaTimeSec)) {
                return current
            }

            val isStationaryLocked = fusionFilter.stationaryStreakMs >= GpsSensorFusionFilter.ZUPT_HOLD_MS
            kalmanFilter.predict(
                elapsedNanos = sample.elapsedRealtimeNanos,
                isStationaryLocked = isStationaryLocked
            )
            if (sample.speedMps != null && sample.bearingDeg != null) {
                kalmanFilter.updateVelocityDoppler(
                    speedMps = sample.speedMps,
                    bearingDeg = sample.bearingDeg,
                    speedAccuracyMps = sample.speedAccuracyMps,
                    bearingAccuracyDeg = sample.bearingAccuracyDeg
                )
            } else if (isStationaryLocked) {
                kalmanFilter.applyStationaryZeroVelocityUpdate()
            }

            val filteredLatLon = kalmanFilter.updatePosition(
                lat = sample.latitude,
                lon = sample.longitude,
                horizontalAccuracyMeters = sample.accuracyMeters,
                noiseMultiplier = latestGnss.measurementNoiseMultiplier,
                rejectOutliers = true
            )
            if (filteredLatLon == null) {
                val updated = current.copy(
                    accuracyMeters = sample.accuracyMeters,
                    verticalAccuracyMeters = sample.verticalAccuracyMeters ?: current.verticalAccuracyMeters,
                    rejectedMultipathSpikes = kalmanFilter.rejectedOutliersCount,
                    lastFixTimestampMs = sample.timestampMs
                )
                _telemetry.value = updated
                return updated
            }
            val (filteredLat, filteredLon) = filteredLatLon

            val stepMeters = GpsDistancePaceCalculator.haversineMeters(
                prevLat,
                prevLon,
                filteredLat,
                filteredLon
            )

            if (GpsSensorFusionFilter.isTeleportSpike(stepMeters, deltaTimeSec)) {
                return current
            }

            val impliedSpeedMps = (stepMeters / deltaTimeSec).toFloat()
            val reportedSpeed = sample.speedMps?.takeIf { it >= 0f }
            val minMovementThreshold = GpsSensorFusionFilter.computeMovementDeadband(
                prevAccuracyMeters = previous.accuracyMeters,
                currAccuracyMeters = sample.accuracyMeters,
                reportedSpeedMps = reportedSpeed
            )

            val gpsDtMs = if (fusionFilter.lastStationaryCheckTsMs > 0L &&
                sample.timestampMs > fusionFilter.lastStationaryCheckTsMs
            ) {
                (sample.timestampMs - fusionFilter.lastStationaryCheckTsMs).coerceIn(0L, 5_000L)
            } else {
                0L
            }
            fusionFilter.lastStationaryCheckTsMs = sample.timestampMs

            val hasRecentStepForFix = fusionFilter.lastStepTimestampMs > 0L &&
                (sample.timestampMs - fusionFilter.lastStepTimestampMs) <= 2500L
            val hasDopplerMotion = (reportedSpeed ?: 0f) >= 0.8f
            val effectiveThreshold = if (sample.accuracyMeters > 12f && !hasDopplerMotion && !hasRecentStepForFix) {
                maxOf(minMovementThreshold, sample.accuracyMeters * 0.65)
            } else {
                minMovementThreshold
            }

            if (stepMeters >= effectiveThreshold) {
                fusionFilter.calibrateStride(stepMeters)
                distanceCalculator.addAcceptedGpsStep(stepMeters)

                lastAcceptedSample = sample
                fusionFilter.smoothedLat = filteredLat
                fusionFilter.smoothedLon = filteredLon
                fusionFilter.pullVisualMarkerTo(filteredLat, filteredLon)

                val measuredSpeed = (reportedSpeed ?: impliedSpeedMps)
                    .coerceIn(0f, GpsSensorFusionFilter.MAX_HUMAN_SPEED_MPS)
                val gpsCourseDeg = when {
                    sample.bearingDeg != null && measuredSpeed >= GpsSensorFusionFilter.COMPASS_HANDOFF_SPEED_MPS ->
                        sample.bearingDeg
                    stepMeters >= 1.5 ->
                        GpsDistancePaceCalculator.computeBearingDegrees(prevLat, prevLon, filteredLat, filteredLon)
                    else -> null
                }
                if (gpsCourseDeg != null) {
                    fusionFilter.currentBearingDeg = GpsSensorFusionFilter.blendBearingDeg(
                        fusionFilter.currentBearingDeg,
                        gpsCourseDeg,
                        0.45f
                    )
                }
                fusionFilter.lastActiveGpsTimestampMs = sample.timestampMs
                val hasRecentStep = fusionFilter.lastStepTimestampMs > 0L &&
                    (sample.timestampMs - fusionFilter.lastStepTimestampMs) <= 2500L
                if (measuredSpeed >= GpsSensorFusionFilter.MIN_RUNNING_SPEED_MPS ||
                    !fusionFilter.sensorFusionActive ||
                    hasRecentStep
                ) {
                    fusionFilter.stationaryDurationMs = 0L
                }

                distanceCalculator.recordElevationSample(
                    altitudeMeters = sample.altitudeMeters,
                    hasAltitude = sample.hasAltitude,
                    verticalAccuracyMeters = sample.verticalAccuracyMeters
                )
                distanceCalculator.maybeAppendRoutePoint(filteredLat, filteredLon, sample.altitudeMeters)
                distanceCalculator.captureSplits(elapsedRunMs)

                fusionFilter.smoothedSpeedMps = if (fusionFilter.smoothedSpeedMps <= 0.1f) {
                    measuredSpeed
                } else {
                    fusionFilter.smoothedSpeedMps * 0.55f + measuredSpeed * 0.45f
                }
            } else {
                val prevVisLat = fusionFilter.currentLat
                val prevVisLon = fusionFilter.currentLon
                val isMovingSubDeadband = (reportedSpeed != null && reportedSpeed >= GpsSensorFusionFilter.MIN_RUNNING_SPEED_MPS) ||
                    fusionFilter.imuVelocityMps >= GpsSensorFusionFilter.MIN_RUNNING_SPEED_MPS
                if (prevVisLat != null && prevVisLon != null &&
                    ((reportedSpeed != null && reportedSpeed >= 0.8f) || fusionFilter.imuVelocityMps >= 0.8f)
                ) {
                    fusionFilter.currentLat = prevVisLat + 0.28 * (filteredLat - prevVisLat)
                    fusionFilter.currentLon = prevVisLon + 0.28 * (filteredLon - prevVisLon)
                }
                if (sample.bearingDeg != null &&
                    (reportedSpeed ?: 0f) >= GpsSensorFusionFilter.COMPASS_HANDOFF_SPEED_MPS
                ) {
                    fusionFilter.currentBearingDeg = GpsSensorFusionFilter.blendBearingDeg(
                        fusionFilter.currentBearingDeg,
                        sample.bearingDeg,
                        0.35f
                    )
                }
                fusionFilter.smoothedSpeedMps = if (isMovingSubDeadband) {
                    val activeSpeed = maxOf(
                        reportedSpeed ?: 0f,
                        fusionFilter.imuVelocityMps
                    ).coerceIn(0f, GpsSensorFusionFilter.MAX_HUMAN_SPEED_MPS)
                    fusionFilter.smoothedSpeedMps * 0.70f + activeSpeed * 0.30f
                } else {
                    (fusionFilter.smoothedSpeedMps * 0.6f).let { if (it < 0.25f) 0f else it }
                }

                val imuSilent = !fusionFilter.sensorFusionActive ||
                    fusionFilter.lastMotionSampleAtMs == 0L ||
                    (sample.timestampMs - fusionFilter.lastMotionSampleAtMs) > 1200L
                val isGpsStill = (reportedSpeed ?: 0f) < GpsSensorFusionFilter.MIN_RUNNING_SPEED_MPS &&
                    fusionFilter.imuVelocityMps < GpsSensorFusionFilter.MIN_RUNNING_SPEED_MPS
                if (imuSilent && isGpsStill && gpsDtMs > 0L) {
                    fusionFilter.stationaryDurationMs += gpsDtMs
                }
            }

            return publishTelemetryLocked(
                hasFix = true,
                accuracyMeters = sample.accuracyMeters,
                verticalAccuracyMeters = sample.verticalAccuracyMeters,
                instantSpeedMps = maxOf(fusionFilter.smoothedSpeedMps, fusionFilter.imuVelocityMps),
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
            if (!LocationTrackingClient.isValidCoordinate(sample.latitude, sample.longitude)) {
                return _telemetry.value
            }
            fusionFilter.updatePassiveOrPausedMarker(sample)
            fusionFilter.evaluatePausedGpsAutoResume(sample)

            val updated = _telemetry.value.copy(
                hasFix = sample.accuracyMeters <= 50f,
                accuracyMeters = sample.accuracyMeters,
                verticalAccuracyMeters = sample.verticalAccuracyMeters ?: _telemetry.value.verticalAccuracyMeters,
                lastFixTimestampMs = sample.timestampMs,
                currentLatitude = fusionFilter.currentLat,
                currentLongitude = fusionFilter.currentLon,
                currentBearingDeg = fusionFilter.currentBearingDeg,
                shouldAutoResume = fusionFilter.shouldAutoResume
            )
            _telemetry.value = updated
            return updated
        }
    }

    /**
     * Advances stationary duration if neither motion sensors nor GPS have delivered updates recently.
     */
    fun advanceStationaryClockIfIdle(nowTimestampMs: Long): GpsRunTelemetry {
        synchronized(lock) {
            if (!isTrackingActive) return _telemetry.value
            val current = _telemetry.value
            if (!current.hasFix && !fusionFilter.sensorFusionActive) return current

            val latestSignal = maxOf(fusionFilter.lastMotionSampleAtMs, fusionFilter.lastStationaryCheckTsMs)
            if (latestSignal == 0L) {
                fusionFilter.lastStationaryCheckTsMs = nowTimestampMs
                return current
            }
            val gapMs = nowTimestampMs - latestSignal
            if (gapMs >= 900L &&
                fusionFilter.imuVelocityMps < GpsSensorFusionFilter.MIN_RUNNING_SPEED_MPS &&
                fusionFilter.smoothedSpeedMps < GpsSensorFusionFilter.MIN_RUNNING_SPEED_MPS
            ) {
                val delta = gapMs.coerceAtMost(6_000L)
                fusionFilter.stationaryDurationMs += delta
                fusionFilter.lastStationaryCheckTsMs = nowTimestampMs
                val updated = current.copy(stationaryDurationMs = fusionFilter.stationaryDurationMs)
                _telemetry.value = updated
                return updated
            }
            return current
        }
    }

    private fun publishTelemetryLocked(
        hasFix: Boolean,
        accuracyMeters: Float?,
        instantSpeedMps: Float,
        elapsedRunMs: Long,
        timestampMs: Long,
        verticalAccuracyMeters: Float? = _telemetry.value.verticalAccuracyMeters
    ): GpsRunTelemetry {
        val exactDistanceCm = distanceCalculator.exactDistanceCm()
        val exactMeters = distanceCalculator.exactMeters()
        val topSpeedKmh = distanceCalculator.updateTopSpeedIfHigher(instantSpeedMps)
        val totalDistanceMeters = distanceCalculator.fusedHighWaterMeters
        val currentPaceSec = GpsDistancePaceCalculator.computeCurrentPaceSecPerKm(instantSpeedMps)
        val avgPaceSec = GpsDistancePaceCalculator.computeAveragePaceSecPerKm(
            distanceMeters = totalDistanceMeters,
            elapsedRunMs = elapsedRunMs
        )
        val calories = GpsDistancePaceCalculator.computeCaloriesKcal(totalDistanceMeters)
        val filteredUncertainty = kalmanFilter.currentUncertaintyMeters().takeIf { kalmanFilter.isReady() }

        val updated = GpsRunTelemetry(
            hasPermission = _telemetry.value.hasPermission,
            hasFix = hasFix,
            accuracyMeters = accuracyMeters,
            exactMeters = exactMeters,
            exactDistanceCm = exactDistanceCm,
            rawDistanceMeters = totalDistanceMeters,
            currentSpeedMps = instantSpeedMps,
            topSpeedKmh = topSpeedKmh,
            currentPaceSecPerKm = currentPaceSec,
            avgPaceSecPerKm = avgPaceSec,
            elevationGainMeters = distanceCalculator.elevationGainMeters.toInt().coerceAtLeast(0),
            caloriesKcal = calories,
            cadenceSpm = fusionFilter.cadenceSpm,
            stepsCount = fusionFilter.stepsCount,
            sensorFusionActive = fusionFilter.sensorFusionActive,
            stationaryDurationMs = fusionFilter.stationaryDurationMs,
            shouldAutoResume = fusionFilter.shouldAutoResume,
            routePoints = distanceCalculator.routePointsSnapshot(),
            splits = distanceCalculator.splitsSnapshot(),
            lastFixTimestampMs = timestampMs,
            currentLatitude = fusionFilter.currentLat,
            currentLongitude = fusionFilter.currentLon,
            currentBearingDeg = fusionFilter.currentBearingDeg,
            verticalAccuracyMeters = verticalAccuracyMeters,
            satellitesUsed = latestGnss.satellitesUsed,
            satellitesVisible = latestGnss.satellitesVisible,
            meanCn0DbHz = latestGnss.meanCn0DbHz,
            hasDualFrequencyL5 = latestGnss.hasDualFrequencyL5,
            hasCarrierPhaseAdr = latestGnss.hasCarrierPhaseAdr,
            constellationCount = latestGnss.constellationCount,
            rawMeasurementsSupported = latestGnss.rawMeasurementsSupported,
            rejectedMultipathSpikes = kalmanFilter.rejectedOutliersCount,
            filteredUncertaintyMeters = filteredUncertainty,
            gnssCorrectionMode = latestGnss.buildCorrectionMode()
        )
        _telemetry.value = updated
        return updated
    }

    companion object {
        fun haversineMeters(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Double = GpsDistancePaceCalculator.haversineMeters(lat1, lon1, lat2, lon2)

        fun computeBearingDegrees(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Float = GpsDistancePaceCalculator.computeBearingDegrees(lat1, lon1, lat2, lon2)

        fun encodeRoutePoints(points: List<RoutePoint>): String? =
            GpsDistancePaceCalculator.encodeRoutePoints(points)

        fun decodeRoutePoints(raw: String?): List<RoutePoint> =
            GpsDistancePaceCalculator.decodeRoutePoints(raw)
    }
}
