package com.virgees.deltarun.ui.screens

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
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.map.MapVisualStyle
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.LocalReportRunDialogOpen
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.components.ScrollToTopFab
import com.virgees.deltarun.ui.components.StartSequenceToggleChip
import com.virgees.deltarun.ui.components.scrollParallaxHeader
import com.virgees.deltarun.ui.screens.home.HomeDialogs
import com.virgees.deltarun.ui.screens.home.HomeDistanceSelector
import com.virgees.deltarun.ui.screens.home.HomeHeaderBar
import com.virgees.deltarun.ui.screens.home.HomeStudioQuickDeck
import com.virgees.deltarun.ui.screens.home.LongRunTelemetryDeck
import com.virgees.deltarun.ui.screens.home.StopwatchControls
import com.virgees.deltarun.ui.screens.home.StopwatchDial
import com.virgees.deltarun.ui.screens.home.VolumeFeedbackBanner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import kotlinx.coroutines.delay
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
    onConfirmStopWithMetadata: (com.virgees.deltarun.domain.model.SessionLogMetadata) -> Unit = { _ -> onConfirmStop() },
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
    latestSessionNumber: Int = 0,
    onToggleTheme: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember { derivedStateOf { scrollState.value > 340 } }
    val isMusicPlaying = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am?.isMusicActive == true
    }.getOrDefault(false)
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isPaused = uiState.status == StopwatchStatus.PAUSED
    val isLocked = isRunning || isPaused
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val distanceLockedMsg = stringResource(R.string.distance_locked_message)
    var showTargetConfigSheet by remember { mutableStateOf(false) }
    var showShareHighlightDialog by remember { mutableStateOf(false) }
    var showLocationDisclosure by remember { mutableStateOf(false) }
    var showLockedBanner by remember { mutableStateOf(false) }
    LaunchedEffect(showLockedBanner, isLocked) {
        if (!isLocked) {
            showLockedBanner = false
        } else if (showLockedBanner) {
            delay(3200L)
            showLockedBanner = false
        }
    }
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

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp
        val embedReadyStartInCard = !isWide &&
            !uiState.isGpsActiveForCurrentRun &&
            uiState.status == StopwatchStatus.READY
        val embedGpsControlsInCard = uiState.isGpsActiveForCurrentRun && !isCompleted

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
                        showLiveMapPreview = showLiveMapPreview,
                        onStartOrResume = if (embedGpsControlsInCard) onStartOrResume else null,
                        onPause = if (embedGpsControlsInCard) onPause else null,
                        onStop = if (embedGpsControlsInCard) onStop else null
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
                        personalBestMs = activePersonalBestMs,
                        latestSessionNumber = latestSessionNumber,
                        volumeHintEnabled = settings.volumeControlsEnabled,
                        onStartClick = if (embedReadyStartInCard) onStartOrResume else null
                    )
                }
            }
        }

        val actionControlsContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (uiState.volumeBanner != null && !(isRunning && !uiState.isGpsActiveForCurrentRun)) {
                    VolumeFeedbackBanner(bannerType = uiState.volumeBanner?.type)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (uiState.selectedDistance.supportsStartSequence &&
                    uiState.status == StopwatchStatus.READY
                ) {
                    StartSequenceToggleChip(
                        enabled = uiState.sprintStartSequenceEnabled,
                        marksPauseSec = settings.sprintStartMarksPauseSec,
                        locked = isLocked || uiState.isStartSequenceCountingDown,
                        onToggle = onToggleStartSequence
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (!embedReadyStartInCard && !embedGpsControlsInCard) {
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
        }

        Column(
            modifier = Modifier
                .widthIn(max = if (isWide) 1040.dp else 620.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .animateContentSize(
                    animationSpec = if (settings.animationsEnabled) spring(dampingRatio = 0.85f, stiffness = 420f) else snap()
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HomeHeaderBar(
                onNavigateToSettings = onNavigateToSettings,
                settings = settings,
                status = uiState.status,
                selectedDistance = uiState.selectedDistance,
                isGpsMode = uiState.isGpsActiveForCurrentRun,
                gpsTelemetry = gpsTelemetry,
                backgroundReadiness = backgroundReadiness,
                healthConnectState = healthConnectState,
                isMusicPlaying = isMusicPlaying,
                isRunning = isRunning,
                onOpenBackgroundPermissions = onOpenBackgroundPermissions,
                onOpenVolumeMusicPrompt = onOpenVolumeMusicPrompt,
                onRequestGpsPermission = { showLocationDisclosure = true },
                onToggleTheme = onToggleTheme,
                modifier = Modifier.scrollParallaxHeader(scrollState, enabled = settings.animationsEnabled)
            )

            if (!isCompleted && !isPaused) {
                if (isRunning && uiState.volumeBanner != null && !uiState.isGpsActiveForCurrentRun) {
                    Spacer(modifier = Modifier.height(10.dp))
                    VolumeFeedbackBanner(bannerType = uiState.volumeBanner?.type)
                }

                Spacer(modifier = Modifier.height(14.dp))

                HomeDistanceSelector(
                    uiState = uiState,
                    isLocked = isLocked,
                    animationsEnabled = settings.animationsEnabled,
                    distanceLockedMsg = distanceLockedMsg,
                    onSelectDistance = onSelectDistance,
                    onOpenTargetConfig = { showTargetConfigSheet = true },
                    useSingleRow = isRunning || uiState.isGpsActiveForCurrentRun,
                    onLockedAttempt = { showLockedBanner = true }
                )

                AnimatedVisibility(visible = showLockedBanner && isLocked) {
                    Surface(
                        color = ReferenceAmberSolid,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .testTag("home_distance_locked_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = ReferenceAmberInk,
                                modifier = Modifier.height(15.dp)
                            )
                            Text(
                                text = distanceLockedMsg.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = ReferenceAmberInk,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            } else {
                Spacer(modifier = Modifier.height(28.dp))
            }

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
                if (isCompleted) {
                    Spacer(modifier = Modifier.height(26.dp))
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }
                actionControlsContent()
            }

            if (uiState.status == StopwatchStatus.READY) {
                Spacer(modifier = Modifier.height(14.dp))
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
            onClick = { scope.launch { scrollState.animateScrollToItemOrScroll(0) } },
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
        onConfirmStopWithMetadata = onConfirmStopWithMetadata,
        onDiscardFromFinish = onNewRun,
        offlineMapState = offlineMapState,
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

private suspend fun androidx.compose.foundation.ScrollState.animateScrollToItemOrScroll(target: Int) {
    animateScrollTo(target)
}
