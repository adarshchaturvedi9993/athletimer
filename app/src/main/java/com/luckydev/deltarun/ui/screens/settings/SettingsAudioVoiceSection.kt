package com.luckydev.deltarun.ui.screens.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.TickVolume
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun SettingsAudioVoiceSection(
    settings: AppSettings,
    onSetTickSoundEnabled: (Boolean) -> Unit,
    onSetVoiceCoachEnabled: (Boolean) -> Unit,
    onSetTickVolume: (TickVolume) -> Unit
) {
    val colors = LocalDeltaRunColors.current
    SettingsSection(title = stringResource(R.string.settings_section_sound)) {
        SettingsToggleRow(
            title = stringResource(R.string.settings_tick_sound),
            subtitle = stringResource(R.string.settings_tick_sound_desc),
            checked = settings.tickSoundEnabled,
            onCheckedChange = onSetTickSoundEnabled,
            testTag = "switch_tick_sound"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        SettingsToggleRow(
            title = stringResource(R.string.settings_voice_coach),
            subtitle = stringResource(R.string.settings_voice_coach_desc),
            checked = settings.voiceCoachEnabled,
            onCheckedChange = onSetVoiceCoachEnabled,
            testTag = "switch_voice_coach"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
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
}
