package com.luckydev.athletimer.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.map.MapDownloadStatus
import com.luckydev.athletimer.map.MapNetworkState
import com.luckydev.athletimer.map.MapStyleProvider
import com.luckydev.athletimer.map.MapTypeOption
import com.luckydev.athletimer.map.MapVisualStyle
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.ui.components.shortLabelRes
import com.luckydev.athletimer.ui.components.swatchColor
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.MapOptionActiveOrange
import java.util.Locale

@Composable
internal fun SettingsGpsMapsSection(
    offlineMapState: OfflineMapUiState,
    mapVisualStyle: MapVisualStyle,
    mapType: MapTypeOption = MapTypeOption.STANDARD,
    showPointsOfInterest: Boolean = true,
    showBikeLanes: Boolean = false,
    autoDownloadOfflineMap: Boolean,
    offlineMapRadiusKm: Int,
    offlineMapWifiOnly: Boolean,
    onSetMapVisualStyle: (MapVisualStyle) -> Unit,
    onSetMapType: (MapTypeOption) -> Unit = {},
    onSetShowPointsOfInterest: (Boolean) -> Unit = {},
    onSetShowBikeLanes: (Boolean) -> Unit = {},
    onSetAutoDownloadOfflineMap: (Boolean) -> Unit,
    onSetOfflineMapRadiusKm: (Int) -> Unit,
    onSetOfflineMapWifiOnly: (Boolean) -> Unit,
    onDownloadMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    onDeleteRegion: (Long) -> Unit,
    onClearMapCache: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    SettingsSection(title = stringResource(R.string.map_section_title)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.map_options_types_title),
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MapTypeOption.entries.forEach { option ->
                    val selected = option == mapType
                    val labelRes = when (option) {
                        MapTypeOption.STANDARD -> R.string.map_type_standard
                        MapTypeOption.SATELLITE -> R.string.map_type_satellite
                        MapTypeOption.HYBRID -> R.string.map_type_hybrid
                        MapTypeOption.WINTER -> R.string.map_type_winter
                    }
                    Surface(
                        color = if (selected) MapOptionActiveOrange.copy(alpha = 0.16f) else colors.secondaryBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MapOptionActiveOrange else colors.divider
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetMapType(option) }
                            .testTag("settings_map_type_${option.key}")
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (selected) MapOptionActiveOrange else colors.primaryText,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            SettingsToggleRow(
                title = stringResource(R.string.map_layer_poi_single),
                subtitle = stringResource(R.string.map_options_info_layers_body),
                checked = showPointsOfInterest,
                onCheckedChange = onSetShowPointsOfInterest,
                testTag = "switch_map_poi"
            )
            SettingsToggleRow(
                title = stringResource(R.string.map_layer_bike_lanes),
                subtitle = stringResource(R.string.map_options_layers_title),
                checked = showBikeLanes,
                onCheckedChange = onSetShowBikeLanes,
                testTag = "switch_map_bike_lanes"
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.settings_map_theme_label),
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Text(
                text = stringResource(R.string.settings_map_theme_desc),
                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MapVisualStyle.entries.forEach { style ->
                    val selected = style == mapVisualStyle
                    Surface(
                        color = if (selected) colors.accent.copy(alpha = 0.16f) else colors.secondaryBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) colors.accent else colors.divider
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetMapVisualStyle(style) }
                            .testTag("settings_map_theme_${style.key}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(style.swatchColor)
                            )
                            Text(
                                text = stringResource(style.shortLabelRes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) {
                                        if (colors.isDark) colors.accent else colors.primaryText
                                    } else {
                                        colors.primaryText
                                    },
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

        val networkLabel = when (offlineMapState.networkState) {
            MapNetworkState.ONLINE_WIFI -> stringResource(R.string.settings_map_online_wifi)
            MapNetworkState.ONLINE_CELLULAR -> stringResource(R.string.settings_map_online_cell)
            MapNetworkState.OFFLINE -> stringResource(R.string.settings_map_offline)
        }
        val networkTint = when (offlineMapState.networkState) {
            MapNetworkState.OFFLINE -> colors.danger
            else -> colors.success
        }
        val downloadLabel = when (offlineMapState.downloadStatus) {
            MapDownloadStatus.READY_OFFLINE -> stringResource(R.string.map_status_ready)
            MapDownloadStatus.DOWNLOADING -> stringResource(R.string.map_status_syncing)
            MapDownloadStatus.WAITING_FOR_GPS -> stringResource(R.string.map_status_waiting_gps)
            MapDownloadStatus.WAITING_FOR_NETWORK -> stringResource(R.string.map_status_waiting_net)
            MapDownloadStatus.NOT_DOWNLOADED -> stringResource(R.string.map_status_not_cached)
            MapDownloadStatus.FAILED -> stringResource(R.string.settings_map_retry)
        }
        val downloadTint = when (offlineMapState.downloadStatus) {
            MapDownloadStatus.READY_OFFLINE -> colors.success
            MapDownloadStatus.DOWNLOADING -> colors.accent
            MapDownloadStatus.FAILED -> colors.danger
            else -> colors.secondaryAccent
        }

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
                    imageVector = if (offlineMapState.isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = networkTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = networkLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = networkTint,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Surface(
                color = downloadTint.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, downloadTint.copy(alpha = 0.45f))
            ) {
                Text(
                    text = downloadLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = downloadTint,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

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
                    imageVector = Icons.Filled.Map,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(
                        R.string.settings_map_tiles_cached_format,
                        offlineMapState.regionCount,
                        offlineMapState.cachedSizeMbText
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = colors.accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = if (offlineMapState.isDataSaverActive) {
                            stringResource(R.string.settings_map_saver_format, offlineMapState.sessionDataText)
                        } else {
                            stringResource(R.string.settings_map_session_format, offlineMapState.sessionDataText)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (offlineMapState.centerLatitude != null && offlineMapState.centerLongitude != null) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.3f, %.3f",
                            offlineMapState.centerLatitude,
                            offlineMapState.centerLongitude
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                    )
                }
            }
        }

        if (offlineMapState.downloadStatus == MapDownloadStatus.DOWNLOADING) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { offlineMapState.progressFraction },
                color = colors.accent,
                trackColor = colors.divider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
            Text(
                text = stringResource(
                    R.string.settings_map_download_progress_format,
                    offlineMapState.downloadedResources,
                    offlineMapState.totalResources,
                    (offlineMapState.progressFraction * 100).toInt()
                ),
                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        offlineMapState.errorMessage?.let { errorMsg ->
            Text(
                text = errorMsg,
                style = MaterialTheme.typography.labelSmall.copy(color = colors.danger),
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

        // Download radius selector (default 3 km, max zoom 16)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.map_radius_label),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = stringResource(
                        R.string.map_radius_zoom_note,
                        offlineMapRadiusKm,
                        MapStyleProvider.MAX_OFFLINE_ZOOM.toInt()
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapStyleProvider.SUPPORTED_RADIUS_OPTIONS_KM.forEach { radiusKm ->
                    val selected = offlineMapRadiusKm == radiusKm
                    Surface(
                        color = if (selected) colors.accent else colors.secondaryBackground,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.accent else colors.divider
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSetOfflineMapRadiusKm(radiusKm) }
                            .testTag("map_radius_chip_$radiusKm")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.map_radius_km_format, radiusKm),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) {
                                        if (colors.isDark) colors.background else Color.White
                                    } else {
                                        colors.primaryText
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        SettingsToggleRow(
            title = stringResource(R.string.map_wifi_only_title),
            subtitle = stringResource(R.string.map_wifi_only_desc),
            checked = offlineMapWifiOnly,
            onCheckedChange = onSetOfflineMapWifiOnly,
            testTag = "switch_wifi_only_map"
        )

        Spacer(modifier = Modifier.height(8.dp))

        SettingsToggleRow(
            title = stringResource(R.string.map_auto_download_title),
            subtitle = stringResource(R.string.map_auto_download_desc),
            checked = autoDownloadOfflineMap,
            onCheckedChange = onSetAutoDownloadOfflineMap,
            testTag = "switch_auto_download_map"
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (offlineMapState.downloadStatus == MapDownloadStatus.DOWNLOADING) {
                OutlinedButton(
                    onClick = onCancelMapDownload,
                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cancel_offline_map_button")
                ) {
                    Text(
                        text = stringResource(R.string.map_cancel_cta),
                        color = colors.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onDownloadMap,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = if (colors.isDark) colors.background else Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("download_offline_map_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (offlineMapState.downloadStatus == MapDownloadStatus.READY_OFFLINE) {
                            stringResource(R.string.map_redownload_area_cta, offlineMapRadiusKm)
                        } else {
                            stringResource(R.string.map_download_area_cta, offlineMapRadiusKm)
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onClearMapCache,
                enabled = offlineMapState.regionCount > 0 || offlineMapState.cachedBytes > 0L,
                border = BorderStroke(1.dp, colors.divider),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("clear_offline_map_button")
            ) {
                Text(
                    text = stringResource(R.string.map_clear_cache_cta),
                    color = if (offlineMapState.regionCount > 0 || offlineMapState.cachedBytes > 0L) {
                        colors.primaryText
                    } else {
                        colors.secondaryText
                    },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (offlineMapState.regions.isNotEmpty()) {
            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
            Text(
                text = stringResource(R.string.map_saved_regions_title),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colors.secondaryText,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                offlineMapState.regions.forEach { region ->
                    Surface(
                        color = colors.secondaryBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("offline_region_row_${region.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = region.name,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.primaryText,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.map_region_subtitle_format,
                                        region.sizeMbText,
                                        region.completedResourceCount,
                                        region.requiredResourceCount
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryText
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteRegion(region.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_offline_region_${region.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.map_delete_region_desc),
                                    tint = colors.danger
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
