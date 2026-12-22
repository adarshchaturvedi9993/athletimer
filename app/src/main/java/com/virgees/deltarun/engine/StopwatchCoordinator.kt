package com.virgees.deltarun.engine

import android.content.Context
import com.virgees.deltarun.audio.TickSoundPlayer
import com.virgees.deltarun.audio.VoiceCoach
import com.virgees.deltarun.data.local.UserPreferencesRepository
import com.virgees.deltarun.data.repository.SessionHistoryRepository
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.RoutePoint
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.domain.model.ThemeMode
import com.virgees.deltarun.health.DailyHealthSyncScheduler
import com.virgees.deltarun.health.HealthConnectManager
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.location.GpsRunTracker
import com.virgees.deltarun.location.RunTrackingService
import com.virgees.deltarun.map.MapVisualStyle
import com.virgees.deltarun.map.OfflineMapRepository
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.ui.HapticPattern
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.UiFeedbackEvent
import com.virgees.deltarun.ui.VolumeBannerMessage
import com.virgees.deltarun.ui.VolumeBannerType
import kotlinx.coroutines.CoroutineDispatcher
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StopwatchCoordinator(
    private val appContext: Context,
    val engine: StopwatchEngine,
    val gpsRunTracker: GpsRunTracker,
    private val historyRepository: SessionHistoryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val tickSoundPlayer: TickSoundPlayer,
    private val voiceCoach: VoiceCoach,
    private val offlineMapRepository: OfflineMapRepository = OfflineMapRepository(appContext),
    private val healthConnectManager: HealthConnectManager = HealthConnectManager(appContext),
    private val clock: MonotonicClock = SystemMonotonicClock,
    randomDelaySource: RandomDelaySource = DefaultRandomDelaySource(),
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) {
    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _state = MutableStateFlow(StopwatchUiState())
    val state: StateFlow<StopwatchUiState> = _state.asStateFlow()

    val gpsTelemetry: StateFlow<GpsRunTelemetry> = gpsRunTracker.telemetry
    val offlineMapState: StateFlow<OfflineMapUiState> = offlineMapRepository.uiState
    val healthConnectState: StateFlow<HealthConnectUiState> = healthConnectManager.uiState

    private val _feedbackEvents = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 8)
    val feedbackEvents: SharedFlow<UiFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val settings: StateFlow<AppSettings> = preferencesRepository.settingsFlow
        .stateIn(scope = scope, started = SharingStarted.Eagerly, initialValue = AppSettings())

    private val sideEffects: StopwatchSideEffects = StopwatchSideEffects(
        appContext = appContext,
        scope = scope,
        gpsRunTracker = gpsRunTracker,
        historyRepository = historyRepository,
        preferencesRepository = preferencesRepository,
        tickSoundPlayer = tickSoundPlayer,
        voiceCoach = voiceCoach,
        offlineMapRepository = offlineMapRepository,
        healthConnectManager = healthConnectManager,
        clock = clock,
        onLocationSample = { sample -> telemetryBridge.handleLocationSample(sample) },
        onMotionSample = { mag, dt, ts -> telemetryBridge.handleMotionSample(mag, dt, ts) },
        onHardwareStep = { ts -> telemetryBridge.handleHardwareStep(ts) }
    )

    private val telemetryBridge: StopwatchTelemetryBridge = StopwatchTelemetryBridge(
        engine = engine,
        gpsRunTracker = gpsRunTracker,
        state = _state,
        settings = settings,
        sideEffects = sideEffects,
        clock = clock,
        onAutoPause = { pauseSession(fromVolume = false, autoPaused = true) },
        onAutoResume = { resumeSession(fromVolume = false, autoResumed = true) },
        onEmitHaptic = { emitHaptic(it) },
        onShowBanner = { showVolumeBanner(it) }
    )

    private val _backgroundReadiness = MutableStateFlow(sideEffects.readBackgroundReadiness())
    val backgroundReadiness: StateFlow<BackgroundReadinessState> = _backgroundReadiness.asStateFlow()

    private var timerLoopJob: Job? = null
    private var bannerJob: Job? = null

    private val startSequenceRunner = StopwatchStartSequenceRunner(
        scope = scope,
        engine = engine,
        state = _state,
        settings = settings,
        sideEffects = sideEffects,
        randomDelaySource = randomDelaySource,
        emitHaptic = ::emitHaptic,
        playUiClick = ::playUiClickSound,
        showVolumeBanner = ::showVolumeBanner,
        onStartRunOnGo = { fromVolume -> startSession(fromVolume = fromVolume, playDefaultStartCue = false) }
    )

    private val integrations = StopwatchIntegrationsGateway(
        gpsRunTracker = gpsRunTracker,
        offlineMapRepository = offlineMapRepository,
        healthConnectManager = healthConnectManager,
        sideEffects = sideEffects,
        settings = settings,
        gpsTelemetry = gpsTelemetry,
        offlineMapState = offlineMapState,
        backgroundReadiness = _backgroundReadiness,
        isCurrentSessionGpsTracked = ::isCurrentSessionGpsTracked
    )

    init {
        scope.launch {
            val initialSettings = preferencesRepository.getInitialSettings()
            integrations.updateOfflineSettings(initialSettings)
            engine.selectDistance(initialSettings.defaultDistance)
            val interrupted = preferencesRepository.readInterruptedSession(clock.elapsedMillis())
            gpsRunTracker.setPermissionState(sideEffects.hasLocationPermission())
            gpsRunTracker.setSensorFusionActive(sideEffects.hasMotionSensor())
            _state.update { StopwatchSessionLogic.applyInitialLoad(it, initialSettings, interrupted) }
            if (initialSettings.sprintStartSequenceEnabled) sideEffects.prepareVoiceCoach()
            if (StopwatchSessionLogic.isGpsEnabledFor(initialSettings.defaultDistance, initialSettings.customGpsEnabled)) {
                sideEffects.ensureGpsUpdatesStarted(passive = true)
            }
            _isReady.value = true
            sideEffects.updateWidgets()
        }
        scope.launch {
            settings.collect { cfg ->
                integrations.updateOfflineSettings(cfg)
                startSequenceRunner.onSettingsUpdated(cfg)
                val snap = engine.snapshot()
                if (!cfg.autoPauseEnabled &&
                    snap.status == StopwatchStatus.PAUSED &&
                    _state.value.autoPausedByInactivity
                ) {
                    val useGps = isCurrentSessionGpsTracked()
                    sideEffects.motionSensorClient.stop()
                    gpsRunTracker.pauseSession(monitorForAutoResume = false)
                    _state.update { it.copy(autoPausedByInactivity = false) }
                    if (useGps && sideEffects.hasLocationPermission()) {
                        RunTrackingService.startOrUpdate(appContext)
                    }
                }
            }
        }
        scope.launch {
            gpsTelemetry.collect { telemetry ->
                val lat = telemetry.currentLatitude
                val lon = telemetry.currentLongitude
                if (lat != null && lon != null) {
                    offlineMapRepository.updateCurrentCoordinate(lat, lon)
                }
            }
        }
    }

    fun isCurrentSessionGpsTracked(): Boolean =
        StopwatchSessionLogic.isGpsEnabledFor(engine.snapshot().distance, _state.value.customGpsEnabled)

    fun refreshLocationPermissionState() = integrations.refreshLocationPermissionState()
    fun refreshBackgroundReadiness() = integrations.refreshBackgroundReadiness()
    fun refreshHealthConnectStatus() = integrations.refreshHealthConnectStatus()
    fun syncAllHistoryToHealthConnect(sessions: List<StopwatchSession>) =
        integrations.syncAllHistoryToHealthConnect(sessions)
    fun syncSingleSessionToHealthConnect(session: StopwatchSession) =
        integrations.syncSingleSessionToHealthConnect(session)
    fun logHydrationMl(amountMl: Int): Job = integrations.logHydrationMl(amountMl)
    fun logWeightKg(weightKg: Double) = integrations.logWeightKg(weightKg)
    fun openHealthConnectSettings(context: Context) = integrations.openHealthConnectSettings(context)

    fun downloadOfflineMap(
        routePoints: List<RoutePoint> = gpsTelemetry.value.routePoints,
        isDarkTheme: Boolean = settings.value.themeMode == ThemeMode.DARK,
        visualStyle: MapVisualStyle = settings.value.mapVisualStyle
    ) = integrations.downloadOfflineMap(routePoints, isDarkTheme, visualStyle)

    fun deleteOfflineRegion(regionId: Long) = integrations.deleteOfflineRegion(regionId)
    fun cancelOfflineMapDownload() = integrations.cancelOfflineMapDownload()
    fun clearOfflineMapCache() = integrations.clearOfflineMapCache()
    fun refreshOfflineRegions() = integrations.refreshOfflineRegions()

    suspend fun deleteAllUserData() {
        startSequenceRunner.cancelSilent()
        stopLoops()
        bannerJob?.cancel()
        bannerJob = null
        sideEffects.stopAllSensorsForWipe()
        engine.reset()
        engine.selectDistance(SprintDistance.D100M)
        telemetryBridge.resetAllTracking()
        _state.value = StopwatchUiState()
        _backgroundReadiness.value = sideEffects.readBackgroundReadiness()
        sideEffects.wipeAllData()
    }

    fun ensureGpsUpdatesStarted() {
        val status = engine.snapshot().status
        val passive = status != StopwatchStatus.RUNNING
        sideEffects.ensureGpsUpdatesStarted(passive = passive)
    }

    fun selectDistance(distance: SprintDistance, lockedMessage: String? = null) {
        val snap = engine.snapshot()
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED || startSequenceRunner.isCountingDown) {
            if (lockedMessage != null) _feedbackEvents.tryEmit(UiFeedbackEvent.ShowMessage(lockedMessage))
            return
        }
        if (snap.status == StopwatchStatus.COMPLETED) {
            engine.reset()
            gpsRunTracker.reset()
        }
        if (engine.selectDistance(distance)) {
            startSequenceRunner.clearPerRunOverride()
            emitHaptic(strong = false)
            playUiClickSound()
            telemetryBridge.resetPaceTracking()
            _state.update {
                StopwatchSessionLogic.applyDistanceSelected(it, distance, settings.value.sprintStartSequenceEnabled)
            }
            sideEffects.applyGpsMode(
                StopwatchSessionLogic.isGpsEnabledFor(distance, _state.value.customGpsEnabled)
            )
            sideEffects.updateWidgets()
        }
    }

    fun selectCustomRun(
        targetMeters: Int,
        useGps: Boolean,
        lockedMessage: String? = null,
        targetTimeSeconds: Int = _state.value.customTargetTimeSeconds
    ) {
        val snap = engine.snapshot()
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED || startSequenceRunner.isCountingDown) {
            if (lockedMessage != null) _feedbackEvents.tryEmit(UiFeedbackEvent.ShowMessage(lockedMessage))
            return
        }
        val (clampedMeters, clampedTimeSec) = StopwatchSessionLogic.normalizeCustomTarget(
            targetMeters = targetMeters,
            targetTimeSeconds = targetTimeSeconds
        )
        scope.launch { preferencesRepository.setCustomRunConfig(clampedMeters, useGps, clampedTimeSec) }
        if (snap.status == StopwatchStatus.COMPLETED) {
            engine.reset()
            gpsRunTracker.reset()
        }
        if (engine.selectDistance(SprintDistance.CUSTOM)) {
            startSequenceRunner.clearPerRunOverride()
            emitHaptic(strong = false)
            playUiClickSound()
            telemetryBridge.resetPaceTracking()
            _state.update {
                StopwatchSessionLogic.applyCustomRunSelected(
                    it, clampedMeters, clampedTimeSec, useGps, settings.value.sprintStartSequenceEnabled
                )
            }
            sideEffects.applyGpsMode(useGps)
            sideEffects.updateWidgets()
        }
    }

    fun cycleDistanceFromWidget() {
        val snap = engine.snapshot()
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED || startSequenceRunner.isCountingDown) return
        selectDistance(StopwatchSessionLogic.nextCycleDistance(snap.distance))
    }

    fun toggleRunStartSequenceEnabled() = startSequenceRunner.togglePerRunEnabled()
    fun syncSprintStartSequenceIfReady(enabled: Boolean) = startSequenceRunner.syncIfReady(enabled)
    fun cancelStartSequence(fromVolume: Boolean = false): Boolean = startSequenceRunner.cancel(fromVolume)

    fun startOrResume(fromVolume: Boolean = false) {
        if (startSequenceRunner.isCountingDown) return
        when (engine.snapshot().status) {
            StopwatchStatus.READY -> beginReadyRun(fromVolume)
            StopwatchStatus.PAUSED -> resumeSession(fromVolume)
            StopwatchStatus.COMPLETED -> {
                engine.reset()
                gpsRunTracker.reset()
                beginReadyRun(fromVolume)
            }
            StopwatchStatus.RUNNING -> Unit
        }
    }

    fun startOrResumeFromUi() {
        if (startSequenceRunner.isCountingDown) return
        when (engine.snapshot().status) {
            StopwatchStatus.READY -> beginReadyRun(fromVolume = false)
            StopwatchStatus.PAUSED -> resumeSession(fromVolume = false)
            StopwatchStatus.RUNNING, StopwatchStatus.COMPLETED -> Unit
        }
    }

    fun pause(fromVolume: Boolean = false) {
        if (engine.snapshot().status == StopwatchStatus.RUNNING) {
            pauseSession(fromVolume, autoPaused = false)
        }
    }

    fun requestStop(fromVolume: Boolean = false, respectConfirmation: Boolean = true): Job? {
        val status = engine.snapshot().status
        if (status != StopwatchStatus.RUNNING && status != StopwatchStatus.PAUSED) return null
        val shouldOpenFinishSheet = when {
            !respectConfirmation -> false
            !fromVolume -> true
            else -> settings.value.stopConfirmation
        }
        return if (shouldOpenFinishSheet) {
            if (status == StopwatchStatus.RUNNING) pauseSession(fromVolume = false, autoPaused = false)
            _state.update { it.copy(pendingStopConfirmation = true) }
            null
        } else {
            finalizeStop(fromVolume = fromVolume)
        }
    }

    fun confirmStop(notes: String? = null) {
        _state.update { it.copy(pendingStopConfirmation = false) }
        finalizeStop(fromVolume = false, notes = notes)
    }

    fun dismissStopConfirmation() { _state.update { it.copy(pendingStopConfirmation = false) } }

    fun requestNewRun() {
        if (startSequenceRunner.isCountingDown) {
            cancelStartSequence(fromVolume = false)
            return
        }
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

    fun dismissDiscardDialog() { _state.update { it.copy(pendingDiscardConfirmation = false) } }

    fun saveInterruptedSession() {
        val snapshot = _state.value.interruptedSession ?: return
        _state.update { it.copy(interruptedSession = null) }
        sideEffects.saveInterruptedSession(
            snapshot = snapshot,
            fallbackCustomTargetMeters = _state.value.customTargetMeters,
            fallbackCustomTargetTimeSeconds = _state.value.customTargetTimeSeconds
        )
    }

    fun resumeInterruptedSession() {
        val snapshot = _state.value.interruptedSession ?: return
        val hasSnapshotGoal = snapshot.customTargetMeters > 0 || snapshot.customTargetTimeSeconds > 0
        val restoredTargetMeters = if (snapshot.distance == SprintDistance.CUSTOM && hasSnapshotGoal) {
            snapshot.customTargetMeters
        } else {
            _state.value.customTargetMeters
        }
        val restoredTargetTimeSec = if (snapshot.distance == SprintDistance.CUSTOM && hasSnapshotGoal) {
            snapshot.customTargetTimeSeconds
        } else {
            _state.value.customTargetTimeSeconds
        }
        val restoredCustomGps = if (snapshot.distance == SprintDistance.CUSTOM && hasSnapshotGoal) {
            snapshot.customGpsEnabled
        } else {
            _state.value.customGpsEnabled
        }
        engine.restorePaused(snapshot.distance, snapshot.elapsedMs)
        _state.update {
            it.copy(
                interruptedSession = null,
                status = StopwatchStatus.PAUSED,
                selectedDistance = snapshot.distance,
                elapsedMs = snapshot.elapsedMs,
                customTargetMeters = restoredTargetMeters,
                customTargetTimeSeconds = restoredTargetTimeSec,
                customGpsEnabled = restoredCustomGps,
                lastCompletedIsPersonalBest = false
            )
        }
        if (StopwatchSessionLogic.isGpsEnabledFor(snapshot.distance, restoredCustomGps)) {
            gpsRunTracker.startNewSession()
            if (snapshot.distanceCm > 0L) {
                gpsRunTracker.restoreAccumulatedDistanceCm(snapshot.distanceCm)
            }
            gpsRunTracker.pauseSession(monitorForAutoResume = false)
        }
        sideEffects.restoreInterruptedCheckpoint(snapshot)
    }

    fun onAppBackgrounded() {
        val status = engine.snapshot().status
        if ((status == StopwatchStatus.READY || status == StopwatchStatus.COMPLETED) &&
            !startSequenceRunner.isCountingDown
        ) {
            sideEffects.pausePassiveSensorsForBackground()
        }
    }

    fun onAppForegrounded() {
        DailyHealthSyncScheduler.scheduleDailySyncAt11Pm(appContext)
        offlineMapRepository.refreshNetworkState()
        val status = engine.snapshot().status
        if ((status == StopwatchStatus.READY || status == StopwatchStatus.COMPLETED) &&
            isCurrentSessionGpsTracked()
        ) {
            sideEffects.ensureGpsUpdatesStarted(passive = true)
        }
    }

    fun discardInterruptedSession() {
        _state.update { it.copy(interruptedSession = null) }
        sideEffects.clearCheckpointAsync()
    }

    fun syncDefaultDistanceIfReady(distance: SprintDistance) {
        if (engine.snapshot().status == StopwatchStatus.READY && !startSequenceRunner.isCountingDown) {
            startSequenceRunner.clearPerRunOverride()
            engine.selectDistance(distance)
            _state.update {
                it.copy(
                    selectedDistance = distance,
                    sprintStartSequenceEnabled = settings.value.sprintStartSequenceEnabled && distance.supportsStartSequence,
                    startSequencePhase = StartSequencePhase.NONE,
                    targetReached = false,
                    autoPausedByInactivity = false
                )
            }
            sideEffects.applyGpsMode(
                StopwatchSessionLogic.isGpsEnabledFor(distance, _state.value.customGpsEnabled)
            )
            sideEffects.updateWidgets()
        }
    }

    fun stopAudio() = sideEffects.stopAudio()
    fun playPreviewTick(volume: Float) = sideEffects.playPreviewTick(volume)
    fun playStretchTransitionSound() = sideEffects.playStretchTransitionSound(settings.value)
    fun playFinishFanfareSound() = sideEffects.playFinishFanfareSound(settings.value)
    fun playExerciseStartCue(voiceText: String) = sideEffects.playExerciseStartCue(settings.value, voiceText)
    fun speakExerciseCue(voiceText: String) = sideEffects.speakExerciseCue(settings.value, voiceText)
    fun playExerciseCountdown(secondsLeft: Int) = sideEffects.playExerciseCountdown(settings.value, secondsLeft)
    fun stopVoiceCoach() = sideEffects.stopVoiceCoach()
    fun playUiClickSound() = sideEffects.playUiClickSound(settings.value)

    private fun beginReadyRun(fromVolume: Boolean) {
        val snap = engine.snapshot()
        if (snap.status != StopwatchStatus.READY || startSequenceRunner.isCountingDown) return
        if (!startSequenceRunner.isEffectiveFor(snap.distance)) {
            startSession(fromVolume = fromVolume, playDefaultStartCue = true)
            return
        }
        startSequenceRunner.start(fromVolume = fromVolume, marksPauseSec = settings.value.sprintStartMarksPauseSec)
    }

    private fun startSession(fromVolume: Boolean, playDefaultStartCue: Boolean = true) {
        if (!engine.start()) return
        emitHaptic(HapticPattern.START_DOUBLE)
        val snap = engine.snapshot()
        val useGps = StopwatchSessionLogic.isGpsEnabledFor(snap.distance, _state.value.customGpsEnabled)
        telemetryBridge.resetAllTracking()
        sideEffects.onRunStarted(useGps)
        _state.update { StopwatchSessionLogic.applyRunStarted(it, snap.distance) }
        if (fromVolume) showVolumeBanner(VolumeBannerType.STARTED)
        if (playDefaultStartCue) sideEffects.playStartCue(settings.value, useGps, "Run started")
        startLoops()
        persistActiveCheckpoint(snap.distance, 0L, isRunning = true)
        sideEffects.updateWidgets()
    }

    private fun pauseSession(fromVolume: Boolean, autoPaused: Boolean) {
        if (!engine.pause()) return
        emitHaptic(HapticPattern.PAUSE_SINGLE)
        stopLoops()
        val snap = engine.snapshot()
        val gpsTracked = StopwatchSessionLogic.isGpsEnabledFor(snap.distance, _state.value.customGpsEnabled)
        sideEffects.playPauseCue(settings.value, gpsTracked, autoPaused)
        val monitorForAutoResume = autoPaused && gpsTracked && settings.value.autoPauseEnabled
        sideEffects.onRunPaused(gpsTracked, monitorForAutoResume)
        _state.update { StopwatchSessionLogic.applyRunPaused(it, snap.elapsedMs, autoPaused) }
        when {
            autoPaused -> showVolumeBanner(VolumeBannerType.AUTO_PAUSED)
            fromVolume -> showVolumeBanner(VolumeBannerType.PAUSED)
        }
        persistActiveCheckpoint(snap.distance, snap.elapsedMs, isRunning = false)
        sideEffects.updateWidgets()
    }

    private fun resumeSession(fromVolume: Boolean, autoResumed: Boolean = false) {
        if (!engine.resume()) return
        emitHaptic(HapticPattern.START_DOUBLE)
        val snap = engine.snapshot()
        val gpsTracked = StopwatchSessionLogic.isGpsEnabledFor(snap.distance, _state.value.customGpsEnabled)
        sideEffects.onRunResumed(gpsTracked)
        _state.update { StopwatchSessionLogic.applyRunResumed(it, snap.elapsedMs) }
        when {
            autoResumed -> showVolumeBanner(VolumeBannerType.AUTO_RESUMED)
            fromVolume -> showVolumeBanner(VolumeBannerType.RESUMED)
        }
        sideEffects.playStartCue(settings.value, gpsTracked, if (autoResumed) "Auto resumed" else "Resumed")
        startLoops()
        persistActiveCheckpoint(snap.distance, snap.elapsedMs, isRunning = true)
        sideEffects.updateWidgets()
    }

    private fun finalizeStop(fromVolume: Boolean, notes: String? = null): Job? {
        val finalMs = engine.stop() ?: return null
        stopLoops()
        val distance = engine.snapshot().distance
        val useGps = StopwatchSessionLogic.isGpsEnabledFor(distance, _state.value.customGpsEnabled)
        val finalGps = sideEffects.onRunStopped(useGps)
        emitHaptic(HapticPattern.FINISH_CELEBRATE)
        sideEffects.playFinishFanfareSound(settings.value)
        if (useGps) sideEffects.speakExerciseCue(settings.value, "Run complete")
        _state.update { StopwatchSessionLogic.applyRunStopped(it, finalMs) }
        if (fromVolume) showVolumeBanner(VolumeBannerType.STOPPED)
        sideEffects.updateWidgets()

        val targetMetersToSave = if (distance == SprintDistance.CUSTOM) _state.value.customTargetMeters else 0
        val targetTimeSecToSave = if (distance == SprintDistance.CUSTOM) _state.value.customTargetTimeSeconds else 0
        return scope.launch {
            val isNewBest = sideEffects.persistAndSyncCompletedRun(
                distance = distance,
                useGps = useGps,
                targetMetersToSave = targetMetersToSave,
                targetTimeSecondsToSave = targetTimeSecToSave,
                finalMs = finalMs,
                finalGps = finalGps,
                notes = notes
            )
            _state.update { current ->
                if (current.status == StopwatchStatus.COMPLETED && current.elapsedMs == finalMs) {
                    current.copy(lastCompletedIsPersonalBest = isNewBest)
                } else {
                    current
                }
            }
            sideEffects.updateWidgets()
        }
    }

    private fun performReset() {
        startSequenceRunner.cancelSilent()
        stopLoops()
        engine.reset()
        telemetryBridge.resetAllTracking()
        sideEffects.onRunReset(isCurrentSessionGpsTracked())
        emitHaptic(strong = false)
        playUiClickSound()
        _state.update { StopwatchSessionLogic.applyReset(it, settings.value.sprintStartSequenceEnabled) }
    }

    private fun persistActiveCheckpoint(distance: SprintDistance, accumulatedMs: Long, isRunning: Boolean) {
        val ui = _state.value
        val distCm = if (StopwatchSessionLogic.isGpsEnabledFor(distance, ui.customGpsEnabled)) {
            gpsTelemetry.value.exactDistanceCm
        } else {
            0L
        }
        sideEffects.persistCheckpoint(
            distance = distance,
            accumulatedMs = accumulatedMs,
            isRunning = isRunning,
            customTargetMeters = ui.customTargetMeters,
            customTargetTimeSeconds = ui.customTargetTimeSeconds,
            customGpsEnabled = ui.customGpsEnabled,
            distanceCm = distCm
        )
    }

    private fun startLoops() {
        timerLoopJob?.cancel()
        timerLoopJob = scope.launch {
            var lastIdleCheckAtMs = clock.elapsedMillis()
            var lastCheckpointAtMs = lastIdleCheckAtMs
            while (isActive) {
                val currentMs = engine.currentElapsedMs()
                _state.update { if (it.status == StopwatchStatus.RUNNING) it.copy(elapsedMs = currentMs) else it }
                val nowRealtime = clock.elapsedMillis()
                if (nowRealtime - lastIdleCheckAtMs >= 500L) {
                    lastIdleCheckAtMs = nowRealtime
                    val snap = engine.snapshot()
                    if (snap.status == StopwatchStatus.RUNNING) {
                        val ui = _state.value
                        if (StopwatchSessionLogic.isGpsEnabledFor(snap.distance, ui.customGpsEnabled)) {
                            val telemetry = if (settings.value.autoPauseEnabled) {
                                gpsRunTracker.advanceStationaryClockIfIdle(System.currentTimeMillis())
                            } else {
                                gpsTelemetry.value
                            }
                            telemetryBridge.checkTelemetryMilestonesAndAutoPause(
                                telemetry = telemetry,
                                distance = snap.distance,
                                elapsedRunMs = currentMs
                            )
                        } else if (snap.distance == SprintDistance.CUSTOM) {
                            telemetryBridge.checkTelemetryMilestonesAndAutoPause(
                                telemetry = gpsTelemetry.value,
                                distance = snap.distance,
                                elapsedRunMs = currentMs
                            )
                        }
                    }
                }
                if (nowRealtime - lastCheckpointAtMs >= 15_000L) {
                    lastCheckpointAtMs = nowRealtime
                    val snap = engine.snapshot()
                    if (snap.status == StopwatchStatus.RUNNING) {
                        persistActiveCheckpoint(snap.distance, currentMs, isRunning = true)
                    }
                }
                val loopDelayMs = if (settings.value.showCentiseconds) 10L else 100L
                delay(loopDelayMs)
            }
        }
    }

    private fun stopLoops() {
        timerLoopJob?.cancel()
        timerLoopJob = null
        sideEffects.stopTicksOnly()
    }

    private fun showVolumeBanner(type: VolumeBannerType) {
        bannerJob?.cancel()
        val id = clock.elapsedNanos()
        _state.update { it.copy(volumeBanner = VolumeBannerMessage(id = id, type = type)) }
        bannerJob = scope.launch {
            delay(2500L)
            _state.update { current -> if (current.volumeBanner?.id == id) current.copy(volumeBanner = null) else current }
        }
    }

    private fun emitHaptic(pattern: HapticPattern) {
        if (settings.value.hapticFeedbackEnabled) _feedbackEvents.tryEmit(UiFeedbackEvent.Haptic(pattern))
    }

    private fun emitHaptic(strong: Boolean) = emitHaptic(if (strong) HapticPattern.START_DOUBLE else HapticPattern.TAP)
}
