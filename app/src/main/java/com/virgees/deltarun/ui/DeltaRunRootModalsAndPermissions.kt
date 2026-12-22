package com.virgees.deltarun.ui

import android.Manifest
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdManager
import com.virgees.deltarun.ads.AdsUiState
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.health.HealthConnectAvailability
import com.virgees.deltarun.health.HealthConnectManager
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.location.BackgroundPowerHelper
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.location.isMandatoryRunSetupComplete
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.share.SocialShareDispatcher
import com.virgees.deltarun.ui.components.BackgroundRunPermissionsDialog
import com.virgees.deltarun.ui.components.LocationDisclosureMode
import com.virgees.deltarun.ui.components.LocationPermissionDisclosureDialog
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberBgDark
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceIconBadge
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton
import com.virgees.deltarun.ui.components.WidgetUnlockDialog
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.DeltaRunLog
import com.virgees.deltarun.widget.DeltaRunWidgetCatalog
import com.virgees.deltarun.widget.DeltaRunWidgetSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal data class RootPermissionActions(
    val onGrantFineLocation: () -> Unit,
    val onGrantBackgroundLocation: () -> Unit,
    val onGrantActivityRecognition: () -> Unit,
    val onRequestHealthConnectPermissions: () -> Unit,
    val onSyncAllHealthConnect: () -> Unit,
    val onSyncSingleHealthConnect: (StopwatchSession) -> Unit,
    val onGrantNotifications: () -> Unit,
    val onRequestUnrestrictedBattery: () -> Unit,
    val launchForegroundLocation: () -> Unit,
    val launchBackgroundLocation: () -> Unit
)

@Composable
internal fun rememberRootPermissionActions(
    activity: ComponentActivity,
    viewModel: DeltaRunViewModel,
    adManager: AdManager,
    backgroundReadiness: BackgroundReadinessState,
    healthConnectState: HealthConnectUiState,
    backgroundLocationAttempted: Boolean,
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
        if (!isMandatoryRunSetupComplete(currentReadiness, viewModel.healthConnectState.value)) {
            onShowBackgroundPermissionsDialog()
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
    val hcUnsupportedMsg = stringResource(R.string.hc_status_unsupported)
    var pendingSyncAfterHcPermission by remember { mutableStateOf(false) }
    var pendingSingleSessionAfterHc by remember { mutableStateOf<StopwatchSession?>(null) }

    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.refreshHealthConnectStatus()
        viewModel.refreshBackgroundReadiness()
        if (pendingSyncAfterHcPermission) {
            val targetSession = pendingSingleSessionAfterHc
            pendingSyncAfterHcPermission = false
            pendingSingleSessionAfterHc = null
            if (targetSession != null) {
                viewModel.syncSingleSessionToHealthConnect(targetSession)
            } else {
                viewModel.syncAllHistoryToHealthConnect()
            }
        }
    }

    val launchHcPermissions: () -> Unit = {
        when (healthConnectState.availability) {
            HealthConnectAvailability.AVAILABLE -> {
                try {
                    adManager.suppressNextAppOpen()
                    healthConnectPermissionLauncher.launch(HealthConnectManager.ALL_PERMISSIONS)
                } catch (t: Throwable) {
                    DeltaRunLog.w("DeltaRunAppRoot", "Failed launching Health Connect permission request; opening settings", t)
                    pendingSyncAfterHcPermission = false
                    pendingSingleSessionAfterHc = null
                    viewModel.openHealthConnectSettings(activity)
                }
            }
            HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> {
                pendingSyncAfterHcPermission = false
                pendingSingleSessionAfterHc = null
                viewModel.openHealthConnectSettings(activity)
            }
            HealthConnectAvailability.NOT_SUPPORTED -> {
                pendingSyncAfterHcPermission = false
                pendingSingleSessionAfterHc = null
                viewModel.notifyMessage(hcUnsupportedMsg)
            }
        }
    }

    val triggerSyncOrRequest: (StopwatchSession?) -> Unit = { singleSession ->
        when (healthConnectState.availability) {
            HealthConnectAvailability.AVAILABLE -> {
                if (!healthConnectState.hasCorePermissions || healthConnectState.grantedPermissionsCount == 0) {
                    pendingSyncAfterHcPermission = true
                    pendingSingleSessionAfterHc = singleSession
                    launchHcPermissions()
                } else if (singleSession != null) {
                    viewModel.syncSingleSessionToHealthConnect(singleSession)
                } else {
                    viewModel.syncAllHistoryToHealthConnect()
                }
            }
            HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> {
                viewModel.openHealthConnectSettings(activity)
            }
            HealthConnectAvailability.NOT_SUPPORTED -> {
                viewModel.notifyMessage(hcUnsupportedMsg)
            }
        }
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
        onRequestHealthConnectPermissions = launchHcPermissions,
        onSyncAllHealthConnect = { triggerSyncOrRequest(null) },
        onSyncSingleHealthConnect = { session -> triggerSyncOrRequest(session) },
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
internal fun BoxScope.DeltaRunRootOverlays(
    unlockWidgetPromptId: String?,
    unlockedProWidgets: Set<String>,
    adsUiState: AdsUiState,
    showBackgroundPermissionsDialog: Boolean,
    pendingStartAfterPermission: Boolean,
    showVolumeMusicDialog: Boolean,
    pendingLocationDisclosure: LocationDisclosureMode?,
    backgroundReadiness: BackgroundReadinessState,
    healthConnectState: HealthConnectUiState,
    permissionActions: RootPermissionActions,
    snackbarHostState: SnackbarHostState,
    onClearPendingUnlockWidget: () -> Unit,
    onWatchAdToUnlockWidget: (DeltaRunWidgetSpec) -> Unit,
    onDismissBackgroundPermissionsDialog: () -> Unit,
    onAllowVolumeDuringMusic: () -> Unit,
    onKeepMediaVolumeOnly: () -> Unit,
    onContinueLocationDisclosure: (LocationDisclosureMode) -> Unit,
    onDismissLocationDisclosure: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val unlockSpec = unlockWidgetPromptId?.let { DeltaRunWidgetCatalog.findById(it) }
    if (unlockSpec != null) {
        LaunchedEffect(unlockSpec.id, unlockedProWidgets) {
            if (unlockedProWidgets.contains(unlockSpec.id)) {
                onClearPendingUnlockWidget()
            }
        }
        if (!unlockedProWidgets.contains(unlockSpec.id)) {
            WidgetUnlockDialog(
                widgetSpec = unlockSpec,
                rewardedAdStatus = adsUiState.effectiveRewardedStatus(),
                isNetworkConnected = adsUiState.isNetworkConnected,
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
            pendingStartBlocked = pendingStartAfterPermission,
            onGrantFineLocation = permissionActions.onGrantFineLocation,
            onGrantBackgroundLocation = permissionActions.onGrantBackgroundLocation,
            onGrantActivityRecognition = permissionActions.onGrantActivityRecognition,
            onRequestHealthConnectPermissions = permissionActions.onRequestHealthConnectPermissions,
            onGrantNotifications = permissionActions.onGrantNotifications,
            onRequestUnrestrictedBattery = permissionActions.onRequestUnrestrictedBattery,
            onDismiss = onDismissBackgroundPermissionsDialog
        )
    }

    if (showVolumeMusicDialog) {
        val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
        val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
        val badgeBg = if (colors.isDark) ReferenceAmberBgDark else ReferenceAmber.copy(alpha = 0.14f)
        Dialog(
            onDismissRequest = onKeepMediaVolumeOnly,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                val amberAccent = if (colors.isDark) ReferenceAmber else colors.warning
                ReferenceModalCard(
                    borderColor = amberAccent.copy(alpha = 0.85f),
                    borderWidth = 1.dp,
                    modifier = Modifier.testTag("volume_music_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 22.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ReferenceIconBadge(
                                size = 42.dp,
                                tintBackground = badgeBg,
                                tintBorder = amberAccent
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = stringResource(R.string.volume_music_ref_title),
                                    tint = amberAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.volume_music_ref_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = titleColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.volume_music_ref_body),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = bodyColor,
                                lineHeight = 21.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ReferenceSecondaryPillButton(
                                text = stringResource(R.string.volume_music_disable_cta),
                                onClick = onKeepMediaVolumeOnly,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("volume_music_keep_btn")
                            )
                            ReferencePrimaryPillButton(
                                text = stringResource(R.string.volume_music_got_it_cta),
                                onClick = onAllowVolumeDuringMusic,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("volume_music_allow_btn")
                            )
                        }
                    }
                }
            }
        }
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

internal data class RewardUnavailableNotice(
    val id: Long,
    val message: String,
    val retryLabel: String,
    val onRetry: () -> Unit
)

internal val LocalRewardUnavailableNotice = staticCompositionLocalOf<RewardUnavailableNotice?> { null }
internal val LocalReportRunDialogOpen = staticCompositionLocalOf<(String, Boolean) -> Unit> { { _, _ -> } }

internal fun launchRewardedAdFlow(
    activity: ComponentActivity,
    adManager: AdManager,
    coroutineScope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    unavailableMessage: String,
    offlineMessage: String,
    retryLabel: String,
    onUnavailableNotice: (RewardUnavailableNotice?) -> Unit = {},
    onRewardEarned: () -> Unit
) {
    adManager.showRewardedAd(
        activity = activity,
        onRewardEarned = {
            onUnavailableNotice(null)
            snackbarHostState.currentSnackbarData?.dismiss()
            onRewardEarned()
        },
        onUnavailable = {
            val isOnline = adManager.isNetworkConnected.value
            val msg = if (isOnline) unavailableMessage else offlineMessage
            val retryAction: () -> Unit = {
                onUnavailableNotice(null)
                snackbarHostState.currentSnackbarData?.dismiss()
                adManager.loadRewardedAd(forceRetry = true)
                adManager.loadRewardedInterstitialAd(forceRetry = true)
                launchRewardedAdFlow(
                    activity = activity,
                    adManager = adManager,
                    coroutineScope = coroutineScope,
                    snackbarHostState = snackbarHostState,
                    unavailableMessage = unavailableMessage,
                    offlineMessage = offlineMessage,
                    retryLabel = retryLabel,
                    onUnavailableNotice = onUnavailableNotice,
                    onRewardEarned = onRewardEarned
                )
            }
            onUnavailableNotice(
                RewardUnavailableNotice(
                    id = System.nanoTime(),
                    message = msg,
                    retryLabel = retryLabel,
                    onRetry = retryAction
                )
            )
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = retryLabel,
                    duration = SnackbarDuration.Short
                )
                onUnavailableNotice(null)
                if (result == SnackbarResult.ActionPerformed) {
                    retryAction()
                }
            }
        }
    )
}

internal data class RootAdAndShareCallbacks(
    val onUnlockShareWithRewardedAd: ((() -> Unit) -> Unit),
    val onWatchAdToUnlockShareTemplate: (HighlightTemplateStyle, () -> Unit) -> Unit,
    val onWatchAdToUnlockWidget: (DeltaRunWidgetSpec) -> Unit,
    val onExportCsv: () -> Unit
)

@Composable
internal fun rememberRootAdAndShareCallbacks(
    activity: ComponentActivity,
    viewModel: DeltaRunViewModel,
    adManager: AdManager,
    shareAndExportUnlocked: Boolean,
    allSessions: List<StopwatchSession>,
    settings: AppSettings,
    snackbarHostState: SnackbarHostState,
    coroutineScope: CoroutineScope,
    onUnavailableNotice: (RewardUnavailableNotice?) -> Unit = {}
): RootAdAndShareCallbacks {
    val adUnavailableMsg = stringResource(R.string.ad_unavailable_retry_msg)
    val adOfflineMsg = stringResource(R.string.ads_offline_notice)
    val retryLabel = stringResource(R.string.action_retry)
    val shareGrantedMsg = stringResource(R.string.share_reward_granted)
    val csvNoAppMsg = stringResource(R.string.csv_export_no_app)

    val onUnlockShareWithRewardedAd: ((() -> Unit) -> Unit) = { onUnlocked ->
        launchRewardedAdFlow(
            activity = activity,
            adManager = adManager,
            coroutineScope = coroutineScope,
            snackbarHostState = snackbarHostState,
            unavailableMessage = adUnavailableMsg,
            offlineMessage = adOfflineMsg,
            retryLabel = retryLabel,
            onUnavailableNotice = onUnavailableNotice,
            onRewardEarned = {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(shareGrantedMsg)
                }
                onUnlocked()
            }
        )
    }

    val onWatchAdToUnlockShareTemplate: (HighlightTemplateStyle, () -> Unit) -> Unit = { style, onUnlocked ->
        launchRewardedAdFlow(
            activity = activity,
            adManager = adManager,
            coroutineScope = coroutineScope,
            snackbarHostState = snackbarHostState,
            unavailableMessage = adUnavailableMsg,
            offlineMessage = adOfflineMsg,
            retryLabel = retryLabel,
            onUnavailableNotice = onUnavailableNotice,
            onRewardEarned = {
                viewModel.unlockShareTemplate(style.id)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        activity.getString(R.string.share_template_unlocked_toast, style.displayName)
                    )
                }
                onUnlocked()
            }
        )
    }

    val onWatchAdToUnlockWidget: (DeltaRunWidgetSpec) -> Unit = { spec ->
        val widgetName = activity.getString(spec.titleRes)
        launchRewardedAdFlow(
            activity = activity,
            adManager = adManager,
            coroutineScope = coroutineScope,
            snackbarHostState = snackbarHostState,
            unavailableMessage = adUnavailableMsg,
            offlineMessage = adOfflineMsg,
            retryLabel = retryLabel,
            onUnavailableNotice = onUnavailableNotice,
            onRewardEarned = {
                viewModel.unlockProWidget(spec.id, activity)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        activity.getString(R.string.widget_unlocked_toast, widgetName)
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
        onWatchAdToUnlockShareTemplate = onWatchAdToUnlockShareTemplate,
        onWatchAdToUnlockWidget = onWatchAdToUnlockWidget,
        onExportCsv = onExportCsv
    )
}

@Composable
internal fun DeltaRunFeedbackEffects(
    activity: ComponentActivity,
    viewModel: DeltaRunViewModel,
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
