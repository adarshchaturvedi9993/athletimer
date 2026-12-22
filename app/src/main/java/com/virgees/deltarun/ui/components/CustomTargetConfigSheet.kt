package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.Contrast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter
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
    onDismiss: () -> Unit,
    onToggleTheme: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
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
                onConfirmCustomRun = onConfirmCustomRun,
                onDismiss = onDismiss,
                onToggleTheme = onToggleTheme
            )
        }
    }
}

/**
 * Target Run setup with amber CUSTOM GOAL pill, preset chips, distance & time steppers/inputs,
 * pace preview pill, GPS toggle, and crimson gradient CTA.
 */
@Composable
fun CustomTargetBuilderCard(
    initialCustomMeters: Int,
    initialCustomTargetTimeSeconds: Int,
    initialCustomGpsEnabled: Boolean = true,
    onConfirmCustomRun: (targetMeters: Int, useGps: Boolean, targetTimeSeconds: Int) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline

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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header: CUSTOM GOAL pill + TARGET RUN title + CLEAR / Theme / Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = ReferenceAmberSolid,
                    shape = CircleShape
                ) {
                    Text(
                        text = stringResource(R.string.custom_goal_badge),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.8.sp,
                            color = ReferenceAmberInk
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.custom_run_screen_title).uppercase(Locale.US),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = 0.8.sp,
                        color = titleColor
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (customInputText.isNotBlank() || parsedTargetSeconds > 0) {
                    Surface(
                        color = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle,
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable {
                                customInputText = ""
                                targetMinText = ""
                                targetSecText = ""
                            }
                            .testTag("custom_clear_distance_button")
                    ) {
                        Text(
                            text = stringResource(R.string.custom_target_clear).uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                letterSpacing = 0.6.sp,
                                color = titleColor
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
                if (onToggleTheme != null) {
                    ReferenceCircularIconButton(
                        icon = Icons.Outlined.Contrast,
                        contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                        onClick = onToggleTheme,
                        visualSize = 40.dp,
                        modifier = Modifier.testTag("custom_target_theme_toggle")
                    )
                }
                if (onDismiss != null) {
                    ReferenceCircularIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        onClick = onDismiss,
                        visualSize = 40.dp,
                        modifier = Modifier.testTag("custom_target_close_button")
                    )
                }
            }
        }

        // Distance Card
        Surface(
            color = insetBg,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, insetBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.custom_meters_label).uppercase(Locale.US),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.8.sp,
                        color = mutedColor
                    )
                )

                OutlinedTextField(
                    value = customInputText,
                    onValueChange = { text ->
                        customInputText = text.filter { it.isDigit() }.take(6)
                    },
                    placeholder = { Text(stringResource(R.string.custom_meters_placeholder)) },
                    suffix = {
                        Text(
                            text = stringResource(R.string.unit_meters_short).uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = mutedColor
                            )
                        )
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        fontFeatureSettings = "tnum",
                        color = titleColor
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (colors.isDark) ReferenceAmberSolid else colors.warning,
                        unfocusedBorderColor = insetBorder,
                        focusedTextColor = titleColor,
                        unfocusedTextColor = titleColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_meters_input")
                )

                // Distance Presets
                val presets = listOf(
                    400 to stringResource(R.string.custom_preset_400m),
                    800 to stringResource(R.string.custom_preset_800m),
                    1000 to stringResource(R.string.custom_preset_1k),
                    5000 to stringResource(R.string.custom_preset_5k),
                    10_000 to stringResource(R.string.custom_preset_10k)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (meters, label) ->
                        val isSelected = parsedMeters == meters
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                ReferenceAmberSolid
                            } else if (colors.isDark) {
                                ReferenceModalFillDark
                            } else {
                                colors.cardBackground
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) ReferenceAmberSolid else insetBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { customInputText = meters.toString() }
                                .testTag("custom_preset_${meters}")
                        ) {
                            Text(
                                text = label.uppercase(Locale.US),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = if (isSelected) ReferenceAmberInk else titleColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    letterSpacing = 0.4.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Target Time Card with Circular - / + Steppers + Pace Presets
        Surface(
            color = insetBg,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, insetBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.custom_target_time_label).uppercase(Locale.US),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.8.sp,
                            color = mutedColor
                        )
                    )
                    if (parsedTargetSeconds > 0 && parsedMeters > 0) {
                        Text(
                            text = stringResource(R.string.custom_target_clear).uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = mutedColor
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    targetMinText = ""
                                    targetSecText = ""
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("custom_clear_time_button")
                        )
                    }
                }

                // Min / Sec Stepper Row matching reference design
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimeStepperBox(
                        value = String.format(Locale.US, "%02d", parsedMinutes),
                        unitLabel = "MIN",
                        onDecrement = {
                            val next = (parsedMinutes - 1).coerceAtLeast(0)
                            targetMinText = next.toString()
                            if (targetSecText.isBlank()) targetSecText = "00"
                        },
                        onIncrement = {
                            val next = (parsedMinutes + 1).coerceAtMost(999)
                            targetMinText = next.toString()
                            if (targetSecText.isBlank()) targetSecText = "00"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TimeStepperBox(
                        value = String.format(Locale.US, "%02d", parsedSeconds),
                        unitLabel = "SEC",
                        onDecrement = {
                            val next = if (parsedSeconds >= 5) parsedSeconds - 5 else 0
                            targetSecText = String.format(Locale.US, "%02d", next)
                            if (targetMinText.isBlank()) targetMinText = "0"
                        },
                        onIncrement = {
                            val next = (parsedSeconds + 5).coerceAtMost(59)
                            targetSecText = String.format(Locale.US, "%02d", next)
                            if (targetMinText.isBlank()) targetMinText = "0"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Compact direct input fields keeping existing test tags intact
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
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (colors.isDark) ReferenceAmberSolid else colors.warning,
                            unfocusedBorderColor = insetBorder,
                            focusedLabelColor = if (colors.isDark) ReferenceAmberSolid else colors.warning,
                            unfocusedLabelColor = mutedColor,
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor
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
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (colors.isDark) ReferenceAmberSolid else colors.warning,
                            unfocusedBorderColor = insetBorder,
                            focusedLabelColor = if (colors.isDark) ReferenceAmberSolid else colors.warning,
                            unfocusedLabelColor = mutedColor,
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_target_seconds_input")
                    )
                }

                // Target Time Presets
                val timePresets = listOf(
                    180 to stringResource(R.string.custom_time_preset_3m),
                    300 to stringResource(R.string.custom_time_preset_5m),
                    600 to stringResource(R.string.custom_time_preset_10m),
                    900 to stringResource(R.string.custom_time_preset_15m),
                    1800 to stringResource(R.string.custom_time_preset_30m)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timePresets.forEach { (sec, label) ->
                        val isSelected = parsedTargetSeconds == sec
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                ReferenceAmberSolid
                            } else if (colors.isDark) {
                                ReferenceModalFillDark
                            } else {
                                colors.cardBackground
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) ReferenceAmberSolid else insetBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    targetMinText = (sec / 60).toString()
                                    targetSecText = String.format(Locale.US, "%02d", sec % 60)
                                }
                                .testTag("custom_time_preset_${sec}")
                        ) {
                            Text(
                                text = label.uppercase(Locale.US),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = if (isSelected) ReferenceAmberInk else titleColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Pace Presets
                Text(
                    text = stringResource(R.string.custom_pace_presets_label).uppercase(Locale.US),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.7.sp,
                        color = mutedColor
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
                            shape = CircleShape,
                            color = if (isSelected) {
                                ReferenceAmberSolid
                            } else if (colors.isDark) {
                                ReferenceModalFillDark
                            } else {
                                colors.cardBackground
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) ReferenceAmberSolid else insetBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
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
                                ).uppercase(Locale.US),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = if (isSelected) ReferenceAmberInk else titleColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Target Pace Summary Strip
        if (previewTargetPaceSecPerKm > 0) {
            val previewSpeedKmh = (parsedMeters / 1000f) / (parsedTargetSeconds / 3600f)
            val distanceSummary = if (parsedMeters >= 1000) {
                TimeFormatter.formatKilometers(parsedMeters)
            } else {
                TimeFormatter.formatExactMeters(parsedMeters)
            }
            Surface(
                color = insetBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, (if (colors.isDark) ReferenceAmberSolid else colors.warning).copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_goal_summary_chip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.custom_goal_summary_format,
                            distanceSummary,
                            TimeFormatter.formatDurationCompact(parsedTargetSeconds * 1000L),
                            TimeFormatter.formatPace(previewTargetPaceSecPerKm),
                            TimeFormatter.formatSpeedKmh(previewSpeedKmh)
                        ).uppercase(Locale.US),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 0.6.sp,
                            fontFeatureSettings = "tnum",
                            color = titleColor
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = if (colors.isDark) ReferenceAmberSolid else colors.warning,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else if (!isGoalValid) {
            Text(
                text = stringResource(R.string.custom_target_validation_hint),
                style = MaterialTheme.typography.bodySmall.copy(color = mutedColor),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // GPS Distance Tracking Toggle Row
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = insetBg,
            border = BorderStroke(1.dp, insetBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { useGps = !useGps }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                        text = stringResource(R.string.custom_gps_toggle_title).uppercase(Locale.US),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 0.6.sp,
                            color = titleColor
                        )
                    )
                    Text(
                        text = stringResource(R.string.custom_gps_toggle_desc),
                        style = MaterialTheme.typography.bodySmall.copy(color = mutedColor)
                    )
                }
                Switch(
                    checked = useGps,
                    onCheckedChange = { useGps = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = if (colors.isDark) ReferenceCreamFill else Color.White,
                        checkedTrackColor = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent,
                        uncheckedThumbColor = mutedColor,
                        uncheckedTrackColor = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground,
                        uncheckedBorderColor = insetBorder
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

        ReferencePrimaryPillButton(
            text = actionText,
            enabled = isGoalValid,
            onClick = {
                if (isGoalValid) {
                    onConfirmCustomRun(parsedMeters, useGps, parsedTargetSeconds)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("confirm_custom_run_button")
        )
    }
}

@Composable
private fun TimeStepperBox(
    value: String,
    unitLabel: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val boxBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val boxBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val btnBg = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
    val btnBorder = if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Surface(
        color = boxBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, boxBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDecrement)
            ) {
                Surface(
                    shape = CircleShape,
                    color = btnBg,
                    border = BorderStroke(0.75.dp, btnBorder),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Decrease $unitLabel",
                            tint = titleColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = value,
                    style = TextStyle(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        fontFeatureSettings = "tnum",
                        color = titleColor
                    )
                )
                Text(
                    text = unitLabel,
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                        color = mutedColor
                    )
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onIncrement)
            ) {
                Surface(
                    shape = CircleShape,
                    color = btnBg,
                    border = BorderStroke(0.75.dp, btnBorder),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Increase $unitLabel",
                            tint = titleColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
