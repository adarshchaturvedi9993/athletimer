package com.example

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.StopwatchStatus
import com.example.domain.model.ThemeMode
import com.example.ui.AthletimerViewModel
import com.example.ui.UiFeedbackEvent
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AthletimerTheme
import com.example.ui.theme.LocalAthletimerColors

const val ROUTE_HOME = "home"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {

    private val viewModel: AthletimerViewModel by viewModels {
        val app = application as AthletimerApp
        AthletimerViewModel.Factory(
            engine = app.stopwatchEngine,
            historyRepository = app.historyRepository,
            preferencesRepository = app.preferencesRepository,
            tickSoundPlayer = app.tickSoundPlayer
        )
    }

    private var currentRoute: String = ROUTE_HOME
    private var splashVisible: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val isAppReady by viewModel.isAppReady.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()
            val best100m by viewModel.personalBest100m.collectAsStateWithLifecycle()
            val best200m by viewModel.personalBest200m.collectAsStateWithLifecycle()
            val best400m by viewModel.personalBest400m.collectAsStateWithLifecycle()
            val filteredSessions by viewModel.filteredSessions.collectAsStateWithLifecycle()
            val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
            val totalSessionCount by viewModel.totalSessionCount.collectAsStateWithLifecycle()

            var showSplash by rememberSaveable { mutableStateOf(true) }
            splashVisible = showSplash

            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            // Keep screen awake during active timing when enabled
            val shouldKeepAwake = settings.keepScreenAwake &&
                (stopwatchState.status == StopwatchStatus.RUNNING ||
                    stopwatchState.status == StopwatchStatus.PAUSED)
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

            LaunchedEffect(Unit) {
                viewModel.feedbackEvents.collect { event ->
                    when (event) {
                        UiFeedbackEvent.HapticTap -> {
                            triggerHaptic(this@MainActivity, view, strong = false)
                        }
                        UiFeedbackEvent.HapticStrong -> {
                            triggerHaptic(this@MainActivity, view, strong = true)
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
                            }
                        )
                    } else {
                        val navController = rememberNavController()
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val activeRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
                        currentRoute = activeRoute

                        val colors = LocalAthletimerColors.current

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = colors.background,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                AthletimerBottomBar(
                                    currentRoute = activeRoute,
                                    onNavigate = { route ->
                                        if (route != activeRoute) {
                                            navController.navigate(route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                )
                            }
                        ) { innerPadding ->
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_HOME,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                enterTransition = { fadeIn(tween(180)) },
                                exitTransition = { fadeOut(tween(150)) }
                            ) {
                                composable(ROUTE_HOME) {
                                    HomeScreen(
                                        uiState = stopwatchState,
                                        settings = settings,
                                        best100m = best100m,
                                        best200m = best200m,
                                        best400m = best400m,
                                        onSelectDistance = viewModel::selectDistance,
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
                                        onSetThemeMode = viewModel::setThemeMode,
                                        onSetTickSoundEnabled = viewModel::setTickSoundEnabled,
                                        onSetTickVolume = viewModel::setTickVolume,
                                        onSetDefaultDistance = viewModel::setDefaultDistance,
                                        onSetVolumeControlsEnabled = viewModel::setVolumeControlsEnabled,
                                        onSetStopConfirmation = viewModel::setStopConfirmation,
                                        onSetKeepScreenAwake = viewModel::setKeepScreenAwake,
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

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val isHomeActive = currentRoute == ROUTE_HOME
        if ((keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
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
            viewModel.canInterceptVolumeKeys(isOnHomeScreen = isHomeActive, isSplashVisible = splashVisible)
        ) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    @Suppress("DEPRECATION")
    private fun triggerHaptic(context: Context, view: View, strong: Boolean) {
        val hapticConst = if (strong) {
            HapticFeedbackConstants.LONG_PRESS
        } else {
            HapticFeedbackConstants.CLOCK_TICK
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
                val durationMs = if (strong) 35L else 16L
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val amplitude = if (strong) 180 else 90
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                } else {
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Throwable) {
            // Ignore on devices/emulators without vibrator hardware
        }
    }
}

@Composable
private fun AthletimerBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val colors = LocalAthletimerColors.current
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = if (colors.isDark) colors.background else Color.White,
        selectedTextColor = colors.primaryText,
        indicatorColor = colors.accent,
        unselectedIconColor = colors.secondaryText,
        unselectedTextColor = colors.secondaryText
    )

    NavigationBar(
        containerColor = colors.secondaryBackground,
        contentColor = colors.primaryText,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            selected = currentRoute == ROUTE_HOME,
            onClick = { onNavigate(ROUTE_HOME) },
            icon = {
                Icon(
                    imageVector = if (currentRoute == ROUTE_HOME) Icons.Filled.Timer else Icons.Outlined.Timer,
                    contentDescription = stringResource(R.string.nav_home)
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.nav_home),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (currentRoute == ROUTE_HOME) FontWeight.Bold else FontWeight.Medium
                    )
                )
            },
            colors = itemColors,
            modifier = Modifier.testTag("nav_home")
        )

        NavigationBarItem(
            selected = currentRoute == ROUTE_HISTORY,
            onClick = { onNavigate(ROUTE_HISTORY) },
            icon = {
                Icon(
                    imageVector = if (currentRoute == ROUTE_HISTORY) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents,
                    contentDescription = stringResource(R.string.nav_history)
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.nav_history),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (currentRoute == ROUTE_HISTORY) FontWeight.Bold else FontWeight.Medium
                    )
                )
            },
            colors = itemColors,
            modifier = Modifier.testTag("nav_history")
        )

        NavigationBarItem(
            selected = currentRoute == ROUTE_SETTINGS,
            onClick = { onNavigate(ROUTE_SETTINGS) },
            icon = {
                Icon(
                    imageVector = if (currentRoute == ROUTE_SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.nav_settings)
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (currentRoute == ROUTE_SETTINGS) FontWeight.Bold else FontWeight.Medium
                    )
                )
            },
            colors = itemColors,
            modifier = Modifier.testTag("nav_settings")
        )
    }
}
