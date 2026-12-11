package com.luckydev.athletimer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.luckydev.athletimer.ads.AthletimerBannerAd
import androidx.health.connect.client.PermissionController
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.health.HealthConnectAvailability
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.location.BackgroundPowerHelper
import com.luckydev.athletimer.share.ShareDispatchResult
import com.luckydev.athletimer.share.SocialShareDispatcher
import com.luckydev.athletimer.ui.AthletimerViewModel
import com.luckydev.athletimer.ui.HapticPattern
import com.luckydev.athletimer.ui.UiFeedbackEvent
import com.luckydev.athletimer.ui.components.BackgroundRunPermissionsDialog
import com.luckydev.athletimer.ui.components.LocationDisclosureMode
import com.luckydev.athletimer.ui.components.LocationPermissionDisclosureDialog
import com.luckydev.athletimer.ui.screens.CoolDownStretchScreen
import com.luckydev.athletimer.ui.screens.CustomRunFullScreen
import com.luckydev.athletimer.ui.screens.HistoryScreen
import com.luckydev.athletimer.ui.screens.HomeScreen
import com.luckydev.athletimer.ui.screens.LongRunFullScreen
import com.luckydev.athletimer.ui.screens.PermissionsScreen
import com.luckydev.athletimer.ui.screens.SettingsScreen
import com.luckydev.athletimer.ui.screens.SplashScreen
import com.luckydev.athletimer.ui.screens.StatsScreen
import com.luckydev.athletimer.ui.screens.WarmUpStretchScreen
import com.luckydev.athletimer.ui.theme.AthletimerTheme
import com.luckydev.athletimer.ui.theme.BurgundyBg
import com.luckydev.athletimer.ui.theme.CreamBg
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import com.luckydev.athletimer.widget.AthletimerWidgetSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

const val ROUTE_HOME = "home"
const val ROUTE_STATS = "stats"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_PERMISSIONS = "permissions"

class MainActivity : ComponentActivity() {

    private val viewModel: AthletimerViewModel by viewModels {
        val app = application as AthletimerApp
        AthletimerViewModel.Factory(
            coordinator = app.stopwatchCoordinator,
            historyRepository = app.historyRepository,
            preferencesRepository = app.preferencesRepository
        )
    }

    private var currentRoute: String = ROUTE_HOME
    private var splashVisible: Boolean = true
    private var warmUpVisible: Boolean = false
    private val pendingUnlockWidgetId = MutableStateFlow<String?>(null)
    private val pendingOpenRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleWidgetLaunchIntent(intent)

        setContent {
            val app = application as AthletimerApp
            val adManager = app.adManager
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
            splashVisible = showSplash
            var showWarmUpGuide by rememberSaveable { mutableStateOf(false) }
            var showCoolDownGuide by rememberSaveable { mutableStateOf(false) }
            var showBackgroundPermissionsDialog by rememberSaveable { mutableStateOf(false) }
            var backgroundLocationAttempted by rememberSaveable { mutableStateOf(false) }
            var pendingLocationDisclosure by rememberSaveable { mutableStateOf<LocationDisclosureMode?>(null) }
            warmUpVisible = showWarmUpGuide || showCoolDownGuide
            var warmUpCompletedForSelection by rememberSaveable { mutableStateOf(false) }
            var bypassFullScreenWorkspace by rememberSaveable { mutableStateOf(false) }
            var pendingStartAfterPermission by remember { mutableStateOf(false) }
            var openHistoryOnMain by rememberSaveable { mutableStateOf(false) }
            var lastNonLongDistance by rememberSaveable { mutableStateOf(SprintDistance.D100M) }
            var previousSelectedDistance by remember { mutableStateOf(stopwatchState.selectedDistance) }

            LaunchedEffect(openRouteRequest) {
                when (openRouteRequest) {
                    ROUTE_HOME -> {
                        bypassFullScreenWorkspace = false
                        if (stopwatchState.isGpsActiveForCurrentRun) {
                            pendingOpenRoute.value = null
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
                val currentReadiness = BackgroundPowerHelper.readState(this@MainActivity)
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
                        BackgroundPowerHelper.openAppSettings(this@MainActivity)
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
                        } catch (_: Throwable) {
                            viewModel.openHealthConnectSettings(this@MainActivity)
                        }
                    }
                    HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> {
                        viewModel.openHealthConnectSettings(this@MainActivity)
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
                BackgroundPowerHelper.requestBatteryOptimizationExemption(this@MainActivity)
            }

            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            val hostView = LocalView.current
            LaunchedEffect(isDark) {
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, hostView)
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

            // Keep screen awake across all screens and stopwatch states when enabled
            val shouldKeepAwake = settings.keepScreenAwake
            DisposableEffect(shouldKeepAwake) {
                if (shouldKeepAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val view = LocalView.current
            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
            val adLoadingMsg = stringResource(R.string.ad_loading_try_again)
            val adOfflineMsg = stringResource(R.string.ads_offline_notice)
            val focusGrantedMsg = stringResource(R.string.reward_focus_granted)
            val exportGrantedMsg = stringResource(R.string.reward_export_granted)
            val shareGrantedMsg = stringResource(R.string.share_reward_granted)
            val csvNoAppMsg = stringResource(R.string.csv_export_no_app)
            val onUnlockShareWithRewardedAd: ((() -> Unit) -> Unit) = { onUnlocked ->
                adManager.showRewardedAd(
                    activity = this@MainActivity,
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
                val widgetName = getString(spec.titleRes)
                adManager.showRewardedAd(
                    activity = this@MainActivity,
                    onRewardEarned = {
                        viewModel.unlockProWidget(spec.id, this@MainActivity)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                getString(R.string.widget_unlocked_toast, widgetName)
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
                        activity = this@MainActivity,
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
                        is UiFeedbackEvent.Haptic -> {
                            triggerHaptic(this@MainActivity, view, event.pattern)
                        }
                        is UiFeedbackEvent.ShowMessage -> {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(event.message)
                        }
                    }
                }
            }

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
                                    splashVisible = false
                                    showSplash = false
                                    if (stopwatchState.selectedDistance == SprintDistance.LONG_RUN &&
                                        settings.warmUpGuideEnabled &&
                                        !warmUpCompletedForSelection &&
                                        stopwatchState.status == StopwatchStatus.READY
                                    ) {
                                        showWarmUpGuide = true
                                    }
                                    adManager.markColdStartSplashFinished(this@MainActivity)
                                }
                            )
                    } else if (stopwatchState.isGpsActiveForCurrentRun && showWarmUpGuide) {
                        currentRoute = ROUTE_HOME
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
                        currentRoute = ROUTE_HOME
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
                        currentRoute == ROUTE_HOME &&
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
                        currentRoute == ROUTE_HOME &&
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
                        currentRoute = activeRoute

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
                            pendingOpenRoute.value = null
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
                                    NavHost(
                                        navController = navController,
                                        startDestination = ROUTE_HOME,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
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
                                        offlineMapState = offlineMapState,
                                        tileLookup = viewModel::lookupSatelliteTile,
                                        onDownload10KmMap = { viewModel.download10KmOfflineMap() },
                                        onCancelMapDownload = viewModel::cancelOfflineMapDownload,
                                        onClearMapCache = viewModel::clearOfflineMapCache,
                                        onOpenBackgroundPermissions = { showBackgroundPermissionsDialog = true },
                                        onSelectDistance = { dist, msg ->
                                            if (dist == SprintDistance.LONG_RUN || dist == SprintDistance.CUSTOM) {
                                                bypassFullScreenWorkspace = false
                                            }
                                            viewModel.selectDistance(dist, msg)
                                            if (dist == SprintDistance.LONG_RUN &&
                                                settings.warmUpGuideEnabled &&
                                                stopwatchState.status == StopwatchStatus.READY
                                            ) {
                                                warmUpCompletedForSelection = false
                                                showWarmUpGuide = true
                                            }
                                        },
                                        onSelectCustomRun = { meters, useGps, targetTimeSeconds, msg ->
                                            bypassFullScreenWorkspace = false
                                            viewModel.selectCustomRun(meters, useGps, msg, targetTimeSeconds)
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
                                        onNavigateToSettings = {
                                            navController.navigate(ROUTE_SETTINGS) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        isShareUnlocked = shareAndExportUnlocked,
                                        rewardedAdStatus = adsUiState.rewardedStatus,
                                        isNetworkConnected = adsUiState.isNetworkConnected,
                                        onWatchRewardedAd = onUnlockShareWithRewardedAd,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }

                                composable(ROUTE_STATS) {
                                    StatsScreen(
                                        timeframe = statsTimeframe,
                                        healthConnectState = healthConnectState,
                                        allSessions = allSessions,
                                        settings = settings,
                                        best100m = best100m,
                                        best200m = best200m,
                                        best400m = best400m,
                                        todayLocalHydrationMl = todayLocalHydrationMl,
                                        onSelectTimeframe = viewModel::setStatsTimeframe,
                                        onRefreshHealthConnect = viewModel::refreshHealthConnectStatus,
                                        onRequestHealthConnectPermissions = onRequestHealthConnectPermissions,
                                        onOpenHealthConnectSettings = { viewModel.openHealthConnectSettings(this@MainActivity) },
                                        onSyncAllToHealthConnect = viewModel::syncAllHistoryToHealthConnect,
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
                                        tileLookup = viewModel::lookupSatelliteTile,
                                        isShareUnlocked = shareAndExportUnlocked,
                                        rewardedAdStatus = adsUiState.rewardedStatus,
                                        isNetworkConnected = adsUiState.isNetworkConnected,
                                        onWatchRewardedAd = onUnlockShareWithRewardedAd,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }

                                composable(ROUTE_HISTORY) {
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
                                        rewardedAdStatus = adsUiState.rewardedStatus,
                                        isNetworkConnected = adsUiState.isNetworkConnected,
                                        isSdkInitialized = adsUiState.isSdkInitialized,
                                        cachedNativeAd = cachedNativeAd,
                                        offlineMapState = offlineMapState,
                                        tileLookup = viewModel::lookupSatelliteTile,
                                        isShareUnlocked = shareAndExportUnlocked,
                                        onWatchRewardedAd = onUnlockShareWithRewardedAd,
                                        onDownload10KmMap = { viewModel.download10KmOfflineMap() },
                                        onRequestNativeLoad = { adManager.loadNativeAd(forceRetry = true) },
                                        onUnlockProInsights = {
                                            onUnlockShareWithRewardedAd {}
                                        },
                                        onExportCsv = {
                                            if (shareAndExportUnlocked) {
                                                shareTrainingCsv(
                                                    context = this@MainActivity,
                                                    sessions = allSessions,
                                                    showCentiseconds = settings.showCentiseconds,
                                                    noAppMessage = csvNoAppMsg
                                                )
                                            } else {
                                                onUnlockShareWithRewardedAd {
                                                    shareTrainingCsv(
                                                        context = this@MainActivity,
                                                        sessions = allSessions,
                                                        showCentiseconds = settings.showCentiseconds,
                                                        noAppMessage = csvNoAppMsg
                                                    )
                                                }
                                            }
                                        },
                                        onSelectFilter = viewModel::setHistoryFilter,
                                        onUpdateNotes = viewModel::updateSessionNotes,
                                        onDeleteSession = viewModel::deleteSession,
                                        onStartRunning = {
                                            bypassFullScreenWorkspace = false
                                            navController.navigate(ROUTE_HOME) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }

                                composable(ROUTE_SETTINGS) {
                                    SettingsScreen(
                                        settings = settings,
                                        totalSessionCount = totalSessionCount,
                                        isFocusModeActive = isFocusModeActive,
                                        remainingFocusMinutes = adsUiState.remainingFocusMinutes,
                                        proInsightsUnlocked = shareAndExportUnlocked,
                                        adsUiState = adsUiState,
                                        backgroundReadiness = backgroundReadiness,
                                        offlineMapState = offlineMapState,
                                        healthConnectState = healthConnectState,
                                        onGrantFineLocation = onGrantFineLocation,
                                        onGrantBackgroundLocation = onGrantBackgroundLocation,
                                        onGrantActivityRecognition = onGrantActivityRecognition,
                                        onRequestHealthConnectPermissions = onRequestHealthConnectPermissions,
                                        onOpenHealthConnectSettings = { viewModel.openHealthConnectSettings(this@MainActivity) },
                                        onSyncAllToHealthConnect = viewModel::syncAllHistoryToHealthConnect,
                                        onGrantNotifications = onGrantNotifications,
                                        onRequestUnrestrictedBattery = onRequestUnrestrictedBattery,
                                        onSetAutoDownloadOfflineMap = viewModel::setAutoDownloadOfflineMap,
                                        onDownload10KmMap = { viewModel.download10KmOfflineMap() },
                                        onCancelMapDownload = viewModel::cancelOfflineMapDownload,
                                        onClearMapCache = viewModel::clearOfflineMapCache,
                                        onActivateFocusMode = {
                                            adManager.showRewardedInterstitialAd(
                                                activity = this@MainActivity,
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
                                        onUnlockOrExportCsv = {
                                            if (shareAndExportUnlocked) {
                                                shareTrainingCsv(
                                                    context = this@MainActivity,
                                                    sessions = allSessions,
                                                    showCentiseconds = settings.showCentiseconds,
                                                    noAppMessage = csvNoAppMsg
                                                )
                                            } else {
                                                onUnlockShareWithRewardedAd {
                                                    shareTrainingCsv(
                                                        context = this@MainActivity,
                                                        sessions = allSessions,
                                                        showCentiseconds = settings.showCentiseconds,
                                                        noAppMessage = csvNoAppMsg
                                                    )
                                                }
                                            }
                                        },
                                        onSetThemeMode = viewModel::setThemeMode,
                                        onSetTickSoundEnabled = viewModel::setTickSoundEnabled,
                                        onSetTickVolume = viewModel::setTickVolume,
                                        onSetVoiceCoachEnabled = viewModel::setVoiceCoachEnabled,
                                        onSetDefaultDistance = viewModel::setDefaultDistance,
                                        onSetVolumeControlsEnabled = viewModel::setVolumeControlsEnabled,
                                        onSetStopConfirmation = viewModel::setStopConfirmation,
                                        onSetKeepScreenAwake = viewModel::setKeepScreenAwake,
                                        onSetAutoPauseEnabled = viewModel::setAutoPauseEnabled,
                                        onSetWarmUpGuideEnabled = viewModel::setWarmUpGuideEnabled,
                                        onSetCoolDownGuideEnabled = viewModel::setCoolDownGuideEnabled,
                                        onSetShowCentiseconds = viewModel::setShowCentiseconds,
                                        onSetAnimationsEnabled = viewModel::setAnimationsEnabled,
                                        onSetHapticFeedbackEnabled = viewModel::setHapticFeedbackEnabled,
                                        onClearAllHistory = viewModel::clearAllHistory,
                                        onResetSettings = viewModel::resetSettings,
                                        onDeleteAllData = {
                                            viewModel.deleteAllUserData {
                                                adManager.resetSessionRewards()
                                                splashVisible = true
                                                showSplash = true
                                                warmUpVisible = false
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
                                                currentRoute = ROUTE_HOME
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    getString(R.string.delete_all_data_done),
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        },
                                        onOpenPrivacyOptions = {
                                            adManager.showPrivacyOptionsForm(this@MainActivity) { errMsg ->
                                                if (errMsg != null) {
                                                    Toast.makeText(
                                                        this@MainActivity,
                                                        getString(R.string.privacy_options_unavailable),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        },
                                        onOpenPermissionsScreen = {
                                            navController.navigate(ROUTE_PERMISSIONS) {
                                                launchSingleTop = true
                                            }
                                        },
                                        unlockedProWidgetIds = unlockedProWidgets,
                                        onWatchAdToUnlockWidget = onWatchAdToUnlockWidget,
                                        allSessions = allSessions,
                                        stopwatchState = stopwatchState,
                                        gpsTelemetry = gpsTelemetry,
                                        best100m = best100m,
                                        best200m = best200m,
                                        best400m = best400m,
                                        longestRunSession = longestRunSession,
                                        todayLocalHydrationMl = todayLocalHydrationMl,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }

                                composable(ROUTE_PERMISSIONS) {
                                    PermissionsScreen(
                                        backgroundReadiness = backgroundReadiness,
                                        healthConnectState = healthConnectState,
                                        onOpenHealthConnectSettings = {
                                            viewModel.openHealthConnectSettings(this@MainActivity)
                                        },
                                        onBack = { navController.popBackStack() },
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                                    }
                                }
                            }
                        }
                    }
                    }
                    val unlockSpec = unlockWidgetPromptId?.let { AthletimerWidgetCatalog.findById(it) }
                    if (unlockSpec != null) {
                        val widgetName = stringResource(unlockSpec.titleRes)
                        val dialogColors = LocalAthletimerColors.current
                        LaunchedEffect(unlockSpec.id, unlockedProWidgets) {
                            if (unlockedProWidgets.contains(unlockSpec.id)) {
                                pendingUnlockWidgetId.value = null
                            }
                        }
                        if (!unlockedProWidgets.contains(unlockSpec.id)) {
                            AlertDialog(
                                onDismissRequest = { pendingUnlockWidgetId.value = null },
                                containerColor = dialogColors.cardBackground,
                                titleContentColor = dialogColors.primaryText,
                                textContentColor = dialogColors.secondaryText,
                                title = {
                                    Text(
                                        text = stringResource(R.string.widget_unlock_dialog_title),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                },
                                text = {
                                    Text(
                                        text = stringResource(R.string.widget_unlock_dialog_msg, widgetName),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            pendingUnlockWidgetId.value = null
                                            onWatchAdToUnlockWidget(unlockSpec)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = dialogColors.accent,
                                            contentColor = if (dialogColors.isDark) dialogColors.background else Color.White
                                        ),
                                        modifier = Modifier.testTag("widget_unlock_confirm_btn")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.widget_unlock_dialog_cta),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = { pendingUnlockWidgetId.value = null },
                                        modifier = Modifier.testTag("widget_unlock_cancel_btn")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_cancel),
                                            color = dialogColors.secondaryText
                                        )
                                    }
                                }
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
    }

    override fun onResume() {
        super.onResume()
        viewModel.onLocationPermissionResult()
        viewModel.refreshBackgroundReadiness()
        viewModel.refreshHealthConnectStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetLaunchIntent(intent)
    }

    private fun handleWidgetLaunchIntent(launchIntent: Intent?) {
        launchIntent?.getStringExtra(EXTRA_SELECT_DISTANCE)?.let { code ->
            val distance = SprintDistance.fromCode(code)
            val app = application as? AthletimerApp ?: return@let
            app.stopwatchCoordinator.selectDistance(distance)
        }
        launchIntent?.getStringExtra(EXTRA_UNLOCK_WIDGET_ID)?.let { unlockId ->
            if (AthletimerWidgetCatalog.findById(unlockId) != null) {
                pendingUnlockWidgetId.value = unlockId
            }
        }
        launchIntent?.getStringExtra(EXTRA_OPEN_ROUTE)?.let { route ->
            if (route == ROUTE_HOME || route == ROUTE_STATS || route == ROUTE_HISTORY || route == ROUTE_SETTINGS) {
                pendingOpenRoute.value = route
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val isHomeActive = currentRoute == ROUTE_HOME
        if ((keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            !warmUpVisible &&
            viewModel.canInterceptVolumeKeys(isOnHomeScreen = isHomeActive, isSplashVisible = splashVisible)
        ) {
            if (event.repeatCount == 0) {
                when (keyCode) {
                    KeyEvent.KEYCODE_VOLUME_UP -> viewModel.onVolumeUpPressed()
                    KeyEvent.KEYCODE_VOLUME_DOWN -> viewModel.onVolumeDownPressed()
                }
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val isHomeActive = currentRoute == ROUTE_HOME
        if ((keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            !warmUpVisible &&
            viewModel.canInterceptVolumeKeys(isOnHomeScreen = isHomeActive, isSplashVisible = splashVisible)
        ) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    @Suppress("DEPRECATION")
    private fun triggerHaptic(context: Context, view: View, pattern: HapticPattern) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) {
                val hapticConst = when (pattern) {
                    HapticPattern.TAP, HapticPattern.COUNTDOWN_TICK -> HapticFeedbackConstants.CLOCK_TICK
                    HapticPattern.PAUSE_SINGLE -> HapticFeedbackConstants.CONTEXT_CLICK
                    HapticPattern.PACE_ON_TARGET -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.CONTEXT_CLICK
                    }
                    HapticPattern.PACE_SLOWER_ALERT -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.REJECT
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    }
                    HapticPattern.START_DOUBLE,
                    HapticPattern.SWITCH_TRIPLE,
                    HapticPattern.FINISH_CELEBRATE -> HapticFeedbackConstants.LONG_PRESS
                }
                view.performHapticFeedback(hapticConst)
                return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val supportsAmplitude = vibrator.hasAmplitudeControl()
                val effect = when (pattern) {
                    HapticPattern.TAP -> VibrationEffect.createOneShot(
                        20L,
                        if (supportsAmplitude) 110 else VibrationEffect.DEFAULT_AMPLITUDE
                    )
                    HapticPattern.COUNTDOWN_TICK -> VibrationEffect.createOneShot(
                        30L,
                        if (supportsAmplitude) 160 else VibrationEffect.DEFAULT_AMPLITUDE
                    )
                    HapticPattern.PAUSE_SINGLE -> VibrationEffect.createOneShot(
                        55L,
                        if (supportsAmplitude) 195 else VibrationEffect.DEFAULT_AMPLITUDE
                    )
                    HapticPattern.START_DOUBLE -> {
                        val timings = longArrayOf(0L, 65L, 80L, 90L)
                        if (supportsAmplitude) {
                            VibrationEffect.createWaveform(timings, intArrayOf(0, 210, 0, 255), -1)
                        } else {
                            VibrationEffect.createWaveform(timings, -1)
                        }
                    }
                    HapticPattern.SWITCH_TRIPLE -> {
                        val timings = longArrayOf(0L, 65L, 70L, 65L, 70L, 100L)
                        if (supportsAmplitude) {
                            VibrationEffect.createWaveform(timings, intArrayOf(0, 210, 0, 210, 0, 255), -1)
                        } else {
                            VibrationEffect.createWaveform(timings, -1)
                        }
                    }
                    HapticPattern.FINISH_CELEBRATE -> {
                        val timings = longArrayOf(0L, 90L, 70L, 90L, 70L, 240L)
                        if (supportsAmplitude) {
                            VibrationEffect.createWaveform(timings, intArrayOf(0, 230, 0, 245, 0, 255), -1)
                        } else {
                            VibrationEffect.createWaveform(timings, -1)
                        }
                    }
                    HapticPattern.PACE_ON_TARGET -> {
                        val timings = longArrayOf(0L, 70L, 95L, 70L)
                        if (supportsAmplitude) {
                            VibrationEffect.createWaveform(timings, intArrayOf(0, 235, 0, 235), -1)
                        } else {
                            VibrationEffect.createWaveform(timings, -1)
                        }
                    }
                    HapticPattern.PACE_SLOWER_ALERT -> {
                        val timings = longArrayOf(0L, 230L, 110L, 230L, 110L, 380L)
                        if (supportsAmplitude) {
                            VibrationEffect.createWaveform(timings, intArrayOf(0, 255, 0, 255, 0, 255), -1)
                        } else {
                            VibrationEffect.createWaveform(timings, -1)
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else {
                    val audioAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    vibrator.vibrate(effect, audioAttrs)
                }
            } else {
                val timings = when (pattern) {
                    HapticPattern.TAP -> longArrayOf(0L, 20L)
                    HapticPattern.COUNTDOWN_TICK -> longArrayOf(0L, 30L)
                    HapticPattern.PAUSE_SINGLE -> longArrayOf(0L, 55L)
                    HapticPattern.START_DOUBLE -> longArrayOf(0L, 65L, 80L, 90L)
                    HapticPattern.SWITCH_TRIPLE -> longArrayOf(0L, 65L, 70L, 65L, 70L, 100L)
                    HapticPattern.FINISH_CELEBRATE -> longArrayOf(0L, 90L, 70L, 90L, 70L, 240L)
                    HapticPattern.PACE_ON_TARGET -> longArrayOf(0L, 70L, 95L, 70L)
                    HapticPattern.PACE_SLOWER_ALERT -> longArrayOf(0L, 230L, 110L, 230L, 110L, 380L)
                }
                vibrator.vibrate(timings, -1)
            }
        } catch (_: Throwable) {
            // Ignore on devices/emulators without vibrator hardware
        }
    }

    private fun shareTrainingCsv(
        context: Context,
        sessions: List<StopwatchSession>,
        showCentiseconds: Boolean,
        noAppMessage: String
    ) {
        if (sessions.isEmpty()) {
            Toast.makeText(
                context,
                context.getString(R.string.csv_export_empty_msg),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val result = SocialShareDispatcher.shareCsvFile(
            context = context,
            sessions = sessions,
            showCentiseconds = showCentiseconds,
            chooserTitle = context.getString(R.string.csv_export_chooser_title)
        )
        if (result == ShareDispatchResult.NO_TARGET_APP) {
            Toast.makeText(context, noAppMessage, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val EXTRA_SELECT_DISTANCE = "extra_select_distance"
        const val EXTRA_UNLOCK_WIDGET_ID = "extra_unlock_widget_id"
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
    }
}

private val AthleticNavEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private fun routeOrder(route: String?): Int = when (route) {
    ROUTE_HOME -> 0
    ROUTE_STATS -> 1
    ROUTE_HISTORY -> 2
    ROUTE_SETTINGS, ROUTE_PERMISSIONS -> 3
    else -> 0
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val activeRotationDegrees: Float = 0f
)

@Composable
private fun AthletimerBottomBar(
    currentRoute: String,
    animationsEnabled: Boolean,
    hapticEnabled: Boolean,
    onNavigate: (String) -> Unit
) {
    val colors = LocalAthletimerColors.current
    val view = LocalView.current
    val density = LocalDensity.current

    val tabs = listOf(
        BottomNavTab(
            route = ROUTE_HOME,
            label = stringResource(R.string.nav_home),
            selectedIcon = Icons.Filled.Timer,
            unselectedIcon = Icons.Outlined.Timer,
            testTag = "nav_home"
        ),
        BottomNavTab(
            route = ROUTE_STATS,
            label = stringResource(R.string.nav_stats),
            selectedIcon = Icons.Filled.BarChart,
            unselectedIcon = Icons.Outlined.BarChart,
            testTag = "nav_stats"
        ),
        BottomNavTab(
            route = ROUTE_HISTORY,
            label = stringResource(R.string.nav_history),
            selectedIcon = Icons.Filled.EmojiEvents,
            unselectedIcon = Icons.Outlined.EmojiEvents,
            testTag = "nav_history"
        ),
        BottomNavTab(
            route = ROUTE_SETTINGS,
            label = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "nav_settings",
            activeRotationDegrees = 36f
        )
    )

    val selectedIndex = routeOrder(currentRoute).coerceIn(0, tabs.lastIndex)
    val indicatorFraction by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = 0.72f, stiffness = 420f)
        } else {
            snap()
        },
        label = "nav_pill_fraction"
    )
    val travelStretch = if (animationsEnabled) {
        abs(indicatorFraction - selectedIndex.toFloat()).coerceIn(0f, 0.45f)
    } else {
        0f
    }

    Surface(
        color = colors.secondaryBackground,
        contentColor = colors.primaryText,
        tonalElevation = 0.dp
    ) {
        Column {
            HorizontalDivider(color = colors.divider, thickness = 1.dp)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .height(58.dp)
            ) {
                val tabWidth = maxWidth / tabs.size
                val tabWidthPx = with(density) { tabWidth.toPx() }
                val pillHorizontalInset = 4.dp

                // Gliding spring pill behind the active tab
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (indicatorFraction * tabWidthPx).roundToInt(),
                                y = 0
                            )
                        }
                        .width(tabWidth)
                        .fillMaxHeight()
                        .padding(horizontal = pillHorizontalInset, vertical = 2.dp)
                        .graphicsLayer {
                            scaleX = 1f + travelStretch * 0.30f
                            scaleY = 1f - travelStretch * 0.12f
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.accent)
                        .border(
                            border = BorderStroke(
                                1.dp,
                                colors.secondaryAccent.copy(alpha = 0.30f)
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = currentRoute == tab.route
                        val activeContentColor = if (colors.isDark) colors.background else Color.White
                        val tintColor by animateColorAsState(
                            targetValue = if (isSelected) activeContentColor else colors.secondaryText,
                            animationSpec = if (animationsEnabled) tween(200) else snap(),
                            label = "tab_tint_${tab.route}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.12f else 0.96f,
                            animationSpec = if (animationsEnabled) {
                                spring(dampingRatio = 0.6f, stiffness = 450f)
                            } else {
                                snap()
                            },
                            label = "tab_scale_${tab.route}"
                        )
                        val iconLift by animateDpAsState(
                            targetValue = if (isSelected) (-1).dp else 0.dp,
                            animationSpec = if (animationsEnabled) {
                                spring(dampingRatio = 0.65f, stiffness = 450f)
                            } else {
                                snap()
                            },
                            label = "tab_lift_${tab.route}"
                        )
                        val iconRotation by animateFloatAsState(
                            targetValue = if (isSelected) tab.activeRotationDegrees else 0f,
                            animationSpec = if (animationsEnabled) {
                                spring(dampingRatio = 0.68f, stiffness = 360f)
                            } else {
                                snap()
                            },
                            label = "tab_rot_${tab.route}"
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = pillHorizontalInset, vertical = 2.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(18.dp))
                                .semantics {
                                    selected = isSelected
                                    role = Role.Tab
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = true)
                                ) {
                                    if (!isSelected) {
                                        if (hapticEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        onNavigate(tab.route)
                                    }
                                }
                                .testTag(tab.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = tintColor,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .offset(y = iconLift)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                            rotationZ = iconRotation
                                        }
                                )
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = tintColor,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        letterSpacing = if (isSelected) 0.4.sp else 0.1.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AthletimerNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val colors = LocalAthletimerColors.current
    val activeContentColor = if (colors.isDark) colors.background else Color.White
    val tabs = listOf(
        BottomNavTab(
            route = ROUTE_HOME,
            label = stringResource(R.string.nav_home),
            selectedIcon = Icons.Filled.Timer,
            unselectedIcon = Icons.Outlined.Timer,
            testTag = "rail_home"
        ),
        BottomNavTab(
            route = ROUTE_STATS,
            label = stringResource(R.string.nav_stats),
            selectedIcon = Icons.Filled.BarChart,
            unselectedIcon = Icons.Outlined.BarChart,
            testTag = "rail_stats"
        ),
        BottomNavTab(
            route = ROUTE_HISTORY,
            label = stringResource(R.string.nav_history),
            selectedIcon = Icons.Filled.EmojiEvents,
            unselectedIcon = Icons.Outlined.EmojiEvents,
            testTag = "rail_history"
        ),
        BottomNavTab(
            route = ROUTE_SETTINGS,
            label = stringResource(R.string.nav_settings),
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "rail_settings"
        )
    )

    Row(modifier = Modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = colors.secondaryBackground,
            contentColor = colors.primaryText
        ) {
            tabs.forEach { tab ->
                val isSelected = currentRoute == tab.route
                NavigationRailItem(
                    selected = isSelected,
                    onClick = { onNavigate(tab.route) },
                    icon = {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = activeContentColor,
                        selectedTextColor = colors.primaryText,
                        indicatorColor = colors.accent,
                        unselectedIconColor = colors.secondaryText,
                        unselectedTextColor = colors.secondaryText
                    ),
                    modifier = Modifier.testTag(tab.testTag)
                )
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(colors.divider)
        )
    }
}
