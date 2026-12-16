package com.luckydev.deltarun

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
import com.luckydev.deltarun.di.AppContainer
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.location.BackgroundPowerHelper
import com.luckydev.deltarun.ui.DeltaRunAppRoot
import com.luckydev.deltarun.ui.DeltaRunViewModel
import com.luckydev.deltarun.ui.SettingsViewModel
import com.luckydev.deltarun.ui.navigation.ROUTE_HISTORY
import com.luckydev.deltarun.ui.navigation.ROUTE_HOME
import com.luckydev.deltarun.ui.navigation.ROUTE_SETTINGS
import com.luckydev.deltarun.ui.navigation.ROUTE_STATS
import com.luckydev.deltarun.widget.DeltaRunWidgetCatalog
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as DeltaRunApp).container

    private val viewModel: DeltaRunViewModel by viewModels {
        appContainer.deltaRunViewModelFactory()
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
            DeltaRunAppRoot(
                activity = this,
                viewModel = viewModel,
                settingsViewModel = settingsViewModel,
                adManager = appContainer.adManager,
                bannerAdHolder = appContainer.bannerAdHolder,
                featureFlagsProvider = appContainer.featureFlagsProvider,
                distributionChannel = appContainer.distributionChannel,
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

    override fun onDestroy() {
        if (isFinishing) {
            appContainer.bannerAdHolder.destroy()
        }
        super.onDestroy()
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
            if (DeltaRunWidgetCatalog.findById(unlockId) != null && appContainer.featureFlagsProvider.isWidgetEnabled(unlockId)) {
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
    private var interceptedVolumeUpKey: Boolean = false
    private var interceptedVolumeDownKey: Boolean = false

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
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                interceptedVolumeUpKey = true
                if (event.repeatCount == 0) viewModel.onVolumeUpPressed(readiness)
            } else {
                interceptedVolumeDownKey = true
                if (event.repeatCount == 0) viewModel.onVolumeDownPressed()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP && interceptedVolumeUpKey) {
            interceptedVolumeUpKey = false
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && interceptedVolumeDownKey) {
            interceptedVolumeDownKey = false
            return true
        }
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
