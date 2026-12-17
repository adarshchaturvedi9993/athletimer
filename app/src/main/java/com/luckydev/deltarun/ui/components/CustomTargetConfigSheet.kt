package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTargetConfigModalSheet(
    initialCustomMeters: Int,
    initialCustomTargetTimeSeconds: Int,
    initialCustomGpsEnabled: Boolean = true,
    onConfirmCustomRun: (targetMeters: Int, useGps: Boolean, targetTimeSeconds: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        contentColor = colors.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            CustomTargetBuilderCard(
                initialCustomMeters = initialCustomMeters,
                initialCustomTargetTimeSeconds = initialCustomTargetTimeSeconds,
                initialCustomGpsEnabled = initialCustomGpsEnabled,
                onConfirmCustomRun = onConfirmCustomRun
            )
        }
    }
}

/**
 * Target Run setup with preset distance & time chips, custom distance/time, and GPS toggle.
 */
@Composable
fun CustomTargetBuilderCard(
    initialCustomMeters: Int,
    initialCustomTargetTimeSeconds: Int,
    initialCustomGpsEnabled: Boolean = true,
    onConfirmCustomRun: (targetMeters: Int, useGps: Boolean, targetTimeSeconds: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    var customInputText by remember(initialCustomMeters) {
        mutableStateOf(if (initialCustomMeters > 0) initialCustomMeters.toString() else "")
    }
    var useGps by remember(initialCustomGpsEnabled) {
        mutableStateOf(initialCustomGpsEnabled)
    }
    var targetMinText by remember(initialCustomTargetTimeSeconds) {
        mutableStateOf(
            if (initialCustomTargetTimeSeconds > 0) (initialCustomTargetTimeSeconds / 60).toString() else ""
        )
    }
    var targetSecText by remember(initialCustomTargetTimeSeconds) {
        mutableStateOf(
            if (initialCustomTargetTimeSeconds > 0) {
                String.format(Locale.US, "%02d", initialCustomTargetTimeSeconds % 60)
            } else {
                ""
            }
        )
    }

    val parsedMeters = if (customInputText.isBlank()) {
        0
    } else {
        (customInputText.toIntOrNull() ?: 0).coerceIn(0, 100_000)
    }
    val parsedMinutes = (targetMinText.toIntOrNull() ?: 0).coerceIn(0, 999)
    val parsedSeconds = (targetSecText.toIntOrNull() ?: 0).coerceIn(0, 59)
    val parsedTargetSeconds = if (targetMinText.isBlank() && targetSecText.isBlank()) {
        0
    } else {
        (parsedMinutes * 60 + parsedSeconds).coerceIn(0, 86_400)
    }
    val isGoalValid = parsedMeters >= 1 || parsedTargetSeconds >= 1
    val previewTargetPaceSecPerKm = if (parsedMeters > 0 && parsedTargetSeconds > 0) {
        ((parsedTargetSeconds * 1000.0) / parsedMeters).roundToInt().coerceIn(60, 3599)
    } else {
        0
    }

    androidx.compose.foundation.BorderStroke(0.5.dp, colors.hairline).let { hairlineBorder ->
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceSubtle,
            border = hairlineBorder
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.custom_run_screen_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                // 1-Tap Distance Presets
                val preset400m = stringResource(R.string.custom_preset_400m)
                val preset800m = stringResource(R.string.custom_preset_800m)
                val preset1k = stringResource(R.string.custom_preset_1k)
                val preset5k = stringResource(R.string.custom_preset_5k)
                val preset10k = stringResource(R.string.custom_preset_10k)
                val presets = remember(preset400m, preset800m, preset1k, preset5k, preset10k) {
                    listOf(
                        400 to preset400m,
                        800 to preset800m,
                        1000 to preset1k,
                        5000 to preset5k,
                        10_000 to preset10k
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (meters, label) ->
                        val isSelected = parsedMeters == meters
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) colors.accent else colors.cardBackground,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { customInputText = meters.toString() }
                                .testTag("custom_preset_${meters}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (isSelected) colors.onAccent else colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customInputText,
                    onValueChange = { text ->
                        customInputText = text.filter { it.isDigit() }.take(6)
                    },
                    label = { Text(stringResource(R.string.custom_meters_label)) },
                    placeholder = { Text(stringResource(R.string.custom_meters_placeholder)) },
                    suffix = { Text(stringResource(R.string.unit_meters_short)) },
                    trailingIcon = if (customInputText.isNotBlank() && parsedTargetSeconds > 0) {
                        {
                            TextButton(
                                onClick = { customInputText = "" },
                                modifier = Modifier.testTag("custom_clear_distance_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.custom_target_clear),
                                    color = colors.secondaryText,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.divider,
                        focusedLabelColor = colors.accent,
                        unfocusedLabelColor = colors.secondaryText,
                        focusedTextColor = colors.primaryText,
                        unfocusedTextColor = colors.primaryText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_meters_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.custom_target_time_label),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (parsedTargetSeconds > 0 && parsedMeters > 0) {
                            TextButton(
                                onClick = {
                                    targetMinText = ""
                                    targetSecText = ""
                                },
                                modifier = Modifier.testTag("custom_clear_time_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.custom_target_clear),
                                    color = colors.secondaryText,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    // 1-Tap Target Time Presets
                    val preset3m = stringResource(R.string.custom_time_preset_3m)
                    val preset5m = stringResource(R.string.custom_time_preset_5m)
                    val preset10m = stringResource(R.string.custom_time_preset_10m)
                    val preset15m = stringResource(R.string.custom_time_preset_15m)
                    val preset30m = stringResource(R.string.custom_time_preset_30m)
                    val timePresets = remember(preset3m, preset5m, preset10m, preset15m, preset30m) {
                        listOf(
                            180 to preset3m,
                            300 to preset5m,
                            600 to preset10m,
                            900 to preset15m,
                            1800 to preset30m
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timePresets.forEach { (sec, label) ->
                            val isSelected = parsedTargetSeconds == sec
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) colors.accent else colors.cardBackground,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        targetMinText = (sec / 60).toString()
                                        targetSecText = String.format(Locale.US, "%02d", sec % 60)
                                    }
                                    .testTag("custom_time_preset_${sec}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (isSelected) colors.onAccent else colors.primaryText,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = targetMinText,
                            onValueChange = { text ->
                                targetMinText = text.filter { it.isDigit() }.take(3)
                            },
                            label = { Text(stringResource(R.string.custom_target_minutes_label)) },
                            placeholder = { Text(stringResource(R.string.custom_target_time_default_min)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.divider,
                                focusedLabelColor = colors.accent,
                                unfocusedLabelColor = colors.secondaryText,
                                focusedTextColor = colors.primaryText,
                                unfocusedTextColor = colors.primaryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_target_minutes_input")
                        )
                        OutlinedTextField(
                            value = targetSecText,
                            onValueChange = { text ->
                                val digits = text.filter { it.isDigit() }.take(2)
                                val num = digits.toIntOrNull()
                                targetSecText = if (num != null && num > 59) "59" else digits
                            },
                            label = { Text(stringResource(R.string.custom_target_seconds_label)) },
                            placeholder = { Text(stringResource(R.string.custom_target_time_default_sec)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.divider,
                                focusedLabelColor = colors.accent,
                                unfocusedLabelColor = colors.secondaryText,
                                focusedTextColor = colors.primaryText,
                                unfocusedTextColor = colors.primaryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_target_seconds_input")
                        )
                    }

                    // 1-Tap Pace Presets (computes target duration from chosen distance or defaults to 1 km)
                    Text(
                        text = stringResource(R.string.custom_pace_presets_label),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.secondaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    val pacePresetsSec = remember { listOf(240, 270, 300, 330, 360) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pacePresetsSec.forEach { paceSec ->
                            val isSelected = previewTargetPaceSecPerKm > 0 &&
                                abs(previewTargetPaceSecPerKm - paceSec) <= 1
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) colors.accent else colors.cardBackground,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val effectiveMeters = if (parsedMeters > 0) parsedMeters else 1000
                                        if (parsedMeters <= 0) {
                                            customInputText = effectiveMeters.toString()
                                        }
                                        val computedTargetSec = ((effectiveMeters / 1000.0) * paceSec)
                                            .roundToInt()
                                            .coerceIn(1, 86_400)
                                        targetMinText = (computedTargetSec / 60).toString()
                                        targetSecText = String.format(Locale.US, "%02d", computedTargetSec % 60)
                                    }
                                    .testTag("custom_pace_preset_$paceSec")
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.custom_pace_preset_format,
                                        TimeFormatter.formatPace(paceSec)
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (isSelected) colors.onAccent else colors.primaryText,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    if (previewTargetPaceSecPerKm > 0) {
                        val previewSpeedKmh = (parsedMeters / 1000f) / (parsedTargetSeconds / 3600f)
                        val distanceSummary = if (parsedMeters >= 1000) {
                            TimeFormatter.formatKilometers(parsedMeters)
                        } else {
                            TimeFormatter.formatExactMeters(parsedMeters)
                        }
                        Surface(
                            color = colors.accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("custom_goal_summary_chip")
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.custom_goal_summary_format,
                                    distanceSummary,
                                    TimeFormatter.formatDurationCompact(parsedTargetSeconds * 1000L),
                                    TimeFormatter.formatPace(previewTargetPaceSecPerKm),
                                    TimeFormatter.formatSpeedKmh(previewSpeedKmh)
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = if (colors.isDark) colors.accent else colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    } else if (!isGoalValid) {
                        Text(
                            text = stringResource(R.string.custom_target_validation_hint),
                            style = MaterialTheme.typography.labelSmall.copy(color = colors.danger)
                        )
                    }
                }

                // GPS Tracking Mode Switch (Outdoor GPS vs Indoor Track/Treadmill)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { useGps = !useGps }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.custom_gps_toggle_title),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = stringResource(R.string.custom_gps_toggle_desc),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText
                                )
                            )
                        }
                        Switch(
                            checked = useGps,
                            onCheckedChange = { useGps = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccent,
                                checkedTrackColor = colors.accent,
                                uncheckedThumbColor = colors.secondaryText,
                                uncheckedTrackColor = colors.surfaceSubtle,
                                uncheckedBorderColor = colors.hairline
                            ),
                            modifier = Modifier.testTag("custom_gps_switch")
                        )
                    }
                }

                val actionText = when {
                    parsedMeters > 0 && parsedTargetSeconds > 0 -> stringResource(
                        R.string.action_set_custom_combo_run,
                        parsedMeters,
                        TimeFormatter.formatDurationCompact(parsedTargetSeconds * 1000L)
                    )
                    parsedMeters > 0 -> stringResource(R.string.action_set_custom_run, parsedMeters)
                    parsedTargetSeconds > 0 -> stringResource(
                        R.string.action_set_custom_time_run,
                        TimeFormatter.formatDurationCompact(parsedTargetSeconds * 1000L)
                    )
                    else -> stringResource(R.string.action_set_custom_run, initialCustomMeters.coerceAtLeast(0))
                }

                Button(
                    onClick = {
                        if (isGoalValid) {
                            onConfirmCustomRun(parsedMeters, useGps, parsedTargetSeconds)
                        }
                    },
                    enabled = isGoalValid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_custom_run_button")
                ) {
                    Text(
                        text = actionText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
