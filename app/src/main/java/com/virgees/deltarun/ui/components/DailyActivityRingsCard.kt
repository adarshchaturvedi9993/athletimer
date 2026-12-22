package com.virgees.deltarun.ui.components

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
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.FitnessDashboardUiModel
import com.virgees.deltarun.health.StatsTimeframe
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter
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

    val stepsColor = if (colors.isDark) ReferenceDangerRed else colors.accent
    val distanceColor = if (colors.isDark) ReferenceCreamFill else colors.secondaryAccent
    val caloriesColor = if (colors.isDark) ReferenceAmberSolid else colors.warning
    val activeColor = if (colors.isDark) ReferenceEmeraldBright else colors.success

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
    val overallPct = ((dashboard.periodStepsGoalProgress +
        dashboard.periodDistanceGoalProgress +
        dashboard.periodCaloriesGoalProgress +
        dashboard.periodActiveMinutesGoalProgress) * 25f).roundToInt()

    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_daily_rings_card"),
        shape = RoundedCornerShape(24.dp)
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
                Text(
                    text = ringsTitle.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        letterSpacing = 0.7.sp,
                        color = mutedColor,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "$overallPct% ${stringResource(R.string.chart_goal_label).uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(126.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(126.dp)) {
                        val rings = listOf(
                            Triple(stepsAnim, stepsColor, 0f),
                            Triple(distAnim, distanceColor, 13.dp.toPx()),
                            Triple(calAnim, caloriesColor, 26.dp.toPx()),
                            Triple(minAnim, activeColor, 39.dp.toPx())
                        )
                        val strokePx = 9.dp.toPx()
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
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RingStatBlock(
                            dotColor = stepsColor,
                            label = stringResource(R.string.stats_metric_steps).uppercase(),
                            value = numberFmt.format(dashboard.periodSteps),
                            goalText = "/ ${numberFmt.format(dashboard.periodStepsGoal)}",
                            modifier = Modifier.weight(1f)
                        )
                        RingStatBlock(
                            dotColor = distanceColor,
                            label = stringResource(R.string.stats_metric_distance).uppercase(),
                            value = TimeFormatter.formatKilometers(dashboard.periodDistanceMeters.toInt()),
                            goalText = "/ ${TimeFormatter.formatKilometers(dashboard.periodDistanceGoalMeters.toInt())}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RingStatBlock(
                            dotColor = caloriesColor,
                            label = stringResource(R.string.stats_metric_calories).uppercase(),
                            value = numberFmt.format(dashboard.periodCaloriesKcal),
                            goalText = "/ ${numberFmt.format(dashboard.periodCaloriesGoalKcal)} KCAL",
                            modifier = Modifier.weight(1f)
                        )
                        RingStatBlock(
                            dotColor = activeColor,
                            label = stringResource(R.string.stats_metric_active_min).uppercase(),
                            value = stringResource(R.string.stats_minutes_format, dashboard.periodActiveMinutes),
                            goalText = "/ ${dashboard.periodActiveMinutesGoal} MIN",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RingStatBlock(
    dotColor: Color,
    label: String,
    value: String,
    goalText: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    color = dotColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp
                ),
                maxLines = 1
            )
        }
        Text(
            text = value,
            style = TextStyle(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                fontFeatureSettings = "tnum",
                color = titleColor
            ),
            maxLines = 1
        )
        Text(
            text = goalText,
            style = MaterialTheme.typography.labelSmall.copy(
                color = mutedColor,
                fontSize = 9.5.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}
