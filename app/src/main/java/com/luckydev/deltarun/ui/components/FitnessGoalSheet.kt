package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitnessGoalModalSheet(
    settings: AppSettings,
    onSaveGoals: (
        stepsGoal: Int,
        distanceGoalMeters: Int,
        caloriesGoalKcal: Int,
        activeMinutesGoal: Int,
        hydrationGoalMl: Int,
        weeklyRunsGoal: Int,
        weeklyDistanceGoalMeters: Int
    ) -> Unit,
    onToggleTheme: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContainerColor = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val titleColor = if (colors.isDark) Color.White else colors.primaryText

    var stepsInput by remember(settings.dailyStepsGoal) {
        mutableStateOf(settings.dailyStepsGoal.toString())
    }
    var distanceKmInput by remember(settings.dailyDistanceGoalMeters) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.dailyDistanceGoalMeters / 1000.0))
    }
    var caloriesInput by remember(settings.dailyCaloriesGoalKcal) {
        mutableStateOf(settings.dailyCaloriesGoalKcal.toString())
    }
    var activeMinutesInput by remember(settings.dailyActiveMinutesGoal) {
        mutableStateOf(settings.dailyActiveMinutesGoal.toString())
    }
    var hydrationMlInput by remember(settings.dailyHydrationGoalMl) {
        mutableStateOf(settings.dailyHydrationGoalMl.toString())
    }
    var weeklyRunsInput by remember(settings.weeklyRunsGoal) {
        mutableStateOf(settings.weeklyRunsGoal.toString())
    }
    var weeklyDistanceKmInput by remember(settings.weeklyDistanceGoalMeters) {
        mutableStateOf(String.format(Locale.US, "%.1f", settings.weeklyDistanceGoalMeters / 1000.0))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
        contentColor = colors.primaryText,
        dragHandle = {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (colors.isDark) Color(0xFF6B3E4B) else colors.divider
                    )
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stats_goals_sheet_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onToggleTheme != null) {
                        ReferenceCircularIconButton(
                            icon = if (colors.isDark) {
                                androidx.compose.material.icons.Icons.Outlined.LightMode
                            } else {
                                androidx.compose.material.icons.Icons.Outlined.DarkMode
                            },
                            contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                            onClick = onToggleTheme,
                            visualSize = 38.dp,
                            modifier = Modifier.testTag("goals_theme_toggle_button")
                        )
                    }
                    ReferenceCircularIconButton(
                        icon = androidx.compose.material.icons.Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.goals_close_desc),
                        onClick = onDismiss,
                        visualSize = 38.dp,
                        modifier = Modifier.testTag("goals_close_button")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReferenceGoalPillField(
                    value = stepsInput,
                    onValueChange = { stepsInput = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = stringResource(R.string.goals_steps_label),
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_steps"
                )
                ReferenceGoalPillField(
                    value = distanceKmInput,
                    onValueChange = { raw ->
                        distanceKmInput = raw.filter { ch -> ch.isDigit() || ch == '.' }.take(5)
                    },
                    label = stringResource(R.string.stats_goal_distance_label).uppercase(),
                    decimal = true,
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_distance"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReferenceGoalPillField(
                    value = caloriesInput,
                    onValueChange = { caloriesInput = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = stringResource(R.string.stats_goal_calories_label).uppercase(),
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_calories"
                )
                ReferenceGoalPillField(
                    value = activeMinutesInput,
                    onValueChange = { activeMinutesInput = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = stringResource(R.string.goals_active_min_label),
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_active_min"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReferenceGoalPillField(
                    value = hydrationMlInput,
                    onValueChange = { hydrationMlInput = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = stringResource(R.string.stats_goal_hydration_label).uppercase(),
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_hydration"
                )
                ReferenceGoalPillField(
                    value = weeklyRunsInput,
                    onValueChange = { weeklyRunsInput = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = stringResource(R.string.stats_goal_weekly_runs_label).uppercase(),
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_weekly_runs"
                )
            }

            ReferenceGoalPillField(
                value = weeklyDistanceKmInput,
                onValueChange = { raw ->
                    weeklyDistanceKmInput = raw.filter { ch -> ch.isDigit() || ch == '.' }.take(5)
                },
                label = stringResource(R.string.goals_weekly_distance_label),
                decimal = true,
                testTag = "goal_input_weekly_km"
            )

            Spacer(modifier = Modifier.height(4.dp))

            ReferencePrimaryPillButton(
                text = stringResource(R.string.stats_goals_save_cta),
                onClick = {
                    val steps = stepsInput.toIntOrNull()?.coerceIn(1_000, 100_000) ?: settings.dailyStepsGoal
                    val distMeters = ((distanceKmInput.toDoubleOrNull() ?: 5.0) * 1000.0).toInt()
                        .coerceIn(500, 100_000)
                    val cal = caloriesInput.toIntOrNull()?.coerceIn(100, 10_000) ?: settings.dailyCaloriesGoalKcal
                    val active = activeMinutesInput.toIntOrNull()?.coerceIn(10, 600) ?: settings.dailyActiveMinutesGoal
                    val hydration = hydrationMlInput.toIntOrNull()?.coerceIn(500, 10_000) ?: settings.dailyHydrationGoalMl
                    val weeklyRuns = weeklyRunsInput.toIntOrNull()?.coerceIn(1, 21) ?: settings.weeklyRunsGoal
                    val weeklyDistMeters = ((weeklyDistanceKmInput.toDoubleOrNull() ?: 20.0) * 1000.0).toInt()
                        .coerceIn(1_000, 300_000)
                    onSaveGoals(steps, distMeters, cal, active, hydration, weeklyRuns, weeklyDistMeters)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_save_button")
            )
        }
    }
}

@Composable
private fun ReferenceGoalPillField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    decimal: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val insetFill = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val valueColor = if (colors.isDark) Color.White else colors.primaryText

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.secondaryText,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
        )
        Surface(
            shape = androidx.compose.foundation.shape.CircleShape,
            color = insetFill,
            border = BorderStroke(1.dp, insetBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number
                ),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = com.luckydev.deltarun.ui.theme.SoraFontFamily,
                    color = valueColor,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
                decorationBox = { innerTextField ->
                    androidx.compose.foundation.layout.Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                    ) {
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
        }
    }
}

@Composable
private fun GoalNumericField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    decimal: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.divider,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.secondaryText,
            focusedTextColor = colors.primaryText,
            unfocusedTextColor = colors.primaryText
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun WeightCheckInDialog(
    initialWeightKg: Float,
    onSaveWeight: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val initialDouble = if (initialWeightKg > 0f) {
        (initialWeightKg * 10.0).toInt() / 10.0
    } else {
        70.0
    }.coerceIn(20.0, 300.0)
    var weightKg by remember { mutableStateOf(initialDouble) }

    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            ReferenceModalCard(
                modifier = Modifier.testTag("log_body_weight_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = stringResource(R.string.stats_log_weight_title_ref).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = 0.6.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = insetBg,
                        border = BorderStroke(1.dp, insetBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ReferenceCircularIconButton(
                                icon = androidx.compose.material.icons.Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.stats_weight_decrease_desc),
                                onClick = {
                                    weightKg = ((weightKg * 10.0).let { kotlin.math.round(it) } - 1.0)
                                        .div(10.0)
                                        .coerceIn(20.0, 300.0)
                                },
                                visualSize = 38.dp,
                                modifier = Modifier.testTag("weight_decrement_button")
                            )

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", weightKg),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        color = titleColor,
                                        fontFamily = com.luckydev.deltarun.ui.theme.SoraFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 30.sp
                                    ),
                                    modifier = Modifier.testTag("weight_value_display")
                                )
                                Text(
                                    text = "KG",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = mutedColor,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        fontSize = 11.sp
                                    ),
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }

                            ReferenceCircularIconButton(
                                icon = androidx.compose.material.icons.Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.stats_weight_increase_desc),
                                onClick = {
                                    weightKg = ((weightKg * 10.0).let { kotlin.math.round(it) } + 1.0)
                                        .div(10.0)
                                        .coerceIn(20.0, 300.0)
                                },
                                visualSize = 38.dp,
                                modifier = Modifier.testTag("weight_increment_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReferenceSecondaryPillButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weight_cancel_button")
                        )
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.stats_save_weight_cta),
                            onClick = {
                                onSaveWeight(weightKg.coerceIn(20.0, 300.0))
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weight_save_button")
                        )
                    }
                }
            }
        }
    }
}
