package com.luckydev.deltarun.ui.components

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
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.FitnessDashboardUiModel
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter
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
    val colors = LocalDeltaRunColors.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    val stepsColor = colors.accent
    val distanceColor = colors.secondaryAccent
    val caloriesColor = colors.success
    val activeColor = colors.warning

    val stepsAnim by animateFloatAsState(
        targetValue = dashboard.periodStepsGoalProgress,
        animationSpec = if (animationsEnabled) tween(650) else tween(0),
        label = "ring_steps"
    )
    val distAnim by animateFloatAsState(
        targetValue = dashboard.periodDistanceGoalProgress,
        animationSpec = if (animationsEnabled) tween(720) else tween(0),
        label = "ring_dist"
    )
    val calAnim by animateFloatAsState(
        targetValue = dashboard.periodCaloriesGoalProgress,
        animationSpec = if (animationsEnabled) tween(800) else tween(0),
        label = "ring_cal"
    )
    val minAnim by animateFloatAsState(
        targetValue = dashboard.periodActiveMinutesGoalProgress,
        animationSpec = if (animationsEnabled) tween(880) else tween(0),
        label = "ring_min"
    )

    val ringsTitle = when (dashboard.timeframe) {
        StatsTimeframe.TODAY -> stringResource(R.string.stats_today_rings_title)
        StatsTimeframe.WEEK_7D -> stringResource(R.string.stats_7d_rings_title)
        StatsTimeframe.MONTH_30D -> stringResource(R.string.stats_30d_rings_title)
    }
    val ringsSubtitle = when (dashboard.timeframe) {
        StatsTimeframe.TODAY -> stringResource(R.string.stats_today_rings_subtitle)
        StatsTimeframe.WEEK_7D -> stringResource(R.string.stats_7d_rings_subtitle)
        StatsTimeframe.MONTH_30D -> stringResource(R.string.stats_30d_rings_subtitle)
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_daily_rings_card"),
        shape = RoundedCornerShape(22.dp),
        elevated = true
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
                        text = ringsTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = ringsSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                    )
                }

                Surface(
                    onClick = onEditGoals,
                    shape = RoundedCornerShape(12.dp),
                    color = colors.glassFillSubtle,
                    border = BorderStroke(0.8.dp, rememberGlassBorderBrush()),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stats_edit_goals_pill")
                ) {
                    Text(
                        text = stringResource(R.string.stats_edit_goals_cta),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accent,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp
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
                        val overallPct = ((dashboard.periodStepsGoalProgress +
                            dashboard.periodDistanceGoalProgress +
                            dashboard.periodCaloriesGoalProgress +
                            dashboard.periodActiveMinutesGoalProgress) * 25f).roundToInt()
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
                                fontSize = 10.sp,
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
                        value = numberFmt.format(dashboard.periodSteps),
                        goalText = "/ ${numberFmt.format(dashboard.periodStepsGoal)} (${(dashboard.periodStepsGoalProgress * 100f).roundToInt()}%)"
                    )
                    RingLegendRow(
                        dotColor = distanceColor,
                        label = stringResource(R.string.stats_metric_distance),
                        value = TimeFormatter.formatKilometers(dashboard.periodDistanceMeters.toInt()),
                        goalText = "/ ${TimeFormatter.formatKilometers(dashboard.periodDistanceGoalMeters.toInt())} (${(dashboard.periodDistanceGoalProgress * 100f).roundToInt()}%)"
                    )
                    RingLegendRow(
                        dotColor = caloriesColor,
                        label = stringResource(R.string.stats_metric_calories),
                        value = stringResource(R.string.stats_calories_kcal_format, numberFmt.format(dashboard.periodCaloriesKcal)),
                        goalText = "/ ${numberFmt.format(dashboard.periodCaloriesGoalKcal)} (${(dashboard.periodCaloriesGoalProgress * 100f).roundToInt()}%)"
                    )
                    RingLegendRow(
                        dotColor = activeColor,
                        label = stringResource(R.string.stats_metric_active_min),
                        value = stringResource(R.string.stats_minutes_format, dashboard.periodActiveMinutes),
                        goalText = "/ ${dashboard.periodActiveMinutesGoal} (${(dashboard.periodActiveMinutesGoalProgress * 100f).roundToInt()}%)"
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
    val colors = LocalDeltaRunColors.current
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
                    fontSize = 10.sp,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
