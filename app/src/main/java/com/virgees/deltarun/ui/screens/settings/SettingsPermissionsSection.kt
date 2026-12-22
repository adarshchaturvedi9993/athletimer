package com.virgees.deltarun.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.virgees.deltarun.R
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.ui.components.BackgroundStatusPill
import com.virgees.deltarun.ui.components.PermissionActionRow
import com.virgees.deltarun.ui.components.ReferenceIconBadge
import com.virgees.deltarun.ui.components.ReferenceRoseAccent
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun SettingsPermissionsSection(
    backgroundReadiness: BackgroundReadinessState,
    onGrantFineLocation: () -> Unit,
    onGrantBackgroundLocation: () -> Unit,
    onGrantActivityRecognition: () -> Unit,
    onGrantNotifications: () -> Unit,
    onRequestUnrestrictedBattery: () -> Unit,
    onOpenPermissionsScreen: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    SettingsSection(title = stringResource(R.string.bg_guard_title)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.bg_guard_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            )
            BackgroundStatusPill(status = backgroundReadiness.status)
        }

        Spacer(modifier = Modifier.height(12.dp))

        PermissionActionRow(
            icon = Icons.Filled.MyLocation,
            title = stringResource(R.string.bg_perm_fine_title),
            subtitle = stringResource(R.string.bg_perm_fine_desc),
            granted = backgroundReadiness.hasFineLocation,
            onGrantClick = onGrantFineLocation,
            testTag = "settings_grant_fine_location"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        PermissionActionRow(
            icon = Icons.Filled.LocationOn,
            title = stringResource(R.string.bg_perm_background_title),
            subtitle = stringResource(R.string.bg_perm_background_desc),
            granted = backgroundReadiness.hasBackgroundLocation,
            enabled = backgroundReadiness.hasFineLocation,
            onGrantClick = onGrantBackgroundLocation,
            testTag = "settings_grant_background_location"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        PermissionActionRow(
            icon = Icons.AutoMirrored.Filled.DirectionsRun,
            title = stringResource(R.string.bg_perm_activity_title),
            subtitle = stringResource(R.string.bg_perm_activity_desc),
            granted = backgroundReadiness.hasActivityRecognition,
            onGrantClick = onGrantActivityRecognition,
            testTag = "settings_grant_activity"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        PermissionActionRow(
            icon = Icons.Filled.NotificationsActive,
            title = stringResource(R.string.bg_perm_notif_title),
            subtitle = stringResource(R.string.bg_perm_notif_desc),
            granted = backgroundReadiness.hasNotifications,
            onGrantClick = onGrantNotifications,
            testTag = "settings_grant_notifications"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        PermissionActionRow(
            icon = Icons.Filled.BatteryChargingFull,
            title = stringResource(R.string.bg_perm_battery_title),
            subtitle = stringResource(R.string.bg_perm_battery_desc),
            granted = backgroundReadiness.isIgnoringBatteryOptimizations,
            onGrantClick = onRequestUnrestrictedBattery,
            testTag = "settings_grant_battery"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenPermissionsScreen)
                .padding(vertical = 6.dp)
                .testTag("open_permissions_screen_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReferenceIconBadge(size = 36.dp) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_permissions_row_title),
                        style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                    )
                    Text(
                        text = stringResource(R.string.settings_permissions_row_desc),
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.settings_permissions_row_title),
                tint = colors.secondaryText
            )
        }
    }
}
