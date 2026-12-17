package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.deltarun.R
import com.luckydev.deltarun.health.HealthConnectAvailability
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.location.BackgroundReadinessStatus
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
fun BackgroundRunPermissionsDialog(
    readiness: BackgroundReadinessState,
    healthConnectState: HealthConnectUiState = HealthConnectUiState(),
    pendingStartBlocked: Boolean = false,
    onGrantFineLocation: () -> Unit,
    onGrantBackgroundLocation: () -> Unit,
    onGrantActivityRecognition: () -> Unit = {},
    onRequestHealthConnectPermissions: () -> Unit = {},
    onGrantNotifications: () -> Unit,
    onRequestUnrestrictedBattery: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = colors.onAccent
    val hcSupported = healthConnectState.availability != HealthConnectAvailability.NOT_SUPPORTED
    val hcSatisfied = !hcSupported || healthConnectState.hasCorePermissions
    val allMandatoryGranted = readiness.hasFineLocation &&
        readiness.hasBackgroundLocation &&
        readiness.hasActivityRecognition &&
        hcSatisfied &&
        readiness.hasNotifications &&
        readiness.isIgnoringBatteryOptimizations

    val totalMandatory = if (hcSupported) 6 else 5
    val grantedCount = listOfNotNull(
        readiness.hasFineLocation,
        readiness.hasBackgroundLocation,
        readiness.hasActivityRecognition,
        if (hcSupported) healthConnectState.hasCorePermissions else null,
        readiness.hasNotifications,
        readiness.isIgnoringBatteryOptimizations
    ).count { it }

    val nextAction: (() -> Unit)? = when {
        !readiness.hasFineLocation -> onGrantFineLocation
        !readiness.hasBackgroundLocation -> onGrantBackgroundLocation
        !readiness.hasActivityRecognition -> onGrantActivityRecognition
        hcSupported && !healthConnectState.hasCorePermissions -> onRequestHealthConnectPermissions
        !readiness.hasNotifications -> onGrantNotifications
        !readiness.isIgnoringBatteryOptimizations -> onRequestUnrestrictedBattery
        else -> null
    }

    val hcActionLabel = when (healthConnectState.availability) {
        HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
            stringResource(R.string.bg_perm_hc_install)
        HealthConnectAvailability.NOT_SUPPORTED ->
            stringResource(R.string.bg_perm_hc_unsupported)
        HealthConnectAvailability.AVAILABLE ->
            stringResource(R.string.bg_perm_grant)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("bg_permissions_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colors.cardBackground,
            border = BorderStroke(0.5.dp, colors.hairline),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header row: Shield + Title + Status + Counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = stringResource(R.string.bg_guard_title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = colors.primaryText
                                )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BackgroundStatusPill(status = readiness.status)
                                Text(
                                    text = stringResource(R.string.bg_perm_counter, grantedCount, totalMandatory),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryText,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.bg_guard_subtitle),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colors.secondaryText,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                )

                val readinessFraction = if (totalMandatory > 0) {
                    (grantedCount.toFloat() / totalMandatory.toFloat()).coerceIn(0f, 1f)
                } else {
                    1f
                }
                LinearProgressIndicator(
                    progress = { readinessFraction },
                    color = if (allMandatoryGranted) colors.success else colors.accent,
                    trackColor = colors.surfaceSubtle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )

                if (pendingStartBlocked && !allMandatoryGranted) {
                    Surface(
                        color = colors.danger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bg_perm_blocked_banner")
                    ) {
                        Text(
                            text = stringResource(R.string.bg_perm_blocked_start_banner),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.danger,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 15.sp
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                // All 6 required permissions in a 2x3 visible grid (zero scrolling needed)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PermissionCompactTile(
                            icon = Icons.Filled.MyLocation,
                            title = stringResource(R.string.bg_tile_fine_title),
                            subtitle = stringResource(R.string.bg_tile_fine_desc),
                            granted = readiness.hasFineLocation,
                            enabled = true,
                            actionLabel = stringResource(R.string.bg_perm_grant),
                            onGrantClick = onGrantFineLocation,
                            testTag = "bg_dialog_grant_fine",
                            modifier = Modifier.weight(1f)
                        )
                        PermissionCompactTile(
                            icon = Icons.Filled.LocationOn,
                            title = stringResource(R.string.bg_tile_background_title),
                            subtitle = stringResource(R.string.bg_tile_background_desc),
                            granted = readiness.hasBackgroundLocation,
                            enabled = readiness.hasFineLocation,
                            actionLabel = stringResource(R.string.bg_perm_grant),
                            onGrantClick = onGrantBackgroundLocation,
                            testTag = "bg_dialog_grant_background",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PermissionCompactTile(
                            icon = Icons.AutoMirrored.Filled.DirectionsRun,
                            title = stringResource(R.string.bg_tile_activity_title),
                            subtitle = stringResource(R.string.bg_tile_activity_desc),
                            granted = readiness.hasActivityRecognition,
                            enabled = true,
                            actionLabel = stringResource(R.string.bg_perm_grant),
                            onGrantClick = onGrantActivityRecognition,
                            testTag = "bg_dialog_grant_activity",
                            modifier = Modifier.weight(1f)
                        )
                        PermissionCompactTile(
                            icon = Icons.Filled.Favorite,
                            title = stringResource(R.string.bg_tile_hc_title),
                            subtitle = stringResource(R.string.bg_tile_hc_desc),
                            granted = healthConnectState.hasCorePermissions,
                            enabled = hcSupported,
                            actionLabel = hcActionLabel,
                            onGrantClick = onRequestHealthConnectPermissions,
                            testTag = "bg_dialog_grant_health_connect",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PermissionCompactTile(
                            icon = Icons.Filled.NotificationsActive,
                            title = stringResource(R.string.bg_tile_notif_title),
                            subtitle = stringResource(R.string.bg_tile_notif_desc),
                            granted = readiness.hasNotifications,
                            enabled = true,
                            actionLabel = stringResource(R.string.bg_perm_grant),
                            onGrantClick = onGrantNotifications,
                            testTag = "bg_dialog_grant_notifications",
                            modifier = Modifier.weight(1f)
                        )
                        PermissionCompactTile(
                            icon = Icons.Filled.BatteryChargingFull,
                            title = stringResource(R.string.bg_tile_battery_title),
                            subtitle = stringResource(R.string.bg_tile_battery_desc),
                            granted = readiness.isIgnoringBatteryOptimizations,
                            enabled = true,
                            actionLabel = stringResource(R.string.bg_perm_grant),
                            onGrantClick = onRequestUnrestrictedBattery,
                            testTag = "bg_dialog_grant_battery",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Bottom action bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (nextAction != null) {
                        Button(
                            onClick = nextAction,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = primaryContentColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("bg_dialog_allow_next_button")
                        ) {
                            Text(
                                text = stringResource(R.string.bg_perm_allow_next),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (allMandatoryGranted) {
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = primaryContentColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("bg_dialog_done_button")
                        ) {
                            Text(
                                text = stringResource(R.string.bg_perm_done),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.5.dp, colors.hairline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("bg_dialog_done_button")
                        ) {
                            Text(
                                text = stringResource(R.string.bg_perm_later),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCompactTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    enabled: Boolean,
    actionLabel: String,
    onGrantClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val readyGreen = colors.success
    val borderColor = when {
        granted -> readyGreen.copy(alpha = 0.35f)
        enabled -> colors.accent.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val containerColor = when {
        granted -> readyGreen.copy(alpha = 0.08f)
        else -> colors.surfaceSubtle
    }

    Surface(
        onClick = { if (!granted && enabled) onGrantClick() },
        enabled = !granted && enabled,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = if (borderColor != Color.Transparent) BorderStroke(0.5.dp, borderColor) else null,
        modifier = modifier
            .heightIn(min = 82.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = if (granted) Icons.Filled.CheckCircle else icon,
                    contentDescription = title,
                    tint = if (granted) readyGreen else if (enabled) colors.accent else colors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
                Surface(
                    color = when {
                        granted -> readyGreen.copy(alpha = 0.16f)
                        enabled -> colors.accent.copy(alpha = 0.16f)
                        else -> colors.divider.copy(alpha = 0.35f)
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (granted) stringResource(R.string.bg_perm_granted) else actionLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = when {
                                granted -> readyGreen
                                enabled -> colors.accent
                                else -> colors.secondaryText
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                )
                Text(
                    text = subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 10.5.sp
                    )
                )
            }
        }
    }
}

@Composable
fun BackgroundStatusPill(status: BackgroundReadinessStatus) {
    val colors = LocalDeltaRunColors.current
    val (label, tint) = when (status) {
        BackgroundReadinessStatus.UNLIMITED_READY -> stringResource(R.string.bg_guard_ready_badge) to colors.success
        BackgroundReadinessStatus.PARTIAL_LIMITED -> stringResource(R.string.bg_guard_limited_badge) to colors.accent
        BackgroundReadinessStatus.BLOCKED -> stringResource(R.string.bg_guard_blocked_badge) to colors.danger
    }

    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = tint,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                letterSpacing = 0.6.sp
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
    val colors = LocalDeltaRunColors.current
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
                tint = if (granted) colors.success else colors.accent,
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
                color = colors.success.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.bg_perm_granted),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.success,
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
                border = BorderStroke(0.5.dp, if (enabled) colors.accent.copy(alpha = 0.6f) else colors.hairline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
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
