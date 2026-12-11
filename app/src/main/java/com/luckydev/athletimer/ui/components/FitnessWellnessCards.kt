package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.FitnessDashboardUiModel
import com.luckydev.athletimer.domain.model.UnifiedWorkoutItem
import com.luckydev.athletimer.health.HealthConnectAvailability
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import java.util.Locale

@Composable
fun BodyAndWellnessCard(
    dashboard: FitnessDashboardUiModel,
    healthState: HealthConnectUiState,
    settings: AppSettings,
    onLogHydrationMl: (Int) -> Unit,
    onOpenWeightDialog: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val waterAccent = colors.waterAccent
    val hrAccent = colors.danger
    val sleepAccent = colors.secondaryAccent

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_body_wellness_card"),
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
                    text = stringResource(R.string.stats_vitals_title),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 20.sp,
                        letterSpacing = 1.2.sp,
                        color = colors.primaryText
                    )
                )
                if (healthState.canLaunchPermissionFlow && !healthState.hasAllPermissions) {
                    Surface(
                        onClick = onRequestHealthConnect,
                        shape = RoundedCornerShape(50),
                        color = colors.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = stringResource(R.string.stats_unlock_vitals_cta),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Heart Rate + Resting HR + Sleep row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VitalTile(
                    icon = Icons.Filled.Favorite,
                    iconTint = hrAccent,
                    label = stringResource(R.string.stats_heart_rate_label),
                    value = if (healthState.todayAvgHeartRateBpm > 0) {
                        stringResource(R.string.vitals_bpm_format, healthState.todayAvgHeartRateBpm)
                    } else {
                        stringResource(R.string.dash_placeholder)
                    },
                    subValue = when {
                        healthState.todayMinHeartRateBpm > 0 && healthState.todayMaxHeartRateBpm > 0 ->
                            stringResource(
                                R.string.vitals_bpm_range_format,
                                healthState.todayMinHeartRateBpm,
                                healthState.todayMaxHeartRateBpm
                            )
                        healthState.latestRestingHeartRateBpm > 0 ->
                            stringResource(R.string.vitals_rhr_short_format, healthState.latestRestingHeartRateBpm)
                        healthState.canReadHeartRate -> stringResource(R.string.vitals_no_hr_today)
                        else -> stringResource(R.string.vitals_sync_hc)
                    },
                    modifier = Modifier.weight(1f)
                )
                VitalTile(
                    icon = Icons.Filled.Bedtime,
                    iconTint = sleepAccent,
                    label = stringResource(R.string.stats_sleep_label),
                    value = if (healthState.lastNightSleepMinutes > 0) {
                        val h = healthState.lastNightSleepMinutes / 60
                        val m = healthState.lastNightSleepMinutes % 60
                        stringResource(R.string.vitals_sleep_duration_format, h, m)
                    } else {
                        stringResource(R.string.dash_placeholder)
                    },
                    subValue = when {
                        healthState.latestRestingHeartRateBpm > 0 ->
                            stringResource(R.string.vitals_rest_hr_format, healthState.latestRestingHeartRateBpm)
                        healthState.canReadSleep -> stringResource(R.string.vitals_last_30h_sleep)
                        else -> stringResource(R.string.vitals_sync_hc)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Hydration tracker + one-tap logging
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.secondaryBackground,
                border = BorderStroke(1.dp, colors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(
                                imageVector = Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = waterAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.stats_hydration_label),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.hydration_progress_format,
                                dashboard.todayHydrationMl,
                                settings.dailyHydrationGoalMl
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = waterAccent,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.cardBackground)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(dashboard.hydrationGoalProgress)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(waterAccent)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (healthState.canWriteHydration) onLogHydrationMl(250)
                                else onRequestHealthConnect()
                            },
                            border = BorderStroke(1.dp, waterAccent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("stats_add_water_250")
                        ) {
                            Text(
                                text = stringResource(
                                    if (healthState.canWriteHydration) R.string.hydration_plus_250
                                    else R.string.stats_connect_water
                                ),
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (healthState.canWriteHydration) onLogHydrationMl(500)
                                else onRequestHealthConnect()
                            },
                            border = BorderStroke(1.dp, waterAccent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("stats_add_water_500")
                        ) {
                            Text(
                                text = stringResource(
                                    if (healthState.canWriteHydration) R.string.hydration_plus_500
                                    else R.string.stats_sync_hc_short
                                ),
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Weight Check-in row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.secondaryBackground,
                border = BorderStroke(1.dp, colors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonitorWeight,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.stats_weight_label),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = if (healthState.latestWeightKg > 0f) {
                                    val datePart = healthState.latestWeightDateLabel?.let { " · $it" } ?: ""
                                    stringResource(R.string.weight_kg_format, healthState.latestWeightKg, datePart)
                                } else {
                                    stringResource(R.string.stats_weight_empty)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (healthState.canWriteWeight) onOpenWeightDialog()
                            else onRequestHealthConnect()
                        },
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stats_log_weight_button")
                    ) {
                        Text(
                            text = if (healthState.canWriteWeight) {
                                stringResource(R.string.stats_log_weight_cta)
                            } else {
                                stringResource(R.string.stats_sync_hc_short)
                            },
                            color = colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VitalTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    subValue: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                )
            }
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 24.sp,
                    fontFeatureSettings = "tnum",
                    color = colors.primaryText
                )
            )
            Text(
                text = subValue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = 10.sp
                )
            )
        }
    }
}

@Composable
fun SyncedWorkoutsFeedCard(
    workouts: List<UnifiedWorkoutItem>,
    healthState: HealthConnectUiState,
    hasLocalSessions: Boolean,
    onSyncAll: () -> Unit,
    onOpenHistory: () -> Unit,
    onShareWorkout: ((UnifiedWorkoutItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_workouts_feed_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_synced_workouts_title),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 20.sp,
                            letterSpacing = 1.2.sp,
                            color = colors.primaryText
                        )
                    )
                    Text(
                        text = stringResource(R.string.stats_synced_workouts_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                    )
                }

                Button(
                    onClick = onSyncAll,
                    enabled = healthState.availability == HealthConnectAvailability.AVAILABLE &&
                        healthState.grantedPermissionsCount > 0 &&
                        hasLocalSessions &&
                        !healthState.isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("stats_sync_all_button")
                ) {
                    if (healthState.isSyncing) {
                        CircularProgressIndicator(
                            color = primaryContentColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.hc_syncing_cta), fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(stringResource(R.string.stats_sync_btn), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (workouts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.secondaryBackground,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stats_no_workouts_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = stringResource(R.string.stats_no_workouts_desc),
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                        )
                    }
                }
            } else {
                workouts.take(6).forEachIndexed { idx, item ->
                    val canShareRow = onShareWorkout != null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (canShareRow) {
                                    Modifier.clickable { onShareWorkout?.invoke(item) }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (item.isFromHealthConnectExternal) {
                                    Icons.Filled.Bolt
                                } else {
                                    Icons.Filled.DirectionsRun
                                },
                                contentDescription = null,
                                tint = if (item.isFromHealthConnectExternal) colors.success else colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = item.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = colors.primaryText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = stringResource(
                                        R.string.two_part_dot_format,
                                        item.subtitle,
                                        TimeFormatter.formatDateUpper(item.timestampMs)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryText,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = TimeFormatter.formatDurationCompact(item.durationMs),
                                    style = TextStyle(
                                        fontFamily = BebasNeueFontFamily,
                                        fontSize = 18.sp,
                                        fontFeatureSettings = "tnum",
                                        color = colors.primaryText
                                    )
                                )
                                if (item.distanceMeters > 0) {
                                    Text(
                                        text = TimeFormatter.formatKilometers(item.distanceMeters),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.secondaryText,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                            if (canShareRow) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = stringResource(R.string.action_share_card),
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    if (idx < workouts.take(6).lastIndex) {
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.55f))
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenHistory,
                border = BorderStroke(1.dp, colors.divider),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("stats_open_history_button")
            ) {
                Text(
                    text = stringResource(R.string.stats_view_full_history_cta),
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
