package com.luckydev.deltarun.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RunCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.health.HealthConnectAvailability
import com.luckydev.deltarun.health.HealthConnectRationaleActivity
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.location.BackgroundPowerHelper
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

private data class AppPermissionListItem(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val permissionNames: String,
    val explanation: String,
    val granted: Boolean,
    val statusDetail: String? = null,
    val actionEnabled: Boolean = true,
    val testTag: String,
    val onOpenSettings: () -> Unit
)

@Composable
fun PermissionsScreen(
    backgroundReadiness: BackgroundReadinessState,
    healthConnectState: HealthConnectUiState,
    onOpenHealthConnectSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current

    BackHandler(onBack = onBack)

    val hcGranted = healthConnectState.availability == HealthConnectAvailability.AVAILABLE &&
        healthConnectState.grantedPermissionsCount > 0

    val items = listOf(
        AppPermissionListItem(
            id = "location",
            icon = Icons.Filled.MyLocation,
            title = stringResource(R.string.perm_item_location_title),
            permissionNames = "ACCESS_FINE_LOCATION · ACCESS_COARSE_LOCATION",
            explanation = stringResource(R.string.perm_item_location_desc),
            granted = backgroundReadiness.hasAnyLocation,
            testTag = "perm_settings_location_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        ),
        AppPermissionListItem(
            id = "bg_location",
            icon = Icons.Filled.LocationOn,
            title = stringResource(R.string.perm_item_bg_location_title),
            permissionNames = "ACCESS_BACKGROUND_LOCATION",
            explanation = stringResource(R.string.perm_item_bg_location_desc),
            granted = backgroundReadiness.hasBackgroundLocation,
            testTag = "perm_settings_bg_location_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        ),
        AppPermissionListItem(
            id = "notifications",
            icon = Icons.Filled.NotificationsActive,
            title = stringResource(R.string.perm_item_notifications_title),
            permissionNames = "POST_NOTIFICATIONS",
            explanation = stringResource(R.string.perm_item_notifications_desc),
            granted = backgroundReadiness.hasNotifications,
            testTag = "perm_settings_notifications_btn",
            onOpenSettings = { BackgroundPowerHelper.openNotificationSettings(context) }
        ),
        AppPermissionListItem(
            id = "activity_recognition",
            icon = Icons.AutoMirrored.Filled.DirectionsRun,
            title = stringResource(R.string.perm_item_activity_title),
            permissionNames = "ACTIVITY_RECOGNITION",
            explanation = stringResource(R.string.perm_item_activity_desc),
            granted = backgroundReadiness.hasActivityRecognition,
            testTag = "perm_settings_activity_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        ),
        AppPermissionListItem(
            id = "battery_optimization",
            icon = Icons.Filled.BatteryChargingFull,
            title = stringResource(R.string.perm_item_battery_title),
            permissionNames = "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            explanation = stringResource(R.string.perm_item_battery_desc),
            granted = backgroundReadiness.isIgnoringBatteryOptimizations,
            testTag = "perm_settings_battery_btn",
            onOpenSettings = {
                BackgroundPowerHelper.openBatteryOptimizationSettings(
                    context = context,
                    currentlyExempt = backgroundReadiness.isIgnoringBatteryOptimizations
                )
            }
        ),
        AppPermissionListItem(
            id = "foreground_service",
            icon = Icons.Filled.RunCircle,
            title = stringResource(R.string.perm_item_fg_service_title),
            permissionNames = "FOREGROUND_SERVICE · FOREGROUND_SERVICE_LOCATION",
            explanation = stringResource(R.string.perm_item_fg_service_desc),
            granted = backgroundReadiness.hasForegroundServiceLocation,
            testTag = "perm_settings_fg_service_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        ),
        AppPermissionListItem(
            id = "vibrate",
            icon = Icons.Filled.Vibration,
            title = stringResource(R.string.perm_item_vibrate_title),
            permissionNames = "VIBRATE",
            explanation = stringResource(R.string.perm_item_vibrate_desc),
            granted = backgroundReadiness.hasVibratePermission,
            testTag = "perm_settings_vibrate_btn",
            onOpenSettings = { BackgroundPowerHelper.openSoundVibrationSettings(context) }
        ),
        AppPermissionListItem(
            id = "wake_lock",
            icon = Icons.Filled.WbSunny,
            title = stringResource(R.string.perm_item_wake_lock_title),
            permissionNames = "WAKE_LOCK",
            explanation = stringResource(R.string.perm_item_wake_lock_desc),
            granted = backgroundReadiness.hasWakeLockPermission,
            testTag = "perm_settings_wake_lock_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        ),
        AppPermissionListItem(
            id = "health_connect",
            icon = Icons.Filled.Favorite,
            title = stringResource(R.string.perm_item_hc_title),
            permissionNames = "android.permission.health.* (22 permissions)",
            explanation = stringResource(R.string.perm_item_hc_desc),
            granted = hcGranted,
            statusDetail = stringResource(
                R.string.perm_hc_status_detail,
                healthConnectState.grantedPermissionsCount,
                healthConnectState.totalPermissionsCount
            ),
            actionEnabled = healthConnectState.availability != HealthConnectAvailability.NOT_SUPPORTED,
            testTag = "perm_settings_health_connect_btn",
            onOpenSettings = onOpenHealthConnectSettings
        ),
        AppPermissionListItem(
            id = "internet",
            icon = Icons.Filled.Public,
            title = stringResource(R.string.perm_item_internet_title),
            permissionNames = "INTERNET · ACCESS_NETWORK_STATE",
            explanation = stringResource(R.string.perm_item_internet_desc),
            granted = backgroundReadiness.hasInternetPermission,
            testTag = "perm_settings_internet_btn",
            onOpenSettings = { BackgroundPowerHelper.openNetworkSettings(context) }
        )
    )

    val grantedCount = items.count { it.granted }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("permissions_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp
        val columns = if (isWide) 2 else 1
        val readinessFraction = if (items.isNotEmpty()) {
            (grantedCount.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }
        val summaryTint = if (grantedCount == items.size) colors.success else colors.accent

        Column(
            modifier = Modifier
                .widthIn(max = if (isWide) 1040.dp else 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("permissions_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.permissions_back_desc),
                            tint = colors.primaryText
                        )
                    }
                    Text(
                        text = stringResource(R.string.permissions_screen_title),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = colors.primaryText
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = summaryTint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.permissions_summary_badge, grantedCount, items.size),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontFeatureSettings = "tnum",
                            color = summaryTint,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.5.dp, colors.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = summaryTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.permissions_readiness_label),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = stringResource(R.string.permissions_screen_subtitle),
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { readinessFraction },
                        color = summaryTint,
                        trackColor = colors.divider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }

            items.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { item ->
                        PermissionStatusCard(
                            item = item,
                            extraFooter = if (item.id == "health_connect") {
                                {
                                    TextButton(
                                        onClick = {
                                            context.startActivity(
                                                Intent(context, HealthConnectRationaleActivity::class.java)
                                            )
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("perm_hc_rationale_link")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.perm_hc_view_rationale),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (columns > 1 && rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PermissionStatusCard(
    item: AppPermissionListItem,
    extraFooter: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val grantedColor = colors.success
    val statusColor = if (item.granted) grantedColor else colors.danger
    val statusText = stringResource(
        if (item.granted) R.string.permissions_status_granted else R.string.permissions_status_denied
    )

    Surface(
        color = colors.cardBackground,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.5.dp, colors.hairline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.granted) Icons.Filled.CheckCircle else item.icon,
                        contentDescription = null,
                        tint = if (item.granted) grantedColor else colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = item.permissionNames,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = colors.secondaryAccent,
                                fontSize = 10.5.sp
                            )
                        )
                    }
                }

                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = item.explanation,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.secondaryText,
                    lineHeight = 18.sp
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    item.statusDetail?.let { detail ->
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    extraFooter?.invoke()
                }

                OutlinedButton(
                    onClick = item.onOpenSettings,
                    enabled = item.actionEnabled,
                    border = BorderStroke(0.5.dp, if (item.actionEnabled) colors.accent.copy(alpha = 0.6f) else colors.hairline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(item.testTag)
                ) {
                    Text(
                        text = stringResource(R.string.permissions_open_system_settings),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (item.actionEnabled) colors.accent else colors.secondaryText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = if (item.actionEnabled) colors.accent else colors.secondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
