package com.luckydev.deltarun.ui

import android.content.Context
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.data.local.UserPreferencesRepository
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.ThemeMode
import com.luckydev.deltarun.domain.model.TickVolume
import com.luckydev.deltarun.engine.StopwatchCoordinator
import com.luckydev.deltarun.map.MapHeatmapOption
import com.luckydev.deltarun.map.MapTerrainOption
import com.luckydev.deltarun.map.MapTypeOption
import com.luckydev.deltarun.map.MapVisualStyle
import com.luckydev.deltarun.update.GitHubReleaseInfo
import com.luckydev.deltarun.update.GitHubUpdateChecker
import com.luckydev.deltarun.update.UpdateCheckResult
import com.luckydev.deltarun.update.WhatsNewTracker
import com.luckydev.deltarun.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class DeltaRunReleaseUpdateDelegate(
    private val scope: CoroutineScope,
    private val preferencesRepository: UserPreferencesRepository,
    private val distributionChannel: DistributionChannel,
    private val updateChecker: GitHubUpdateChecker
) {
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

    fun evaluateWhatsNewOnLaunch(currentVersionCode: Int) {
        if (hasEvaluatedWhatsNew) return
        hasEvaluatedWhatsNew = true
        scope.launch {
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
        if (!distributionChannel.supportsSelfUpdateCheck) return
        if (hasEvaluatedAutoUpdate) return
        hasEvaluatedAutoUpdate = true
        scope.launch {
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
        if (!distributionChannel.supportsSelfUpdateCheck) return
        _autoAvailableUpdate.value = null
        _autoUpdateDialogRelease.value = release
    }

    fun dismissAutoUpdateBanner() {
        _autoAvailableUpdate.value = null
    }

    fun dismissAutoUpdateDetails() {
        _autoUpdateDialogRelease.value = null
    }

    fun reset() {
        hasEvaluatedWhatsNew = false
        hasEvaluatedAutoUpdate = false
        _autoAvailableUpdate.value = null
        _autoUpdateDialogRelease.value = null
        _showWhatsNewDialog.value = false
        _whatsNewMinVersionExclusive.value = null
    }
}

internal class DeltaRunPreferencesDelegate(
    private val scope: CoroutineScope,
    private val coordinator: StopwatchCoordinator,
    private val preferencesRepository: UserPreferencesRepository,
    private val settings: StateFlow<AppSettings>,
    private val localFeedbackEvents: MutableSharedFlow<UiFeedbackEvent>,
    private val emitHaptic: (HapticPattern) -> Unit
) {
    fun setDailyFitnessGoals(
        stepsGoal: Int,
        distanceGoalMeters: Int,
        caloriesGoalKcal: Int,
        activeMinutesGoal: Int,
        hydrationGoalMl: Int,
        weeklyRunsGoal: Int? = null,
        weeklyDistanceGoalMeters: Int? = null
    ) {
        emitHaptic(HapticPattern.TAP)
        scope.launch {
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

    fun unlockProWidget(widgetId: String, context: Context) {
        scope.launch {
            preferencesRepository.unlockProWidget(widgetId)
            WidgetUpdater.updateAll(context.applicationContext)
        }
    }

    fun unlockShareTemplate(templateId: String) {
        scope.launch {
            preferencesRepository.unlockShareTemplate(templateId)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setTickSoundEnabled(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        if (!enabled) coordinator.stopAudio()
        scope.launch { preferencesRepository.setTickSoundEnabled(enabled) }
    }

    fun setTickVolume(volume: TickVolume) {
        emitHaptic(HapticPattern.TAP)
        scope.launch {
            preferencesRepository.setTickVolume(volume)
            if (settings.value.tickSoundEnabled) {
                coordinator.playPreviewTick(volume.gain)
            }
        }
    }

    fun setDefaultDistance(distance: SprintDistance) {
        emitHaptic(HapticPattern.TAP)
        scope.launch {
            preferencesRepository.setDefaultDistance(distance)
            coordinator.syncDefaultDistanceIfReady(distance)
        }
    }

    fun setVolumeControlsEnabled(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setVolumeControlsEnabled(enabled) }
    }

    fun setVolumeAllowWhenMusicPlaying(allowed: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch {
            preferencesRepository.setVolumeAllowWhenMusicPlaying(allowed)
            preferencesRepository.markVolumeMusicControlPrompted()
        }
    }

    fun setMapVisualStyle(style: MapVisualStyle) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setMapVisualStyle(style) }
    }

    fun setMapType(type: MapTypeOption) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setMapType(type) }
    }

    fun setMapHeatmap(heatmap: MapHeatmapOption) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setMapHeatmap(heatmap) }
    }

    fun setShowPointsOfInterest(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setShowPointsOfInterest(enabled) }
    }

    fun setShowBikeLanes(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setShowBikeLanes(enabled) }
    }

    fun setMapTerrain(terrain: MapTerrainOption) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setMapTerrain(terrain) }
    }

    fun setStopConfirmation(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setStopConfirmation(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setKeepScreenAwake(enabled) }
    }

    fun setShowCentiseconds(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setShowCentiseconds(enabled) }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setAnimationsEnabled(enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        scope.launch { preferencesRepository.setHapticFeedbackEnabled(enabled) }
    }

    fun setAutoPauseEnabled(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setAutoPauseEnabled(enabled) }
    }

    fun setWarmUpGuideEnabled(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setWarmUpGuideEnabled(enabled) }
    }

    fun setCoolDownGuideEnabled(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        scope.launch { preferencesRepository.setCoolDownGuideEnabled(enabled) }
    }

    fun setVoiceCoachEnabled(enabled: Boolean) {
        emitHaptic(HapticPattern.TAP)
        if (!enabled) coordinator.stopVoiceCoach()
        scope.launch { preferencesRepository.setVoiceCoachEnabled(enabled) }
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

    fun playUiClick() {
        coordinator.playUiClickSound()
        emitHaptic(HapticPattern.TAP)
    }

    fun previewPaceHaptic(pattern: HapticPattern) {
        coordinator.playUiClickSound()
        localFeedbackEvents.tryEmit(UiFeedbackEvent.Haptic(pattern))
    }

    fun resetSettings() {
        emitHaptic(HapticPattern.FINISH_CELEBRATE)
        scope.launch {
            preferencesRepository.resetSettings()
            coordinator.syncDefaultDistanceIfReady(SprintDistance.D100M)
            coordinator.syncSprintStartSequenceIfReady(false)
        }
    }
}
