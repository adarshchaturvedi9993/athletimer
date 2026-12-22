package com.virgees.deltarun.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.config.LocalFeatureFlagsProvider
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.SessionLogMetadata
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.map.MapHeatmapOption
import com.virgees.deltarun.map.MapTerrainOption
import com.virgees.deltarun.map.MapTypeOption
import com.virgees.deltarun.map.MapVisualStyle
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.LocalReportRunDialogOpen
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.components.MapOptionsBottomSheet
import com.virgees.deltarun.ui.components.RunMapView
import com.virgees.deltarun.ui.components.StartSequenceToggleChip
import com.virgees.deltarun.ui.screens.runtracking.RunTrackingDialogs
import com.virgees.deltarun.ui.screens.runtracking.RunTrackingDockedTelemetryPanel
import com.virgees.deltarun.ui.screens.runtracking.RunTrackingFloatingTopBar
import com.virgees.deltarun.ui.screens.runtracking.RunTrackingRightMapControls
import com.virgees.deltarun.ui.screens.runtracking.RunTrackingSheetControls
import com.virgees.deltarun.ui.screens.runtracking.RunTrackingStatusBanner
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors

@Composable
fun UnifiedGpsRunScreen(
    tagPrefix: String,
    screenTitle: String,
    screenSubtitle: String,
    @Suppress("UNUSED_PARAMETER") distanceHeaderLabel: String,
    stopDialogModeName: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    historicalSessions: List<StopwatchSession> = emptyList(),
    onSelectMapStyle: (MapVisualStyle) -> Unit = {},
    onSelectMapType: (MapTypeOption) -> Unit = {},
    onSelectMapHeatmap: (MapHeatmapOption) -> Unit = {},
    onTogglePointsOfInterest: (Boolean) -> Unit = {},
    onToggleBikeLanes: (Boolean) -> Unit = {},
    onSelectMapTerrain: (MapTerrainOption) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDownloadMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    onClearMapCache: () -> Unit,
    onExitToHome: (String) -> Unit,
    onOpenWarmUp: () -> Unit,
    onOpenCoolDown: () -> Unit,
    onOpenHistory: () -> Unit,
    onLocationPermissionResult: () -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onNewRun: () -> Unit,
    onConfirmStop: () -> Unit,
    onConfirmStopWithMetadata: (SessionLogMetadata) -> Unit = { _ -> onConfirmStop() },
    onDismissStopConfirmation: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onSaveInterrupted: () -> Unit,
    onResumeInterrupted: () -> Unit,
    onDiscardInterrupted: () -> Unit,
    modifier: Modifier = Modifier,
    targetMetersGoal: Int? = null,
    targetTimeSecondsGoal: Int? = null,
    @Suppress("UNUSED_PARAMETER") bestRouteRightText: String? = null,
    showHydrationCue: Boolean = false,
    unlockedTemplateIds: Set<String> = emptySet(),
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit = { _, onUnlocked -> onUnlocked() },
    onEditTargetClick: (() -> Unit)? = null,
    onToggleStartSequence: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    onToggleVoiceCoach: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val featureFlags = LocalFeatureFlagsProvider.current
    val distanceLockedMsg = stringResource(R.string.distance_locked_message)
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val isLocked = isRunning || uiState.status == StopwatchStatus.PAUSED
    val primaryContentColor = colors.onAccent

    var showFullScreenMap by remember { mutableStateOf(false) }
    var showMapThemeSheet by remember { mutableStateOf(false) }
    var showShareHighlightDialog by remember { mutableStateOf(false) }
    val reportRunDialogOpen = LocalReportRunDialogOpen.current
    val anyLocalDialogOpen = showFullScreenMap || showMapThemeSheet || showShareHighlightDialog
    DisposableEffect(anyLocalDialogOpen) {
        reportRunDialogOpen("run_tracking", anyLocalDialogOpen)
        onDispose { reportRunDialogOpen("run_tracking", false) }
    }
    var metricsExpanded by remember { mutableStateOf(false) }
    var is3DMode by remember { mutableStateOf(featureFlags.enable3DMapView) }
    var followRunner by remember { mutableStateOf(true) }
    var cameraBearingDeg by remember { mutableFloatStateOf(gpsTelemetry.currentBearingDeg) }
    var recenterTick by remember { mutableIntStateOf(0) }
    var resetNorthTick by remember { mutableIntStateOf(0) }

    val targetMeters = targetMetersGoal?.coerceAtLeast(1)
    val targetCm = targetMeters?.let { it.toLong() * 100L } ?: 0L
    val targetTimeMs = targetTimeSecondsGoal?.takeIf { it > 0 }?.let { it.toLong() * 1000L } ?: 0L
    val progressFraction = when {
        targetCm > 0L -> (gpsTelemetry.exactDistanceCm.toFloat() / targetCm.toFloat()).coerceIn(0f, 1f)
        targetTimeMs > 0L -> (uiState.elapsedMs.toFloat() / targetTimeMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val remainingCm = (targetCm - gpsTelemetry.exactDistanceCm).coerceAtLeast(0L)

    val livePulse: Float = if (isRunning && settings.animationsEnabled) {
        val liveTransition = rememberInfiniteTransition(label = "${tagPrefix}_live")
        val animPulse by liveTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "${tagPrefix}_pulse"
        )
        animPulse
    } else {
        1f
    }
    val dotScale = if (isRunning && settings.animationsEnabled) 0.9f + livePulse * 0.35f else 1f

    BackHandler {
        onExitToHome(distanceLockedMsg)
    }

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
    var showLocationDisclosure by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onLocationPermissionResult()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("${tagPrefix}_fullscreen")
    ) {
        // 1. Edge-to-edge full-screen live map canvas
        RunMapView(
            points = gpsTelemetry.routePoints,
            currentLat = gpsTelemetry.currentLatitude,
            currentLon = gpsTelemetry.currentLongitude,
            currentBearingDeg = gpsTelemetry.currentBearingDeg,
            isActive = isRunning,
            animationsEnabled = settings.animationsEnabled,
            mapState = offlineMapState,
            onDownloadMap = onDownloadMap,
            onCancelDownload = onCancelMapDownload,
            interactiveGestures = true,
            showBuiltInHud = false,
            is3DModeOverride = is3DMode || settings.mapTerrain != MapTerrainOption.NONE,
            recenterRequestTick = recenterTick,
            resetNorthRequestTick = resetNorthTick,
            onFollowRunnerChanged = { followRunner = it },
            onBearingChanged = { cameraBearingDeg = it },
            visualStyleOverride = settings.mapVisualStyle,
            mapType = settings.mapType,
            mapHeatmap = settings.mapHeatmap,
            showPointsOfInterest = settings.showPointsOfInterest,
            showBikeLanes = settings.showBikeLanes,
            mapTerrain = settings.mapTerrain,
            historicalSessions = historicalSessions,
            onVisualStyleChange = onSelectMapStyle,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top floating circular Back, Center Goal/Mode pill, and Settings gear
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val topSubtitle = when {
                onEditTargetClick != null && !isLocked -> stringResource(R.string.run_hud_tap_edit_target)
                uiState.status == StopwatchStatus.READY -> stringResource(R.string.run_hud_tap_warmup_cue)
                else -> screenSubtitle
            }
            RunTrackingFloatingTopBar(
                tagPrefix = tagPrefix,
                screenTitle = screenTitle,
                screenSubtitle = topSubtitle,
                isLocked = isLocked,
                isRunning = isRunning,
                distanceLockedMsg = distanceLockedMsg,
                hasEditTarget = onEditTargetClick != null,
                onExitToHome = onExitToHome,
                onOpenSettings = onOpenSettings,
                onPillClick = {
                    if (!isLocked) {
                        if (onEditTargetClick != null) onEditTargetClick() else onOpenWarmUp()
                    }
                },
                gpsTelemetry = gpsTelemetry,
                onRequestLocationPermission = { showLocationDisclosure = true },
                onToggleTheme = onToggleTheme,
                onOpenLayers = { showMapThemeSheet = true }
            )
        }

        // 3. Bottom docked stack: Right map controls -> Status banner -> Telemetry panel -> Control sheet
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End
            ) {
                RunTrackingRightMapControls(
                    tagPrefix = tagPrefix,
                    activeMapStyle = settings.mapVisualStyle,
                    activeMapType = settings.mapType,
                    activeHeatmap = settings.mapHeatmap,
                    showBikeLanes = settings.showBikeLanes,
                    activeTerrain = settings.mapTerrain,
                    enable3DMapView = featureFlags.enable3DMapView,
                    is3DMode = is3DMode || settings.mapTerrain != MapTerrainOption.NONE,
                    followRunner = followRunner,
                    cameraBearingDeg = cameraBearingDeg,
                    onOpenLayers = { showMapThemeSheet = true },
                    onToggle3D = { is3DMode = !is3DMode },
                    onRecenterOrResetNorth = {
                        if (!followRunner) {
                            recenterTick++
                        } else {
                            resetNorthTick++
                        }
                    }
                )
            }

            Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                RunTrackingStatusBanner(
                    uiState = uiState,
                    showHydrationCue = showHydrationCue
                )
            }

            if (uiState.volumeBanner != null ||
                (uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity) ||
                showHydrationCue
            ) {
                Spacer(modifier = Modifier.height(6.dp))
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp)
            ) {
                RunTrackingDockedTelemetryPanel(
                    tagPrefix = tagPrefix,
                    uiState = uiState,
                    gpsTelemetry = gpsTelemetry,
                    settings = settings,
                    targetMeters = targetMeters,
                    targetTimeSecondsGoal = targetTimeSecondsGoal,
                    progressFraction = progressFraction,
                    remainingCm = remainingCm,
                    isRunning = isRunning,
                    isCompleted = isCompleted,
                    isLocked = isLocked,
                    livePulse = livePulse,
                    dotScale = dotScale,
                    metricsExpanded = metricsExpanded,
                    onToggleExpanded = { metricsExpanded = !metricsExpanded },
                    onRequestLocationPermission = { showLocationDisclosure = true },
                    onEditTargetClick = onEditTargetClick,
                    onStartOrResume = onStartOrResume,
                    onPause = onPause,
                    onStop = onStop,
                    onNewRun = onNewRun,
                    onShareClick = { showShareHighlightDialog = true },
                    onToggleVoiceCoach = onToggleVoiceCoach,
                    onOpenWarmUp = onOpenWarmUp,
                    onOpenCoolDown = onOpenCoolDown
                )
            }

            if (onToggleStartSequence != null &&
                uiState.selectedDistance.supportsStartSequence &&
                (uiState.status == StopwatchStatus.READY || uiState.status == StopwatchStatus.COMPLETED)
            ) {
                StartSequenceToggleChip(
                    enabled = uiState.sprintStartSequenceEnabled,
                    marksPauseSec = settings.sprintStartMarksPauseSec,
                    locked = isLocked || uiState.isStartSequenceCountingDown,
                    darkGlassStyle = true,
                    onToggle = onToggleStartSequence,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
    }

    if (showMapThemeSheet) {
        MapOptionsBottomSheet(
            selectedMapType = settings.mapType,
            selectedHeatmap = settings.mapHeatmap,
            showPointsOfInterest = settings.showPointsOfInterest,
            showBikeLanes = settings.showBikeLanes,
            selectedTerrain = settings.mapTerrain,
            onSelectMapType = onSelectMapType,
            onSelectHeatmap = onSelectMapHeatmap,
            onTogglePointsOfInterest = onTogglePointsOfInterest,
            onToggleBikeLanes = onToggleBikeLanes,
            onSelectTerrain = onSelectMapTerrain,
            onDismiss = { showMapThemeSheet = false },
            onToggleTheme = onToggleTheme,
            onDownloadOfflineRegion = onDownloadMap
        )
    }

    RunTrackingDialogs(
        stopDialogModeName = stopDialogModeName,
        uiState = uiState,
        gpsTelemetry = gpsTelemetry,
        settings = settings,
        offlineMapState = offlineMapState,
        isRunning = isRunning,
        primaryContentColor = primaryContentColor,
        unlockedTemplateIds = unlockedTemplateIds,
        rewardedAdStatus = rewardedAdStatus,
        isNetworkConnected = isNetworkConnected,
        showFullScreenMap = showFullScreenMap,
        showShareHighlightDialog = showShareHighlightDialog,
        showLocationDisclosure = showLocationDisclosure,
        onDismissFullScreenMap = { showFullScreenMap = false },
        onShareFromMap = {
            showFullScreenMap = false
            showShareHighlightDialog = true
        },
        onDismissShareHighlightDialog = { showShareHighlightDialog = false },
        onContinueLocationDisclosure = {
            showLocationDisclosure = false
            permissionLauncher.launch(permissionsToRequest)
        },
        onDismissLocationDisclosure = { showLocationDisclosure = false },
        onDownloadMap = onDownloadMap,
        onCancelMapDownload = onCancelMapDownload,
        onClearMapCache = onClearMapCache,
        onSelectMapStyle = onSelectMapStyle,
        onWatchAdToUnlockTemplate = onWatchAdToUnlockTemplate,
        onConfirmStop = onConfirmStop,
        onConfirmStopWithMetadata = onConfirmStopWithMetadata,
        onDiscardFromFinish = {
            onDismissStopConfirmation()
            onNewRun()
        },
        onDismissStopConfirmation = onDismissStopConfirmation,
        onConfirmDiscard = onConfirmDiscard,
        onDismissDiscard = onDismissDiscard,
        onSaveInterrupted = onSaveInterrupted,
        onResumeInterrupted = onResumeInterrupted,
        onDiscardInterrupted = onDiscardInterrupted,
        onToggleTheme = onToggleTheme
    )
}

