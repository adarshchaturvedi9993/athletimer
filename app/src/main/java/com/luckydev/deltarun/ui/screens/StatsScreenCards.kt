package com.luckydev.deltarun.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.health.HealthConnectAvailability
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter

@Composable
internal fun StatsSectionOverline(text: String) {
    val colors = LocalDeltaRunColors.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            color = colors.secondaryText,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp
        ),
        modifier = Modifier.padding(top = 6.dp, start = 2.dp)
    )
}

@Composable
internal fun HealthConnectBannerCard(
    healthState: HealthConnectUiState,
    onConnectClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = colors.onAccent
    val statusText = when {
        healthState.availability == HealthConnectAvailability.NOT_SUPPORTED ->
            stringResource(R.string.stats_hc_banner_unsupported)
        healthState.availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
            stringResource(R.string.stats_hc_banner_install)
        healthState.grantedPermissionsCount > 0 ->
            stringResource(
                R.string.stats_hc_banner_partial,
                healthState.grantedPermissionsCount,
                healthState.totalPermissionsCount
            )
        else -> stringResource(R.string.stats_hc_banner_connect)
    }

    com.luckydev.deltarun.ui.components.GlassCard(
        shape = RoundedCornerShape(20.dp),
        highlighted = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_hc_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.primaryText)
                )
            }

            if (healthState.availability != HealthConnectAvailability.NOT_SUPPORTED) {
                Button(
                    onClick = if (healthState.canLaunchPermissionFlow) onConnectClick else onOpenSettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("stats_connect_hc_button")
                ) {
                    Text(
                        text = if (healthState.needsInstallOrUpdate) {
                            stringResource(R.string.bg_perm_hc_install)
                        } else {
                            stringResource(R.string.stats_connect_cta)
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun PeriodTelemetryGrid(
    timeframe: StatsTimeframe,
    stepsText: String,
    distanceText: String,
    caloriesText: String,
    activeMinText: String,
    workoutsText: String,
    elevationText: String,
    avgPaceText: String,
    peakSpeedText: String,
    cadenceText: String,
    avgStepsDayText: String,
    onShareSummary: () -> Unit,
    stepsDeltaPercent: Int? = null,
    distanceDeltaPercent: Int? = null,
    caloriesDeltaPercent: Int? = null,
    workoutsDeltaPercent: Int? = null
) {
    val colors = LocalDeltaRunColors.current
    com.luckydev.deltarun.ui.components.GlassCard(
        shape = RoundedCornerShape(22.dp),
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_period_telemetry_grid")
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
                    text = stringResource(R.string.stats_period_summary_format, timeframe.label),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = avgStepsDayText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Surface(
                        onClick = onShareSummary,
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceSubtle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stats_summary_share_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.action_share_card),
                                tint = colors.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_share_card),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.accent,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.AutoMirrored.Filled.DirectionsRun,
                    label = stringResource(R.string.stats_metric_steps),
                    value = stepsText,
                    modifier = Modifier.weight(1f),
                    deltaPercent = stepsDeltaPercent
                )
                MetricCell(
                    icon = Icons.Filled.Route,
                    label = stringResource(R.string.stats_metric_distance),
                    value = distanceText,
                    modifier = Modifier.weight(1f),
                    deltaPercent = distanceDeltaPercent
                )
                MetricCell(
                    icon = Icons.Filled.LocalFireDepartment,
                    label = stringResource(R.string.stats_metric_calories),
                    value = caloriesText,
                    modifier = Modifier.weight(1f),
                    deltaPercent = caloriesDeltaPercent
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(Icons.Filled.Timer, stringResource(R.string.stats_metric_active_min_full), activeMinText, Modifier.weight(1f))
                MetricCell(
                    icon = Icons.Filled.Bolt,
                    label = stringResource(R.string.stats_metric_workouts),
                    value = workoutsText,
                    modifier = Modifier.weight(1f),
                    deltaPercent = workoutsDeltaPercent
                )
                MetricCell(Icons.Filled.Terrain, stringResource(R.string.stats_metric_elevation), elevationText, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(Icons.Filled.Speed, stringResource(R.string.widget_preview_avg_pace), avgPaceText, Modifier.weight(1f))
                MetricCell(Icons.Filled.Speed, stringResource(R.string.stats_metric_top_speed), peakSpeedText, Modifier.weight(1f))
                MetricCell(Icons.AutoMirrored.Filled.DirectionsRun, stringResource(R.string.widget_preview_cadence), cadenceText, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun MetricCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    deltaPercent: Int? = null
) {
    val colors = LocalDeltaRunColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.glassFillSubtle,
        border = BorderStroke(
            0.75.dp,
            com.luckydev.deltarun.ui.components.rememberGlassBorderBrush()
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.secondaryAccent,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp
                    )
                )
            }
            Text(
                text = value,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    fontFeatureSettings = "tnum",
                    color = colors.primaryText
                )
            )
            if (deltaPercent != null) {
                val isPositive = deltaPercent >= 0
                val deltaText = if (isPositive) "+$deltaPercent%" else "$deltaPercent%"
                Text(
                    text = deltaText,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isPositive) colors.success else colors.danger,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

@Composable
internal fun PerformanceReadinessCard(
    consistencyScore: Int,
    estimatedVo2Max: Int,
    fitnessTier: String,
    recoveryHours: Int,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    showCentiseconds: Boolean
) {
    val colors = LocalDeltaRunColors.current
    com.luckydev.deltarun.ui.components.GlassCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_readiness_card")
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
                    text = stringResource(R.string.stats_readiness_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.accent.copy(alpha = 0.13f)
                ) {
                    Text(
                        text = fitnessTier,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accent,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            val dashPlaceholder = stringResource(R.string.dash_placeholder)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.Filled.Bolt,
                    label = stringResource(R.string.pro_label_consistency),
                    value = if (consistencyScore > 0) stringResource(R.string.percent_format, consistencyScore) else dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Favorite,
                    label = stringResource(R.string.stats_metric_est_vo2max),
                    value = if (estimatedVo2Max > 0) estimatedVo2Max.toString() else dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.stats_metric_recovery),
                    value = stringResource(R.string.stats_recovery_hours_format, recoveryHours),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.personal_best_100m),
                    value = best100m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.personal_best_200m),
                    value = best200m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.personal_best_400m),
                    value = best400m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
