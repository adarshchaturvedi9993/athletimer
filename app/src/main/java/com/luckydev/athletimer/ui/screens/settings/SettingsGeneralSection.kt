package com.luckydev.athletimer.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

@Composable
internal fun SettingsAppearanceSection(
    themeMode: ThemeMode,
    onSetThemeMode: (ThemeMode) -> Unit
) {
    val colors = LocalAthletimerColors.current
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
    onSetVolumeControlsEnabled: (Boolean) -> Unit,
    onSetStopConfirmation: (Boolean) -> Unit,
    onSetKeepScreenAwake: (Boolean) -> Unit,
    onSetAutoPauseEnabled: (Boolean) -> Unit,
    onSetWarmUpGuideEnabled: (Boolean) -> Unit,
    onSetCoolDownGuideEnabled: (Boolean) -> Unit
) {
    val colors = LocalAthletimerColors.current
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
}

@Composable
internal fun SettingsDisplayFeedbackSection(
    settings: AppSettings,
    onSetShowCentiseconds: (Boolean) -> Unit,
    onSetAnimationsEnabled: (Boolean) -> Unit,
    onSetHapticFeedbackEnabled: (Boolean) -> Unit
) {
    val colors = LocalAthletimerColors.current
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
}

@Composable
internal fun SettingsDataManagementSection(
    totalSessionCount: Int,
    onRequestClearHistory: () -> Unit,
    onRequestResetSettings: () -> Unit,
    onRequestDeleteAllData: () -> Unit
) {
    val colors = LocalAthletimerColors.current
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

        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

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

        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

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
