package com.luckydev.deltarun.ui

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdManager
import com.luckydev.deltarun.ads.BannerAdHolder
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.config.FeatureFlagsProvider
import com.luckydev.deltarun.config.LocalDistributionChannel
import com.luckydev.deltarun.config.LocalFeatureFlagsProvider
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.domain.model.ThemeMode
import com.luckydev.deltarun.location.isMandatoryRunSetupComplete
import com.luckydev.deltarun.ui.components.LocationDisclosureMode
import com.luckydev.deltarun.ui.legal.LegalConfig
import com.luckydev.deltarun.ui.legal.LegalDocumentType
import com.luckydev.deltarun.ui.navigation.ROUTE_HISTORY
import com.luckydev.deltarun.ui.navigation.ROUTE_HOME
import com.luckydev.deltarun.ui.navigation.ROUTE_PERMISSIONS
import com.luckydev.deltarun.ui.navigation.ROUTE_SETTINGS
import com.luckydev.deltarun.ui.navigation.ROUTE_STATS
import com.luckydev.deltarun.ui.screens.LegalOnboardingScreen
import com.luckydev.deltarun.ui.screens.SplashScreen
import com.luckydev.deltarun.ui.theme.DeltaRunTheme
import kotlinx.coroutines.flow.StateFlow

@Composable
fun DeltaRunAppRoot(
    activity: ComponentActivity,
    viewModel: DeltaRunViewModel,
    settingsViewModel: SettingsViewModel,
    adManager: AdManager,
    bannerAdHolder: BannerAdHolder? = null,
    featureFlagsProvider: FeatureFlagsProvider = DefaultFeatureFlagsProvider,
    distributionChannel: DistributionChannel = DistributionChannel.fromBuildConfig(),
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
    val unlockedShareTemplates by viewModel.unlockedShareTemplates.collectAsStateWithLifecycle()
    val syncedHealthConnectSessionIds by viewModel.syncedHealthConnectSessionIds.collectAsStateWithLifecycle()
    val todayLocalHydrationMl by viewModel.todayLocalHydrationMl.collectAsStateWithLifecycle()
    val unlockWidgetPromptId by pendingUnlockWidgetId.collectAsStateWithLifecycle()
    val openRouteRequest by pendingOpenRoute.collectAsStateWithLifecycle()
    val acceptedLegalVersion by viewModel.acceptedLegalVersion.collectAsStateWithLifecycle()
    val hasPromptedInitialPermissions by viewModel.hasPromptedInitialPermissions.collectAsStateWithLifecycle()
    val hasPromptedVolumeMusicControl by viewModel.hasPromptedVolumeMusicControl.collectAsStateWithLifecycle()
    val showWhatsNewDialog by viewModel.showWhatsNewDialog.collectAsStateWithLifecycle()
    val whatsNewMinVersionExclusive by viewModel.whatsNewMinVersionExclusive.collectAsStateWithLifecycle()
    val autoAvailableUpdate by viewModel.autoAvailableUpdate.collectAsStateWithLifecycle()
    val autoUpdateDialogRelease by viewModel.autoUpdateDialogRelease.collectAsStateWithLifecycle()

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var onboardingLegalDoc by rememberSaveable { mutableStateOf<LegalDocumentType?>(null) }
    var showWarmUpGuide by rememberSaveable { mutableStateOf(false) }
    var showCoolDownGuide by rememberSaveable { mutableStateOf(false) }
    var showBackgroundPermissionsDialog by rememberSaveable { mutableStateOf(false) }
    var showVolumeMusicDialog by rememberSaveable { mutableStateOf(false) }
    var backgroundLocationAttempted by rememberSaveable { mutableStateOf(false) }
    var pendingLocationDisclosure by rememberSaveable { mutableStateOf<LocationDisclosureMode?>(null) }
    var warmUpCompletedForSelection by rememberSaveable { mutableStateOf(false) }
    var bypassFullScreenWorkspace by rememberSaveable { mutableStateOf(false) }
    var pendingStartAfterPermission by remember { mutableStateOf(false) }
    var requestedTabRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var lastNonLongDistance by rememberSaveable { mutableStateOf(SprintDistance.D100M) }
    var previousSelectedDistance by remember { mutableStateOf(stopwatchState.selectedDistance) }

    val needsLegalConsent = acceptedLegalVersion?.let { LegalConfig.shouldShowLegalConsent(it) } == true
    val supportsSelfUpdateCheck = distributionChannel.supportsSelfUpdateCheck

    LaunchedEffect(isAppReady, acceptedLegalVersion) {
        if (isAppReady && acceptedLegalVersion != null) {
            viewModel.evaluateWhatsNewOnLaunch()
        }
    }

    LaunchedEffect(showSplash, needsLegalConsent, isAppReady, supportsSelfUpdateCheck) {
        if (supportsSelfUpdateCheck && !showSplash && !needsLegalConsent && isAppReady) {
            viewModel.runAutoUpdateCheckIfDue()
        }
    }

    LaunchedEffect(
        showSplash,
        needsLegalConsent,
        hasPromptedInitialPermissions,
        backgroundReadiness,
        healthConnectState
    ) {
        if (!showSplash && !needsLegalConsent && hasPromptedInitialPermissions == false) {
            viewModel.markInitialPermissionsPrompted()
            if (!isMandatoryRunSetupComplete(backgroundReadiness, healthConnectState)) {
                showBackgroundPermissionsDialog = true
            }
        }
    }

    LaunchedEffect(
        pendingStartAfterPermission,
        backgroundReadiness,
        healthConnectState,
        stopwatchState.status
    ) {
        if (pendingStartAfterPermission &&
            isMandatoryRunSetupComplete(backgroundReadiness, healthConnectState)
        ) {
            pendingStartAfterPermission = false
            showBackgroundPermissionsDialog = false
            if (stopwatchState.status == StopwatchStatus.READY) {
                viewModel.onStartOrResumeClicked()
            }
        }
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

    LaunchedEffect(stopwatchState.selectedDistance, settings.warmUpGuideEnabled, showSplash, needsLegalConsent) {
        val dist = stopwatchState.selectedDistance
        if (dist != SprintDistance.LONG_RUN && dist != SprintDistance.CUSTOM) {
            lastNonLongDistance = dist
            warmUpCompletedForSelection = false
            showWarmUpGuide = false
            showCoolDownGuide = false
        } else if (!showSplash &&
            !needsLegalConsent &&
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
        adManager = adManager,
        backgroundReadiness = backgroundReadiness,
        healthConnectState = healthConnectState,
        backgroundLocationAttempted = backgroundLocationAttempted,
        onSetPendingLocationDisclosure = { pendingLocationDisclosure = it },
        onShowBackgroundPermissionsDialog = { showBackgroundPermissionsDialog = true },
        onMarkBackgroundLocationAttempted = { backgroundLocationAttempted = true }
    )

    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val hasOtherModal = stopwatchState.pendingStopConfirmation ||
        stopwatchState.pendingDiscardConfirmation ||
        stopwatchState.interruptedSession != null ||
        showBackgroundPermissionsDialog ||
        pendingLocationDisclosure != null ||
        unlockWidgetPromptId != null
    val hasActiveModal = hasOtherModal ||
        showVolumeMusicDialog ||
        showWhatsNewDialog ||
        (supportsSelfUpdateCheck && autoUpdateDialogRelease != null)

    LaunchedEffect(
        showSplash,
        needsLegalConsent,
        showWarmUpGuide,
        showCoolDownGuide,
        hasOtherModal,
        hasPromptedInitialPermissions,
        hasPromptedVolumeMusicControl
    ) {
        if (!showSplash &&
            !needsLegalConsent &&
            !showWarmUpGuide &&
            !showCoolDownGuide &&
            !hasOtherModal &&
            hasPromptedInitialPermissions == true &&
            hasPromptedVolumeMusicControl == false
        ) {
            showVolumeMusicDialog = true
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var rewardUnavailableNotice by remember { mutableStateOf<RewardUnavailableNotice?>(null) }
    val adAndShareCallbacks = rememberRootAdAndShareCallbacks(
        activity = activity,
        viewModel = viewModel,
        adManager = adManager,
        shareAndExportUnlocked = shareAndExportUnlocked,
        allSessions = allSessions,
        settings = settings,
        snackbarHostState = snackbarHostState,
        coroutineScope = coroutineScope,
        onUnavailableNotice = { rewardUnavailableNotice = it }
    )

    val onGpsStartOrResume: () -> Unit = {
        if (stopwatchState.status == StopwatchStatus.READY &&
            !viewModel.isMandatorySetupComplete(backgroundReadiness)
        ) {
            pendingStartAfterPermission = true
            showBackgroundPermissionsDialog = true
        } else {
            viewModel.onStartOrResumeClicked()
        }
    }

    val localRunDialogs = remember { mutableStateMapOf<String, Boolean>() }
    var currentTrackedRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    val activeWorkspace = when {
        stopwatchState.isGpsActiveForCurrentRun && showWarmUpGuide -> Stage2Workspace.WARM_UP
        stopwatchState.isGpsActiveForCurrentRun && showCoolDownGuide -> Stage2Workspace.COOL_DOWN
        stopwatchState.selectedDistance == SprintDistance.LONG_RUN &&
            currentTrackedRoute == ROUTE_HOME &&
            !bypassFullScreenWorkspace -> Stage2Workspace.LONG_RUN
        stopwatchState.selectedDistance == SprintDistance.CUSTOM &&
            stopwatchState.isGpsActiveForCurrentRun &&
            currentTrackedRoute == ROUTE_HOME &&
            !bypassFullScreenWorkspace -> Stage2Workspace.CUSTOM_RUN
        else -> Stage2Workspace.MAIN_SCAFFOLD
    }
    val isResultScreenVisible = !showSplash &&
        !needsLegalConsent &&
        !showWarmUpGuide &&
        !showCoolDownGuide &&
        (activeWorkspace == Stage2Workspace.LONG_RUN ||
            activeWorkspace == Stage2Workspace.CUSTOM_RUN ||
            (activeWorkspace == Stage2Workspace.MAIN_SCAFFOLD && currentTrackedRoute == ROUTE_HOME))
    val hasAnyRunDialogOpen = hasActiveModal || onboardingLegalDoc != null || localRunDialogs.values.any { it }
    val hasBlockingNonStopModal = needsLegalConsent ||
        showWarmUpGuide ||
        showCoolDownGuide ||
        stopwatchState.pendingDiscardConfirmation ||
        stopwatchState.interruptedSession != null ||
        showBackgroundPermissionsDialog ||
        pendingLocationDisclosure != null ||
        unlockWidgetPromptId != null ||
        showVolumeMusicDialog ||
        showWhatsNewDialog ||
        (supportsSelfUpdateCheck && autoUpdateDialogRelease != null) ||
        onboardingLegalDoc != null ||
        localRunDialogs.values.any { it }

    SideEffect {
        onSplashVisibilityChanged(showSplash)
        onWarmUpVisibilityChanged(hasBlockingNonStopModal)
    }

    DeltaRunRootLifecycleEffects(
        activity = activity,
        viewModel = viewModel,
        settingsViewModel = settingsViewModel,
        adManager = adManager,
        stopwatchState = stopwatchState,
        settings = settings,
        isDark = isDark,
        showSplash = showSplash,
        needsLegalConsent = needsLegalConsent,
        showWarmUpGuide = showWarmUpGuide,
        showCoolDownGuide = showCoolDownGuide,
        hasActiveModal = hasActiveModal,
        isResultScreenVisible = isResultScreenVisible,
        hasAnyRunDialogOpen = hasAnyRunDialogOpen,
        supportsSelfUpdateCheck = supportsSelfUpdateCheck,
        autoAvailableUpdate = autoAvailableUpdate,
        snackbarHostState = snackbarHostState,
        onShowCoolDownGuide = { showCoolDownGuide = true }
    )

    DeltaRunTheme(darkTheme = isDark) {
        CompositionLocalProvider(
            LocalFeatureFlagsProvider provides featureFlagsProvider,
            LocalDistributionChannel provides distributionChannel,
            LocalRewardUnavailableNotice provides rewardUnavailableNotice,
            LocalReportRunDialogOpen provides { key, open ->
                if (open) {
                    localRunDialogs[key] = true
                } else {
                    localRunDialogs.remove(key)
                }
            }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val rootStage = when {
                    showSplash -> 0
                    needsLegalConsent -> 1
                    else -> 2
                }
                AnimatedContent(
                    targetState = rootStage,
                    transitionSpec = {
                        fadeIn(tween(260)) togetherWith fadeOut(tween(260))
                    },
                    label = "splash_to_main"
                ) { stage ->
                    if (stage == 0) {
                        SplashScreen(
                            isAppReady = isAppReady && acceptedLegalVersion != null,
                            onFinished = {
                                onSplashVisibilityChanged(false)
                                showSplash = false
                                if (!needsLegalConsent) {
                                    if (stopwatchState.selectedDistance == SprintDistance.LONG_RUN &&
                                        settings.warmUpGuideEnabled &&
                                        !warmUpCompletedForSelection &&
                                        stopwatchState.status == StopwatchStatus.READY
                                    ) {
                                        showWarmUpGuide = true
                                    }
                                }
                            }
                        )
                    } else if (stage == 1) {
                        LegalOnboardingScreen(
                            onContinue = {
                                onboardingLegalDoc = null
                                viewModel.acceptLegalTerms(LegalConfig.LEGAL_VERSION)
                                if (stopwatchState.selectedDistance == SprintDistance.LONG_RUN &&
                                    settings.warmUpGuideEnabled &&
                                    !warmUpCompletedForSelection &&
                                    stopwatchState.status == StopwatchStatus.READY
                                ) {
                                    showWarmUpGuide = true
                                }
                            },
                            onOpenTerms = { onboardingLegalDoc = LegalDocumentType.TERMS_OF_USE },
                            onOpenPrivacy = { onboardingLegalDoc = LegalDocumentType.PRIVACY_POLICY }
                        )
                    } else {
                        AnimatedContent(
                            targetState = activeWorkspace,
                            transitionSpec = { workspaceTransitionSpec(settings.animationsEnabled) },
                            label = "stage2_workspace"
                        ) { workspace ->
                            when (workspace) {
                                Stage2Workspace.WARM_UP -> DeltaRunRootWarmUpScreen(
                                    viewModel = viewModel,
                                    settings = settings,
                                    onTrackHomeRoute = {
                                        currentTrackedRoute = ROUTE_HOME
                                        onRouteChanged(ROUTE_HOME)
                                    },
                                    onCloseWarmUp = {
                                        warmUpCompletedForSelection = true
                                        showWarmUpGuide = false
                                    }
                                )
                                Stage2Workspace.COOL_DOWN -> DeltaRunRootCoolDownScreen(
                                    viewModel = viewModel,
                                    settings = settings,
                                    onTrackHomeRoute = {
                                        currentTrackedRoute = ROUTE_HOME
                                        onRouteChanged(ROUTE_HOME)
                                    },
                                    onCloseCoolDown = { showCoolDownGuide = false }
                                )
                                Stage2Workspace.LONG_RUN -> DeltaRunRootLongRunWorkspace(
                                    viewModel = viewModel,
                                    stopwatchState = stopwatchState,
                                    gpsTelemetry = gpsTelemetry,
                                    settings = settings,
                                    longestRunSession = longestRunSession,
                                    backgroundReadiness = backgroundReadiness,
                                    offlineMapState = offlineMapState,
                                    allSessions = allSessions,
                                    unlockedShareTemplates = unlockedShareTemplates,
                                    adsUiState = adsUiState,
                                    isDark = isDark,
                                    lastNonLongDistance = lastNonLongDistance,
                                    onGpsStartOrResume = onGpsStartOrResume,
                                    onShowBackgroundPermissionsDialog = { showBackgroundPermissionsDialog = true },
                                    onShowWarmUpGuide = { showWarmUpGuide = true },
                                    onShowCoolDownGuide = { showCoolDownGuide = true },
                                    onOpenTabRoute = { route ->
                                        bypassFullScreenWorkspace = true
                                        requestedTabRoute = route
                                    },
                                    onExitToSprint = { target, lockedMsg ->
                                        bypassFullScreenWorkspace = false
                                        viewModel.selectDistance(target, lockedMsg)
                                    },
                                    onWatchAdToUnlockShareTemplate = adAndShareCallbacks.onWatchAdToUnlockShareTemplate
                                )
                                Stage2Workspace.CUSTOM_RUN -> DeltaRunRootCustomRunWorkspace(
                                    viewModel = viewModel,
                                    stopwatchState = stopwatchState,
                                    gpsTelemetry = gpsTelemetry,
                                    settings = settings,
                                    offlineMapState = offlineMapState,
                                    allSessions = allSessions,
                                    unlockedShareTemplates = unlockedShareTemplates,
                                    adsUiState = adsUiState,
                                    isDark = isDark,
                                    lastNonLongDistance = lastNonLongDistance,
                                    onGpsStartOrResume = onGpsStartOrResume,
                                    onShowBackgroundPermissionsDialog = { showBackgroundPermissionsDialog = true },
                                    onShowWarmUpGuide = { showWarmUpGuide = true },
                                    onShowCoolDownGuide = { showCoolDownGuide = true },
                                    onOpenTabRoute = { route ->
                                        bypassFullScreenWorkspace = true
                                        requestedTabRoute = route
                                    },
                                    onExitToSprint = { target, lockedMsg ->
                                        bypassFullScreenWorkspace = false
                                        viewModel.selectDistance(target, lockedMsg)
                                    },
                                    onWatchAdToUnlockShareTemplate = adAndShareCallbacks.onWatchAdToUnlockShareTemplate
                                )
                                Stage2Workspace.MAIN_SCAFFOLD -> DeltaRunMainScaffold(
                                    activity = activity,
                                    viewModel = viewModel,
                                    settingsViewModel = settingsViewModel,
                                    adManager = adManager,
                                    bannerAdHolder = bannerAdHolder,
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
                                    unlockedShareTemplates = unlockedShareTemplates,
                                    syncedHealthConnectSessionIds = syncedHealthConnectSessionIds,
                                    isFocusModeActive = isFocusModeActive,
                                    shareAndExportUnlocked = shareAndExportUnlocked,
                                    isDarkTheme = isDark,
                                    hasActiveModal = hasActiveModal,
                                    hasAnyDialogOpen = hasAnyRunDialogOpen,
                                    requestedTabRoute = requestedTabRoute,
                                    openRouteRequest = openRouteRequest,
                                    snackbarHostState = snackbarHostState,
                                    coroutineScope = coroutineScope,
                                    permissionActions = permissionActions,
                                    onConsumeRequestedTabRoute = { requestedTabRoute = null },
                                    onClearPendingOpenRoute = onClearPendingOpenRoute,
                                    onTrackedRouteChanged = { currentTrackedRoute = it },
                                    onRouteChanged = onRouteChanged,
                                    onOpenBackgroundPermissions = { showBackgroundPermissionsDialog = true },
                                    onBypassFullScreenWorkspaceChanged = { bypassFullScreenWorkspace = it },
                                    showHomeLiveMapPreview = bypassFullScreenWorkspace,
                                    onWarmUpCompletedReset = { warmUpCompletedForSelection = false },
                                    onOpenWarmUpGuide = { showWarmUpGuide = true },
                                    onGpsStartOrResume = onGpsStartOrResume,
                                    onUnlockShareWithRewardedAd = adAndShareCallbacks.onUnlockShareWithRewardedAd,
                                    onWatchAdToUnlockShareTemplate = adAndShareCallbacks.onWatchAdToUnlockShareTemplate,
                                    onWatchAdToUnlockWidget = adAndShareCallbacks.onWatchAdToUnlockWidget,
                                    onExportCsv = adAndShareCallbacks.onExportCsv,
                                    onResetAllDataUiState = {
                                        viewModel.resetFilters()
                                        onSplashVisibilityChanged(true)
                                        showSplash = true
                                        onboardingLegalDoc = null
                                        onWarmUpVisibilityChanged(false)
                                        showWarmUpGuide = false
                                        showCoolDownGuide = false
                                        showBackgroundPermissionsDialog = false
                                        showVolumeMusicDialog = false
                                        pendingLocationDisclosure = null
                                        localRunDialogs.clear()
                                        backgroundLocationAttempted = false
                                        warmUpCompletedForSelection = false
                                        bypassFullScreenWorkspace = false
                                        pendingStartAfterPermission = false
                                        requestedTabRoute = null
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
                    }
                }

                DeltaRunRootOverlays(
                    unlockWidgetPromptId = unlockWidgetPromptId,
                    unlockedProWidgets = unlockedProWidgets,
                    adsUiState = adsUiState,
                    showBackgroundPermissionsDialog = showBackgroundPermissionsDialog,
                    pendingStartAfterPermission = pendingStartAfterPermission,
                    showVolumeMusicDialog = showVolumeMusicDialog,
                    pendingLocationDisclosure = pendingLocationDisclosure,
                    backgroundReadiness = backgroundReadiness,
                    healthConnectState = healthConnectState,
                    permissionActions = permissionActions,
                    snackbarHostState = snackbarHostState,
                    onClearPendingUnlockWidget = onClearPendingUnlockWidget,
                    onWatchAdToUnlockWidget = adAndShareCallbacks.onWatchAdToUnlockWidget,
                    onDismissBackgroundPermissionsDialog = {
                        showBackgroundPermissionsDialog = false
                        if (!viewModel.isMandatorySetupComplete(backgroundReadiness)) {
                            pendingStartAfterPermission = false
                        }
                    },
                    onAllowVolumeDuringMusic = {
                        showVolumeMusicDialog = false
                        viewModel.setVolumeAllowWhenMusicPlaying(true)
                    },
                    onKeepMediaVolumeOnly = {
                        showVolumeMusicDialog = false
                        viewModel.setVolumeAllowWhenMusicPlaying(false)
                    },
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

                DeltaRunRootStageDialogs(
                    activity = activity,
                    viewModel = viewModel,
                    stopwatchState = stopwatchState,
                    animationsEnabled = settings.animationsEnabled,
                    showSplash = showSplash,
                    needsLegalConsent = needsLegalConsent,
                    showWarmUpGuide = showWarmUpGuide,
                    showCoolDownGuide = showCoolDownGuide,
                    hasOtherModal = hasOtherModal,
                    showVolumeMusicDialog = showVolumeMusicDialog,
                    showWhatsNewDialog = showWhatsNewDialog,
                    whatsNewMinVersionExclusive = whatsNewMinVersionExclusive,
                    onboardingLegalDoc = onboardingLegalDoc,
                    supportsSelfUpdateCheck = supportsSelfUpdateCheck,
                    autoUpdateDialogRelease = autoUpdateDialogRelease,
                    onDismissOnboardingLegalDoc = { onboardingLegalDoc = null }
                )
            }
        }
    }
}
