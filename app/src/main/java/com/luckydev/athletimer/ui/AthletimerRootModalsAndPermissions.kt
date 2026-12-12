package com.luckydev.athletimer.ui

import android.Manifest
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdManager
import com.luckydev.athletimer.ads.AdsUiState
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.health.HealthConnectAvailability
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.location.BackgroundPowerHelper
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.share.SocialShareDispatcher
import com.luckydev.athletimer.ui.components.BackgroundRunPermissionsDialog
import com.luckydev.athletimer.ui.components.LocationDisclosureMode
import com.luckydev.athletimer.ui.components.LocationPermissionDisclosureDialog
import com.luckydev.athletimer.ui.components.WidgetUnlockDialog
import com.luckydev.athletimer.util.AthletimerLog
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import com.luckydev.athletimer.widget.AthletimerWidgetSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal data class RootPermissionActions(
    val onGrantFineLocation: () -> Unit,
    val onGrantBackgroundLocation: () -> Unit,
    val onGrantActivityRecognition: () -> Unit,
    val onRequestHealthConnectPermissions: () -> Unit,
    val onGrantNotifications: () -> Unit,
    val onRequestUnrestrictedBattery: () -> Unit,
    val launchForegroundLocation: () -> Unit,
    val launchBackgroundLocation: () -> Unit
)

@Composable
internal fun rememberRootPermissionActions(
    activity: ComponentActivity,
    viewModel: AthletimerViewModel,
    backgroundReadiness: BackgroundReadinessState,
    healthConnectState: HealthConnectUiState,
    backgroundLocationAttempted: Boolean,
    pendingStartAfterPermission: Boolean,
    onPendingStartConsumed: () -> Unit,
    onSetPendingLocationDisclosure: (LocationDisclosureMode) -> Unit,
    onShowBackgroundPermissionsDialog: () -> Unit,
    onMarkBackgroundLocationAttempted: () -> Unit
): RootPermissionActions {
    val initialPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onLocationPermissionResult()
        viewModel.refreshBackgroundReadiness()
        viewModel.refreshHealthConnectStatus()
        val currentReadiness = BackgroundPowerHelper.readState(activity)
        if (pendingStartAfterPermission) {
            onPendingStartConsumed()
            if (currentReadiness.hasFineLocation) {
                if (viewModel.stopwatchState.value.status == StopwatchStatus.READY) {
                    viewModel.onStartOrResumeClicked()
                }
            } else {
                onShowBackgroundPermissionsDialog()
            }
        } else {
            val currentHc = viewModel.healthConnectState.value
            val currentHcSatisfied = currentHc.availability != HealthConnectAvailability.AVAILABLE || currentHc.hasCorePermissions
            if (!currentReadiness.isFullyUnrestricted || !currentHcSatisfied) {
                onShowBackgroundPermissionsDialog()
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

    return RootPermissionActions(
        onGrantFineLocation = {
            onSetPendingLocationDisclosure(LocationDisclosureMode.FOREGROUND)
        },
        onGrantBackgroundLocation = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (!backgroundReadiness.hasFineLocation) {
                    onSetPendingLocationDisclosure(LocationDisclosureMode.FOREGROUND)
                } else if (!backgroundLocationAttempted) {
                    onSetPendingLocationDisclosure(LocationDisclosureMode.BACKGROUND)
                } else {
                    BackgroundPowerHelper.openAppSettings(activity)
                }
            }
        },
        onGrantActivityRecognition = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        },
        onRequestHealthConnectPermissions = {
            when (healthConnectState.availability) {
                HealthConnectAvailability.AVAILABLE -> {
                    try {
                        healthConnectPermissionLauncher.launch(HealthConnectManager.ALL_PERMISSIONS)
                    } catch (t: Throwable) {
                        AthletimerLog.w("AthletimerAppRoot", "Failed launching Health Connect permission request; opening settings", t)
                        viewModel.openHealthConnectSettings(activity)
                    }
                }
                HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> {
                    viewModel.openHealthConnectSettings(activity)
                }
                HealthConnectAvailability.NOT_SUPPORTED -> Unit
            }
        },
        onGrantNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onRequestUnrestrictedBattery = {
            BackgroundPowerHelper.requestBatteryOptimizationExemption(activity)
        },
        launchForegroundLocation = {
            initialPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        },
        launchBackgroundLocation = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                onMarkBackgroundLocationAttempted()
                backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }
        }
    )
}

@Composable
internal fun BoxScope.AthletimerRootOverlays(
    unlockWidgetPromptId: String?,
    unlockedProWidgets: Set<String>,
    showBackgroundPermissionsDialog: Boolean,
    pendingLocationDisclosure: LocationDisclosureMode?,
    backgroundReadiness: BackgroundReadinessState,
    healthConnectState: HealthConnectUiState,
    permissionActions: RootPermissionActions,
    snackbarHostState: SnackbarHostState,
    onClearPendingUnlockWidget: () -> Unit,
    onWatchAdToUnlockWidget: (AthletimerWidgetSpec) -> Unit,
    onDismissBackgroundPermissionsDialog: () -> Unit,
    onContinueLocationDisclosure: (LocationDisclosureMode) -> Unit,
    onDismissLocationDisclosure: () -> Unit
) {
    val unlockSpec = unlockWidgetPromptId?.let { AthletimerWidgetCatalog.findById(it) }
    if (unlockSpec != null) {
        LaunchedEffect(unlockSpec.id, unlockedProWidgets) {
            if (unlockedProWidgets.contains(unlockSpec.id)) {
                onClearPendingUnlockWidget()
            }
        }
        if (!unlockedProWidgets.contains(unlockSpec.id)) {
            WidgetUnlockDialog(
                widgetSpec = unlockSpec,
                onConfirmUnlock = {
                    onClearPendingUnlockWidget()
                    onWatchAdToUnlockWidget(unlockSpec)
                },
                onDismiss = onClearPendingUnlockWidget
            )
        }
    }

    if (showBackgroundPermissionsDialog) {
        BackgroundRunPermissionsDialog(
            readiness = backgroundReadiness,
            healthConnectState = healthConnectState,
            onGrantFineLocation = permissionActions.onGrantFineLocation,
            onGrantBackgroundLocation = permissionActions.onGrantBackgroundLocation,
            onGrantActivityRecognition = permissionActions.onGrantActivityRecognition,
            onRequestHealthConnectPermissions = permissionActions.onRequestHealthConnectPermissions,
            onGrantNotifications = permissionActions.onGrantNotifications,
            onRequestUnrestrictedBattery = permissionActions.onRequestUnrestrictedBattery,
            onDismiss = onDismissBackgroundPermissionsDialog
        )
    }

    pendingLocationDisclosure?.let { disclosureMode ->
        LocationPermissionDisclosureDialog(
            mode = disclosureMode,
            onContinue = { onContinueLocationDisclosure(disclosureMode) },
            onDismiss = onDismissLocationDisclosure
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

internal data class RootAdAndShareCallbacks(
    val onUnlockShareWithRewardedAd: ((() -> Unit) -> Unit),
    val onWatchAdToUnlockWidget: (AthletimerWidgetSpec) -> Unit,
    val onExportCsv: () -> Unit
)

@Composable
internal fun rememberRootAdAndShareCallbacks(
    activity: ComponentActivity,
    viewModel: AthletimerViewModel,
    adManager: AdManager,
    adsUiState: AdsUiState,
    shareAndExportUnlocked: Boolean,
    allSessions: List<StopwatchSession>,
    settings: AppSettings,
    snackbarHostState: SnackbarHostState,
    coroutineScope: CoroutineScope
): RootAdAndShareCallbacks {
    val adLoadingMsg = stringResource(R.string.ad_loading_try_again)
    val adOfflineMsg = stringResource(R.string.ads_offline_notice)
    val shareGrantedMsg = stringResource(R.string.share_reward_granted)
    val csvNoAppMsg = stringResource(R.string.csv_export_no_app)

    val onUnlockShareWithRewardedAd: ((() -> Unit) -> Unit) = { onUnlocked ->
        adManager.showRewardedAd(
            activity = activity,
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
        val widgetName = activity.getString(spec.titleRes)
        adManager.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModel.unlockProWidget(spec.id, activity)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        activity.getString(R.string.widget_unlocked_toast, widgetName)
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

    val onExportCsv: () -> Unit = {
        if (shareAndExportUnlocked) {
            SocialShareDispatcher.shareTrainingCsv(
                context = activity,
                sessions = allSessions,
                showCentiseconds = settings.showCentiseconds,
                noAppMessage = csvNoAppMsg
            )
        } else {
            onUnlockShareWithRewardedAd {
                SocialShareDispatcher.shareTrainingCsv(
                    context = activity,
                    sessions = allSessions,
                    showCentiseconds = settings.showCentiseconds,
                    noAppMessage = csvNoAppMsg
                )
            }
        }
    }

    return RootAdAndShareCallbacks(
        onUnlockShareWithRewardedAd = onUnlockShareWithRewardedAd,
        onWatchAdToUnlockWidget = onWatchAdToUnlockWidget,
        onExportCsv = onExportCsv
    )
}

@Composable
internal fun AthletimerFeedbackEffects(
    activity: ComponentActivity,
    viewModel: AthletimerViewModel,
    settingsViewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState
) {
    val view = LocalView.current
    LaunchedEffect(Unit) {
        viewModel.feedbackEvents.collect { event ->
            when (event) {
                is UiFeedbackEvent.Haptic -> triggerHaptic(activity, view, event.pattern)
                is UiFeedbackEvent.ShowMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        settingsViewModel.feedbackEvents.collect { event ->
            when (event) {
                is UiFeedbackEvent.Haptic -> triggerHaptic(activity, view, event.pattern)
                is UiFeedbackEvent.ShowMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }
}
