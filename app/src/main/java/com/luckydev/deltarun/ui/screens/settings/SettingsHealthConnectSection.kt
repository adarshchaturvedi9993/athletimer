package com.luckydev.deltarun.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.health.HealthConnectAvailability
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.ui.components.PermissionActionRow
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun SettingsHealthConnectSection(
    healthConnectState: HealthConnectUiState,
    totalSessionCount: Int,
    onRequestHealthConnectPermissions: () -> Unit,
    onSyncAllToHealthConnect: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    SettingsSection(title = stringResource(R.string.hc_section_title)) {
        val (hcBadgeLabel, hcBadgeTint) = when {
            healthConnectState.availability == HealthConnectAvailability.NOT_SUPPORTED ->
                stringResource(R.string.hc_status_unsupported) to colors.secondaryText
            healthConnectState.availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                stringResource(R.string.hc_status_install_needed) to colors.danger
            healthConnectState.hasAllPermissions ->
                stringResource(
                    R.string.hc_status_connected,
                    healthConnectState.grantedPermissionsCount,
                    healthConnectState.totalPermissionsCount
                ) to colors.success
            else ->
                stringResource(R.string.hc_status_needs_perm) to colors.accent
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.bg_perm_hc_desc),
                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            )
            Surface(
                color = hcBadgeTint.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = hcBadgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = hcBadgeTint,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        PermissionActionRow(
            icon = Icons.Filled.Favorite,
            title = stringResource(R.string.bg_perm_hc_title),
            subtitle = stringResource(
                R.string.settings_hc_perms_active_format,
                healthConnectState.grantedPermissionsCount,
                healthConnectState.totalPermissionsCount
            ),
            granted = healthConnectState.hasAllPermissions,
            enabled = healthConnectState.availability != HealthConnectAvailability.NOT_SUPPORTED,
            actionLabel = when (healthConnectState.availability) {
                HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                    stringResource(R.string.bg_perm_hc_install)
                HealthConnectAvailability.NOT_SUPPORTED ->
                    stringResource(R.string.bg_perm_hc_unsupported)
                HealthConnectAvailability.AVAILABLE ->
                    stringResource(R.string.bg_perm_grant)
            },
            onGrantClick = onRequestHealthConnectPermissions,
            testTag = "settings_grant_health_connect"
        )

        if (healthConnectState.grantedPermissionsCount > 0) {
            HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
            Text(
                text = stringResource(R.string.hc_today_summary_label),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryAccent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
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
            Spacer(modifier = Modifier.height(6.dp))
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

        healthConnectState.lastSyncMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall.copy(color = colors.success),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        healthConnectState.lastError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.labelSmall.copy(color = colors.danger),
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        Text(
            text = stringResource(R.string.hc_daily_auto_sync_note),
            style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
            modifier = Modifier.padding(top = 8.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSyncAllToHealthConnect,
                enabled = totalSessionCount > 0 && !healthConnectState.isSyncing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1.15f)
                    .testTag("settings_sync_health_connect_button")
            ) {
                if (healthConnectState.isSyncing) {
                    CircularProgressIndicator(
                        color = colors.onAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.hc_syncing_cta),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.hc_sync_now_cta),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenHealthConnectSettings,
                enabled = healthConnectState.availability != HealthConnectAvailability.NOT_SUPPORTED,
                border = BorderStroke(0.5.dp, colors.hairline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_open_health_connect_button")
            ) {
                Text(
                    text = stringResource(R.string.hc_open_settings_cta),
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold,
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
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(12.dp)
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
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp
                ),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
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
