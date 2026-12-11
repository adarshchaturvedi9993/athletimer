package com.luckydev.athletimer

import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.engine.MonotonicClock
import com.luckydev.athletimer.engine.StopwatchEngine
import com.luckydev.athletimer.util.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopwatchEngineTest {

    private class FakeClock(var nanos: Long = 1_000_000_000L) : MonotonicClock {
        override fun elapsedNanos(): Long = nanos
        fun advanceMs(ms: Long) {
            nanos += ms * 1_000_000L
        }
    }

    @Test
    fun `start pause resume stop accumulates exact monotonic elapsed time`() {
        val clock = FakeClock()
        val engine = StopwatchEngine(clock = clock)

        assertEquals(StopwatchStatus.READY, engine.snapshot().status)
        assertTrue(engine.start())
        assertEquals(StopwatchStatus.RUNNING, engine.snapshot().status)

        clock.advanceMs(5_240L)
        assertEquals(5_240L, engine.currentElapsedMs())

        assertTrue(engine.pause())
        assertEquals(StopwatchStatus.PAUSED, engine.snapshot().status)

        // Advancing clock while paused must NOT increase elapsed time
        clock.advanceMs(10_000L)
        assertEquals(5_240L, engine.currentElapsedMs())

        assertTrue(engine.resume())
        assertEquals(StopwatchStatus.RUNNING, engine.snapshot().status)
        clock.advanceMs(7_210L)
        assertEquals(12_450L, engine.currentElapsedMs())

        val finalMs = engine.stop()
        assertEquals(12_450L, finalMs)
        assertEquals(StopwatchStatus.COMPLETED, engine.snapshot().status)

        // Second stop must return null to prevent duplicate records
        assertNull(engine.stop())
    }

    @Test
    fun `distance cannot be changed while running or paused`() {
        val clock = FakeClock()
        val engine = StopwatchEngine(clock = clock, initialDistance = SprintDistance.D100M)

        assertTrue(engine.selectDistance(SprintDistance.D200M))
        assertEquals(SprintDistance.D200M, engine.snapshot().distance)

        assertTrue(engine.start())
        assertFalse(engine.selectDistance(SprintDistance.D400M))
        assertEquals(SprintDistance.D200M, engine.snapshot().distance)

        assertTrue(engine.pause())
        assertFalse(engine.selectDistance(SprintDistance.D100M))

        engine.stop()
        assertTrue(engine.selectDistance(SprintDistance.D400M))
        assertEquals(SprintDistance.D400M, engine.snapshot().distance)
    }

    @Test
    fun `time formatter renders MM SS CC cleanly`() {
        assertEquals("00:00.00", TimeFormatter.formatStopwatch(0L, true))
        assertEquals("00:12.45", TimeFormatter.formatStopwatch(12_459L, true))
        assertEquals("01:05.09", TimeFormatter.formatStopwatch(65_091L, true))
        assertEquals("01:05", TimeFormatter.formatStopwatch(65_091L, false))
    }
}
