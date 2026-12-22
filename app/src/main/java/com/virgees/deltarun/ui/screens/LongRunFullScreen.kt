package com.virgees.deltarun.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.map.MapHeatmapOption
import com.virgees.deltarun.map.MapTerrainOption
import com.virgees.deltarun.map.MapTypeOption
import com.virgees.deltarun.map.MapVisualStyle
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.util.TimeFormatter

@Composable
fun LongRunFullScreen(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    longestRunSession: StopwatchSession?,
    @Suppress("UNUSED_PARAMETER") backgroundReadiness: BackgroundReadinessState = BackgroundReadinessState(),
    offlineMapState: OfflineMapUiState = OfflineMapUiState(),
    allSessions: List<StopwatchSession> = emptyList(),
    onSelectMapStyle: (MapVisualStyle) -> Unit = {},
    onSelectMapType: (MapTypeOption) -> Unit = {},
    onSelectMapHeatmap: (MapHeatmapOption) -> Unit = {},
    onTogglePointsOfInterest: (Boolean) -> Unit = {},
    onToggleBikeLanes: (Boolean) -> Unit = {},
    onSelectMapTerrain: (MapTerrainOption) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDownloadMap: () -> Unit = {},
    onCancelMapDownload: () -> Unit = {},
    onClearMapCache: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenBackgroundPermissions: () -> Unit = {},
    onExitLongRun: (String) -> Unit,
    onOpenWarmUp: () -> Unit,
    onOpenCoolDown: () -> Unit,
    onOpenHistory: () -> Unit,
    onLocationPermissionResult: () -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onNewRun: () -> Unit,
    onConfirmStop: () -> Unit,
    onConfirmStopWithMetadata: (com.virgees.deltarun.domain.model.SessionLogMetadata) -> Unit = { _ -> onConfirmStop() },
    onDismissStopConfirmation: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onSaveInterrupted: () -> Unit,
    onResumeInterrupted: () -> Unit,
    onDiscardInterrupted: () -> Unit,
    unlockedTemplateIds: Set<String> = emptySet(),
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit = { _, onUnlocked -> onUnlocked() },
    onToggleTheme: (() -> Unit)? = null,
    onToggleVoiceCoach: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val showHydrationCue = isRunning && (uiState.elapsedMs >= 1_200_000L || gpsTelemetry.exactMeters >= 3000)
    val bestRouteRightText = longestRunSession
        ?.takeIf { it.effectiveDistanceCm > 0L }
        ?.let {
            stringResource(
                R.string.long_run_best_distance_format,
                TimeFormatter.formatCentimeterDistance(it.effectiveDistanceCm)
            )
        }

    UnifiedGpsRunScreen(
        tagPrefix = "long_run",
        screenTitle = stringResource(R.string.distance_long_run_title),
        screenSubtitle = stringResource(R.string.long_run_real_tracking_note),
        distanceHeaderLabel = stringResource(R.string.gps_distance_label),
        stopDialogModeName = stringResource(R.string.distance_long_run_title),
        uiState = uiState,
        gpsTelemetry = gpsTelemetry,
        settings = settings,
        offlineMapState = offlineMapState,
        historicalSessions = allSessions,
        onSelectMapStyle = onSelectMapStyle,
        onSelectMapType = onSelectMapType,
        onSelectMapHeatmap = onSelectMapHeatmap,
        onTogglePointsOfInterest = onTogglePointsOfInterest,
        onToggleBikeLanes = onToggleBikeLanes,
        onSelectMapTerrain = onSelectMapTerrain,
        onOpenSettings = onOpenSettings,
        onDownloadMap = onDownloadMap,
        onCancelMapDownload = onCancelMapDownload,
        onClearMapCache = onClearMapCache,
        onExitToHome = onExitLongRun,
        onOpenWarmUp = onOpenWarmUp,
        onOpenCoolDown = onOpenCoolDown,
        onOpenHistory = onOpenHistory,
        onLocationPermissionResult = onLocationPermissionResult,
        onStartOrResume = onStartOrResume,
        onPause = onPause,
        onStop = onStop,
        onNewRun = onNewRun,
        onConfirmStop = onConfirmStop,
        onConfirmStopWithMetadata = onConfirmStopWithMetadata,
        onDismissStopConfirmation = onDismissStopConfirmation,
        onConfirmDiscard = onConfirmDiscard,
        onDismissDiscard = onDismissDiscard,
        onSaveInterrupted = onSaveInterrupted,
        onResumeInterrupted = onResumeInterrupted,
        onDiscardInterrupted = onDiscardInterrupted,
        modifier = modifier,
        targetMetersGoal = null,
        bestRouteRightText = bestRouteRightText,
        showHydrationCue = showHydrationCue,
        unlockedTemplateIds = unlockedTemplateIds,
        rewardedAdStatus = rewardedAdStatus,
        isNetworkConnected = isNetworkConnected,
        onWatchAdToUnlockTemplate = onWatchAdToUnlockTemplate,
        onEditTargetClick = null,
        onToggleTheme = onToggleTheme,
        onToggleVoiceCoach = onToggleVoiceCoach
    )
}
