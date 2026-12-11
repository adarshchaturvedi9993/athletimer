package com.luckydev.athletimer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.FitnessChartMetric
import com.luckydev.athletimer.domain.model.FitnessDashboardUiModel
import com.luckydev.athletimer.domain.model.RunCategoryStat
import com.luckydev.athletimer.health.DailyFitnessBucket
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

@Composable
fun FitnessTrendChartCard(
    buckets: List<DailyFitnessBucket>,
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    var selectedMetric by remember { mutableIntStateOf(0) }
    val metrics = FitnessChartMetric.entries
    val activeMetric = metrics[selectedMetric]

    var selectedIndex by remember(buckets.size) {
        mutableIntStateOf((buckets.size - 1).coerceAtLeast(0))
    }

    val goalValue = when (activeMetric) {
        FitnessChartMetric.STEPS -> settings.dailyStepsGoal.toFloat()
        FitnessChartMetric.DISTANCE -> settings.dailyDistanceGoalMeters.toFloat()
        FitnessChartMetric.CALORIES -> settings.dailyCaloriesGoalKcal.toFloat()
        FitnessChartMetric.ACTIVE_MINUTES -> settings.dailyActiveMinutesGoal.toFloat()
    }

    fun metricValueOf(b: DailyFitnessBucket): Float = when (activeMetric) {
        FitnessChartMetric.STEPS -> b.steps.toFloat()
        FitnessChartMetric.DISTANCE -> b.distanceMeters.toFloat()
        FitnessChartMetric.CALORIES -> b.totalCaloriesKcal.toFloat()
        FitnessChartMetric.ACTIVE_MINUTES -> b.activeMinutes.toFloat()
    }

    val maxBucketVal = remember(buckets, activeMetric, goalValue) {
        val dataMax = buckets.maxOfOrNull { metricValueOf(it) } ?: 0f
        maxOf(dataMax, goalValue * 1.05f, 1f)
    }
    val selectedBucket = buckets.getOrNull(selectedIndex.coerceIn(0, (buckets.size - 1).coerceAtLeast(0)))

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_trend_chart_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stats_trends_title),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 20.sp,
                        letterSpacing = 1.2.sp,
                        color = colors.primaryText
                    )
                )
                Text(
                    text = stringResource(R.string.stats_tap_bar_hint),
                    style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                metrics.forEachIndexed { idx, metric ->
                    val isSelected = idx == selectedMetric
                    Surface(
                        onClick = { selectedMetric = idx },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) colors.accent else colors.secondaryBackground,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) colors.accent else colors.divider
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chart_metric_${metric.name.lowercase(Locale.US)}")
                    ) {
                        Text(
                            text = metric.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (isSelected) {
                                    if (colors.isDark) colors.background else Color.White
                                } else {
                                    colors.primaryText
                                },
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (selectedBucket != null) {
                val formattedVal = when (activeMetric) {
                    FitnessChartMetric.STEPS -> stringResource(
                        R.string.charts_steps_count_format,
                        numberFmt.format(selectedBucket.steps)
                    )
                    FitnessChartMetric.DISTANCE -> TimeFormatter.formatKilometers(selectedBucket.distanceMeters)
                    FitnessChartMetric.CALORIES -> stringResource(
                        R.string.stats_calories_kcal_format,
                        numberFmt.format(selectedBucket.totalCaloriesKcal)
                    )
                    FitnessChartMetric.ACTIVE_MINUTES -> stringResource(
                        R.string.charts_min_active_format,
                        selectedBucket.activeMinutes
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.secondaryBackground,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.chart_bucket_header_format,
                                selectedBucket.fullLabel,
                                selectedBucket.shortLabel
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.secondaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = formattedVal,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = colors.accent,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }

            if (buckets.isNotEmpty()) {
                val barAccent = when (activeMetric) {
                    FitnessChartMetric.STEPS -> colors.accent
                    FitnessChartMetric.DISTANCE -> colors.secondaryAccent
                    FitnessChartMetric.CALORIES -> colors.success
                    FitnessChartMetric.ACTIVE_MINUTES -> colors.warning
                }
                val dividerColor = colors.divider
                val mutedTrack = colors.secondaryBackground

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(146.dp)
                        .pointerInput(buckets) {
                            detectTapGestures { tapOffset ->
                                val slotWidth = size.width.toFloat() / buckets.size.coerceAtLeast(1)
                                val idx = (tapOffset.x / slotWidth).toInt().coerceIn(0, buckets.lastIndex)
                                selectedIndex = idx
                            }
                        }
                ) {
                    val count = buckets.size
                    val slotW = size.width / count.coerceAtLeast(1)
                    val barW = (slotW * 0.62f).coerceIn(5.dp.toPx(), 28.dp.toPx())
                    val topPad = 8.dp.toPx()
                    val chartH = (size.height - topPad - 6.dp.toPx()).coerceAtLeast(20f)

                    // Goal threshold dashed line
                    val goalFraction = (goalValue / maxBucketVal).coerceIn(0f, 1f)
                    val goalY = topPad + chartH * (1f - goalFraction)
                    drawLine(
                        color = dividerColor,
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )

                    buckets.forEachIndexed { idx, bucket ->
                        val v = metricValueOf(bucket)
                        val norm = (v / maxBucketVal).coerceIn(0f, 1f)
                        val barH = if (v > 0f) (chartH * norm).coerceAtLeast(6.dp.toPx()) else 3.dp.toPx()
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = topPad + (chartH - barH)
                        val isSel = idx == selectedIndex
                        val metGoal = v >= goalValue

                        drawRoundRect(
                            color = mutedTrack,
                            topLeft = Offset(left, topPad),
                            size = Size(barW, chartH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )

                        drawRoundRect(
                            color = when {
                                isSel -> barAccent
                                metGoal -> barAccent.copy(alpha = 0.85f)
                                v > 0f -> barAccent.copy(alpha = 0.45f)
                                else -> dividerColor.copy(alpha = 0.4f)
                            },
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }

                // X-axis labels (every label for <= 7 days, or evenly spaced 5 labels for 30 days)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (buckets.size <= 7) {
                        buckets.forEachIndexed { idx, bucket ->
                            Text(
                                text = bucket.shortLabel.take(3),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                                    color = if (idx == selectedIndex) colors.accent else colors.secondaryText
                                )
                            )
                        }
                    } else {
                        val indices = listOf(0, 7, 14, 21, buckets.lastIndex).distinct()
                        indices.forEach { idx ->
                            Text(
                                text = buckets[idx].fullLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    color = colors.secondaryText
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownCard(
    categories: List<RunCategoryStat>,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    if (categories.isEmpty()) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_category_breakdown_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.stats_discipline_mix_title),
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 20.sp,
                    letterSpacing = 1.2.sp,
                    color = colors.primaryText
                )
            )
            categories.forEachIndexed { index, cat ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.chart_category_count_format, cat.label, cat.sessionCount),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = stringResource(
                                R.string.two_part_dot_format,
                                TimeFormatter.formatKilometers(cat.totalMeters.toInt()),
                                TimeFormatter.formatDurationCompact(cat.totalDurationMs)
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.secondaryBackground)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(cat.shareFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (index % 2 == 0) colors.accent else colors.secondaryAccent
                                )
                        )
                    }
                }
                if (index < categories.lastIndex) {
                    HorizontalDivider(color = colors.divider.copy(alpha = 0.55f))
                }
            }
        }
    }
}
