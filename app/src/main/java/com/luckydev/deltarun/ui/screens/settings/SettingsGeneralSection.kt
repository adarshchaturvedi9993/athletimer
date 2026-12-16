package com.luckydev.deltarun.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.ThemeMode
import com.luckydev.deltarun.engine.SprintStartSequenceController
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun SettingsAppearanceSection(
    themeMode: ThemeMode,
    onSetThemeMode: (ThemeMode) -> Unit
) {
    val colors = LocalDeltaRunColors.current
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
    onSetAutoPauseEnabled: (Boolean) -> Unit,
    onSetWarmUpGuideEnabled: (Boolean) -> Unit = {},
    onSetCoolDownGuideEnabled: (Boolean) -> Unit = {}
) {
    val colors = LocalDeltaRunColors.current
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
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_volume_controls),
            subtitle = stringResource(R.string.settings_volume_controls_desc),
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
            Column {
                HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.settings_volume_music_title),
                    subtitle = stringResource(R.string.settings_volume_music_desc),
                    checked = settings.volumeAllowWhenMusicPlaying,
                    onCheckedChange = onSetVolumeAllowWhenMusicPlaying,
                    testTag = "switch_volume_music"
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_stop_confirmation),
            subtitle = stringResource(R.string.settings_stop_confirmation_desc),
            checked = settings.stopConfirmation,
            onCheckedChange = onSetStopConfirmation,
            testTag = "switch_stop_confirmation"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_keep_awake),
            subtitle = stringResource(R.string.settings_keep_awake_desc),
            checked = settings.keepScreenAwake,
            onCheckedChange = onSetKeepScreenAwake,
            testTag = "switch_keep_awake"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_auto_pause),
            subtitle = stringResource(R.string.settings_auto_pause_desc),
            checked = settings.autoPauseEnabled,
            onCheckedChange = onSetAutoPauseEnabled,
            testTag = "switch_auto_pause"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_start_sequence_title),
            subtitle = stringResource(R.string.settings_start_sequence_desc),
            checked = settings.sprintStartSequenceEnabled,
            onCheckedChange = onSetSprintStartSequenceEnabled,
            testTag = "switch_sprint_start_sequence"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        MarksPauseStepperRow(
            pauseSeconds = settings.sprintStartMarksPauseSec,
            onDecrease = {
                onSetSprintStartMarksPauseSec(settings.sprintStartMarksPauseSec - 1)
            },
            onIncrease = {
                onSetSprintStartMarksPauseSec(settings.sprintStartMarksPauseSec + 1)
            }
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_warm_up_guide),
            subtitle = stringResource(R.string.settings_warm_up_guide_desc),
            checked = settings.warmUpGuideEnabled,
            onCheckedChange = onSetWarmUpGuideEnabled,
            testTag = "switch_warm_up_guide"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_cool_down_guide),
            subtitle = stringResource(R.string.settings_cool_down_guide_desc),
            checked = settings.coolDownGuideEnabled,
            onCheckedChange = onSetCoolDownGuideEnabled,
            testTag = "switch_cool_down_guide"
        )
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
            .minimumInteractiveComponentSize()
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
                text = stringResource(R.string.settings_marks_pause_title),
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Text(
                text = stringResource(R.string.settings_marks_pause_desc),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_marks_pause_value_format, pauseSeconds),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        color = colors.primaryText
                    ),
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 6.dp)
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

@Composable
internal fun SettingsDisplayFeedbackSection(
    settings: AppSettings,
    onSetShowCentiseconds: (Boolean) -> Unit,
    onSetHapticFeedbackEnabled: (Boolean) -> Unit,
    onSetAnimationsEnabled: (Boolean) -> Unit = {}
) {
    val colors = LocalDeltaRunColors.current
    SettingsSection(title = stringResource(R.string.settings_section_display)) {
        SettingsToggleRow(
            title = stringResource(R.string.settings_show_hundredths),
            subtitle = stringResource(R.string.settings_show_hundredths_desc),
            checked = settings.showCentiseconds,
            onCheckedChange = onSetShowCentiseconds,
            testTag = "switch_show_centiseconds"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_haptics),
            subtitle = stringResource(R.string.settings_haptics_desc),
            checked = settings.hapticFeedbackEnabled,
            onCheckedChange = onSetHapticFeedbackEnabled,
            testTag = "switch_haptics"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_animation),
            subtitle = stringResource(R.string.settings_animation_desc),
            checked = settings.animationsEnabled,
            onCheckedChange = onSetAnimationsEnabled,
            testTag = "switch_animations"
        )
    }
}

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
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = totalSessionCount.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontFeatureSettings = "tnum",
                        color = if (colors.isDark) colors.accent else colors.primaryText
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

        DataActionRow(
            icon = Icons.Filled.Route,
            title = stringResource(R.string.settings_export_gpx),
            subtitle = stringResource(R.string.settings_export_gpx_desc),
            onClick = onRequestExportGpx,
            testTag = "export_gpx_button"
        )

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

        DataActionRow(
            icon = Icons.Filled.TableView,
            title = stringResource(R.string.settings_export_csv),
            subtitle = stringResource(R.string.settings_export_csv_desc),
            onClick = onRequestExportCsv,
            testTag = "export_csv_saf_button"
        )

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

        DataActionRow(
            icon = Icons.Filled.CloudUpload,
            title = stringResource(R.string.settings_backup_all_data),
            subtitle = stringResource(R.string.settings_backup_all_data_desc),
            onClick = onRequestBackupAll,
            testTag = "backup_all_data_button"
        )

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

        DataActionRow(
            icon = Icons.Filled.Restore,
            title = stringResource(R.string.settings_restore_from_backup),
            subtitle = stringResource(R.string.settings_restore_from_backup_desc),
            onClick = onRequestRestoreFromBackup,
            testTag = "restore_from_backup_button"
        )

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = totalSessionCount > 0, onClick = onRequestClearHistory)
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

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRequestResetSettings)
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

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRequestDeleteAllData)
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
}

@Composable
private fun DataActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = title,
            tint = colors.secondaryText,
            modifier = Modifier.size(20.dp)
        )
    }
}
