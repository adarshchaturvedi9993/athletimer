package com.virgees.deltarun.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.map.MapHeatmapOption
import com.virgees.deltarun.map.MapTerrainOption
import com.virgees.deltarun.map.MapTypeOption
import com.virgees.deltarun.map.MapVisualStyle
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.LocalReportRunDialogOpen
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.components.CustomTargetConfigModalSheet
import com.virgees.deltarun.ui.components.LocationDisclosureMode
import com.virgees.deltarun.ui.components.LocationPermissionDisclosureDialog
import com.virgees.deltarun.util.TimeFormatter

@Composable
fun CustomRunFullScreen(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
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
    onUpdateCustomRun: (meters: Int, useGps: Boolean, targetTimeSeconds: Int, lockedMsg: String) -> Unit,
    onExitCustomRun: (String) -> Unit,
    onOpenWarmUp: () -> Unit = {},
    onOpenCoolDown: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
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
    onToggleStartSequence: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val distanceLockedMsg = stringResource(R.string.distance_locked_message)
    var showEditTargetSheet by remember { mutableStateOf(false) }
    var showLocationDisclosure by remember { mutableStateOf(false) }
    val reportRunDialogOpen = LocalReportRunDialogOpen.current
    val anyLocalDialogOpen = showEditTargetSheet || showLocationDisclosure
    DisposableEffect(anyLocalDialogOpen) {
        reportRunDialogOpen("custom_run", anyLocalDialogOpen)
        onDispose { reportRunDialogOpen("custom_run", false) }
    }
    val targetMeters = uiState.customTargetMeters
    val targetTimeSeconds = uiState.customTargetTimeSeconds

    val permissionsToRequest = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onLocationPermissionResult()
    }

    val titleText = when {
        targetMeters > 0 -> stringResource(R.string.distance_custom_title, targetMeters)
        targetTimeSeconds > 0 -> stringResource(
            R.string.distance_custom_time_title,
            TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)
        )
        else -> stringResource(R.string.custom_run_screen_title)
    }

    val subtitle = when {
        targetTimeSeconds > 0 && uiState.targetPaceSecPerKm > 0 -> stringResource(
            R.string.custom_run_goal_time_format,
            "${TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)} · ${
                TimeFormatter.formatPace(uiState.targetPaceSecPerKm)
            }/km"
        )
        targetTimeSeconds > 0 -> stringResource(
            R.string.custom_run_goal_time_format,
            TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)
        )
        else -> stringResource(R.string.custom_run_screen_title)
    }
    val bestGoalRightText = if (targetTimeSeconds > 0) {
        stringResource(
            R.string.custom_run_goal_time_format,
            TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)
        )
    } else {
        null
    }

    UnifiedGpsRunScreen(
        tagPrefix = "custom_run",
        screenTitle = titleText,
        screenSubtitle = subtitle,
        distanceHeaderLabel = titleText,
        stopDialogModeName = titleText,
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
        onExitToHome = onExitCustomRun,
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
        targetMetersGoal = targetMeters.takeIf { it > 0 },
        targetTimeSecondsGoal = targetTimeSeconds.takeIf { targetMeters <= 0 && it > 0 },
        bestRouteRightText = bestGoalRightText,
        showHydrationCue = false,
        unlockedTemplateIds = unlockedTemplateIds,
        rewardedAdStatus = rewardedAdStatus,
        isNetworkConnected = isNetworkConnected,
        onWatchAdToUnlockTemplate = onWatchAdToUnlockTemplate,
        onEditTargetClick = { showEditTargetSheet = true },
        onToggleStartSequence = onToggleStartSequence
    )

    if (showEditTargetSheet) {
        CustomTargetConfigModalSheet(
            initialCustomMeters = uiState.customTargetMeters,
            initialCustomTargetTimeSeconds = uiState.customTargetTimeSeconds,
            initialCustomGpsEnabled = uiState.customGpsEnabled,
            onConfirmCustomRun = { meters, useGps, targetTimeSec ->
                showEditTargetSheet = false
                if (useGps && !gpsTelemetry.hasPermission) {
                    showLocationDisclosure = true
                }
                onUpdateCustomRun(meters, useGps, targetTimeSec, distanceLockedMsg)
            },
            onDismiss = { showEditTargetSheet = false }
        )
    }

    if (showLocationDisclosure) {
        LocationPermissionDisclosureDialog(
            mode = LocationDisclosureMode.FOREGROUND,
            onContinue = {
                showLocationDisclosure = false
                permissionLauncher.launch(permissionsToRequest)
            },
            onDismiss = { showLocationDisclosure = false }
        )
    }
}
