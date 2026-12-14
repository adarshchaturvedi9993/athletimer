package com.luckydev.stopwatch.engine

import com.luckydev.stopwatch.data.local.InterruptedSessionSnapshot
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.GpsRunTelemetry
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.StopwatchSession
import com.luckydev.stopwatch.domain.model.StopwatchStatus
import com.luckydev.stopwatch.ui.StopwatchUiState
import com.luckydev.stopwatch.ui.TargetPaceStatus

/**
 * Pure session state transitions, telemetry milestone checks, and personal-best rules.
 * Kept strictly free of Android framework, IO, sensor, or audio side effects.
 */
internal object StopwatchSessionLogic {
    const val AUTO_PAUSE_THRESHOLD_MS = 4500L

    fun isGpsEnabledFor(distance: SprintDistance, customGpsEnabled: Boolean): Boolean {
        return distance == SprintDistance.LONG_RUN ||
            (distance == SprintDistance.CUSTOM && customGpsEnabled)
    }

    fun clampCustomTargetMeters(targetMeters: Int): Int = targetMeters.coerceIn(1, 100_000)

    fun clampCustomTargetTimeSeconds(targetTimeSeconds: Int): Int = targetTimeSeconds.coerceIn(0, 86_400)

    fun clampHydrationMl(amountMl: Int): Int = amountMl.coerceIn(50, 5_000)

    fun nextCycleDistance(current: SprintDistance): SprintDistance {
        val entries = SprintDistance.entries
        return entries[(entries.indexOf(current) + 1) % entries.size]
    }

    fun shouldTriggerAutoResume(ui: StopwatchUiState, autoPauseEnabled: Boolean): Boolean {
        return ui.autoPausedByInactivity &&
            autoPauseEnabled &&
            !ui.pendingStopConfirmation &&
            !ui.pendingDiscardConfirmation
    }

    fun shouldTriggerAutoPause(
        autoPauseEnabled: Boolean,
        ui: StopwatchUiState,
        elapsedRunMs: Long,
        telemetry: GpsRunTelemetry,
        hasMotionSensor: Boolean
    ): Boolean {
        return autoPauseEnabled &&
            !ui.pendingStopConfirmation &&
            !ui.pendingDiscardConfirmation &&
            elapsedRunMs >= AUTO_PAUSE_THRESHOLD_MS &&
            telemetry.stationaryDurationMs >= AUTO_PAUSE_THRESHOLD_MS &&
            (telemetry.hasFix || telemetry.sensorFusionActive || hasMotionSensor)
    }

    fun isCustomTargetReached(
        distance: SprintDistance,
        ui: StopwatchUiState,
        telemetry: GpsRunTelemetry
    ): Boolean {
        val targetCm = ui.customTargetMeters.toLong() * 100L
        return distance == SprintDistance.CUSTOM &&
            !ui.targetReached &&
            targetCm > 0L &&
            telemetry.exactDistanceCm >= targetCm
    }

    fun findNewAnnouncedKm(
        distance: SprintDistance,
        exactMeters: Int,
        lastAnnouncedKm: Int
    ): Int? {
        if (distance != SprintDistance.LONG_RUN) return null
        val currentKm = exactMeters / 1000
        return if (currentKm > lastAnnouncedKm) currentKm else null
    }

    fun evaluateIsNewPersonalBest(
        distance: SprintDistance,
        useGps: Boolean,
        targetMetersToSave: Int,
        finalMs: Long,
        finalCm: Long,
        previousBest: StopwatchSession?,
        allSessions: List<StopwatchSession>
    ): Boolean = when {
        distance == SprintDistance.LONG_RUN -> {
            finalCm > 0L && (previousBest == null || finalCm > previousBest.effectiveDistanceCm)
        }
        distance == SprintDistance.CUSTOM -> {
            val matchingRuns = allSessions
                .filter { it.distance == SprintDistance.CUSTOM && it.targetMeters == targetMetersToSave }
            if (useGps && targetMetersToSave > 0) {
                val targetCm = targetMetersToSave * 100L
                val qualifiedRuns = matchingRuns.filter { it.effectiveDistanceCm >= targetCm }
                finalCm >= targetCm &&
                    (qualifiedRuns.isEmpty() || finalMs < qualifiedRuns.minOf { it.elapsedTimeMs })
            } else {
                matchingRuns.isEmpty() || finalMs < matchingRuns.minOf { it.elapsedTimeMs }
            }
        }
        else -> previousBest == null || finalMs < previousBest.elapsedTimeMs
    }

    fun buildCompletedSession(
        id: Long,
        distance: SprintDistance,
        elapsedTimeMs: Long,
        timestampMs: Long,
        targetMeters: Int,
        gps: GpsRunTelemetry?
    ): StopwatchSession = StopwatchSession(
        id = id,
        distance = distance,
        elapsedTimeMs = elapsedTimeMs,
        sessionDate = "",
        sessionTimestamp = timestampMs,
        createdAt = timestampMs,
        distanceMeters = gps?.exactMeters ?: 0,
        distanceCm = gps?.exactDistanceCm ?: 0L,
        targetMeters = targetMeters,
        avgPaceSecPerKm = gps?.avgPaceSecPerKm ?: 0,
        topSpeedKmh = gps?.topSpeedKmh ?: 0f,
        elevationGainMeters = gps?.elevationGainMeters ?: 0,
        caloriesKcal = gps?.caloriesKcal ?: 0,
        cadenceSpm = gps?.cadenceSpm ?: 0,
        stepsCount = gps?.stepsCount ?: 0,
        routePoints = gps?.routePoints ?: emptyList()
    )

    fun applyInitialLoad(
        state: StopwatchUiState,
        settings: AppSettings,
        interrupted: InterruptedSessionSnapshot?
    ): StopwatchUiState = state.copy(
        selectedDistance = settings.defaultDistance,
        customTargetMeters = settings.customTargetMeters,
        customTargetTimeSeconds = settings.customTargetTimeSeconds,
        customGpsEnabled = settings.customGpsEnabled,
        sprintStartSequenceEnabled = settings.sprintStartSequenceEnabled &&
            settings.defaultDistance.supportsStartSequence,
        startSequencePhase = StartSequencePhase.NONE,
        interruptedSession = interrupted
    )

    fun applyDistanceSelected(
        state: StopwatchUiState,
        distance: SprintDistance,
        settingsStartSequence: Boolean = false
    ): StopwatchUiState =
        state.copy(
            status = StopwatchStatus.READY,
            selectedDistance = distance,
            elapsedMs = 0L,
            sprintStartSequenceEnabled = settingsStartSequence && distance.supportsStartSequence,
            startSequencePhase = StartSequencePhase.NONE,
            targetPaceStatus = TargetPaceStatus.NONE,
            paceDeltaSecPerKm = 0,
            targetReached = false,
            autoPausedByInactivity = false,
            lastCompletedIsPersonalBest = false
        )

    fun applyCustomRunSelected(
        state: StopwatchUiState,
        targetMeters: Int,
        targetTimeSeconds: Int,
        useGps: Boolean,
        settingsStartSequence: Boolean = false
    ): StopwatchUiState = state.copy(
        status = StopwatchStatus.READY,
        selectedDistance = SprintDistance.CUSTOM,
        customTargetMeters = targetMeters,
        customTargetTimeSeconds = targetTimeSeconds,
        customGpsEnabled = useGps,
        sprintStartSequenceEnabled = settingsStartSequence,
        startSequencePhase = StartSequencePhase.NONE,
        targetPaceStatus = TargetPaceStatus.NONE,
        paceDeltaSecPerKm = 0,
        elapsedMs = 0L,
        targetReached = false,
        autoPausedByInactivity = false,
        lastCompletedIsPersonalBest = false
    )

    fun applyRunStarted(state: StopwatchUiState, distance: SprintDistance): StopwatchUiState =
        state.copy(
            status = StopwatchStatus.RUNNING,
            selectedDistance = distance,
            elapsedMs = 0L,
            targetPaceStatus = TargetPaceStatus.NONE,
            paceDeltaSecPerKm = 0,
            targetReached = false,
            autoPausedByInactivity = false,
            lastCompletedIsPersonalBest = false,
            interruptedSession = null
        )

    fun applyRunPaused(
        state: StopwatchUiState,
        elapsedMs: Long,
        autoPaused: Boolean
    ): StopwatchUiState = state.copy(
        status = StopwatchStatus.PAUSED,
        elapsedMs = elapsedMs,
        autoPausedByInactivity = autoPaused
    )

    fun applyRunResumed(state: StopwatchUiState, elapsedMs: Long): StopwatchUiState =
        state.copy(
            status = StopwatchStatus.RUNNING,
            elapsedMs = elapsedMs,
            autoPausedByInactivity = false
        )

    fun applyRunStopped(state: StopwatchUiState, finalMs: Long): StopwatchUiState =
        state.copy(
            status = StopwatchStatus.COMPLETED,
            elapsedMs = finalMs,
            autoPausedByInactivity = false,
            lastCompletedIsPersonalBest = false
        )

    fun applyReset(
        state: StopwatchUiState,
        settingsStartSequence: Boolean = false
    ): StopwatchUiState =
        state.copy(
            status = StopwatchStatus.READY,
            elapsedMs = 0L,
            sprintStartSequenceEnabled = settingsStartSequence &&
                state.selectedDistance.supportsStartSequence,
            startSequencePhase = StartSequencePhase.NONE,
            targetPaceStatus = TargetPaceStatus.NONE,
            paceDeltaSecPerKm = 0,
            targetReached = false,
            autoPausedByInactivity = false,
            lastCompletedIsPersonalBest = false
        )
}
