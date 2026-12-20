package com.luckydev.deltarun.ui.screens

import android.Manifest
import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.map.MapVisualStyle
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.share.HighlightTemplateStyle
import com.luckydev.deltarun.ui.LocalReportRunDialogOpen
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.components.HomeWorkflowStrip
import com.luckydev.deltarun.ui.components.ScrollToTopFab
import com.luckydev.deltarun.ui.components.StartSequenceToggleChip
import com.luckydev.deltarun.ui.components.scrollParallaxHeader
import com.luckydev.deltarun.ui.screens.home.HomeDialogs
import com.luckydev.deltarun.ui.screens.home.HomeDistanceSelector
import com.luckydev.deltarun.ui.screens.home.HomeHeaderBar
import com.luckydev.deltarun.ui.screens.home.HomeStudioQuickDeck
import com.luckydev.deltarun.ui.screens.home.LongRunTelemetryDeck
import com.luckydev.deltarun.ui.screens.home.StopwatchControls
import com.luckydev.deltarun.ui.screens.home.StopwatchDial
import com.luckydev.deltarun.ui.screens.home.VolumeFeedbackBanner
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    backgroundReadiness: BackgroundReadinessState = BackgroundReadinessState(),
    healthConnectState: HealthConnectUiState = HealthConnectUiState(),
    offlineMapState: OfflineMapUiState = OfflineMapUiState(),
    best100m: StopwatchSession? = null,
    best200m: StopwatchSession? = null,
    best400m: StopwatchSession? = null,
    onDownloadMap: () -> Unit = {},
    onCancelMapDownload: () -> Unit = {},
    onClearMapCache: () -> Unit = {},
    onSelectMapStyle: (MapVisualStyle) -> Unit = {},
    onOpenBackgroundPermissions: () -> Unit = {},
    onSelectDistance: (SprintDistance, String) -> Unit,
    onSelectCustomRun: (Int, Boolean, Int, String) -> Unit,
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
    onNavigateToSettings: () -> Unit,
    onOpenVolumeMusicPrompt: () -> Unit = onNavigateToSettings,
    onToggleStartSequence: () -> Unit = {},
    unlockedTemplateIds: Set<String> = emptySet(),
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit = { _, onUnlocked -> onUnlocked() },
    onOpenWarmUpGuide: () -> Unit = {},
    onOpenCoolDownGuide: () -> Unit = {},
    onNavigateToStats: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    showLiveMapPreview: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember { derivedStateOf { scrollState.value > 340 } }
    val isMusicPlaying = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am?.isMusicActive == true
    }.getOrDefault(false)
    val isLocked = uiState.status == StopwatchStatus.RUNNING || uiState.status == StopwatchStatus.PAUSED
    val workflowStep = when (uiState.status) {
        StopwatchStatus.READY -> 0
        StopwatchStatus.RUNNING, StopwatchStatus.PAUSED -> 1
        StopwatchStatus.COMPLETED -> 2
    }
    val distanceLockedMsg = stringResource(R.string.distance_locked_message)
    var showTargetConfigSheet by remember { mutableStateOf(false) }
    var showShareHighlightDialog by remember { mutableStateOf(false) }
    var showLocationDisclosure by remember { mutableStateOf(false) }
    val reportRunDialogOpen = LocalReportRunDialogOpen.current
    val anyLocalDialogOpen = showTargetConfigSheet || showShareHighlightDialog || showLocationDisclosure
    DisposableEffect(anyLocalDialogOpen) {
        reportRunDialogOpen("home", anyLocalDialogOpen)
        onDispose { reportRunDialogOpen("home", false) }
    }

    val permissionsToRequest = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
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

    val centerpieceContent: @Composable () -> Unit = {
        AnimatedContent(
            targetState = uiState.isGpsActiveForCurrentRun,
            transitionSpec = {
                if (settings.animationsEnabled) {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                } else {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                }
            },
            label = "centerpiece_mode"
        ) { isGpsMode ->
            if (isGpsMode) {
                LongRunTelemetryDeck(
                    uiState = uiState,
                    gpsTelemetry = gpsTelemetry,
                    showCentiseconds = settings.showCentiseconds,
                    animationsEnabled = settings.animationsEnabled,
                    backgroundReadiness = backgroundReadiness,
                    offlineMapState = offlineMapState,
                    onDownloadMap = onDownloadMap,
                    onCancelMapDownload = onCancelMapDownload,
                    onClearMapCache = onClearMapCache,
                    onOpenBackgroundPermissions = onOpenBackgroundPermissions,
                    onRequestPermission = { showLocationDisclosure = true },
                    mapVisualStyle = settings.mapVisualStyle,
                    onSelectMapStyle = onSelectMapStyle,
                    showLiveMapPreview = showLiveMapPreview
                )
            } else {
                val activePersonalBestMs = when (uiState.selectedDistance) {
                    SprintDistance.D100M -> best100m?.elapsedTimeMs
                    SprintDistance.D200M -> best200m?.elapsedTimeMs
                    SprintDistance.D400M -> best400m?.elapsedTimeMs
                    else -> null
                }
                StopwatchDial(
                    uiState = uiState,
                    showCentiseconds = settings.showCentiseconds,
                    animationsEnabled = settings.animationsEnabled,
                    personalBestMs = activePersonalBestMs
                )
            }
        }
    }

    val actionControlsContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VolumeFeedbackBanner(bannerType = uiState.volumeBanner?.type)

            if (uiState.selectedDistance.supportsStartSequence &&
                (uiState.status == StopwatchStatus.READY || uiState.status == StopwatchStatus.COMPLETED)
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                StartSequenceToggleChip(
                    enabled = uiState.sprintStartSequenceEnabled,
                    marksPauseSec = settings.sprintStartMarksPauseSec,
                    locked = isLocked || uiState.isStartSequenceCountingDown,
                    onToggle = onToggleStartSequence
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            StopwatchControls(
                status = uiState.status,
                animationsEnabled = settings.animationsEnabled,
                onStartOrResume = onStartOrResume,
                onPause = onPause,
                onStop = onStop,
                onNewRun = onNewRun,
                onShareHighlight = { showShareHighlightDialog = true }
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp
        Column(
            modifier = Modifier
                .widthIn(max = if (isWide) 1040.dp else 620.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .animateContentSize(
                    animationSpec = if (settings.animationsEnabled) spring(dampingRatio = 0.85f, stiffness = 420f) else snap()
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HomeHeaderBar(
                onNavigateToSettings = onNavigateToSettings,
                settings = settings,
                backgroundReadiness = backgroundReadiness,
                healthConnectState = healthConnectState,
                isMusicPlaying = isMusicPlaying,
                isRunning = uiState.status == StopwatchStatus.RUNNING,
                onOpenBackgroundPermissions = onOpenBackgroundPermissions,
                onOpenVolumeMusicPrompt = onOpenVolumeMusicPrompt,
                modifier = Modifier.scrollParallaxHeader(scrollState, enabled = settings.animationsEnabled)
            )

            Spacer(modifier = Modifier.height(12.dp))

            HomeWorkflowStrip(
                activeStep = workflowStep,
                showReviewActions = uiState.status == StopwatchStatus.COMPLETED,
                animationsEnabled = settings.animationsEnabled,
                onOpenStats = onNavigateToStats,
                onOpenHistory = onNavigateToHistory
            )

            Spacer(modifier = Modifier.height(16.dp))

            HomeDistanceSelector(
                uiState = uiState,
                isLocked = isLocked,
                animationsEnabled = settings.animationsEnabled,
                distanceLockedMsg = distanceLockedMsg,
                onSelectDistance = onSelectDistance,
                onOpenTargetConfig = { showTargetConfigSheet = true }
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(0.56f),
                        contentAlignment = Alignment.Center
                    ) {
                        centerpieceContent()
                    }
                    Box(
                        modifier = Modifier.weight(0.44f),
                        contentAlignment = Alignment.Center
                    ) {
                        actionControlsContent()
                    }
                }
            } else {
                centerpieceContent()
                Spacer(modifier = Modifier.height(10.dp))
                actionControlsContent()
            }

            if (uiState.status == StopwatchStatus.READY || uiState.status == StopwatchStatus.COMPLETED) {
                Spacer(modifier = Modifier.height(16.dp))
                HomeStudioQuickDeck(
                    best100m = best100m,
                    best200m = best200m,
                    best400m = best400m,
                    showCentiseconds = settings.showCentiseconds,
                    onOpenWarmUpGuide = onOpenWarmUpGuide,
                    onOpenCoolDownGuide = onOpenCoolDownGuide
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        ScrollToTopFab(
            visible = showScrollToTop,
            animationsEnabled = settings.animationsEnabled,
            onClick = { scope.launch { scrollState.animateScrollTo(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
            testTag = "home_scroll_top_button"
        )
    }

    HomeDialogs(
        uiState = uiState,
        gpsTelemetry = gpsTelemetry,
        settings = settings,
        showTargetConfigSheet = showTargetConfigSheet,
        showShareHighlightDialog = showShareHighlightDialog,
        showLocationDisclosure = showLocationDisclosure,
        unlockedTemplateIds = unlockedTemplateIds,
        rewardedAdStatus = rewardedAdStatus,
        isNetworkConnected = isNetworkConnected,
        onWatchAdToUnlockTemplate = onWatchAdToUnlockTemplate,
        onConfirmCustomRun = { meters, useGps, targetTimeSec ->
            showTargetConfigSheet = false
            onSelectCustomRun(meters, useGps, targetTimeSec, distanceLockedMsg)
        },
        onDismissTargetConfig = { showTargetConfigSheet = false },
        onDismissShareHighlight = { showShareHighlightDialog = false },
        onConfirmStop = onConfirmStop,
        onDismissStopConfirmation = onDismissStopConfirmation,
        onConfirmDiscard = onConfirmDiscard,
        onDismissDiscard = onDismissDiscard,
        onSaveInterrupted = onSaveInterrupted,
        onResumeInterrupted = onResumeInterrupted,
        onDiscardInterrupted = onDiscardInterrupted,
        onContinueLocationDisclosure = {
            showLocationDisclosure = false
            permissionLauncher.launch(permissionsToRequest)
        },
        onDismissLocationDisclosure = { showLocationDisclosure = false }
    )
}
