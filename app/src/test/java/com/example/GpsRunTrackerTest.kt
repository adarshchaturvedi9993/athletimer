package com.example

import com.example.location.GpsRunTracker
import com.example.location.GpsSample
import com.example.util.TimeFormatter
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
}
