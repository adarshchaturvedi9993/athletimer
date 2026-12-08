package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectUiState
import com.example.location.BackgroundReadinessState
import com.example.location.BackgroundReadinessStatus
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors

@Composable
fun BackgroundRunPermissionsDialog(
    readiness: BackgroundReadinessState,
    healthConnectState: HealthConnectUiState = HealthConnectUiState(),
    onGrantFineLocation: () -> Unit,
    onGrantBackgroundLocation: () -> Unit,
    onGrantActivityRecognition: () -> Unit = {},
    onRequestHealthConnectPermissions: () -> Unit = {},
    onGrantNotifications: () -> Unit,
    onRequestUnrestrictedBattery: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        titleContentColor = colors.primaryText,
        textContentColor = colors.secondaryText,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.bg_guard_title),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 22.sp,
                            letterSpacing = 1.2.sp,
                            color = colors.primaryText
                        )
                    )
                    BackgroundStatusPill(status = readiness.status)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.bg_guard_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                )

                PermissionActionRow(
                    icon = Icons.Filled.MyLocation,
                    title = stringResource(R.string.bg_perm_fine_title),
                    subtitle = stringResource(R.string.bg_perm_fine_desc),
                    granted = readiness.hasFineLocation,
                    onGrantClick = onGrantFineLocation,
                    testTag = "bg_dialog_grant_fine"
                )
                HorizontalDivider(color = colors.divider)
                PermissionActionRow(
                    icon = Icons.Filled.LocationOn,
                    title = stringResource(R.string.bg_perm_background_title),
                    subtitle = stringResource(R.string.bg_perm_background_desc),
                    granted = readiness.hasBackgroundLocation,
                    enabled = readiness.hasFineLocation,
                    onGrantClick = onGrantBackgroundLocation,
                    testTag = "bg_dialog_grant_background"
                )
                HorizontalDivider(color = colors.divider)
                PermissionActionRow(
                    icon = Icons.Filled.DirectionsRun,
                    title = stringResource(R.string.bg_perm_activity_title),
                    subtitle = stringResource(R.string.bg_perm_activity_desc),
                    granted = readiness.hasActivityRecognition,
                    onGrantClick = onGrantActivityRecognition,
                    testTag = "bg_dialog_grant_activity"
                )
                HorizontalDivider(color = colors.divider)
                PermissionActionRow(
                    icon = Icons.Filled.Favorite,
                    title = stringResource(R.string.bg_perm_hc_title),
                    subtitle = stringResource(R.string.bg_perm_hc_desc),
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
                    testTag = "bg_dialog_grant_health_connect"
                )
                HorizontalDivider(color = colors.divider)
                PermissionActionRow(
                    icon = Icons.Filled.NotificationsActive,
                    title = stringResource(R.string.bg_perm_notif_title),
                    subtitle = stringResource(R.string.bg_perm_notif_desc),
                    granted = readiness.hasNotifications,
                    onGrantClick = onGrantNotifications,
                    testTag = "bg_dialog_grant_notifications"
                )
                HorizontalDivider(color = colors.divider)
                PermissionActionRow(
                    icon = Icons.Filled.BatteryChargingFull,
                    title = stringResource(R.string.bg_perm_battery_title),
                    subtitle = stringResource(R.string.bg_perm_battery_desc),
                    granted = readiness.isIgnoringBatteryOptimizations,
                    onGrantClick = onRequestUnrestrictedBattery,
                    testTag = "bg_dialog_grant_battery"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = primaryContentColor
                ),
                modifier = Modifier.testTag("bg_dialog_done_button")
            ) {
                Text(
                    text = stringResource(R.string.bg_perm_done),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (!readiness.isFullyUnrestricted || !healthConnectState.hasAllPermissions) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        }
    )
}

@Composable
fun BackgroundStatusPill(status: BackgroundReadinessStatus) {
    val colors = LocalAthletimerColors.current
    val (label, tint) = when (status) {
        BackgroundReadinessStatus.UNLIMITED_READY -> stringResource(R.string.bg_guard_ready_badge) to Color(0xFF22C55E)
        BackgroundReadinessStatus.PARTIAL_LIMITED -> stringResource(R.string.bg_guard_limited_badge) to colors.accent
        BackgroundReadinessStatus.BLOCKED -> stringResource(R.string.bg_guard_blocked_badge) to colors.danger
    }

    Surface(
        color = tint.copy(alpha = 0.15f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = tint,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.7.sp
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PermissionActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    enabled: Boolean = true,
    actionLabel: String? = null,
    onGrantClick: () -> Unit,
    testTag: String
) {
    val colors = LocalAthletimerColors.current
    val buttonText = actionLabel ?: stringResource(R.string.bg_perm_grant)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) Color(0xFF22C55E) else colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 10.sp
                    )
                )
            }
        }

        if (granted) {
            Surface(
                color = Color(0xFF22C55E).copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.45f))
            ) {
                Text(
                    text = stringResource(R.string.bg_perm_granted),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF22C55E),
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        } else {
            OutlinedButton(
                onClick = onGrantClick,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (enabled) colors.accent else colors.divider),
                modifier = Modifier
                    .height(34.dp)
                    .testTag(testTag)
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (enabled) colors.accent else colors.secondaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}
