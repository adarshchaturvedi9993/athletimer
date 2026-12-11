package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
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
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val primaryContentColor = if (colors.isDark) colors.background else Color.White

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
        containerColor = colors.cardBackground,
        contentColor = colors.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.stats_goals_sheet_title),
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 26.sp,
                    letterSpacing = 1.4.sp,
                    color = colors.primaryText
                )
            )
            Text(
                text = stringResource(R.string.stats_goals_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
            )

            // Quick Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoalPresetChip(
                    label = stringResource(R.string.goal_preset_5k_starter),
                    onClick = {
                        stepsInput = "6000"
                        distanceKmInput = "3.0"
                        caloriesInput = "350"
                        activeMinutesInput = "30"
                        hydrationMlInput = "2000"
                        weeklyRunsInput = "3"
                        weeklyDistanceKmInput = "12.0"
                    },
                    modifier = Modifier.weight(1f)
                )
                GoalPresetChip(
                    label = stringResource(R.string.goal_preset_10k_fit),
                    onClick = {
                        stepsInput = "10000"
                        distanceKmInput = "5.0"
                        caloriesInput = "500"
                        activeMinutesInput = "45"
                        hydrationMlInput = "2500"
                        weeklyRunsInput = "4"
                        weeklyDistanceKmInput = "25.0"
                    },
                    modifier = Modifier.weight(1f)
                )
                GoalPresetChip(
                    label = stringResource(R.string.goal_preset_athlete),
                    onClick = {
                        stepsInput = "15000"
                        distanceKmInput = "10.0"
                        caloriesInput = "850"
                        activeMinutesInput = "75"
                        hydrationMlInput = "3200"
                        weeklyRunsInput = "6"
                        weeklyDistanceKmInput = "50.0"
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            GoalNumericField(
                value = stepsInput,
                onValueChange = { stepsInput = it.filter { ch -> ch.isDigit() }.take(6) },
                label = stringResource(R.string.stats_goal_steps_label),
                testTag = "goal_input_steps"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoalNumericField(
                    value = distanceKmInput,
                    onValueChange = { raw ->
                        distanceKmInput = raw.filter { ch -> ch.isDigit() || ch == '.' }.take(5)
                    },
                    label = stringResource(R.string.stats_goal_distance_label),
                    decimal = true,
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_distance"
                )
                GoalNumericField(
                    value = caloriesInput,
                    onValueChange = { caloriesInput = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = stringResource(R.string.stats_goal_calories_label),
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_calories"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoalNumericField(
                    value = activeMinutesInput,
                    onValueChange = { activeMinutesInput = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = stringResource(R.string.stats_goal_active_min_label),
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_active_min"
                )
                GoalNumericField(
                    value = hydrationMlInput,
                    onValueChange = { hydrationMlInput = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = stringResource(R.string.stats_goal_hydration_label),
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_hydration"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoalNumericField(
                    value = weeklyRunsInput,
                    onValueChange = { weeklyRunsInput = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = stringResource(R.string.stats_goal_weekly_runs_label),
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_weekly_runs"
                )
                GoalNumericField(
                    value = weeklyDistanceKmInput,
                    onValueChange = { raw ->
                        weeklyDistanceKmInput = raw.filter { ch -> ch.isDigit() || ch == '.' }.take(5)
                    },
                    label = stringResource(R.string.stats_goal_weekly_km_label),
                    decimal = true,
                    modifier = Modifier.weight(1f),
                    testTag = "goal_input_weekly_km"
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, colors.divider),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colors.primaryText
                    )
                }
                Button(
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("goal_save_button")
                ) {
                    Text(
                        text = stringResource(R.string.stats_goals_save_cta),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalPresetChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(1.dp, colors.divider),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        )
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
    val colors = LocalAthletimerColors.current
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
    val colors = LocalAthletimerColors.current
    val defaultText = if (initialWeightKg > 0f) {
        String.format(Locale.US, "%.1f", initialWeightKg)
    } else {
        "70.0"
    }
    var input by remember { mutableStateOf(defaultText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = stringResource(R.string.stats_log_weight_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.stats_log_weight_desc),
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                )
                Spacer(modifier = Modifier.height(4.dp))
                GoalNumericField(
                    value = input,
                    onValueChange = { raw ->
                        input = raw.filter { ch -> ch.isDigit() || ch == '.' }.take(5)
                    },
                    label = stringResource(R.string.stats_weight_kg_label),
                    decimal = true,
                    testTag = "weight_input_kg"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val kg = input.toDoubleOrNull()?.coerceIn(20.0, 300.0)
                    if (kg != null) {
                        onSaveWeight(kg)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = if (colors.isDark) colors.background else Color.White
                )
            ) {
                Text(stringResource(R.string.stats_goals_save_cta))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
            }
        }
    )
}
