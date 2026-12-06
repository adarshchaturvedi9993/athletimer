package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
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
import androidx.core.content.ContextCompat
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ads.AthletimerBannerAd
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.domain.model.StopwatchStatus
import com.example.domain.model.ThemeMode
import com.example.ui.AthletimerViewModel
import com.example.ui.HapticPattern
import com.example.ui.UiFeedbackEvent
import com.example.ui.screens.CoolDownStretchScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LongRunFullScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WarmUpStretchScreen
import com.example.ui.theme.AthletimerTheme
import com.example.ui.theme.BurgundyBg
import com.example.ui.theme.CreamBg
import com.example.ui.theme.LocalAthletimerColors
import com.example.util.TimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

const val ROUTE_HOME = "home"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"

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
            val isFocusModeActive = adsUiState.isFocusModeActive
            val proInsightsUnlocked = adsUiState.proInsightsUnlocked
            val hasPromptedInitialPermissions by viewModel.hasPromptedInitialPermissions.collectAsStateWithLifecycle()

            var showSplash by rememberSaveable { mutableStateOf(true) }
            splashVisible = showSplash
            var showWarmUpGuide by rememberSaveable { mutableStateOf(false) }
            var showCoolDownGuide by rememberSaveable { mutableStateOf(false) }
            warmUpVisible = showWarmUpGuide || showCoolDownGuide
            var warmUpCompletedForSelection by rememberSaveable { mutableStateOf(false) }
            var openHistoryOnMain by rememberSaveable { mutableStateOf(false) }
            var lastNonLongDistance by rememberSaveable { mutableStateOf(SprintDistance.D100M) }
            var previousSelectedDistance by remember { mutableStateOf(stopwatchState.selectedDistance) }

            LaunchedEffect(stopwatchState.selectedDistance, settings.warmUpGuideEnabled, showSplash) {
                val dist = stopwatchState.selectedDistance
                if (dist != SprintDistance.LONG_RUN) {
                    lastNonLongDistance = dist
                    warmUpCompletedForSelection = false
                    showWarmUpGuide = false
                    showCoolDownGuide = false
                } else if (!showSplash &&
                    previousSelectedDistance != SprintDistance.LONG_RUN &&
                    settings.warmUpGuideEnabled &&
                    !warmUpCompletedForSelection &&
                    stopwatchState.status == StopwatchStatus.READY
                ) {
                    showWarmUpGuide = true
                }
                previousSelectedDistance = dist
            }

            val requiredRuntimePermissions = remember {
                buildList {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
            val initialPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.onLocationPermissionResult()
            }

            LaunchedEffect(showSplash, hasPromptedInitialPermissions) {
                if (!showSplash && hasPromptedInitialPermissions == false) {
                    viewModel.markInitialPermissionsPrompted()
                    val missingPermissions = requiredRuntimePermissions.filter { perm ->
                        ContextCompat.checkSelfPermission(this@MainActivity, perm) !=
                            PackageManager.PERMISSION_GRANTED
                    }
                    if (missingPermissions.isNotEmpty()) {
                        initialPermissionLauncher.launch(missingPermissions.toTypedArray())
                    }
                }
            }

            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            CreamBg.toArgb()
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(BurgundyBg.toArgb())
                    } else {
                        SystemBarStyle.light(
                            CreamBg.toArgb(),
                            CreamBg.toArgb()
                        )
                    }
                )
            }

            val hasActiveModal = stopwatchState.pendingStopConfirmation ||
                stopwatchState.pendingDiscardConfirmation ||
                stopwatchState.interruptedSession != null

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
            val csvNoAppMsg = stringResource(R.string.csv_export_no_app)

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
                    adManager.showRewardedOnRunCompleted(
                        activity = this@MainActivity,
                        runElapsedMs = completedElapsedMs
                    ) {
                        if (wasLongRun && settings.coolDownGuideEnabled) {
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
                                if (hasPromptedInitialPermissions == true) {
                                    adManager.markColdStartSplashFinished(this@MainActivity)
                                } else {
                                    adManager.enableForegroundAppOpenOnly()
                                }
                            }
                        )
                    } else if (stopwatchState.selectedDistance == SprintDistance.LONG_RUN && showWarmUpGuide) {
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
                    } else if (stopwatchState.selectedDistance == SprintDistance.LONG_RUN && showCoolDownGuide) {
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
                    } else if (stopwatchState.selectedDistance == SprintDistance.LONG_RUN && currentRoute == ROUTE_HOME) {
                        LongRunFullScreen(
                            uiState = stopwatchState,
                            gpsTelemetry = gpsTelemetry,
                            settings = settings,
                            longestRunSession = longestRunSession,
                            onExitLongRun = { lockedMsg ->
                                viewModel.selectDistance(lastNonLongDistance, lockedMsg)
                            },
                            onOpenWarmUp = { showWarmUpGuide = true },
                            onOpenCoolDown = { showCoolDownGuide = true },
                            onOpenHistory = {
                                if (stopwatchState.status == StopwatchStatus.COMPLETED ||
                                    stopwatchState.status == StopwatchStatus.READY
                                ) {
                                    openHistoryOnMain = true
                                    viewModel.selectDistance(lastNonLongDistance, "")
                                }
                            },
                            onLocationPermissionResult = viewModel::onLocationPermissionResult,
                            onStartOrResume = viewModel::onStartOrResumeClicked,
                            onPause = viewModel::onPauseClicked,
                            onStop = viewModel::onStopClicked,
                            onNewRun = viewModel::onNewRunClicked,
                            onConfirmStop = viewModel::confirmStopSession,
                            onDismissStopConfirmation = viewModel::dismissStopConfirmation,
                            onConfirmDiscard = viewModel::confirmDiscardSession,
                            onDismissDiscard = viewModel::dismissDiscardDialog,
                            onSaveInterrupted = viewModel::saveInterruptedSession,
                            onResumeInterrupted = viewModel::resumeInterruptedSession,
                            onDiscardInterrupted = viewModel::discardInterruptedSession
                        )
                    } else {
                        val navController = rememberNavController()
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val activeRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
                        currentRoute = activeRoute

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

                        val colors = LocalAthletimerColors.current

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRailLayout = maxWidth >= 720.dp
                            val navigateToTab: (String) -> Unit = { route ->
                                if (route != activeRoute) {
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
                                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                                contentWindowInsets = WindowInsets.safeDrawing,
                                bottomBar = {
                                    Column {
                                        AthletimerBannerAd(
                                            isFocusModeActive = isFocusModeActive,
                                            isTimerRunning = stopwatchState.status == StopwatchStatus.RUNNING,
                                            isNetworkConnected = adsUiState.isNetworkConnected,
                                            isDialogOpen = hasActiveModal
                                        )
                                        if (!useRailLayout) {
                                            AthletimerBottomBar(
                                                currentRoute = activeRoute,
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
                                            currentRoute = activeRoute,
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
                                        best100m = best100m,
                                        best200m = best200m,
                                        best400m = best400m,
                                        longestRunSession = longestRunSession,
                                        onSelectDistance = { dist, msg ->
                                            viewModel.selectDistance(dist, msg)
                                            if (dist == SprintDistance.LONG_RUN &&
                                                settings.warmUpGuideEnabled &&
                                                stopwatchState.status == StopwatchStatus.READY
                                            ) {
                                                warmUpCompletedForSelection = false
                                                showWarmUpGuide = true
                                            }
                                        },
                                        onSelectCustomRun = { meters, useGps, msg ->
                                            viewModel.selectCustomRun(meters, useGps, msg)
                                        },
                                        onLocationPermissionResult = viewModel::onLocationPermissionResult,
                                        onStartOrResume = viewModel::onStartOrResumeClicked,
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
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }

                                composable(ROUTE_HISTORY) {
                                    HistoryScreen(
                                        sessions = filteredSessions,
                                        allSessionsCount = totalSessionCount,
                                        activeFilter = historyFilter,
                                        settings = settings,
                                        best100m = best100m,
                                        best200m = best200m,
                                        best400m = best400m,
                                        longestRunSession = longestRunSession,
                                        totalLongRunMeters = totalLongRunMeters,
                                        isFocusModeActive = isFocusModeActive,
                                        proInsightsUnlocked = proInsightsUnlocked,
                                        historyUiState = historyUiState,
                                        rewardedAdStatus = adsUiState.rewardedStatus,
                                        isNetworkConnected = adsUiState.isNetworkConnected,
                                        onUnlockProInsights = {
                                            adManager.showRewardedAd(
                                                activity = this@MainActivity,
                                                onRewardEarned = {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(exportGrantedMsg)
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
                                        onExportCsv = {
                                            shareTrainingCsv(
                                                context = this@MainActivity,
                                                sessions = allSessions,
                                                showCentiseconds = settings.showCentiseconds,
                                                noAppMessage = csvNoAppMsg
                                            )
                                        },
                                        onSelectFilter = viewModel::setHistoryFilter,
                                        onUpdateNotes = viewModel::updateSessionNotes,
                                        onDeleteSession = viewModel::deleteSession,
                                        onStartRunning = {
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
                                        proInsightsUnlocked = proInsightsUnlocked,
                                        adsUiState = adsUiState,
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
                                            if (proInsightsUnlocked) {
                                                shareTrainingCsv(
                                                    context = this@MainActivity,
                                                    sessions = allSessions,
                                                    showCentiseconds = settings.showCentiseconds,
                                                    noAppMessage = csvNoAppMsg
                                                )
                                            } else {
                                                adManager.showRewardedAd(
                                                    activity = this@MainActivity,
                                                    onRewardEarned = {
                                                        coroutineScope.launch {
                                                            snackbarHostState.showSnackbar(exportGrantedMsg)
                                                        }
                                                        if (allSessions.isNotEmpty()) {
                                                            shareTrainingCsv(
                                                                context = this@MainActivity,
                                                                sessions = allSessions,
                                                                showCentiseconds = settings.showCentiseconds,
                                                                noAppMessage = csvNoAppMsg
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
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onLocationPermissionResult()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetLaunchIntent(intent)
    }

    private fun handleWidgetLaunchIntent(launchIntent: Intent?) {
        val code = launchIntent?.getStringExtra(EXTRA_SELECT_DISTANCE) ?: return
        val distance = SprintDistance.fromCode(code)
        val app = application as? AthletimerApp ?: return
        app.stopwatchCoordinator.selectDistance(distance)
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
        val hapticConst = when (pattern) {
            HapticPattern.TAP, HapticPattern.COUNTDOWN_TICK -> HapticFeedbackConstants.CLOCK_TICK
            HapticPattern.PAUSE_SINGLE -> HapticFeedbackConstants.CONTEXT_CLICK
            HapticPattern.START_DOUBLE,
            HapticPattern.SWITCH_TRIPLE,
            HapticPattern.FINISH_CELEBRATE -> HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(hapticConst)

        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = when (pattern) {
                        HapticPattern.TAP -> VibrationEffect.createOneShot(14L, 85)
                        HapticPattern.COUNTDOWN_TICK -> VibrationEffect.createOneShot(22L, 130)
                        HapticPattern.PAUSE_SINGLE -> VibrationEffect.createOneShot(32L, 145)
                        HapticPattern.START_DOUBLE -> VibrationEffect.createWaveform(
                            longArrayOf(0L, 28L, 55L, 42L),
                            intArrayOf(0, 175, 0, 240),
                            -1
                        )
                        HapticPattern.SWITCH_TRIPLE -> VibrationEffect.createWaveform(
                            longArrayOf(0L, 34L, 60L, 34L, 60L, 52L),
                            intArrayOf(0, 180, 0, 180, 0, 245),
                            -1
                        )
                        HapticPattern.FINISH_CELEBRATE -> VibrationEffect.createWaveform(
                            longArrayOf(0L, 42L, 65L, 42L, 65L, 88L),
                            intArrayOf(0, 190, 0, 190, 0, 255),
                            -1
                        )
                    }
                    vibrator.vibrate(effect)
                } else {
                    val timings = when (pattern) {
                        HapticPattern.TAP -> longArrayOf(0L, 14L)
                        HapticPattern.COUNTDOWN_TICK -> longArrayOf(0L, 22L)
                        HapticPattern.PAUSE_SINGLE -> longArrayOf(0L, 32L)
                        HapticPattern.START_DOUBLE -> longArrayOf(0L, 28L, 55L, 42L)
                        HapticPattern.SWITCH_TRIPLE -> longArrayOf(0L, 34L, 60L, 34L, 60L, 52L)
                        HapticPattern.FINISH_CELEBRATE -> longArrayOf(0L, 42L, 65L, 42L, 65L, 88L)
                    }
                    vibrator.vibrate(timings, -1)
                }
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
        val csv = buildString {
            appendLine("id,date,time,distance,elapsed_ms,formatted_time,distance_meters,avg_pace_sec_per_km,top_speed_kmh,elevation_gain_m,calories_kcal,cadence_spm,notes")
            sessions.forEach { s ->
                val date = TimeFormatter.formatDateUpper(s.sessionTimestamp)
                val time = TimeFormatter.formatTimeOfDay(s.sessionTimestamp)
                val formatted = TimeFormatter.formatStopwatch(s.elapsedTimeMs, showCentiseconds)
                val cleanNotes = (s.notes ?: "").replace("\"", "\"\"").replace("\n", " ")
                appendLine("${s.id},\"$date\",\"$time\",${s.distance.code},${s.elapsedTimeMs},\"$formatted\",${s.distanceMeters},${s.avgPaceSecPerKm},${s.topSpeedKmh},${s.elevationGainMeters},${s.caloriesKcal},${s.cadenceSpm},\"$cleanNotes\"")
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Athletimer Training Log (CSV)")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Export Athletimer Log"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, noAppMessage, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val EXTRA_SELECT_DISTANCE = "extra_select_distance"
    }
}

private val AthleticNavEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private fun routeOrder(route: String?): Int = when (route) {
    ROUTE_HOME -> 0
    ROUTE_HISTORY -> 1
    ROUTE_SETTINGS -> 2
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
