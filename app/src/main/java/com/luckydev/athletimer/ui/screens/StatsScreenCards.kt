package com.luckydev.athletimer.ui.screens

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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsRun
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.health.HealthConnectAvailability
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.health.StatsTimeframe
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter

@Composable
internal fun HealthConnectBannerCard(
    healthState: HealthConnectUiState,
    onConnectClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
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

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.maroonSurface.copy(alpha = if (colors.isDark) 0.45f else 0.12f),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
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
                    modifier = Modifier.size(20.dp)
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
                    shape = RoundedCornerShape(10.dp),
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
                        fontWeight = FontWeight.Bold,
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
    onShareSummary: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider),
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
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 20.sp,
                        letterSpacing = 1.2.sp,
                        color = colors.primaryText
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
                        shape = RoundedCornerShape(50),
                        color = colors.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("stats_summary_share_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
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
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(Icons.Filled.DirectionsRun, stringResource(R.string.stats_metric_steps), stepsText, Modifier.weight(1f))
                MetricCell(Icons.Filled.Route, stringResource(R.string.stats_metric_distance), distanceText, Modifier.weight(1f))
                MetricCell(Icons.Filled.LocalFireDepartment, stringResource(R.string.stats_metric_calories), caloriesText, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(Icons.Filled.Timer, stringResource(R.string.stats_metric_active_min_full), activeMinText, Modifier.weight(1f))
                MetricCell(Icons.Filled.Bolt, stringResource(R.string.stats_metric_workouts), workoutsText, Modifier.weight(1f))
                MetricCell(Icons.Filled.Terrain, stringResource(R.string.stats_metric_elevation), elevationText, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(Icons.Filled.Speed, stringResource(R.string.widget_preview_avg_pace), avgPaceText, Modifier.weight(1f))
                MetricCell(Icons.Filled.Speed, stringResource(R.string.stats_metric_top_speed), peakSpeedText, Modifier.weight(1f))
                MetricCell(Icons.Filled.DirectionsRun, stringResource(R.string.widget_preview_cadence), cadenceText, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun MetricCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp
                    )
                )
            }
            Text(
                text = value,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 18.sp,
                    fontFeatureSettings = "tnum",
                    color = colors.primaryText
                )
            )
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
    val colors = LocalAthletimerColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider),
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
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 20.sp,
                        letterSpacing = 1.2.sp,
                        color = colors.primaryText
                    )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = fitnessTier,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
