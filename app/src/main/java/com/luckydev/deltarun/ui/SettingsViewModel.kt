package com.luckydev.deltarun.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.data.local.UserPreferencesRepository
import com.luckydev.deltarun.data.repository.SessionHistoryRepository
import com.luckydev.deltarun.data.transfer.DataTransferController
import com.luckydev.deltarun.data.transfer.DataTransferModalState
import com.luckydev.deltarun.diagnostics.CrashReportSummary
import com.luckydev.deltarun.diagnostics.LocalCrashReporter
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.ThemeMode
import com.luckydev.deltarun.domain.model.TickVolume
import com.luckydev.deltarun.engine.SprintStartSequenceController
import com.luckydev.deltarun.engine.StopwatchCoordinator
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.map.MapHeatmapOption
import com.luckydev.deltarun.map.MapTerrainOption
import com.luckydev.deltarun.map.MapTypeOption
import com.luckydev.deltarun.map.MapVisualStyle
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.update.ApkDownloadState
import com.luckydev.deltarun.update.GitHubReleaseInfo
import com.luckydev.deltarun.update.GitHubUpdateChecker
import com.luckydev.deltarun.update.InAppUpdateDownloader
import com.luckydev.deltarun.update.UpdateCheckError
import com.luckydev.deltarun.update.UpdateCheckResult
import com.luckydev.deltarun.widget.WidgetUpdater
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
    val updateCheckResult: UpdateCheckResult? = null,
    val lastUpdateStatus: UpdateCheckResult? = null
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
    private val distributionChannel: DistributionChannel = DistributionChannel.fromBuildConfig(),
    private val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker(distributionChannel = distributionChannel),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val updateDownloader: InAppUpdateDownloader = InAppUpdateDownloader(ioDispatcher = ioDispatcher)
) : ViewModel() {

    val supportsSelfUpdateCheck: Boolean
        get() = distributionChannel.supportsSelfUpdateCheck

    val apkDownloadState: StateFlow<ApkDownloadState> = updateDownloader.state

    val lastUpdateCheckEpochMs: StateFlow<Long> = preferencesRepository.lastUpdateCheckEpochMsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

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

    fun syncAllHistoryToHealthConnect(sessions: List<com.luckydev.deltarun.domain.model.StopwatchSession>) {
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
        if (!distributionChannel.supportsSelfUpdateCheck) return
        emitHaptic(strong = false)
        viewModelScope.launch {
            preferencesRepository.setAutoCheckUpdates(enabled)
        }
    }

    fun checkForUpdatesManually() {
        if (!distributionChannel.supportsSelfUpdateCheck) return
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
                    updateCheckResult = result,
                    lastUpdateStatus = result
                )
            }
        }
    }

    fun startApkDownload(context: Context, release: GitHubReleaseInfo) {
        if (!distributionChannel.supportsSelfUpdateCheck) return
        emitHaptic(strong = false)
        viewModelScope.launch {
            updateDownloader.downloadApk(context.applicationContext, release)
        }
    }

    fun cancelApkDownload() {
        updateDownloader.cancelDownload()
    }

    fun dismissUpdateCheckDialog() {
        if (updateDownloader.state.value !is ApkDownloadState.Downloading) {
            updateDownloader.reset()
        }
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
        private val distributionChannel: DistributionChannel = DistributionChannel.fromBuildConfig(),
        private val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker(distributionChannel = distributionChannel),
        private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                coordinator = coordinator,
                historyRepository = historyRepository,
                preferencesRepository = preferencesRepository,
                distributionChannel = distributionChannel,
                updateChecker = updateChecker,
                ioDispatcher = ioDispatcher
            ) as T
        }
    }
}
