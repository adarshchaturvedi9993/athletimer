package com.luckydev.athletimer.engine

import android.os.SystemClock
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchStatus

fun interface MonotonicClock {
    fun elapsedNanos(): Long
    fun elapsedMillis(): Long = elapsedNanos() / 1_000_000L
}

object SystemMonotonicClock : MonotonicClock {
    override fun elapsedNanos(): Long = SystemClock.elapsedRealtimeNanos()
}

data class StopwatchSnapshot(
    val status: StopwatchStatus = StopwatchStatus.READY,
    val distance: SprintDistance = SprintDistance.D100M,
    val elapsedMs: Long = 0L
)

class StopwatchEngine(
    private val clock: MonotonicClock = SystemMonotonicClock,
    initialDistance: SprintDistance = SprintDistance.D100M
) {
    private var status: StopwatchStatus = StopwatchStatus.READY
    private var selectedDistance: SprintDistance = initialDistance
    private var startNanos: Long = 0L
    private var accumulatedNanos: Long = 0L

    @Synchronized
    fun selectDistance(distance: SprintDistance): Boolean {
        if (status == StopwatchStatus.RUNNING || status == StopwatchStatus.PAUSED) {
            return false
        }
        selectedDistance = distance
        return true
    }

    @Synchronized
    fun start(): Boolean {
        if (status != StopwatchStatus.READY) return false
        accumulatedNanos = 0L
        startNanos = clock.elapsedNanos()
        status = StopwatchStatus.RUNNING
        return true
    }

    @Synchronized
    fun pause(): Boolean {
        if (status != StopwatchStatus.RUNNING) return false
        val now = clock.elapsedNanos()
        accumulatedNanos += (now - startNanos).coerceAtLeast(0L)
        status = StopwatchStatus.PAUSED
        return true
    }

    @Synchronized
    fun resume(): Boolean {
        if (status != StopwatchStatus.PAUSED) return false
        startNanos = clock.elapsedNanos()
        status = StopwatchStatus.RUNNING
        return true
    }

    /**
     * Stops an active (RUNNING or PAUSED) session exactly once and returns final elapsed ms,
     * or null if no session is active.
     */
    @Synchronized
    fun stop(): Long? {
        if (status != StopwatchStatus.RUNNING && status != StopwatchStatus.PAUSED) {
            return null
        }
        if (status == StopwatchStatus.RUNNING) {
            val now = clock.elapsedNanos()
            accumulatedNanos += (now - startNanos).coerceAtLeast(0L)
        }
        status = StopwatchStatus.COMPLETED
        return (accumulatedNanos / 1_000_000L).coerceAtLeast(1L)
    }

    @Synchronized
    fun reset(): Boolean {
        if (status == StopwatchStatus.READY && accumulatedNanos == 0L) return false
        status = StopwatchStatus.READY
        accumulatedNanos = 0L
        startNanos = 0L
        return true
    }

    @Synchronized
    fun restorePaused(distance: SprintDistance, elapsedMs: Long) {
        selectedDistance = distance
        accumulatedNanos = elapsedMs.coerceAtLeast(0L) * 1_000_000L
        startNanos = 0L
        status = StopwatchStatus.PAUSED
    }

    @Synchronized
    fun currentElapsedMs(): Long {
        val totalNanos = when (status) {
            StopwatchStatus.RUNNING -> {
                val now = clock.elapsedNanos()
                accumulatedNanos + (now - startNanos).coerceAtLeast(0L)
            }
            StopwatchStatus.PAUSED, StopwatchStatus.COMPLETED -> accumulatedNanos
            StopwatchStatus.READY -> 0L
        }
        return totalNanos / 1_000_000L
    }

    @Synchronized
    fun snapshot(): StopwatchSnapshot {
        return StopwatchSnapshot(
            status = status,
            distance = selectedDistance,
            elapsedMs = currentElapsedMs()
        )
    }
}
