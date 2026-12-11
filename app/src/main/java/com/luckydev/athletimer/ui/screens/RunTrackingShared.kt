package com.luckydev.athletimer.ui.screens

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.map.TileLookupResult
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.screens.runtracking.RunTrackingBottomControls
import com.luckydev.athletimer.ui.screens.runtracking.RunTrackingDialogs
import com.luckydev.athletimer.ui.screens.runtracking.RunTrackingHeader
import com.luckydev.athletimer.ui.screens.runtracking.RunTrackingHeroCard
import com.luckydev.athletimer.ui.screens.runtracking.RunTrackingMapCard
import com.luckydev.athletimer.ui.screens.runtracking.RunTrackingStatusBanner
import com.luckydev.athletimer.ui.screens.runtracking.UnifiedCleanMetricsStrip
import com.luckydev.athletimer.ui.screens.runtracking.UnifiedPaceHapticCoachCard
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

/**
 * Unified full-screen live GPS run workspace shared identically between Long Run and Target Run
 * so both modes share exact screen structure, metrics grid, controls, WarmUp/CoolDown/History,
 * top-right Home button, and tilted follow-chase drone terrain view.
 */
@Composable
fun UnifiedGpsRunScreen(
    tagPrefix: String,
    screenTitle: String,
    screenSubtitle: String,
    distanceHeaderLabel: String,
    stopDialogModeName: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    tileLookup: (Int, Int, Int) -> TileLookupResult?,
    onDownload10KmMap: () -> Unit,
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
    onDismissStopConfirmation: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onSaveInterrupted: () -> Unit,
    onResumeInterrupted: () -> Unit,
    onDiscardInterrupted: () -> Unit,
    modifier: Modifier = Modifier,
    targetMetersGoal: Int? = null,
    bestRouteRightText: String? = null,
    showHydrationCue: Boolean = false,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onEditTargetClick: (() -> Unit)? = null
) {
    val colors = LocalAthletimerColors.current
    val distanceLockedMsg = stringResource(R.string.distance_locked_message)
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val isLocked = isRunning || uiState.status == StopwatchStatus.PAUSED
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    var showFullScreenMap by remember { mutableStateOf(false) }
    var showShareHighlightDialog by remember { mutableStateOf(false) }

    val targetMeters = targetMetersGoal?.coerceAtLeast(1)
    val targetCm = targetMeters?.let { it.toLong() * 100L } ?: 0L
    val progressFraction = if (targetCm > 0L) {
        (gpsTelemetry.exactDistanceCm.toFloat() / targetCm.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("${tagPrefix}_fullscreen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactScreen = maxHeight < 680.dp || maxWidth < 360.dp
        val isWideScreen = maxWidth >= 600.dp
        val heroMetersSp = when {
            isCompactScreen -> 40.sp
            isWideScreen -> 54.sp
            else -> 48.sp
        }
        val heroCmSp = if (isCompactScreen) 15.sp else 18.sp
        val durationSp = when {
            isCompactScreen -> 30.sp
            isWideScreen -> 40.sp
            else -> 36.sp
        }
        val statTileValueSp = when {
            isCompactScreen -> 18.sp
            isWideScreen -> 23.sp
            else -> 21.sp
        }
        val btnHeight = if (isCompactScreen) 50.dp else 56.dp

        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(
                    horizontal = if (isCompactScreen) 14.dp else 16.dp,
                    vertical = if (isCompactScreen) 8.dp else 10.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 8.dp else 10.dp)
        ) {
            RunTrackingHeader(
                tagPrefix = tagPrefix,
                screenTitle = screenTitle,
                screenSubtitle = screenSubtitle,
                isLocked = isLocked,
                isCompactScreen = isCompactScreen,
                gpsTelemetry = gpsTelemetry,
                distanceLockedMsg = distanceLockedMsg,
                onOpenWarmUp = onOpenWarmUp,
                onEditTargetClick = onEditTargetClick,
                onRequestLocationPermission = { showLocationDisclosure = true },
                onExitToHome = onExitToHome
            )

            RunTrackingHeroCard(
                tagPrefix = tagPrefix,
                distanceHeaderLabel = distanceHeaderLabel,
                uiState = uiState,
                gpsTelemetry = gpsTelemetry,
                settings = settings,
                targetMeters = targetMeters,
                progressFraction = progressFraction,
                remainingCm = remainingCm,
                isRunning = isRunning,
                isCompleted = isCompleted,
                livePulse = livePulse,
                dotScale = dotScale,
                primaryContentColor = primaryContentColor,
                isCompactScreen = isCompactScreen,
                heroMetersSp = heroMetersSp,
                heroCmSp = heroCmSp,
                durationSp = durationSp
            )

            if (targetMeters != null && onEditTargetClick != null) {
                UnifiedPaceHapticCoachCard(
                    targetTimeSeconds = uiState.customTargetTimeSeconds,
                    targetPaceSecPerKm = uiState.targetPaceSecPerKm,
                    paceStatus = uiState.targetPaceStatus,
                    paceDeltaSecPerKm = uiState.paceDeltaSecPerKm,
                    currentPaceSecPerKm = gpsTelemetry.currentPaceSecPerKm.takeIf { it > 0 } ?: gpsTelemetry.avgPaceSecPerKm,
                    isLocked = isLocked,
                    isCompactScreen = isCompactScreen,
                    onEditGoal = onEditTargetClick
                )
            }

            RunTrackingStatusBanner(
                uiState = uiState,
                showHydrationCue = showHydrationCue
            )

            UnifiedCleanMetricsStrip(
                gpsTelemetry = gpsTelemetry,
                isCompactScreen = isCompactScreen,
                statTileValueSp = statTileValueSp
            )

            RunTrackingMapCard(
                gpsTelemetry = gpsTelemetry,
                isRunning = isRunning,
                settings = settings,
                offlineMapState = offlineMapState,
                tileLookup = tileLookup,
                bestRouteRightText = bestRouteRightText,
                onDownload10KmMap = onDownload10KmMap,
                onCancelMapDownload = onCancelMapDownload,
                onExpandClick = { showFullScreenMap = true },
                modifier = Modifier.weight(1f)
            )

            RunTrackingBottomControls(
                tagPrefix = tagPrefix,
                status = uiState.status,
                routePointsCount = gpsTelemetry.routePoints.size,
                btnHeight = btnHeight,
                isCompactScreen = isCompactScreen,
                primaryContentColor = primaryContentColor,
                onStartOrResume = onStartOrResume,
                onPause = onPause,
                onStop = onStop,
                onNewRun = onNewRun,
                onShareClick = { showShareHighlightDialog = true },
                onOpenCoolDown = onOpenCoolDown,
                onOpenHistory = onOpenHistory
            )
        }
    }

    RunTrackingDialogs(
        stopDialogModeName = stopDialogModeName,
        uiState = uiState,
        gpsTelemetry = gpsTelemetry,
        settings = settings,
        offlineMapState = offlineMapState,
        tileLookup = tileLookup,
        isRunning = isRunning,
        primaryContentColor = primaryContentColor,
        isShareUnlocked = isShareUnlocked,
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
        onDownload10KmMap = onDownload10KmMap,
        onCancelMapDownload = onCancelMapDownload,
        onClearMapCache = onClearMapCache,
        onWatchRewardedAd = onWatchRewardedAd,
        onConfirmStop = onConfirmStop,
        onDismissStopConfirmation = onDismissStopConfirmation,
        onConfirmDiscard = onConfirmDiscard,
        onDismissDiscard = onDismissDiscard,
        onSaveInterrupted = onSaveInterrupted,
        onResumeInterrupted = onResumeInterrupted,
        onDiscardInterrupted = onDiscardInterrupted
    )
}
