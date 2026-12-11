package com.luckydev.athletimer.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.BuildConfig
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.ads.AdsUiState
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.domain.model.TickVolume
import com.luckydev.athletimer.health.HealthConnectAvailability
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.map.MapDownloadStatus
import com.luckydev.athletimer.map.MapNetworkState
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.components.BackgroundStatusPill
import com.luckydev.athletimer.ui.components.PermissionActionRow
import com.luckydev.athletimer.ui.components.ProWidgetsCatalogList
import com.luckydev.athletimer.ui.components.StudioGroupHeader
import com.luckydev.athletimer.ui.components.WeeklyGoalFreeWidgetItem
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import com.luckydev.athletimer.widget.AthletimerWidgetProvider
import com.luckydev.athletimer.widget.AthletimerWidgetSpec
import com.luckydev.athletimer.widget.LongRunTelemetryWidgetProvider
import com.luckydev.athletimer.widget.PersonalBestWidgetProvider
import com.luckydev.athletimer.widget.WeeklyGoalWidgetProvider

// TODO: Replace with your hosted Privacy Policy URL before publishing
const val PRIVACY_POLICY_URL = "https://example.com/athletimer/privacy-policy"

@Composable
fun SettingsScreen(
    settings: AppSettings,
    totalSessionCount: Int,
    isFocusModeActive: Boolean,
    remainingFocusMinutes: Int,
    proInsightsUnlocked: Boolean,
    adsUiState: AdsUiState = AdsUiState(
        isFocusModeActive = isFocusModeActive,
        remainingFocusMinutes = remainingFocusMinutes,
        proInsightsUnlocked = proInsightsUnlocked
    ),
    backgroundReadiness: BackgroundReadinessState = BackgroundReadinessState(),
    offlineMapState: OfflineMapUiState = OfflineMapUiState(),
    healthConnectState: HealthConnectUiState = HealthConnectUiState(),
    onGrantFineLocation: () -> Unit = {},
    onGrantBackgroundLocation: () -> Unit = {},
    onGrantActivityRecognition: () -> Unit = {},
    onRequestHealthConnectPermissions: () -> Unit = {},
    onOpenHealthConnectSettings: () -> Unit = {},
    onSyncAllToHealthConnect: () -> Unit = {},
    onGrantNotifications: () -> Unit = {},
    onRequestUnrestrictedBattery: () -> Unit = {},
    onSetAutoDownloadOfflineMap: (Boolean) -> Unit = {},
    onDownload10KmMap: () -> Unit = {},
    onCancelMapDownload: () -> Unit = {},
    onClearMapCache: () -> Unit = {},
    onActivateFocusMode: () -> Unit,
    onUnlockOrExportCsv: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetTickSoundEnabled: (Boolean) -> Unit,
    onSetTickVolume: (TickVolume) -> Unit,
    onSetDefaultDistance: (SprintDistance) -> Unit,
    onSetVolumeControlsEnabled: (Boolean) -> Unit,
    onSetStopConfirmation: (Boolean) -> Unit,
    onSetKeepScreenAwake: (Boolean) -> Unit,
    onSetAutoPauseEnabled: (Boolean) -> Unit,
    onSetWarmUpGuideEnabled: (Boolean) -> Unit,
    onSetCoolDownGuideEnabled: (Boolean) -> Unit,
    onSetVoiceCoachEnabled: (Boolean) -> Unit,
    onSetShowCentiseconds: (Boolean) -> Unit,
    onSetAnimationsEnabled: (Boolean) -> Unit,
    onSetHapticFeedbackEnabled: (Boolean) -> Unit,
    onClearAllHistory: () -> Unit,
    onResetSettings: () -> Unit,
    onDeleteAllData: () -> Unit = {},
    onOpenPrivacyOptions: () -> Unit = {},
    onOpenPermissionsScreen: () -> Unit = {},
    unlockedProWidgetIds: Set<String> = emptySet(),
    onWatchAdToUnlockWidget: (AthletimerWidgetSpec) -> Unit = {},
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
    val colors = LocalAthletimerColors.current
    val context = LocalContext.current
    val openErrorMessage = stringResource(R.string.connect_open_error)
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showResetSettingsDialog by remember { mutableStateOf(false) }
    var showDeleteAllDataDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 32.sp,
                        letterSpacing = 1.6.sp,
                        color = colors.primaryText
                    )
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )
            }

            // Appearance
            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                )
                Spacer(modifier = Modifier.height(10.dp))
                SegmentedSelector(
                    options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                        ThemeMode.DARK to stringResource(R.string.theme_dark),
                        ThemeMode.LIGHT to stringResource(R.string.theme_light)
                    ),
                    selected = settings.themeMode,
                    onSelect = onSetThemeMode,
                    tagPrefix = "theme_option"
                )
            }

            // Sound & Voice Coach Effects
            SettingsSection(title = stringResource(R.string.settings_section_sound)) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_tick_sound),
                    subtitle = stringResource(R.string.settings_tick_sound_desc),
                    checked = settings.tickSoundEnabled,
                    onCheckedChange = onSetTickSoundEnabled,
                    testTag = "switch_tick_sound"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_voice_coach),
                    subtitle = stringResource(R.string.settings_voice_coach_desc),
                    checked = settings.voiceCoachEnabled,
                    onCheckedChange = onSetVoiceCoachEnabled,
                    testTag = "switch_voice_coach"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    text = stringResource(R.string.settings_tick_volume),
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                )
                Spacer(modifier = Modifier.height(10.dp))
                SegmentedSelector(
                    options = listOf(
                        TickVolume.LOW to stringResource(R.string.volume_low),
                        TickVolume.MEDIUM to stringResource(R.string.volume_medium),
                        TickVolume.HIGH to stringResource(R.string.volume_high)
                    ),
                    selected = settings.tickVolume,
                    onSelect = onSetTickVolume,
                    tagPrefix = "tick_volume"
                )
            }

            // Stopwatch Controls
            SettingsSection(title = stringResource(R.string.settings_section_stopwatch)) {
                Text(
                    text = stringResource(R.string.settings_default_distance),
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                )
                Spacer(modifier = Modifier.height(10.dp))
                SegmentedSelector(
                    options = listOf(
                        SprintDistance.D100M to SprintDistance.D100M.code,
                        SprintDistance.D200M to SprintDistance.D200M.code,
                        SprintDistance.D400M to SprintDistance.D400M.code,
                        SprintDistance.LONG_RUN to SprintDistance.LONG_RUN.code
                    ),
                    selected = settings.defaultDistance,
                    onSelect = onSetDefaultDistance,
                    tagPrefix = "default_distance"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_volume_controls),
                    subtitle = stringResource(R.string.settings_volume_controls_desc),
                    checked = settings.volumeControlsEnabled,
                    onCheckedChange = onSetVolumeControlsEnabled,
                    testTag = "switch_volume_controls"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_stop_confirmation),
                    subtitle = stringResource(R.string.settings_stop_confirmation_desc),
                    checked = settings.stopConfirmation,
                    onCheckedChange = onSetStopConfirmation,
                    testTag = "switch_stop_confirmation"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_keep_awake),
                    subtitle = stringResource(R.string.settings_keep_awake_desc),
                    checked = settings.keepScreenAwake,
                    onCheckedChange = onSetKeepScreenAwake,
                    testTag = "switch_keep_awake"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_auto_pause),
                    subtitle = stringResource(R.string.settings_auto_pause_desc),
                    checked = settings.autoPauseEnabled,
                    onCheckedChange = onSetAutoPauseEnabled,
                    testTag = "switch_auto_pause"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_warm_up_guide),
                    subtitle = stringResource(R.string.settings_warm_up_guide_desc),
                    checked = settings.warmUpGuideEnabled,
                    onCheckedChange = onSetWarmUpGuideEnabled,
                    testTag = "switch_warm_up_guide"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_cool_down_guide),
                    subtitle = stringResource(R.string.settings_cool_down_guide_desc),
                    checked = settings.coolDownGuideEnabled,
                    onCheckedChange = onSetCoolDownGuideEnabled,
                    testTag = "switch_cool_down_guide"
                )
            }

            // Display & Feedback
            SettingsSection(title = stringResource(R.string.settings_section_display)) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_show_hundredths),
                    subtitle = stringResource(R.string.settings_show_hundredths_desc),
                    checked = settings.showCentiseconds,
                    onCheckedChange = onSetShowCentiseconds,
                    testTag = "switch_show_centiseconds"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_animation),
                    subtitle = stringResource(R.string.settings_animation_desc),
                    checked = settings.animationsEnabled,
                    onCheckedChange = onSetAnimationsEnabled,
                    testTag = "switch_animations"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_haptics),
                    subtitle = stringResource(R.string.settings_haptics_desc),
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = onSetHapticFeedbackEnabled,
                    testTag = "switch_haptics"
                )
            }

            // Background Run & Battery Guard
            SettingsSection(title = stringResource(R.string.bg_guard_title)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.bg_guard_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    )
                    BackgroundStatusPill(status = backgroundReadiness.status)
                }

                Spacer(modifier = Modifier.height(12.dp))

                PermissionActionRow(
                    icon = Icons.Filled.MyLocation,
                    title = stringResource(R.string.bg_perm_fine_title),
                    subtitle = stringResource(R.string.bg_perm_fine_desc),
                    granted = backgroundReadiness.hasFineLocation,
                    onGrantClick = onGrantFineLocation,
                    testTag = "settings_grant_fine_location"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                PermissionActionRow(
                    icon = Icons.Filled.LocationOn,
                    title = stringResource(R.string.bg_perm_background_title),
                    subtitle = stringResource(R.string.bg_perm_background_desc),
                    granted = backgroundReadiness.hasBackgroundLocation,
                    enabled = backgroundReadiness.hasFineLocation,
                    onGrantClick = onGrantBackgroundLocation,
                    testTag = "settings_grant_background_location"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                PermissionActionRow(
                    icon = Icons.Filled.DirectionsRun,
                    title = stringResource(R.string.bg_perm_activity_title),
                    subtitle = stringResource(R.string.bg_perm_activity_desc),
                    granted = backgroundReadiness.hasActivityRecognition,
                    onGrantClick = onGrantActivityRecognition,
                    testTag = "settings_grant_activity"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                PermissionActionRow(
                    icon = Icons.Filled.NotificationsActive,
                    title = stringResource(R.string.bg_perm_notif_title),
                    subtitle = stringResource(R.string.bg_perm_notif_desc),
                    granted = backgroundReadiness.hasNotifications,
                    onGrantClick = onGrantNotifications,
                    testTag = "settings_grant_notifications"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                PermissionActionRow(
                    icon = Icons.Filled.BatteryChargingFull,
                    title = stringResource(R.string.bg_perm_battery_title),
                    subtitle = stringResource(R.string.bg_perm_battery_desc),
                    granted = backgroundReadiness.isIgnoringBatteryOptimizations,
                    onGrantClick = onRequestUnrestrictedBattery,
                    testTag = "settings_grant_battery"
                )
                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenPermissionsScreen)
                        .padding(vertical = 6.dp)
                        .testTag("open_permissions_screen_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.settings_permissions_row_title),
                                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                            )
                            Text(
                                text = stringResource(R.string.settings_permissions_row_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.settings_permissions_row_title),
                        tint = colors.secondaryText
                    )
                }
            }

            // Health Connect & Activity Sync
            SettingsSection(title = stringResource(R.string.hc_section_title)) {
                val (hcBadgeLabel, hcBadgeTint) = when {
                    healthConnectState.availability == HealthConnectAvailability.NOT_SUPPORTED ->
                        stringResource(R.string.hc_status_unsupported) to colors.secondaryText
                    healthConnectState.availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                        stringResource(R.string.hc_status_install_needed) to colors.danger
                    healthConnectState.hasAllPermissions ->
                        stringResource(
                            R.string.hc_status_connected,
                            healthConnectState.grantedPermissionsCount,
                            healthConnectState.totalPermissionsCount
                        ) to Color(0xFF22C55E)
                    else ->
                        stringResource(R.string.hc_status_needs_perm) to colors.accent
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.bg_perm_hc_desc),
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    )
                    Surface(
                        color = hcBadgeTint.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, hcBadgeTint.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = hcBadgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = hcBadgeTint,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                PermissionActionRow(
                    icon = Icons.Filled.Favorite,
                    title = stringResource(R.string.bg_perm_hc_title),
                    subtitle = "${healthConnectState.grantedPermissionsCount}/${healthConnectState.totalPermissionsCount} permissions active",
                    granted = healthConnectState.hasAllPermissions,
                    enabled = healthConnectState.availability != HealthConnectAvailability.NOT_SUPPORTED,
                    actionLabel = when (healthConnectState.availability) {
                        HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                            stringResource(R.string.bg_perm_hc_install)
                        HealthConnectAvailability.NOT_SUPPORTED ->
                            stringResource(R.string.bg_perm_hc_unsupported)
                        HealthConnectAvailability.AVAILABLE ->
                            stringResource(R.string.bg_perm_grant)
                    },
                    onGrantClick = onRequestHealthConnectPermissions,
                    testTag = "settings_grant_health_connect"
                )

                if (healthConnectState.grantedPermissionsCount > 0) {
                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
                    Text(
                        text = stringResource(R.string.hc_today_summary_label),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryAccent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HealthMetricPill(
                            label = "STEPS",
                            value = healthConnectState.todaySteps.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricPill(
                            label = "DISTANCE",
                            value = "${healthConnectState.todayDistanceMeters} m",
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricPill(
                            label = "BURN",
                            value = "${healthConnectState.todayCaloriesKcal} kcal",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HealthMetricPill(
                            label = "ACTIVE",
                            value = "${healthConnectState.todayActiveMinutes} min",
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricPill(
                            label = "WATER",
                            value = "${healthConnectState.todayHydrationMl} ml",
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricPill(
                            label = "AVG HR",
                            value = if (healthConnectState.todayAvgHeartRateBpm > 0) "${healthConnectState.todayAvgHeartRateBpm} bpm" else "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                healthConnectState.lastSyncMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF22C55E)),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                healthConnectState.lastError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.danger),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSyncAllToHealthConnect,
                        enabled = healthConnectState.availability == HealthConnectAvailability.AVAILABLE &&
                            healthConnectState.grantedPermissionsCount > 0 &&
                            totalSessionCount > 0 &&
                            !healthConnectState.isSyncing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = if (colors.isDark) colors.background else Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .testTag("settings_sync_health_connect_button")
                    ) {
                        if (healthConnectState.isSyncing) {
                            CircularProgressIndicator(
                                color = if (colors.isDark) colors.background else Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.hc_syncing_cta),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.hc_sync_now_cta),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenHealthConnectSettings,
                        enabled = healthConnectState.availability != HealthConnectAvailability.NOT_SUPPORTED,
                        border = BorderStroke(1.dp, colors.divider),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_open_health_connect_button")
                    ) {
                        Text(
                            text = stringResource(R.string.hc_open_settings_cta),
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3D Satellite & 10 km Offline Map
            SettingsSection(title = stringResource(R.string.map_section_title)) {
                val networkLabel = when (offlineMapState.networkState) {
                    MapNetworkState.ONLINE_WIFI -> "ONLINE · WI-FI"
                    MapNetworkState.ONLINE_CELLULAR -> "ONLINE · CELLULAR"
                    MapNetworkState.OFFLINE -> "OFFLINE"
                }
                val networkTint = when (offlineMapState.networkState) {
                    MapNetworkState.OFFLINE -> colors.danger
                    else -> Color(0xFF22C55E)
                }
                val downloadLabel = when (offlineMapState.downloadStatus) {
                    MapDownloadStatus.READY_OFFLINE -> stringResource(R.string.map_status_ready)
                    MapDownloadStatus.DOWNLOADING -> stringResource(R.string.map_status_syncing)
                    MapDownloadStatus.WAITING_FOR_GPS -> stringResource(R.string.map_status_waiting_gps)
                    MapDownloadStatus.WAITING_FOR_NETWORK -> stringResource(R.string.map_status_waiting_net)
                    MapDownloadStatus.NOT_DOWNLOADED -> stringResource(R.string.map_status_not_cached)
                    MapDownloadStatus.FAILED -> "RETRY"
                }
                val downloadTint = when (offlineMapState.downloadStatus) {
                    MapDownloadStatus.READY_OFFLINE -> Color(0xFF22C55E)
                    MapDownloadStatus.DOWNLOADING -> colors.accent
                    MapDownloadStatus.FAILED -> colors.danger
                    else -> colors.secondaryAccent
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (offlineMapState.isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = networkTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = networkLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = networkTint,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Surface(
                        color = downloadTint.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, downloadTint.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = downloadLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = downloadTint,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SatelliteAlt,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${offlineMapState.cachedTileCount} tiles · ${offlineMapState.cachedSizeMbText}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = colors.accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = if (offlineMapState.isDataSaverActive) {
                                    "SAVER · ${offlineMapState.sessionDataText}"
                                } else {
                                    "SESSION ${offlineMapState.sessionDataText}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (offlineMapState.centerLatitude != null && offlineMapState.centerLongitude != null) {
                            Text(
                                text = String.format(
                                    java.util.Locale.US,
                                    "%.3f, %.3f",
                                    offlineMapState.centerLatitude,
                                    offlineMapState.centerLongitude
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                            )
                        }
                    }
                }

                if (offlineMapState.downloadStatus == MapDownloadStatus.DOWNLOADING) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { offlineMapState.progressFraction },
                        color = colors.accent,
                        trackColor = colors.divider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = "${offlineMapState.downloadedTiles} / ${offlineMapState.totalTiles} satellite tiles (${(offlineMapState.progressFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                offlineMapState.errorMessage?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.danger),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                SettingsToggleRow(
                    title = stringResource(R.string.map_auto_download_title),
                    subtitle = stringResource(R.string.map_auto_download_desc),
                    checked = settings.autoDownloadOfflineMap,
                    onCheckedChange = onSetAutoDownloadOfflineMap,
                    testTag = "switch_auto_download_map"
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (offlineMapState.downloadStatus == MapDownloadStatus.DOWNLOADING) {
                        OutlinedButton(
                            onClick = onCancelMapDownload,
                            border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cancel_10km_map_button")
                        ) {
                            Text(
                                text = stringResource(R.string.map_cancel_cta),
                                color = colors.danger,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = onDownload10KmMap,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = if (colors.isDark) colors.background else Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("download_10km_map_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (offlineMapState.downloadStatus == MapDownloadStatus.READY_OFFLINE) {
                                    stringResource(R.string.map_redownload_10km_cta)
                                } else {
                                    stringResource(R.string.map_download_10km_cta)
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onClearMapCache,
                        enabled = offlineMapState.cachedTileCount > 0,
                        border = BorderStroke(1.dp, colors.divider),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("clear_10km_map_button")
                    ) {
                        Text(
                            text = stringResource(R.string.map_clear_cache_cta),
                            color = if (offlineMapState.cachedTileCount > 0) colors.primaryText else colors.secondaryText,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Data Management
            SettingsSection(title = stringResource(R.string.settings_section_data)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_total_sessions),
                        style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                    )
                    Surface(
                        color = colors.accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = totalSessionCount.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (colors.isDark) colors.accent else colors.primaryText
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = totalSessionCount > 0) { showClearHistoryDialog = true }
                        .padding(vertical = 6.dp)
                        .testTag("clear_history_button")
                ) {
                    Text(
                        text = stringResource(R.string.settings_clear_history),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = if (totalSessionCount > 0) colors.danger else colors.secondaryText.copy(alpha = 0.5f)
                        )
                    )
                    Text(
                        text = stringResource(R.string.settings_clear_history_desc),
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                    )
                }

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showResetSettingsDialog = true }
                        .padding(vertical = 6.dp)
                        .testTag("reset_settings_button")
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset_preferences),
                        style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                    )
                    Text(
                        text = stringResource(R.string.settings_reset_preferences_desc),
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                    )
                }

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showDeleteAllDataDialog = true }
                        .padding(vertical = 6.dp)
                        .testTag("delete_all_data_button")
                ) {
                    Text(
                        text = stringResource(R.string.settings_delete_all_data),
                        style = MaterialTheme.typography.titleMedium.copy(color = colors.danger)
                    )
                    Text(
                        text = stringResource(R.string.settings_delete_all_data_desc),
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                    )
                }
            }

            // Unique Home Screen Widgets Studio
            val widgetRequestedMsg = stringResource(R.string.widget_pin_requested)
            val widgetManualMsg = stringResource(R.string.widget_pin_manual)
            val widgetSnapshot = remember(
                allSessions,
                settings,
                healthConnectState,
                todayLocalHydrationMl,
                unlockedProWidgetIds
            ) {
                AthletimerWidgetCatalog.buildTelemetrySnapshot(
                    sessions = allSessions,
                    settings = settings,
                    healthState = healthConnectState,
                    localTodayHydrationMl = todayLocalHydrationMl,
                    unlockedProWidgetIds = unlockedProWidgetIds
                )
            }
            SettingsSection(title = stringResource(R.string.settings_section_widget)) {
                Text(
                    text = stringResource(R.string.widget_studio_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                StudioGroupHeader(
                    title = stringResource(R.string.widget_studio_free_group),
                    trailingBadge = stringResource(R.string.widget_free_badge)
                )

                WidgetStudioCard(
                    title = stringResource(R.string.widget_compact_name),
                    subtitle = stringResource(R.string.widget_description),
                    sizeLabel = stringResource(R.string.widget_size_4x2),
                    pinLabel = stringResource(R.string.widget_pin_cta),
                    onPinClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = AthletimerWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    testTag = "add_widget_button",
                    previewContent = {
                        StopwatchWidgetMiniPreview(
                            uiState = stopwatchState,
                            showCentiseconds = settings.showCentiseconds
                        )
                    }
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 14.dp))

                WidgetStudioCard(
                    title = stringResource(R.string.widget_telemetry_name),
                    subtitle = stringResource(R.string.widget_telemetry_description),
                    sizeLabel = stringResource(R.string.widget_size_4x2),
                    pinLabel = stringResource(R.string.widget_pin_cta),
                    onPinClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = LongRunTelemetryWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    testTag = "add_telemetry_widget_button",
                    previewContent = {
                        LiveRunWidgetMiniPreview(
                            uiState = stopwatchState,
                            gpsTelemetry = gpsTelemetry
                        )
                    }
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 14.dp))

                WidgetStudioCard(
                    title = stringResource(R.string.widget_pb_name),
                    subtitle = stringResource(R.string.widget_pb_description),
                    sizeLabel = stringResource(R.string.widget_size_4x2),
                    pinLabel = stringResource(R.string.widget_pin_cta),
                    onPinClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = PersonalBestWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    testTag = "add_pb_widget_button",
                    previewContent = {
                        TrophyBoardWidgetMiniPreview(
                            best100m = best100m,
                            best200m = best200m,
                            best400m = best400m,
                            longestRunSession = longestRunSession,
                            totalSessionCount = totalSessionCount,
                            showCentiseconds = settings.showCentiseconds
                        )
                    }
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 14.dp))

                WeeklyGoalFreeWidgetItem(
                    snapshot = widgetSnapshot,
                    onPinClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = WeeklyGoalWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    }
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 16.dp))

                ProWidgetsCatalogList(
                    snapshot = widgetSnapshot,
                    unlockedProWidgetIds = unlockedProWidgetIds,
                    adsUiState = adsUiState,
                    onWatchAdToUnlock = onWatchAdToUnlockWidget,
                    onPinWidget = { spec ->
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = spec.providerClass,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    }
                )
            }

            // Pro Tools & Ad-Free Focus Mode (Rewarded & Rewarded Interstitial Ads)
            SettingsSection(title = stringResource(R.string.settings_section_rewards)) {
                if (!adsUiState.isNetworkConnected) {
                    Surface(
                        color = colors.background,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .testTag("ads_offline_banner")
                    ) {
                        Text(
                            text = stringResource(R.string.ads_offline_notice),
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reward_focus_title),
                            style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                        )
                        Text(
                            text = if (isFocusModeActive) {
                                stringResource(R.string.reward_focus_active_desc, remainingFocusMinutes.coerceAtLeast(1))
                            } else {
                                stringResource(R.string.reward_focus_desc)
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                        )
                    }

                    if (isFocusModeActive) {
                        Surface(
                            color = colors.accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = stringResource(R.string.reward_focus_active_badge),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (colors.isDark) colors.accent else colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        val focusCtaText = when {
                            !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
                            adsUiState.rewardedInterstitialStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                            adsUiState.rewardedInterstitialStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                            else -> stringResource(R.string.reward_focus_cta)
                        }
                        OutlinedButton(
                            onClick = onActivateFocusMode,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("activate_focus_mode_button")
                        ) {
                            Text(
                                text = focusCtaText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reward_export_title),
                            style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                        )
                        Text(
                            text = if (proInsightsUnlocked) {
                                stringResource(R.string.reward_export_unlocked_desc)
                            } else {
                                stringResource(R.string.reward_export_desc)
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                        )
                    }

                    val exportCtaText = when {
                        proInsightsUnlocked -> stringResource(R.string.reward_export_share_cta)
                        !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
                        adsUiState.rewardedStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                        adsUiState.rewardedStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                        else -> stringResource(R.string.reward_export_cta)
                    }
                    OutlinedButton(
                        onClick = onUnlockOrExportCsv,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("settings_export_csv_button")
                    ) {
                        Text(
                            text = exportCtaText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // Connect Us
            SettingsSection(title = stringResource(R.string.settings_section_connect)) {
                ConnectLinkRow(
                    title = stringResource(R.string.connect_instagram_label),
                    subtitle = stringResource(R.string.connect_instagram_handle),
                    iconRes = R.drawable.ic_instagram_logo,
                    badgeBrush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFF58529),
                            Color(0xFFDD2A7B),
                            Color(0xFF8134AF),
                            Color(0xFF515BD4)
                        )
                    ),
                    onClick = {
                        openExternalLink(
                            context = context,
                            url = "https://www.instagram.com/adarshchaturvedi9_/",
                            fallbackError = openErrorMessage
                        )
                    },
                    testTag = "connect_instagram_button"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                ConnectLinkRow(
                    title = stringResource(R.string.connect_whatsapp_label),
                    subtitle = stringResource(R.string.connect_whatsapp_handle),
                    iconRes = R.drawable.ic_whatsapp_logo,
                    badgeBrush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF25D366),
                            Color(0xFF128C7E)
                        )
                    ),
                    onClick = {
                        openExternalLink(
                            context = context,
                            url = "https://wa.me/919993510672",
                            fallbackError = openErrorMessage
                        )
                    },
                    testTag = "connect_whatsapp_button"
                )
            }

            // About Athletimer
            SettingsSection(title = stringResource(R.string.settings_section_about)) {
                AboutInfoRow(
                    label = stringResource(R.string.about_version_label),
                    value = stringResource(
                        R.string.about_version_format,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                AboutInfoRow(label = stringResource(R.string.about_package_label), value = BuildConfig.APPLICATION_ID)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.about_designed_by),
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.secondaryAccent)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.about_privacy_statement),
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            openExternalLink(
                                context = context,
                                url = PRIVACY_POLICY_URL,
                                fallbackError = openErrorMessage
                            )
                        }
                        .padding(vertical = 6.dp)
                        .testTag("privacy_policy_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_privacy_policy),
                            style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_policy_desc),
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = stringResource(R.string.settings_privacy_policy),
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (adsUiState.isPrivacyOptionsRequired) {
                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenPrivacyOptions)
                            .padding(vertical = 6.dp)
                            .testTag("privacy_options_button"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_privacy_options),
                            style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_options_desc),
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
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
                    onClick = {
                        onClearAllHistory()
                        showClearHistoryDialog = false
                    },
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
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        )
    }

    if (showResetSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showResetSettingsDialog = false },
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
                    onClick = {
                        onResetSettings()
                        showResetSettingsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = if (colors.isDark) colors.background else Color.White
                    )
                ) {
                    Text(stringResource(R.string.action_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetSettingsDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        )
    }

    if (showDeleteAllDataDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDataDialog = false },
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
                    onClick = {
                        showDeleteAllDataDialog = false
                        onDeleteAllData()
                    },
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
                TextButton(onClick = { showDeleteAllDataDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAthletimerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                color = colors.secondaryAccent,
                letterSpacing = 1.4.sp
            )
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.divider)
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.maroonSurface.copy(alpha = if (colors.isDark) 0.14f else 0.03f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = LocalAthletimerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (colors.isDark) colors.background else Color.White,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.secondaryText,
                uncheckedTrackColor = colors.background,
                uncheckedBorderColor = colors.divider
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun <T> SegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    val colors = LocalAthletimerColors.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompactRow = maxWidth < 310.dp
        val labelSp = when {
            isCompactRow && options.size >= 4 -> 10.5.sp
            isCompactRow -> 11.5.sp
            options.size >= 4 -> 12.sp
            else -> 13.sp
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (isCompactRow) 6.dp else 8.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(value) }
                        .testTag("${tagPrefix}_${label.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) colors.accent else colors.background,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) colors.accent else colors.divider
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = when {
                                    isSelected && colors.isDark -> colors.background
                                    isSelected -> Color.White
                                    else -> colors.secondaryText
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = labelSp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectLinkRow(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    badgeBrush: Brush,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalAthletimerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBrush),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryAccent),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = title,
            tint = colors.secondaryText,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun openExternalLink(
    context: Context,
    url: String,
    fallbackError: String
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, fallbackError, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun WidgetStudioCard(
    title: String,
    subtitle: String,
    sizeLabel: String,
    pinLabel: String,
    onPinClick: () -> Unit,
    testTag: String,
    previewContent: @Composable () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPinClick)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        previewContent()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                    )
                    Surface(
                        color = colors.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = sizeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (colors.isDark) colors.accent else colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp
                            ),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            OutlinedButton(
                onClick = onPinClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircleOutline,
                    contentDescription = "$pinLabel $title",
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = pinLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun StopwatchWidgetMiniPreview(
    uiState: StopwatchUiState = StopwatchUiState(),
    showCentiseconds: Boolean = true
) {
    val dotColor = when (uiState.status) {
        StopwatchStatus.RUNNING -> Color(0xFF32D583)
        StopwatchStatus.PAUSED -> Color(0xFFF5A623)
        StopwatchStatus.COMPLETED -> Color(0xFFE85C75)
        StopwatchStatus.READY -> Color(0xFF9E737D)
    }
    val statusTextColor = when (uiState.status) {
        StopwatchStatus.RUNNING -> Color(0xFF5FE3A1)
        StopwatchStatus.PAUSED -> Color(0xFFF7C46C)
        StopwatchStatus.COMPLETED -> Color(0xFFF39CA9)
        StopwatchStatus.READY -> Color(0xFFD8BDC3)
    }
    val primaryActionText = when (uiState.status) {
        StopwatchStatus.RUNNING -> "PAUSE"
        StopwatchStatus.PAUSED -> "RESUME"
        StopwatchStatus.COMPLETED -> "NEW RUN"
        StopwatchStatus.READY -> "START RUN"
    }
    val showSecondaryStop = uiState.status == StopwatchStatus.RUNNING || uiState.status == StopwatchStatus.PAUSED

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFF5E2334)),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF2C0C16), Color(0xFF1C080E), Color(0xFF110408))
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF36131E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = Color(0xFFF3E5CF),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "ATHLETIMER",
                            color = Color(0xFFFBF7F0),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = uiState.status.name,
                                color = statusTextColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF7D1628),
                    border = BorderStroke(1.dp, Color(0xFFBA3B52))
                ) {
                    Text(
                        text = uiState.selectedDistance.code,
                        color = Color(0xFFFBF7F0),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF280C15),
                border = BorderStroke(1.dp, Color(0xFF612536))
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "TRACK CHRONOGRAPH",
                        color = Color(0xFF9E737D),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = TimeFormatter.formatStopwatch(uiState.elapsedMs, showCentiseconds),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 30.sp,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFFF8ECD9)
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFFDF5E8), Color(0xFFEAD3B3)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = primaryActionText,
                        color = Color(0xFF24090E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    )
                }
                if (showSecondaryStop) {
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFCC2E24), Color(0xFF9B1D16)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "STOP",
                            color = Color(0xFFFBF7F0),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRunWidgetMiniPreview(
    uiState: StopwatchUiState = StopwatchUiState(),
    gpsTelemetry: GpsRunTelemetry = GpsRunTelemetry()
) {
    val isLiveGpsStatus = uiState.status == StopwatchStatus.RUNNING || gpsTelemetry.hasFix
    val statusDotColor = when {
        uiState.status == StopwatchStatus.RUNNING && gpsTelemetry.hasFix -> Color(0xFF1E9E63)
        uiState.status == StopwatchStatus.RUNNING -> Color(0xFFD9822B)
        gpsTelemetry.hasFix -> Color(0xFF1E9E63)
        else -> Color(0xFF7A525B)
    }
    val statusTextColor = if (isLiveGpsStatus) Color(0xFF157F4D) else Color(0xFF7A525B)
    val statusLabel = when {
        uiState.status == StopwatchStatus.RUNNING && gpsTelemetry.hasFix -> "RUNNING · GPS LOCKED"
        uiState.status == StopwatchStatus.RUNNING -> "RUNNING · ACQUIRING GPS"
        uiState.status == StopwatchStatus.PAUSED -> "PAUSED · GPS STANDBY"
        gpsTelemetry.hasFix -> "READY · GPS LOCKED"
        gpsTelemetry.hasPermission -> "READY · GPS STANDBY"
        else -> "TAP TO ENABLE GPS"
    }
    val ctaLabel = when (uiState.status) {
        StopwatchStatus.RUNNING -> "PAUSE · STOP"
        StopwatchStatus.PAUSED -> "RESUME · STOP"
        StopwatchStatus.COMPLETED -> "NEW LONG RUN"
        StopwatchStatus.READY -> "START LONG RUN"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, Color(0xFF6E0F1F)),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFDF9), Color(0xFFF8F0E3), Color(0xFFEDE0CC))
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1E2CE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = Color(0xFF6E0F1F),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "ATHLETIMER · LIVE RUN",
                            color = Color(0xFF6E0F1F),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(statusDotColor)
                            )
                            Text(
                                text = statusLabel,
                                color = statusTextColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF7D1628)
                ) {
                    Text(
                        text = "+${gpsTelemetry.elevationGainMeters} m",
                        color = Color(0xFFFBF7F0),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniTelemetryCell(
                    label = "DISTANCE",
                    value = TimeFormatter.formatCentimeterDistance(gpsTelemetry.exactDistanceCm),
                    subValue = TimeFormatter.formatKilometers(gpsTelemetry.exactMeters),
                    subColor = Color(0xFF8A1529),
                    modifier = Modifier.weight(1.2f)
                )
                MiniTelemetryCell(
                    label = "AVG PACE",
                    value = TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm),
                    subValue = "/km",
                    subColor = Color(0xFF7A525B),
                    modifier = Modifier.weight(0.95f)
                )
                MiniTelemetryCell(
                    label = "DURATION",
                    value = TimeFormatter.formatDurationCompact(uiState.elapsedMs),
                    subValue = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f),
                    subColor = Color(0xFF7A525B),
                    valueColor = Color(0xFF6E0F1F),
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF881529), Color(0xFF5A0B18)))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ctaLabel,
                    color = Color(0xFFFBF7F0),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
            }
        }
    }
}

@Composable
private fun MiniTelemetryCell(
    label: String,
    value: String,
    subValue: String,
    subColor: Color,
    modifier: Modifier = Modifier,
    valueColor: Color = Color(0xFF24090E)
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFFFCF7),
        border = BorderStroke(1.dp, Color(0xFFDDC8AE))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(Color(0xFF84182B))
            )
            Text(
                text = label,
                color = Color(0xFF7A525B),
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = subValue,
                color = subColor,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TrophyBoardWidgetMiniPreview(
    best100m: StopwatchSession? = null,
    best200m: StopwatchSession? = null,
    best400m: StopwatchSession? = null,
    longestRunSession: StopwatchSession? = null,
    totalSessionCount: Int = 0,
    showCentiseconds: Boolean = true
) {
    val sessionsSubtitle = if (totalSessionCount > 0) {
        "$totalSessionCount RECORDED SESSIONS"
    } else {
        "NO SESSIONS RECORDED YET"
    }
    val pb100Text = best100m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: "--:--"
    val pb200Text = best200m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: "--:--"
    val pb400Text = best400m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: "--:--"
    val longestMeters = longestRunSession?.let {
        it.distanceMeters.coerceAtLeast((it.effectiveDistanceCm / 100L).toInt())
    } ?: 0
    val longestText = TimeFormatter.formatExactMeters(longestMeters)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFFE3CEAE)),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF7C1325), Color(0xFF490B17), Color(0xFF1D060C))
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF36131E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFF3E5CF),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "TROPHY BOARD",
                            color = Color(0xFFF8ECD9),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = sessionsSubtitle,
                            color = Color(0xFFD8BDC3),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFFDF5E8), Color(0xFFEAD3B3))))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "START RUN",
                        color = Color(0xFF24090E),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MiniPbCell(label = "100M PB", value = pb100Text, modifier = Modifier.weight(1f))
                MiniPbCell(label = "200M PB", value = pb200Text, modifier = Modifier.weight(1f))
                MiniPbCell(label = "400M PB", value = pb400Text, modifier = Modifier.weight(1f))
                MiniPbCell(
                    label = "LONGEST",
                    value = longestText,
                    labelColor = Color(0xFFF8ECD9),
                    valueColor = Color(0xFFF8ECD9),
                    modifier = Modifier.weight(1.15f)
                )
            }
        }
    }
}

@Composable
private fun MiniPbCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    labelColor: Color = Color(0xFFE8899B),
    valueColor: Color = Color(0xFFFBF7F0)
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF280C15),
        border = BorderStroke(1.dp, Color(0xFF612536))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(14.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(Color(0xFFE85C75))
            )
            Text(
                text = label,
                color = labelColor,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private fun requestHomeWidgetPin(
    context: Context,
    providerClass: Class<*>,
    requestedMsg: String,
    manualMsg: String
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, providerClass)
        if (manager.isRequestPinAppWidgetSupported) {
            val accepted = manager.requestPinAppWidget(provider, null, null)
            Toast.makeText(
                context,
                if (accepted) requestedMsg else manualMsg,
                Toast.LENGTH_SHORT
            ).show()
            return
        }
    }
    Toast.makeText(context, manualMsg, Toast.LENGTH_LONG).show()
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String
) {
    val colors = LocalAthletimerColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(color = colors.primaryText)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = colors.secondaryText,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

@Composable
private fun HealthMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        color = colors.background,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp
                ),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
