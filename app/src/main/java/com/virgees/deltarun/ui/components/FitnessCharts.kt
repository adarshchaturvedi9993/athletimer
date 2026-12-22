package com.virgees.deltarun.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.FitnessChartMetric
import com.virgees.deltarun.domain.model.RunCategoryStat
import com.virgees.deltarun.health.DailyFitnessBucket
import com.virgees.deltarun.health.StatsTimeframe
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.TimeFormatter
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

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_trend_chart_card"),
        shape = RoundedCornerShape(24.dp)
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
                    }.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                )
                if (selectedBucket != null) {
                    val badgeVal = when (activeMetric) {
                        FitnessChartMetric.STEPS -> numberFmt.format(selectedBucket.steps)
                        FitnessChartMetric.DISTANCE -> TimeFormatter.formatKilometers(selectedBucket.distanceMeters)
                        FitnessChartMetric.CALORIES -> "${numberFmt.format(selectedBucket.totalCaloriesKcal)} KCAL"
                        FitnessChartMetric.ACTIVE_MINUTES -> "${selectedBucket.activeMinutes} MIN"
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle,
                        border = BorderStroke(
                            1.dp,
                            if (colors.isDark) ReferencePrimaryBtnBorderDark.copy(alpha = 0.65f) else colors.hairline
                        )
                    ) {
                        Text(
                            text = "${selectedBucket.shortLabel.take(3).uppercase()} · ${badgeVal.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.5.sp
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                metrics.forEachIndexed { idx, metric ->
                    val isSelected = idx == selectedMetric
                    val chipBg = when {
                        isSelected && colors.isDark -> ReferencePrimaryBtnBottomDark
                        isSelected -> colors.accent
                        colors.isDark -> ReferenceInsetFillDark
                        else -> colors.surfaceSubtle
                    }
                    val chipBorder = when {
                        isSelected && colors.isDark -> ReferencePrimaryBtnBorderDark.copy(alpha = 0.85f)
                        isSelected -> colors.accent
                        colors.isDark -> ReferenceInsetBorderDark
                        else -> colors.hairline
                    }
                    Surface(
                        onClick = { selectedMetric = idx },
                        shape = CircleShape,
                        color = chipBg,
                        border = BorderStroke(0.75.dp, chipBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chart_metric_${metric.name.lowercase(Locale.US)}")
                    ) {
                        Text(
                            text = metric.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (isSelected) Color.White else if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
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
                    shape = RoundedCornerShape(16.dp),
                    color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                    border = BorderStroke(
                        0.75.dp,
                        if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                    ),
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
                                    fontFamily = SoraFontFamily,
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
                            color = mutedTrack.copy(alpha = if (colors.isDark) 0.16f else 0.7f),
                            topLeft = Offset(left, topPad),
                            size = Size(barW, chartH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )

                        drawRoundRect(
                            color = when {
                                isSel -> if (colors.isDark) ReferenceDangerRed else barAccent
                                metGoal -> barAccent.copy(alpha = 0.85f)
                                v > 0f -> barAccent.copy(alpha = 0.45f)
                                else -> Color.Transparent
                            },
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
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

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_category_breakdown_card"),
        shape = RoundedCornerShape(24.dp)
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
                    text = stringResource(R.string.stats_discipline_mix_title).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                )
                Surface(
                    shape = CircleShape,
                    color = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle,
                    border = BorderStroke(
                        0.75.dp,
                        if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline
                    )
                ) {
                    Text(
                        text = timeframe.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (colors.isDark) ReferenceAmber else colors.secondaryAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (categories.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                    border = BorderStroke(
                        0.75.dp,
                        if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.stats_discipline_empty_hint),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                        ),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                val slicePalette = if (colors.isDark) {
                    listOf(
                        ReferenceDangerRed,
                        ReferenceAmberSolid,
                        ReferenceCreamFill,
                        ReferenceRoseAccent
                    )
                } else {
                    listOf(
                        colors.accent,
                        colors.warning,
                        colors.secondaryAccent,
                        colors.success
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(96.dp)) {
                            val strokePx = 14.dp.toPx()
                            val arcSize = size.width - strokePx
                            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                            val totalShare = categories.sumOf { it.shareFraction.toDouble() }.toFloat().coerceAtLeast(0.01f)
                            var startAngle = -90f
                            categories.forEachIndexed { idx, cat ->
                                val sweep = ((cat.shareFraction / totalShare) * 360f).coerceAtLeast(6f)
                                drawArc(
                                    color = slicePalette[idx % slicePalette.size],
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = Size(arcSize, arcSize),
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        categories.chunked(2).forEachIndexed { rowIdx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEachIndexed { colIdx, cat ->
                                    val idx = rowIdx * 2 + colIdx
                                    val dotColor = slicePalette[idx % slicePalette.size]
                                    val pct = (cat.shareFraction * 100f).roundToInt()
                                    Row(
                                        modifier = Modifier.weight(1f),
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
                                            text = "${cat.label.uppercase()} · $pct%",
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = RobotoCondensedFontFamily,
                                                color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                letterSpacing = 0.4.sp
                                            )
                                        )
                                    }
                                }
                                if (pair.size == 1) {
                                    Box(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
