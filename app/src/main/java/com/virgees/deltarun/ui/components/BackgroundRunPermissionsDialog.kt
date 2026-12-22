package com.virgees.deltarun.ui.components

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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.virgees.deltarun.R
import com.virgees.deltarun.health.HealthConnectAvailability
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.location.BackgroundReadinessStatus
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily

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
    val isDark = colors.isDark
    val titleColor = if (isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (isDark) ReferenceBodyMutedDark else colors.secondaryText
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
        ReferenceModalCard(
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("bg_permissions_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReferenceIconBadge(size = 40.dp) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (allMandatoryGranted) {
                                if (isDark) ReferenceEmeraldBright else colors.success
                            } else {
                                if (isDark) ReferenceRoseAccent else colors.accent
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.bg_guard_title).uppercase(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = titleColor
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
                                    color = mutedColor,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp
                                )
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.bg_guard_subtitle),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = mutedColor,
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
                    color = if (allMandatoryGranted) {
                        if (isDark) ReferenceEmeraldBright else colors.success
                    } else {
                        ReferenceAmberSolid
                    },
                    trackColor = if (isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )

                if (pendingStartBlocked && !allMandatoryGranted) {
                    Surface(
                        color = if (isDark) ReferenceDangerBgDark else colors.danger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, (if (isDark) ReferenceDangerRed else colors.danger).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bg_perm_blocked_banner")
                    ) {
                        Text(
                            text = stringResource(R.string.bg_perm_blocked_start_banner),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isDark) ReferenceDangerRed else colors.danger,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 15.sp
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (nextAction != null) {
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.bg_perm_allow_next),
                            onClick = nextAction,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bg_dialog_allow_next_button")
                        )
                    }

                    if (allMandatoryGranted) {
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.bg_perm_done),
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bg_dialog_done_button")
                        )
                    } else {
                        ReferenceSecondaryPillButton(
                            text = stringResource(R.string.bg_perm_later),
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bg_dialog_done_button")
                        )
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
    val isDark = colors.isDark
    val readyGreen = if (isDark) ReferenceEmeraldBright else colors.success
    val accentColor = if (isDark) ReferenceRoseAccent else colors.accent
    val borderColor = when {
        granted -> readyGreen.copy(alpha = 0.45f)
        enabled && isDark -> ReferenceInsetBorderDark
        enabled -> colors.hairline
        else -> Color.Transparent
    }
    val containerColor = when {
        granted && isDark -> ReferenceEmeraldBgDark.copy(alpha = 0.55f)
        granted -> readyGreen.copy(alpha = 0.08f)
        isDark -> ReferenceInsetFillDark
        else -> colors.surfaceSubtle
    }

    Surface(
        onClick = { if (!granted && enabled) onGrantClick() },
        enabled = !granted && enabled,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = if (borderColor != Color.Transparent) BorderStroke(1.dp, borderColor) else null,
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
                    tint = if (granted) readyGreen else if (enabled) accentColor else colors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
                Surface(
                    color = when {
                        granted && isDark -> ReferenceEmeraldBgDark
                        granted -> readyGreen.copy(alpha = 0.16f)
                        enabled && isDark -> ReferenceAmberBgDark
                        enabled -> ReferenceAmber.copy(alpha = 0.16f)
                        else -> colors.divider.copy(alpha = 0.35f)
                    },
                    shape = CircleShape,
                    border = BorderStroke(
                        0.8.dp,
                        when {
                            granted -> readyGreen.copy(alpha = 0.4f)
                            enabled -> ReferenceAmber.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        }
                    )
                ) {
                    Text(
                        text = (if (granted) stringResource(R.string.bg_perm_granted) else actionLabel).uppercase(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = when {
                                granted -> readyGreen
                                enabled -> if (isDark) ReferenceAmber else colors.primaryText
                                else -> colors.secondaryText
                            },
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                        color = if (isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                )
                Text(
                    text = subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isDark) ReferenceBodyMutedDark else colors.secondaryText,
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
    val isDark = colors.isDark
    val (label, tint, bg) = when (status) {
        BackgroundReadinessStatus.UNLIMITED_READY -> Triple(
            stringResource(R.string.bg_guard_ready_badge),
            if (isDark) ReferenceEmeraldBright else colors.success,
            if (isDark) ReferenceEmeraldBgDark else colors.success.copy(alpha = 0.14f)
        )
        BackgroundReadinessStatus.PARTIAL_LIMITED -> Triple(
            stringResource(R.string.bg_guard_limited_badge),
            if (isDark) ReferenceAmber else colors.accent,
            if (isDark) ReferenceAmberBgDark else ReferenceAmber.copy(alpha = 0.16f)
        )
        BackgroundReadinessStatus.BLOCKED -> Triple(
            stringResource(R.string.bg_guard_blocked_badge),
            if (isDark) ReferenceDangerRed else colors.danger,
            if (isDark) ReferenceDangerBgDark else colors.danger.copy(alpha = 0.14f)
        )
    }

    Surface(
        color = bg,
        shape = CircleShape,
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.45f))
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = RobotoCondensedFontFamily,
                color = tint,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.7.sp
            ),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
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
    val isDark = colors.isDark
    val buttonText = actionLabel ?: stringResource(R.string.bg_perm_grant)
    val green = if (isDark) ReferenceEmeraldBright else colors.success
    val accent = if (isDark) ReferenceRoseAccent else colors.accent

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
                tint = if (granted) green else accent,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isDark) ReferenceBodyMutedDark else colors.secondaryText,
                        fontSize = 10.5.sp
                    )
                )
            }
        }

        if (granted) {
            Surface(
                color = if (isDark) ReferenceEmeraldBgDark else green.copy(alpha = 0.14f),
                shape = CircleShape,
                border = BorderStroke(0.8.dp, green.copy(alpha = 0.45f))
            ) {
                Text(
                    text = stringResource(R.string.bg_perm_granted).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = green,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        } else {
            Surface(
                onClick = onGrantClick,
                enabled = enabled,
                shape = CircleShape,
                color = if (isDark) ReferenceSecondaryBtnDark else colors.surfaceSubtle,
                border = BorderStroke(
                    1.dp,
                    if (enabled) ReferencePrimaryBtnBorderDark.copy(alpha = 0.7f) else colors.hairline
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag(testTag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = buttonText.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = if (enabled) (if (isDark) Color(0xFFF6ECE8) else colors.accent) else colors.secondaryText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    )
                }
            }
        }
    }
}
