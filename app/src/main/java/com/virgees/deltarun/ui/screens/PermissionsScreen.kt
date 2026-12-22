package com.virgees.deltarun.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RunCircle
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.health.HealthConnectAvailability
import com.virgees.deltarun.health.HealthConnectRationaleActivity
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.location.BackgroundPowerHelper
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.ui.components.ReferenceAmberPillButton
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceDangerRed
import com.virgees.deltarun.ui.components.ReferenceEmeraldBgDark
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceModalFillDark
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import java.util.Locale

private data class AppPermissionListItem(
    val id: String,
    val icon: ImageVector,
    val title: String,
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
    modifier: Modifier = Modifier,
    onToggleTheme: (() -> Unit)? = null,
    onReviewRequiredPermissions: (() -> Unit)? = null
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
            explanation = stringResource(R.string.perm_item_location_desc),
            granted = backgroundReadiness.hasAnyLocation,
            testTag = "perm_settings_location_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        ),
        AppPermissionListItem(
            id = "bg_location",
            icon = Icons.Filled.LocationOn,
            title = stringResource(R.string.perm_item_bg_location_title),
            explanation = stringResource(R.string.perm_item_bg_location_desc),
            granted = backgroundReadiness.hasBackgroundLocation,
            testTag = "perm_settings_bg_location_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        ),
        AppPermissionListItem(
            id = "notifications",
            icon = Icons.Filled.NotificationsActive,
            title = stringResource(R.string.perm_item_notifications_title),
            explanation = stringResource(R.string.perm_item_notifications_desc),
            granted = backgroundReadiness.hasNotifications,
            testTag = "perm_settings_notifications_btn",
            onOpenSettings = { BackgroundPowerHelper.openNotificationSettings(context) }
        ),
        AppPermissionListItem(
            id = "activity_recognition",
            icon = Icons.AutoMirrored.Filled.DirectionsRun,
            title = stringResource(R.string.perm_item_activity_title),
            explanation = stringResource(R.string.perm_item_activity_desc),
            granted = backgroundReadiness.hasActivityRecognition,
            testTag = "perm_settings_activity_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        ),
        AppPermissionListItem(
            id = "battery_optimization",
            icon = Icons.Filled.BatteryChargingFull,
            title = stringResource(R.string.perm_item_battery_title),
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
            id = "vibrate",
            icon = Icons.Filled.Vibration,
            title = stringResource(R.string.perm_item_vibrate_title),
            explanation = stringResource(R.string.perm_item_vibrate_desc),
            granted = backgroundReadiness.hasVibratePermission,
            testTag = "perm_settings_vibrate_btn",
            onOpenSettings = { BackgroundPowerHelper.openSoundVibrationSettings(context) }
        ),
        AppPermissionListItem(
            id = "wake_lock",
            icon = Icons.Filled.WbSunny,
            title = stringResource(R.string.perm_item_wake_lock_title),
            explanation = stringResource(R.string.perm_item_wake_lock_desc),
            granted = backgroundReadiness.hasWakeLockPermission,
            testTag = "perm_settings_wake_lock_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        ),
        AppPermissionListItem(
            id = "health_connect",
            icon = Icons.Filled.Favorite,
            title = stringResource(R.string.perm_item_hc_title),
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
            explanation = stringResource(R.string.perm_item_internet_desc),
            granted = backgroundReadiness.hasInternetPermission,
            testTag = "perm_settings_internet_btn",
            onOpenSettings = { BackgroundPowerHelper.openNetworkSettings(context) }
        ),
        AppPermissionListItem(
            id = "foreground_service",
            icon = Icons.Filled.RunCircle,
            title = stringResource(R.string.perm_item_fg_service_title),
            explanation = stringResource(R.string.perm_item_fg_service_desc),
            granted = backgroundReadiness.hasForegroundServiceLocation,
            testTag = "perm_settings_fg_service_btn",
            onOpenSettings = { BackgroundPowerHelper.openAppSettings(context) }
        )
    )

    val grantedCount = items.count { it.granted }
    val allGranted = grantedCount == items.size
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val badgeBorderColor = if (allGranted) {
        if (colors.isDark) ReferenceEmeraldBright else colors.success
    } else {
        ReferenceAmberSolid
    }
    val badgeTextColor = if (allGranted) {
        if (colors.isDark) ReferenceEmeraldBright else colors.success
    } else {
        if (colors.isDark) ReferenceAmberSolid else Color(0xFFB45309)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("permissions_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp
        val columns = if (isWide) 2 else 1

        Column(
            modifier = Modifier
                .widthIn(max = if (isWide) 1040.dp else 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Circular Back + Bold Title + Amber Granted Pill + Theme Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReferenceCircularIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.permissions_back_desc),
                    onClick = onBack,
                    visualSize = 42.dp,
                    modifier = Modifier.testTag("permissions_back_button")
                )

                Text(
                    text = stringResource(R.string.permissions_screen_title).uppercase(Locale.US),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        letterSpacing = 0.8.sp,
                        lineHeight = 24.sp,
                        color = titleColor
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    color = if (colors.isDark) {
                        badgeBorderColor.copy(alpha = 0.12f)
                    } else {
                        badgeBorderColor.copy(alpha = 0.12f)
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, badgeBorderColor.copy(alpha = 0.78f))
                ) {
                    Text(
                        text = stringResource(R.string.permissions_summary_badge, grantedCount, items.size)
                            .uppercase(Locale.US),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.5.sp,
                            fontFeatureSettings = "tnum",
                            color = badgeTextColor
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (onToggleTheme != null) {
                    ReferenceCircularIconButton(
                        icon = Icons.Outlined.Contrast,
                        contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                        onClick = onToggleTheme,
                        visualSize = 42.dp,
                        modifier = Modifier.testTag("permissions_theme_toggle")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            items.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        PermissionCapsuleRow(
                            item = item,
                            extraFooter = if (item.id == "health_connect") {
                                {
                                    Text(
                                        text = stringResource(R.string.perm_hc_view_rationale).uppercase(Locale.US),
                                        style = TextStyle(
                                            fontFamily = RobotoCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            letterSpacing = 0.6.sp,
                                            color = titleColor,
                                            textDecoration = TextDecoration.Underline
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                context.startActivity(
                                                    Intent(context, HealthConnectRationaleActivity::class.java)
                                                )
                                            }
                                            .padding(vertical = 4.dp)
                                            .testTag("perm_hc_rationale_link")
                                    )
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

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Action CTAs: Review Required (Amber) + System Settings (Crimson)
            if (onReviewRequiredPermissions != null) {
                ReferenceAmberPillButton(
                    text = stringResource(R.string.perm_review_required_cta),
                    onClick = onReviewRequiredPermissions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("permissions_review_required_button")
                )
            }

            ReferencePrimaryPillButton(
                text = stringResource(R.string.perm_system_settings_cta),
                onClick = { BackgroundPowerHelper.openAppSettings(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("permissions_system_settings_button")
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PermissionCapsuleRow(
    item: AppPermissionListItem,
    extraFooter: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val cardBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val cardBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val pillBg by animateColorAsState(
        targetValue = if (item.granted) {
            if (colors.isDark) ReferenceEmeraldBgDark else colors.success.copy(alpha = 0.14f)
        } else {
            ReferenceDangerRed
        },
        animationSpec = tween(220),
        label = "perm_pill_bg_${item.id}"
    )
    val pillTextColor = if (item.granted) {
        if (colors.isDark) ReferenceEmeraldBright else colors.success
    } else {
        Color.White
    }
    val statusText = stringResource(
        if (item.granted) R.string.permissions_status_granted else R.string.permissions_status_denied
    ).uppercase(Locale.US)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = item.actionEnabled, onClick = item.onOpenSettings)
            .testTag(item.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title.uppercase(Locale.US),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 0.6.sp,
                        color = titleColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                extraFooter?.invoke()
            }

            Surface(
                color = pillBg,
                shape = CircleShape,
                border = if (item.granted) {
                    BorderStroke(
                        1.dp,
                        (if (colors.isDark) ReferenceEmeraldBright else colors.success).copy(alpha = 0.35f)
                    )
                } else {
                    null
                }
            ) {
                Text(
                    text = statusText,
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = pillTextColor
                    ),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }
        }
    }
}
