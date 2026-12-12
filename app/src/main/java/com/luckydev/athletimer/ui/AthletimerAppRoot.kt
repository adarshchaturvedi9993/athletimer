package com.luckydev.athletimer.ui

import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdManager
import com.luckydev.athletimer.config.DefaultFeatureFlagsProvider
import com.luckydev.athletimer.config.FeatureFlagsProvider
import com.luckydev.athletimer.config.LocalFeatureFlagsProvider
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.ui.components.LocationDisclosureMode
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

@Composable
fun AthletimerAppRoot(
    activity: ComponentActivity,
    viewModel: AthletimerViewModel,
    settingsViewModel: SettingsViewModel,
    adManager: AdManager,
    featureFlagsProvider: FeatureFlagsProvider = DefaultFeatureFlagsProvider,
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

    val permissionActions = rememberRootPermissionActions(
        activity = activity,
        viewModel = viewModel,
        backgroundReadiness = backgroundReadiness,
        healthConnectState = healthConnectState,
        backgroundLocationAttempted = backgroundLocationAttempted,
        pendingStartAfterPermission = pendingStartAfterPermission,
        onPendingStartConsumed = { pendingStartAfterPermission = false },
        onSetPendingLocationDisclosure = { pendingLocationDisclosure = it },
        onShowBackgroundPermissionsDialog = { showBackgroundPermissionsDialog = true },
        onMarkBackgroundLocationAttempted = { backgroundLocationAttempted = true }
    )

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

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val adAndShareCallbacks = rememberRootAdAndShareCallbacks(
        activity = activity,
        viewModel = viewModel,
        adManager = adManager,
        adsUiState = adsUiState,
        shareAndExportUnlocked = shareAndExportUnlocked,
        allSessions = allSessions,
        settings = settings,
        snackbarHostState = snackbarHostState,
        coroutineScope = coroutineScope
    )
    val onUnlockShareWithRewardedAd = adAndShareCallbacks.onUnlockShareWithRewardedAd
    val onWatchAdToUnlockWidget = adAndShareCallbacks.onWatchAdToUnlockWidget
    val onExportCsv = adAndShareCallbacks.onExportCsv

    val onGpsStartOrResume: () -> Unit = {
        if (stopwatchState.isGpsActiveForCurrentRun && !backgroundReadiness.hasFineLocation) {
            pendingStartAfterPermission = true
            pendingLocationDisclosure = LocationDisclosureMode.FOREGROUND
        } else {
            viewModel.onStartOrResumeClicked()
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

    AthletimerFeedbackEffects(
        activity = activity,
        viewModel = viewModel,
        settingsViewModel = settingsViewModel,
        snackbarHostState = snackbarHostState
    )

    var currentTrackedRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }

    AthletimerTheme(darkTheme = isDark) {
        CompositionLocalProvider(LocalFeatureFlagsProvider provides featureFlagsProvider) {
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
                            onDownloadMap = { viewModel.downloadOfflineMap(isDarkTheme = isDark) },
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
                            onDownloadMap = { viewModel.downloadOfflineMap(isDarkTheme = isDark) },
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
                        AthletimerMainScaffold(
                            activity = activity,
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
                            isDarkTheme = isDark,
                            hasActiveModal = hasActiveModal,
                            openHistoryOnMain = openHistoryOnMain,
                            openRouteRequest = openRouteRequest,
                            snackbarHostState = snackbarHostState,
                            coroutineScope = coroutineScope,
                            permissionActions = permissionActions,
                            onConsumeOpenHistoryOnMain = { openHistoryOnMain = false },
                            onClearPendingOpenRoute = onClearPendingOpenRoute,
                            onTrackedRouteChanged = { currentTrackedRoute = it },
                            onRouteChanged = onRouteChanged,
                            onOpenBackgroundPermissions = { showBackgroundPermissionsDialog = true },
                            onBypassFullScreenWorkspaceChanged = { bypassFullScreenWorkspace = it },
                            onWarmUpCompletedReset = { warmUpCompletedForSelection = false },
                            onOpenWarmUpGuide = { showWarmUpGuide = true },
                            onGpsStartOrResume = onGpsStartOrResume,
                            onUnlockShareWithRewardedAd = onUnlockShareWithRewardedAd,
                            onWatchAdToUnlockWidget = onWatchAdToUnlockWidget,
                            onExportCsv = onExportCsv,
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
                            }
                        )
                    }
                }

                AthletimerRootOverlays(
                    unlockWidgetPromptId = unlockWidgetPromptId,
                    unlockedProWidgets = unlockedProWidgets,
                    showBackgroundPermissionsDialog = showBackgroundPermissionsDialog,
                    pendingLocationDisclosure = pendingLocationDisclosure,
                    backgroundReadiness = backgroundReadiness,
                    healthConnectState = healthConnectState,
                    permissionActions = permissionActions,
                    snackbarHostState = snackbarHostState,
                    onClearPendingUnlockWidget = onClearPendingUnlockWidget,
                    onWatchAdToUnlockWidget = onWatchAdToUnlockWidget,
                    onDismissBackgroundPermissionsDialog = { showBackgroundPermissionsDialog = false },
                    onContinueLocationDisclosure = { mode ->
                        pendingLocationDisclosure = null
                        when (mode) {
                            LocationDisclosureMode.FOREGROUND -> permissionActions.launchForegroundLocation()
                            LocationDisclosureMode.BACKGROUND -> permissionActions.launchBackgroundLocation()
                        }
                    },
                    onDismissLocationDisclosure = {
                        pendingLocationDisclosure = null
                        pendingStartAfterPermission = false
                    }
                )
            }
        }
    }
}
