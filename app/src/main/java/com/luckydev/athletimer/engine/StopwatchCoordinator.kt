package com.luckydev.athletimer.engine

import android.content.Context
import com.luckydev.athletimer.audio.TickSoundPlayer
import com.luckydev.athletimer.audio.VoiceCoach
import com.luckydev.athletimer.data.local.UserPreferencesRepository
import com.luckydev.athletimer.data.repository.SessionHistoryRepository
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.map.MapVisualStyle
import com.luckydev.athletimer.map.OfflineMapRepository
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.ui.HapticPattern
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.UiFeedbackEvent
import com.luckydev.athletimer.ui.VolumeBannerMessage
import com.luckydev.athletimer.ui.VolumeBannerType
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
    private val clock: MonotonicClock = SystemMonotonicClock
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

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

    init {
        scope.launch {
            val initialSettings = preferencesRepository.getInitialSettings()
            offlineMapRepository.updateSettings(
                autoDownload = initialSettings.autoDownloadOfflineMap,
                radiusKm = initialSettings.offlineMapRadiusKm,
                wifiOnly = initialSettings.offlineMapWifiOnly,
                isDarkTheme = initialSettings.themeMode == ThemeMode.DARK,
                mapVisualStyle = initialSettings.mapVisualStyle
            )
            engine.selectDistance(initialSettings.defaultDistance)
            val interrupted = preferencesRepository.readInterruptedSession(clock.elapsedMillis())
            gpsRunTracker.setPermissionState(sideEffects.hasLocationPermission())
            gpsRunTracker.setSensorFusionActive(sideEffects.hasMotionSensor())
            _state.update { StopwatchSessionLogic.applyInitialLoad(it, initialSettings, interrupted) }
            if (StopwatchSessionLogic.isGpsEnabledFor(initialSettings.defaultDistance, initialSettings.customGpsEnabled)) {
                ensureGpsUpdatesStarted()
            }
            _isReady.value = true
            sideEffects.updateWidgets()
        }
        scope.launch {
            settings.collect { cfg ->
                offlineMapRepository.updateSettings(
                    autoDownload = cfg.autoDownloadOfflineMap,
                    radiusKm = cfg.offlineMapRadiusKm,
                    wifiOnly = cfg.offlineMapWifiOnly,
                    isDarkTheme = cfg.themeMode == ThemeMode.DARK,
                    mapVisualStyle = cfg.mapVisualStyle
                )
                if (!cfg.autoPauseEnabled &&
                    engine.snapshot().status == StopwatchStatus.PAUSED &&
                    _state.value.autoPausedByInactivity
                ) {
                    val useGps = isCurrentSessionGpsTracked()
                    sideEffects.motionSensorClient.stop()
                    gpsRunTracker.pauseSession(monitorForAutoResume = false)
                    _state.update { it.copy(autoPausedByInactivity = false) }
                    if (useGps && sideEffects.hasLocationPermission()) {
                        com.luckydev.athletimer.location.RunTrackingService.startOrUpdate(appContext)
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

    fun refreshLocationPermissionState() {
        val granted = sideEffects.hasLocationPermission()
        gpsRunTracker.setPermissionState(granted)
        _backgroundReadiness.value = sideEffects.readBackgroundReadiness()
        offlineMapRepository.refreshNetworkState()
        if (granted && isCurrentSessionGpsTracked()) ensureGpsUpdatesStarted()
    }

    fun refreshBackgroundReadiness() {
        _backgroundReadiness.value = sideEffects.readBackgroundReadiness()
        gpsRunTracker.setPermissionState(sideEffects.hasLocationPermission())
        offlineMapRepository.refreshNetworkState()
        healthConnectManager.refreshStatus()
    }

    fun refreshHealthConnectStatus() = healthConnectManager.refreshStatus()

    fun syncAllHistoryToHealthConnect(sessions: List<StopwatchSession>) =
        healthConnectManager.syncAllHistoryAsync(sessions)

    fun logHydrationMl(amountMl: Int): Job = sideEffects.logHydration(amountMl)

    fun logWeightKg(weightKg: Double) = healthConnectManager.logWeightKgAsync(weightKg)

    fun openHealthConnectSettings(context: Context) =
        healthConnectManager.openHealthConnectSettingsOrInstall(context)

    fun downloadOfflineMap(
        routePoints: List<RoutePoint> = gpsTelemetry.value.routePoints,
        isDarkTheme: Boolean = settings.value.themeMode == ThemeMode.DARK,
        visualStyle: MapVisualStyle = settings.value.mapVisualStyle
    ) {
        val telemetry = gpsTelemetry.value
        offlineMapRepository.downloadArea(
            centerLat = telemetry.currentLatitude ?: offlineMapState.value.centerLatitude,
            centerLon = telemetry.currentLongitude ?: offlineMapState.value.centerLongitude,
            routePoints = routePoints,
            radiusKm = settings.value.offlineMapRadiusKm,
            isDarkTheme = isDarkTheme,
            visualStyle = visualStyle
        )
    }

    fun deleteOfflineRegion(regionId: Long) = offlineMapRepository.deleteRegion(regionId)
    fun cancelOfflineMapDownload() = offlineMapRepository.cancelDownload()
    fun clearOfflineMapCache() = offlineMapRepository.clearCache()
    fun refreshOfflineRegions() = offlineMapRepository.refreshRegions()

    suspend fun deleteAllUserData() {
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

    fun ensureGpsUpdatesStarted() = sideEffects.ensureGpsUpdatesStarted()

    fun selectDistance(distance: SprintDistance, lockedMessage: String? = null) {
        val snap = engine.snapshot()
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) {
            if (lockedMessage != null) _feedbackEvents.tryEmit(UiFeedbackEvent.ShowMessage(lockedMessage))
            return
        }
        if (snap.status == StopwatchStatus.COMPLETED) {
            engine.reset()
            gpsRunTracker.reset()
        }
        if (engine.selectDistance(distance)) {
            emitHaptic(strong = false)
            playUiClickSound()
            telemetryBridge.resetPaceTracking()
            _state.update { StopwatchSessionLogic.applyDistanceSelected(it, distance) }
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
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) {
            if (lockedMessage != null) _feedbackEvents.tryEmit(UiFeedbackEvent.ShowMessage(lockedMessage))
            return
        }
        val clampedMeters = StopwatchSessionLogic.clampCustomTargetMeters(targetMeters)
        val clampedTimeSec = StopwatchSessionLogic.clampCustomTargetTimeSeconds(targetTimeSeconds)
        scope.launch { preferencesRepository.setCustomRunConfig(clampedMeters, useGps, clampedTimeSec) }
        if (snap.status == StopwatchStatus.COMPLETED) {
            engine.reset()
            gpsRunTracker.reset()
        }
        if (engine.selectDistance(SprintDistance.CUSTOM)) {
            emitHaptic(strong = false)
            playUiClickSound()
            telemetryBridge.resetPaceTracking()
            _state.update { StopwatchSessionLogic.applyCustomRunSelected(it, clampedMeters, clampedTimeSec, useGps) }
            sideEffects.applyGpsMode(useGps)
            sideEffects.updateWidgets()
        }
    }

    fun cycleDistanceFromWidget() {
        val snap = engine.snapshot()
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) return
        selectDistance(StopwatchSessionLogic.nextCycleDistance(snap.distance))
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

    fun requestStop(fromVolume: Boolean = false, respectConfirmation: Boolean = true): Job? {
        val status = engine.snapshot().status
        if (status != StopwatchStatus.RUNNING && status != StopwatchStatus.PAUSED) return null
        return if (respectConfirmation && settings.value.stopConfirmation) {
            if (status == StopwatchStatus.RUNNING) pauseSession(fromVolume = false, autoPaused = false)
            _state.update { it.copy(pendingStopConfirmation = true) }
            null
        } else {
            finalizeStop(fromVolume = fromVolume)
        }
    }

    fun confirmStop() {
        _state.update { it.copy(pendingStopConfirmation = false) }
        finalizeStop(fromVolume = false)
    }

    fun dismissStopConfirmation() { _state.update { it.copy(pendingStopConfirmation = false) } }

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

    fun dismissDiscardDialog() { _state.update { it.copy(pendingDiscardConfirmation = false) } }

    fun saveInterruptedSession() {
        val snapshot = _state.value.interruptedSession ?: return
        _state.update { it.copy(interruptedSession = null) }
        sideEffects.saveInterruptedSession(snapshot, _state.value.customTargetMeters)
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
        if (StopwatchSessionLogic.isGpsEnabledFor(snapshot.distance, _state.value.customGpsEnabled)) {
            gpsRunTracker.startNewSession()
            gpsRunTracker.pauseSession()
            ensureGpsUpdatesStarted()
        }
        sideEffects.restoreInterruptedCheckpoint(snapshot)
    }

    fun discardInterruptedSession() {
        _state.update { it.copy(interruptedSession = null) }
        sideEffects.clearCheckpointAsync()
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

    private fun startSession(fromVolume: Boolean) {
        if (!engine.start()) return
        emitHaptic(HapticPattern.START_DOUBLE)
        val snap = engine.snapshot()
        val useGps = StopwatchSessionLogic.isGpsEnabledFor(snap.distance, _state.value.customGpsEnabled)
        telemetryBridge.resetAllTracking()
        sideEffects.onRunStarted(useGps)
        _state.update { StopwatchSessionLogic.applyRunStarted(it, snap.distance) }
        if (fromVolume) showVolumeBanner(VolumeBannerType.STARTED)
        sideEffects.playStartCue(settings.value, useGps, "Run started")
        startLoops()
        sideEffects.persistCheckpoint(snap.distance, 0L, true)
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
        sideEffects.persistCheckpoint(snap.distance, snap.elapsedMs, false)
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
        sideEffects.persistCheckpoint(snap.distance, snap.elapsedMs, true)
        sideEffects.updateWidgets()
    }

    private fun finalizeStop(fromVolume: Boolean): Job? {
        stopLoops()
        val finalMs = engine.stop() ?: return null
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
        return scope.launch {
            val isNewBest = sideEffects.persistAndSyncCompletedRun(
                distance = distance,
                useGps = useGps,
                targetMetersToSave = targetMetersToSave,
                finalMs = finalMs,
                finalGps = finalGps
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
        stopLoops()
        engine.reset()
        telemetryBridge.resetAllTracking()
        sideEffects.onRunReset(isCurrentSessionGpsTracked())
        emitHaptic(strong = false)
        playUiClickSound()
        _state.update { StopwatchSessionLogic.applyReset(it) }
    }

    private fun startLoops() {
        timerLoopJob?.cancel()
        timerLoopJob = scope.launch {
            var lastIdleCheckAtMs = clock.elapsedMillis()
            while (isActive) {
                val currentMs = engine.currentElapsedMs()
                _state.update { if (it.status == StopwatchStatus.RUNNING) it.copy(elapsedMs = currentMs) else it }
                val nowRealtime = clock.elapsedMillis()
                if (nowRealtime - lastIdleCheckAtMs >= 500L) {
                    lastIdleCheckAtMs = nowRealtime
                    val snap = engine.snapshot()
                    if (snap.status == StopwatchStatus.RUNNING &&
                        StopwatchSessionLogic.isGpsEnabledFor(snap.distance, _state.value.customGpsEnabled) &&
                        settings.value.autoPauseEnabled
                    ) {
                        telemetryBridge.checkTelemetryMilestonesAndAutoPause(
                            gpsRunTracker.advanceStationaryClockIfIdle(System.currentTimeMillis()),
                            snap.distance,
                            currentMs
                        )
                    }
                }
                delay(16L)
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
