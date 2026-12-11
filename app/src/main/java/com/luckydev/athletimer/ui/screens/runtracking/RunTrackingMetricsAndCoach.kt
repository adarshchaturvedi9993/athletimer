package com.luckydev.athletimer.ui.screens.runtracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.ui.TargetPaceStatus
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import kotlin.math.abs

@Composable
internal fun UnifiedCleanMetricsStrip(
    gpsTelemetry: GpsRunTelemetry,
    isCompactScreen: Boolean,
    statTileValueSp: TextUnit
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (isCompactScreen) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UnifiedCleanMetricItem(
                    label = stringResource(R.string.gps_pace_label),
                    value = stringResource(
                        R.string.pace_per_km_spaced_format,
                        TimeFormatter.formatPace(gpsTelemetry.currentPaceSecPerKm)
                    ),
                    highlight = gpsTelemetry.currentPaceSecPerKm > 0,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier.height(26.dp),
                    thickness = 1.dp,
                    color = colors.divider.copy(alpha = 0.5f)
                )
                UnifiedCleanMetricItem(
                    label = stringResource(R.string.gps_avg_pace_label),
                    value = stringResource(
                        R.string.pace_per_km_spaced_format,
                        TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm)
                    ),
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier.height(26.dp),
                    thickness = 1.dp,
                    color = colors.divider.copy(alpha = 0.5f)
                )
                UnifiedCleanMetricItem(
                    label = stringResource(R.string.gps_speed_label),
                    value = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f),
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = colors.divider.copy(alpha = 0.45f),
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (isCompactScreen) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UnifiedCleanMetricItem(
                    label = if (gpsTelemetry.stepsCount > 0) {
                        stringResource(R.string.telemetry_cadence_steps_format, gpsTelemetry.stepsCount)
                    } else {
                        stringResource(R.string.gps_cadence_label)
                    },
                    value = TimeFormatter.formatCadence(gpsTelemetry.cadenceSpm),
                    highlight = gpsTelemetry.cadenceSpm > 0,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier.height(26.dp),
                    thickness = 1.dp,
                    color = colors.divider.copy(alpha = 0.5f)
                )
                UnifiedCleanMetricItem(
                    label = stringResource(R.string.gps_elevation_label),
                    value = stringResource(
                        R.string.widget_preview_elev_plus_m_format,
                        gpsTelemetry.elevationGainMeters
                    ),
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier.height(26.dp),
                    thickness = 1.dp,
                    color = colors.divider.copy(alpha = 0.5f)
                )
                UnifiedCleanMetricItem(
                    label = stringResource(R.string.gps_calories_label),
                    value = stringResource(R.string.history_calories_format, gpsTelemetry.caloriesKcal),
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun UnifiedPaceHapticCoachCard(
    targetTimeSeconds: Int,
    targetPaceSecPerKm: Int,
    paceStatus: TargetPaceStatus,
    paceDeltaSecPerKm: Int,
    currentPaceSecPerKm: Int,
    isLocked: Boolean,
    isCompactScreen: Boolean,
    onEditGoal: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val hasTimeGoal = targetTimeSeconds > 0 && targetPaceSecPerKm > 0

    val (badgeText, badgeColor, statusIcon) = when (paceStatus) {
        TargetPaceStatus.AHEAD -> Triple(
            stringResource(R.string.pace_status_ahead),
            colors.accent,
            Icons.Filled.CheckCircle
        )
        TargetPaceStatus.ON_PACE -> Triple(
            stringResource(R.string.pace_status_on_pace),
            colors.accent,
            Icons.Filled.CheckCircle
        )
        TargetPaceStatus.SLOWER -> Triple(
            stringResource(R.string.pace_status_slower),
            colors.danger,
            Icons.Filled.Warning
        )
        TargetPaceStatus.NONE -> Triple(
            if (hasTimeGoal) {
                stringResource(R.string.custom_run_target_pace_short, TimeFormatter.formatPace(targetPaceSecPerKm))
            } else {
                stringResource(R.string.custom_run_no_target_set)
            },
            colors.secondaryAccent,
            Icons.Filled.Vibration
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_pace_haptic_coach_card"),
        shape = RoundedCornerShape(14.dp),
        color = if (paceStatus == TargetPaceStatus.SLOWER) {
            colors.danger.copy(alpha = 0.12f)
        } else {
            colors.cardBackground
        },
        border = BorderStroke(
            width = 1.dp,
            color = when (paceStatus) {
                TargetPaceStatus.SLOWER -> colors.danger.copy(alpha = 0.55f)
                TargetPaceStatus.ON_PACE, TargetPaceStatus.AHEAD -> colors.accent.copy(alpha = 0.5f)
                TargetPaceStatus.NONE -> colors.divider.copy(alpha = 0.6f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = badgeText,
                    tint = if (badgeColor == colors.accent && !colors.isDark) colors.primaryText else badgeColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (badgeColor == colors.accent && !colors.isDark) colors.primaryText else badgeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactScreen) 10.sp else 11.sp
                    ),
                    maxLines = 1
                )
            }

            if (hasTimeGoal) {
                val rightInfo = when (paceStatus) {
                    TargetPaceStatus.AHEAD -> stringResource(
                        R.string.pace_delta_ahead_detail,
                        abs(paceDeltaSecPerKm),
                        TimeFormatter.formatPace(currentPaceSecPerKm)
                    )
                    TargetPaceStatus.ON_PACE -> stringResource(
                        R.string.pace_status_on_pace_detail,
                        TimeFormatter.formatPace(currentPaceSecPerKm)
                    )
                    TargetPaceStatus.SLOWER -> stringResource(
                        R.string.pace_delta_slower_detail,
                        abs(paceDeltaSecPerKm)
                    )
                    TargetPaceStatus.NONE -> stringResource(R.string.custom_run_pace_waiting)
                }
                Text(
                    text = rightInfo,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (paceStatus == TargetPaceStatus.SLOWER) colors.danger else colors.secondaryText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompactScreen) 10.sp else 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            } else if (!isLocked) {
                Text(
                    text = stringResource(R.string.custom_run_edit_target),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onEditGoal)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
internal fun UnifiedCleanMetricItem(
    label: String,
    value: String,
    highlight: Boolean,
    valueFontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.secondaryText,
                fontSize = 9.sp,
                letterSpacing = 0.55.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = BebasNeueFontFamily,
                fontSize = valueFontSize,
                letterSpacing = 0.5.sp,
                fontFeatureSettings = "tnum",
                color = if (highlight && colors.isDark) colors.accent else colors.primaryText
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
