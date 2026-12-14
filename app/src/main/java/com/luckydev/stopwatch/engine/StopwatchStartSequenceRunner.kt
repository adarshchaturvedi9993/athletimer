package com.luckydev.stopwatch.engine

import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.StopwatchStatus
import com.luckydev.stopwatch.ui.HapticPattern
import com.luckydev.stopwatch.ui.StopwatchUiState
import com.luckydev.stopwatch.ui.VolumeBannerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

internal class StopwatchStartSequenceRunner(
    private val scope: CoroutineScope,
    private val engine: StopwatchEngine,
    private val state: MutableStateFlow<StopwatchUiState>,
    private val settings: StateFlow<AppSettings>,
    private val sideEffects: StopwatchSideEffects,
    private val randomDelaySource: RandomDelaySource,
    private val emitHaptic: (HapticPattern) -> Unit,
    private val playUiClick: () -> Unit,
    private val showVolumeBanner: (VolumeBannerType) -> Unit,
    private val onStartRunOnGo: (fromVolume: Boolean) -> Unit
) {
    private val controller = SprintStartSequenceController(randomDelaySource)
    private var perRunOverride: Boolean? = null

    val isCountingDown: Boolean
        get() = controller.isCountingDown

    fun isEffectiveFor(distance: SprintDistance, cfg: AppSettings = settings.value): Boolean =
        distance.supportsStartSequence && (perRunOverride ?: cfg.sprintStartSequenceEnabled)

    fun clearPerRunOverride() {
        perRunOverride = null
    }

    fun onSettingsUpdated(cfg: AppSettings) {
        if (cfg.sprintStartSequenceEnabled) sideEffects.prepareVoiceCoach()
        val snap = engine.snapshot()
        if (!controller.isCountingDown &&
            snap.status != StopwatchStatus.RUNNING &&
            snap.status != StopwatchStatus.PAUSED &&
            perRunOverride == null
        ) {
            state.update {
                it.copy(
                    sprintStartSequenceEnabled = cfg.sprintStartSequenceEnabled && it.selectedDistance.supportsStartSequence
                )
            }
        }
    }

    fun togglePerRunEnabled() {
        val snap = engine.snapshot()
        if (controller.isCountingDown || snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) return
        if (!snap.distance.supportsStartSequence) return
        val next = !isEffectiveFor(snap.distance)
        perRunOverride = next
        emitHaptic(HapticPattern.TAP)
        playUiClick()
        if (next) sideEffects.prepareVoiceCoach()
        state.update { it.copy(sprintStartSequenceEnabled = next) }
    }

    fun syncIfReady(enabled: Boolean) {
        perRunOverride = null
        if (enabled) sideEffects.prepareVoiceCoach()
        if (!controller.isCountingDown) {
            state.update { it.copy(sprintStartSequenceEnabled = enabled && it.selectedDistance.supportsStartSequence) }
        }
    }

    fun start(fromVolume: Boolean, marksPauseSec: Int) {
        controller.start(
            scope = scope,
            marksPauseSec = marksPauseSec,
            onPrepareAudio = { sideEffects.prepareVoiceCoach() },
            onPhaseEntered = { phase ->
                if (phase == StartSequencePhase.MARKS || phase == StartSequencePhase.SET) {
                    state.update { it.copy(startSequencePhase = phase, elapsedMs = 0L) }
                    emitHaptic(if (phase == StartSequencePhase.MARKS) HapticPattern.PAUSE_SINGLE else HapticPattern.COUNTDOWN_TICK)
                    sideEffects.playStartSequenceCue(phase, settings.value)
                } else {
                    state.update { it.copy(startSequencePhase = phase) }
                }
            },
            onGoSignal = {
                sideEffects.playStartSequenceCue(StartSequencePhase.GO, settings.value)
                onStartRunOnGo(fromVolume)
            },
            onGoVisualFinished = {
                state.update { current ->
                    if (current.startSequencePhase == StartSequencePhase.GO) {
                        current.copy(startSequencePhase = StartSequencePhase.NONE)
                    } else {
                        current
                    }
                }
            }
        )
    }

    fun cancel(fromVolume: Boolean = false): Boolean {
        val wasCountingDown = controller.cancel()
        val wasShowingGo = state.value.startSequencePhase == StartSequencePhase.GO
        if (!wasCountingDown && !wasShowingGo) return false
        if (wasCountingDown) {
            sideEffects.stopAudio()
            emitHaptic(HapticPattern.PAUSE_SINGLE)
            state.update { it.copy(startSequencePhase = StartSequencePhase.NONE) }
            if (fromVolume) showVolumeBanner(VolumeBannerType.SEQUENCE_CANCELLED)
            sideEffects.updateWidgets()
        } else {
            state.update { it.copy(startSequencePhase = StartSequencePhase.NONE) }
        }
        return wasCountingDown
    }

    fun cancelSilent() {
        controller.cancel()
        perRunOverride = null
    }
}
