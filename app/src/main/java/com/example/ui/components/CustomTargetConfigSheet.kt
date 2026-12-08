package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors
import com.example.util.TimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTargetConfigModalSheet(
    initialCustomMeters: Int,
    initialCustomTargetTimeSeconds: Int,
    @Suppress("UNUSED_PARAMETER") initialCustomGpsEnabled: Boolean = true,
    onConfirmCustomRun: (targetMeters: Int, useGps: Boolean, targetTimeSeconds: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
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
                initialCustomGpsEnabled = true,
                onConfirmCustomRun = onConfirmCustomRun
            )
        }
    }
}

/**
 * Clean Target Run setup asking ONLY for Distance and Target Time.
 */
@Composable
fun CustomTargetBuilderCard(
    initialCustomMeters: Int,
    initialCustomTargetTimeSeconds: Int,
    @Suppress("UNUSED_PARAMETER") initialCustomGpsEnabled: Boolean = true,
    onConfirmCustomRun: (targetMeters: Int, useGps: Boolean, targetTimeSeconds: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    var customInputText by remember(initialCustomMeters) {
        mutableStateOf(initialCustomMeters.toString())
    }
    var targetMinText by remember(initialCustomTargetTimeSeconds) {
        mutableStateOf(
            if (initialCustomTargetTimeSeconds > 0) (initialCustomTargetTimeSeconds / 60).toString() else ""
        )
    }
    var targetSecText by remember(initialCustomTargetTimeSeconds) {
        mutableStateOf(
            if (initialCustomTargetTimeSeconds > 0) {
                val s = initialCustomTargetTimeSeconds % 60
                if (s > 0) s.toString() else "00"
            } else {
                ""
            }
        )
    }

    val parsedMeters = customInputText.toIntOrNull()?.coerceIn(1, 100_000)
    val parsedMinutes = (targetMinText.toIntOrNull() ?: 0).coerceIn(0, 999)
    val parsedSeconds = (targetSecText.toIntOrNull() ?: 0).coerceIn(0, 59)
    val parsedTargetSeconds = if (targetMinText.isBlank() && targetSecText.isBlank()) {
        0
    } else {
        (parsedMinutes * 60 + parsedSeconds).coerceIn(0, 86_400)
    }
    val previewTargetPaceSecPerKm = if (parsedMeters != null && parsedMeters > 0 && parsedTargetSeconds > 0) {
        ((parsedTargetSeconds * 1000.0) / parsedMeters).toInt().coerceIn(60, 3599)
    } else {
        0
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.divider)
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
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 22.sp,
                        letterSpacing = 1.1.sp,
                        color = colors.primaryText
                    )
                )
            }

            OutlinedTextField(
                value = customInputText,
                onValueChange = { text ->
                    customInputText = text.filter { it.isDigit() }.take(6)
                },
                label = { Text(stringResource(R.string.custom_meters_label)) },
                placeholder = { Text(stringResource(R.string.custom_meters_placeholder)) },
                suffix = { Text("m") },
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
                Text(
                    text = stringResource(R.string.custom_target_time_label),
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )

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
                        placeholder = { Text("3") },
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
                        placeholder = { Text("20") },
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

                if (previewTargetPaceSecPerKm > 0) {
                    Surface(
                        color = colors.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = stringResource(
                                R.string.custom_target_pace_preview,
                                TimeFormatter.formatPace(previewTargetPaceSecPerKm)
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (colors.isDark) colors.accent else colors.primaryText,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val meters = (parsedMeters ?: initialCustomMeters).coerceIn(1, 100_000)
                    onConfirmCustomRun(meters, true, parsedTargetSeconds)
                },
                enabled = parsedMeters != null && parsedMeters >= 1,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = if (colors.isDark) colors.background else Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_custom_run_button")
            ) {
                Text(
                    text = stringResource(
                        R.string.action_set_custom_run,
                        parsedMeters ?: initialCustomMeters
                    ),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
