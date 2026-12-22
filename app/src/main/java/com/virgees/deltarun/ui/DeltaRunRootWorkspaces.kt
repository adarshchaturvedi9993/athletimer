package com.virgees.deltarun.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.virgees.deltarun.ads.AdsUiState
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.navigation.ROUTE_HISTORY
import com.virgees.deltarun.ui.navigation.ROUTE_SETTINGS
import com.virgees.deltarun.ui.screens.CoolDownStretchScreen
import com.virgees.deltarun.ui.screens.CustomRunFullScreen
import com.virgees.deltarun.ui.screens.LongRunFullScreen
import com.virgees.deltarun.ui.screens.WarmUpStretchScreen

internal enum class Stage2Workspace {
    WARM_UP,
    COOL_DOWN,
    LONG_RUN,
    CUSTOM_RUN,
    MAIN_SCAFFOLD
}

internal fun AnimatedContentTransitionScope<Stage2Workspace>.workspaceTransitionSpec(
    animationsEnabled: Boolean
): ContentTransform {
    if (!animationsEnabled) {
        return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
    }
    val involvesGuide = targetState == Stage2Workspace.WARM_UP ||
        targetState == Stage2Workspace.COOL_DOWN ||
        initialState == Stage2Workspace.WARM_UP ||
        initialState == Stage2Workspace.COOL_DOWN
    return if (involvesGuide) {
        (slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 8 } + fadeIn(tween(240))) togetherWith
            (slideOutVertically(tween(220)) { it / 10 } + fadeOut(tween(180)))
    } else {
        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
    }
}

@Composable
internal fun DeltaRunRootWarmUpScreen(
    viewModel: DeltaRunViewModel,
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
        onSkipWarmUp = onCloseWarmUp,
        onToggleTheme = {
            val nextMode = if (settings.themeMode == com.virgees.deltarun.domain.model.ThemeMode.LIGHT) {
                com.virgees.deltarun.domain.model.ThemeMode.DARK
            } else {
                com.virgees.deltarun.domain.model.ThemeMode.LIGHT
            }
            viewModel.setThemeMode(nextMode)
        }
    )
}

@Composable
internal fun DeltaRunRootCoolDownScreen(
    viewModel: DeltaRunViewModel,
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
        onSkipCoolDown = onCloseCoolDown,
        onToggleTheme = {
            val nextMode = if (settings.themeMode == com.virgees.deltarun.domain.model.ThemeMode.LIGHT) {
                com.virgees.deltarun.domain.model.ThemeMode.DARK
            } else {
                com.virgees.deltarun.domain.model.ThemeMode.LIGHT
            }
            viewModel.setThemeMode(nextMode)
        }
    )
}

@Composable
internal fun DeltaRunRootLongRunWorkspace(
    viewModel: DeltaRunViewModel,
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
        onConfirmStopWithMetadata = viewModel::confirmStopSession,
        onDismissStopConfirmation = viewModel::dismissStopConfirmation,
        onConfirmDiscard = viewModel::confirmDiscardSession,
        onDismissDiscard = viewModel::dismissDiscardDialog,
        onSaveInterrupted = viewModel::saveInterruptedSession,
        onResumeInterrupted = viewModel::resumeInterruptedSession,
        onDiscardInterrupted = viewModel::discardInterruptedSession,
        unlockedTemplateIds = unlockedShareTemplates,
        rewardedAdStatus = adsUiState.effectiveRewardedStatus(),
        isNetworkConnected = adsUiState.isNetworkConnected,
        onWatchAdToUnlockTemplate = onWatchAdToUnlockShareTemplate,
        onToggleTheme = {
            val nextMode = if (isDark) {
                com.virgees.deltarun.domain.model.ThemeMode.LIGHT
            } else {
                com.virgees.deltarun.domain.model.ThemeMode.DARK
            }
            viewModel.setThemeMode(nextMode)
        },
        onToggleVoiceCoach = {
            viewModel.setVoiceCoachEnabled(!settings.voiceCoachEnabled)
        }
    )
}

@Composable
internal fun DeltaRunRootCustomRunWorkspace(
    viewModel: DeltaRunViewModel,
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
        onConfirmStopWithMetadata = viewModel::confirmStopSession,
        onDismissStopConfirmation = viewModel::dismissStopConfirmation,
        onConfirmDiscard = viewModel::confirmDiscardSession,
        onDismissDiscard = viewModel::dismissDiscardDialog,
        onSaveInterrupted = viewModel::saveInterruptedSession,
        onResumeInterrupted = viewModel::resumeInterruptedSession,
        onDiscardInterrupted = viewModel::discardInterruptedSession,
        unlockedTemplateIds = unlockedShareTemplates,
        rewardedAdStatus = adsUiState.effectiveRewardedStatus(),
        isNetworkConnected = adsUiState.isNetworkConnected,
        onWatchAdToUnlockTemplate = onWatchAdToUnlockShareTemplate,
        onToggleStartSequence = viewModel::toggleRunStartSequence
    )
}
