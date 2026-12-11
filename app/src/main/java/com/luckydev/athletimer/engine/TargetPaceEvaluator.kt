package com.luckydev.athletimer.engine

import com.luckydev.athletimer.ui.HapticPattern
import com.luckydev.athletimer.ui.TargetPaceStatus
import kotlin.math.roundToInt

data class PaceEvaluationResult(
    val status: TargetPaceStatus,
    val deltaSecPerKm: Int,
    val targetPaceSecPerKm: Int,
    val hapticToEmit: HapticPattern?,
    val voiceCue: String?,
    val updatedOnPaceAlertAtMs: Long,
    val updatedSlowerAlertAtMs: Long
)

/**
 * Evaluates live running pace against a Custom Distance + Target Time goal and emits
 * unmistakable, distinct haptic alerts:
 * - [HapticPattern.PACE_ON_TARGET]: 2 crisp quick taps when running well-timed (ON_PACE or AHEAD).
 * - [HapticPattern.PACE_SLOWER_ALERT]: 3 heavy long buzzes when running slower than target pace.
 */
object TargetPaceEvaluator {

    const val MIN_ELAPSED_MS = 4_000L
    const val MIN_DISTANCE_METERS = 10
    const val PACE_TOLERANCE_SEC_PER_KM = 6
    const val WELL_TIMED_REPEAT_MS = 15_000L
    const val SLOWER_REPEAT_MS = 8_000L

    fun evaluate(
        targetMeters: Int,
        targetTimeSeconds: Int,
        elapsedRunMs: Long,
        exactMeters: Int,
        currentPaceSecPerKm: Int,
        avgPaceSecPerKm: Int,
        previousStatus: TargetPaceStatus,
        lastOnPaceAlertAtMs: Long,
        lastSlowerAlertAtMs: Long,
        nowRealtimeMs: Long
    ): PaceEvaluationResult? {
        if (targetMeters <= 0 || targetTimeSeconds <= 0) return null
        if (elapsedRunMs < MIN_ELAPSED_MS || exactMeters < MIN_DISTANCE_METERS) return null

        val computedPaceFallback = if (exactMeters > 0 && elapsedRunMs > 0L) {
            ((elapsedRunMs / 1000.0) * 1000.0 / exactMeters)
                .roundToInt()
                .coerceIn(60, 3599)
        } else {
            0
        }
        val activePaceSecPerKm = currentPaceSecPerKm.takeIf { it > 0 }
            ?: avgPaceSecPerKm.takeIf { it > 0 }
            ?: computedPaceFallback
        if (activePaceSecPerKm <= 0) return null

        val targetPace = ((targetTimeSeconds * 1000.0) / targetMeters)
            .roundToInt()
            .coerceIn(60, 3599)
        val delta = activePaceSecPerKm - targetPace
        val newStatus = when {
            delta < -PACE_TOLERANCE_SEC_PER_KM -> TargetPaceStatus.AHEAD
            delta in -PACE_TOLERANCE_SEC_PER_KM..PACE_TOLERANCE_SEC_PER_KM -> TargetPaceStatus.ON_PACE
            else -> TargetPaceStatus.SLOWER
        }

        var haptic: HapticPattern? = null
        var voiceCue: String? = null
        var nextOnPaceAt = lastOnPaceAlertAtMs
        var nextSlowerAt = lastSlowerAlertAtMs

        when (newStatus) {
            TargetPaceStatus.ON_PACE,
            TargetPaceStatus.AHEAD -> {
                val enteredWellTimed =
                    previousStatus != TargetPaceStatus.ON_PACE &&
                        previousStatus != TargetPaceStatus.AHEAD
                if (enteredWellTimed || (nowRealtimeMs - lastOnPaceAlertAtMs) >= WELL_TIMED_REPEAT_MS) {
                    nextOnPaceAt = nowRealtimeMs
                    haptic = HapticPattern.PACE_ON_TARGET
                    if (enteredWellTimed) {
                        voiceCue = if (newStatus == TargetPaceStatus.AHEAD) {
                            "Well timed, ahead of target pace"
                        } else {
                            "Well timed, on target pace"
                        }
                    }
                }
            }

            TargetPaceStatus.SLOWER -> {
                val enteredSlower = previousStatus != TargetPaceStatus.SLOWER
                if (enteredSlower || (nowRealtimeMs - lastSlowerAlertAtMs) >= SLOWER_REPEAT_MS) {
                    nextSlowerAt = nowRealtimeMs
                    haptic = HapticPattern.PACE_SLOWER_ALERT
                    voiceCue = "Slower than target pace, speed up"
                }
            }

            TargetPaceStatus.NONE -> Unit
        }

        return PaceEvaluationResult(
            status = newStatus,
            deltaSecPerKm = delta,
            targetPaceSecPerKm = targetPace,
            hapticToEmit = haptic,
            voiceCue = voiceCue,
            updatedOnPaceAlertAtMs = nextOnPaceAt,
            updatedSlowerAlertAtMs = nextSlowerAt
        )
    }
}
