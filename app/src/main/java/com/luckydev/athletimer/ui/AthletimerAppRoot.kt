package com.luckydev.athletimer.ui

import android.Manifest
import android.os.Build
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdManager
import com.luckydev.athletimer.ads.AthletimerBannerAd
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.health.HealthConnectAvailability
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.location.BackgroundPowerHelper
import com.luckydev.athletimer.share.SocialShareDispatcher
import com.luckydev.athletimer.ui.components.AthletimerBottomBar
import com.luckydev.athletimer.ui.components.AthletimerNavigationRail
import com.luckydev.athletimer.ui.components.BackgroundRunPermissionsDialog
import com.luckydev.athletimer.ui.components.LocationDisclosureMode
import com.luckydev.athletimer.ui.components.LocationPermissionDisclosureDialog
import com.luckydev.athletimer.util.AthletimerLog
import com.luckydev.athletimer.ui.components.WidgetUnlockDialog
import com.luckydev.athletimer.ui.navigation.AthletimerNavHost
import com.luckydev.athletimer.ui.navigation.ROUTE_HISTORY
import com.luckydev.athletimer.ui.navigation.ROUTE_HOME
import com.luckydev.athletimer.ui.navigation.ROUTE_PERMISSIONS
import com.luckydev.athletimer.ui.navigation.ROUTE_SETTINGS
import com.luckydev.athletimer.ui.navigation.ROUTE_STATS
import com.luckydev.athletimer.ui.screens.CoolDownStretchScreen
import com.luckydev.athletimer.ui.screens.CustomRunFullScreen
import com.luckydev.athletimer.ui.screens.LongRunFullScreen
import com.luckydev.athletimer.ui.screens.SplashScreen
import com.luckydev.athletimer.ui.screens.WarmUpStretchScreen
import com.luckydev.athletimer.ui.theme.AthletimerTheme
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import com.luckydev.athletimer.widget.AthletimerWidgetSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun AthletimerAppRoot(
    activity: ComponentActivity,
    viewModel: AthletimerViewModel,
    settingsViewModel: SettingsViewModel,
    adManager: AdManager,
    pendingUnlockWidgetId: StateFlow<String?>,
    pendingOpenRoute: StateFlow<String?>,
    onClearPendingUnlockWidget: () -> Unit,
    onClearPendingOpenRoute: () -> Unit,
    onSplashVisibilityChanged: (Boolean) -> Unit,
    onWarmUpVisibilityChanged: (Boolean) -> Unit,
    onRouteChanged: (String) -> Unit
) {
    val isAppReady by viewModel.isAppReady.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()
    val gpsTelemetry by viewModel.gpsTelemetry.collectAsStateWithLifecycle()
    val best100m by viewModel.personalBest100m.collectAsStateWithLifecycle()
    val best200m by viewModel.personalBest200m.collectAsStateWithLifecycle()
    val best400m by viewModel.personalBest400m.collectAsStateWithLifecycle()
    val longestRunSession by viewModel.longestRunSession.collectAsStateWithLifecycle()
    val totalLongRunMeters by viewModel.totalLongRunMeters.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val filteredSessions by viewModel.filteredSessions.collectAsStateWithLifecycle()
    val historyUiState by viewModel.historyUiState.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val totalSessionCount by viewModel.totalSessionCount.collectAsStateWithLifecycle()
    val adsUiState by adManager.adsUiState.collectAsStateWithLifecycle()
    val cachedNativeAd by adManager.nativeAd.collectAsStateWithLifecycle()
    val isFocusModeActive = adsUiState.isFocusModeActive
    val shareAndExportUnlocked = adsUiState.shareAndExportUnlocked
    val backgroundReadiness by viewModel.backgroundReadiness.collectAsStateWithLifecycle()
    val offlineMapState by viewModel.offlineMapState.collectAsStateWithLifecycle()
    val healthConnectState by viewModel.healthConnectState.collectAsStateWithLifecycle()
    val statsTimeframe by viewModel.statsTimeframe.collectAsStateWithLifecycle()
    val unlockedProWidgets by viewModel.unlockedProWidgets.collectAsStateWithLifecycle()
    val todayLocalHydrationMl by viewModel.todayLocalHydrationMl.collectAsStateWithLifecycle()
    val unlockWidgetPromptId by pendingUnlockWidgetId.collectAsStateWithLifecycle()
    val openRouteRequest by pendingOpenRoute.collectAsStateWithLifecycle()

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var showWarmUpGuide by rememberSaveable { mutableStateOf(false) }
    var showCoolDownGuide by rememberSaveable { mutableStateOf(false) }
    var showBackgroundPermissionsDialog by rememberSaveable { mutableStateOf(false) }
    var backgroundLocationAttempted by rememberSaveable { mutableStateOf(false) }
    var pendingLocationDisclosure by rememberSaveable { mutableStateOf<LocationDisclosureMode?>(null) }
    var warmUpCompletedForSelection by rememberSaveable { mutableStateOf(false) }
    var bypassFullScreenWorkspace by rememberSaveable { mutableStateOf(false) }
    var pendingStartAfterPermission by remember { mutableStateOf(false) }
    var openHistoryOnMain by rememberSaveable { mutableStateOf(false) }
    var lastNonLongDistance by rememberSaveable { mutableStateOf(SprintDistance.D100M) }
    var previousSelectedDistance by remember { mutableStateOf(stopwatchState.selectedDistance) }

    SideEffect {
        onSplashVisibilityChanged(showSplash)
        onWarmUpVisibilityChanged(showWarmUpGuide || showCoolDownGuide)
    }

    LaunchedEffect(openRouteRequest) {
        when (openRouteRequest) {
            ROUTE_HOME -> {
                bypassFullScreenWorkspace = false
                if (stopwatchState.isGpsActiveForCurrentRun) {
                    onClearPendingOpenRoute()
                }
            }
            ROUTE_STATS, ROUTE_HISTORY, ROUTE_SETTINGS, ROUTE_PERMISSIONS -> {
                bypassFullScreenWorkspace = true
            }
        }
    }

    LaunchedEffect(stopwatchState.selectedDistance, settings.warmUpGuideEnabled, showSplash) {
        val dist = stopwatchState.selectedDistance
        if (dist != SprintDistance.LONG_RUN && dist != SprintDistance.CUSTOM) {
            lastNonLongDistance = dist
        }
        if (dist != SprintDistance.LONG_RUN && dist != SprintDistance.CUSTOM) {
            warmUpCompletedForSelection = false
            showWarmUpGuide = false
            showCoolDownGuide = false
        } else if (!showSplash &&
            dist == SprintDistance.LONG_RUN &&
            previousSelectedDistance != SprintDistance.LONG_RUN &&
            settings.warmUpGuideEnabled &&
            !warmUpCompletedForSelection &&
            stopwatchState.status == StopwatchStatus.READY
        ) {
            showWarmUpGuide = true
        }
        previousSelectedDistance = dist
    }

    val initialPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onLocationPermissionResult()
        viewModel.refreshBackgroundReadiness()
        viewModel.refreshHealthConnectStatus()
        val currentReadiness = BackgroundPowerHelper.readState(activity)
        if (pendingStartAfterPermission) {
            pendingStartAfterPermission = false
            if (currentReadiness.hasFineLocation) {
                if (viewModel.stopwatchState.value.status == StopwatchStatus.READY) {
                    viewModel.onStartOrResumeClicked()
                }
            } else {
                showBackgroundPermissionsDialog = true
            }
        } else {
            val currentHc = viewModel.healthConnectState.value
            val currentHcSatisfied = currentHc.availability != HealthConnectAvailability.AVAILABLE || currentHc.hasCorePermissions
            if (!currentReadiness.isFullyUnrestricted || !currentHcSatisfied) {
                showBackgroundPermissionsDialog = true
            }
        }
    }
    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.onLocationPermissionResult()
        viewModel.refreshBackgroundReadiness()
        viewModel.refreshHealthConnectStatus()
    }
    val activityRecognitionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshBackgroundReadiness()
        viewModel.refreshHealthConnectStatus()
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshBackgroundReadiness()
        viewModel.refreshHealthConnectStatus()
    }
    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.refreshHealthConnectStatus()
        viewModel.refreshBackgroundReadiness()
    }

    val onGrantFineLocation: () -> Unit = {
        pendingLocationDisclosure = LocationDisclosureMode.FOREGROUND
    }
    val onGrantBackgroundLocation: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (!backgroundReadiness.hasFineLocation) {
                pendingLocationDisclosure = LocationDisclosureMode.FOREGROUND
            } else if (!backgroundLocationAttempted) {
                pendingLocationDisclosure = LocationDisclosureMode.BACKGROUND
            } else {
                BackgroundPowerHelper.openAppSettings(activity)
            }
        }
    }
    val onGrantActivityRecognition: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
    }
    val onRequestHealthConnectPermissions: () -> Unit = {
        when (healthConnectState.availability) {
            HealthConnectAvailability.AVAILABLE -> {
                try {
                    healthConnectPermissionLauncher.launch(HealthConnectManager.ALL_PERMISSIONS)
                } catch (t: Throwable) {
                    AthletimerLog.w("AthletimerAppRoot", "Failed launching Health Connect permission request; opening settings", t)
                    viewModel.openHealthConnectSettings(activity)
                }
            }
            HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> {
                viewModel.openHealthConnectSettings(activity)
            }
            HealthConnectAvailability.NOT_SUPPORTED -> Unit
        }
    }
    val onGrantNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val onRequestUnrestrictedBattery: () -> Unit = {
        BackgroundPowerHelper.requestBatteryOptimizationExemption(activity)
    }

    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val hostView = LocalView.current
    LaunchedEffect(isDark) {
        val controller = WindowCompat.getInsetsController(activity.window, hostView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
    }

    val hasActiveModal = stopwatchState.pendingStopConfirmation ||
        stopwatchState.pendingDiscardConfirmation ||
        stopwatchState.interruptedSession != null ||
        showBackgroundPermissionsDialog ||
        pendingLocationDisclosure != null ||
        unlockWidgetPromptId != null

    LaunchedEffect(showSplash, showWarmUpGuide, showCoolDownGuide, hasActiveModal) {
        adManager.setUiSurfaceBlocked(
            showSplash || showWarmUpGuide || showCoolDownGuide || hasActiveModal
        )
    }

    val shouldKeepAwake = settings.keepScreenAwake
    DisposableEffect(shouldKeepAwake) {
        if (shouldKeepAwake) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val adLoadingMsg = stringResource(R.string.ad_loading_try_again)
    val adOfflineMsg = stringResource(R.string.ads_offline_notice)
    val focusGrantedMsg = stringResource(R.string.reward_focus_granted)
    val shareGrantedMsg = stringResource(R.string.share_reward_granted)
    val csvNoAppMsg = stringResource(R.string.csv_export_no_app)

    val onUnlockShareWithRewardedAd: ((() -> Unit) -> Unit) = { onUnlocked ->
        adManager.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(shareGrantedMsg)
                }
                onUnlocked()
            },
            onUnavailable = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        if (adsUiState.isNetworkConnected) adLoadingMsg else adOfflineMsg
                    )
                }
            }
        )
    }

    val onWatchAdToUnlockWidget: (AthletimerWidgetSpec) -> Unit = { spec ->
        val widgetName = activity.getString(spec.titleRes)
        adManager.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModel.unlockProWidget(spec.id, activity)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        activity.getString(R.string.widget_unlocked_toast, widgetName)
                    )
                }
            },
            onUnavailable = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        if (adsUiState.isNetworkConnected) adLoadingMsg else adOfflineMsg
                    )
                }
            }
        )
    }

    val onGpsStartOrResume: () -> Unit = {
        if (stopwatchState.isGpsActiveForCurrentRun && !backgroundReadiness.hasFineLocation) {
            pendingStartAfterPermission = true
            pendingLocationDisclosure = LocationDisclosureMode.FOREGROUND
        } else {
            viewModel.onStartOrResumeClicked()
        }
    }

    val onExportCsv: () -> Unit = {
        if (shareAndExportUnlocked) {
            SocialShareDispatcher.shareTrainingCsv(
                context = activity,
                sessions = allSessions,
                showCentiseconds = settings.showCentiseconds,
                noAppMessage = csvNoAppMsg
            )
        } else {
            onUnlockShareWithRewardedAd {
                SocialShareDispatcher.shareTrainingCsv(
                    context = activity,
                    sessions = allSessions,
                    showCentiseconds = settings.showCentiseconds,
                    noAppMessage = csvNoAppMsg
                )
            }
        }
    }

    val latestStatus by rememberUpdatedState(stopwatchState.status)
    val latestDistance by rememberUpdatedState(stopwatchState.selectedDistance)
    val latestCoolDownEnabled by rememberUpdatedState(settings.coolDownGuideEnabled)
    var previousStopwatchStatus by remember { mutableStateOf(stopwatchState.status) }
    LaunchedEffect(stopwatchState.status) {
        val prev = previousStopwatchStatus
        val current = stopwatchState.status
        previousStopwatchStatus = current
        if ((prev == StopwatchStatus.RUNNING || prev == StopwatchStatus.PAUSED) &&
            current == StopwatchStatus.COMPLETED
        ) {
            val wasLongRun = stopwatchState.selectedDistance == SprintDistance.LONG_RUN
            val completedElapsedMs = stopwatchState.elapsedMs
            delay(450L)
            if (latestStatus != StopwatchStatus.COMPLETED) return@LaunchedEffect
            adManager.showRewardedOnRunCompleted(
                activity = activity,
                runElapsedMs = completedElapsedMs
            ) {
                if (wasLongRun &&
                    latestStatus == StopwatchStatus.COMPLETED &&
                    latestDistance == SprintDistance.LONG_RUN &&
                    latestCoolDownEnabled
                ) {
                    showCoolDownGuide = true
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.feedbackEvents.collect { event ->
            when (event) {
                is UiFeedbackEvent.Haptic -> triggerHaptic(activity, view, event.pattern)
                is UiFeedbackEvent.ShowMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        settingsViewModel.feedbackEvents.collect { event ->
            when (event) {
                is UiFeedbackEvent.Haptic -> triggerHaptic(activity, view, event.pattern)
                is UiFeedbackEvent.ShowMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    var currentTrackedRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }

    AthletimerTheme(darkTheme = isDark) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = showSplash,
                transitionSpec = {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(260))
                },
                label = "splash_to_main"
            ) { isSplash ->
                if (isSplash) {
                    SplashScreen(
                        isAppReady = isAppReady,
                        onFinished = {
                            onSplashVisibilityChanged(false)
                            showSplash = false
                            if (stopwatchState.selectedDistance == SprintDistance.LONG_RUN &&
                                settings.warmUpGuideEnabled &&
                                !warmUpCompletedForSelection &&
                                stopwatchState.status == StopwatchStatus.READY
                            ) {
                                showWarmUpGuide = true
                            }
                            adManager.markColdStartSplashFinished(activity)
                        }
                    )
                } else if (stopwatchState.isGpsActiveForCurrentRun && showWarmUpGuide) {
                    SideEffect {
                        currentTrackedRoute = ROUTE_HOME
                        onRouteChanged(ROUTE_HOME)
                    }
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
                        onFinishWarmUp = {
                            warmUpCompletedForSelection = true
                            showWarmUpGuide = false
                        },
                        onSkipWarmUp = {
                            warmUpCompletedForSelection = true
                            showWarmUpGuide = false
                        }
                    )
                } else if (stopwatchState.isGpsActiveForCurrentRun && showCoolDownGuide) {
                    SideEffect {
                        currentTrackedRoute = ROUTE_HOME
                        onRouteChanged(ROUTE_HOME)
                    }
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
                        onFinishCoolDown = { showCoolDownGuide = false },
                        onSkipCoolDown = { showCoolDownGuide = false }
                    )
                } else if (stopwatchState.selectedDistance == SprintDistance.LONG_RUN &&
                    currentTrackedRoute == ROUTE_HOME &&
                    !bypassFullScreenWorkspace
                ) {
                    LongRunFullScreen(
                        uiState = stopwatchState,
                        gpsTelemetry = gpsTelemetry,
                        settings = settings,
                        longestRunSession = longestRunSession,
                        backgroundReadiness = backgroundReadiness,
                        offlineMapState = offlineMapState,
                        tileLookup = viewModel::lookupSatelliteTile,
                        onDownload10KmMap = { viewModel.download10KmOfflineMap() },
                        onCancelMapDownload = viewModel::cancelOfflineMapDownload,
                        onClearMapCache = viewModel::clearOfflineMapCache,
                        onOpenBackgroundPermissions = { showBackgroundPermissionsDialog = true },
                        onExitLongRun = { lockedMsg ->
                            bypassFullScreenWorkspace = false
                            viewModel.selectDistance(lastNonLongDistance, lockedMsg)
                        },
                        onOpenWarmUp = { showWarmUpGuide = true },
                        onOpenCoolDown = { showCoolDownGuide = true },
                        onOpenHistory = {
                            if (stopwatchState.status == StopwatchStatus.COMPLETED ||
                                stopwatchState.status == StopwatchStatus.READY
                            ) {
                                bypassFullScreenWorkspace = true
                                openHistoryOnMain = true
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
                        isShareUnlocked = shareAndExportUnlocked,
                        rewardedAdStatus = adsUiState.rewardedStatus,
                        isNetworkConnected = adsUiState.isNetworkConnected,
                        onWatchRewardedAd = onUnlockShareWithRewardedAd
                    )
                } else if (stopwatchState.selectedDistance == SprintDistance.CUSTOM &&
                    stopwatchState.isGpsActiveForCurrentRun &&
                    currentTrackedRoute == ROUTE_HOME &&
                    !bypassFullScreenWorkspace
                ) {
                    CustomRunFullScreen(
                        uiState = stopwatchState,
                        gpsTelemetry = gpsTelemetry,
                        settings = settings,
                        offlineMapState = offlineMapState,
                        tileLookup = viewModel::lookupSatelliteTile,
                        onDownload10KmMap = { viewModel.download10KmOfflineMap() },
                        onCancelMapDownload = viewModel::cancelOfflineMapDownload,
                        onClearMapCache = viewModel::clearOfflineMapCache,
                        onOpenBackgroundPermissions = { showBackgroundPermissionsDialog = true },
                        onUpdateCustomRun = { meters, useGps, targetTimeSec, lockedMsg ->
                            viewModel.selectCustomRun(meters, useGps, lockedMsg, targetTimeSec)
                        },
                        onExitCustomRun = { lockedMsg ->
                            bypassFullScreenWorkspace = false
                            viewModel.selectDistance(lastNonLongDistance, lockedMsg)
                        },
                        onOpenWarmUp = { showWarmUpGuide = true },
                        onOpenCoolDown = { showCoolDownGuide = true },
                        onOpenHistory = {
                            if (stopwatchState.status == StopwatchStatus.COMPLETED ||
                                stopwatchState.status == StopwatchStatus.READY
                            ) {
                                bypassFullScreenWorkspace = true
                                openHistoryOnMain = true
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
                        isShareUnlocked = shareAndExportUnlocked,
                        rewardedAdStatus = adsUiState.rewardedStatus,
                        isNetworkConnected = adsUiState.isNetworkConnected,
                        onWatchRewardedAd = onUnlockShareWithRewardedAd
                    )
                } else {
                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val activeRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
                    SideEffect {
                        currentTrackedRoute = activeRoute
                        onRouteChanged(activeRoute)
                    }

                    LaunchedEffect(activeRoute) {
                        if (activeRoute == ROUTE_HISTORY || activeRoute == ROUTE_SETTINGS || activeRoute == ROUTE_STATS) {
                            adManager.preloadAll()
                        }
                    }

                    LaunchedEffect(openHistoryOnMain) {
                        if (openHistoryOnMain) {
                            openHistoryOnMain = false
                            navController.navigate(ROUTE_HISTORY) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }

                    LaunchedEffect(openRouteRequest) {
                        val targetRoute = openRouteRequest ?: return@LaunchedEffect
                        onClearPendingOpenRoute()
                        if (targetRoute != activeRoute) {
                            navController.navigate(targetRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }

                    val colors = LocalAthletimerColors.current

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRailLayout = maxWidth >= 720.dp
                        val navigateToTab: (String) -> Unit = { route ->
                            if (route == ROUTE_HOME && stopwatchState.isGpsActiveForCurrentRun) {
                                viewModel.playUiClick()
                                bypassFullScreenWorkspace = false
                                navController.navigate(ROUTE_HOME) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            } else if (route != activeRoute) {
                                viewModel.playUiClick()
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = colors.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                Column {
                                    AthletimerBannerAd(
                                        isFocusModeActive = isFocusModeActive,
                                        isTimerRunning = false,
                                        isNetworkConnected = adsUiState.isNetworkConnected,
                                        isSdkInitialized = adsUiState.isSdkInitialized,
                                        isDialogOpen = hasActiveModal
                                    )
                                    if (!useRailLayout) {
                                        AthletimerBottomBar(
                                            currentRoute = if (activeRoute == ROUTE_PERMISSIONS) ROUTE_SETTINGS else activeRoute,
                                            animationsEnabled = settings.animationsEnabled,
                                            hapticEnabled = settings.hapticFeedbackEnabled,
                                            onNavigate = navigateToTab
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRailLayout) {
                                    AthletimerNavigationRail(
                                        currentRoute = if (activeRoute == ROUTE_PERMISSIONS) ROUTE_SETTINGS else activeRoute,
                                        onNavigate = navigateToTab
                                    )
                                }
                                AthletimerNavHost(
                                    navController = navController,
                                    viewModel = viewModel,
                                    settingsViewModel = settingsViewModel,
                                    adManager = adManager,
                                    stopwatchState = stopwatchState,
                                    gpsTelemetry = gpsTelemetry,
                                    settings = settings,
                                    adsUiState = adsUiState,
                                    cachedNativeAd = cachedNativeAd,
                                    backgroundReadiness = backgroundReadiness,
                                    offlineMapState = offlineMapState,
                                    healthConnectState = healthConnectState,
                                    statsTimeframe = statsTimeframe,
                                    allSessions = allSessions,
                                    filteredSessions = filteredSessions,
                                    historyUiState = historyUiState,
                                    historyFilter = historyFilter,
                                    totalSessionCount = totalSessionCount,
                                    best100m = best100m,
                                    best200m = best200m,
                                    best400m = best400m,
                                    longestRunSession = longestRunSession,
                                    totalLongRunMeters = totalLongRunMeters,
                                    todayLocalHydrationMl = todayLocalHydrationMl,
                                    unlockedProWidgets = unlockedProWidgets,
                                    isFocusModeActive = isFocusModeActive,
                                    shareAndExportUnlocked = shareAndExportUnlocked,
                                    onOpenBackgroundPermissions = { showBackgroundPermissionsDialog = true },
                                    onBypassFullScreenWorkspaceChanged = { bypassFullScreenWorkspace = it },
                                    onWarmUpCompletedReset = { warmUpCompletedForSelection = false },
                                    onOpenWarmUpGuide = { showWarmUpGuide = true },
                                    onGpsStartOrResume = onGpsStartOrResume,
                                    onUnlockShareWithRewardedAd = onUnlockShareWithRewardedAd,
                                    onGrantFineLocation = onGrantFineLocation,
                                    onGrantBackgroundLocation = onGrantBackgroundLocation,
                                    onGrantActivityRecognition = onGrantActivityRecognition,
                                    onRequestHealthConnectPermissions = onRequestHealthConnectPermissions,
                                    onGrantNotifications = onGrantNotifications,
                                    onRequestUnrestrictedBattery = onRequestUnrestrictedBattery,
                                    onWatchAdToUnlockWidget = onWatchAdToUnlockWidget,
                                    onActivateFocusMode = {
                                        adManager.showRewardedInterstitialAd(
                                            activity = activity,
                                            onRewardEarned = {
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(focusGrantedMsg)
                                                }
                                            },
                                            onUnavailable = {
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        if (adsUiState.isNetworkConnected) adLoadingMsg else adOfflineMsg
                                                    )
                                                }
                                            }
                                        )
                                    },
                                    onExportCsv = onExportCsv,
                                    onOpenHealthConnectSettings = { viewModel.openHealthConnectSettings(activity) },
                                    onResetAllDataUiState = {
                                        viewModel.resetFilters()
                                        onSplashVisibilityChanged(true)
                                        showSplash = true
                                        onWarmUpVisibilityChanged(false)
                                        showWarmUpGuide = false
                                        showCoolDownGuide = false
                                        showBackgroundPermissionsDialog = false
                                        pendingLocationDisclosure = null
                                        backgroundLocationAttempted = false
                                        warmUpCompletedForSelection = false
                                        bypassFullScreenWorkspace = false
                                        pendingStartAfterPermission = false
                                        openHistoryOnMain = false
                                        lastNonLongDistance = SprintDistance.D100M
                                        previousSelectedDistance = SprintDistance.D100M
                                        currentTrackedRoute = ROUTE_HOME
                                        onRouteChanged(ROUTE_HOME)
                                        Toast.makeText(
                                            activity,
                                            activity.getString(R.string.delete_all_data_done),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    onOpenPrivacyOptions = {
                                        adManager.showPrivacyOptionsForm(activity) { errMsg ->
                                            if (errMsg != null) {
                                                Toast.makeText(
                                                    activity,
                                                    activity.getString(R.string.privacy_options_unavailable),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            val unlockSpec = unlockWidgetPromptId?.let { AthletimerWidgetCatalog.findById(it) }
            if (unlockSpec != null) {
                LaunchedEffect(unlockSpec.id, unlockedProWidgets) {
                    if (unlockedProWidgets.contains(unlockSpec.id)) {
                        onClearPendingUnlockWidget()
                    }
                }
                if (!unlockedProWidgets.contains(unlockSpec.id)) {
                    WidgetUnlockDialog(
                        widgetSpec = unlockSpec,
                        onConfirmUnlock = {
                            onClearPendingUnlockWidget()
                            onWatchAdToUnlockWidget(unlockSpec)
                        },
                        onDismiss = onClearPendingUnlockWidget
                    )
                }
            }

            if (showBackgroundPermissionsDialog) {
                BackgroundRunPermissionsDialog(
                    readiness = backgroundReadiness,
                    healthConnectState = healthConnectState,
                    onGrantFineLocation = onGrantFineLocation,
                    onGrantBackgroundLocation = onGrantBackgroundLocation,
                    onGrantActivityRecognition = onGrantActivityRecognition,
                    onRequestHealthConnectPermissions = onRequestHealthConnectPermissions,
                    onGrantNotifications = onGrantNotifications,
                    onRequestUnrestrictedBattery = onRequestUnrestrictedBattery,
                    onDismiss = { showBackgroundPermissionsDialog = false }
                )
            }

            pendingLocationDisclosure?.let { disclosureMode ->
                LocationPermissionDisclosureDialog(
                    mode = disclosureMode,
                    onContinue = {
                        pendingLocationDisclosure = null
                        when (disclosureMode) {
                            LocationDisclosureMode.FOREGROUND -> {
                                initialPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                            LocationDisclosureMode.BACKGROUND -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    backgroundLocationAttempted = true
                                    backgroundLocationLauncher.launch(
                                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                                    )
                                }
                            }
                        }
                    },
                    onDismiss = {
                        pendingLocationDisclosure = null
                        pendingStartAfterPermission = false
                    }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}
