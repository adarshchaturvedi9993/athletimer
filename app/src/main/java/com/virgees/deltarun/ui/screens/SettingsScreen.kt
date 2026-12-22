package com.virgees.deltarun.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Dangerous
import androidx.compose.material.icons.outlined.DeleteSweep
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.virgees.deltarun.BuildConfig
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdsUiState
import com.virgees.deltarun.data.transfer.DataTransferModalState
import com.virgees.deltarun.diagnostics.FeedbackComposer
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.ui.LocalReportRunDialogOpen
import com.virgees.deltarun.ui.SettingsViewModel
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.components.CrashReportsDialog
import com.virgees.deltarun.ui.components.DataTransferDialogs
import com.virgees.deltarun.ui.components.ReferenceAppIconBadge
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceDangerConfirmDialog
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton
import com.virgees.deltarun.ui.components.ScrollToTopFab
import com.virgees.deltarun.ui.components.SendFeedbackDialog
import com.virgees.deltarun.ui.components.UpdateAvailableDialog
import com.virgees.deltarun.ui.components.UpdateStatusMessageDialog
import com.virgees.deltarun.ui.components.WhatsNewDialog
import com.virgees.deltarun.ui.components.localizedUpdateErrorMessage
import com.virgees.deltarun.ui.components.scrollParallaxHeader
import com.virgees.deltarun.ui.legal.LegalConfig
import com.virgees.deltarun.ui.legal.LegalDocumentType
import com.virgees.deltarun.ui.screens.settings.SettingsAboutSection
import com.virgees.deltarun.ui.screens.settings.SettingsAdsRewardsSection
import com.virgees.deltarun.ui.screens.settings.SettingsAppearanceSection
import com.virgees.deltarun.ui.screens.settings.SettingsAudioVoiceSection
import com.virgees.deltarun.ui.screens.settings.SettingsDataManagementSection
import com.virgees.deltarun.ui.screens.settings.SettingsDisplayFeedbackSection
import com.virgees.deltarun.ui.screens.settings.SettingsGpsMapsSection
import com.virgees.deltarun.ui.screens.settings.SettingsHealthConnectSection
import com.virgees.deltarun.ui.screens.settings.SettingsStopwatchControlsSection
import com.virgees.deltarun.ui.screens.settings.SettingsWidgetsSection
import com.virgees.deltarun.ui.screens.settings.openExternalLink
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.update.ApkInstallLaunchResult
import com.virgees.deltarun.update.InAppUpdateDownloader
import com.virgees.deltarun.update.UpdateCheckResult
import com.virgees.deltarun.util.TimeFormatter
import com.virgees.deltarun.widget.DeltaRunWidgetSpec
import com.virgees.deltarun.diagnostics.LocalCrashReporter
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
    onToggleTheme: (() -> Unit)? = null,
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
    var showWidgetStudio by remember { mutableStateOf(false) }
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
        val supportsSelfUpdateCheck = settingsViewModel.supportsSelfUpdateCheck

        Column(
            modifier = Modifier
                .widthIn(max = if (isWide) 1040.dp else 620.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .animateContentSize(
                    animationSpec = if (settings.animationsEnabled) spring(dampingRatio = 0.85f, stiffness = 420f) else snap()
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header matching 22_settings.png (NO quick-jump row)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scrollParallaxHeader(scrollState, enabled = settings.animationsEnabled),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.settings_title).uppercase(),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            lineHeight = 30.sp,
                            letterSpacing = 0.8.sp,
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                        )
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.9.sp
                        )
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onToggleTheme != null) {
                        ReferenceCircularIconButton(
                            icon = Icons.Outlined.Contrast,
                            contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                            onClick = onToggleTheme,
                            visualSize = 40.dp,
                            modifier = Modifier.testTag("settings_theme_toggle")
                        )
                    }
                    ReferenceAppIconBadge(size = 40.dp)
                }
            }

            // 1. APPEARANCE  |  2. SOUND EFFECTS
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

            // 3. STOPWATCH CONTROLS  |  4. DISPLAY & FEEDBACK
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
                        onSetAutoPauseEnabled = settingsViewModel::setAutoPauseEnabled
                    )
                },
                second = {
                    SettingsDisplayFeedbackSection(
                        settings = settings,
                        onSetShowCentiseconds = settingsViewModel::setShowCentiseconds,
                        onSetHapticFeedbackEnabled = settingsViewModel::setHapticFeedbackEnabled,
                        onSetAnimationsEnabled = settingsViewModel::setAnimationsEnabled,
                        onSetWarmUpGuideEnabled = settingsViewModel::setWarmUpGuideEnabled,
                        onSetVoiceCoachEnabled = settingsViewModel::setVoiceCoachEnabled,
                        onSetCoolDownGuideEnabled = settingsViewModel::setCoolDownGuideEnabled
                    )
                }
            )

            // 5. PRO TOOLS & FOCUS MODE (amber-bordered card)
            SettingsAdsRewardsSection(
                isFocusModeActive = isFocusModeActive,
                remainingFocusMinutes = remainingFocusMinutes,
                proInsightsUnlocked = proInsightsUnlocked,
                adsUiState = adsUiState,
                onActivateFocusMode = onActivateFocusMode,
                onUnlockOrExportCsv = onUnlockOrExportCsv
            )

            // 6. OFFLINE MAPS & DATA SAVER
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

            // 7. HEALTH CONNECT & ACTIVITY SYNC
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

            // 8. UNIQUE HOME WIDGETS > (compact row matching 22_settings.png; expands to 2x2 Widget Studio)
            ReferenceModalCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { showWidgetStudio = !showWidgetStudio }
                    .testTag("settings_widgets_row"),
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_section_widget).uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            letterSpacing = 0.7.sp,
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                        )
                    )
                    Icon(
                        imageVector = if (showWidgetStudio) {
                            Icons.Filled.KeyboardArrowDown
                        } else {
                            Icons.AutoMirrored.Filled.KeyboardArrowRight
                        },
                        contentDescription = stringResource(R.string.settings_section_widget),
                        tint = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                    )
                }
            }

            AnimatedVisibility(
                visible = showWidgetStudio,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
            ) {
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
            }

            // 9. DATA
            SettingsDataManagementSection(
                totalSessionCount = totalSessionCount,
                onRequestExportGpx = {
                    val dateStamp = TimeFormatter.formatStorageDate(System.currentTimeMillis())
                    settingsViewModel.prepareAllGpxExport {
                        onSuppressNextAppOpen()
                        com.virgees.deltarun.ads.suppressNextAppOpenFromContext(context)
                        exportGpxLauncher.launch("deltarun_routes_${dateStamp}.gpx")
                    }
                },
                onRequestExportCsv = {
                    val dateStamp = TimeFormatter.formatStorageDate(System.currentTimeMillis())
                    settingsViewModel.prepareCsvExport {
                        onSuppressNextAppOpen()
                        com.virgees.deltarun.ads.suppressNextAppOpenFromContext(context)
                        exportCsvLauncher.launch("deltarun_runs_${dateStamp}.csv")
                    }
                },
                onRequestBackupAll = {
                    val dateStamp = TimeFormatter.formatStorageDate(System.currentTimeMillis())
                    onSuppressNextAppOpen()
                    com.virgees.deltarun.ads.suppressNextAppOpenFromContext(context)
                    backupLauncher.launch("deltarun_backup_${dateStamp}.json")
                },
                onRequestRestoreFromBackup = {
                    onSuppressNextAppOpen()
                    com.virgees.deltarun.ads.suppressNextAppOpenFromContext(context)
                    restoreLauncher.launch(
                        arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")
                    )
                },
                onRequestClearHistory = { settingsViewModel.showClearHistoryDialog(true) },
                onRequestResetSettings = { settingsViewModel.showResetSettingsDialog(true) },
                onRequestDeleteAllData = { settingsViewModel.showDeleteAllDataDialog(true) }
            )

            // 10. ABOUT DELTARUN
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
                onOpenPrivacyOptions = onOpenPrivacyOptions,
                onOpenPermissionsScreen = onOpenPermissionsScreen,
                onOpenLegalDocument = onOpenLegalDocument
            )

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
        ReferenceDangerConfirmDialog(
            title = stringResource(R.string.dialog_clear_history_title),
            message = stringResource(R.string.dialog_clear_history_message_ref, totalSessionCount),
            confirmText = stringResource(R.string.action_clear_history),
            icon = Icons.Outlined.DeleteSweep,
            solidBadge = false,
            dangerTitle = false,
            dialogTestTag = "clear_history_dialog",
            confirmTestTag = "confirm_clear_history_button",
            onConfirm = { settingsViewModel.clearAllHistory() },
            onDismiss = { settingsViewModel.showClearHistoryDialog(false) }
        )
    }

    if (dialogs.showResetSettingsDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { settingsViewModel.showResetSettingsDialog(false) },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            ReferenceModalCard(
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dialog_reset_settings_title).uppercase(),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = stringResource(R.string.dialog_reset_settings_message),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReferenceSecondaryPillButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { settingsViewModel.showResetSettingsDialog(false) },
                            modifier = Modifier.weight(1f)
                        )
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.action_confirm),
                            onClick = { settingsViewModel.resetSettings() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (dialogs.showDeleteAllDataDialog) {
        ReferenceDangerConfirmDialog(
            title = stringResource(R.string.dialog_delete_all_data_title),
            message = stringResource(R.string.dialog_delete_all_data_message_ref),
            confirmText = stringResource(R.string.dialog_delete_all_data_confirm),
            icon = Icons.Outlined.Dangerous,
            solidBadge = true,
            dangerTitle = true,
            dialogTestTag = "delete_all_data_dialog",
            confirmTestTag = "confirm_delete_all_data_button",
            onConfirm = { settingsViewModel.deleteAllUserData(onDeleteAllDataCompleted) },
            onDismiss = { settingsViewModel.showDeleteAllDataDialog(false) }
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
            onSendFeedbackWithMessage = { includeCrashReport, userMessage ->
                settingsViewModel.dismissFeedbackDialog()
                val body = FeedbackComposer.buildFeedbackBody(
                    includeCrashReport = includeCrashReport,
                    crashText = lastCrash?.fullText,
                    userMessage = userMessage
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
