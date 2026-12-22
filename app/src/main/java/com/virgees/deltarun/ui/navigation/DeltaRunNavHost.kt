package com.virgees.deltarun.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.google.android.gms.ads.nativead.NativeAd
import com.virgees.deltarun.ads.AdManager
import com.virgees.deltarun.ads.AdsUiState
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.health.StatsTimeframe
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.DeltaRunViewModel
import com.virgees.deltarun.ui.HistoryFilter
import com.virgees.deltarun.ui.HistoryUiState
import com.virgees.deltarun.ui.SettingsViewModel
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.legal.LegalDocumentType
import com.virgees.deltarun.ui.screens.HistoryScreen
import com.virgees.deltarun.ui.screens.HomeScreen
import com.virgees.deltarun.ui.screens.LegalDocumentScreen
import com.virgees.deltarun.ui.screens.PermissionsScreen
import com.virgees.deltarun.ui.screens.SettingsScreen
import com.virgees.deltarun.ui.screens.StatsScreen
import com.virgees.deltarun.widget.DeltaRunWidgetSpec

const val ROUTE_HOME = "home"
const val ROUTE_STATS = "stats"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_PERMISSIONS = "permissions"

private val AthleticNavEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

fun routeOrder(route: String?): Int = when {
    route == ROUTE_HOME -> 0
    route == ROUTE_STATS -> 1
    route == ROUTE_HISTORY -> 2
    route == ROUTE_SETTINGS || route == ROUTE_PERMISSIONS || LegalDocumentType.isLegalRoute(route) -> 3
    else -> 0
}

@Composable
fun DeltaRunNavHost(
    navController: NavHostController,
    viewModel: DeltaRunViewModel,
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
    unlockedShareTemplates: Set<String> = emptySet(),
    syncedHealthConnectSessionIds: Set<String> = emptySet(),
    isFocusModeActive: Boolean,
    shareAndExportUnlocked: Boolean,
    isDarkTheme: Boolean = false,
    onOpenBackgroundPermissions: () -> Unit,
    onBypassFullScreenWorkspaceChanged: (Boolean) -> Unit,
    showHomeLiveMapPreview: Boolean = true,
    onWarmUpCompletedReset: () -> Unit,
    onOpenWarmUpGuide: () -> Unit,
    onOpenCoolDownGuide: () -> Unit = {},
    onGpsStartOrResume: () -> Unit,
    onUnlockShareWithRewardedAd: ((() -> Unit) -> Unit),
    onWatchAdToUnlockShareTemplate: (HighlightTemplateStyle, () -> Unit) -> Unit = { _, onUnlocked -> onUnlocked() },
    onGrantFineLocation: () -> Unit,
    onGrantBackgroundLocation: () -> Unit,
    onGrantActivityRecognition: () -> Unit,
    onRequestHealthConnectPermissions: () -> Unit,
    onSyncAllHealthConnect: () -> Unit = viewModel::syncAllHistoryToHealthConnect,
    onSyncSingleHealthConnect: (StopwatchSession) -> Unit = viewModel::syncSingleSessionToHealthConnect,
    onGrantNotifications: () -> Unit,
    onRequestUnrestrictedBattery: () -> Unit,
    onWatchAdToUnlockWidget: (DeltaRunWidgetSpec) -> Unit,
    onActivateFocusMode: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onResetAllDataUiState: () -> Unit,
    onOpenPrivacyOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME,
        modifier = modifier,
        enterTransition = {
            if (!settings.animationsEnabled) {
                EnterTransition.None
            } else {
                val from = routeOrder(initialState.destination.route)
                val to = routeOrder(targetState.destination.route)
                val dir = if (to >= from) {
                    AnimatedContentTransitionScope.SlideDirection.Left
                } else {
                    AnimatedContentTransitionScope.SlideDirection.Right
                }
                slideIntoContainer(
                    towards = dir,
                    animationSpec = tween(360, easing = AthleticNavEasing),
                    initialOffset = { (it * 0.55f).toInt() }
                ) + fadeIn(
                    animationSpec = tween(260, delayMillis = 40)
                ) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = tween(360, easing = AthleticNavEasing)
                )
            }
        },
        exitTransition = {
            if (!settings.animationsEnabled) {
                ExitTransition.None
            } else {
                val from = routeOrder(initialState.destination.route)
                val to = routeOrder(targetState.destination.route)
                val dir = if (to >= from) {
                    AnimatedContentTransitionScope.SlideDirection.Left
                } else {
                    AnimatedContentTransitionScope.SlideDirection.Right
                }
                slideOutOfContainer(
                    towards = dir,
                    animationSpec = tween(300, easing = AthleticNavEasing),
                    targetOffset = { (it * 0.28f).toInt() }
                ) + fadeOut(
                    animationSpec = tween(190)
                ) + scaleOut(
                    targetScale = 0.94f,
                    animationSpec = tween(300, easing = AthleticNavEasing)
                )
            }
        },
        popEnterTransition = {
            if (!settings.animationsEnabled) {
                EnterTransition.None
            } else {
                val from = routeOrder(initialState.destination.route)
                val to = routeOrder(targetState.destination.route)
                val dir = if (to >= from) {
                    AnimatedContentTransitionScope.SlideDirection.Left
                } else {
                    AnimatedContentTransitionScope.SlideDirection.Right
                }
                slideIntoContainer(
                    towards = dir,
                    animationSpec = tween(340, easing = AthleticNavEasing),
                    initialOffset = { (it * 0.45f).toInt() }
                ) + fadeIn(
                    animationSpec = tween(240, delayMillis = 30)
                ) + scaleIn(
                    initialScale = 0.95f,
                    animationSpec = tween(340, easing = AthleticNavEasing)
                )
            }
        },
        popExitTransition = {
            if (!settings.animationsEnabled) {
                ExitTransition.None
            } else {
                val from = routeOrder(initialState.destination.route)
                val to = routeOrder(targetState.destination.route)
                val dir = if (to >= from) {
                    AnimatedContentTransitionScope.SlideDirection.Left
                } else {
                    AnimatedContentTransitionScope.SlideDirection.Right
                }
                slideOutOfContainer(
                    towards = dir,
                    animationSpec = tween(300, easing = AthleticNavEasing),
                    targetOffset = { (it * 0.35f).toInt() }
                ) + fadeOut(
                    animationSpec = tween(190)
                ) + scaleOut(
                    targetScale = 0.94f,
                    animationSpec = tween(300, easing = AthleticNavEasing)
                )
            }
        }
    ) {
        composable(ROUTE_HOME) {
            HomeScreen(
                uiState = stopwatchState,
                gpsTelemetry = gpsTelemetry,
                settings = settings,
                backgroundReadiness = backgroundReadiness,
                healthConnectState = healthConnectState,
                offlineMapState = offlineMapState,
                best100m = best100m,
                best200m = best200m,
                best400m = best400m,
                onDownloadMap = { viewModel.downloadOfflineMap(isDarkTheme = isDarkTheme) },
                onCancelMapDownload = viewModel::cancelOfflineMapDownload,
                onClearMapCache = viewModel::clearOfflineMapCache,
                onSelectMapStyle = viewModel::setMapVisualStyle,
                onOpenBackgroundPermissions = onOpenBackgroundPermissions,
                onSelectDistance = { dist, msg ->
                    if (dist == SprintDistance.LONG_RUN || dist == SprintDistance.CUSTOM) {
                        onBypassFullScreenWorkspaceChanged(false)
                    }
                    viewModel.selectDistance(dist, msg)
                    if (dist == SprintDistance.LONG_RUN &&
                        stopwatchState.status == StopwatchStatus.READY
                    ) {
                        onWarmUpCompletedReset()
                    }
                },
                onSelectCustomRun = { meters, useGps, targetTimeSeconds, msg ->
                    onBypassFullScreenWorkspaceChanged(false)
                    viewModel.selectCustomRun(meters, useGps, msg, targetTimeSeconds)
                },
                onLocationPermissionResult = viewModel::onLocationPermissionResult,
                onStartOrResume = onGpsStartOrResume,
                onPause = viewModel::onPauseClicked,
                onStop = viewModel::onStopClicked,
                onNewRun = viewModel::onNewRunClicked,
                onConfirmStop = viewModel::confirmStopSession,
                onConfirmStopWithMetadata = viewModel::confirmStopSession,
                onDismissStopConfirmation = viewModel::dismissStopConfirmation,
                onConfirmDiscard = viewModel::confirmDiscardSession,
                onDismissDiscard = viewModel::dismissDiscardDialog,
                onSaveInterrupted = viewModel::saveInterruptedSession,
                onResumeInterrupted = viewModel::resumeInterruptedSession,
                onDiscardInterrupted = viewModel::discardInterruptedSession,
                onToggleStartSequence = viewModel::toggleRunStartSequence,
                onNavigateToSettings = {
                    navController.navigate(ROUTE_SETTINGS) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateToStats = {
                    navController.navigate(ROUTE_STATS) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateToHistory = {
                    navController.navigate(ROUTE_HISTORY) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                unlockedTemplateIds = unlockedShareTemplates,
                rewardedAdStatus = adsUiState.effectiveRewardedStatus(),
                isNetworkConnected = adsUiState.isNetworkConnected,
                onWatchAdToUnlockTemplate = onWatchAdToUnlockShareTemplate,
                onOpenWarmUpGuide = onOpenWarmUpGuide,
                onOpenCoolDownGuide = onOpenCoolDownGuide,
                showLiveMapPreview = showHomeLiveMapPreview,
                latestSessionNumber = totalSessionCount,
                onToggleTheme = {
                    val nextMode = if (isDarkTheme) {
                        com.virgees.deltarun.domain.model.ThemeMode.LIGHT
                    } else {
                        com.virgees.deltarun.domain.model.ThemeMode.DARK
                    }
                    viewModel.setThemeMode(nextMode)
                },
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        composable(ROUTE_STATS) {
            val statsContext = LocalContext.current
            val statsDataTransferState by viewModel.dataTransferState.collectAsStateWithLifecycle()
            StatsScreen(
                timeframe = statsTimeframe,
                healthConnectState = healthConnectState,
                allSessions = allSessions,
                syncedSessionIds = syncedHealthConnectSessionIds,
                settings = settings,
                best100m = best100m,
                best200m = best200m,
                best400m = best400m,
                todayLocalHydrationMl = todayLocalHydrationMl,
                offlineMapState = offlineMapState,
                onDownloadMap = { viewModel.downloadOfflineMap(isDarkTheme = isDarkTheme) },
                onSelectTimeframe = viewModel::setStatsTimeframe,
                onRefreshHealthConnect = viewModel::refreshHealthConnectStatus,
                onRequestHealthConnectPermissions = onRequestHealthConnectPermissions,
                onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                onSyncAllToHealthConnect = onSyncAllHealthConnect,
                onSyncSingleToHealthConnect = onSyncSingleHealthConnect,
                onUpdateNotes = viewModel::updateSessionNotes,
                dataTransferState = statsDataTransferState,
                onPrepareSingleGpxExport = { session, onReady ->
                    viewModel.prepareSingleGpxExport(session, onReady)
                },
                onExportSingleGpxUri = { session, uri ->
                    viewModel.exportSingleGpxToUri(statsContext, session, uri)
                },
                onCancelDataTransfer = viewModel::cancelDataTransfer,
                onDismissDataTransferModal = viewModel::dismissDataTransferModal,
                onSuppressNextAppOpen = adManager::suppressNextAppOpen,
                onLogHydrationMl = viewModel::logHydrationMl,
                onLogWeightKg = viewModel::logWeightKg,
                onSaveDailyGoals = viewModel::setDailyFitnessGoals,
                onOpenHistory = {
                    navController.navigate(ROUTE_HISTORY) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                isShareUnlocked = shareAndExportUnlocked,
                unlockedTemplateIds = unlockedShareTemplates,
                rewardedAdStatus = adsUiState.effectiveRewardedStatus(),
                isNetworkConnected = adsUiState.isNetworkConnected,
                onWatchRewardedAd = onUnlockShareWithRewardedAd,
                onWatchAdToUnlockTemplate = onWatchAdToUnlockShareTemplate,
                onToggleTheme = {
                    val nextMode = if (isDarkTheme) {
                        com.virgees.deltarun.domain.model.ThemeMode.LIGHT
                    } else {
                        com.virgees.deltarun.domain.model.ThemeMode.DARK
                    }
                    viewModel.setThemeMode(nextMode)
                },
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        composable(ROUTE_HISTORY) {
            val historyContext = LocalContext.current
            val historyDataTransferState by viewModel.dataTransferState.collectAsStateWithLifecycle()
            HistoryScreen(
                sessions = filteredSessions,
                allSessions = allSessions,
                allSessionsCount = totalSessionCount,
                activeFilter = historyFilter,
                settings = settings,
                best100m = best100m,
                best200m = best200m,
                best400m = best400m,
                longestRunSession = longestRunSession,
                totalLongRunMeters = totalLongRunMeters,
                isFocusModeActive = isFocusModeActive,
                proInsightsUnlocked = shareAndExportUnlocked,
                historyUiState = historyUiState,
                rewardedAdStatus = adsUiState.effectiveRewardedStatus(),
                isNetworkConnected = adsUiState.isNetworkConnected,
                isSdkInitialized = adsUiState.isSdkInitialized,
                cachedNativeAd = cachedNativeAd,
                offlineMapState = offlineMapState,
                unlockedTemplateIds = unlockedShareTemplates,
                onWatchAdToUnlockTemplate = onWatchAdToUnlockShareTemplate,
                onDownloadMap = { viewModel.downloadOfflineMap(isDarkTheme = isDarkTheme) },
                onRequestNativeLoad = { adManager.loadNativeAd(forceRetry = true) },
                onUnlockProInsights = {
                    onUnlockShareWithRewardedAd {}
                },
                onExportCsv = onExportCsv,
                onSelectFilter = viewModel::setHistoryFilter,
                onUpdateNotes = viewModel::updateSessionNotes,
                onDeleteSession = viewModel::deleteSession,
                onStartRunning = {
                    onBypassFullScreenWorkspaceChanged(false)
                    navController.navigate(ROUTE_HOME) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                dataTransferState = historyDataTransferState,
                onPrepareSingleGpxExport = { session, onReady ->
                    viewModel.prepareSingleGpxExport(session, onReady)
                },
                onExportSingleGpxUri = { session, uri ->
                    viewModel.exportSingleGpxToUri(historyContext, session, uri)
                },
                onCancelDataTransfer = viewModel::cancelDataTransfer,
                onDismissDataTransferModal = viewModel::dismissDataTransferModal,
                onSuppressNextAppOpen = adManager::suppressNextAppOpen,
                syncedHealthConnectSessionIds = syncedHealthConnectSessionIds,
                onSyncSingleHealthConnect = onSyncSingleHealthConnect,
                onToggleTheme = {
                    val nextMode = if (isDarkTheme) {
                        com.virgees.deltarun.domain.model.ThemeMode.LIGHT
                    } else {
                        com.virgees.deltarun.domain.model.ThemeMode.DARK
                    }
                    viewModel.setThemeMode(nextMode)
                },
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                settingsViewModel = settingsViewModel,
                isFocusModeActive = isFocusModeActive,
                remainingFocusMinutes = adsUiState.remainingFocusMinutes,
                proInsightsUnlocked = shareAndExportUnlocked,
                adsUiState = adsUiState,
                onGrantFineLocation = onGrantFineLocation,
                onGrantBackgroundLocation = onGrantBackgroundLocation,
                onGrantActivityRecognition = onGrantActivityRecognition,
                onRequestHealthConnectPermissions = onRequestHealthConnectPermissions,
                onSyncAllToHealthConnect = onSyncAllHealthConnect,
                onGrantNotifications = onGrantNotifications,
                onRequestUnrestrictedBattery = onRequestUnrestrictedBattery,
                onActivateFocusMode = onActivateFocusMode,
                onUnlockOrExportCsv = onExportCsv,
                onDeleteAllDataCompleted = {
                    adManager.resetSessionRewards()
                    onResetAllDataUiState()
                },
                onOpenPrivacyOptions = onOpenPrivacyOptions,
                onOpenPermissionsScreen = {
                    navController.navigate(ROUTE_PERMISSIONS) {
                        launchSingleTop = true
                    }
                },
                onOpenLegalDocument = { docType ->
                    navController.navigate(docType.route) {
                        launchSingleTop = true
                    }
                },
                onWatchAdToUnlockWidget = onWatchAdToUnlockWidget,
                onSuppressNextAppOpen = adManager::suppressNextAppOpen,
                allSessions = allSessions,
                stopwatchState = stopwatchState,
                gpsTelemetry = gpsTelemetry,
                best100m = best100m,
                best200m = best200m,
                best400m = best400m,
                longestRunSession = longestRunSession,
                todayLocalHydrationMl = todayLocalHydrationMl,
                onToggleTheme = {
                    val nextMode = if (isDarkTheme) {
                        com.virgees.deltarun.domain.model.ThemeMode.LIGHT
                    } else {
                        com.virgees.deltarun.domain.model.ThemeMode.DARK
                    }
                    viewModel.setThemeMode(nextMode)
                },
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        composable(ROUTE_PERMISSIONS) {
            PermissionsScreen(
                backgroundReadiness = backgroundReadiness,
                healthConnectState = healthConnectState,
                onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                onBack = { navController.popBackStack() },
                onToggleTheme = {
                    val nextMode = if (isDarkTheme) {
                        com.virgees.deltarun.domain.model.ThemeMode.LIGHT
                    } else {
                        com.virgees.deltarun.domain.model.ThemeMode.DARK
                    }
                    viewModel.setThemeMode(nextMode)
                },
                onReviewRequiredPermissions = onOpenBackgroundPermissions,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        LegalDocumentType.entries.forEach { docType ->
            composable(docType.route) {
                LegalDocumentScreen(
                    docType = docType,
                    onBack = { navController.popBackStack() },
                    onToggleTheme = {
                        val nextMode = if (isDarkTheme) {
                            com.virgees.deltarun.domain.model.ThemeMode.LIGHT
                        } else {
                            com.virgees.deltarun.domain.model.ThemeMode.DARK
                        }
                        viewModel.setThemeMode(nextMode)
                    },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
