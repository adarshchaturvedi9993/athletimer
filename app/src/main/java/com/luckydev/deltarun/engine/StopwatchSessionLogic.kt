package com.luckydev.deltarun.engine

import com.luckydev.deltarun.data.local.InterruptedSessionSnapshot
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.TargetPaceStatus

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

    fun normalizeCustomTarget(targetMeters: Int, targetTimeSeconds: Int): Pair<Int, Int> {
        val clampedTime = clampCustomTargetTimeSeconds(targetTimeSeconds)
        val clampedMeters = if (clampedTime > 0) {
            targetMeters.coerceIn(0, 100_000)
        } else {
            targetMeters.coerceIn(1, 100_000)
        }
        return clampedMeters to clampedTime
    }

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
        telemetry: GpsRunTelemetry,
        elapsedRunMs: Long = ui.elapsedMs
    ): Boolean {
        if (distance != SprintDistance.CUSTOM || ui.targetReached) return false
        val targetCm = ui.customTargetMeters.toLong() * 100L
        if (targetCm > 0L) {
            return ui.customGpsEnabled && telemetry.exactDistanceCm >= targetCm
        }
        val targetTimeMs = ui.customTargetTimeSeconds.toLong() * 1000L
        return targetTimeMs > 0L && elapsedRunMs >= targetTimeMs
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
        allSessions: List<StopwatchSession>,
        targetTimeSecondsToSave: Int = 0
    ): Boolean = when {
        distance == SprintDistance.LONG_RUN -> {
            finalCm > 0L && (previousBest == null || finalCm > previousBest.effectiveDistanceCm)
        }
        distance == SprintDistance.CUSTOM -> {
            when {
                targetMetersToSave > 0 -> {
                    val matchingRuns = allSessions.filter {
                        it.distance == SprintDistance.CUSTOM && it.targetMeters == targetMetersToSave
                    }
                    if (useGps) {
                        val targetCm = targetMetersToSave * 100L
                        val qualifiedRuns = matchingRuns.filter { it.effectiveDistanceCm >= targetCm }
                        finalCm >= targetCm &&
                            (qualifiedRuns.isEmpty() || finalMs < qualifiedRuns.minOf { it.elapsedTimeMs })
                    } else {
                        val timedCompleted = if (targetTimeSecondsToSave > 0) {
                            matchingRuns.filter { it.elapsedTimeMs >= targetTimeSecondsToSave.toLong() * 1000L }
                        } else {
                            matchingRuns
                        }
                        val targetMs = targetTimeSecondsToSave.toLong() * 1000L
                        if (targetMs > 0L && finalMs < targetMs && timedCompleted.isNotEmpty()) {
                            false
                        } else {
                            val pool = if (matchingRuns.any { it.effectiveDistanceCm > 0L }) {
                                matchingRuns.filter { it.effectiveDistanceCm == 0L }
                            } else {
                                matchingRuns
                            }
                            pool.isEmpty() || finalMs < pool.minOf { it.elapsedTimeMs }
                        }
                    }
                }
                targetTimeSecondsToSave > 0 -> {
                    val targetTimeMs = targetTimeSecondsToSave.toLong() * 1000L
                    if (finalMs < targetTimeMs) {
                        false
                    } else {
                        val matchingCompleted = allSessions.filter {
                            it.distance == SprintDistance.CUSTOM &&
                                it.targetMeters == 0 &&
                                it.targetTimeSeconds == targetTimeSecondsToSave &&
                                it.elapsedTimeMs >= targetTimeMs
                        }
                        if (useGps) {
                            val gpsRuns = matchingCompleted.filter { it.effectiveDistanceCm > 0L }
                            finalCm > 0L && (gpsRuns.isEmpty() || finalCm > gpsRuns.maxOf { it.effectiveDistanceCm })
                        } else {
                            matchingCompleted.isEmpty()
                        }
                    }
                }
                else -> false
            }
        }
        else -> previousBest == null || finalMs < previousBest.elapsedTimeMs
    }

    fun findCustomPersonalBestIds(sessions: List<StopwatchSession>): Set<Long> {
        val customRuns = sessions.filter { it.distance == SprintDistance.CUSTOM }
        if (customRuns.isEmpty()) return emptySet()
        val bestIds = HashSet<Long>()

        customRuns
            .filter { it.targetMeters > 0 }
            .groupBy { it.targetMeters }
            .forEach { (targetMeters, runs) ->
                val targetCm = targetMeters.toLong() * 100L
                val gpsQualified = runs.filter { it.effectiveDistanceCm >= targetCm }
                val winner = if (gpsQualified.isNotEmpty()) {
                    gpsQualified.minWithOrNull(
                        compareBy<StopwatchSession> { it.elapsedTimeMs }
                            .thenBy { it.sessionTimestamp }
                            .thenBy { it.id }
                    )
                } else {
                    runs.filter { it.effectiveDistanceCm == 0L }.minWithOrNull(
                        compareBy<StopwatchSession> { it.elapsedTimeMs }
                            .thenBy { it.sessionTimestamp }
                            .thenBy { it.id }
                    )
                }
                if (winner != null) bestIds.add(winner.id)
            }

        customRuns
            .filter { it.targetMeters <= 0 && it.targetTimeSeconds > 0 }
            .groupBy { it.targetTimeSeconds }
            .forEach { (targetSec, runs) ->
                val completed = runs.filter { it.elapsedTimeMs >= targetSec.toLong() * 1000L }
                val gpsCompleted = completed.filter { it.effectiveDistanceCm > 0L }
                val winner = if (gpsCompleted.isNotEmpty()) {
                    gpsCompleted.maxWithOrNull(
                        compareBy<StopwatchSession> { it.effectiveDistanceCm }
                            .thenByDescending { it.elapsedTimeMs }
                    )
                } else {
                    completed.minWithOrNull(
                        compareBy<StopwatchSession> { it.sessionTimestamp }
                            .thenBy { it.id }
                    )
                }
                if (winner != null) bestIds.add(winner.id)
            }

        return bestIds
    }

    fun buildCompletedSession(
        id: Long,
        distance: SprintDistance,
        elapsedTimeMs: Long,
        timestampMs: Long,
        targetMeters: Int,
        gps: GpsRunTelemetry?,
        targetTimeSeconds: Int = 0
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
        targetTimeSeconds = targetTimeSeconds,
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
