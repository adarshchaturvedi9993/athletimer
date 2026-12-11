package com.luckydev.athletimer.engine

import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.location.GpsSample
import com.luckydev.athletimer.ui.HapticPattern
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.TargetPaceStatus
import com.luckydev.athletimer.ui.VolumeBannerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Routes GPS, motion, and hardware-step samples into [GpsRunTracker], evaluates target pace
 * and kilometre milestones, and triggers auto-pause / auto-resume transitions.
 */
internal class StopwatchTelemetryBridge(
    private val engine: StopwatchEngine,
    private val gpsRunTracker: GpsRunTracker,
    private val state: MutableStateFlow<StopwatchUiState>,
    private val settings: StateFlow<AppSettings>,
    private val sideEffects: StopwatchSideEffects,
    private val clock: MonotonicClock,
    private val onAutoPause: () -> Unit,
    private val onAutoResume: () -> Unit,
    private val onEmitHaptic: (HapticPattern) -> Unit,
    private val onShowBanner: (VolumeBannerType) -> Unit
) {
    private var lastWidgetMetersBroadcast = -1
    private var lastAnnouncedKm = 0
    private var lastPaceStatus = TargetPaceStatus.NONE
    private var lastOnPaceAlertAtMs = 0L
    private var lastSlowerAlertAtMs = 0L

    fun resetAllTracking() {
        lastWidgetMetersBroadcast = -1
        lastAnnouncedKm = 0
        resetPaceTracking()
    }

    fun resetPaceTracking() {
        lastPaceStatus = TargetPaceStatus.NONE
        lastOnPaceAlertAtMs = 0L
        lastSlowerAlertAtMs = 0L
    }

    fun handleHardwareStep(timestampMs: Long) {
        val snap = engine.snapshot()
        if (!StopwatchSessionLogic.isGpsEnabledFor(snap.distance, state.value.customGpsEnabled)) return
        gpsRunTracker.onHardwareStepSample(timestampMs)
        if (snap.status == StopwatchStatus.PAUSED &&
            StopwatchSessionLogic.shouldTriggerAutoResume(state.value, settings.value.autoPauseEnabled) &&
            gpsRunTracker.snapshot().shouldAutoResume
        ) {
            onAutoResume()
        }
    }

    fun handleLocationSample(sample: GpsSample) {
        val snap = engine.snapshot()
        if (!StopwatchSessionLogic.isGpsEnabledFor(snap.distance, state.value.customGpsEnabled)) return
        when {
            snap.status == StopwatchStatus.RUNNING -> {
                val elapsedRunMs = engine.currentElapsedMs()
                checkTelemetryMilestonesAndAutoPause(
                    telemetry = gpsRunTracker.onActiveSample(sample, elapsedRunMs),
                    distance = snap.distance,
                    elapsedRunMs = elapsedRunMs
                )
            }
            snap.status == StopwatchStatus.PAUSED &&
                StopwatchSessionLogic.shouldTriggerAutoResume(state.value, settings.value.autoPauseEnabled) -> {
                if (gpsRunTracker.onPausedGpsSample(sample).shouldAutoResume) {
                    onAutoResume()
                }
            }
            else -> gpsRunTracker.onPassiveSignalSample(sample)
        }
    }

    fun handleMotionSample(linearMagMps2: Float, dtSec: Double, timestampMs: Long) {
        val snap = engine.snapshot()
        if (!StopwatchSessionLogic.isGpsEnabledFor(snap.distance, state.value.customGpsEnabled)) return
        if (snap.status == StopwatchStatus.RUNNING) {
            val elapsedRunMs = engine.currentElapsedMs()
            checkTelemetryMilestonesAndAutoPause(
                telemetry = gpsRunTracker.onMotionSample(linearMagMps2, dtSec, timestampMs, elapsedRunMs),
                distance = snap.distance,
                elapsedRunMs = elapsedRunMs
            )
        } else if (snap.status == StopwatchStatus.PAUSED &&
            StopwatchSessionLogic.shouldTriggerAutoResume(state.value, settings.value.autoPauseEnabled)
        ) {
            if (gpsRunTracker.onMotionSample(linearMagMps2, dtSec, timestampMs, snap.elapsedMs).shouldAutoResume) {
                onAutoResume()
            }
        }
    }

    fun checkTelemetryMilestonesAndAutoPause(
        telemetry: GpsRunTelemetry,
        distance: SprintDistance,
        elapsedRunMs: Long
    ) {
        if (telemetry.exactMeters != lastWidgetMetersBroadcast) {
            lastWidgetMetersBroadcast = telemetry.exactMeters
            sideEffects.updateWidgets()
        }

        val currentUi = state.value
        if (StopwatchSessionLogic.isCustomTargetReached(distance, currentUi, telemetry)) {
            state.update { it.copy(targetReached = true) }
            sideEffects.playMilestoneCue(settings.value, "Target distance reached")
            onEmitHaptic(HapticPattern.SWITCH_TRIPLE)
            onShowBanner(VolumeBannerType.TARGET_REACHED)
        }

        if (distance == SprintDistance.CUSTOM && currentUi.customGpsEnabled) {
            val eval = TargetPaceEvaluator.evaluate(
                targetMeters = currentUi.customTargetMeters,
                targetTimeSeconds = currentUi.customTargetTimeSeconds,
                elapsedRunMs = elapsedRunMs,
                exactMeters = telemetry.exactMeters,
                currentPaceSecPerKm = telemetry.currentPaceSecPerKm,
                avgPaceSecPerKm = telemetry.avgPaceSecPerKm,
                previousStatus = lastPaceStatus,
                lastOnPaceAlertAtMs = lastOnPaceAlertAtMs,
                lastSlowerAlertAtMs = lastSlowerAlertAtMs,
                nowRealtimeMs = clock.elapsedMillis()
            )
            if (eval != null) {
                if (eval.status != currentUi.targetPaceStatus || eval.deltaSecPerKm != currentUi.paceDeltaSecPerKm) {
                    state.update { it.copy(targetPaceStatus = eval.status, paceDeltaSecPerKm = eval.deltaSecPerKm) }
                }
                lastOnPaceAlertAtMs = eval.updatedOnPaceAlertAtMs
                lastSlowerAlertAtMs = eval.updatedSlowerAlertAtMs
                eval.hapticToEmit?.let { onEmitHaptic(it) }
                val onTarget = when (eval.hapticToEmit) {
                    HapticPattern.PACE_ON_TARGET -> true
                    HapticPattern.PACE_SLOWER_ALERT -> false
                    else -> null
                }
                sideEffects.playPaceCues(settings.value, onTarget, eval.voiceCue)
                lastPaceStatus = eval.status
            }
        }

        StopwatchSessionLogic.findNewAnnouncedKm(distance, telemetry.exactMeters, lastAnnouncedKm)?.let { km ->
            lastAnnouncedKm = km
            sideEffects.playMilestoneCue(settings.value, "$km kilometre completed")
            onEmitHaptic(HapticPattern.SWITCH_TRIPLE)
        }

        if (StopwatchSessionLogic.shouldTriggerAutoPause(
                autoPauseEnabled = settings.value.autoPauseEnabled,
                ui = currentUi,
                elapsedRunMs = elapsedRunMs,
                telemetry = telemetry,
                hasMotionSensor = sideEffects.hasMotionSensor()
            )
        ) {
            onAutoPause()
        }
    }
}
