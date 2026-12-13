package com.luckydev.athletimer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.luckydev.athletimer.BuildConfig
import com.luckydev.athletimer.data.local.UserPreferencesRepository
import com.luckydev.athletimer.data.repository.SessionHistoryRepository
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.domain.model.TickVolume
import com.luckydev.athletimer.engine.MonotonicClock
import com.luckydev.athletimer.engine.StopwatchCoordinator
import com.luckydev.athletimer.engine.SystemMonotonicClock
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.health.StatsTimeframe
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.location.isMandatoryRunSetupComplete
import com.luckydev.athletimer.map.MapHeatmapOption
import com.luckydev.athletimer.map.MapTerrainOption
import com.luckydev.athletimer.map.MapTypeOption
import com.luckydev.athletimer.map.MapVisualStyle
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.ui.legal.LegalConfig
import com.luckydev.athletimer.update.GitHubReleaseInfo
import com.luckydev.athletimer.update.GitHubUpdateChecker
import com.luckydev.athletimer.update.UpdateCheckResult
import com.luckydev.athletimer.update.WhatsNewTracker
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AthletimerViewModel(
    private val coordinator: StopwatchCoordinator,
    private val historyRepository: SessionHistoryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val clock: MonotonicClock = SystemMonotonicClock,
    private val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker()
) : ViewModel() {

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

    val todayLocalHydrationMl: StateFlow<Int> =
        preferencesRepository.todayLocalHydrationFlow
            .map { (dateIso, ml) ->
                val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    .format(java.util.Date())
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

    private val _autoAvailableUpdate = MutableStateFlow<GitHubReleaseInfo?>(null)
    val autoAvailableUpdate: StateFlow<GitHubReleaseInfo?> = _autoAvailableUpdate.asStateFlow()

    private val _autoUpdateDialogRelease = MutableStateFlow<GitHubReleaseInfo?>(null)
    val autoUpdateDialogRelease: StateFlow<GitHubReleaseInfo?> = _autoUpdateDialogRelease.asStateFlow()

    private val _showWhatsNewDialog = MutableStateFlow(false)
    val showWhatsNewDialog: StateFlow<Boolean> = _showWhatsNewDialog.asStateFlow()

    private val _whatsNewMinVersionExclusive = MutableStateFlow<Int?>(null)
    val whatsNewMinVersionExclusive: StateFlow<Int?> = _whatsNewMinVersionExclusive.asStateFlow()

    private var hasEvaluatedWhatsNew = false
    private var hasEvaluatedAutoUpdate = false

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

    fun selectDistance(distance: SprintDistance, lockedMessage: String) {
        coordinator.selectDistance(distance, lockedMessage)
    }

    fun selectCustomRun(
        targetMeters: Int,
        useGps: Boolean,
        lockedMessage: String,
        targetTimeSeconds: Int = 0
    ) {
        coordinator.selectCustomRun(targetMeters, useGps, lockedMessage, targetTimeSeconds)
    }

    fun onLocationPermissionResult() {
        coordinator.refreshLocationPermissionState()
    }

    fun refreshBackgroundReadiness() {
        coordinator.refreshBackgroundReadiness()
    }

    fun refreshHealthConnectStatus() {
        coordinator.refreshHealthConnectStatus()
    }

    fun syncAllHistoryToHealthConnect() {
        coordinator.syncAllHistoryToHealthConnect(allSessions.value)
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
    ) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            preferencesRepository.setDailyFitnessGoals(
                stepsGoal = stepsGoal,
                distanceGoalMeters = distanceGoalMeters,
                caloriesGoalKcal = caloriesGoalKcal,
                activeMinutesGoal = activeMinutesGoal,
                hydrationGoalMl = hydrationGoalMl,
                weeklyRunsGoal = weeklyRunsGoal,
                weeklyDistanceGoalMeters = weeklyDistanceGoalMeters
            )
        }
    }

    fun unlockProWidget(widgetId: String, context: android.content.Context) {
        viewModelScope.launch {
            preferencesRepository.unlockProWidget(widgetId)
            com.luckydev.athletimer.widget.WidgetUpdater.updateAll(context.applicationContext)
        }
    }

    fun unlockShareTemplate(templateId: String) {
        viewModelScope.launch {
            preferencesRepository.unlockShareTemplate(templateId)
        }
    }

    fun openHealthConnectSettings(context: android.content.Context) {
        coordinator.openHealthConnectSettings(context)
    }

    fun downloadOfflineMap(isDarkTheme: Boolean = false) {
        coordinator.downloadOfflineMap(isDarkTheme = isDarkTheme)
    }

    fun cancelOfflineMapDownload() {
        coordinator.cancelOfflineMapDownload()
    }

    fun deleteOfflineRegion(regionId: Long) {
        coordinator.deleteOfflineRegion(regionId)
    }

    fun clearOfflineMapCache() {
        coordinator.clearOfflineMapCache()
    }

    fun setAutoDownloadOfflineMap(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setAutoDownloadOfflineMap(enabled) }
    }

    fun markInitialPermissionsPrompted() {
        viewModelScope.launch {
            preferencesRepository.markInitialPermissionsPrompted()
        }
    }

    fun markHealthActivityPrompted() {
        viewModelScope.launch {
            preferencesRepository.markHealthActivityPrompted()
        }
    }

    fun markVolumeMusicControlPrompted() {
        viewModelScope.launch {
            preferencesRepository.markVolumeMusicControlPrompted()
        }
    }

    fun acceptLegalTerms(version: Int = LegalConfig.LEGAL_VERSION) {
        viewModelScope.launch {
            preferencesRepository.setAcceptedLegalVersion(version)
        }
    }

    fun evaluateWhatsNewOnLaunch(currentVersionCode: Int = BuildConfig.VERSION_CODE) {
        if (hasEvaluatedWhatsNew) return
        hasEvaluatedWhatsNew = true
        viewModelScope.launch {
            val lastSeen = preferencesRepository.getLastSeenVersionCode()
            val legalVersion = preferencesRepository.acceptedLegalVersionFlow.first()
            val promptedPerms = preferencesRepository.hasPromptedInitialPermissionsFlow.first()
            val decision = WhatsNewTracker.evaluateOnLaunch(
                lastSeenVersionCode = lastSeen,
                currentVersionCode = currentVersionCode,
                hasPriorInstallEvidence = legalVersion > 0 || promptedPerms
            )
            decision.versionCodeToPersist?.let { versionToPersist ->
                preferencesRepository.setLastSeenVersionCode(versionToPersist)
            }
            if (decision.shouldShowDialog) {
                _whatsNewMinVersionExclusive.value = decision.minVersionCodeExclusive
                _showWhatsNewDialog.value = true
            }
        }
    }

    fun dismissWhatsNewDialog() {
        _showWhatsNewDialog.value = false
        _whatsNewMinVersionExclusive.value = null
    }

    fun runAutoUpdateCheckIfDue() {
        if (hasEvaluatedAutoUpdate) return
        hasEvaluatedAutoUpdate = true
        viewModelScope.launch {
            val currentSettings = preferencesRepository.getInitialSettings()
            val lastCheckedMs = preferencesRepository.getLastUpdateCheckEpochMs()
            if (!updateChecker.shouldRunAutomaticCheck(currentSettings.autoCheckUpdates, lastCheckedMs)) {
                return@launch
            }
            if (!updateChecker.isConfigured()) return@launch
            preferencesRepository.setLastUpdateCheckEpochMs(updateChecker.nowEpochMs())
            val result = updateChecker.checkForUpdates()
            if (result is UpdateCheckResult.UpdateAvailable) {
                _autoAvailableUpdate.value = result.release
            }
        }
    }

    fun openAutoUpdateDetails(release: GitHubReleaseInfo) {
        _autoAvailableUpdate.value = null
        _autoUpdateDialogRelease.value = release
    }

    fun dismissAutoUpdateBanner() {
        _autoAvailableUpdate.value = null
    }

    fun dismissAutoUpdateDetails() {
        _autoUpdateDialogRelease.value = null
    }

    fun onStartOrResumeClicked() {
        coordinator.startOrResumeFromUi()
    }

    fun onPauseClicked() {
        coordinator.pause(fromVolume = false)
    }

    fun onStopClicked() {
        coordinator.requestStop(fromVolume = false, respectConfirmation = true)
    }

    fun onNewRunClicked() {
        coordinator.requestNewRun()
    }

    fun confirmDiscardSession() {
        coordinator.confirmDiscard()
    }

    fun dismissDiscardDialog() {
        coordinator.dismissDiscardDialog()
    }

    fun confirmStopSession() {
        coordinator.confirmStop()
    }

    fun dismissStopConfirmation() {
        coordinator.dismissStopConfirmation()
    }

    fun saveInterruptedSession() {
        coordinator.saveInterruptedSession()
    }

    fun resumeInterruptedSession() {
        coordinator.resumeInterruptedSession()
    }

    fun discardInterruptedSession() {
        coordinator.discardInterruptedSession()
    }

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
        if (isMusicPlaying && !cfg.volumeAllowWhenMusicPlaying) return false
        val state = stopwatchState.value
        if (state.selectedDistance !in SprintDistance.sprintDistances) return false
        if (state.pendingStopConfirmation || state.pendingDiscardConfirmation || state.interruptedSession != null) {
            return false
        }
        if (state.status == StopwatchStatus.READY && !isMandatorySetupComplete(readiness)) {
            return false
        }
        return true
    }

    fun onVolumeUpPressed() {
        if (!settings.value.volumeControlsEnabled) return
        val snap = coordinator.engine.snapshot()
        if (snap.distance !in SprintDistance.sprintDistances) return
        val now = clock.elapsedMillis()
        if (now - lastVolumeUpAtMs < 140L) return
        lastVolumeUpAtMs = now

        when (snap.status) {
            StopwatchStatus.READY -> {
                if (isMandatorySetupComplete()) {
                    coordinator.startOrResume(fromVolume = true)
                }
            }
            StopwatchStatus.RUNNING -> coordinator.pause(fromVolume = true)
            StopwatchStatus.PAUSED -> coordinator.startOrResume(fromVolume = true)
            StopwatchStatus.COMPLETED -> Unit
        }
    }

    fun onVolumeDownPressed() {
        if (!settings.value.volumeControlsEnabled) return
        val snap = coordinator.engine.snapshot()
        if (snap.distance !in SprintDistance.sprintDistances) return
        val now = clock.elapsedMillis()
        if (now - lastVolumeDownAtMs < 140L) return
        lastVolumeDownAtMs = now

        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) {
            coordinator.requestStop(fromVolume = true, respectConfirmation = true)
        }
    }

    private fun emitHaptic(pattern: HapticPattern) {
        if (settings.value.hapticFeedbackEnabled) {
            _localFeedbackEvents.tryEmit(UiFeedbackEvent.Haptic(pattern))
        }
    }

    private fun emitHaptic(strong: Boolean) {
        emitHaptic(if (strong) HapticPattern.START_DOUBLE else HapticPattern.TAP)
    }

    // History Actions
    fun setHistoryFilter(filter: HistoryFilter) {
        emitHaptic(strong = false)
        _historyFilter.value = filter
    }

    fun updateSessionNotes(sessionId: Long, notes: String?) {
        viewModelScope.launch {
            historyRepository.updateSessionNotes(sessionId, notes)
        }
    }

    fun deleteSession(sessionId: Long) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            historyRepository.deleteSession(sessionId)
        }
    }

    fun clearAllHistory() {
        emitHaptic(strong = true)
        viewModelScope.launch {
            historyRepository.clearAllHistory()
        }
    }

    // Settings Actions
    fun setThemeMode(mode: ThemeMode) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setTickSoundEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        if (!enabled) coordinator.stopAudio()
        viewModelScope.launch { preferencesRepository.setTickSoundEnabled(enabled) }
    }

    fun setTickVolume(volume: TickVolume) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            preferencesRepository.setTickVolume(volume)
            if (settings.value.tickSoundEnabled) {
                coordinator.playPreviewTick(volume.gain)
            }
        }
    }

    fun setDefaultDistance(distance: SprintDistance) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            preferencesRepository.setDefaultDistance(distance)
            coordinator.syncDefaultDistanceIfReady(distance)
        }
    }

    fun setVolumeControlsEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setVolumeControlsEnabled(enabled) }
    }

    fun setVolumeAllowWhenMusicPlaying(allowed: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            preferencesRepository.setVolumeAllowWhenMusicPlaying(allowed)
            preferencesRepository.markVolumeMusicControlPrompted()
        }
    }

    fun setMapVisualStyle(style: MapVisualStyle) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setMapVisualStyle(style) }
    }

    fun setMapType(type: MapTypeOption) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setMapType(type) }
    }

    fun setMapHeatmap(heatmap: MapHeatmapOption) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setMapHeatmap(heatmap) }
    }

    fun setShowPointsOfInterest(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setShowPointsOfInterest(enabled) }
    }

    fun setShowBikeLanes(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setShowBikeLanes(enabled) }
    }

    fun setMapTerrain(terrain: MapTerrainOption) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setMapTerrain(terrain) }
    }

    fun setStopConfirmation(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setStopConfirmation(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setKeepScreenAwake(enabled) }
    }

    fun setShowCentiseconds(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setShowCentiseconds(enabled) }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setAnimationsEnabled(enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticFeedbackEnabled(enabled) }
    }

    fun setAutoPauseEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setAutoPauseEnabled(enabled) }
    }

    fun setWarmUpGuideEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setWarmUpGuideEnabled(enabled) }
    }

    fun setCoolDownGuideEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setCoolDownGuideEnabled(enabled) }
    }

    fun setVoiceCoachEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        if (!enabled) coordinator.stopVoiceCoach()
        viewModelScope.launch { preferencesRepository.setVoiceCoachEnabled(enabled) }
    }

    fun onExerciseStart(voiceCue: String) {
        coordinator.playExerciseStartCue(voiceCue)
        emitHaptic(HapticPattern.START_DOUBLE)
    }

    fun onExerciseSwitchSides(voiceCue: String?) {
        coordinator.playStretchTransitionSound()
        if (!voiceCue.isNullOrBlank()) {
            coordinator.speakExerciseCue(voiceCue)
        }
        emitHaptic(HapticPattern.SWITCH_TRIPLE)
    }

    fun onExerciseCountdownTick(secondsLeft: Int) {
        coordinator.playExerciseCountdown(secondsLeft)
        emitHaptic(HapticPattern.COUNTDOWN_TICK)
    }

    fun playWarmUpChime() {
        coordinator.playStretchTransitionSound()
        emitHaptic(HapticPattern.SWITCH_TRIPLE)
    }

    fun playWarmUpCompleteFanfare(completionCue: String? = null) {
        coordinator.playFinishFanfareSound()
        if (!completionCue.isNullOrBlank()) {
            coordinator.speakExerciseCue(completionCue)
        }
        emitHaptic(HapticPattern.FINISH_CELEBRATE)
    }

    fun stopVoiceCoach() {
        coordinator.stopVoiceCoach()
    }

    fun playUiClick() {
        coordinator.playUiClickSound()
        emitHaptic(HapticPattern.TAP)
    }

    fun previewPaceHaptic(pattern: HapticPattern) {
        coordinator.playUiClickSound()
        _localFeedbackEvents.tryEmit(UiFeedbackEvent.Haptic(pattern))
    }

    fun resetSettings() {
        emitHaptic(HapticPattern.FINISH_CELEBRATE)
        viewModelScope.launch {
            preferencesRepository.resetSettings()
            coordinator.syncDefaultDistanceIfReady(SprintDistance.D100M)
        }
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
            hasEvaluatedWhatsNew = false
            hasEvaluatedAutoUpdate = false
            _autoAvailableUpdate.value = null
            _autoUpdateDialogRelease.value = null
            _showWhatsNewDialog.value = false
            _whatsNewMinVersionExclusive.value = null
            onCompleted()
        }
    }

    class Factory(
        private val coordinator: StopwatchCoordinator,
        private val historyRepository: SessionHistoryRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val clock: MonotonicClock = SystemMonotonicClock,
        private val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AthletimerViewModel(
                coordinator = coordinator,
                historyRepository = historyRepository,
                preferencesRepository = preferencesRepository,
                clock = clock,
                updateChecker = updateChecker
            ) as T
        }
    }
}
