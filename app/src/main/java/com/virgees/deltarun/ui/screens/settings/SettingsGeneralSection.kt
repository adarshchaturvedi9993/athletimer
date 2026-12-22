package com.virgees.deltarun.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.ThemeMode
import com.virgees.deltarun.engine.SprintStartSequenceController
import com.virgees.deltarun.ui.components.ReferenceBadgeBgDark
import com.virgees.deltarun.ui.components.ReferenceBadgeBorderDark
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnDark
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily

private val CoralDangerFill = Color(0xFFDF4759)

@Composable
internal fun SettingsAppearanceSection(
    themeMode: ThemeMode,
    onSetThemeMode: (ThemeMode) -> Unit
) {
    SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
        SegmentedSelector(
            options = listOf(
                ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                ThemeMode.DARK to stringResource(R.string.theme_dark),
                ThemeMode.LIGHT to stringResource(R.string.theme_light)
            ),
            selected = themeMode,
            onSelect = onSetThemeMode,
            tagPrefix = "theme_option"
        )
    }
}

@Composable
internal fun SettingsStopwatchControlsSection(
    settings: AppSettings,
    onSetDefaultDistance: (SprintDistance) -> Unit,
    onSetSprintStartSequenceEnabled: (Boolean) -> Unit,
    onSetSprintStartMarksPauseSec: (Int) -> Unit,
    onSetVolumeControlsEnabled: (Boolean) -> Unit,
    onSetVolumeAllowWhenMusicPlaying: (Boolean) -> Unit,
    onSetStopConfirmation: (Boolean) -> Unit,
    onSetKeepScreenAwake: (Boolean) -> Unit,
    onSetAutoPauseEnabled: (Boolean) -> Unit
) {
    val colors = LocalDeltaRunColors.current
    var showDistancePicker by remember { mutableStateOf(false) }

    SettingsSection(title = stringResource(R.string.settings_section_stopwatch)) {
        // Default Sprint Distance row with compact pill (100M) matching 22_settings.png
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable { showDistancePicker = !showDistancePicker },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.settings_default_distance).uppercase(),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    letterSpacing = 0.6.sp
                )
            )
            Surface(
                color = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle,
                shape = CircleShape,
                border = BorderStroke(
                    0.75.dp,
                    if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { showDistancePicker = !showDistancePicker }
                    .testTag("default_distance_pill")
            ) {
                Text(
                    text = settings.defaultDistance.code.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 0.5.sp,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = showDistancePicker,
            enter = fadeIn(tween(160)) + expandVertically(tween(180)),
            exit = fadeOut(tween(130)) + shrinkVertically(tween(160))
        ) {
            SegmentedSelector(
                options = listOf(
                    SprintDistance.D100M to SprintDistance.D100M.code,
                    SprintDistance.D200M to SprintDistance.D200M.code,
                    SprintDistance.D400M to SprintDistance.D400M.code,
                    SprintDistance.LONG_RUN to SprintDistance.LONG_RUN.code
                ),
                selected = settings.defaultDistance,
                onSelect = {
                    onSetDefaultDistance(it)
                    showDistancePicker = false
                },
                tagPrefix = "default_distance"
            )
        }

        SettingsToggleRow(
            title = stringResource(R.string.settings_volume_controls),
            checked = settings.volumeControlsEnabled,
            onCheckedChange = onSetVolumeControlsEnabled,
            testTag = "switch_volume_controls"
        )
        AnimatedVisibility(
            visible = settings.volumeControlsEnabled,
            enter = fadeIn(tween(if (settings.animationsEnabled) 180 else 0)) +
                expandVertically(tween(if (settings.animationsEnabled) 200 else 0)),
            exit = fadeOut(tween(if (settings.animationsEnabled) 150 else 0)) +
                shrinkVertically(tween(if (settings.animationsEnabled) 180 else 0))
        ) {
            SettingsToggleRow(
                title = stringResource(R.string.settings_volume_music_title),
                checked = settings.volumeAllowWhenMusicPlaying,
                onCheckedChange = onSetVolumeAllowWhenMusicPlaying,
                testTag = "switch_volume_music"
            )
        }
        SettingsToggleRow(
            title = stringResource(R.string.settings_stop_confirmation),
            checked = settings.stopConfirmation,
            onCheckedChange = onSetStopConfirmation,
            testTag = "switch_stop_confirmation"
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_keep_awake),
            checked = settings.keepScreenAwake,
            onCheckedChange = onSetKeepScreenAwake,
            testTag = "switch_keep_awake"
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_auto_pause),
            checked = settings.autoPauseEnabled,
            onCheckedChange = onSetAutoPauseEnabled,
            testTag = "switch_auto_pause"
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_start_sequence_title),
            checked = settings.sprintStartSequenceEnabled,
            onCheckedChange = onSetSprintStartSequenceEnabled,
            testTag = "switch_sprint_start_sequence"
        )
        AnimatedVisibility(
            visible = settings.sprintStartSequenceEnabled,
            enter = fadeIn(tween(if (settings.animationsEnabled) 180 else 0)) +
                expandVertically(tween(if (settings.animationsEnabled) 200 else 0)),
            exit = fadeOut(tween(if (settings.animationsEnabled) 150 else 0)) +
                shrinkVertically(tween(if (settings.animationsEnabled) 180 else 0))
        ) {
            MarksPauseStepperRow(
                pauseSeconds = settings.sprintStartMarksPauseSec,
                onDecrease = {
                    onSetSprintStartMarksPauseSec(settings.sprintStartMarksPauseSec - 1)
                },
                onIncrease = {
                    onSetSprintStartMarksPauseSec(settings.sprintStartMarksPauseSec + 1)
                }
            )
        }
    }
}

@Composable
private fun MarksPauseStepperRow(
    pauseSeconds: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val canDecrease = pauseSeconds > SprintStartSequenceController.MIN_MARKS_PAUSE_SEC
    val canIncrease = pauseSeconds < SprintStartSequenceController.MAX_MARKS_PAUSE_SEC
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.settings_marks_pause_title).uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = RobotoCondensedFontFamily,
                color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 0.5.sp
            ),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onDecrease,
                enabled = canDecrease,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("marks_pause_decrease_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = stringResource(R.string.settings_marks_pause_decrease_desc),
                    tint = if (canDecrease) colors.primaryText else colors.secondaryText.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Surface(
                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                shape = CircleShape,
                border = BorderStroke(
                    0.75.dp,
                    if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                )
            ) {
                Text(
                    text = stringResource(R.string.settings_marks_pause_value_format, pauseSeconds),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        color = colors.primaryText
                    ),
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("marks_pause_value")
                )
            }
            IconButton(
                onClick = onIncrease,
                enabled = canIncrease,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("marks_pause_increase_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.settings_marks_pause_increase_desc),
                    tint = if (canIncrease) colors.primaryText else colors.secondaryText.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Matches 22_settings.png DISPLAY & FEEDBACK card:
 * SHOW CENTISECONDS, STOPWATCH ANIMATIONS, HAPTIC FEEDBACK,
 * LONG RUN 5-STRETCH WARM-UP, SPOKEN VOICE COACH, 10-MIN COOL-DOWN.
 */
@Composable
internal fun SettingsDisplayFeedbackSection(
    settings: AppSettings,
    onSetShowCentiseconds: (Boolean) -> Unit,
    onSetHapticFeedbackEnabled: (Boolean) -> Unit,
    onSetAnimationsEnabled: (Boolean) -> Unit = {},
    onSetWarmUpGuideEnabled: (Boolean) -> Unit = {},
    onSetVoiceCoachEnabled: (Boolean) -> Unit = {},
    onSetCoolDownGuideEnabled: (Boolean) -> Unit = {}
) {
    SettingsSection(title = stringResource(R.string.settings_section_display)) {
        SettingsToggleRow(
            title = stringResource(R.string.settings_show_hundredths),
            checked = settings.showCentiseconds,
            onCheckedChange = onSetShowCentiseconds,
            testTag = "switch_show_centiseconds"
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_animation),
            checked = settings.animationsEnabled,
            onCheckedChange = onSetAnimationsEnabled,
            testTag = "switch_animations"
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_haptics),
            checked = settings.hapticFeedbackEnabled,
            onCheckedChange = onSetHapticFeedbackEnabled,
            testTag = "switch_haptics"
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_warm_up_guide),
            checked = settings.warmUpGuideEnabled,
            onCheckedChange = onSetWarmUpGuideEnabled,
            testTag = "switch_warm_up_guide"
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_voice_coach),
            checked = settings.voiceCoachEnabled,
            onCheckedChange = onSetVoiceCoachEnabled,
            testTag = "switch_voice_coach"
        )
        SettingsToggleRow(
            title = stringResource(R.string.settings_cool_down_guide),
            checked = settings.coolDownGuideEnabled,
            onCheckedChange = onSetCoolDownGuideEnabled,
            testTag = "switch_cool_down_guide"
        )
    }
}

/**
 * Matches 22_settings.png DATA card:
 * Header: DATA (left) | TOTAL RECORDED SESSIONS: X (right)
 * 2x2 pill buttons + CLEAR ALL HISTORY + RESET APP SETTINGS + bright coral-red DELETE ALL MY DATA.
 */
@Composable
internal fun SettingsDataManagementSection(
    totalSessionCount: Int,
    onRequestExportGpx: () -> Unit = {},
    onRequestExportCsv: () -> Unit = {},
    onRequestBackupAll: () -> Unit = {},
    onRequestRestoreFromBackup: () -> Unit = {},
    onRequestClearHistory: () -> Unit,
    onRequestResetSettings: () -> Unit,
    onRequestDeleteAllData: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    SettingsSection(
        title = stringResource(R.string.settings_section_data),
        trailingContent = {
            Text(
                text = "${stringResource(R.string.settings_total_sessions).uppercase()}: $totalSessionCount",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DataPillButton(
                    label = stringResource(R.string.settings_export_gpx),
                    onClick = onRequestExportGpx,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_gpx_button")
                )
                DataPillButton(
                    label = stringResource(R.string.settings_export_csv),
                    onClick = onRequestExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_csv_saf_button")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DataPillButton(
                    label = stringResource(R.string.settings_backup_all_data),
                    onClick = onRequestBackupAll,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("backup_all_data_button")
                )
                DataPillButton(
                    label = stringResource(R.string.settings_restore_from_backup),
                    onClick = onRequestRestoreFromBackup,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("restore_from_backup_button")
                )
            }

            Spacer(modifier = Modifier.height(1.dp))

            DataPillButton(
                label = stringResource(R.string.settings_clear_history),
                enabled = totalSessionCount > 0,
                inset = true,
                onClick = onRequestClearHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_history_button")
            )

            DataPillButton(
                label = stringResource(R.string.settings_reset_preferences),
                inset = true,
                onClick = onRequestResetSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_settings_button")
            )

            Spacer(modifier = Modifier.height(1.dp))

            Surface(
                onClick = onRequestDeleteAllData,
                shape = CircleShape,
                color = if (colors.isDark) CoralDangerFill else colors.danger,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("delete_all_data_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_delete_all_data).uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.8.sp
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
private fun DataPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    inset: Boolean = false
) {
    val colors = LocalDeltaRunColors.current
    val container = when {
        inset && colors.isDark -> ReferenceInsetFillDark
        inset -> colors.cardBackground
        colors.isDark -> ReferenceSecondaryBtnDark
        else -> colors.surfaceSubtle
    }
    val border = when {
        inset && colors.isDark -> ReferenceInsetBorderDark
        inset -> colors.hairline
        colors.isDark -> ReferenceSecondaryBtnBorderDark
        else -> colors.hairline
    }
    val textColor = when {
        !enabled -> (if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText).copy(alpha = 0.45f)
        colors.isDark -> Color(0xFFF6ECE8)
        else -> colors.primaryText
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = container,
        border = BorderStroke(1.dp, border),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    fontSize = 11.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
