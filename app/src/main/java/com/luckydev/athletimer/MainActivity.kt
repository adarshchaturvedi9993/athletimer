package com.luckydev.athletimer

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.luckydev.athletimer.di.AppContainer
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.location.BackgroundPowerHelper
import com.luckydev.athletimer.ui.AthletimerAppRoot
import com.luckydev.athletimer.ui.AthletimerViewModel
import com.luckydev.athletimer.ui.SettingsViewModel
import com.luckydev.athletimer.ui.navigation.ROUTE_HISTORY
import com.luckydev.athletimer.ui.navigation.ROUTE_HOME
import com.luckydev.athletimer.ui.navigation.ROUTE_SETTINGS
import com.luckydev.athletimer.ui.navigation.ROUTE_STATS
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as AthletimerApp).container

    private val viewModel: AthletimerViewModel by viewModels {
        appContainer.athletimerViewModelFactory()
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        appContainer.settingsViewModelFactory()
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
            AthletimerAppRoot(
                activity = this,
                viewModel = viewModel,
                settingsViewModel = settingsViewModel,
                adManager = appContainer.adManager,
                featureFlagsProvider = appContainer.featureFlagsProvider,
                pendingUnlockWidgetId = pendingUnlockWidgetId,
                pendingOpenRoute = pendingOpenRoute,
                onClearPendingUnlockWidget = { pendingUnlockWidgetId.value = null },
                onClearPendingOpenRoute = { pendingOpenRoute.value = null },
                onSplashVisibilityChanged = { splashVisible = it },
                onWarmUpVisibilityChanged = { warmUpVisible = it },
                onRouteChanged = { currentRoute = it }
            )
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
            appContainer.stopwatchCoordinator.selectDistance(distance)
        }
        launchIntent?.getStringExtra(EXTRA_UNLOCK_WIDGET_ID)?.let { unlockId ->
            if (AthletimerWidgetCatalog.findById(unlockId) != null && appContainer.featureFlagsProvider.isWidgetEnabled(unlockId)) {
                pendingUnlockWidgetId.value = unlockId
            }
        }
        launchIntent?.getStringExtra(EXTRA_OPEN_ROUTE)?.let { route ->
            if (route == ROUTE_HOME || route == ROUTE_STATS || route == ROUTE_HISTORY || route == ROUTE_SETTINGS) {
                pendingOpenRoute.value = route
            }
        }
    }

    private val audioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val isHomeActive = currentRoute == ROUTE_HOME
        val isMusicPlaying = audioManager?.isMusicActive == true
        val readiness = BackgroundPowerHelper.readState(this)
        if ((keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            !warmUpVisible &&
            viewModel.canInterceptVolumeKeys(
                isOnHomeScreen = isHomeActive,
                isSplashVisible = splashVisible,
                isMusicPlaying = isMusicPlaying,
                readiness = readiness
            )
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
        val isMusicPlaying = audioManager?.isMusicActive == true
        val readiness = BackgroundPowerHelper.readState(this)
        if ((keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            !warmUpVisible &&
            viewModel.canInterceptVolumeKeys(
                isOnHomeScreen = isHomeActive,
                isSplashVisible = splashVisible,
                isMusicPlaying = isMusicPlaying,
                readiness = readiness
            )
        ) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    companion object {
        const val EXTRA_SELECT_DISTANCE = "extra_select_distance"
        const val EXTRA_UNLOCK_WIDGET_ID = "extra_unlock_widget_id"
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
    }
}
