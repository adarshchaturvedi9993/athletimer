package com.virgees.deltarun.ui.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.WaterDrop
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
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.FitnessDashboardUiModel
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors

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
    val colors = LocalDeltaRunColors.current
    val waterAccent = colors.waterAccent
    val hrAccent = colors.danger
    val sleepAccent = colors.secondaryAccent

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_body_wellness_card"),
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
                    text = stringResource(R.string.stats_vitals_title).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                        letterSpacing = 0.7.sp,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (healthState.canLaunchPermissionFlow && !healthState.hasAllPermissions) {
                    Surface(
                        onClick = onRequestHealthConnect,
                        shape = CircleShape,
                        color = if (colors.isDark) ReferenceAmberBgDark else ReferenceAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ReferenceAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = stringResource(R.string.stats_unlock_vitals_cta).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                                letterSpacing = 0.5.sp,
                                color = if (colors.isDark) ReferenceAmber else colors.primaryText,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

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
                shape = RoundedCornerShape(18.dp),
                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline),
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
                                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.hydration_progress_format,
                                dashboard.todayHydrationMl,
                                settings.dailyHydrationGoalMl
                            ),
                            style = TextStyle(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = waterAccent,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(if (colors.isDark) ReferenceModalFillDark else colors.cardBackground)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(dashboard.hydrationGoalProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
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
                            shape = CircleShape,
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
                                color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                fontWeight = FontWeight.SemiBold,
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
                            shape = CircleShape,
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
                                color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline),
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
                                    fontWeight = FontWeight.SemiBold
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

                    Surface(
                        onClick = {
                            if (healthState.canWriteWeight) onOpenWeightDialog()
                            else onRequestHealthConnect()
                        },
                        color = if (colors.isDark) ReferencePrimaryBtnBottomDark else colors.accent,
                        border = BorderStroke(
                            1.dp,
                            if (colors.isDark) ReferencePrimaryBtnBorderDark.copy(alpha = 0.75f) else colors.accent
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stats_log_weight_button")
                    ) {
                        Text(
                            text = (if (healthState.canWriteWeight) {
                                stringResource(R.string.stats_log_weight_cta)
                            } else {
                                stringResource(R.string.stats_sync_hc_short)
                            }).uppercase(),
                            fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                            letterSpacing = 0.6.sp,
                            fontSize = 11.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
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
    val colors = LocalDeltaRunColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
        border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline)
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
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp
                    )
                )
            }
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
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
