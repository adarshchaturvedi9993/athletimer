package com.luckydev.stopwatch.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.luckydev.stopwatch.data.local.UserPreferencesRepository
import com.luckydev.stopwatch.data.repository.SessionHistoryRepository
import com.luckydev.stopwatch.data.transfer.DataTransferController
import com.luckydev.stopwatch.data.transfer.DataTransferModalState
import com.luckydev.stopwatch.diagnostics.CrashReportSummary
import com.luckydev.stopwatch.diagnostics.LocalCrashReporter
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.ThemeMode
import com.luckydev.stopwatch.domain.model.TickVolume
import com.luckydev.stopwatch.engine.SprintStartSequenceController
import com.luckydev.stopwatch.engine.StopwatchCoordinator
import com.luckydev.stopwatch.health.HealthConnectUiState
import com.luckydev.stopwatch.location.BackgroundReadinessState
import com.luckydev.stopwatch.map.MapHeatmapOption
import com.luckydev.stopwatch.map.MapTerrainOption
import com.luckydev.stopwatch.map.MapTypeOption
import com.luckydev.stopwatch.map.MapVisualStyle
import com.luckydev.stopwatch.map.OfflineMapUiState
import com.luckydev.stopwatch.update.GitHubUpdateChecker
import com.luckydev.stopwatch.update.UpdateCheckError
import com.luckydev.stopwatch.update.UpdateCheckResult
import com.luckydev.stopwatch.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsDialogsState(
    val showClearHistoryDialog: Boolean = false,
    val showResetSettingsDialog: Boolean = false,
    val showDeleteAllDataDialog: Boolean = false,
    val showWhatsNewDialog: Boolean = false,
    val showCrashReportsDialog: Boolean = false,
    val showFeedbackDialog: Boolean = false,
    val crashReports: List<CrashReportSummary> = emptyList(),
    val isCheckingUpdates: Boolean = false,
    val updateCheckResult: UpdateCheckResult? = null
)

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val totalSessionCount: Int = 0,
    val dialogs: SettingsDialogsState = SettingsDialogsState()
)

class SettingsViewModel(
    private val coordinator: StopwatchCoordinator,
    private val historyRepository: SessionHistoryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val dataTransfer = DataTransferController(
        scope = viewModelScope,
        historyRepository = historyRepository,
        preferencesRepository = preferencesRepository,
        ioDispatcher = ioDispatcher,
        onSettingsRestored = { restored ->
            coordinator.syncDefaultDistanceIfReady(restored.defaultDistance)
            coordinator.syncSprintStartSequenceIfReady(restored.sprintStartSequenceEnabled)
        },
        onRefreshAfterRestore = { appContext ->
            WidgetUpdater.updateAll(appContext)
        }
    )

    val dataTransferState: StateFlow<DataTransferModalState> = dataTransfer.state

    val settings: StateFlow<AppSettings> = preferencesRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, coordinator.settings.value)

    val totalSessionCount: StateFlow<Int> = historyRepository.totalSessionCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val offlineMapState: StateFlow<OfflineMapUiState> = coordinator.offlineMapState
    val healthConnectState: StateFlow<HealthConnectUiState> = coordinator.healthConnectState
    val backgroundReadiness: StateFlow<BackgroundReadinessState> = coordinator.backgroundReadiness

    val unlockedProWidgets: StateFlow<Set<String>> =
        preferencesRepository.unlockedProWidgetsFlow
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _dialogsState = MutableStateFlow(SettingsDialogsState())

    val uiState: StateFlow<SettingsUiState> = combine(
        settings,
        totalSessionCount,
        _dialogsState
    ) { currentSettings, sessionCount, dialogs ->
        SettingsUiState(
            settings = currentSettings,
            totalSessionCount = sessionCount,
            dialogs = dialogs
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState(settings = settings.value))

    private val _feedbackEvents = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 8)
    val feedbackEvents = _feedbackEvents.asSharedFlow()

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

    fun setVoiceCoachEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        if (!enabled) coordinator.stopVoiceCoach()
        viewModelScope.launch { preferencesRepository.setVoiceCoachEnabled(enabled) }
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

    fun setSprintStartSequenceEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        coordinator.syncSprintStartSequenceIfReady(enabled)
        viewModelScope.launch { preferencesRepository.setSprintStartSequenceEnabled(enabled) }
    }

    fun setSprintStartMarksPauseSec(seconds: Int) {
        val clamped = SprintStartSequenceController.clampMarksPauseSec(seconds)
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setSprintStartMarksPauseSec(clamped) }
    }

    fun setAutoDownloadOfflineMap(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setAutoDownloadOfflineMap(enabled) }
    }

    fun setOfflineMapRadiusKm(radiusKm: Int) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setOfflineMapRadiusKm(radiusKm) }
    }

    fun setOfflineMapWifiOnly(wifiOnly: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setOfflineMapWifiOnly(wifiOnly) }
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

    fun syncAllHistoryToHealthConnect(sessions: List<com.luckydev.stopwatch.domain.model.StopwatchSession>) {
        coordinator.syncAllHistoryToHealthConnect(sessions)
    }

    fun openHealthConnectSettings(context: Context) {
        coordinator.openHealthConnectSettings(context)
    }

    fun showClearHistoryDialog(visible: Boolean) {
        _dialogsState.update { it.copy(showClearHistoryDialog = visible) }
    }

    fun showResetSettingsDialog(visible: Boolean) {
        _dialogsState.update { it.copy(showResetSettingsDialog = visible) }
    }

    fun showDeleteAllDataDialog(visible: Boolean) {
        _dialogsState.update { it.copy(showDeleteAllDataDialog = visible) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            preferencesRepository.setAutoCheckUpdates(enabled)
        }
    }

    fun checkForUpdatesManually() {
        if (_dialogsState.value.isCheckingUpdates) return
        emitHaptic(strong = false)
        _dialogsState.update { it.copy(isCheckingUpdates = true, updateCheckResult = null) }
        viewModelScope.launch {
            val result = updateChecker.checkForUpdates()
            if (result !is UpdateCheckResult.Failure || result.error != UpdateCheckError.NotConfigured) {
                preferencesRepository.setLastUpdateCheckEpochMs(updateChecker.nowEpochMs())
            }
            _dialogsState.update {
                it.copy(
                    isCheckingUpdates = false,
                    updateCheckResult = result
                )
            }
        }
    }

    fun dismissUpdateCheckDialog() {
        _dialogsState.update { it.copy(updateCheckResult = null) }
    }

    fun showWhatsNewDialog(visible: Boolean) {
        if (visible) emitHaptic(strong = false)
        _dialogsState.update { it.copy(showWhatsNewDialog = visible) }
    }

    fun refreshCrashReports(context: Context) {
        viewModelScope.launch {
            val reports = withContext(Dispatchers.IO) {
                LocalCrashReporter.listReports(context)
            }
            _dialogsState.update { it.copy(crashReports = reports) }
        }
    }

    fun openCrashReportsDialog(context: Context) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            val reports = withContext(Dispatchers.IO) {
                LocalCrashReporter.listReports(context)
            }
            _dialogsState.update {
                it.copy(
                    crashReports = reports,
                    showCrashReportsDialog = true
                )
            }
        }
    }

    fun dismissCrashReportsDialog() {
        _dialogsState.update { it.copy(showCrashReportsDialog = false) }
    }

    fun openFeedbackDialog(context: Context) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            val reports = withContext(Dispatchers.IO) {
                LocalCrashReporter.listReports(context)
            }
            _dialogsState.update {
                it.copy(
                    crashReports = reports,
                    showFeedbackDialog = true
                )
            }
        }
    }

    fun dismissFeedbackDialog() {
        _dialogsState.update { it.copy(showFeedbackDialog = false) }
    }

    fun clearCrashReports(context: Context) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                LocalCrashReporter.clearReports(context)
            }
            _dialogsState.update { it.copy(crashReports = emptyList()) }
        }
    }

    fun clearAllHistory() {
        emitHaptic(strong = true)
        _dialogsState.update { it.copy(showClearHistoryDialog = false) }
        viewModelScope.launch {
            historyRepository.clearAllHistory()
        }
    }

    fun resetSettings() {
        emitHaptic(strong = true)
        _dialogsState.update { it.copy(showResetSettingsDialog = false) }
        viewModelScope.launch {
            preferencesRepository.resetSettings()
            coordinator.syncDefaultDistanceIfReady(SprintDistance.D100M)
            coordinator.syncSprintStartSequenceIfReady(false)
        }
    }

    fun deleteAllUserData(onCompleted: () -> Unit = {}) {
        emitHaptic(strong = true)
        _dialogsState.update {
            it.copy(
                showDeleteAllDataDialog = false,
                crashReports = emptyList()
            )
        }
        viewModelScope.launch {
            coordinator.deleteAllUserData()
            onCompleted()
        }
    }

    fun prepareAllGpxExport(onReadyToPickFile: () -> Unit) {
        emitHaptic(strong = false)
        dataTransfer.prepareAllGpxExport(onReadyToPickFile)
    }

    fun exportAllGpxToUri(context: Context, uri: Uri) {
        dataTransfer.exportAllGpxToUri(context, uri)
    }

    fun prepareCsvExport(onReadyToPickFile: () -> Unit) {
        emitHaptic(strong = false)
        dataTransfer.prepareCsvExport(onReadyToPickFile)
    }

    fun exportCsvToUri(context: Context, uri: Uri) {
        dataTransfer.exportCsvToUri(context, uri)
    }

    fun backupToUri(context: Context, uri: Uri) {
        dataTransfer.backupToUri(context, uri)
    }

    fun inspectBackupUri(context: Context, uri: Uri) {
        dataTransfer.inspectBackupUri(context, uri)
    }

    fun chooseMergeRestore(context: Context) {
        emitHaptic(strong = false)
        dataTransfer.chooseMergeRestore(context)
    }

    fun requestReplaceConfirmation() {
        emitHaptic(strong = false)
        dataTransfer.requestReplaceConfirmation()
    }

    fun backToRestoreOptions() {
        dataTransfer.backToRestoreOptions()
    }

    fun confirmReplaceRestore(context: Context) {
        emitHaptic(strong = true)
        dataTransfer.confirmReplaceRestore(context)
    }

    fun cancelDataTransfer() {
        dataTransfer.cancelActiveTransfer()
    }

    fun dismissDataTransferModal() {
        dataTransfer.dismissModal()
    }

    private fun emitHaptic(strong: Boolean) {
        if (settings.value.hapticFeedbackEnabled) {
            val pattern = if (strong) HapticPattern.FINISH_CELEBRATE else HapticPattern.TAP
            _feedbackEvents.tryEmit(UiFeedbackEvent.Haptic(pattern))
        }
    }

    class Factory(
        private val coordinator: StopwatchCoordinator,
        private val historyRepository: SessionHistoryRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker(),
        private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                coordinator = coordinator,
                historyRepository = historyRepository,
                preferencesRepository = preferencesRepository,
                updateChecker = updateChecker,
                ioDispatcher = ioDispatcher
            ) as T
        }
    }
}
