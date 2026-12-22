package com.virgees.deltarun.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.TickVolume

/**
 * Matches 22_settings.png SOUND EFFECTS card: title inside card,
 * RUN & COMPLETION SFX toggle, and LOW / MEDIUM / HIGH segmented selector.
 * (Spoken Voice Coach toggle sits in DISPLAY & FEEDBACK card, matching screenshot.)
 */
@Composable
internal fun SettingsAudioVoiceSection(
    settings: AppSettings,
    onSetTickSoundEnabled: (Boolean) -> Unit,
    @Suppress("UNUSED_PARAMETER") onSetVoiceCoachEnabled: (Boolean) -> Unit,
    onSetTickVolume: (TickVolume) -> Unit
) {
    SettingsSection(title = stringResource(R.string.settings_section_sound)) {
        SettingsToggleRow(
            title = stringResource(R.string.settings_tick_sound),
            subtitle = stringResource(R.string.settings_tick_sound_desc),
            checked = settings.tickSoundEnabled,
            onCheckedChange = onSetTickSoundEnabled,
            testTag = "switch_tick_sound"
        )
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
