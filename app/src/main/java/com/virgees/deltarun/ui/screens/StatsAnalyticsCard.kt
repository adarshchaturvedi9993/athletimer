package com.virgees.deltarun.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.FitnessDashboardUiModel
import com.virgees.deltarun.health.StatsTimeframe
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.TimeFormatter

@Composable
internal fun PeriodDataAnalyticsCard(
    dashboard: FitnessDashboardUiModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val dash = stringResource(R.string.dash_placeholder)
    val periodAnalytics = dashboard.periodAnalytics
    val comparisonLabel = when (dashboard.timeframe) {
        StatsTimeframe.TODAY -> stringResource(R.string.stats_vs_yesterday)
        StatsTimeframe.WEEK_7D -> stringResource(R.string.stats_vs_prior_7d)
        StatsTimeframe.MONTH_30D -> stringResource(R.string.stats_vs_prior_30d)
    }

    ReferenceModalCard(
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_period_analytics_card")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_analytics_title_format, dashboard.timeframe.label),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = comparisonLabel,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                    )
                }

                val formDelta = periodAnalytics.recentFormDeltaPercent
                val badgeText = when {
                    formDelta > 0 -> stringResource(R.string.pro_form_trend_delta_plus, formDelta)
                    formDelta < 0 -> stringResource(R.string.pro_form_trend_delta_minus, formDelta)
                    else -> periodAnalytics.fitnessTier
                }
                val badgeColor = when {
                    formDelta > 0 -> colors.success
                    formDelta < 0 -> colors.danger
                    else -> colors.accent
                }
                Surface(
                    shape = CircleShape,
                    color = badgeColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, badgeColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Period comparison pill strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ComparisonDeltaChip(
                    label = stringResource(R.string.stats_metric_steps),
                    delta = dashboard.periodStepsDeltaPercent,
                    modifier = Modifier.weight(1f)
                )
                ComparisonDeltaChip(
                    label = stringResource(R.string.stats_metric_distance),
                    delta = dashboard.periodDistanceDeltaPercent,
                    modifier = Modifier.weight(1f)
                )
                ComparisonDeltaChip(
                    label = stringResource(R.string.stats_metric_calories),
                    delta = dashboard.periodCaloriesDeltaPercent,
                    modifier = Modifier.weight(1f)
                )
                ComparisonDeltaChip(
                    label = stringResource(R.string.stats_metric_workouts),
                    delta = dashboard.periodWorkoutsDeltaPercent,
                    modifier = Modifier.weight(1f)
                )
            }

            // Deep speed, pace, longest run, duration, burn rate & load metrics
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.Filled.Speed,
                    label = stringResource(R.string.pro_avg_speed_label),
                    value = if (dashboard.periodAvgSpeedKmh > 0.2f) {
                        stringResource(R.string.stats_kmh_format, dashboard.periodAvgSpeedKmh)
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.stats_metric_fastest_pace),
                    value = if (dashboard.periodFastestPaceSecPerKm > 0) {
                        stringResource(
                            R.string.pace_per_km_spaced_format,
                            TimeFormatter.formatPace(dashboard.periodFastestPaceSecPerKm)
                        )
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Route,
                    label = stringResource(R.string.stats_metric_longest_run),
                    value = if (dashboard.periodLongestRunMeters > 0) {
                        TimeFormatter.formatKilometers(dashboard.periodLongestRunMeters)
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.stats_metric_total_time),
                    value = if (dashboard.periodTotalDurationMs > 0L) {
                        TimeFormatter.formatDurationCompact(dashboard.periodTotalDurationMs)
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.LocalFireDepartment,
                    label = stringResource(R.string.stats_metric_burn_rate),
                    value = if (dashboard.periodBurnRateKcalPerMin > 0.1f) {
                        stringResource(R.string.stats_burn_rate_format, dashboard.periodBurnRateKcalPerMin)
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Bolt,
                    label = stringResource(R.string.stats_metric_effort_load),
                    value = if (dashboard.periodTotalEffort > 0) {
                        dashboard.periodTotalEffort.toString()
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.Filled.CalendarToday,
                    label = stringResource(R.string.stats_metric_active_days),
                    value = stringResource(
                        R.string.stats_active_days_ratio_format,
                        dashboard.periodActiveDaysCount,
                        dashboard.timeframe.daysCount
                    ),
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.AutoMirrored.Filled.DirectionsRun,
                    label = stringResource(R.string.pro_label_consistency),
                    value = if (periodAnalytics.consistencyScore > 0) {
                        stringResource(R.string.percent_format, periodAnalytics.consistencyScore)
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Favorite,
                    label = stringResource(R.string.stats_metric_est_vo2max),
                    value = if (periodAnalytics.estimatedVo2Max > 0) {
                        periodAnalytics.estimatedVo2Max.toString()
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            val totalMixSessions = periodAnalytics.sprintSessionsCount + periodAnalytics.enduranceSessionsCount
            if (totalMixSessions > 0) {
                val sprintFraction = (periodAnalytics.sprintSessionsCount.toFloat() / totalMixSessions.toFloat())
                    .coerceIn(0.06f, 0.94f)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pro_mix_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Text(
                            text = stringResource(
                                R.string.pro_mix_counts_format,
                                periodAnalytics.sprintSessionsCount,
                                periodAnalytics.enduranceSessionsCount
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.surfaceSubtle),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (periodAnalytics.sprintSessionsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(sprintFraction)
                                    .fillMaxHeight()
                                    .background(colors.accent)
                            )
                        }
                        if (periodAnalytics.enduranceSessionsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(1f - sprintFraction)
                                    .fillMaxHeight()
                                    .background(colors.secondaryAccent)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = colors.accent
                        )
                        Text(
                            text = stringResource(R.string.stats_analytics_empty_period_hint, dashboard.timeframe.label),
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonDeltaChip(
    label: String,
    delta: Int?,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val dash = stringResource(R.string.dash_placeholder)
    val valueColor = when {
        delta == null -> colors.secondaryText
        delta >= 0 -> colors.success
        else -> colors.danger
    }
    val deltaText = when {
        delta == null -> dash
        delta >= 0 -> "+$delta%"
        else -> "$delta%"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
        border = BorderStroke(0.75.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                maxLines = 1,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = 9.sp
                )
            )
            Text(
                text = deltaText,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = valueColor,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
