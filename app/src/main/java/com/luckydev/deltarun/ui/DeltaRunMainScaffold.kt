package com.luckydev.deltarun.ui

import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.ads.nativead.NativeAd
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdManager
import com.luckydev.deltarun.ads.AdShowRules
import com.luckydev.deltarun.ads.AdsUiState
import com.luckydev.deltarun.ads.BannerAdHolder
import com.luckydev.deltarun.ads.DeltaRunBannerAd
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.share.HighlightTemplateStyle
import com.luckydev.deltarun.ui.components.AdPrivacyOptionsDialog
import com.luckydev.deltarun.ui.components.DeltaRunBottomBar
import com.luckydev.deltarun.ui.components.DeltaRunNavigationRail
import com.luckydev.deltarun.ui.legal.LegalDocumentType
import com.luckydev.deltarun.ui.navigation.DeltaRunNavHost
import com.luckydev.deltarun.ui.navigation.ROUTE_HISTORY
import com.luckydev.deltarun.ui.navigation.ROUTE_HOME
import com.luckydev.deltarun.ui.navigation.ROUTE_PERMISSIONS
import com.luckydev.deltarun.ui.navigation.ROUTE_SETTINGS
import com.luckydev.deltarun.ui.navigation.ROUTE_STATS
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.widget.DeltaRunWidgetSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun DeltaRunMainScaffold(
    activity: ComponentActivity,
    viewModel: DeltaRunViewModel,
    settingsViewModel: SettingsViewModel,
    adManager: AdManager,
    bannerAdHolder: BannerAdHolder? = null,
    stopwatchState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    adsUiState: AdsUiState,
    cachedNativeAd: NativeAd?,
    backgroundReadiness: BackgroundReadinessState,
    offlineMapState: OfflineMapUiState,
    healthConnectState: HealthConnectUiState,
    statsTimeframe: StatsTimeframe,
    allSessions: List<StopwatchSession>,
    filteredSessions: List<StopwatchSession>,
    historyUiState: HistoryUiState,
    historyFilter: HistoryFilter,
    totalSessionCount: Int,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    longestRunSession: StopwatchSession?,
    totalLongRunMeters: Int,
    todayLocalHydrationMl: Int,
    unlockedProWidgets: Set<String>,
    unlockedShareTemplates: Set<String>,
    syncedHealthConnectSessionIds: Set<String> = emptySet(),
    isFocusModeActive: Boolean,
    shareAndExportUnlocked: Boolean,
    isDarkTheme: Boolean,
    hasActiveModal: Boolean,
    hasAnyDialogOpen: Boolean = hasActiveModal,
    requestedTabRoute: String?,
    openRouteRequest: String?,
    snackbarHostState: SnackbarHostState,
    coroutineScope: CoroutineScope,
    permissionActions: RootPermissionActions,
    onConsumeRequestedTabRoute: () -> Unit,
    onClearPendingOpenRoute: () -> Unit,
    onTrackedRouteChanged: (String) -> Unit,
    onRouteChanged: (String) -> Unit,
    onOpenBackgroundPermissions: () -> Unit,
    onBypassFullScreenWorkspaceChanged: (Boolean) -> Unit,
    showHomeLiveMapPreview: Boolean = true,
    onWarmUpCompletedReset: () -> Unit,
    onOpenWarmUpGuide: () -> Unit,
    onOpenCoolDownGuide: () -> Unit = {},
    onGpsStartOrResume: () -> Unit,
    onUnlockShareWithRewardedAd: ((() -> Unit) -> Unit),
    onWatchAdToUnlockShareTemplate: (HighlightTemplateStyle, () -> Unit) -> Unit,
    onWatchAdToUnlockWidget: (DeltaRunWidgetSpec) -> Unit,
    onExportCsv: () -> Unit,
    onResetAllDataUiState: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val activeRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
    val adUnavailableMsg = stringResource(R.string.ad_unavailable_retry_msg)
    val adOfflineMsg = stringResource(R.string.ads_offline_notice)
    val retryLabel = stringResource(R.string.action_retry)
    val focusGrantedMsg = stringResource(R.string.reward_focus_granted)
    val privacyPrefs = remember(activity) {
        activity.getSharedPreferences("deltarun_ad_privacy", Context.MODE_PRIVATE)
    }
    var showAdPrivacyDialog by remember { mutableStateOf(false) }
    var personalizedAdsEnabled by remember {
        mutableStateOf(privacyPrefs.getBoolean("personalized_ads", false))
    }

    SideEffect {
        onTrackedRouteChanged(activeRoute)
        onRouteChanged(activeRoute)
    }

    LaunchedEffect(activeRoute) {
        if (activeRoute == ROUTE_HISTORY || activeRoute == ROUTE_SETTINGS || activeRoute == ROUTE_STATS) {
            adManager.preloadAll()
        }
    }

    LaunchedEffect(requestedTabRoute) {
        val targetRoute = requestedTabRoute ?: return@LaunchedEffect
        onConsumeRequestedTabRoute()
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

    val colors = LocalDeltaRunColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        com.luckydev.deltarun.ui.components.DeltaRunAtmosphericCanvas()
        val useRailLayout = maxWidth >= 720.dp
        val isOnSettingsSubRoute = activeRoute == ROUTE_PERMISSIONS || LegalDocumentType.isLegalRoute(activeRoute)
        val selectedTabRoute = if (isOnSettingsSubRoute) ROUTE_SETTINGS else activeRoute
        val navigateToTab: (String) -> Unit = { route ->
            if (route == ROUTE_HOME && stopwatchState.isGpsActiveForCurrentRun) {
                viewModel.playUiClick()
                onBypassFullScreenWorkspaceChanged(false)
                navController.navigate(ROUTE_HOME) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            } else if (route == ROUTE_SETTINGS && isOnSettingsSubRoute) {
                viewModel.playUiClick()
                navController.popBackStack(ROUTE_SETTINGS, inclusive = false)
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
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                Column {
                    DeltaRunBannerAd(
                        bannerAdHolder = bannerAdHolder,
                        isFocusModeActive = isFocusModeActive,
                        isTimerRunning = stopwatchState.isTimerOrSequenceActive,
                        isNetworkConnected = adsUiState.isNetworkConnected,
                        isSdkInitialized = adsUiState.isSdkInitialized,
                        isDialogOpen = hasAnyDialogOpen,
                        isHiddenByScreen = isOnSettingsSubRoute,
                        isConsentFlowInProgress = adsUiState.isConsentFlowInProgress
                    )
                    if (!useRailLayout) {
                        DeltaRunBottomBar(
                            currentRoute = selectedTabRoute,
                            activeRoute = activeRoute,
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
                    DeltaRunNavigationRail(
                        currentRoute = selectedTabRoute,
                        activeRoute = activeRoute,
                        hapticEnabled = settings.hapticFeedbackEnabled,
                        onNavigate = navigateToTab
                    )
                }
                DeltaRunNavHost(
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
                    unlockedShareTemplates = unlockedShareTemplates,
                    syncedHealthConnectSessionIds = syncedHealthConnectSessionIds,
                    isFocusModeActive = isFocusModeActive,
                    shareAndExportUnlocked = shareAndExportUnlocked,
                    isDarkTheme = isDarkTheme,
                    onOpenBackgroundPermissions = onOpenBackgroundPermissions,
                    onBypassFullScreenWorkspaceChanged = onBypassFullScreenWorkspaceChanged,
                    showHomeLiveMapPreview = showHomeLiveMapPreview,
                    onWarmUpCompletedReset = onWarmUpCompletedReset,
                    onOpenWarmUpGuide = onOpenWarmUpGuide,
                    onOpenCoolDownGuide = onOpenCoolDownGuide,
                    onGpsStartOrResume = onGpsStartOrResume,
                    onUnlockShareWithRewardedAd = onUnlockShareWithRewardedAd,
                    onWatchAdToUnlockShareTemplate = onWatchAdToUnlockShareTemplate,
                    onGrantFineLocation = permissionActions.onGrantFineLocation,
                    onGrantBackgroundLocation = permissionActions.onGrantBackgroundLocation,
                    onGrantActivityRecognition = permissionActions.onGrantActivityRecognition,
                    onRequestHealthConnectPermissions = permissionActions.onRequestHealthConnectPermissions,
                    onSyncAllHealthConnect = permissionActions.onSyncAllHealthConnect,
                    onSyncSingleHealthConnect = permissionActions.onSyncSingleHealthConnect,
                    onGrantNotifications = permissionActions.onGrantNotifications,
                    onRequestUnrestrictedBattery = permissionActions.onRequestUnrestrictedBattery,
                    onWatchAdToUnlockWidget = onWatchAdToUnlockWidget,
                    onActivateFocusMode = {
                        launchRewardedAdFlow(
                            activity = activity,
                            adManager = adManager,
                            coroutineScope = coroutineScope,
                            snackbarHostState = snackbarHostState,
                            unavailableMessage = adUnavailableMsg,
                            offlineMessage = adOfflineMsg,
                            retryLabel = retryLabel,
                            onRewardEarned = {
                                adManager.grantFocusWindow(AdShowRules.FOCUS_WINDOW_MINUTES)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(focusGrantedMsg)
                                }
                            }
                        )
                    },
                    onExportCsv = onExportCsv,
                    onOpenHealthConnectSettings = { viewModel.openHealthConnectSettings(activity) },
                    onResetAllDataUiState = onResetAllDataUiState,
                    onOpenPrivacyOptions = {
                        showAdPrivacyDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }

    if (showAdPrivacyDialog) {
        AdPrivacyOptionsDialog(
            initialPersonalizedAds = personalizedAdsEnabled,
            onSaveConsent = { personalized ->
                personalizedAdsEnabled = personalized
                privacyPrefs.edit().putBoolean("personalized_ads", personalized).apply()
                showAdPrivacyDialog = false
                if (adsUiState.isPrivacyOptionsRequired) {
                    adManager.showPrivacyOptionsForm(activity) { errMsg ->
                        if (errMsg != null) {
                            Toast.makeText(
                                activity,
                                activity.getString(R.string.privacy_options_unavailable),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            },
            onDismiss = { showAdPrivacyDialog = false }
        )
    }
}
