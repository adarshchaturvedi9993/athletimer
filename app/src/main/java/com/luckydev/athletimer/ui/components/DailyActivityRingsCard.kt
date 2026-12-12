package com.luckydev.athletimer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.FitnessDashboardUiModel
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DailyActivityRingsHero(
    dashboard: FitnessDashboardUiModel,
    settings: AppSettings,
    animationsEnabled: Boolean,
    onEditGoals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val stepsColor = colors.accent
    val distanceColor = colors.secondaryAccent
    val caloriesColor = colors.success
    val activeColor = colors.warning

    val stepsAnim by animateFloatAsState(
        targetValue = dashboard.stepsGoalProgress,
        animationSpec = if (animationsEnabled) tween(650) else tween(0),
        label = "ring_steps"
    )
    val distAnim by animateFloatAsState(
        targetValue = dashboard.distanceGoalProgress,
        animationSpec = if (animationsEnabled) tween(720) else tween(0),
        label = "ring_dist"
    )
    val calAnim by animateFloatAsState(
        targetValue = dashboard.caloriesGoalProgress,
        animationSpec = if (animationsEnabled) tween(800) else tween(0),
        label = "ring_cal"
    )
    val minAnim by animateFloatAsState(
        targetValue = dashboard.activeMinutesGoalProgress,
        animationSpec = if (animationsEnabled) tween(880) else tween(0),
        label = "ring_min"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_daily_rings_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_today_rings_title),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 20.sp,
                            letterSpacing = 1.2.sp,
                            color = colors.primaryText
                        )
                    )
                    Text(
                        text = stringResource(R.string.stats_today_rings_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                    )
                }

                Surface(
                    onClick = onEditGoals,
                    shape = RoundedCornerShape(50),
                    color = colors.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stats_edit_goals_pill")
                ) {
                    Text(
                        text = stringResource(R.string.stats_edit_goals_cta),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(138.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(138.dp)) {
                        val rings = listOf(
                            Triple(stepsAnim, stepsColor, 0f),
                            Triple(distAnim, distanceColor, 15.dp.toPx()),
                            Triple(calAnim, caloriesColor, 30.dp.toPx()),
                            Triple(minAnim, activeColor, 45.dp.toPx())
                        )
                        val strokePx = 10.dp.toPx()
                        rings.forEach { (progress, ringColor, inset) ->
                            val arcSize = size.width - inset * 2f - strokePx
                            if (arcSize > 12f) {
                                val topLeft = Offset(inset + strokePx / 2f, inset + strokePx / 2f)
                                drawArc(
                                    color = ringColor.copy(alpha = 0.16f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = Size(arcSize, arcSize),
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                if (progress > 0f) {
                                    drawArc(
                                        color = ringColor,
                                        startAngle = -90f,
                                        sweepAngle = (360f * progress).coerceIn(4f, 360f),
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = Size(arcSize, arcSize),
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val overallPct = ((dashboard.stepsGoalProgress +
                            dashboard.distanceGoalProgress +
                            dashboard.caloriesGoalProgress +
                            dashboard.activeMinutesGoalProgress) * 25f).roundToInt()
                        Text(
                            text = stringResource(R.string.percent_format, overallPct),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 22.sp,
                                fontFeatureSettings = "tnum",
                                color = colors.primaryText
                            )
                        )
                        Text(
                            text = stringResource(R.string.chart_goal_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                color = colors.secondaryText,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RingLegendRow(
                        dotColor = stepsColor,
                        label = stringResource(R.string.stats_metric_steps),
                        value = numberFmt.format(dashboard.todaySteps),
                        goalText = "/ ${numberFmt.format(settings.dailyStepsGoal)}"
                    )
                    RingLegendRow(
                        dotColor = distanceColor,
                        label = stringResource(R.string.stats_metric_distance),
                        value = TimeFormatter.formatKilometers(dashboard.todayDistanceMeters),
                        goalText = "/ ${TimeFormatter.formatKilometers(settings.dailyDistanceGoalMeters)}"
                    )
                    RingLegendRow(
                        dotColor = caloriesColor,
                        label = stringResource(R.string.stats_metric_calories),
                        value = stringResource(R.string.stats_calories_kcal_format, numberFmt.format(dashboard.todayCaloriesKcal)),
                        goalText = "/ ${settings.dailyCaloriesGoalKcal}"
                    )
                    RingLegendRow(
                        dotColor = activeColor,
                        label = stringResource(R.string.stats_metric_active_min),
                        value = stringResource(R.string.stats_minutes_format, dashboard.todayActiveMinutes),
                        goalText = "/ ${settings.dailyActiveMinutesGoal}"
                    )
                }
            }
        }
    }
}

@Composable
private fun RingLegendRow(
    dotColor: Color,
    label: String,
    value: String,
    goalText: String
) {
    val colors = LocalAthletimerColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
            Text(
                text = goalText,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = 9.5.sp,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
