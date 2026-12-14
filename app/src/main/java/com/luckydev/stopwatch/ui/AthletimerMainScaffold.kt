package com.luckydev.stopwatch.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.ads.nativead.NativeAd
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.ads.AdManager
import com.luckydev.stopwatch.ads.AdsUiState
import com.luckydev.stopwatch.ads.AthletimerBannerAd
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.GpsRunTelemetry
import com.luckydev.stopwatch.domain.model.StopwatchSession
import com.luckydev.stopwatch.health.HealthConnectUiState
import com.luckydev.stopwatch.health.StatsTimeframe
import com.luckydev.stopwatch.location.BackgroundReadinessState
import com.luckydev.stopwatch.map.OfflineMapUiState
import com.luckydev.stopwatch.share.HighlightTemplateStyle
import com.luckydev.stopwatch.ui.components.AthletimerBottomBar
import com.luckydev.stopwatch.ui.components.AthletimerNavigationRail
import com.luckydev.stopwatch.ui.legal.LegalDocumentType
import com.luckydev.stopwatch.ui.navigation.AthletimerNavHost
import com.luckydev.stopwatch.ui.navigation.ROUTE_HISTORY
import com.luckydev.stopwatch.ui.navigation.ROUTE_HOME
import com.luckydev.stopwatch.ui.navigation.ROUTE_PERMISSIONS
import com.luckydev.stopwatch.ui.navigation.ROUTE_SETTINGS
import com.luckydev.stopwatch.ui.navigation.ROUTE_STATS
import com.luckydev.stopwatch.ui.theme.LocalAthletimerColors
import com.luckydev.stopwatch.widget.AthletimerWidgetSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun AthletimerMainScaffold(
    activity: ComponentActivity,
    viewModel: AthletimerViewModel,
    settingsViewModel: SettingsViewModel,
    adManager: AdManager,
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
    isFocusModeActive: Boolean,
    shareAndExportUnlocked: Boolean,
    isDarkTheme: Boolean,
    hasActiveModal: Boolean,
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
    onWarmUpCompletedReset: () -> Unit,
    onOpenWarmUpGuide: () -> Unit,
    onGpsStartOrResume: () -> Unit,
    onUnlockShareWithRewardedAd: ((() -> Unit) -> Unit),
    onWatchAdToUnlockShareTemplate: (HighlightTemplateStyle, () -> Unit) -> Unit,
    onWatchAdToUnlockWidget: (AthletimerWidgetSpec) -> Unit,
    onExportCsv: () -> Unit,
    onResetAllDataUiState: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val activeRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
    val adLoadingMsg = stringResource(R.string.ad_loading_try_again)
    val adOfflineMsg = stringResource(R.string.ads_offline_notice)
    val focusGrantedMsg = stringResource(R.string.reward_focus_granted)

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

    val colors = LocalAthletimerColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRailLayout = maxWidth >= 720.dp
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
                        isTimerRunning = stopwatchState.isTimerOrSequenceActive,
                        isNetworkConnected = adsUiState.isNetworkConnected,
                        isSdkInitialized = adsUiState.isSdkInitialized,
                        isDialogOpen = hasActiveModal
                    )
                    if (!useRailLayout) {
                        AthletimerBottomBar(
                            currentRoute = if (
                                activeRoute == ROUTE_PERMISSIONS ||
                                LegalDocumentType.isLegalRoute(activeRoute)
                            ) {
                                ROUTE_SETTINGS
                            } else {
                                activeRoute
                            },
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
                        currentRoute = if (
                            activeRoute == ROUTE_PERMISSIONS ||
                            LegalDocumentType.isLegalRoute(activeRoute)
                        ) {
                            ROUTE_SETTINGS
                        } else {
                            activeRoute
                        },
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
                    unlockedShareTemplates = unlockedShareTemplates,
                    isFocusModeActive = isFocusModeActive,
                    shareAndExportUnlocked = shareAndExportUnlocked,
                    isDarkTheme = isDarkTheme,
                    onOpenBackgroundPermissions = onOpenBackgroundPermissions,
                    onBypassFullScreenWorkspaceChanged = onBypassFullScreenWorkspaceChanged,
                    onWarmUpCompletedReset = onWarmUpCompletedReset,
                    onOpenWarmUpGuide = onOpenWarmUpGuide,
                    onGpsStartOrResume = onGpsStartOrResume,
                    onUnlockShareWithRewardedAd = onUnlockShareWithRewardedAd,
                    onWatchAdToUnlockShareTemplate = onWatchAdToUnlockShareTemplate,
                    onGrantFineLocation = permissionActions.onGrantFineLocation,
                    onGrantBackgroundLocation = permissionActions.onGrantBackgroundLocation,
                    onGrantActivityRecognition = permissionActions.onGrantActivityRecognition,
                    onRequestHealthConnectPermissions = permissionActions.onRequestHealthConnectPermissions,
                    onGrantNotifications = permissionActions.onGrantNotifications,
                    onRequestUnrestrictedBattery = permissionActions.onRequestUnrestrictedBattery,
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
                    onResetAllDataUiState = onResetAllDataUiState,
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
