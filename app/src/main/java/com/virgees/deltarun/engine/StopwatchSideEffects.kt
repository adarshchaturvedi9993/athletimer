package com.virgees.deltarun.engine

import android.content.Context
import com.virgees.deltarun.R
import com.virgees.deltarun.audio.TickSoundPlayer
import com.virgees.deltarun.audio.VoiceCoach
import com.virgees.deltarun.data.local.InterruptedSessionSnapshot
import com.virgees.deltarun.data.local.UserPreferencesRepository
import com.virgees.deltarun.data.repository.SessionHistoryRepository
import com.virgees.deltarun.diagnostics.LocalCrashReporter
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.health.HealthConnectManager
import com.virgees.deltarun.location.BackgroundPowerHelper
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.location.GpsRunTracker
import com.virgees.deltarun.location.GpsSample
import com.virgees.deltarun.location.LocationTrackingClient
import com.virgees.deltarun.location.MotionSensorClient
import com.virgees.deltarun.location.RunTrackingService
import com.virgees.deltarun.map.OfflineMapRepository
import com.virgees.deltarun.share.SocialShareDispatcher
import com.virgees.deltarun.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hardware sensors, foreground service, audio, voice coach, persistence, Health Connect,
 * and AppWidget side effects used by [StopwatchCoordinator].
 */
internal class StopwatchSideEffects(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val gpsRunTracker: GpsRunTracker,
    private val historyRepository: SessionHistoryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val tickSoundPlayer: TickSoundPlayer,
    private val voiceCoach: VoiceCoach,
    private val offlineMapRepository: OfflineMapRepository,
    private val healthConnectManager: HealthConnectManager,
    private val clock: MonotonicClock,
    onLocationSample: (GpsSample) -> Unit,
    onMotionSample: (Float, Double, Long) -> Unit,
    onHardwareStep: (Long) -> Unit
) {
    val locationClient = LocationTrackingClient(
        context = appContext,
        onSample = onLocationSample,
        onMapSeed = { lat, lon ->
            gpsRunTracker.onMapSeedCoordinate(lat, lon)
            offlineMapRepository.updateCurrentCoordinate(lat, lon)
        },
        onGnssDiagnostics = { snapshot ->
            gpsRunTracker.onGnssDiagnostics(snapshot)
        }
    )

    val motionSensorClient = MotionSensorClient(
        context = appContext,
        onMotionSample = onMotionSample,
        onHardwareStep = { onHardwareStep(System.currentTimeMillis()) },
        onCompassHeading = { azimuthDeg -> gpsRunTracker.onCompassHeading(azimuthDeg) }
    )

    fun hasLocationPermission(): Boolean = locationClient.hasLocationPermission()

    fun hasMotionSensor(): Boolean = motionSensorClient.isAvailable()

    fun readBackgroundReadiness(): BackgroundReadinessState = BackgroundPowerHelper.readState(appContext)

    fun updateWidgets() {
        WidgetUpdater.updateAll(appContext)
    }

    fun ensureGpsUpdatesStarted(passive: Boolean = false) {
        val granted = locationClient.hasLocationPermission()
        gpsRunTracker.setPermissionState(granted)
        motionSensorClient.startCompass()
        if (granted) {
            locationClient.startUpdates(passive = passive)
        }
    }

    fun applyGpsMode(useGps: Boolean) {
        if (useGps) {
            ensureGpsUpdatesStarted(passive = true)
        } else {
            locationClient.stopUpdates()
            motionSensorClient.stopCompass()
            gpsRunTracker.reset()
        }
    }

    fun pausePassiveSensorsForBackground() {
        locationClient.stopUpdates()
        motionSensorClient.stopCompass()
        motionSensorClient.stop()
    }

    fun onRunStarted(useGps: Boolean) {
        if (useGps) {
            gpsRunTracker.startNewSession()
            val sensorStarted = motionSensorClient.start()
            gpsRunTracker.setSensorFusionActive(sensorStarted)
            ensureGpsUpdatesStarted(passive = false)
            if (locationClient.hasLocationPermission()) {
                RunTrackingService.startOrUpdate(appContext)
            }
        } else {
            motionSensorClient.stop()
            motionSensorClient.stopCompass()
        }
    }

    fun onRunPaused(gpsTracked: Boolean, monitorForAutoResume: Boolean) {
        if (monitorForAutoResume) {
            motionSensorClient.start()
        } else {
            motionSensorClient.stop()
            motionSensorClient.stopCompass()
        }
        if (gpsTracked) {
            gpsRunTracker.pauseSession(monitorForAutoResume = monitorForAutoResume)
            if (monitorForAutoResume) {
                ensureGpsUpdatesStarted(passive = true)
            } else {
                locationClient.stopUpdates()
            }
            if (locationClient.hasLocationPermission()) {
                RunTrackingService.startOrUpdate(appContext)
            }
        }
    }

    fun onRunResumed(gpsTracked: Boolean) {
        if (gpsTracked) {
            gpsRunTracker.resumeSession()
            val sensorStarted = motionSensorClient.start()
            gpsRunTracker.setSensorFusionActive(sensorStarted)
            ensureGpsUpdatesStarted(passive = false)
            if (locationClient.hasLocationPermission()) {
                RunTrackingService.startOrUpdate(appContext)
            }
        }
    }

    fun onRunStopped(useGps: Boolean): GpsRunTelemetry? {
        motionSensorClient.stop()
        return if (useGps) {
            RunTrackingService.stop(appContext)
            gpsRunTracker.finalizeSessionRoute()
            gpsRunTracker.pauseSession()
            ensureGpsUpdatesStarted(passive = true)
            gpsRunTracker.snapshot()
        } else {
            null
        }
    }

    fun onRunReset(useGps: Boolean) {
        motionSensorClient.stop()
        RunTrackingService.stop(appContext)
        gpsRunTracker.reset()
        if (useGps) {
            ensureGpsUpdatesStarted(passive = true)
        } else {
            locationClient.stopUpdates()
            motionSensorClient.stopCompass()
        }
        scope.launch {
            preferencesRepository.clearActiveSessionCheckpoint()
        }
        WidgetUpdater.updateAll(appContext)
    }

    fun stopAllSensorsForWipe() {
        motionSensorClient.stop()
        motionSensorClient.stopCompass()
        locationClient.stopUpdates()
        RunTrackingService.stop(appContext)
        stopAudio()
    }

    suspend fun wipeAllData() {
        withContext(Dispatchers.IO) {
            historyRepository.clearAllHistory()
            preferencesRepository.clearAll()
            offlineMapRepository.clearCacheAndWait()
            SocialShareDispatcher.clearSavedShareFiles(appContext)
            LocalCrashReporter.clearReports(appContext)
        }
        gpsRunTracker.reset()
        gpsRunTracker.setPermissionState(locationClient.hasLocationPermission())
        gpsRunTracker.setSensorFusionActive(motionSensorClient.isAvailable())
        WidgetUpdater.updateAll(appContext)
    }

    fun persistCheckpoint(
        distance: SprintDistance,
        accumulatedMs: Long,
        isRunning: Boolean,
        customTargetMeters: Int = 0,
        customTargetTimeSeconds: Int = 0,
        customGpsEnabled: Boolean = false,
        distanceCm: Long = 0L
    ) {
        val startedRealtimeMs = if (isRunning) clock.elapsedMillis() else 0L
        scope.launch {
            preferencesRepository.saveActiveSessionCheckpoint(
                distance = distance,
                accumulatedMs = accumulatedMs,
                startedElapsedRealtimeMs = startedRealtimeMs,
                isRunning = isRunning,
                customTargetMeters = customTargetMeters,
                customTargetTimeSeconds = customTargetTimeSeconds,
                customGpsEnabled = customGpsEnabled,
                distanceCm = distanceCm
            )
        }
    }

    fun clearCheckpointAsync() {
        scope.launch {
            preferencesRepository.clearActiveSessionCheckpoint()
        }
    }

    fun saveInterruptedSession(
        snapshot: InterruptedSessionSnapshot,
        fallbackCustomTargetMeters: Int,
        fallbackCustomTargetTimeSeconds: Int = 0
    ) {
        val hasSnapshotGoal = snapshot.customTargetMeters > 0 || snapshot.customTargetTimeSeconds > 0
        val resolvedTargetMeters = if (snapshot.distance == SprintDistance.CUSTOM) {
            if (hasSnapshotGoal) snapshot.customTargetMeters else fallbackCustomTargetMeters
        } else {
            0
        }
        val resolvedTargetTimeSec = if (snapshot.distance == SprintDistance.CUSTOM) {
            if (hasSnapshotGoal) snapshot.customTargetTimeSeconds else fallbackCustomTargetTimeSeconds
        } else {
            0
        }
        val savedCm = snapshot.distanceCm.coerceAtLeast(0L)
        val savedMeters = (savedCm / 100L).toInt()
        scope.launch {
            historyRepository.saveSession(
                distance = snapshot.distance,
                elapsedTimeMs = snapshot.elapsedMs,
                distanceMeters = savedMeters,
                distanceCm = savedCm,
                targetMeters = resolvedTargetMeters,
                targetTimeSeconds = resolvedTargetTimeSec
            )
            preferencesRepository.clearActiveSessionCheckpoint()
            WidgetUpdater.updateAll(appContext)
        }
    }

    fun restoreInterruptedCheckpoint(snapshot: InterruptedSessionSnapshot) {
        scope.launch {
            preferencesRepository.saveActiveSessionCheckpoint(
                distance = snapshot.distance,
                accumulatedMs = snapshot.elapsedMs,
                startedElapsedRealtimeMs = 0L,
                isRunning = false,
                customTargetMeters = snapshot.customTargetMeters,
                customTargetTimeSeconds = snapshot.customTargetTimeSeconds,
                customGpsEnabled = snapshot.customGpsEnabled,
                distanceCm = snapshot.distanceCm
            )
            WidgetUpdater.updateAll(appContext)
        }
    }

    suspend fun persistAndSyncCompletedRun(
        distance: SprintDistance,
        useGps: Boolean,
        targetMetersToSave: Int,
        targetTimeSecondsToSave: Int = 0,
        finalMs: Long,
        finalGps: GpsRunTelemetry?,
        notes: String? = null
    ): Boolean {
        val previousBest = historyRepository.getPersonalBest(distance).first()
        val allSessions = if (distance == SprintDistance.CUSTOM) {
            historyRepository.allSessions.first()
        } else {
            emptyList()
        }
        val finalCm = finalGps?.exactDistanceCm ?: 0L
        val isNewBest = StopwatchSessionLogic.evaluateIsNewPersonalBest(
            distance = distance,
            useGps = useGps,
            targetMetersToSave = targetMetersToSave,
            finalMs = finalMs,
            finalCm = finalCm,
            previousBest = previousBest,
            allSessions = allSessions,
            targetTimeSecondsToSave = targetTimeSecondsToSave
        )

        val nowTs = System.currentTimeMillis()
        val savedId = historyRepository.saveSession(
            distance = distance,
            elapsedTimeMs = finalMs,
            timestampMs = nowTs,
            notes = notes,
            distanceMeters = finalGps?.exactMeters ?: 0,
            distanceCm = finalCm,
            targetMeters = targetMetersToSave,
            targetTimeSeconds = targetTimeSecondsToSave,
            avgPaceSecPerKm = finalGps?.avgPaceSecPerKm ?: 0,
            topSpeedKmh = finalGps?.topSpeedKmh ?: 0f,
            elevationGainMeters = finalGps?.elevationGainMeters ?: 0,
            caloriesKcal = finalGps?.caloriesKcal ?: 0,
            cadenceSpm = finalGps?.cadenceSpm ?: 0,
            stepsCount = finalGps?.stepsCount ?: 0,
            routePoints = finalGps?.routePoints ?: emptyList()
        )
        healthConnectManager.syncSessionAsync(
            StopwatchSessionLogic.buildCompletedSession(
                id = savedId,
                distance = distance,
                elapsedTimeMs = finalMs,
                timestampMs = nowTs,
                targetMeters = targetMetersToSave,
                gps = finalGps,
                targetTimeSeconds = targetTimeSecondsToSave
            )
        )
        preferencesRepository.clearActiveSessionCheckpoint()
        return isNewBest
    }

    fun logHydration(amountMl: Int): kotlinx.coroutines.Job {
        val clampedMl = StopwatchSessionLogic.clampHydrationMl(amountMl)
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val job = scope.launch {
            preferencesRepository.addTodayLocalHydrationMl(clampedMl, todayIso)
            WidgetUpdater.updateAll(appContext)
        }
        healthConnectManager.logHydrationMlAsync(clampedMl)
        return job
    }

    // Audio & Voice Helpers
    fun stopAudio() {
        tickSoundPlayer.stopAll()
        voiceCoach.stop()
    }

    fun stopTicksOnly() {
        tickSoundPlayer.stopAll()
    }

    fun playPreviewTick(volume: Float) = tickSoundPlayer.playFinishFanfare(volume)

    fun playStretchTransitionSound(cfg: AppSettings) {
        if (cfg.tickSoundEnabled) tickSoundPlayer.playStretchTransition(cfg.tickVolume.gain)
    }

    fun playFinishFanfareSound(cfg: AppSettings) {
        if (cfg.tickSoundEnabled) tickSoundPlayer.playFinishFanfare(cfg.tickVolume.gain)
    }

    fun playExerciseStartCue(cfg: AppSettings, voiceText: String) {
        if (cfg.tickSoundEnabled) tickSoundPlayer.playStretchTransition(cfg.tickVolume.gain)
        if (cfg.voiceCoachEnabled) voiceCoach.speakCue(voiceText, flush = true)
    }

    fun speakExerciseCue(cfg: AppSettings, voiceText: String) {
        if (cfg.voiceCoachEnabled) voiceCoach.speakCue(voiceText, flush = true)
    }

    fun playExerciseCountdown(cfg: AppSettings, secondsLeft: Int) {
        if (cfg.tickSoundEnabled) {
            tickSoundPlayer.playCountdownPip(cfg.tickVolume.gain, urgent = secondsLeft <= 3)
        }
        if (cfg.voiceCoachEnabled && secondsLeft in 1..10) {
            voiceCoach.speakCountdown(secondsLeft)
        }
    }

    fun stopVoiceCoach() = voiceCoach.stop()

    fun playUiClickSound(cfg: AppSettings) {
        if (cfg.tickSoundEnabled) tickSoundPlayer.playUiClick(cfg.tickVolume.gain)
    }

    fun playStartCue(cfg: AppSettings, speakGpsPrompt: Boolean, voiceText: String = "Run started") {
        if (cfg.tickSoundEnabled) tickSoundPlayer.playStartWhistle(cfg.tickVolume.gain)
        if (cfg.voiceCoachEnabled && speakGpsPrompt) voiceCoach.speakCue(voiceText, flush = true)
    }

    fun playPauseCue(cfg: AppSettings, gpsTracked: Boolean, autoPaused: Boolean) {
        if (cfg.tickSoundEnabled) tickSoundPlayer.playPauseTone(cfg.tickVolume.gain)
        if (cfg.voiceCoachEnabled && gpsTracked) {
            voiceCoach.speakCue(if (autoPaused) "Auto paused" else "Run paused", flush = true)
        }
    }

    fun playMilestoneCue(cfg: AppSettings, voiceText: String) {
        if (cfg.tickSoundEnabled) tickSoundPlayer.playMilestoneChime(cfg.tickVolume.gain)
        if (cfg.voiceCoachEnabled) voiceCoach.speakCue(voiceText, flush = true)
    }

    fun playPaceCues(cfg: AppSettings, onTarget: Boolean?, voiceCue: String?) {
        if (cfg.tickSoundEnabled && onTarget != null) {
            if (onTarget) {
                tickSoundPlayer.playPaceGoodCue(cfg.tickVolume.gain)
            } else {
                tickSoundPlayer.playPaceSlowCue(cfg.tickVolume.gain)
            }
        }
        if (voiceCue != null && cfg.voiceCoachEnabled) {
            voiceCoach.speakCue(voiceCue, flush = true)
        }
    }

    fun prepareVoiceCoach() {
        voiceCoach.prepare()
    }

    fun playStartSequenceCue(phase: StartSequencePhase, cfg: AppSettings) {
        val spokenText = when (phase) {
            StartSequencePhase.MARKS -> appContext.getString(R.string.start_seq_spoken_marks)
            StartSequencePhase.SET -> appContext.getString(R.string.start_seq_spoken_set)
            StartSequencePhase.GO -> appContext.getString(R.string.start_seq_spoken_go)
            StartSequencePhase.NONE -> return
        }
        val gain = if (phase == StartSequencePhase.GO) {
            (cfg.tickVolume.gain * 1.25f).coerceIn(0.85f, 1.0f)
        } else {
            cfg.tickVolume.gain.coerceIn(0.45f, 1.0f)
        }
        val spoken = voiceCoach.speakSequenceCue(text = spokenText, volumeGain = gain, flush = true)
        if (!spoken && cfg.tickSoundEnabled) {
            when (phase) {
                StartSequencePhase.MARKS -> tickSoundPlayer.playStartSequenceMarks(cfg.tickVolume.gain)
                StartSequencePhase.SET -> tickSoundPlayer.playStartSequenceSet(cfg.tickVolume.gain)
                StartSequencePhase.GO -> tickSoundPlayer.playStartSequenceGo(gain)
                StartSequencePhase.NONE -> Unit
            }
        }
    }
}
