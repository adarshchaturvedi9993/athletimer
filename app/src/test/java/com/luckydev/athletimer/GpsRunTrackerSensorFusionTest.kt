package com.luckydev.athletimer

import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.location.GpsSample
import com.luckydev.athletimer.ui.StopwatchUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GpsRunTrackerSensorFusionTest {

    @Test
    fun `gps run tracker syncs compass heading smooths visual steps and hands off to gps bearing`() {
        val tracker = GpsRunTracker()

        tracker.onCompassHeading(90f, timestampMs = 1_000L)
        assertEquals(90f, tracker.snapshot().currentBearingDeg, 0.1f)
        tracker.onCompassHeading(358f, timestampMs = 1_100L)
        val turned = tracker.snapshot().currentBearingDeg
        assertTrue("Expected turn toward North from 90->358, got $turned", turned < 70f || turned > 350f)

        tracker.startNewSession()
        tracker.onCompassHeading(90f, timestampMs = 2_000L)
        tracker.onCompassHeading(90f, timestampMs = 2_100L)
        val anchorLat = 28.6139
        val anchorLon = 77.2090
        tracker.onActiveSample(
            GpsSample(
                latitude = anchorLat,
                longitude = anchorLon,
                altitudeMeters = 200.0,
                accuracyMeters = 5f,
                speedMps = 0f,
                elapsedRealtimeNanos = 1_000_000_000L,
                timestampMs = 2_200L
            ),
            elapsedRunMs = 1_000L
        )
        tracker.onHardwareStepSample(2_300L)
        repeat(10) { idx ->
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = 3.0f,
                dtSec = 0.05,
                timestampMs = 2_320L + idx * 50L,
                elapsedRunMs = 1_120L + idx * 50L
            )
        }
        val afterMotion = tracker.snapshot()
        val motionLon = requireNotNull(afterMotion.currentLongitude)
        val motionLat = requireNotNull(afterMotion.currentLatitude)
        assertTrue(
            "Expected runner marker to glide East smoothly during step, was $motionLon vs $anchorLon",
            motionLon > anchorLon
        )
        val visualOffsetM = GpsRunTracker.haversineMeters(
            anchorLat,
            anchorLon,
            motionLat,
            motionLon
        )
        assertTrue("Visual dead-reckoning must remain bounded <= 3.5m, got $visualOffsetM", visualOffsetM <= 3.55)

        tracker.onActiveSample(
            GpsSample(
                latitude = anchorLat - 0.00004,
                longitude = anchorLon,
                altitudeMeters = 200.0,
                accuracyMeters = 5f,
                speedMps = 3.5f,
                elapsedRealtimeNanos = 2_000_000_000L,
                timestampMs = 3_000L,
                bearingDeg = 180f
            ),
            elapsedRunMs = 2_000L
        )
        val afterFastGps = tracker.snapshot().currentBearingDeg
        assertTrue("Expected fast GPS bearing to pull toward 180 deg, got $afterFastGps", afterFastGps > 110f)

        tracker.onCompassHeading(20f, timestampMs = 3_100L)
        assertEquals(afterFastGps, tracker.snapshot().currentBearingDeg, 0.01f)
    }

    @Test
    fun `gps run tracker prevents false auto pause on low bounce jogging and auto pauses plus resumes on stop`() {
        val tracker = GpsRunTracker()
        tracker.startNewSession()

        var ts = 1_000L
        var elapsed = 1_000L
        val waveform = floatArrayOf(1.45f, 1.60f, 1.30f, 0.90f, 0.55f, 0.35f, 0.60f, 1.15f)
        repeat(100) { idx ->
            val mag = waveform[idx % waveform.size]
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = mag,
                dtSec = 0.05,
                timestampMs = ts,
                elapsedRunMs = elapsed
            )
            ts += 50L
            elapsed += 50L
        }
        val joggingTelemetry = tracker.snapshot()
        assertTrue(
            "Low-bounce jogging should keep stationaryDurationMs well below 4500ms, got ${joggingTelemetry.stationaryDurationMs}",
            joggingTelemetry.stationaryDurationMs < 2_000L
        )

        repeat(92) {
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = 0.10f,
                dtSec = 0.05,
                timestampMs = ts,
                elapsedRunMs = elapsed
            )
            ts += 50L
            elapsed += 50L
        }
        val stoppedTelemetry = tracker.snapshot()
        assertTrue(
            "Expected stationaryDurationMs >= 4500ms after full stop, got ${stoppedTelemetry.stationaryDurationMs}",
            stoppedTelemetry.stationaryDurationMs >= 4_500L
        )

        tracker.pauseSession(monitorForAutoResume = true)
        repeat(24) {
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = 1.65f,
                dtSec = 0.05,
                timestampMs = ts,
                elapsedRunMs = elapsed
            )
            ts += 50L
        }
        assertTrue(
            "Expected renewed running motion to trigger shouldAutoResume",
            tracker.snapshot().shouldAutoResume
        )
    }

    @Test
    fun `indoor custom target run stays non-GPS while GPS custom and long run activate GPS workspace`() {
        val indoorCustom = StopwatchUiState(
            selectedDistance = SprintDistance.CUSTOM,
            customGpsEnabled = false
        )
        val outdoorCustom = StopwatchUiState(
            selectedDistance = SprintDistance.CUSTOM,
            customGpsEnabled = true
        )
        val longRun = StopwatchUiState(
            selectedDistance = SprintDistance.LONG_RUN
        )
        val sprint = StopwatchUiState(
            selectedDistance = SprintDistance.D100M
        )

        assertEquals(false, indoorCustom.isGpsActiveForCurrentRun)
        assertEquals(true, outdoorCustom.isGpsActiveForCurrentRun)
        assertEquals(true, longRun.isGpsActiveForCurrentRun)
        assertEquals(false, sprint.isGpsActiveForCurrentRun)
        assertTrue(abs(1f) > 0f)
    }
}
