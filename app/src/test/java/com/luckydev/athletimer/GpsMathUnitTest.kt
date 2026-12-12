package com.luckydev.athletimer

import com.luckydev.athletimer.location.GpsDistancePaceCalculator
import com.luckydev.athletimer.location.GpsSensorFusionFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for the math extracted out of GpsRunTracker into
 * [GpsDistancePaceCalculator] and [GpsSensorFusionFilter].
 */
class GpsMathUnitTest {

    @Test
    fun `haversine distance and bearing match known runner coordinates`() {
        val baseLat = 28.6139
        val baseLon = 77.2090

        // Identical coordinate has zero distance
        assertEquals(0.0, GpsDistancePaceCalculator.haversineMeters(baseLat, baseLon, baseLat, baseLon), 0.0001)

        // Sub-meter jitter used in GpsRunTrackerTest (+0.0000025 deg lat -> ~0.28 m)
        val jitterDist = GpsDistancePaceCalculator.haversineMeters(baseLat, baseLon, baseLat + 0.0000025, baseLon)
        assertTrue("Expected sub-meter jitter ~0.28m, got $jitterDist", jitterDist in 0.2..0.4)

        // Straight 0.005 deg north run used in GpsRunTrackerTest (~556 m, bearing ~0 deg)
        val runDist = GpsDistancePaceCalculator.haversineMeters(baseLat, baseLon, baseLat + 0.005, baseLon)
        assertTrue("Expected ~556m distance, got $runDist", runDist in 550.0..562.0)

        val northBearing = GpsDistancePaceCalculator.computeBearingDegrees(baseLat, baseLon, baseLat + 0.001, baseLon)
        assertTrue("Expected due North bearing near 0/360, got $northBearing", northBearing < 1f || northBearing > 359f)

        val eastBearing = GpsDistancePaceCalculator.computeBearingDegrees(baseLat, baseLon, baseLat, baseLon + 0.001)
        assertEquals(90f, eastBearing, 1f)
    }

    @Test
    fun `pace calories and split calculations handle thresholds and clamping`() {
        // Below MIN_RUNNING_SPEED_MPS (0.60 m/s) returns 0 pace
        assertEquals(0, GpsDistancePaceCalculator.computeCurrentPaceSecPerKm(0.2f))
        assertEquals(0, GpsDistancePaceCalculator.computeCurrentPaceSecPerKm(0.59f))

        // Running speed 4.0 m/s = 250 sec/km (4:10 /km)
        assertEquals(250, GpsDistancePaceCalculator.computeCurrentPaceSecPerKm(4.0f))

        // Clamp upper bound (2400 sec/km) and lower bound (60 sec/km)
        assertEquals(1667, GpsDistancePaceCalculator.computeCurrentPaceSecPerKm(0.60f))
        assertEquals(60, GpsDistancePaceCalculator.computeCurrentPaceSecPerKm(25.0f))

        // Average pace requires >= 10m and >= 1000ms
        assertEquals(0, GpsDistancePaceCalculator.computeAveragePaceSecPerKm(9.5, 5_000L))
        assertEquals(0, GpsDistancePaceCalculator.computeAveragePaceSecPerKm(50.0, 500L))

        // 556m in 120s (straight run test scenario) -> ~216 sec/km
        val avgPace = GpsDistancePaceCalculator.computeAveragePaceSecPerKm(556.0, 120_000L)
        assertEquals(216, avgPace)

        // Calories (~65 kcal per km) and 500m split capture
        assertEquals(65, GpsDistancePaceCalculator.computeCaloriesKcal(1000.0))
        val calc = GpsDistancePaceCalculator()
        calc.addAcceptedGpsStep(510.0)
        calc.captureSplits(elapsedRunMs = 110_000L)
        assertEquals(1, calc.splitsSnapshot().size)
        assertEquals(500, calc.splitsSnapshot().first().distanceMeters)
        assertEquals(220, calc.splitsSnapshot().first().paceSecPerKm)
    }

    @Test
    fun `accuracy gate teleport spike rejection and deadband reject bad gps points`() {
        // Poor accuracy fixes > 25m (e.g. 32m from GpsRunTrackerTest) are rejected
        assertTrue(GpsSensorFusionFilter.isAcceptableAccuracy(4f))
        assertTrue(GpsSensorFusionFilter.isAcceptableAccuracy(25f))
        assertFalse(GpsSensorFusionFilter.isAcceptableAccuracy(32f))
        assertFalse(GpsSensorFusionFilter.isAcceptableAccuracy(-1f))

        // 10 km teleport jump in 1 second is rejected (> 13.5 m/s and > 10m)
        val spikeMeters = GpsDistancePaceCalculator.haversineMeters(28.6139, 77.2090, 28.7039, 77.2090)
        assertTrue(GpsSensorFusionFilter.isTeleportSpike(spikeMeters, 1.0))

        // Normal 4.5 m/s sprint step (~22.24m over 5s) is accepted
        assertFalse(GpsSensorFusionFilter.isTeleportSpike(22.24, 5.0))
        // Small <= 10m jitter over short dt is not treated as a teleport spike
        assertFalse(GpsSensorFusionFilter.isTeleportSpike(8.0, 0.2))

        // Deadband filters sub-meter jitter (~0.28m) while allowing real running displacement
        val idleDeadband = GpsSensorFusionFilter.computeMovementDeadband(
            prevAccuracyMeters = 5f,
            currAccuracyMeters = 10f,
            reportedSpeedMps = 0.2f
        )
        assertEquals(2.25, idleDeadband, 0.01)

        val dopplerDeadband = GpsSensorFusionFilter.computeMovementDeadband(
            prevAccuracyMeters = 5f,
            currAccuracyMeters = 6f,
            reportedSpeedMps = 2.8f
        )
        assertEquals(1.0, dopplerDeadband, 0.01)

        // Coordinate EMA filter trusts crisp accuracy more heavily than noisy accuracy
        val (crispLat, _) = GpsSensorFusionFilter.filterCoordinates(28.6139, 77.2090, 28.6149, 77.2090, 4f)
        val (noisyLat, _) = GpsSensorFusionFilter.filterCoordinates(28.6139, 77.2090, 28.6149, 77.2090, 24f)
        assertTrue("Expected crisp accuracy fix to pull closer than noisy fix", crispLat > noisyLat)
    }
}
