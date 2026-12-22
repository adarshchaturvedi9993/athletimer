package com.virgees.deltarun

import com.virgees.deltarun.location.GpsRunTracker
import com.virgees.deltarun.location.GpsSample
import com.virgees.deltarun.util.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsRunTrackerTest {

    @Test
    fun `accumulates exact metres along straight run and ignores sub-meter jitter`() {
        val tracker = GpsRunTracker()
        tracker.setPermissionState(true)
        tracker.startNewSession()

        // Start point (28.6139, 77.2090)
        val baseLat = 28.6139
        val baseLon = 77.2090
        var elapsedNanos = 1_000_000_000L

        tracker.onActiveSample(
            GpsSample(
                latitude = baseLat,
                longitude = baseLon,
                altitudeMeters = 210.0,
                accuracyMeters = 5f,
                speedMps = 3.5f,
                elapsedRealtimeNanos = elapsedNanos,
                timestampMs = 1_000L
            ),
            elapsedRunMs = 0L
        )

        // Sub-meter jitter (~0.3 m) should be filtered out
        elapsedNanos += 1_000_000_000L
        val afterJitter = tracker.onActiveSample(
            GpsSample(
                latitude = baseLat + 0.0000025,
                longitude = baseLon,
                altitudeMeters = 210.5,
                accuracyMeters = 10f,
                speedMps = 0.2f,
                elapsedRealtimeNanos = elapsedNanos,
                timestampMs = 2_000L
            ),
            elapsedRunMs = 1_000L
        )
        assertEquals(0, afterJitter.exactMeters)

        // Move ~556m north (0.005 degrees latitude) in 120 seconds (~4.63 m/s)
        var currentLat = baseLat
        var elapsedMs = 2_000L
        for (step in 1..25) {
            currentLat += 0.0002 // ~22.24m per step -> 556m total
            elapsedNanos += 5_000_000_000L
            elapsedMs += 5_000L
            tracker.onActiveSample(
                GpsSample(
                    latitude = currentLat,
                    longitude = baseLon,
                    altitudeMeters = 210.0 + step * 0.5,
                    accuracyMeters = 4f,
                    speedMps = 4.45f,
                    elapsedRealtimeNanos = elapsedNanos,
                    timestampMs = elapsedMs
                ),
                elapsedRunMs = elapsedMs
            )
        }

        val finalState = tracker.snapshot()
        assertTrue("Expected ~556m, got ${finalState.exactMeters}", finalState.exactMeters in 540..570)
        assertTrue("Expected avg pace > 0, got ${finalState.avgPaceSecPerKm}", finalState.avgPaceSecPerKm in 180..300)
        assertTrue("Expected positive elevation gain", finalState.elevationGainMeters >= 10)
        assertEquals("Expected 1 split at 500m", 1, finalState.splits.size)
        assertEquals(500, finalState.splits.first().distanceMeters)
        assertTrue("Expected multiple route points", finalState.routePoints.size > 10)
    }

    @Test
    fun `rejects impossible teleport spikes and encodes route points roundtrip`() {
        val tracker = GpsRunTracker()
        tracker.startNewSession()

        tracker.onActiveSample(
            GpsSample(28.6139, 77.2090, 200.0, 5f, 3.0f, 1_000_000_000L, 1_000L),
            elapsedRunMs = 0L
        )
        // Jump 10 km in 1 second -> should be rejected
        val afterSpike = tracker.onActiveSample(
            GpsSample(28.7039, 77.2090, 200.0, 5f, 3.0f, 2_000_000_000L, 2_000L),
            elapsedRunMs = 1_000L
        )
        assertEquals(0, afterSpike.exactMeters)

        val encoded = GpsRunTracker.encodeRoutePoints(afterSpike.routePoints)
        val decoded = GpsRunTracker.decodeRoutePoints(encoded)
        assertEquals(1, decoded.size)
        assertEquals(28.6139, decoded.first().latitude, 0.0001)
        assertEquals(77.2090, decoded.first().longitude, 0.0001)
    }

    @Test
    fun `zupt prevents resting noise from drifting centimetres and tracks stationary duration`() {
        val tracker = GpsRunTracker()
        tracker.startNewSession()

        var ts = 1_000L
        repeat(250) { idx ->
            ts += 20L
            // Resting IMU noise (0.12 m/s^2 < ZUPT threshold 0.42 m/s^2)
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = 0.12f,
                dtSec = 0.02,
                timestampMs = ts,
                elapsedRunMs = (idx + 1) * 20L
            )
        }

        val state = tracker.snapshot()
        assertEquals(0L, state.exactDistanceCm)
        assertEquals(0, state.stepsCount)
        assertTrue("Expected stationary >= 4500ms, got ${state.stationaryDurationMs}", state.stationaryDurationMs >= 4500L)
    }

    @Test
    fun `footstrike cadence and 1cm micro displacement integrate smoothly and stay monotonic across gps anchor`() {
        val tracker = GpsRunTracker()
        tracker.startNewSession()

        var ts = 1_000L
        var elapsed = 0L
        // Simulate 10 real strides spaced 360ms apart (~166 spm), sampled every 20ms
        for (tick in 0 until 180) {
            ts += 20L
            elapsed += 20L
            val inStepPeak = (tick % 18) in 0..2
            val accelMag = if (inStepPeak) 3.4f else 0.7f
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = accelMag,
                dtSec = 0.02,
                timestampMs = ts,
                elapsedRunMs = elapsed
            )
        }

        val beforeGps = tracker.snapshot()
        assertEquals(10, beforeGps.stepsCount)
        assertTrue("Expected realistic cadence 140..190 spm, got ${beforeGps.cadenceSpm}", beforeGps.cadenceSpm in 140..190)
        assertTrue("Expected positive centimetre progress, got ${beforeGps.exactDistanceCm}", beforeGps.exactDistanceCm > 100L)

        // Anchor first GPS fix then small 5m advance -> fused distance must stay monotonic
        tracker.onActiveSample(
            GpsSample(28.6139, 77.2090, 200.0, 4f, 2.5f, 1_000_000_000L, ts),
            elapsedRunMs = elapsed
        )
        val afterGps = tracker.onActiveSample(
            GpsSample(28.613945, 77.2090, 200.0, 4f, 2.5f, 3_000_000_000L, ts + 2000L),
            elapsedRunMs = elapsed + 2000L
        )
        assertTrue(
            "Expected monotonic distance >= ${beforeGps.exactDistanceCm}, got ${afterGps.exactDistanceCm}",
            afterGps.exactDistanceCm >= beforeGps.exactDistanceCm
        )

        assertEquals("1,428.47 m", TimeFormatter.formatCentimeterDistance(142847L))
        assertEquals(".47 m · 47 cm", TimeFormatter.formatRemainderCm(142847L))
    }

    @Test
    fun `rejects poor accuracy gps samples over 25m and caps pre-gps imu lead`() {
        val tracker = GpsRunTracker()
        tracker.setPermissionState(true)
        tracker.startNewSession()

        // Poor accuracy fix (32m > 25m threshold) should be rejected
        val poorFix = tracker.onActiveSample(
            GpsSample(28.6139, 77.2090, 210.0, 32f, 3.0f, 1_000_000_000L, 1_000L),
            elapsedRunMs = 1_000L
        )
        assertEquals(0, poorFix.routePoints.size)

        // Simulate prolonged motion without GPS anchor -> capped below 2.2m (220cm)
        var ts = 1_000L
        var elapsed = 0L
        for (tick in 0 until 600) {
            ts += 20L
            elapsed += 20L
            val inStepPeak = (tick % 18) in 0..2
            val accelMag = if (inStepPeak) 3.6f else 0.7f
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = accelMag,
                dtSec = 0.02,
                timestampMs = ts,
                elapsedRunMs = elapsed
            )
        }
        val cappedState = tracker.snapshot()
        assertTrue(
            "Expected pre-GPS IMU lead <= 220cm, got ${cappedState.exactDistanceCm}",
            cappedState.exactDistanceCm <= 220L
        )
    }

    @Test
    fun `onMapSeedCoordinate sets coordinates without incrementing exact distance`() {
        val tracker = GpsRunTracker()
        tracker.setPermissionState(true)
        tracker.startNewSession()

        tracker.onMapSeedCoordinate(
            latitude = 28.6139,
            longitude = 77.2090
        )

        val state = tracker.snapshot()
        assertEquals(0L, state.exactDistanceCm)
        assertEquals(28.6139, state.currentLatitude ?: 0.0, 0.0001)
        assertEquals(77.2090, state.currentLongitude ?: 0.0, 0.0001)
    }

    @Test
    fun `hardware step detector increments steps and enforces refractory window`() {
        val tracker = GpsRunTracker()
        tracker.startNewSession()

        tracker.onHardwareStepSample(1_000L)
        // Within 220ms refractory window -> ignored
        tracker.onHardwareStepSample(1_100L)
        tracker.onHardwareStepSample(1_200L)
        // Beyond refractory window -> counted
        tracker.onHardwareStepSample(1_300L)
        tracker.onHardwareStepSample(1_650L)

        val state = tracker.snapshot()
        assertEquals(3, state.stepsCount)
    }

    @Test
    fun `single brief bump does not reset stationary clock while real running resets it`() {
        val tracker = GpsRunTracker()
        tracker.startNewSession()

        var ts = 1_000L
        repeat(150) { idx ->
            ts += 20L
            tracker.onMotionSample(0.15f, 0.02, ts, (idx + 1) * 20L)
        }
        val beforeBump = tracker.snapshot().stationaryDurationMs
        assertTrue("Expected >= 2500ms stationary before bump, got $beforeBump", beforeBump >= 2500L)

        // Single brief phone bump (1.0 m/s^2 for 40ms) should NOT reset stationary clock
        ts += 20L
        tracker.onMotionSample(1.0f, 0.02, ts, 3_020L)
        ts += 20L
        tracker.onMotionSample(0.95f, 0.02, ts, 3_040L)
        val afterBump = tracker.snapshot().stationaryDurationMs
        assertTrue("Single brief bump must not reset stationary clock ($afterBump vs $beforeBump)", afterBump >= beforeBump)

        // Real footstrike stride peak (>= 2.20f) immediately resets stationary clock
        ts += 20L
        tracker.onMotionSample(2.8f, 0.02, ts, 3_060L)
        assertEquals(0L, tracker.snapshot().stationaryDurationMs)
    }

    @Test
    fun `gps-only stationary fallback and idle clock accumulate auto-pause duration`() {
        val tracker = GpsRunTracker()
        tracker.setPermissionState(true)
        tracker.startNewSession()

        // First GPS fix anchors runner without IMU motion events
        tracker.onActiveSample(
            GpsSample(28.6139, 77.2090, 200.0, 4f, 0.1f, 1_000_000_000L, 1_000L),
            elapsedRunMs = 1_000L
        )
        // Two stationary GPS fixes 5 seconds later (< 0.45 m/s, ~0.2m drift)
        tracker.onActiveSample(
            GpsSample(28.613901, 77.2090, 200.0, 5f, 0.12f, 3_500_000_000L, 3_500L),
            elapsedRunMs = 3_500L
        )
        tracker.onActiveSample(
            GpsSample(28.613901, 77.209001, 200.0, 5f, 0.08f, 6_000_000_000L, 6_000L),
            elapsedRunMs = 6_000L
        )
        assertTrue(
            "Expected GPS stationary clock >= 4500ms, got ${tracker.snapshot().stationaryDurationMs}",
            tracker.snapshot().stationaryDurationMs >= 4500L
        )

        // Verify advanceStationaryClockIfIdle also works when no callbacks arrive for 5s
        val idleTracker = GpsRunTracker()
        idleTracker.startNewSession()
        idleTracker.onMotionSample(0.10f, 0.02, 1_000L, 100L)
        idleTracker.advanceStationaryClockIfIdle(6_000L)
        assertTrue(
            "Expected idle clock >= 4500ms, got ${idleTracker.snapshot().stationaryDurationMs}",
            idleTracker.snapshot().stationaryDurationMs >= 4500L
        )
    }

    @Test
    fun `auto-resume triggers on 2 real steps or sustained motion but ignores resting noise and manual pause`() {
        val tracker = GpsRunTracker()
        tracker.startNewSession()
        tracker.onHardwareStepSample(1_000L)
        assertEquals(1, tracker.snapshot().stepsCount)

        // Auto-paused by inactivity
        tracker.pauseSession(monitorForAutoResume = true)
        org.junit.Assert.assertFalse(tracker.snapshot().shouldAutoResume)

        // Resting IMU noise while auto-paused stays paused
        var ts = 2_000L
        repeat(40) {
            ts += 20L
            tracker.onMotionSample(0.18f, 0.02, ts, 1_000L)
        }
        org.junit.Assert.assertFalse(tracker.snapshot().shouldAutoResume)

        // 1 stray step is insufficient to auto-resume
        tracker.onHardwareStepSample(3_000L)
        org.junit.Assert.assertFalse(tracker.snapshot().shouldAutoResume)
        assertEquals(1, tracker.snapshot().stepsCount)

        // 2nd real step within window triggers auto-resume without inflating paused stepsCount
        tracker.onHardwareStepSample(3_420L)
        assertTrue(tracker.snapshot().shouldAutoResume)
        assertEquals(1, tracker.snapshot().stepsCount)

        // Resuming clears shouldAutoResume and allows counting active steps again
        tracker.resumeSession()
        org.junit.Assert.assertFalse(tracker.snapshot().shouldAutoResume)
        tracker.onHardwareStepSample(4_000L)
        assertEquals(2, tracker.snapshot().stepsCount)

        // Manual pause (monitorForAutoResume = false) must never auto-resume on steps or motion
        tracker.pauseSession(monitorForAutoResume = false)
        tracker.onHardwareStepSample(5_000L)
        tracker.onHardwareStepSample(5_400L)
        tracker.onMotionSample(3.2f, 0.05, 5_500L, 2_000L)
        org.junit.Assert.assertFalse(tracker.snapshot().shouldAutoResume)
    }

    @Test
    fun `auto-resume via paused gps ignores jitter and triggers on real movement`() {
        val tracker = GpsRunTracker()
        tracker.setPermissionState(true)
        tracker.startNewSession()

        // Seed anchor during active run
        tracker.onActiveSample(
            GpsSample(28.6139, 77.2090, 200.0, 4f, 3.2f, 1_000_000_000L, 1_000L),
            elapsedRunMs = 1_000L
        )
        tracker.pauseSession(monitorForAutoResume = true)

        // Poor accuracy fix or tiny jitter while paused does NOT trigger auto-resume
        tracker.onPausedGpsSample(
            GpsSample(28.613905, 77.2090, 200.0, 28f, 2.5f, 2_000_000_000L, 2_000L)
        )
        tracker.onPausedGpsSample(
            GpsSample(28.613903, 77.2090, 200.0, 5f, 0.2f, 3_000_000_000L, 3_000L)
        )
        org.junit.Assert.assertFalse(tracker.snapshot().shouldAutoResume)
        assertEquals(0, tracker.snapshot().exactMeters)

        // Sustained running GPS speed/displacement triggers auto-resume without adding paused meters
        tracker.onPausedGpsSample(
            GpsSample(28.61395, 77.2090, 200.0, 4f, 2.8f, 5_000_000_000L, 5_000L)
        )
        val afterMove = tracker.onPausedGpsSample(
            GpsSample(28.61401, 77.2090, 200.0, 4f, 3.1f, 7_000_000_000L, 7_000L)
        )
        assertTrue(afterMove.shouldAutoResume)
        assertEquals(0, afterMove.exactMeters)
    }

    @Test
    fun `finalizeSessionRoute appends terminal coordinate even when stop happens within 3m of last recorded point`() {
        val tracker = GpsRunTracker()
        tracker.setPermissionState(true)
        tracker.startNewSession()

        tracker.onActiveSample(
            GpsSample(28.61390, 77.20900, 200.0, 4f, 3.0f, 1_000_000_000L, 1_000L),
            elapsedRunMs = 1_000L
        )
        // Move ~111m north and let the coordinate filter settle at 28.61490
        var elapsedNanos = 20_000_000_000L
        var elapsedMs = 20_000L
        repeat(6) {
            elapsedNanos += 2_000_000_000L
            elapsedMs += 2_000L
            tracker.onActiveSample(
                GpsSample(28.61490, 77.20900, 202.0, 4f, 3.2f, elapsedNanos, elapsedMs),
                elapsedRunMs = elapsedMs
            )
        }
        // Final ~2.2m step where runner finishes (passes deadband, < 3m waypoint spacing)
        tracker.onActiveSample(
            GpsSample(28.614925, 77.20900, 202.0, 3f, 2.2f, elapsedNanos + 1_000_000_000L, elapsedMs + 1_000L),
            elapsedRunMs = elapsedMs + 1_000L
        )
        val countBeforeStop = tracker.snapshot().routePoints.size
        val lastTrackedLat = tracker.snapshot().currentLatitude!!

        tracker.finalizeSessionRoute()
        val finalized = tracker.snapshot()
        assertEquals(countBeforeStop + 1, finalized.routePoints.size)
        assertEquals(lastTrackedLat, finalized.routePoints.last().latitude, 0.000001)
        assertEquals(77.20900, finalized.routePoints.last().longitude, 0.000001)
    }

    @Test
    fun `rejects uncalibrated missing accuracy invalid coords stale timestamps and extreme altitude spikes`() {
        // Missing accuracy defaults to 999f (fails accuracy gate), invalid/0-0 coords rejected, backwards nanos rejected
        assertEquals(
            null,
            com.virgees.deltarun.location.LocationTrackingClient.toValidatedSampleOrNull(
                latitude = 0.0,
                longitude = 0.0,
                hasAltitude = true,
                altitudeMeters = 200.0,
                hasAccuracy = true,
                accuracyMeters = 4f,
                hasSpeed = true,
                speedMps = 3f,
                bearingDeg = null,
                elapsedRealtimeNanos = 1_000_000_000L,
                lastAcceptedElapsedNanos = 0L,
                timestampMs = 1_000L
            )
        )
        assertEquals(
            null,
            com.virgees.deltarun.location.LocationTrackingClient.toValidatedSampleOrNull(
                latitude = 28.6139,
                longitude = 77.2090,
                hasAltitude = true,
                altitudeMeters = 200.0,
                hasAccuracy = true,
                accuracyMeters = 4f,
                hasSpeed = true,
                speedMps = 3f,
                bearingDeg = null,
                elapsedRealtimeNanos = 1_000_000_000L,
                lastAcceptedElapsedNanos = 2_000_000_000L,
                timestampMs = 1_000L
            )
        )
        val noAccuracySample = com.virgees.deltarun.location.LocationTrackingClient.toValidatedSampleOrNull(
            latitude = 28.6139,
            longitude = 77.2090,
            hasAltitude = false,
            altitudeMeters = 0.0,
            hasAccuracy = false,
            accuracyMeters = 0f,
            hasSpeed = false,
            speedMps = 0f,
            bearingDeg = null,
            elapsedRealtimeNanos = 2_000_000_000L,
            lastAcceptedElapsedNanos = 1_000_000_000L,
            timestampMs = 2_000L
        )
        org.junit.Assert.assertNotNull(noAccuracySample)
        org.junit.Assert.assertFalse(
            com.virgees.deltarun.location.GpsSensorFusionFilter.isAcceptableAccuracy(noAccuracySample!!.accuracyMeters)
        )

        // Single-sample extreme vertical GPS altitude spike (+65m) does not inflate elevationGainMeters
        val tracker = GpsRunTracker()
        tracker.setPermissionState(true)
        tracker.startNewSession()
        tracker.onActiveSample(
            GpsSample(28.6139, 77.2090, 200.0, 4f, 3.2f, 1_000_000_000L, 1_000L, hasAltitude = true),
            elapsedRunMs = 1_000L
        )
        tracker.onActiveSample(
            GpsSample(28.6141, 77.2090, 265.0, 4f, 3.2f, 6_000_000_000L, 6_000L, hasAltitude = true),
            elapsedRunMs = 6_000L
        )
        assertEquals(0, tracker.snapshot().elevationGainMeters)

        // Sub-deadband tick while running with valid Doppler speed preserves pace instead of collapsing to 0
        val dopplerMove = tracker.onActiveSample(
            GpsSample(28.614102, 77.2090, 201.0, 4f, 3.5f, 6_500_000_000L, 6_500L, hasAltitude = true),
            elapsedRunMs = 6_500L
        )
        assertTrue("Expected smoothed running speed > 2.0 m/s, got ${dopplerMove.currentSpeedMps}", dopplerMove.currentSpeedMps > 2.0f)
        assertTrue("Expected valid current pace, got ${dopplerMove.currentPaceSecPerKm}", dopplerMove.currentPaceSecPerKm in 200..450)
    }

    @Test
    fun `kalman filter rejects multipath spike fuses doppler velocity and converges under zupt`() {
        val kalman = com.virgees.deltarun.location.Kalman2DPositionFilter()
        val baseLat = 28.6139
        val baseLon = 77.2090
        kalman.initialize(baseLat, baseLon, horizontalAccuracyMeters = 2.5f, elapsedNanos = 1_000_000_000L)

        // Inject a 25m urban-canyon multipath spike 1 second later with tight accuracy -> Mahalanobis gate must reject
        kalman.predict(elapsedNanos = 2_000_000_000L, isStationaryLocked = false)
        val spikeLat = baseLat + (25.0 / 111_320.0)
        val spikeResult = kalman.updatePosition(
            lat = spikeLat,
            lon = baseLon,
            horizontalAccuracyMeters = 2.0f,
            noiseMultiplier = 0.8f,
            rejectOutliers = true
        )
        org.junit.Assert.assertNull("Expected 25m multipath spike to be rejected", spikeResult)
        assertEquals(1, kalman.rejectedOutliersCount)

        // Stationary ZUPT should shrink position uncertainty steadily when repeated noisy fixes hover around origin
        var tNanos = 2_000_000_000L
        val initialSigma = kalman.currentUncertaintyMeters()
        repeat(10) { idx ->
            tNanos += 1_000_000_000L
            kalman.predict(elapsedNanos = tNanos, isStationaryLocked = true)
            kalman.applyStationaryZeroVelocityUpdate()
            val jitter = if (idx % 2 == 0) 0.00001 else -0.00001
            kalman.updatePosition(
                lat = baseLat + jitter,
                lon = baseLon - jitter,
                horizontalAccuracyMeters = 3.0f,
                noiseMultiplier = 0.9f,
                rejectOutliers = true
            )
        }
        val convergedSigma = kalman.currentUncertaintyMeters()
        assertTrue(
            "Expected ZUPT Kalman uncertainty to tighten ($convergedSigma < $initialSigma)",
            convergedSigma < initialSigma
        )

        // Doppler velocity fusion predicts runner heading north at 4.0 m/s without lag
        kalman.updateVelocityDoppler(speedMps = 4.0f, bearingDeg = 0f, speedAccuracyMps = 0.15f, bearingAccuracyDeg = 5f)
        kalman.predict(elapsedNanos = tNanos + 1_000_000_000L, isStationaryLocked = false)
        val (predLat, _) = kalman.currentLatLon()
        assertTrue("Expected Doppler prediction to advance north", predLat > baseLat + 0.00002)
    }

    @Test
    fun `gnss noise multiplier rewards dual frequency strong signal and penalizes weak sky view`() {
        val strongL5 = com.virgees.deltarun.location.GnssPrecisionMonitor.computeNoiseMultiplier(
            satellitesUsed = 20,
            meanCn0DbHz = 38f,
            hasDualFrequency = true,
            hasCarrierPhaseAdr = true,
            constellationCount = 4
        )
        val weakSingleBand = com.virgees.deltarun.location.GnssPrecisionMonitor.computeNoiseMultiplier(
            satellitesUsed = 4,
            meanCn0DbHz = 19f,
            hasDualFrequency = false,
            hasCarrierPhaseAdr = false,
            constellationCount = 1
        )
        assertTrue("Expected strong dual-band L5 multiplier < 0.7, got $strongL5", strongL5 < 0.7f)
        assertTrue("Expected weak single-band multiplier > 2.0, got $weakSingleBand", weakSingleBand > 2.0f)
    }

    @Test
    fun `tracker rejects noisy vertical accuracy elevation samples and exposes multipath count`() {
        val tracker = GpsRunTracker()
        tracker.setPermissionState(true)
        tracker.startNewSession()

        tracker.onActiveSample(
            GpsSample(28.6139, 77.2090, 200.0, 2.5f, 3.0f, 1_000_000_000L, 1_000L, verticalAccuracyMeters = 3.0f),
            elapsedRunMs = 1_000L
        )
        // High vertical inaccuracy (20m > 12m threshold) must not inflate elevation gain
        tracker.onActiveSample(
            GpsSample(28.61395, 77.2090, 210.0, 2.5f, 3.0f, 3_000_000_000L, 3_000L, verticalAccuracyMeters = 20.0f),
            elapsedRunMs = 3_000L
        )
        assertEquals(0, tracker.snapshot().elevationGainMeters)

        // Diagnostics update flows straight into telemetry
        tracker.onGnssDiagnostics(
            com.virgees.deltarun.location.GnssDiagnosticsSnapshot(
                satellitesVisible = 28,
                satellitesUsed = 19,
                meanCn0DbHz = 36.5f,
                hasDualFrequencyL5 = true,
                hasCarrierPhaseAdr = true,
                constellationCount = 4,
                rawMeasurementsSupported = true,
                measurementNoiseMultiplier = 0.55f
            )
        )
        val snap = tracker.snapshot()
        assertEquals(19, snap.satellitesUsed)
        assertTrue(snap.hasDualFrequencyL5)
        assertTrue(snap.gnssCorrectionMode.contains("L1+L5 ADR"))
    }
}

