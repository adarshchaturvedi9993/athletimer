package com.luckydev.athletimer.engine

import android.content.Context
import android.os.SystemClock
import com.luckydev.athletimer.audio.TickSoundPlayer
import com.luckydev.athletimer.audio.VoiceCoach
import com.luckydev.athletimer.data.local.PreferencesRepository
import com.luckydev.athletimer.data.repository.HistoryRepository
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.location.BackgroundPowerHelper
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.location.GpsSample
import com.luckydev.athletimer.location.LocationTrackingClient
import com.luckydev.athletimer.location.MotionSensorClient
import com.luckydev.athletimer.location.RunTrackingService
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.map.OfflineSatelliteTileRepository
import com.luckydev.athletimer.map.TileLookupResult
import com.luckydev.athletimer.share.SocialShareDispatcher
import com.luckydev.athletimer.ui.HapticPattern
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.TargetPaceStatus
import com.luckydev.athletimer.ui.UiFeedbackEvent
import com.luckydev.athletimer.ui.VolumeBannerMessage
import com.luckydev.athletimer.ui.VolumeBannerType
import com.luckydev.athletimer.widget.WidgetUpdater
import kotlin.math.roundToInt
import kotlinx.coroutines.withContext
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
    private val voiceCoach: VoiceCoach,
    private val offlineMapRepository: OfflineSatelliteTileRepository = OfflineSatelliteTileRepository(appContext),
    private val healthConnectManager: HealthConnectManager = HealthConnectManager(appContext)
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
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings()
        )

    private val _backgroundReadiness = MutableStateFlow(BackgroundPowerHelper.readState(appContext))
    val backgroundReadiness: StateFlow<BackgroundReadinessState> = _backgroundReadiness.asStateFlow()

    private val locationClient = LocationTrackingClient(
        context = appContext,
        onSample = { sample -> handleLocationSample(sample) },
        onMapSeed = { lat, lon ->
            gpsRunTracker.onMapSeedCoordinate(lat, lon)
            offlineMapRepository.updateCurrentCoordinate(lat, lon)
        }
    )

    private val motionSensorClient = MotionSensorClient(
        context = appContext,
        onMotionSample = { mag, dtSec, ts -> handleMotionSample(mag, dtSec, ts) },
        onHardwareStep = { handleHardwareStep(System.currentTimeMillis()) },
        onCompassHeading = { azimuthDeg -> gpsRunTracker.onCompassHeading(azimuthDeg) }
    )

    private var timerLoopJob: Job? = null
    private var tickLoopJob: Job? = null
    private var bannerJob: Job? = null
    private var lastWidgetMetersBroadcast = -1
    private var lastAnnouncedKm = 0
    private var lastPaceStatus = TargetPaceStatus.NONE
    private var lastOnPaceAlertAtMs = 0L
    private var lastSlowerAlertAtMs = 0L

    init {
        scope.launch {
            val initialSettings = preferencesRepository.getInitialSettings()
            offlineMapRepository.setAutoDownloadEnabled(initialSettings.autoDownloadOfflineMap)
            engine.selectDistance(initialSettings.defaultDistance)
            val interrupted = preferencesRepository.readInterruptedSession(SystemClock.elapsedRealtime())
            gpsRunTracker.setPermissionState(locationClient.hasLocationPermission())
            gpsRunTracker.setSensorFusionActive(motionSensorClient.isAvailable())
            _state.update {
                it.copy(
                    selectedDistance = initialSettings.defaultDistance,
                    customTargetMeters = initialSettings.customTargetMeters,
                    customTargetTimeSeconds = initialSettings.customTargetTimeSeconds,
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
        scope.launch {
            settings.collect { cfg ->
                offlineMapRepository.setAutoDownloadEnabled(cfg.autoDownloadOfflineMap)
                if (!cfg.autoPauseEnabled &&
                    engine.snapshot().status == StopwatchStatus.PAUSED &&
                    _state.value.autoPausedByInactivity
                ) {
                    motionSensorClient.stop()
                    gpsRunTracker.pauseSession(monitorForAutoResume = false)
                    _state.update { it.copy(autoPausedByInactivity = false) }
                    if (isCurrentSessionGpsTracked() && locationClient.hasLocationPermission()) {
                        RunTrackingService.startOrUpdate(appContext)
                    }
                }
            }
        }
        scope.launch {
            gpsTelemetry.collect { telemetry ->
                if (telemetry.currentLatitude != null && telemetry.currentLongitude != null) {
                    offlineMapRepository.updateCurrentCoordinate(
                        telemetry.currentLatitude,
                        telemetry.currentLongitude
                    )
                }
            }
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
        _backgroundReadiness.value = BackgroundPowerHelper.readState(appContext)
        offlineMapRepository.refreshNetworkState()
        if (granted && isCurrentSessionGpsTracked()) {
            ensureGpsUpdatesStarted()
        }
    }

    fun refreshBackgroundReadiness() {
        _backgroundReadiness.value = BackgroundPowerHelper.readState(appContext)
        gpsRunTracker.setPermissionState(locationClient.hasLocationPermission())
        offlineMapRepository.refreshNetworkState()
        healthConnectManager.refreshStatus()
    }

    fun refreshHealthConnectStatus() {
        healthConnectManager.refreshStatus()
    }

    fun syncAllHistoryToHealthConnect(sessions: List<StopwatchSession>) {
        healthConnectManager.syncAllHistoryAsync(sessions)
    }

    fun logHydrationMl(amountMl: Int): kotlinx.coroutines.Job {
        val clampedMl = amountMl.coerceIn(50, 5_000)
        val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val job = scope.launch {
            preferencesRepository.addTodayLocalHydrationMl(clampedMl, todayIso)
            WidgetUpdater.updateAll(appContext)
        }
        healthConnectManager.logHydrationMlAsync(clampedMl)
        return job
    }

    fun logWeightKg(weightKg: Double) {
        healthConnectManager.logWeightKgAsync(weightKg)
    }

    fun openHealthConnectSettings(context: Context) {
        healthConnectManager.openHealthConnectSettingsOrInstall(context)
    }

    fun download10KmOfflineMap(forceRefresh: Boolean = false) {
        val telemetry = gpsTelemetry.value
        offlineMapRepository.download10KmRadius(
            centerLat = telemetry.currentLatitude ?: offlineMapState.value.centerLatitude,
            centerLon = telemetry.currentLongitude ?: offlineMapState.value.centerLongitude,
            forceRefresh = forceRefresh
        )
    }

    fun cancelOfflineMapDownload() {
        offlineMapRepository.cancelDownload()
    }

    fun clearOfflineMapCache() {
        offlineMapRepository.clearCache()
    }

    suspend fun deleteAllUserData() {
        stopLoops()
        bannerJob?.cancel()
        bannerJob = null
        motionSensorClient.stop()
        motionSensorClient.stopCompass()
        locationClient.stopUpdates()
        RunTrackingService.stop(appContext)
        stopAudio()

        engine.reset()
        engine.selectDistance(SprintDistance.D100M)
        gpsRunTracker.reset()
        gpsRunTracker.setPermissionState(locationClient.hasLocationPermission())
        gpsRunTracker.setSensorFusionActive(motionSensorClient.isAvailable())
        lastWidgetMetersBroadcast = -1
        lastAnnouncedKm = 0
        resetPaceTracking()

        withContext(Dispatchers.IO) {
            historyRepository.clearAllHistory()
            preferencesRepository.clearAll()
            offlineMapRepository.clearCacheAndWait()
            SocialShareDispatcher.clearSavedShareFiles(appContext)
        }

        _state.value = StopwatchUiState()
        _backgroundReadiness.value = BackgroundPowerHelper.readState(appContext)
        WidgetUpdater.updateAll(appContext)
    }

    fun lookupSatelliteTile(z: Int, x: Int, y: Int): TileLookupResult? {
        return offlineMapRepository.lookupCachedTileOrParent(z, x, y)
    }

    fun ensureGpsUpdatesStarted() {
        val granted = locationClient.hasLocationPermission()
        gpsRunTracker.setPermissionState(granted)
        motionSensorClient.startCompass()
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
            resetPaceTracking()
            _state.update {
                it.copy(
                    status = StopwatchStatus.READY,
                    selectedDistance = distance,
                    elapsedMs = 0L,
                    targetPaceStatus = TargetPaceStatus.NONE,
                    paceDeltaSecPerKm = 0,
                    targetReached = false,
                    autoPausedByInactivity = false,
                    lastCompletedIsPersonalBest = false
                )
            }
            if (isGpsEnabledFor(distance)) {
                ensureGpsUpdatesStarted()
            } else {
                locationClient.stopUpdates()
                motionSensorClient.stopCompass()
                gpsRunTracker.reset()
            }
            WidgetUpdater.updateAll(appContext)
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
            if (lockedMessage != null) {
                _feedbackEvents.tryEmit(UiFeedbackEvent.ShowMessage(lockedMessage))
            }
            return
        }
        val clampedMeters = targetMeters.coerceIn(1, 100_000)
        val clampedTimeSec = targetTimeSeconds.coerceIn(0, 86_400)
        scope.launch {
            preferencesRepository.setCustomRunConfig(clampedMeters, useGps, clampedTimeSec)
        }
        if (snap.status == StopwatchStatus.COMPLETED) {
            engine.reset()
            gpsRunTracker.reset()
        }
        if (engine.selectDistance(SprintDistance.CUSTOM)) {
            emitHaptic(strong = false)
            playUiClickSound()
            resetPaceTracking()
            _state.update {
                it.copy(
                    status = StopwatchStatus.READY,
                    selectedDistance = SprintDistance.CUSTOM,
                    customTargetMeters = clampedMeters,
                    customTargetTimeSeconds = clampedTimeSec,
                    customGpsEnabled = useGps,
                    targetPaceStatus = TargetPaceStatus.NONE,
                    paceDeltaSecPerKm = 0,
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
                motionSensorClient.stopCompass()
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

    fun requestStop(fromVolume: Boolean = false, respectConfirmation: Boolean = true): kotlinx.coroutines.Job? {
        val status = engine.snapshot().status
        if (status != StopwatchStatus.RUNNING && status != StopwatchStatus.PAUSED) return null

        return if (respectConfirmation && settings.value.stopConfirmation) {
            if (status == StopwatchStatus.RUNNING) {
                pauseSession(fromVolume = false, autoPaused = false)
            }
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
                motionSensorClient.stopCompass()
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
        tickSoundPlayer.playFinishFanfare(volume)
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

    private fun handleHardwareStep(timestampMs: Long) {
        val snap = engine.snapshot()
        if (!isGpsEnabledFor(snap.distance)) return
        gpsRunTracker.onHardwareStepSample(timestampMs)
        if (snap.status == StopwatchStatus.PAUSED && shouldTriggerAutoResume()) {
            val updated = gpsRunTracker.snapshot()
            if (updated.shouldAutoResume) {
                resumeSession(fromVolume = false, autoResumed = true)
            }
        }
    }

    private fun handleLocationSample(sample: GpsSample) {
        val snap = engine.snapshot()
        if (!isGpsEnabledFor(snap.distance)) return

        when {
            snap.status == StopwatchStatus.RUNNING -> {
                val elapsedRunMs = engine.currentElapsedMs()
                val updated = gpsRunTracker.onActiveSample(sample, elapsedRunMs)
                checkTelemetryMilestonesAndAutoPause(updated, snap.distance, elapsedRunMs)
            }
            snap.status == StopwatchStatus.PAUSED && shouldTriggerAutoResume() -> {
                val updated = gpsRunTracker.onPausedGpsSample(sample)
                if (updated.shouldAutoResume) {
                    resumeSession(fromVolume = false, autoResumed = true)
                }
            }
            else -> {
                gpsRunTracker.onPassiveSignalSample(sample)
            }
        }
    }

    private fun handleMotionSample(linearMagMps2: Float, dtSec: Double, timestampMs: Long) {
        val snap = engine.snapshot()
        if (!isGpsEnabledFor(snap.distance)) return

        if (snap.status == StopwatchStatus.RUNNING) {
            val elapsedRunMs = engine.currentElapsedMs()
            val updated = gpsRunTracker.onMotionSample(linearMagMps2, dtSec, timestampMs, elapsedRunMs)
            checkTelemetryMilestonesAndAutoPause(updated, snap.distance, elapsedRunMs)
        } else if (snap.status == StopwatchStatus.PAUSED && shouldTriggerAutoResume()) {
            val updated = gpsRunTracker.onMotionSample(linearMagMps2, dtSec, timestampMs, snap.elapsedMs)
            if (updated.shouldAutoResume) {
                resumeSession(fromVolume = false, autoResumed = true)
            }
        }
    }

    private fun shouldTriggerAutoResume(): Boolean {
        val ui = _state.value
        return ui.autoPausedByInactivity &&
            settings.value.autoPauseEnabled &&
            !ui.pendingStopConfirmation &&
            !ui.pendingDiscardConfirmation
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

        // Custom Distance + Target Time live pace comparison & distinct haptic feedback
        if (distance == SprintDistance.CUSTOM && currentUi.customGpsEnabled) {
            val evaluation = TargetPaceEvaluator.evaluate(
                targetMeters = currentUi.customTargetMeters,
                targetTimeSeconds = currentUi.customTargetTimeSeconds,
                elapsedRunMs = elapsedRunMs,
                exactMeters = telemetry.exactMeters,
                currentPaceSecPerKm = telemetry.currentPaceSecPerKm,
                avgPaceSecPerKm = telemetry.avgPaceSecPerKm,
                previousStatus = lastPaceStatus,
                lastOnPaceAlertAtMs = lastOnPaceAlertAtMs,
                lastSlowerAlertAtMs = lastSlowerAlertAtMs,
                nowRealtimeMs = SystemClock.elapsedRealtime()
            )
            if (evaluation != null) {
                if (evaluation.status != currentUi.targetPaceStatus ||
                    evaluation.deltaSecPerKm != currentUi.paceDeltaSecPerKm
                ) {
                    _state.update {
                        it.copy(
                            targetPaceStatus = evaluation.status,
                            paceDeltaSecPerKm = evaluation.deltaSecPerKm
                        )
                    }
                }
                lastOnPaceAlertAtMs = evaluation.updatedOnPaceAlertAtMs
                lastSlowerAlertAtMs = evaluation.updatedSlowerAlertAtMs
                evaluation.hapticToEmit?.let { pattern ->
                    emitHaptic(pattern)
                    if (settings.value.tickSoundEnabled) {
                        when (pattern) {
                            HapticPattern.PACE_ON_TARGET ->
                                tickSoundPlayer.playPaceGoodCue(settings.value.tickVolume.gain)
                            HapticPattern.PACE_SLOWER_ALERT ->
                                tickSoundPlayer.playPaceSlowCue(settings.value.tickVolume.gain)
                            else -> Unit
                        }
                    }
                }
                evaluation.voiceCue?.let { cue ->
                    if (settings.value.voiceCoachEnabled) {
                        voiceCoach.speakCue(cue, flush = true)
                    }
                }
                lastPaceStatus = evaluation.status
            }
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
            !currentUi.pendingStopConfirmation &&
            !currentUi.pendingDiscardConfirmation &&
            elapsedRunMs >= AUTO_PAUSE_THRESHOLD_MS &&
            telemetry.stationaryDurationMs >= AUTO_PAUSE_THRESHOLD_MS &&
            (telemetry.hasFix || telemetry.sensorFusionActive || motionSensorClient.isAvailable())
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
        resetPaceTracking()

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
            motionSensorClient.stopCompass()
        }

        _state.update {
            it.copy(
                status = StopwatchStatus.RUNNING,
                selectedDistance = snap.distance,
                elapsedMs = 0L,
                targetPaceStatus = TargetPaceStatus.NONE,
                paceDeltaSecPerKm = 0,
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
        val snap = engine.snapshot()
        val gpsTracked = isGpsEnabledFor(snap.distance)
        val monitorForAutoResume = autoPaused && gpsTracked && settings.value.autoPauseEnabled
        if (monitorForAutoResume) {
            motionSensorClient.start()
        } else {
            motionSensorClient.stop()
        }
        if (gpsTracked) {
            gpsRunTracker.pauseSession(monitorForAutoResume = monitorForAutoResume)
            ensureGpsUpdatesStarted()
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

    private fun resumeSession(fromVolume: Boolean, autoResumed: Boolean = false) {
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
        when {
            autoResumed -> showVolumeBanner(VolumeBannerType.AUTO_RESUMED)
            fromVolume -> showVolumeBanner(VolumeBannerType.RESUMED)
        }
        if (settings.value.tickSoundEnabled) {
            tickSoundPlayer.playStartWhistle(settings.value.tickVolume.gain)
        }
        if (settings.value.voiceCoachEnabled && isGpsEnabledFor(snap.distance)) {
            voiceCoach.speakCue(if (autoResumed) "Auto resumed" else "Resumed", flush = true)
        }
        startLoops(playImmediateTick = false)
        persistCheckpoint(accumulatedMs = snap.elapsedMs, isRunning = true)
        WidgetUpdater.updateAll(appContext)
    }

    private fun finalizeStop(fromVolume: Boolean): kotlinx.coroutines.Job? {
        stopLoops()
        motionSensorClient.stop()
        val finalMs = engine.stop() ?: return null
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

        return scope.launch {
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

            val nowTs = System.currentTimeMillis()
            val savedId = historyRepository.saveSession(
                distance = distance,
                elapsedTimeMs = finalMs,
                timestampMs = nowTs,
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
            healthConnectManager.syncSessionAsync(
                StopwatchSession(
                    id = savedId,
                    distance = distance,
                    elapsedTimeMs = finalMs,
                    sessionDate = "",
                    sessionTimestamp = nowTs,
                    createdAt = nowTs,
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
        resetPaceTracking()
        if (isCurrentSessionGpsTracked()) {
            ensureGpsUpdatesStarted()
        } else {
            locationClient.stopUpdates()
            motionSensorClient.stopCompass()
        }
        emitHaptic(strong = false)
        playUiClickSound()
        _state.update {
            it.copy(
                status = StopwatchStatus.READY,
                elapsedMs = 0L,
                targetPaceStatus = TargetPaceStatus.NONE,
                paceDeltaSecPerKm = 0,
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

    private fun resetPaceTracking() {
        lastPaceStatus = TargetPaceStatus.NONE
        lastOnPaceAlertAtMs = 0L
        lastSlowerAlertAtMs = 0L
    }

    private fun startLoops(@Suppress("UNUSED_PARAMETER") playImmediateTick: Boolean) {
        timerLoopJob?.cancel()
        tickLoopJob?.cancel()
        tickLoopJob = null

        timerLoopJob = scope.launch {
            var lastIdleCheckAtMs = SystemClock.elapsedRealtime()
            while (isActive) {
                val currentMs = engine.currentElapsedMs()
                _state.update { current ->
                    if (current.status == StopwatchStatus.RUNNING) {
                        current.copy(elapsedMs = currentMs)
                    } else {
                        current
                    }
                }
                val nowRealtime = SystemClock.elapsedRealtime()
                if (nowRealtime - lastIdleCheckAtMs >= 500L) {
                    lastIdleCheckAtMs = nowRealtime
                    val snap = engine.snapshot()
                    if (snap.status == StopwatchStatus.RUNNING &&
                        isGpsEnabledFor(snap.distance) &&
                        settings.value.autoPauseEnabled
                    ) {
                        val idleTelemetry = gpsRunTracker.advanceStationaryClockIfIdle(System.currentTimeMillis())
                        checkTelemetryMilestonesAndAutoPause(idleTelemetry, snap.distance, currentMs)
                    }
                }
                delay(16L)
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
