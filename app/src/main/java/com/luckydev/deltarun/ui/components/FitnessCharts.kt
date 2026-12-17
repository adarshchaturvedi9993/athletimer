package com.luckydev.deltarun.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.FitnessChartMetric
import com.luckydev.deltarun.domain.model.RunCategoryStat
import com.luckydev.deltarun.health.DailyFitnessBucket
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FitnessTrendChartCard(
    buckets: List<DailyFitnessBucket>,
    settings: AppSettings,
    timeframe: StatsTimeframe = StatsTimeframe.WEEK_7D,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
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

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_trend_chart_card"),
        shape = RoundedCornerShape(22.dp)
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
                    text = when (timeframe) {
                        StatsTimeframe.TODAY -> stringResource(R.string.stats_trends_today_title)
                        StatsTimeframe.WEEK_7D -> stringResource(R.string.stats_trends_7d_title)
                        StatsTimeframe.MONTH_30D -> stringResource(R.string.stats_trends_30d_title)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                metrics.forEachIndexed { idx, metric ->
                    val isSelected = idx == selectedMetric
                    Surface(
                        onClick = { selectedMetric = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) colors.accent else colors.surfaceSubtle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chart_metric_${metric.name.lowercase(Locale.US)}")
                    ) {
                        Text(
                            text = metric.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (isSelected) colors.onAccent else colors.primaryText,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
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
                    shape = RoundedCornerShape(14.dp),
                    color = colors.glassFillSubtle,
                    border = BorderStroke(0.75.dp, rememberGlassBorderBrush()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = formattedVal,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = colors.accent,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        if (buckets.isNotEmpty()) {
                            val avgValue = buckets.map { metricValueOf(it) }.average()
                            val goalDaysCount = buckets.count { metricValueOf(it) >= goalValue }
                            val periodSummaryText = when (activeMetric) {
                                FitnessChartMetric.STEPS -> stringResource(
                                    R.string.stats_period_avg_steps_format,
                                    numberFmt.format(avgValue.roundToInt()),
                                    goalDaysCount
                                )
                                FitnessChartMetric.DISTANCE -> stringResource(
                                    R.string.stats_period_avg_dist_format,
                                    TimeFormatter.formatKilometers(avgValue.roundToInt()),
                                    goalDaysCount
                                )
                                FitnessChartMetric.CALORIES -> stringResource(
                                    R.string.stats_period_avg_cal_format,
                                    numberFmt.format(avgValue.roundToInt()),
                                    goalDaysCount
                                )
                                FitnessChartMetric.ACTIVE_MINUTES -> stringResource(
                                    R.string.stats_period_avg_min_format,
                                    avgValue.roundToInt(),
                                    goalDaysCount
                                )
                            }
                            Text(
                                text = periodSummaryText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontFeatureSettings = "tnum",
                                    fontSize = 10.5.sp
                                )
                            )
                        }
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
                val dividerColor = colors.hairline
                val mutedTrack = colors.surfaceSubtle

                var chartRevealTarget by remember(activeMetric, buckets.size) { mutableFloatStateOf(0.35f) }
                LaunchedEffect(activeMetric, buckets.size) {
                    chartRevealTarget = 1f
                }
                val barScale by animateFloatAsState(
                    targetValue = chartRevealTarget,
                    animationSpec = tween(durationMillis = 360),
                    label = "trend_chart_bar_reveal"
                )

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

                    val goalFraction = (goalValue / maxBucketVal).coerceIn(0f, 1f)
                    val goalY = topPad + chartH * (1f - goalFraction)
                    drawLine(
                        color = dividerColor,
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )

                    buckets.forEachIndexed { idx, bucket ->
                        val v = metricValueOf(bucket)
                        val norm = ((v / maxBucketVal) * barScale).coerceIn(0f, 1f)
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
                                else -> Color.Transparent
                            },
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (buckets.size <= 7) {
                        buckets.forEachIndexed { idx, bucket ->
                            Text(
                                text = bucket.shortLabel.take(3),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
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
                                    fontSize = 10.sp,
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
    timeframe: StatsTimeframe = StatsTimeframe.WEEK_7D,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_category_breakdown_card"),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stats_discipline_mix_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceSubtle
                ) {
                    Text(
                        text = timeframe.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryAccent,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (categories.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.stats_discipline_empty_hint),
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                categories.forEachIndexed { index, cat ->
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = colors.secondaryText,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surfaceSubtle)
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
                        HorizontalDivider(color = colors.hairline, thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}
