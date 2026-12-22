package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.theme.DeltaRunGoldPeak
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.TimeFormatter

@Composable
internal fun LockedTeaserTile(
    icon: ImageVector,
    label: String,
    maskedValue: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
        border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Text(
                text = stringResource(R.string.pro_locked_masked_format, maskedValue).take(7),
                style = TextStyle(
                    fontFamily = com.virgees.deltarun.ui.theme.SoraFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum",
                    color = colors.primaryText.copy(alpha = 0.48f)
                ),
                maxLines = 1
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.secondaryAccent.copy(alpha = 0.65f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
internal fun AnalyticsOverviewTab(summary: AthleteAnalyticsSummary) {
    val colors = LocalDeltaRunColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalyticsStatPill(
                label = stringResource(R.string.pro_label_consistency),
                value = stringResource(R.string.percent_format, summary.consistencyScore),
                accent = true,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.pro_label_peak_speed),
                value = TimeFormatter.formatSpeedKmh(summary.peakSpeedKmh),
                accent = false,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.pro_label_vo2max),
                value = if (summary.estimatedVo2Max > 0) {
                    summary.estimatedVo2Max.toString()
                } else {
                    stringResource(R.string.dash_placeholder)
                },
                accent = false,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalyticsStatPill(
                label = stringResource(R.string.pro_avg_speed_label),
                value = if (summary.avgSpeedKmh > 0.5f) {
                    TimeFormatter.formatSpeedKmh(summary.avgSpeedKmh)
                } else {
                    stringResource(R.string.dash_placeholder)
                },
                accent = false,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.pro_avg_pace_label),
                value = if (summary.avgPaceSecPerKm > 0) {
                    stringResource(
                        R.string.pace_per_km_format,
                        TimeFormatter.formatPace(summary.avgPaceSecPerKm)
                    )
                } else {
                    stringResource(R.string.dash_placeholder)
                },
                accent = false,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.stats_metric_workouts),
                value = summary.totalSessions.toString(),
                accent = false,
                modifier = Modifier.weight(1f)
            )
        }

        if (summary.totalSessions > 0) {
            val totalMix = (summary.sprintSessionsCount + summary.enduranceSessionsCount).coerceAtLeast(1)
            val sprintFraction = (summary.sprintSessionsCount.toFloat() / totalMix.toFloat()).coerceIn(0f, 1f)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pro_mix_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        )
                        Text(
                            text = stringResource(
                                R.string.pro_mix_counts_format,
                                summary.sprintSessionsCount,
                                summary.enduranceSessionsCount
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.secondaryAccent.copy(alpha = 0.4f))
                    ) {
                        if (sprintFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(sprintFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(colors.accent)
                            )
                        }
                    }
                }
            }
        }

        if (summary.trendBars.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.pro_speed_form_title),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                            if (summary.recentFormDeltaPercent != 0) {
                                val positive = summary.recentFormDeltaPercent > 0
                                val formColor = if (positive) colors.success else colors.warning
                                Surface(
                                    color = formColor.copy(alpha = 0.16f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = if (positive) {
                                            stringResource(R.string.pro_form_trend_delta_plus, summary.recentFormDeltaPercent)
                                        } else {
                                            stringResource(R.string.pro_form_trend_delta_minus, summary.recentFormDeltaPercent)
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (!colors.isDark && formColor == colors.warning) colors.primaryText else formColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(
                                R.string.pro_7d_volume_format,
                                TimeFormatter.formatKilometers(summary.weeklyDistanceMeters.toInt())
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontSize = 10.sp
                            )
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    ) {
                        val bars = summary.trendBars
                        val count = bars.size.coerceAtLeast(1)
                        val slotW = size.width / count
                        val barW = (slotW * 0.46f).coerceAtMost(28.dp.toPx())
                        val maxBarH = size.height - 14.dp.toPx()

                        val linePath = Path()
                        bars.forEachIndexed { i, bar ->
                            val cx = slotW * i + slotW * 0.5f
                            val barH = (maxBarH * bar.normalized).coerceAtLeast(6.dp.toPx())
                            val top = size.height - barH - 4.dp.toPx()
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(colors.accent, colors.maroonSurface)
                                ),
                                topLeft = Offset(cx - barW * 0.5f, top),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                            val dotPt = Offset(cx, top)
                            if (i == 0) linePath.moveTo(dotPt.x, dotPt.y) else linePath.lineTo(dotPt.x, dotPt.y)
                        }

                        if (bars.size >= 2) {
                            drawPath(
                                path = linePath,
                                color = DeltaRunGoldPeak,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        summary.trendBars.forEach { bar ->
                            Text(
                                text = bar.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontSize = 10.sp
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
internal fun AnalyticsPredictorTab(summary: AthleteAnalyticsSummary) {
    val colors = LocalDeltaRunColors.current
    if (summary.racePredictions.isEmpty()) {
        Text(
            text = stringResource(R.string.pro_predictor_empty),
            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        summary.racePredictions.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { pred ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                        border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = pred.distanceLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                            Text(
                                text = TimeFormatter.formatDurationCompact(pred.predictedMs),
                                style = TextStyle(
                                    fontFamily = com.virgees.deltarun.ui.theme.SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum",
                                    color = colors.primaryText
                                )
                            )
                            Text(
                                text = stringResource(
                                    R.string.pace_per_km_format,
                                    TimeFormatter.formatPace(pred.paceSecPerKm)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontSize = 10.sp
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
internal fun AnalyticsSplitsTab(summary: AthleteAnalyticsSummary) {
    val colors = LocalDeltaRunColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalyticsStatPill(
                label = stringResource(R.string.pro_split_100m_pace),
                value = summary.speed100Mps?.let {
                    stringResource(R.string.pro_speed_mps_format, it)
                } ?: stringResource(R.string.dash_placeholder),
                accent = summary.speed100Mps != null,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.pro_split_200m_per_100m),
                value = summary.split200Per100Sec?.let {
                    stringResource(R.string.pro_split_sec_format, it)
                } ?: stringResource(R.string.dash_placeholder),
                accent = false,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.pro_split_400m_per_100m),
                value = summary.split400Per100Sec?.let {
                    stringResource(R.string.pro_split_sec_format, it)
                } ?: stringResource(R.string.dash_placeholder),
                accent = false,
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(color = colors.divider)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.pro_lifetime_format,
                    TimeFormatter.formatKilometers(summary.totalDistanceMeters.toInt()),
                    summary.totalCaloriesKcal
                ),
                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
            )
            Text(
                text = stringResource(R.string.pro_recovery_format, summary.recoveryHoursRecommended),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.accent,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
internal fun AnalyticsStatPill(
    label: String,
    value: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
        border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = com.virgees.deltarun.ui.theme.SoraFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum",
                    color = if (accent && colors.isDark) colors.accent else colors.primaryText
                ),
                maxLines = 1
            )
        }
    }
}
