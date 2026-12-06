package com.example.engine

import android.content.Context
import android.os.SystemClock
import com.example.audio.TickSoundPlayer
import com.example.audio.VoiceCoach
import com.example.data.local.PreferencesRepository
import com.example.data.repository.HistoryRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.GpsRunTelemetry
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchStatus
import com.example.location.GpsRunTracker
import com.example.location.GpsSample
import com.example.location.LocationTrackingClient
import com.example.location.MotionSensorClient
import com.example.location.RunTrackingService
import com.example.ui.HapticPattern
import com.example.ui.StopwatchUiState
import com.example.ui.UiFeedbackEvent
import com.example.ui.VolumeBannerMessage
import com.example.ui.VolumeBannerType
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StopwatchCoordinator(
    private val appContext: Context,
    val engine: StopwatchEngine,
    val gpsRunTracker: GpsRunTracker,
    private val historyRepository: HistoryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val tickSoundPlayer: TickSoundPlayer,
    private val voiceCoach: VoiceCoach
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _state = MutableStateFlow(StopwatchUiState())
    val state: StateFlow<StopwatchUiState> = _state.asStateFlow()

    val gpsTelemetry: StateFlow<GpsRunTelemetry> = gpsRunTracker.telemetry

    private val _feedbackEvents = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 8)
    val feedbackEvents: SharedFlow<UiFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val settings: StateFlow<AppSettings> = preferencesRepository.settingsFlow
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings()
        )

    private val locationClient = LocationTrackingClient(appContext) { sample ->
        handleLocationSample(sample)
    }

    private val motionSensorClient = MotionSensorClient(appContext) { mag, dtSec, ts ->
        handleMotionSample(mag, dtSec, ts)
    }

    private var timerLoopJob: Job? = null
    private var tickLoopJob: Job? = null
    private var bannerJob: Job? = null
    private var lastWidgetMetersBroadcast = -1
    private var lastAnnouncedKm = 0

    init {
        scope.launch {
            val initialSettings = preferencesRepository.getInitialSettings()
            engine.selectDistance(initialSettings.defaultDistance)
            val interrupted = preferencesRepository.readInterruptedSession(SystemClock.elapsedRealtime())
            gpsRunTracker.setPermissionState(locationClient.hasLocationPermission())
            gpsRunTracker.setSensorFusionActive(motionSensorClient.isAvailable())
            _state.update {
                it.copy(
                    selectedDistance = initialSettings.defaultDistance,
                    customTargetMeters = initialSettings.customTargetMeters,
                    customGpsEnabled = initialSettings.customGpsEnabled,
                    interruptedSession = interrupted
                )
            }
            if (isGpsEnabledFor(initialSettings.defaultDistance, initialSettings.customGpsEnabled)) {
                ensureGpsUpdatesStarted()
            }
            _isReady.value = true
            WidgetUpdater.updateAll(appContext)
        }
    }

    fun isCurrentSessionGpsTracked(): Boolean {
        val snap = engine.snapshot()
        return isGpsEnabledFor(snap.distance, _state.value.customGpsEnabled)
    }

    private fun isGpsEnabledFor(
        distance: SprintDistance,
        customGpsEnabled: Boolean = _state.value.customGpsEnabled
    ): Boolean {
        return distance == SprintDistance.LONG_RUN ||
            (distance == SprintDistance.CUSTOM && customGpsEnabled)
    }

    fun refreshLocationPermissionState() {
        val granted = locationClient.hasLocationPermission()
        gpsRunTracker.setPermissionState(granted)
        if (granted && isCurrentSessionGpsTracked()) {
            ensureGpsUpdatesStarted()
        }
    }

    fun ensureGpsUpdatesStarted() {
        val granted = locationClient.hasLocationPermission()
        gpsRunTracker.setPermissionState(granted)
        if (granted) {
            locationClient.startUpdates()
        }
    }

    fun selectDistance(distance: SprintDistance, lockedMessage: String? = null) {
        val snap = engine.snapshot()
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) {
            if (lockedMessage != null) {
                _feedbackEvents.tryEmit(UiFeedbackEvent.ShowMessage(lockedMessage))
            }
            return
        }
        if (snap.status == StopwatchStatus.COMPLETED) {
            engine.reset()
            gpsRunTracker.reset()
        }
        if (engine.selectDistance(distance)) {
            emitHaptic(strong = false)
            playUiClickSound()
            _state.update {
                it.copy(
                    status = StopwatchStatus.READY,
                    selectedDistance = distance,
                    elapsedMs = 0L,
                    targetReached = false,
                    autoPausedByInactivity = false,
                    lastCompletedIsPersonalBest = false
                )
            }
            if (isGpsEnabledFor(distance)) {
                ensureGpsUpdatesStarted()
            } else {
                locationClient.stopUpdates()
                gpsRunTracker.reset()
            }
            WidgetUpdater.updateAll(appContext)
        }
    }

    fun selectCustomRun(targetMeters: Int, useGps: Boolean, lockedMessage: String? = null) {
        val snap = engine.snapshot()
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) {
            if (lockedMessage != null) {
                _feedbackEvents.tryEmit(UiFeedbackEvent.ShowMessage(lockedMessage))
            }
            return
        }
        val clampedMeters = targetMeters.coerceIn(1, 100_000)
        scope.launch {
            preferencesRepository.setCustomRunConfig(clampedMeters, useGps)
        }
        if (snap.status == StopwatchStatus.COMPLETED) {
            engine.reset()
            gpsRunTracker.reset()
        }
        if (engine.selectDistance(SprintDistance.CUSTOM)) {
            emitHaptic(strong = false)
            playUiClickSound()
            _state.update {
                it.copy(
                    status = StopwatchStatus.READY,
                    selectedDistance = SprintDistance.CUSTOM,
                    customTargetMeters = clampedMeters,
                    customGpsEnabled = useGps,
                    elapsedMs = 0L,
                    targetReached = false,
                    autoPausedByInactivity = false,
                    lastCompletedIsPersonalBest = false
                )
            }
            if (useGps) {
                ensureGpsUpdatesStarted()
            } else {
                locationClient.stopUpdates()
                gpsRunTracker.reset()
            }
            WidgetUpdater.updateAll(appContext)
        }
    }

    fun cycleDistanceFromWidget() {
        val snap = engine.snapshot()
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) return
        val entries = SprintDistance.entries
        val next = entries[(entries.indexOf(snap.distance) + 1) % entries.size]
        selectDistance(next)
    }

    fun startOrResume(fromVolume: Boolean = false) {
        when (engine.snapshot().status) {
            StopwatchStatus.READY -> startSession(fromVolume)
            StopwatchStatus.PAUSED -> resumeSession(fromVolume)
            StopwatchStatus.COMPLETED -> {
                engine.reset()
                gpsRunTracker.reset()
                startSession(fromVolume)
            }
            StopwatchStatus.RUNNING -> Unit
        }
    }

    fun startOrResumeFromUi() {
        when (engine.snapshot().status) {
            StopwatchStatus.READY -> startSession(fromVolume = false)
            StopwatchStatus.PAUSED -> resumeSession(fromVolume = false)
            StopwatchStatus.RUNNING, StopwatchStatus.COMPLETED -> Unit
        }
    }

    fun pause(fromVolume: Boolean = false) {
        if (engine.snapshot().status == StopwatchStatus.RUNNING) {
            pauseSession(fromVolume, autoPaused = false)
        }
    }

    fun requestStop(fromVolume: Boolean = false, respectConfirmation: Boolean = true) {
        val status = engine.snapshot().status
        if (status != StopwatchStatus.RUNNING && status != StopwatchStatus.PAUSED) return

        if (respectConfirmation && settings.value.stopConfirmation) {
            if (status == StopwatchStatus.RUNNING) {
                pauseSession(fromVolume = false, autoPaused = false)
            }
            _state.update { it.copy(pendingStopConfirmation = true) }
        } else {
            finalizeStop(fromVolume = fromVolume)
        }
    }

    fun confirmStop() {
        _state.update { it.copy(pendingStopConfirmation = false) }
        finalizeStop(fromVolume = false)
    }

    fun dismissStopConfirmation() {
        _state.update { it.copy(pendingStopConfirmation = false) }
    }

    fun requestNewRun() {
        val status = engine.snapshot().status
        if (status == StopwatchStatus.RUNNING || status == StopwatchStatus.PAUSED) {
            _state.update { it.copy(pendingDiscardConfirmation = true) }
            return
        }
        performReset()
    }

    fun confirmDiscard() {
        _state.update { it.copy(pendingDiscardConfirmation = false) }
        performReset()
    }

    fun dismissDiscardDialog() {
        _state.update { it.copy(pendingDiscardConfirmation = false) }
    }

    fun saveInterruptedSession() {
        val snapshot = _state.value.interruptedSession ?: return
        _state.update { it.copy(interruptedSession = null) }
        scope.launch {
            historyRepository.saveSession(
                distance = snapshot.distance,
                elapsedTimeMs = snapshot.elapsedMs,
                targetMeters = if (snapshot.distance == SprintDistance.CUSTOM) {
                    _state.value.customTargetMeters
                } else {
                    0
                }
            )
            preferencesRepository.clearActiveSessionCheckpoint()
            WidgetUpdater.updateAll(appContext)
        }
    }

    fun resumeInterruptedSession() {
        val snapshot = _state.value.interruptedSession ?: return
        engine.restorePaused(snapshot.distance, snapshot.elapsedMs)
        _state.update {
            it.copy(
                interruptedSession = null,
                status = StopwatchStatus.PAUSED,
                selectedDistance = snapshot.distance,
                elapsedMs = snapshot.elapsedMs,
                lastCompletedIsPersonalBest = false
            )
        }
        if (isGpsEnabledFor(snapshot.distance)) {
            gpsRunTracker.startNewSession()
            gpsRunTracker.pauseSession()
            ensureGpsUpdatesStarted()
        }
        scope.launch {
            preferencesRepository.saveActiveSessionCheckpoint(
                distance = snapshot.distance,
                accumulatedMs = snapshot.elapsedMs,
                startedElapsedRealtimeMs = 0L,
                isRunning = false
            )
            WidgetUpdater.updateAll(appContext)
        }
    }

    fun discardInterruptedSession() {
        _state.update { it.copy(interruptedSession = null) }
        scope.launch {
            preferencesRepository.clearActiveSessionCheckpoint()
        }
    }

    fun syncDefaultDistanceIfReady(distance: SprintDistance) {
        if (engine.snapshot().status == StopwatchStatus.READY) {
            engine.selectDistance(distance)
            _state.update {
                it.copy(
                    selectedDistance = distance,
                    targetReached = false,
                    autoPausedByInactivity = false
                )
            }
            if (isGpsEnabledFor(distance)) {
                ensureGpsUpdatesStarted()
            } else {
                locationClient.stopUpdates()
                gpsRunTracker.reset()
            }
            WidgetUpdater.updateAll(appContext)
        }
    }

    fun stopAudio() {
        tickSoundPlayer.stopAll()
        voiceCoach.stop()
    }

    fun playPreviewTick(volume: Float) {
        tickSoundPlayer.playTick(volume)
    }

    fun playStretchTransitionSound() {
        val cfg = settings.value
        if (cfg.tickSoundEnabled) {
            tickSoundPlayer.playStretchTransition(cfg.tickVolume.gain)
        }
    }

    fun playFinishFanfareSound() {
        val cfg = settings.value
        if (cfg.tickSoundEnabled) {
            tickSoundPlayer.playFinishFanfare(cfg.tickVolume.gain)
        }
    }

    fun playExerciseStartCue(voiceText: String) {
        val cfg = settings.value
        if (cfg.tickSoundEnabled) {
            tickSoundPlayer.playStretchTransition(cfg.tickVolume.gain)
        }
        if (cfg.voiceCoachEnabled) {
            voiceCoach.speakCue(voiceText, flush = true)
        }
    }

    fun speakExerciseCue(voiceText: String) {
        if (settings.value.voiceCoachEnabled) {
            voiceCoach.speakCue(voiceText, flush = true)
        }
    }

    fun playExerciseCountdown(secondsLeft: Int) {
        val cfg = settings.value
        if (cfg.tickSoundEnabled) {
            tickSoundPlayer.playCountdownPip(cfg.tickVolume.gain, urgent = secondsLeft <= 3)
        }
        if (cfg.voiceCoachEnabled && secondsLeft in 1..10) {
            voiceCoach.speakCountdown(secondsLeft)
        }
    }

    fun stopVoiceCoach() {
        voiceCoach.stop()
    }

    fun playUiClickSound() {
        val cfg = settings.value
        if (cfg.tickSoundEnabled) {
            tickSoundPlayer.playUiClick(cfg.tickVolume.gain)
        }
    }

    private fun handleLocationSample(sample: GpsSample) {
        val snap = engine.snapshot()
        if (!isGpsEnabledFor(snap.distance)) return

        if (snap.status == StopwatchStatus.RUNNING) {
            val elapsedRunMs = engine.currentElapsedMs()
            val updated = gpsRunTracker.onActiveSample(sample, elapsedRunMs)
            checkTelemetryMilestonesAndAutoPause(updated, snap.distance, elapsedRunMs)
        } else {
            gpsRunTracker.onPassiveSignalSample(sample)
        }
    }

    private fun handleMotionSample(linearMagMps2: Float, dtSec: Double, timestampMs: Long) {
        val snap = engine.snapshot()
        if (snap.status != StopwatchStatus.RUNNING || !isGpsEnabledFor(snap.distance)) return

        val elapsedRunMs = engine.currentElapsedMs()
        val updated = gpsRunTracker.onMotionSample(linearMagMps2, dtSec, timestampMs, elapsedRunMs)
        checkTelemetryMilestonesAndAutoPause(updated, snap.distance, elapsedRunMs)
    }

    private fun checkTelemetryMilestonesAndAutoPause(
        telemetry: GpsRunTelemetry,
        distance: SprintDistance,
        elapsedRunMs: Long
    ) {
        if (telemetry.exactMeters != lastWidgetMetersBroadcast) {
            lastWidgetMetersBroadcast = telemetry.exactMeters
            WidgetUpdater.updateAll(appContext)
        }

        val currentUi = _state.value
        val targetCm = currentUi.customTargetMeters.toLong() * 100L
        if (distance == SprintDistance.CUSTOM &&
            !currentUi.targetReached &&
            targetCm > 0L &&
            telemetry.exactDistanceCm >= targetCm
        ) {
            _state.update { it.copy(targetReached = true) }
            if (settings.value.tickSoundEnabled) {
                tickSoundPlayer.playMilestoneChime(settings.value.tickVolume.gain)
            }
            if (settings.value.voiceCoachEnabled) {
                voiceCoach.speakCue("Target distance reached", flush = true)
            }
            emitHaptic(HapticPattern.SWITCH_TRIPLE)
            showVolumeBanner(VolumeBannerType.TARGET_REACHED)
        }

        if (distance == SprintDistance.LONG_RUN) {
            val currentKm = telemetry.exactMeters / 1000
            if (currentKm > lastAnnouncedKm) {
                lastAnnouncedKm = currentKm
                if (settings.value.tickSoundEnabled) {
                    tickSoundPlayer.playMilestoneChime(settings.value.tickVolume.gain)
                }
                if (settings.value.voiceCoachEnabled) {
                    voiceCoach.speakCue("$currentKm kilometre completed", flush = true)
                }
                emitHaptic(HapticPattern.SWITCH_TRIPLE)
            }
        }

        if (settings.value.autoPauseEnabled &&
            elapsedRunMs >= AUTO_PAUSE_THRESHOLD_MS &&
            telemetry.stationaryDurationMs >= AUTO_PAUSE_THRESHOLD_MS &&
            motionSensorClient.isAvailable()
        ) {
            pauseSession(fromVolume = false, autoPaused = true)
        }
    }

    private fun startSession(fromVolume: Boolean) {
        if (!engine.start()) return
        emitHaptic(HapticPattern.START_DOUBLE)
        val snap = engine.snapshot()
        val useGps = isGpsEnabledFor(snap.distance)
        lastWidgetMetersBroadcast = -1
        lastAnnouncedKm = 0

        if (useGps) {
            gpsRunTracker.startNewSession()
            val sensorStarted = motionSensorClient.start()
            gpsRunTracker.setSensorFusionActive(sensorStarted)
            ensureGpsUpdatesStarted()
            if (locationClient.hasLocationPermission()) {
                RunTrackingService.startOrUpdate(appContext)
            }
        } else {
            motionSensorClient.stop()
        }

        _state.update {
            it.copy(
                status = StopwatchStatus.RUNNING,
                selectedDistance = snap.distance,
                elapsedMs = 0L,
                targetReached = false,
                autoPausedByInactivity = false,
                lastCompletedIsPersonalBest = false,
                interruptedSession = null
            )
        }
        if (fromVolume) showVolumeBanner(VolumeBannerType.STARTED)
        if (settings.value.tickSoundEnabled) {
            tickSoundPlayer.playStartWhistle(settings.value.tickVolume.gain)
        }
        if (settings.value.voiceCoachEnabled && useGps) {
            voiceCoach.speakCue("Run started", flush = true)
        }
        startLoops(playImmediateTick = false)
        persistCheckpoint(accumulatedMs = 0L, isRunning = true)
        WidgetUpdater.updateAll(appContext)
    }

    private fun pauseSession(fromVolume: Boolean, autoPaused: Boolean) {
        if (!engine.pause()) return
        emitHaptic(HapticPattern.PAUSE_SINGLE)
        stopLoops()
        if (settings.value.tickSoundEnabled) {
            tickSoundPlayer.playPauseTone(settings.value.tickVolume.gain)
        }
        if (settings.value.voiceCoachEnabled && isCurrentSessionGpsTracked()) {
            voiceCoach.speakCue(if (autoPaused) "Auto paused" else "Run paused", flush = true)
        }
        motionSensorClient.stop()
        val snap = engine.snapshot()
        if (isGpsEnabledFor(snap.distance)) {
            gpsRunTracker.pauseSession()
            if (locationClient.hasLocationPermission()) {
                RunTrackingService.startOrUpdate(appContext)
            }
        }
        _state.update {
            it.copy(
                status = StopwatchStatus.PAUSED,
                elapsedMs = snap.elapsedMs,
                autoPausedByInactivity = autoPaused
            )
        }
        when {
            autoPaused -> showVolumeBanner(VolumeBannerType.AUTO_PAUSED)
            fromVolume -> showVolumeBanner(VolumeBannerType.PAUSED)
        }
        persistCheckpoint(accumulatedMs = snap.elapsedMs, isRunning = false)
        WidgetUpdater.updateAll(appContext)
    }

    private fun resumeSession(fromVolume: Boolean) {
        if (!engine.resume()) return
        emitHaptic(HapticPattern.START_DOUBLE)
        val snap = engine.snapshot()
        if (isGpsEnabledFor(snap.distance)) {
            gpsRunTracker.resumeSession()
            val sensorStarted = motionSensorClient.start()
            gpsRunTracker.setSensorFusionActive(sensorStarted)
            ensureGpsUpdatesStarted()
            if (locationClient.hasLocationPermission()) {
                RunTrackingService.startOrUpdate(appContext)
            }
        }
        _state.update {
            it.copy(
                status = StopwatchStatus.RUNNING,
                elapsedMs = snap.elapsedMs,
                autoPausedByInactivity = false
            )
        }
        if (fromVolume) showVolumeBanner(VolumeBannerType.RESUMED)
        if (settings.value.tickSoundEnabled) {
            tickSoundPlayer.playStartWhistle(settings.value.tickVolume.gain)
        }
        if (settings.value.voiceCoachEnabled && isGpsEnabledFor(snap.distance)) {
            voiceCoach.speakCue("Resumed", flush = true)
        }
        startLoops(playImmediateTick = false)
        persistCheckpoint(accumulatedMs = snap.elapsedMs, isRunning = true)
        WidgetUpdater.updateAll(appContext)
    }

    private fun finalizeStop(fromVolume: Boolean) {
        stopLoops()
        motionSensorClient.stop()
        val finalMs = engine.stop() ?: return
        val distance = engine.snapshot().distance
        val useGps = isGpsEnabledFor(distance)
        val finalGps = if (useGps) {
            RunTrackingService.stop(appContext)
            gpsRunTracker.pauseSession()
            gpsRunTracker.snapshot()
        } else {
            null
        }
        emitHaptic(HapticPattern.FINISH_CELEBRATE)
        if (settings.value.tickSoundEnabled) {
            tickSoundPlayer.playFinishFanfare(settings.value.tickVolume.gain)
        }
        if (settings.value.voiceCoachEnabled && useGps) {
            voiceCoach.speakCue("Run complete", flush = true)
        }

        _state.update {
            it.copy(
                status = StopwatchStatus.COMPLETED,
                elapsedMs = finalMs,
                autoPausedByInactivity = false,
                lastCompletedIsPersonalBest = false
            )
        }
        if (fromVolume) showVolumeBanner(VolumeBannerType.STOPPED)
        WidgetUpdater.updateAll(appContext)

        val targetMetersToSave = if (distance == SprintDistance.CUSTOM) _state.value.customTargetMeters else 0

        scope.launch {
            val previousBest = historyRepository.getPersonalBest(distance).first()
            val finalCm = finalGps?.exactDistanceCm ?: 0L
            val isNewBest = when {
                distance == SprintDistance.LONG_RUN -> {
                    finalCm > 0L && (previousBest == null || finalCm > previousBest.effectiveDistanceCm)
                }
                distance == SprintDistance.CUSTOM -> {
                    val matchingRuns = historyRepository.allSessions.first()
                        .filter { it.distance == SprintDistance.CUSTOM && it.targetMeters == targetMetersToSave }
                    if (useGps && targetMetersToSave > 0) {
                        finalCm >= targetMetersToSave * 100L &&
                            (matchingRuns.none { it.effectiveDistanceCm >= targetMetersToSave * 100L } ||
                                finalMs < (matchingRuns.filter { it.effectiveDistanceCm >= targetMetersToSave * 100L }
                                    .minOfOrNull { it.elapsedTimeMs } ?: Long.MAX_VALUE))
                    } else {
                        matchingRuns.isEmpty() || finalMs < matchingRuns.minOf { it.elapsedTimeMs }
                    }
                }
                else -> previousBest == null || finalMs < previousBest.elapsedTimeMs
            }

            historyRepository.saveSession(
                distance = distance,
                elapsedTimeMs = finalMs,
                distanceMeters = finalGps?.exactMeters ?: 0,
                distanceCm = finalCm,
                targetMeters = targetMetersToSave,
                avgPaceSecPerKm = finalGps?.avgPaceSecPerKm ?: 0,
                topSpeedKmh = finalGps?.topSpeedKmh ?: 0f,
                elevationGainMeters = finalGps?.elevationGainMeters ?: 0,
                caloriesKcal = finalGps?.caloriesKcal ?: 0,
                cadenceSpm = finalGps?.cadenceSpm ?: 0,
                stepsCount = finalGps?.stepsCount ?: 0,
                routePoints = finalGps?.routePoints ?: emptyList()
            )
            preferencesRepository.clearActiveSessionCheckpoint()
            _state.update { current ->
                if (current.status == StopwatchStatus.COMPLETED && current.elapsedMs == finalMs) {
                    current.copy(lastCompletedIsPersonalBest = isNewBest)
                } else {
                    current
                }
            }
            WidgetUpdater.updateAll(appContext)
        }
    }

    private fun performReset() {
        stopLoops()
        motionSensorClient.stop()
        RunTrackingService.stop(appContext)
        engine.reset()
        gpsRunTracker.reset()
        lastWidgetMetersBroadcast = -1
        lastAnnouncedKm = 0
        if (isCurrentSessionGpsTracked()) {
            ensureGpsUpdatesStarted()
        } else {
            locationClient.stopUpdates()
        }
        emitHaptic(strong = false)
        playUiClickSound()
        _state.update {
            it.copy(
                status = StopwatchStatus.READY,
                elapsedMs = 0L,
                targetReached = false,
                autoPausedByInactivity = false,
                lastCompletedIsPersonalBest = false
            )
        }
        scope.launch {
            preferencesRepository.clearActiveSessionCheckpoint()
        }
        WidgetUpdater.updateAll(appContext)
    }

    private fun startLoops(playImmediateTick: Boolean) {
        timerLoopJob?.cancel()
        tickLoopJob?.cancel()

        timerLoopJob = scope.launch {
            while (isActive) {
                val currentMs = engine.currentElapsedMs()
                _state.update { current ->
                    if (current.status == StopwatchStatus.RUNNING) {
                        current.copy(elapsedMs = currentMs)
                    } else {
                        current
                    }
                }
                delay(16L)
            }
        }

        tickLoopJob = scope.launch {
            if (playImmediateTick) {
                val cfg = settings.value
                if (cfg.tickSoundEnabled) {
                    tickSoundPlayer.playTick(cfg.tickVolume.gain)
                }
            }
            var lastTickedSecond = engine.currentElapsedMs() / 1000L
            while (isActive) {
                val elapsed = engine.currentElapsedMs()
                val nextSecond = lastTickedSecond + 1L
                val waitMs = (nextSecond * 1000L - elapsed).coerceAtLeast(15L)
                delay(waitMs)
                if (!isActive || engine.snapshot().status != StopwatchStatus.RUNNING) break
                val afterWaitElapsed = engine.currentElapsedMs()
                val currentSec = afterWaitElapsed / 1000L
                if (currentSec > lastTickedSecond) {
                    lastTickedSecond = currentSec
                    val cfg = settings.value
                    if (cfg.tickSoundEnabled) {
                        tickSoundPlayer.playTick(cfg.tickVolume.gain)
                    }
                }
            }
        }
    }

    private fun stopLoops() {
        timerLoopJob?.cancel()
        timerLoopJob = null
        tickLoopJob?.cancel()
        tickLoopJob = null
        tickSoundPlayer.stopAll()
    }

    private fun persistCheckpoint(accumulatedMs: Long, isRunning: Boolean) {
        val distance = engine.snapshot().distance
        val startedRealtimeMs = if (isRunning) SystemClock.elapsedRealtime() else 0L
        scope.launch {
            preferencesRepository.saveActiveSessionCheckpoint(
                distance = distance,
                accumulatedMs = accumulatedMs,
                startedElapsedRealtimeMs = startedRealtimeMs,
                isRunning = isRunning
            )
        }
    }

    private fun showVolumeBanner(type: VolumeBannerType) {
        bannerJob?.cancel()
        val id = SystemClock.elapsedRealtimeNanos()
        _state.update { it.copy(volumeBanner = VolumeBannerMessage(id = id, type = type)) }
        bannerJob = scope.launch {
            delay(2500L)
            _state.update { current ->
                if (current.volumeBanner?.id == id) current.copy(volumeBanner = null) else current
            }
        }
    }

    private fun emitHaptic(pattern: HapticPattern) {
        if (settings.value.hapticFeedbackEnabled) {
            _feedbackEvents.tryEmit(UiFeedbackEvent.Haptic(pattern))
        }
    }

    private fun emitHaptic(strong: Boolean) {
        emitHaptic(if (strong) HapticPattern.START_DOUBLE else HapticPattern.TAP)
    }

    companion object {
        private const val AUTO_PAUSE_THRESHOLD_MS = 4500L
    }
}
