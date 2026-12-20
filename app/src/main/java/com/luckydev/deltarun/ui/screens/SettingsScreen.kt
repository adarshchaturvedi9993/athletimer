package com.luckydev.deltarun.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdsUiState
import com.luckydev.deltarun.data.transfer.DataTransferModalState
import com.luckydev.deltarun.diagnostics.FeedbackComposer
import com.luckydev.deltarun.diagnostics.LocalCrashReporter
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.ui.LocalReportRunDialogOpen
import com.luckydev.deltarun.ui.SettingsViewModel
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.components.CrashReportsDialog
import com.luckydev.deltarun.ui.components.DataTransferDialogs
import com.luckydev.deltarun.ui.components.ScrollToTopFab
import com.luckydev.deltarun.ui.components.SendFeedbackDialog
import com.luckydev.deltarun.ui.components.SettingsQuickJumpRow
import com.luckydev.deltarun.ui.components.UpdateAvailableDialog
import com.luckydev.deltarun.ui.components.UpdateStatusMessageDialog
import com.luckydev.deltarun.ui.components.WhatsNewDialog
import com.luckydev.deltarun.ui.components.localizedUpdateErrorMessage
import com.luckydev.deltarun.ui.components.scrollParallaxHeader
import com.luckydev.deltarun.ui.legal.LegalConfig
import com.luckydev.deltarun.ui.legal.LegalDocumentType
import com.luckydev.deltarun.ui.screens.settings.SettingsAboutSection
import com.luckydev.deltarun.ui.screens.settings.SettingsAdsRewardsSection
import com.luckydev.deltarun.ui.screens.settings.SettingsAppearanceSection
import com.luckydev.deltarun.ui.screens.settings.SettingsAudioVoiceSection
import com.luckydev.deltarun.ui.screens.settings.SettingsDataManagementSection
import com.luckydev.deltarun.ui.screens.settings.SettingsDisplayFeedbackSection
import com.luckydev.deltarun.ui.screens.settings.SettingsGpsMapsSection
import com.luckydev.deltarun.ui.screens.settings.SettingsHealthConnectSection
import com.luckydev.deltarun.ui.screens.settings.SettingsLegalSection
import com.luckydev.deltarun.ui.screens.settings.SettingsPermissionsSection
import com.luckydev.deltarun.ui.screens.settings.SettingsStopwatchControlsSection
import com.luckydev.deltarun.ui.screens.settings.SettingsWidgetsSection
import com.luckydev.deltarun.ui.screens.settings.openExternalLink
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.update.ApkInstallLaunchResult
import com.luckydev.deltarun.update.InAppUpdateDownloader
import com.luckydev.deltarun.update.UpdateCheckResult
import com.luckydev.deltarun.util.TimeFormatter
import com.luckydev.deltarun.widget.DeltaRunWidgetSpec
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    isFocusModeActive: Boolean,
    remainingFocusMinutes: Int,
    proInsightsUnlocked: Boolean,
    adsUiState: AdsUiState = AdsUiState(
        isFocusModeActive = isFocusModeActive,
        remainingFocusMinutes = remainingFocusMinutes,
        proInsightsUnlocked = proInsightsUnlocked
    ),
    onGrantFineLocation: () -> Unit = {},
    onGrantBackgroundLocation: () -> Unit = {},
    onGrantActivityRecognition: () -> Unit = {},
    onRequestHealthConnectPermissions: () -> Unit = {},
    onSyncAllToHealthConnect: (() -> Unit)? = null,
    onGrantNotifications: () -> Unit = {},
    onRequestUnrestrictedBattery: () -> Unit = {},
    onActivateFocusMode: () -> Unit,
    onUnlockOrExportCsv: () -> Unit,
    onDeleteAllDataCompleted: () -> Unit = {},
    onOpenPrivacyOptions: () -> Unit = {},
    onOpenPermissionsScreen: () -> Unit = {},
    onOpenLegalDocument: (LegalDocumentType) -> Unit = {},
    onWatchAdToUnlockWidget: (DeltaRunWidgetSpec) -> Unit = {},
    onSuppressNextAppOpen: () -> Unit = {},
    allSessions: List<StopwatchSession> = emptyList(),
    stopwatchState: StopwatchUiState = StopwatchUiState(),
    gpsTelemetry: GpsRunTelemetry = GpsRunTelemetry(),
    best100m: StopwatchSession? = null,
    best200m: StopwatchSession? = null,
    best400m: StopwatchSession? = null,
    longestRunSession: StopwatchSession? = null,
    todayLocalHydrationMl: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val backgroundReadiness by settingsViewModel.backgroundReadiness.collectAsStateWithLifecycle()
    val offlineMapState by settingsViewModel.offlineMapState.collectAsStateWithLifecycle()
    val healthConnectState by settingsViewModel.healthConnectState.collectAsStateWithLifecycle()
    val unlockedProWidgetIds by settingsViewModel.unlockedProWidgets.collectAsStateWithLifecycle()
    val dataTransferState by settingsViewModel.dataTransferState.collectAsStateWithLifecycle()
    val apkDownloadState by settingsViewModel.apkDownloadState.collectAsStateWithLifecycle()
    val lastUpdateCheckEpochMs by settingsViewModel.lastUpdateCheckEpochMs.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val sectionOffsets = remember { mutableStateMapOf<Int, Int>() }
    val showScrollToTop by remember { derivedStateOf { scrollState.value > 380 } }

    val exportGpxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri ->
        if (uri != null) {
            settingsViewModel.exportAllGpxToUri(context, uri)
        }
    }
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            settingsViewModel.exportCsvToUri(context, uri)
        }
    }
    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            settingsViewModel.backupToUri(context, uri)
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            settingsViewModel.inspectBackupUri(context, uri)
        }
    }

    val settings = uiState.settings
    val totalSessionCount = uiState.totalSessionCount
    val dialogs = uiState.dialogs
    val reportDialogOpen = LocalReportRunDialogOpen.current
    val anySettingsDialogOpen = dialogs.showClearHistoryDialog ||
        dialogs.showResetSettingsDialog ||
        dialogs.showDeleteAllDataDialog ||
        dialogs.showWhatsNewDialog ||
        dialogs.showFeedbackDialog ||
        dialogs.showCrashReportsDialog ||
        (settingsViewModel.supportsSelfUpdateCheck && dialogs.updateCheckResult != null) ||
        dataTransferState !is DataTransferModalState.Idle
    DisposableEffect(anySettingsDialogOpen) {
        reportDialogOpen("settings_dialogs", anySettingsDialogOpen)
        onDispose { reportDialogOpen("settings_dialogs", false) }
    }

    LaunchedEffect(Unit) {
        settingsViewModel.refreshCrashReports(context)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp
        val jumpItems = listOf(
            stringResource(R.string.settings_jump_appearance) to {
                scope.launch { scrollState.animateScrollTo(sectionOffsets[0] ?: 0) }
                Unit
            },
            stringResource(R.string.settings_jump_controls) to {
                scope.launch { scrollState.animateScrollTo(sectionOffsets[1] ?: 0) }
                Unit
            },
            stringResource(R.string.settings_jump_maps) to {
                scope.launch { scrollState.animateScrollTo(sectionOffsets[2] ?: 0) }
                Unit
            },
            stringResource(R.string.settings_jump_data) to {
                scope.launch { scrollState.animateScrollTo(sectionOffsets[2] ?: 0) }
                Unit
            },
            stringResource(R.string.settings_jump_updates) to {
                scope.launch { scrollState.animateScrollTo(sectionOffsets[3] ?: scrollState.maxValue) }
                Unit
            }
        )
        Column(
            modifier = Modifier
                .widthIn(max = if (isWide) 1040.dp else 620.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .animateContentSize(
                    animationSpec = if (settings.animationsEnabled) spring(dampingRatio = 0.85f, stiffness = 420f) else snap()
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.scrollParallaxHeader(scrollState, enabled = settings.animationsEnabled)
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = colors.primaryText
                    )
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )
            }

            SettingsQuickJumpRow(items = jumpItems)

            Box(
                modifier = Modifier.onGloballyPositioned {
                    sectionOffsets[0] = it.positionInParent().y.toInt()
                }
            ) {
                AdaptiveSettingsCardPair(
                    isWide = isWide,
                    first = {
                        SettingsAppearanceSection(
                            themeMode = settings.themeMode,
                            onSetThemeMode = settingsViewModel::setThemeMode
                        )
                    },
                    second = {
                        SettingsAudioVoiceSection(
                            settings = settings,
                            onSetTickSoundEnabled = settingsViewModel::setTickSoundEnabled,
                            onSetVoiceCoachEnabled = settingsViewModel::setVoiceCoachEnabled,
                            onSetTickVolume = settingsViewModel::setTickVolume
                        )
                    }
                )
            }

            Box(
                modifier = Modifier.onGloballyPositioned {
                    sectionOffsets[1] = it.positionInParent().y.toInt()
                }
            ) {
                AdaptiveSettingsCardPair(
                    isWide = isWide,
                    first = {
                    SettingsStopwatchControlsSection(
                        settings = settings,
                        onSetDefaultDistance = settingsViewModel::setDefaultDistance,
                        onSetSprintStartSequenceEnabled = settingsViewModel::setSprintStartSequenceEnabled,
                        onSetSprintStartMarksPauseSec = settingsViewModel::setSprintStartMarksPauseSec,
                        onSetVolumeControlsEnabled = settingsViewModel::setVolumeControlsEnabled,
                        onSetVolumeAllowWhenMusicPlaying = settingsViewModel::setVolumeAllowWhenMusicPlaying,
                        onSetStopConfirmation = settingsViewModel::setStopConfirmation,
                        onSetKeepScreenAwake = settingsViewModel::setKeepScreenAwake,
                        onSetAutoPauseEnabled = settingsViewModel::setAutoPauseEnabled,
                        onSetWarmUpGuideEnabled = settingsViewModel::setWarmUpGuideEnabled,
                        onSetCoolDownGuideEnabled = settingsViewModel::setCoolDownGuideEnabled
                    )
                },
                second = {
                    SettingsDisplayFeedbackSection(
                        settings = settings,
                        onSetShowCentiseconds = settingsViewModel::setShowCentiseconds,
                        onSetHapticFeedbackEnabled = settingsViewModel::setHapticFeedbackEnabled,
                        onSetAnimationsEnabled = settingsViewModel::setAnimationsEnabled
                    )
                }
            )
            }

            AdaptiveSettingsCardPair(
                isWide = isWide,
                first = {
                    SettingsPermissionsSection(
                        backgroundReadiness = backgroundReadiness,
                        onGrantFineLocation = onGrantFineLocation,
                        onGrantBackgroundLocation = onGrantBackgroundLocation,
                        onGrantActivityRecognition = onGrantActivityRecognition,
                        onGrantNotifications = onGrantNotifications,
                        onRequestUnrestrictedBattery = onRequestUnrestrictedBattery,
                        onOpenPermissionsScreen = onOpenPermissionsScreen
                    )
                },
                second = {
                    SettingsHealthConnectSection(
                        healthConnectState = healthConnectState,
                        totalSessionCount = totalSessionCount,
                        onRequestHealthConnectPermissions = onRequestHealthConnectPermissions,
                        onSyncAllToHealthConnect = {
                            onSyncAllToHealthConnect?.invoke()
                                ?: settingsViewModel.syncAllHistoryToHealthConnect(allSessions)
                        },
                        onOpenHealthConnectSettings = { settingsViewModel.openHealthConnectSettings(context) }
                    )
                }
            )

            Box(
                modifier = Modifier.onGloballyPositioned {
                    sectionOffsets[2] = it.positionInParent().y.toInt()
                }
            ) {
                AdaptiveSettingsCardPair(
                    isWide = isWide,
                    first = {
                        SettingsGpsMapsSection(
                        offlineMapState = offlineMapState,
                        mapVisualStyle = settings.mapVisualStyle,
                        mapType = settings.mapType,
                        showPointsOfInterest = settings.showPointsOfInterest,
                        showBikeLanes = settings.showBikeLanes,
                        autoDownloadOfflineMap = settings.autoDownloadOfflineMap,
                        offlineMapRadiusKm = settings.offlineMapRadiusKm,
                        offlineMapWifiOnly = settings.offlineMapWifiOnly,
                        onSetMapVisualStyle = settingsViewModel::setMapVisualStyle,
                        onSetMapType = settingsViewModel::setMapType,
                        onSetShowPointsOfInterest = settingsViewModel::setShowPointsOfInterest,
                        onSetShowBikeLanes = settingsViewModel::setShowBikeLanes,
                        onSetAutoDownloadOfflineMap = settingsViewModel::setAutoDownloadOfflineMap,
                        onSetOfflineMapRadiusKm = settingsViewModel::setOfflineMapRadiusKm,
                        onSetOfflineMapWifiOnly = settingsViewModel::setOfflineMapWifiOnly,
                        onDownloadMap = { settingsViewModel.downloadOfflineMap(isDarkTheme = colors.isDark) },
                        onCancelMapDownload = settingsViewModel::cancelOfflineMapDownload,
                        onDeleteRegion = settingsViewModel::deleteOfflineRegion,
                        onClearMapCache = settingsViewModel::clearOfflineMapCache
                    )
                },
                second = {
                    SettingsDataManagementSection(
                        totalSessionCount = totalSessionCount,
                        onRequestExportGpx = {
                            val dateStamp = TimeFormatter.formatStorageDate(System.currentTimeMillis())
                            settingsViewModel.prepareAllGpxExport {
                                onSuppressNextAppOpen()
                                com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
                                exportGpxLauncher.launch("deltarun_routes_${dateStamp}.gpx")
                            }
                        },
                        onRequestExportCsv = {
                            val dateStamp = TimeFormatter.formatStorageDate(System.currentTimeMillis())
                            settingsViewModel.prepareCsvExport {
                                onSuppressNextAppOpen()
                                com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
                                exportCsvLauncher.launch("deltarun_runs_${dateStamp}.csv")
                            }
                        },
                        onRequestBackupAll = {
                            val dateStamp = TimeFormatter.formatStorageDate(System.currentTimeMillis())
                            onSuppressNextAppOpen()
                            com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
                            backupLauncher.launch("deltarun_backup_${dateStamp}.json")
                        },
                        onRequestRestoreFromBackup = {
                            onSuppressNextAppOpen()
                            com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
                            restoreLauncher.launch(
                                arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")
                            )
                        },
                        onRequestClearHistory = { settingsViewModel.showClearHistoryDialog(true) },
                        onRequestResetSettings = { settingsViewModel.showResetSettingsDialog(true) },
                        onRequestDeleteAllData = { settingsViewModel.showDeleteAllDataDialog(true) }
                    )
                }
            )
            }

            AdaptiveSettingsCardPair(
                isWide = isWide,
                first = {
                    SettingsWidgetsSection(
                        allSessions = allSessions,
                        settings = settings,
                        healthConnectState = healthConnectState,
                        todayLocalHydrationMl = todayLocalHydrationMl,
                        unlockedProWidgetIds = unlockedProWidgetIds,
                        stopwatchState = stopwatchState,
                        gpsTelemetry = gpsTelemetry,
                        best100m = best100m,
                        best200m = best200m,
                        best400m = best400m,
                        longestRunSession = longestRunSession,
                        totalSessionCount = totalSessionCount,
                        adsUiState = adsUiState,
                        onWatchAdToUnlockWidget = onWatchAdToUnlockWidget
                    )
                },
                second = {
                    SettingsAdsRewardsSection(
                        isFocusModeActive = isFocusModeActive,
                        remainingFocusMinutes = remainingFocusMinutes,
                        proInsightsUnlocked = proInsightsUnlocked,
                        adsUiState = adsUiState,
                        onActivateFocusMode = onActivateFocusMode,
                        onUnlockOrExportCsv = onUnlockOrExportCsv
                    )
                }
            )

            val supportsSelfUpdateCheck = settingsViewModel.supportsSelfUpdateCheck
            Box(
                modifier = Modifier.onGloballyPositioned {
                    sectionOffsets[3] = it.positionInParent().y.toInt()
                }
            ) {
                AdaptiveSettingsCardPair(
                    isWide = isWide,
                    first = {
                        SettingsAboutSection(
                            isPrivacyOptionsRequired = adsUiState.isPrivacyOptionsRequired,
                            supportsSelfUpdateCheck = supportsSelfUpdateCheck,
                            autoCheckUpdates = settings.autoCheckUpdates,
                            isCheckingUpdates = dialogs.isCheckingUpdates,
                            crashReportCount = dialogs.crashReports.size,
                            lastUpdateCheckEpochMs = lastUpdateCheckEpochMs,
                            lastUpdateStatus = dialogs.lastUpdateStatus,
                            onCheckForUpdates = settingsViewModel::checkForUpdatesManually,
                            onToggleAutoCheckUpdates = settingsViewModel::setAutoCheckUpdates,
                            onOpenWhatsNew = { settingsViewModel.showWhatsNewDialog(true) },
                            onOpenFeedback = { settingsViewModel.openFeedbackDialog(context) },
                            onOpenCrashReports = { settingsViewModel.openCrashReportsDialog(context) },
                            onOpenPrivacyPolicy = { onOpenLegalDocument(LegalDocumentType.PRIVACY_POLICY) },
                            onOpenPrivacyOptions = onOpenPrivacyOptions
                        )
                    },
                    second = {
                        SettingsLegalSection(
                            onOpenDocument = onOpenLegalDocument
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        ScrollToTopFab(
            visible = showScrollToTop,
            animationsEnabled = settings.animationsEnabled,
            onClick = { scope.launch { scrollState.animateScrollTo(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
            testTag = "settings_scroll_top_button"
        )
    }

    if (dialogs.showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { settingsViewModel.showClearHistoryDialog(false) },
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = { Text(stringResource(R.string.dialog_clear_history_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(R.string.dialog_clear_history_message, totalSessionCount),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = { settingsViewModel.clearAllHistory() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { settingsViewModel.showClearHistoryDialog(false) }) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        )
    }

    if (dialogs.showResetSettingsDialog) {
        AlertDialog(
            onDismissRequest = { settingsViewModel.showResetSettingsDialog(false) },
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = { Text(stringResource(R.string.dialog_reset_settings_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(R.string.dialog_reset_settings_message),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = { settingsViewModel.resetSettings() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text(stringResource(R.string.action_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { settingsViewModel.showResetSettingsDialog(false) }) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        )
    }

    if (dialogs.showDeleteAllDataDialog) {
        AlertDialog(
            onDismissRequest = { settingsViewModel.showDeleteAllDataDialog(false) },
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = { Text(stringResource(R.string.dialog_delete_all_data_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(R.string.dialog_delete_all_data_message),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = { settingsViewModel.deleteAllUserData(onDeleteAllDataCompleted) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_delete_all_data_button")
                ) {
                    Text(stringResource(R.string.dialog_delete_all_data_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { settingsViewModel.showDeleteAllDataDialog(false) }) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        )
    }

    if (settingsViewModel.supportsSelfUpdateCheck) {
        when (val updateResult = dialogs.updateCheckResult) {
            is UpdateCheckResult.UpdateAvailable -> {
                val openErrorMsg = stringResource(R.string.connect_open_error)
                val installPermHint = stringResource(R.string.update_hub_install_permission_hint)
                UpdateAvailableDialog(
                    release = updateResult.release,
                    apkDownloadState = apkDownloadState,
                    onDownloadApk = {
                        settingsViewModel.startApkDownload(context, updateResult.release)
                    },
                    onCancelDownload = settingsViewModel::cancelApkDownload,
                    onInstallApk = { apkFile ->
                        onSuppressNextAppOpen()
                        val launchResult = InAppUpdateDownloader.launchApkInstaller(context, apkFile)
                        when (launchResult) {
                            ApkInstallLaunchResult.NEEDS_UNKNOWN_SOURCES_PERMISSION -> {
                                Toast.makeText(context, installPermHint, Toast.LENGTH_LONG).show()
                            }
                            ApkInstallLaunchResult.FILE_MISSING,
                            ApkInstallLaunchResult.UNAVAILABLE -> {
                                openExternalLink(context, updateResult.release.htmlUrl, openErrorMsg)
                            }
                            ApkInstallLaunchResult.LAUNCHED -> Unit
                        }
                    },
                    onOpenDownloadPage = { url ->
                        openExternalLink(context, url, openErrorMsg)
                    },
                    onDismiss = settingsViewModel::dismissUpdateCheckDialog
                )
            }
            is UpdateCheckResult.UpToDate -> {
                UpdateStatusMessageDialog(
                    title = stringResource(R.string.update_dialog_uptodate_title),
                    message = stringResource(R.string.update_dialog_uptodate_body, updateResult.currentVersion),
                    isError = false,
                    onDismiss = settingsViewModel::dismissUpdateCheckDialog
                )
            }
            is UpdateCheckResult.Failure -> {
                UpdateStatusMessageDialog(
                    title = stringResource(R.string.update_dialog_error_title),
                    message = localizedUpdateErrorMessage(updateResult.error),
                    isError = true,
                    onDismiss = settingsViewModel::dismissUpdateCheckDialog
                )
            }
            null -> Unit
        }
    }

    if (dialogs.showWhatsNewDialog) {
        WhatsNewDialog(
            minVersionCodeExclusive = null,
            onDismiss = { settingsViewModel.showWhatsNewDialog(false) }
        )
    }

    if (dialogs.showFeedbackDialog) {
        val lastCrash = dialogs.crashReports.firstOrNull()
        val feedbackSubject = stringResource(
            R.string.feedback_email_subject_format,
            BuildConfig.VERSION_NAME
        )
        val clipboardLabel = stringResource(R.string.feedback_clipboard_label)
        val copiedFallbackMsg = stringResource(R.string.feedback_no_email_app_copied)
        SendFeedbackDialog(
            lastCrashReport = lastCrash,
            onSendFeedback = { includeCrashReport ->
                settingsViewModel.dismissFeedbackDialog()
                val body = FeedbackComposer.buildFeedbackBody(
                    includeCrashReport = includeCrashReport,
                    crashText = lastCrash?.fullText
                )
                FeedbackComposer.sendFeedbackEmailOrCopy(
                    context = context,
                    recipientEmail = LegalConfig.LEGAL_CONTACT_EMAIL,
                    subject = feedbackSubject,
                    body = body,
                    clipboardLabel = clipboardLabel,
                    copiedFallbackMessage = copiedFallbackMsg
                )
            },
            onDismiss = settingsViewModel::dismissFeedbackDialog
        )
    }

    if (dialogs.showCrashReportsDialog) {
        val subject = stringResource(R.string.crash_reports_share_subject_format, BuildConfig.VERSION_NAME)
        val chooserTitle = stringResource(R.string.crash_reports_share_chooser)
        val noAppMsg = stringResource(R.string.crash_reports_no_app)
        CrashReportsDialog(
            reports = dialogs.crashReports,
            onSendReport = { report ->
                LocalCrashReporter.shareCrashReport(
                    context = context,
                    report = report,
                    subject = subject,
                    chooserTitle = chooserTitle,
                    noAppError = noAppMsg
                )
            },
            onClearReports = { settingsViewModel.clearCrashReports(context) },
            onDismiss = settingsViewModel::dismissCrashReportsDialog
        )
    }

    DataTransferDialogs(
        state = dataTransferState,
        onCancelTransfer = settingsViewModel::cancelDataTransfer,
        onChooseMerge = { settingsViewModel.chooseMergeRestore(context) },
        onRequestReplace = settingsViewModel::requestReplaceConfirmation,
        onBackToRestoreOptions = settingsViewModel::backToRestoreOptions,
        onConfirmReplace = { settingsViewModel.confirmReplaceRestore(context) },
        onDismiss = settingsViewModel::dismissDataTransferModal
    )
}

@Composable
private fun AdaptiveSettingsCardPair(
    isWide: Boolean,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(modifier = Modifier.weight(1f)) { first() }
            Box(modifier = Modifier.weight(1f)) { second() }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            first()
            second()
        }
    }
}
