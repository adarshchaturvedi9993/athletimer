package com.luckydev.deltarun.ui

import com.luckydev.deltarun.data.local.InterruptedSessionSnapshot
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.domain.model.StopwatchStatus
import kotlin.math.roundToInt

enum class HistoryFilter(val label: String, val distance: SprintDistance?) {
    ALL("ALL", null),
    D100M("100M", SprintDistance.D100M),
    D200M("200M", SprintDistance.D200M),
    D400M("400M", SprintDistance.D400M),
    CUSTOM("TARGET", SprintDistance.CUSTOM),
    LONG("LONG", SprintDistance.LONG_RUN)
}

enum class VolumeBannerType {
    STARTED,
    PAUSED,
    RESUMED,
    STOPPED,
    AUTO_PAUSED,
    AUTO_RESUMED,
    TARGET_REACHED,
    SEQUENCE_CANCELLED
}

data class VolumeBannerMessage(
    val id: Long,
    val type: VolumeBannerType
)

enum class TargetPaceStatus {
    NONE,
    AHEAD,
    ON_PACE,
    SLOWER
}

data class StopwatchUiState(
    val status: StopwatchStatus = StopwatchStatus.READY,
    val selectedDistance: SprintDistance = SprintDistance.D100M,
    val elapsedMs: Long = 0L,
    val customTargetMeters: Int = 800,
    val customTargetTimeSeconds: Int = 0,
    val customGpsEnabled: Boolean = true,
    val sprintStartSequenceEnabled: Boolean = false,
    val startSequencePhase: com.luckydev.deltarun.engine.StartSequencePhase =
        com.luckydev.deltarun.engine.StartSequencePhase.NONE,
    val targetPaceStatus: TargetPaceStatus = TargetPaceStatus.NONE,
    val paceDeltaSecPerKm: Int = 0,
    val targetReached: Boolean = false,
    val autoPausedByInactivity: Boolean = false,
    val lastCompletedIsPersonalBest: Boolean = false,
    val volumeBanner: VolumeBannerMessage? = null,
    val pendingStopConfirmation: Boolean = false,
    val pendingDiscardConfirmation: Boolean = false,
    val interruptedSession: InterruptedSessionSnapshot? = null
) {
    val isGpsActiveForCurrentRun: Boolean
        get() = selectedDistance == SprintDistance.LONG_RUN ||
            (selectedDistance == SprintDistance.CUSTOM && customGpsEnabled)

    val isStartSequenceCountingDown: Boolean
        get() = startSequencePhase == com.luckydev.deltarun.engine.StartSequencePhase.MARKS ||
            startSequencePhase == com.luckydev.deltarun.engine.StartSequencePhase.SET

    val isStartSequenceActive: Boolean
        get() = startSequencePhase != com.luckydev.deltarun.engine.StartSequencePhase.NONE

    val isTimerOrSequenceActive: Boolean
        get() = status == StopwatchStatus.RUNNING ||
            status == StopwatchStatus.PAUSED ||
            isStartSequenceActive

    val targetPaceSecPerKm: Int
        get() = if (customTargetTimeSeconds > 0 && customTargetMeters > 0) {
            ((customTargetTimeSeconds * 1000.0) / customTargetMeters).roundToInt().coerceIn(60, 3599)
        } else {
            0
        }
}

enum class HapticPattern {
    TAP,
    START_DOUBLE,
    PAUSE_SINGLE,
    COUNTDOWN_TICK,
    SWITCH_TRIPLE,
    FINISH_CELEBRATE,
    PACE_ON_TARGET,
    PACE_SLOWER_ALERT
}

sealed interface UiFeedbackEvent {
    data class Haptic(val pattern: HapticPattern) : UiFeedbackEvent
    data class ShowMessage(val message: String) : UiFeedbackEvent
}

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data class Empty(val hasAnySessions: Boolean) : HistoryUiState
    data class Content(val sessions: List<StopwatchSession>) : HistoryUiState
}
