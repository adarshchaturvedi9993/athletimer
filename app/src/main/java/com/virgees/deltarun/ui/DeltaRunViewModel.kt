package com.virgees.deltarun.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.virgees.deltarun.BuildConfig
import com.virgees.deltarun.config.DistributionChannel
import com.virgees.deltarun.data.local.UserPreferencesRepository
import com.virgees.deltarun.data.repository.SessionHistoryRepository
import com.virgees.deltarun.data.transfer.DataTransferController
import com.virgees.deltarun.data.transfer.DataTransferModalState
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.SessionLogMetadata
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.domain.model.ThemeMode
import com.virgees.deltarun.domain.model.TickVolume
import com.virgees.deltarun.engine.MonotonicClock
import com.virgees.deltarun.engine.StopwatchCoordinator
import com.virgees.deltarun.engine.SystemMonotonicClock
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.health.StatsTimeframe
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.location.isMandatoryRunSetupComplete
import com.virgees.deltarun.map.MapHeatmapOption
import com.virgees.deltarun.map.MapTerrainOption
import com.virgees.deltarun.map.MapTypeOption
import com.virgees.deltarun.map.MapVisualStyle
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.ui.legal.LegalConfig
import com.virgees.deltarun.update.GitHubReleaseInfo
import com.virgees.deltarun.update.GitHubUpdateChecker
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeltaRunViewModel(
    private val coordinator: StopwatchCoordinator,
    private val historyRepository: SessionHistoryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val clock: MonotonicClock = SystemMonotonicClock,
    private val distributionChannel: DistributionChannel = DistributionChannel.fromBuildConfig(),
    updateChecker: GitHubUpdateChecker = GitHubUpdateChecker(distributionChannel = distributionChannel),
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    val supportsSelfUpdateCheck: Boolean
        get() = distributionChannel.supportsSelfUpdateCheck

    private val dataTransfer = DataTransferController(
        scope = viewModelScope,
        historyRepository = historyRepository,
        preferencesRepository = preferencesRepository,
        ioDispatcher = ioDispatcher
    )

    val dataTransferState: StateFlow<DataTransferModalState> = dataTransfer.state

    val isAppReady: StateFlow<Boolean> = coordinator.isReady
    val stopwatchState: StateFlow<StopwatchUiState> = coordinator.state
    val gpsTelemetry: StateFlow<GpsRunTelemetry> = coordinator.gpsTelemetry
    val settings: StateFlow<AppSettings> = coordinator.settings
    val backgroundReadiness: StateFlow<BackgroundReadinessState> = coordinator.backgroundReadiness
    val offlineMapState: StateFlow<OfflineMapUiState> = coordinator.offlineMapState
    val healthConnectState: StateFlow<HealthConnectUiState> = coordinator.healthConnectState

    val unlockedProWidgets: StateFlow<Set<String>> =
        preferencesRepository.unlockedProWidgetsFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val unlockedShareTemplates: StateFlow<Set<String>> =
        preferencesRepository.unlockedShareTemplatesFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val syncedHealthConnectSessionIds: StateFlow<Set<String>> =
        preferencesRepository.syncedHealthConnectSessionIdsFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val todayLocalHydrationMl: StateFlow<Int> =
        preferencesRepository.todayLocalHydrationFlow
            .map { (dateIso, ml) ->
                val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                if (dateIso == todayIso) ml.coerceAtLeast(0) else 0
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val hasPromptedInitialPermissions: StateFlow<Boolean?> =
        preferencesRepository.hasPromptedInitialPermissionsFlow
            .map<Boolean, Boolean?> { it }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val hasPromptedHealthActivity: StateFlow<Boolean?> =
        preferencesRepository.hasPromptedHealthActivityFlow
            .map<Boolean, Boolean?> { it }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val hasPromptedVolumeMusicControl: StateFlow<Boolean?> =
        preferencesRepository.hasPromptedVolumeMusicControlFlow
            .map<Boolean, Boolean?> { it }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val acceptedLegalVersion: StateFlow<Int?> =
        preferencesRepository.acceptedLegalVersionFlow
            .map<Int, Int?> { it }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    private val _statsTimeframe = MutableStateFlow(StatsTimeframe.WEEK_7D)
    val statsTimeframe: StateFlow<StatsTimeframe> = _statsTimeframe.asStateFlow()

    private val _localFeedbackEvents = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 8)
    val feedbackEvents = merge(coordinator.feedbackEvents, _localFeedbackEvents)

    private val updateDelegate = DeltaRunReleaseUpdateDelegate(
        scope = viewModelScope,
        preferencesRepository = preferencesRepository,
        distributionChannel = distributionChannel,
        updateChecker = updateChecker
    )
    private val preferencesDelegate = DeltaRunPreferencesDelegate(
        scope = viewModelScope,
        coordinator = coordinator,
        preferencesRepository = preferencesRepository,
        settings = settings,
        localFeedbackEvents = _localFeedbackEvents,
        emitHaptic = ::emitHaptic
    )

    val autoAvailableUpdate: StateFlow<GitHubReleaseInfo?> = updateDelegate.autoAvailableUpdate
    val autoUpdateDialogRelease: StateFlow<GitHubReleaseInfo?> = updateDelegate.autoUpdateDialogRelease
    val showWhatsNewDialog: StateFlow<Boolean> = updateDelegate.showWhatsNewDialog
    val whatsNewMinVersionExclusive: StateFlow<Int?> = updateDelegate.whatsNewMinVersionExclusive

    val personalBest100m: StateFlow<StopwatchSession?> =
        historyRepository.getPersonalBest(SprintDistance.D100M)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val personalBest200m: StateFlow<StopwatchSession?> =
        historyRepository.getPersonalBest(SprintDistance.D200M)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val personalBest400m: StateFlow<StopwatchSession?> =
        historyRepository.getPersonalBest(SprintDistance.D400M)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val longestRunSession: StateFlow<StopwatchSession?> =
        historyRepository.longestRunSession
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val totalLongRunMeters: StateFlow<Int> =
        historyRepository.totalLongRunMeters
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalSessionCount: StateFlow<Int> =
        historyRepository.totalSessionCount
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _hasLoadedSessions = MutableStateFlow(false)

    val allSessions: StateFlow<List<StopwatchSession>> =
        historyRepository.allSessions
            .onEach { _hasLoadedSessions.value = true }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSessions: StateFlow<List<StopwatchSession>> =
        combine(allSessions, _historyFilter) { sessions, filter ->
            val target = filter.distance
            if (target == null) sessions else sessions.filter { it.distance == target }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyUiState: StateFlow<HistoryUiState> =
        combine(_hasLoadedSessions, allSessions, _historyFilter) { loaded, sessions, filter ->
            if (!loaded) {
                HistoryUiState.Loading
            } else {
                val target = filter.distance
                val filtered = if (target == null) sessions else sessions.filter { it.distance == target }
                if (filtered.isEmpty()) {
                    HistoryUiState.Empty(hasAnySessions = sessions.isNotEmpty())
                } else {
                    HistoryUiState.Content(sessions = filtered)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryUiState.Loading)

    private var lastVolumeUpAtMs: Long = 0L
    private var lastVolumeDownAtMs: Long = 0L

    fun selectDistance(distance: SprintDistance, lockedMessage: String) =
        coordinator.selectDistance(distance, lockedMessage)

    fun selectCustomRun(
        targetMeters: Int,
        useGps: Boolean,
        lockedMessage: String,
        targetTimeSeconds: Int = 0
    ) = coordinator.selectCustomRun(targetMeters, useGps, lockedMessage, targetTimeSeconds)

    fun onLocationPermissionResult() = coordinator.refreshLocationPermissionState()
    fun refreshBackgroundReadiness() = coordinator.refreshBackgroundReadiness()
    fun refreshHealthConnectStatus() = coordinator.refreshHealthConnectStatus()
    fun syncAllHistoryToHealthConnect() = coordinator.syncAllHistoryToHealthConnect(allSessions.value)
    fun syncSingleSessionToHealthConnect(session: StopwatchSession) = coordinator.syncSingleSessionToHealthConnect(session)
    fun notifyMessage(message: String) {
        _localFeedbackEvents.tryEmit(UiFeedbackEvent.ShowMessage(message))
    }

    fun setStatsTimeframe(timeframe: StatsTimeframe) {
        emitHaptic(strong = false)
        _statsTimeframe.value = timeframe
    }

    fun logHydrationMl(amountMl: Int) {
        emitHaptic(strong = false)
        coordinator.logHydrationMl(amountMl)
    }

    fun logWeightKg(weightKg: Double) {
        emitHaptic(strong = false)
        coordinator.logWeightKg(weightKg)
    }

    fun setDailyFitnessGoals(
        stepsGoal: Int,
        distanceGoalMeters: Int,
        caloriesGoalKcal: Int,
        activeMinutesGoal: Int,
        hydrationGoalMl: Int,
        weeklyRunsGoal: Int? = null,
        weeklyDistanceGoalMeters: Int? = null
    ) = preferencesDelegate.setDailyFitnessGoals(
        stepsGoal = stepsGoal,
        distanceGoalMeters = distanceGoalMeters,
        caloriesGoalKcal = caloriesGoalKcal,
        activeMinutesGoal = activeMinutesGoal,
        hydrationGoalMl = hydrationGoalMl,
        weeklyRunsGoal = weeklyRunsGoal,
        weeklyDistanceGoalMeters = weeklyDistanceGoalMeters
    )

    fun unlockProWidget(widgetId: String, context: Context) = preferencesDelegate.unlockProWidget(widgetId, context)
    fun unlockShareTemplate(templateId: String) = preferencesDelegate.unlockShareTemplate(templateId)
    fun openHealthConnectSettings(context: Context) = coordinator.openHealthConnectSettings(context)
    fun downloadOfflineMap(isDarkTheme: Boolean = false) = coordinator.downloadOfflineMap(isDarkTheme = isDarkTheme)
    fun cancelOfflineMapDownload() = coordinator.cancelOfflineMapDownload()
    fun deleteOfflineRegion(regionId: Long) = coordinator.deleteOfflineRegion(regionId)
    fun clearOfflineMapCache() = coordinator.clearOfflineMapCache()

    fun setAutoDownloadOfflineMap(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setAutoDownloadOfflineMap(enabled) }
    }

    fun markInitialPermissionsPrompted() {
        viewModelScope.launch { preferencesRepository.markInitialPermissionsPrompted() }
    }

    fun markHealthActivityPrompted() {
        viewModelScope.launch { preferencesRepository.markHealthActivityPrompted() }
    }

    fun markVolumeMusicControlPrompted() {
        viewModelScope.launch { preferencesRepository.markVolumeMusicControlPrompted() }
    }

    fun acceptLegalTerms(version: Int = LegalConfig.LEGAL_VERSION) {
        viewModelScope.launch { preferencesRepository.setAcceptedLegalVersion(version) }
    }

    fun evaluateWhatsNewOnLaunch(currentVersionCode: Int = BuildConfig.VERSION_CODE) =
        updateDelegate.evaluateWhatsNewOnLaunch(currentVersionCode)
    fun dismissWhatsNewDialog() = updateDelegate.dismissWhatsNewDialog()
    fun runAutoUpdateCheckIfDue() = updateDelegate.runAutoUpdateCheckIfDue()
    fun openAutoUpdateDetails(release: GitHubReleaseInfo) = updateDelegate.openAutoUpdateDetails(release)
    fun dismissAutoUpdateBanner() = updateDelegate.dismissAutoUpdateBanner()
    fun dismissAutoUpdateDetails() = updateDelegate.dismissAutoUpdateDetails()

    fun onStartOrResumeClicked() = coordinator.startOrResumeFromUi()
    fun toggleRunStartSequence() = coordinator.toggleRunStartSequenceEnabled()
    fun cancelStartSequence(fromVolume: Boolean = false) = coordinator.cancelStartSequence(fromVolume = fromVolume)
    fun onPauseClicked() = coordinator.pause(fromVolume = false)
    fun onStopClicked() = coordinator.requestStop(fromVolume = false, respectConfirmation = true)
    fun onNewRunClicked() = coordinator.requestNewRun()
    fun confirmDiscardSession() = coordinator.confirmDiscard()
    fun dismissDiscardDialog() = coordinator.dismissDiscardDialog()
    fun confirmStopSession() = coordinator.confirmStop()
    fun confirmStopSession(metadata: SessionLogMetadata) {
        metadata.mapStylePreset?.let { preset ->
            preferencesDelegate.setMapVisualStyle(preset.visualStyle)
            preferencesDelegate.setMapType(preset.mapType)
        }
        coordinator.confirmStop(notes = metadata.encodeToNotes())
    }
    fun dismissStopConfirmation() = coordinator.dismissStopConfirmation()
    fun saveInterruptedSession() = coordinator.saveInterruptedSession()
    fun resumeInterruptedSession() = coordinator.resumeInterruptedSession()
    fun discardInterruptedSession() = coordinator.discardInterruptedSession()

    fun onAppBackgrounded() = coordinator.onAppBackgrounded()
    fun onAppForegrounded() = coordinator.onAppForegrounded()

    fun isMandatorySetupComplete(
        readiness: BackgroundReadinessState = backgroundReadiness.value
    ): Boolean = isMandatoryRunSetupComplete(readiness, healthConnectState.value)

    fun canInterceptVolumeKeys(
        isOnHomeScreen: Boolean,
        isSplashVisible: Boolean,
        isMusicPlaying: Boolean = false,
        readiness: BackgroundReadinessState = backgroundReadiness.value
    ): Boolean {
        if (isSplashVisible || !isOnHomeScreen) return false
        val cfg = settings.value
        if (!cfg.volumeControlsEnabled) return false
        val state = stopwatchState.value
        if (state.pendingDiscardConfirmation || state.interruptedSession != null) {
            return false
        }
        if (state.pendingStopConfirmation) {
            return true
        }
        if (!state.isTimerOrSequenceActive && isMusicPlaying && !cfg.volumeAllowWhenMusicPlaying) {
            return false
        }
        if (state.status == StopwatchStatus.COMPLETED) {
            return false
        }
        if (state.status == StopwatchStatus.READY &&
            !state.isStartSequenceCountingDown &&
            state.isGpsActiveForCurrentRun &&
            !readiness.hasFineLocation
        ) {
            return false
        }
        return true
    }

    fun onVolumeUpPressed(readiness: BackgroundReadinessState = backgroundReadiness.value) {
        if (!settings.value.volumeControlsEnabled) return
        val uiState = stopwatchState.value
        if (uiState.isStartSequenceCountingDown) return
        val now = clock.elapsedMillis()
        if (now - lastVolumeUpAtMs < 140L) return
        lastVolumeUpAtMs = now

        if (uiState.pendingStopConfirmation) {
            coordinator.dismissStopConfirmation()
            coordinator.startOrResume(fromVolume = true)
            return
        }
        val snap = coordinator.engine.snapshot()
        when (snap.status) {
            StopwatchStatus.READY -> {
                val gpsReady = !uiState.isGpsActiveForCurrentRun || readiness.hasFineLocation
                if (gpsReady) coordinator.startOrResume(fromVolume = true)
            }
            StopwatchStatus.RUNNING -> coordinator.pause(fromVolume = true)
            StopwatchStatus.PAUSED -> coordinator.startOrResume(fromVolume = true)
            StopwatchStatus.COMPLETED -> Unit
        }
    }

    fun onVolumeDownPressed() {
        if (!settings.value.volumeControlsEnabled) return
        val uiState = stopwatchState.value
        val snap = coordinator.engine.snapshot()
        val now = clock.elapsedMillis()
        if (now - lastVolumeDownAtMs < 140L) return
        lastVolumeDownAtMs = now

        if (uiState.pendingStopConfirmation) {
            coordinator.confirmStop()
            return
        }
        if (uiState.isStartSequenceCountingDown) {
            coordinator.cancelStartSequence(fromVolume = true)
            return
        }
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) {
            coordinator.requestStop(fromVolume = true, respectConfirmation = true)
        }
    }

    private fun emitHaptic(pattern: HapticPattern) {
        if (settings.value.hapticFeedbackEnabled) _localFeedbackEvents.tryEmit(UiFeedbackEvent.Haptic(pattern))
    }

    private fun emitHaptic(strong: Boolean) = emitHaptic(if (strong) HapticPattern.START_DOUBLE else HapticPattern.TAP)

    fun setHistoryFilter(filter: HistoryFilter) {
        emitHaptic(strong = false)
        _historyFilter.value = filter
    }

    fun updateSessionNotes(sessionId: Long, notes: String?) {
        viewModelScope.launch { historyRepository.updateSessionNotes(sessionId, notes) }
    }

    fun deleteSession(sessionId: Long) {
        emitHaptic(strong = false)
        viewModelScope.launch { historyRepository.deleteSession(sessionId) }
    }

    fun clearAllHistory() {
        emitHaptic(strong = true)
        viewModelScope.launch { historyRepository.clearAllHistory() }
    }

    fun setThemeMode(mode: ThemeMode) = preferencesDelegate.setThemeMode(mode)
    fun setTickSoundEnabled(enabled: Boolean) = preferencesDelegate.setTickSoundEnabled(enabled)
    fun setTickVolume(volume: TickVolume) = preferencesDelegate.setTickVolume(volume)
    fun setDefaultDistance(distance: SprintDistance) = preferencesDelegate.setDefaultDistance(distance)
    fun setVolumeControlsEnabled(enabled: Boolean) = preferencesDelegate.setVolumeControlsEnabled(enabled)
    fun setVolumeAllowWhenMusicPlaying(allowed: Boolean) = preferencesDelegate.setVolumeAllowWhenMusicPlaying(allowed)
    fun setMapVisualStyle(style: MapVisualStyle) = preferencesDelegate.setMapVisualStyle(style)
    fun setMapType(type: MapTypeOption) = preferencesDelegate.setMapType(type)
    fun setMapHeatmap(heatmap: MapHeatmapOption) = preferencesDelegate.setMapHeatmap(heatmap)
    fun setShowPointsOfInterest(enabled: Boolean) = preferencesDelegate.setShowPointsOfInterest(enabled)
    fun setShowBikeLanes(enabled: Boolean) = preferencesDelegate.setShowBikeLanes(enabled)
    fun setMapTerrain(terrain: MapTerrainOption) = preferencesDelegate.setMapTerrain(terrain)
    fun setStopConfirmation(enabled: Boolean) = preferencesDelegate.setStopConfirmation(enabled)
    fun setKeepScreenAwake(enabled: Boolean) = preferencesDelegate.setKeepScreenAwake(enabled)
    fun setShowCentiseconds(enabled: Boolean) = preferencesDelegate.setShowCentiseconds(enabled)
    fun setAnimationsEnabled(enabled: Boolean) = preferencesDelegate.setAnimationsEnabled(enabled)
    fun setHapticFeedbackEnabled(enabled: Boolean) = preferencesDelegate.setHapticFeedbackEnabled(enabled)
    fun setAutoPauseEnabled(enabled: Boolean) = preferencesDelegate.setAutoPauseEnabled(enabled)
    fun setWarmUpGuideEnabled(enabled: Boolean) = preferencesDelegate.setWarmUpGuideEnabled(enabled)
    fun setCoolDownGuideEnabled(enabled: Boolean) = preferencesDelegate.setCoolDownGuideEnabled(enabled)
    fun setVoiceCoachEnabled(enabled: Boolean) = preferencesDelegate.setVoiceCoachEnabled(enabled)

    fun onExerciseStart(voiceCue: String) = preferencesDelegate.onExerciseStart(voiceCue)
    fun onExerciseSwitchSides(voiceCue: String?) = preferencesDelegate.onExerciseSwitchSides(voiceCue)
    fun onExerciseCountdownTick(secondsLeft: Int) = preferencesDelegate.onExerciseCountdownTick(secondsLeft)
    fun playWarmUpChime() = preferencesDelegate.playWarmUpChime()
    fun playWarmUpCompleteFanfare(completionCue: String? = null) = preferencesDelegate.playWarmUpCompleteFanfare(completionCue)
    fun stopVoiceCoach() = coordinator.stopVoiceCoach()
    fun playUiClick() = preferencesDelegate.playUiClick()
    fun previewPaceHaptic(pattern: HapticPattern) = preferencesDelegate.previewPaceHaptic(pattern)
    fun resetSettings() = preferencesDelegate.resetSettings()

    fun prepareSingleGpxExport(session: StopwatchSession, onReadyToPickFile: () -> Unit) {
        emitHaptic(strong = false)
        dataTransfer.prepareSingleGpxExport(session, onReadyToPickFile)
    }

    fun exportSingleGpxToUri(context: Context, session: StopwatchSession, uri: Uri) {
        dataTransfer.exportSingleGpxToUri(context, session, uri)
    }

    fun cancelDataTransfer() {
        dataTransfer.cancelActiveTransfer()
    }

    fun dismissDataTransferModal() {
        dataTransfer.dismissModal()
    }

    fun resetFilters() {
        _historyFilter.value = HistoryFilter.ALL
        _statsTimeframe.value = StatsTimeframe.WEEK_7D
    }

    fun deleteAllUserData(onCompleted: () -> Unit = {}) {
        emitHaptic(HapticPattern.FINISH_CELEBRATE)
        viewModelScope.launch {
            coordinator.deleteAllUserData()
            resetFilters()
            updateDelegate.reset()
            onCompleted()
        }
    }

    class Factory(
        private val coordinator: StopwatchCoordinator,
        private val historyRepository: SessionHistoryRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val clock: MonotonicClock = SystemMonotonicClock,
        private val distributionChannel: DistributionChannel = DistributionChannel.fromBuildConfig(),
        private val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker(distributionChannel = distributionChannel),
        private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DeltaRunViewModel(
                coordinator = coordinator,
                historyRepository = historyRepository,
                preferencesRepository = preferencesRepository,
                clock = clock,
                distributionChannel = distributionChannel,
                updateChecker = updateChecker,
                ioDispatcher = ioDispatcher
            ) as T
        }
    }
}
