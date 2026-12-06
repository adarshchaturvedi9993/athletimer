package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ads.AdLoadStatus
import com.example.ads.AdsUiState
import com.example.domain.model.AppSettings
import com.example.domain.model.SprintDistance
import com.example.domain.model.ThemeMode
import com.example.domain.model.TickVolume
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors
import com.example.widget.AthletimerWidgetProvider
import com.example.widget.LongRunTelemetryWidgetProvider
import com.example.widget.PersonalBestWidgetProvider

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
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val context = LocalContext.current
    val openErrorMessage = stringResource(R.string.connect_open_error)
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showResetSettingsDialog by remember { mutableStateOf(false) }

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
            }

            // Unique Home Screen Widgets Studio
            val widgetRequestedMsg = stringResource(R.string.widget_pin_requested)
            val widgetManualMsg = stringResource(R.string.widget_pin_manual)
            SettingsSection(title = stringResource(R.string.settings_section_widget)) {
                WidgetGalleryRow(
                    title = stringResource(R.string.widget_compact_name),
                    subtitle = stringResource(R.string.widget_description),
                    icon = Icons.Filled.Timer,
                    swatchColors = listOf(Color(0xFF240B12), Color(0xFFF3E5CF)),
                    onPinClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = AthletimerWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    testTag = "add_widget_button"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                WidgetGalleryRow(
                    title = stringResource(R.string.widget_telemetry_name),
                    subtitle = stringResource(R.string.widget_telemetry_description),
                    icon = Icons.Filled.DirectionsRun,
                    swatchColors = listOf(Color(0xFFFAF4EA), Color(0xFF6E0F1F)),
                    onPinClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = LongRunTelemetryWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    testTag = "add_telemetry_widget_button"
                )

                HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

                WidgetGalleryRow(
                    title = stringResource(R.string.widget_pb_name),
                    subtitle = stringResource(R.string.widget_pb_description),
                    icon = Icons.Filled.EmojiEvents,
                    swatchColors = listOf(Color(0xFF6E0F1F), Color(0xFF2B0B13)),
                    onPinClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = PersonalBestWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    testTag = "add_pb_widget_button"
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
                modifier = Modifier.padding(16.dp),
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            fontSize = if (options.size >= 4) 12.sp else 13.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
private fun WidgetGalleryRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    swatchColors: List<Color>,
    onPinClick: () -> Unit,
    testTag: String
) {
    val colors = LocalAthletimerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onPinClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(swatchColors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (swatchColors.first() == Color(0xFFFAF4EA)) Color(0xFF6E0F1F) else Color(0xFFF3E5CF),
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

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
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        OutlinedButton(
            onClick = onPinClick,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f))
        ) {
            Icon(
                imageVector = Icons.Filled.AddCircleOutline,
                contentDescription = "Pin $title",
                tint = colors.accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Pin",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colors.accent,
                    fontWeight = FontWeight.Bold
                )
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
