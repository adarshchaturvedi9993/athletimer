package com.virgees.deltarun.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.health.HealthConnectAvailability
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceDangerRed
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceEmeraldInk
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnDark
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily

/**
 * Matches 22_settings.png HEALTH CONNECT & ACTIVITY SYNC card:
 * Title left + solid emerald CONNECTED (X/Y) pill right,
 * 2-button pill row (TODAY IN HC | SYNC PAST RUNS),
 * full-width dark inset button (OPEN HEALTH CONNECT).
 */
@Composable
internal fun SettingsHealthConnectSection(
    healthConnectState: HealthConnectUiState,
    totalSessionCount: Int,
    onRequestHealthConnectPermissions: () -> Unit,
    onSyncAllToHealthConnect: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    var showTodaySummary by remember { mutableStateOf(false) }

    val (hcBadgeLabel, hcBadgeBg, hcBadgeInk) = when {
        healthConnectState.availability == HealthConnectAvailability.NOT_SUPPORTED -> Triple(
            stringResource(R.string.hc_status_unsupported).uppercase(),
            if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
            colors.secondaryText
        )
        healthConnectState.availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> Triple(
            stringResource(R.string.hc_status_install_needed).uppercase(),
            if (colors.isDark) ReferenceDangerRed else colors.danger,
            Color.White
        )
        healthConnectState.hasAllPermissions -> Triple(
            stringResource(
                R.string.hc_status_connected,
                healthConnectState.grantedPermissionsCount,
                healthConnectState.totalPermissionsCount
            ).uppercase(),
            ReferenceEmeraldBright,
            ReferenceEmeraldInk
        )
        else -> Triple(
            stringResource(R.string.hc_status_needs_perm).uppercase(),
            ReferenceAmberSolid,
            ReferenceAmberInk
        )
    }

    SettingsSection(
        title = stringResource(R.string.hc_section_title),
        trailingContent = {
            Surface(
                color = hcBadgeBg,
                shape = CircleShape
            ) {
                Text(
                    text = hcBadgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = hcBadgeInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    ),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        // 2-button pill row: TODAY IN HC | SYNC PAST RUNS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HcActionPillButton(
                label = if (healthConnectState.grantedPermissionsCount > 0) {
                    stringResource(R.string.hc_today_summary_label)
                } else {
                    stringResource(R.string.bg_perm_grant)
                },
                enabled = healthConnectState.availability != HealthConnectAvailability.NOT_SUPPORTED,
                onClick = {
                    if (healthConnectState.grantedPermissionsCount > 0) {
                        showTodaySummary = !showTodaySummary
                    } else {
                        onRequestHealthConnectPermissions()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_grant_health_connect")
            )

            HcActionPillButton(
                label = if (healthConnectState.isSyncing) {
                    stringResource(R.string.hc_syncing_cta)
                } else {
                    stringResource(R.string.hc_sync_now_cta)
                },
                enabled = totalSessionCount > 0 && !healthConnectState.isSyncing,
                isLoading = healthConnectState.isSyncing,
                onClick = onSyncAllToHealthConnect,
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_sync_health_connect_button")
            )
        }

        // Full-width dark inset button: OPEN HEALTH CONNECT
        HcActionPillButton(
            label = stringResource(R.string.hc_open_settings_cta),
            enabled = healthConnectState.availability != HealthConnectAvailability.NOT_SUPPORTED,
            inset = true,
            onClick = onOpenHealthConnectSettings,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_open_health_connect_button")
        )

        AnimatedVisibility(
            visible = showTodaySummary && healthConnectState.grantedPermissionsCount > 0,
            enter = fadeIn(tween(160)) + expandVertically(tween(180)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HealthMetricPill(
                        label = stringResource(R.string.settings_hc_pill_steps),
                        value = healthConnectState.todaySteps.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    HealthMetricPill(
                        label = stringResource(R.string.settings_hc_pill_distance),
                        value = stringResource(R.string.settings_hc_meters_format, healthConnectState.todayDistanceMeters),
                        modifier = Modifier.weight(1f)
                    )
                    HealthMetricPill(
                        label = stringResource(R.string.settings_hc_pill_burn),
                        value = stringResource(R.string.settings_hc_kcal_format, healthConnectState.todayCaloriesKcal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HealthMetricPill(
                        label = stringResource(R.string.settings_hc_pill_active),
                        value = stringResource(R.string.settings_hc_min_format, healthConnectState.todayActiveMinutes),
                        modifier = Modifier.weight(1f)
                    )
                    HealthMetricPill(
                        label = stringResource(R.string.settings_hc_pill_water),
                        value = stringResource(R.string.settings_hc_ml_format, healthConnectState.todayHydrationMl),
                        modifier = Modifier.weight(1f)
                    )
                    HealthMetricPill(
                        label = stringResource(R.string.settings_hc_pill_avg_hr),
                        value = if (healthConnectState.todayAvgHeartRateBpm > 0) {
                            stringResource(R.string.vitals_bpm_format, healthConnectState.todayAvgHeartRateBpm)
                        } else {
                            stringResource(R.string.dash_placeholder)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        healthConnectState.lastSyncMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall.copy(color = colors.success)
            )
        }
        healthConnectState.lastError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.labelSmall.copy(color = colors.danger)
            )
        }
    }
}

@Composable
private fun HcActionPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    inset: Boolean = false,
    isLoading: Boolean = false
) {
    val colors = LocalDeltaRunColors.current
    val bg = when {
        inset && colors.isDark -> ReferenceInsetFillDark
        inset -> colors.cardBackground
        colors.isDark -> ReferenceSecondaryBtnDark
        else -> colors.surfaceSubtle
    }
    val border = when {
        inset && colors.isDark -> ReferenceInsetBorderDark
        inset -> colors.hairline
        colors.isDark -> ReferenceSecondaryBtnBorderDark
        else -> colors.hairline
    }
    val ink = if (enabled) {
        if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    } else {
        colors.secondaryText.copy(alpha = 0.5f)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = ink,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.6.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HealthMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    Surface(
        modifier = modifier,
        color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            0.75.dp,
            if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    color = colors.secondaryText,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp
                ),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SoraFontFamily,
                    fontFeatureSettings = "tnum",
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
