package com.virgees.deltarun

import com.virgees.deltarun.domain.model.RoutePoint
import com.virgees.deltarun.engine.RouteReplayInterpolator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteReplayInterpolatorTest {

    private val straightTrail = listOf(
        RoutePoint(latitude = 28.6139, longitude = 77.2090, altitudeMeters = 210.0, cumulativeMeters = 0.0),
        RoutePoint(latitude = 28.6149, longitude = 77.2090, altitudeMeters = 215.0, cumulativeMeters = 111.0),
        RoutePoint(latitude = 28.6159, longitude = 77.2090, altitudeMeters = 220.0, cumulativeMeters = 222.0)
    )

    @Test
    fun sampleFrame_emptyPointsReturnsNull() {
        val cum = RouteReplayInterpolator.computeCumulativeDistances(emptyList())
        assertNull(RouteReplayInterpolator.sampleFrame(emptyList(), cum, 60_000L, 0.5f))
    }

    @Test
    fun sampleFrame_startMidpointAndFinishInterpolateAccurately() {
        val cum = RouteReplayInterpolator.computeCumulativeDistances(straightTrail)
        assertEquals(222.0, cum.last(), 0.001)

        val start = RouteReplayInterpolator.sampleFrame(straightTrail, cum, 60_000L, 0f)
        assertNotNull(start)
        assertEquals(28.6139, start!!.currentPoint.latitude, 1e-6)
        assertEquals(0L, start.estimatedElapsedMs)
        assertEquals(2, start.visiblePoints.size)

        val mid = RouteReplayInterpolator.sampleFrame(straightTrail, cum, 60_000L, 0.5f)
        assertNotNull(mid)
        assertEquals(28.6149, mid!!.currentPoint.latitude, 1e-5)
        assertEquals(215.0, mid.currentPoint.altitudeMeters, 0.1)
        assertEquals(111.0, mid.distanceMeters, 0.5)
        assertEquals(30_000L, mid.estimatedElapsedMs)
        // Bearing due north should be ~0 degrees
        assertTrue(mid.bearingDeg < 2f || mid.bearingDeg > 358f)

        val end = RouteReplayInterpolator.sampleFrame(straightTrail, cum, 60_000L, 1f)
        assertNotNull(end)
        assertEquals(28.6159, end!!.currentPoint.latitude, 1e-6)
        assertEquals(222.0, end.distanceMeters, 0.5)
        assertEquals(60_000L, end.estimatedElapsedMs)
        assertEquals(3, end.visiblePoints.size)
    }

    @Test
    fun computeCumulativeDistances_fallsBackToHaversineWhenCumulativeUnset() {
        val points = listOf(
            RoutePoint(latitude = 28.6139, longitude = 77.2090),
            RoutePoint(latitude = 28.6149, longitude = 77.2090)
        )
        val cum = RouteReplayInterpolator.computeCumulativeDistances(points)
        assertEquals(0.0, cum[0], 0.001)
        assertTrue(cum[1] in 100.0..120.0)
    }
}
