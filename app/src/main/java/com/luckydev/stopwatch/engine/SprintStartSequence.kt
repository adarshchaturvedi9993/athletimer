package com.luckydev.stopwatch.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class StartSequencePhase {
    NONE,
    MARKS,
    SET,
    GO
}

fun interface RandomDelaySource {
    fun nextSetDelayMs(): Long
}

class DefaultRandomDelaySource(
    private val random: Random = Random.Default
) : RandomDelaySource {
    override fun nextSetDelayMs(): Long = random.nextLong(MIN_SET_DELAY_MS, MAX_SET_DELAY_MS + 1L)

    companion object {
        const val MIN_SET_DELAY_MS = 1_500L
        const val MAX_SET_DELAY_MS = 3_000L
    }
}

/**
 * Orchestrates the track start cadence ("On your marks" -> pause -> "Set" -> random delay -> "Go")
 * using plain Kotlin + Coroutines so phase order, delays, and cancellation are deterministic in tests.
 */
class SprintStartSequenceController(
    private val delaySource: RandomDelaySource = DefaultRandomDelaySource()
) {
    private var sequenceJob: Job? = null
    private var goVisualJob: Job? = null

    val isCountingDown: Boolean
        get() = sequenceJob?.isActive == true

    fun start(
        scope: CoroutineScope,
        marksPauseSec: Int,
        onPrepareAudio: () -> Unit,
        onPhaseEntered: (StartSequencePhase) -> Unit,
        onGoSignal: () -> Unit,
        onGoVisualFinished: () -> Unit
    ): Boolean {
        if (sequenceJob?.isActive == true) return false
        goVisualJob?.cancel()
        goVisualJob = null

        val clampedPauseMs = clampMarksPauseSec(marksPauseSec) * 1_000L
        onPrepareAudio()

        sequenceJob = scope.launch {
            onPhaseEntered(StartSequencePhase.MARKS)
            delay(clampedPauseMs)

            onPhaseEntered(StartSequencePhase.SET)
            val setDelayMs = delaySource.nextSetDelayMs().coerceIn(
                DefaultRandomDelaySource.MIN_SET_DELAY_MS,
                DefaultRandomDelaySource.MAX_SET_DELAY_MS
            )
            delay(setDelayMs)

            sequenceJob = null
            onGoSignal()
            onPhaseEntered(StartSequencePhase.GO)
            goVisualJob = scope.launch {
                delay(GO_DISPLAY_DURATION_MS)
                goVisualJob = null
                onGoVisualFinished()
            }
        }
        return true
    }

    fun cancel(): Boolean {
        val wasCountingDown = sequenceJob?.isActive == true
        sequenceJob?.cancel()
        sequenceJob = null
        goVisualJob?.cancel()
        goVisualJob = null
        return wasCountingDown
    }

    companion object {
        const val DEFAULT_MARKS_PAUSE_SEC = 4
        const val MIN_MARKS_PAUSE_SEC = 1
        const val MAX_MARKS_PAUSE_SEC = 15
        const val GO_DISPLAY_DURATION_MS = 750L

        fun clampMarksPauseSec(seconds: Int): Int =
            seconds.coerceIn(MIN_MARKS_PAUSE_SEC, MAX_MARKS_PAUSE_SEC)
    }
}
