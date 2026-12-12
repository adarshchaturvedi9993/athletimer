package com.luckydev.athletimer.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.luckydev.athletimer.data.local.UserPreferencesRepository
import com.luckydev.athletimer.data.repository.SessionHistoryRepository
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.domain.model.TickVolume
import com.luckydev.athletimer.engine.StopwatchCoordinator
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.map.MapHeatmapOption
import com.luckydev.athletimer.map.MapTerrainOption
import com.luckydev.athletimer.map.MapTypeOption
import com.luckydev.athletimer.map.MapVisualStyle
import com.luckydev.athletimer.map.OfflineMapUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsDialogsState(
    val showClearHistoryDialog: Boolean = false,
    val showResetSettingsDialog: Boolean = false,
    val showDeleteAllDataDialog: Boolean = false
)

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val totalSessionCount: Int = 0,
    val dialogs: SettingsDialogsState = SettingsDialogsState()
)

class SettingsViewModel(
    private val coordinator: StopwatchCoordinator,
    private val historyRepository: SessionHistoryRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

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

    fun syncAllHistoryToHealthConnect(sessions: List<com.luckydev.athletimer.domain.model.StopwatchSession>) {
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
        }
    }

    fun deleteAllUserData(onCompleted: () -> Unit = {}) {
        emitHaptic(strong = true)
        _dialogsState.update { it.copy(showDeleteAllDataDialog = false) }
        viewModelScope.launch {
            coordinator.deleteAllUserData()
            onCompleted()
        }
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
        private val preferencesRepository: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                coordinator = coordinator,
                historyRepository = historyRepository,
                preferencesRepository = preferencesRepository
            ) as T
        }
    }
}
