package com.luckydev.stopwatch.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.luckydev.stopwatch.ads.AdsUiState
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.GpsRunTelemetry
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.StopwatchSession
import com.luckydev.stopwatch.domain.model.StopwatchStatus
import com.luckydev.stopwatch.location.BackgroundReadinessState
import com.luckydev.stopwatch.map.OfflineMapUiState
import com.luckydev.stopwatch.share.HighlightTemplateStyle
import com.luckydev.stopwatch.ui.navigation.ROUTE_HISTORY
import com.luckydev.stopwatch.ui.navigation.ROUTE_SETTINGS
import com.luckydev.stopwatch.ui.screens.CoolDownStretchScreen
import com.luckydev.stopwatch.ui.screens.CustomRunFullScreen
import com.luckydev.stopwatch.ui.screens.LongRunFullScreen
import com.luckydev.stopwatch.ui.screens.WarmUpStretchScreen

@Composable
internal fun AthletimerRootWarmUpScreen(
    viewModel: AthletimerViewModel,
    settings: AppSettings,
    onTrackHomeRoute: () -> Unit,
    onCloseWarmUp: () -> Unit
) {
    SideEffect { onTrackHomeRoute() }
    WarmUpStretchScreen(
        animationsEnabled = settings.animationsEnabled,
        voiceCoachEnabled = settings.voiceCoachEnabled,
        onToggleVoiceCoach = { viewModel.setVoiceCoachEnabled(!settings.voiceCoachEnabled) },
        onExerciseStartCue = viewModel::onExerciseStart,
        onExerciseSwitchCue = viewModel::onExerciseSwitchSides,
        onExerciseCountdownTick = viewModel::onExerciseCountdownTick,
        onCoachCompleteFanfare = viewModel::playWarmUpCompleteFanfare,
        onStopVoiceCoach = viewModel::stopVoiceCoach,
        onUiClick = viewModel::playUiClick,
        onFinishWarmUp = onCloseWarmUp,
        onSkipWarmUp = onCloseWarmUp
    )
}

@Composable
internal fun AthletimerRootCoolDownScreen(
    viewModel: AthletimerViewModel,
    settings: AppSettings,
    onTrackHomeRoute: () -> Unit,
    onCloseCoolDown: () -> Unit
) {
    SideEffect { onTrackHomeRoute() }
    CoolDownStretchScreen(
        animationsEnabled = settings.animationsEnabled,
        voiceCoachEnabled = settings.voiceCoachEnabled,
        onToggleVoiceCoach = { viewModel.setVoiceCoachEnabled(!settings.voiceCoachEnabled) },
        onExerciseStartCue = viewModel::onExerciseStart,
        onExerciseSwitchCue = viewModel::onExerciseSwitchSides,
        onExerciseCountdownTick = viewModel::onExerciseCountdownTick,
        onCoachCompleteFanfare = viewModel::playWarmUpCompleteFanfare,
        onStopVoiceCoach = viewModel::stopVoiceCoach,
        onUiClick = viewModel::playUiClick,
        onFinishCoolDown = onCloseCoolDown,
        onSkipCoolDown = onCloseCoolDown
    )
}

@Composable
internal fun AthletimerRootLongRunWorkspace(
    viewModel: AthletimerViewModel,
    stopwatchState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    longestRunSession: StopwatchSession?,
    backgroundReadiness: BackgroundReadinessState,
    offlineMapState: OfflineMapUiState,
    allSessions: List<StopwatchSession>,
    unlockedShareTemplates: Set<String>,
    adsUiState: AdsUiState,
    isDark: Boolean,
    lastNonLongDistance: SprintDistance,
    onGpsStartOrResume: () -> Unit,
    onShowBackgroundPermissionsDialog: () -> Unit,
    onShowWarmUpGuide: () -> Unit,
    onShowCoolDownGuide: () -> Unit,
    onOpenTabRoute: (String) -> Unit,
    onExitToSprint: (SprintDistance, String) -> Unit,
    onWatchAdToUnlockShareTemplate: (HighlightTemplateStyle, () -> Unit) -> Unit
) {
    LongRunFullScreen(
        uiState = stopwatchState,
        gpsTelemetry = gpsTelemetry,
        settings = settings,
        longestRunSession = longestRunSession,
        backgroundReadiness = backgroundReadiness,
        offlineMapState = offlineMapState,
        allSessions = allSessions,
        onSelectMapStyle = viewModel::setMapVisualStyle,
        onSelectMapType = viewModel::setMapType,
        onSelectMapHeatmap = viewModel::setMapHeatmap,
        onTogglePointsOfInterest = viewModel::setShowPointsOfInterest,
        onToggleBikeLanes = viewModel::setShowBikeLanes,
        onSelectMapTerrain = viewModel::setMapTerrain,
        onOpenSettings = { onOpenTabRoute(ROUTE_SETTINGS) },
        onDownloadMap = { viewModel.downloadOfflineMap(isDarkTheme = isDark) },
        onCancelMapDownload = viewModel::cancelOfflineMapDownload,
        onClearMapCache = viewModel::clearOfflineMapCache,
        onOpenBackgroundPermissions = onShowBackgroundPermissionsDialog,
        onExitLongRun = { lockedMsg -> onExitToSprint(lastNonLongDistance, lockedMsg) },
        onOpenWarmUp = onShowWarmUpGuide,
        onOpenCoolDown = onShowCoolDownGuide,
        onOpenHistory = {
            if (stopwatchState.status == StopwatchStatus.COMPLETED ||
                stopwatchState.status == StopwatchStatus.READY
            ) {
                onOpenTabRoute(ROUTE_HISTORY)
            }
        },
        onLocationPermissionResult = viewModel::onLocationPermissionResult,
        onStartOrResume = onGpsStartOrResume,
        onPause = viewModel::onPauseClicked,
        onStop = viewModel::onStopClicked,
        onNewRun = viewModel::onNewRunClicked,
        onConfirmStop = viewModel::confirmStopSession,
        onDismissStopConfirmation = viewModel::dismissStopConfirmation,
        onConfirmDiscard = viewModel::confirmDiscardSession,
        onDismissDiscard = viewModel::dismissDiscardDialog,
        onSaveInterrupted = viewModel::saveInterruptedSession,
        onResumeInterrupted = viewModel::resumeInterruptedSession,
        onDiscardInterrupted = viewModel::discardInterruptedSession,
        unlockedTemplateIds = unlockedShareTemplates,
        rewardedAdStatus = adsUiState.rewardedStatus,
        isNetworkConnected = adsUiState.isNetworkConnected,
        onWatchAdToUnlockTemplate = onWatchAdToUnlockShareTemplate
    )
}

@Composable
internal fun AthletimerRootCustomRunWorkspace(
    viewModel: AthletimerViewModel,
    stopwatchState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    allSessions: List<StopwatchSession>,
    unlockedShareTemplates: Set<String>,
    adsUiState: AdsUiState,
    isDark: Boolean,
    lastNonLongDistance: SprintDistance,
    onGpsStartOrResume: () -> Unit,
    onShowBackgroundPermissionsDialog: () -> Unit,
    onShowWarmUpGuide: () -> Unit,
    onShowCoolDownGuide: () -> Unit,
    onOpenTabRoute: (String) -> Unit,
    onExitToSprint: (SprintDistance, String) -> Unit,
    onWatchAdToUnlockShareTemplate: (HighlightTemplateStyle, () -> Unit) -> Unit
) {
    CustomRunFullScreen(
        uiState = stopwatchState,
        gpsTelemetry = gpsTelemetry,
        settings = settings,
        offlineMapState = offlineMapState,
        allSessions = allSessions,
        onSelectMapStyle = viewModel::setMapVisualStyle,
        onSelectMapType = viewModel::setMapType,
        onSelectMapHeatmap = viewModel::setMapHeatmap,
        onTogglePointsOfInterest = viewModel::setShowPointsOfInterest,
        onToggleBikeLanes = viewModel::setShowBikeLanes,
        onSelectMapTerrain = viewModel::setMapTerrain,
        onOpenSettings = { onOpenTabRoute(ROUTE_SETTINGS) },
        onDownloadMap = { viewModel.downloadOfflineMap(isDarkTheme = isDark) },
        onCancelMapDownload = viewModel::cancelOfflineMapDownload,
        onClearMapCache = viewModel::clearOfflineMapCache,
        onOpenBackgroundPermissions = onShowBackgroundPermissionsDialog,
        onUpdateCustomRun = { meters, useGps, targetTimeSec, lockedMsg ->
            viewModel.selectCustomRun(meters, useGps, lockedMsg, targetTimeSec)
        },
        onExitCustomRun = { lockedMsg -> onExitToSprint(lastNonLongDistance, lockedMsg) },
        onOpenWarmUp = onShowWarmUpGuide,
        onOpenCoolDown = onShowCoolDownGuide,
        onOpenHistory = {
            if (stopwatchState.status == StopwatchStatus.COMPLETED ||
                stopwatchState.status == StopwatchStatus.READY
            ) {
                onOpenTabRoute(ROUTE_HISTORY)
            }
        },
        onLocationPermissionResult = viewModel::onLocationPermissionResult,
        onStartOrResume = onGpsStartOrResume,
        onPause = viewModel::onPauseClicked,
        onStop = viewModel::onStopClicked,
        onNewRun = viewModel::onNewRunClicked,
        onConfirmStop = viewModel::confirmStopSession,
        onDismissStopConfirmation = viewModel::dismissStopConfirmation,
        onConfirmDiscard = viewModel::confirmDiscardSession,
        onDismissDiscard = viewModel::dismissDiscardDialog,
        onSaveInterrupted = viewModel::saveInterruptedSession,
        onResumeInterrupted = viewModel::resumeInterruptedSession,
        onDiscardInterrupted = viewModel::discardInterruptedSession,
        unlockedTemplateIds = unlockedShareTemplates,
        rewardedAdStatus = adsUiState.rewardedStatus,
        isNetworkConnected = adsUiState.isNetworkConnected,
        onWatchAdToUnlockTemplate = onWatchAdToUnlockShareTemplate,
        onToggleStartSequence = viewModel::toggleRunStartSequence
    )
}
