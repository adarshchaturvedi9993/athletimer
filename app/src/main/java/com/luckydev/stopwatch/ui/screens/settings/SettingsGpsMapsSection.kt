package com.luckydev.stopwatch.ui.screens.settings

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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.map.MapDownloadStatus
import com.luckydev.stopwatch.map.MapStyleProvider
import com.luckydev.stopwatch.map.MapTypeOption
import com.luckydev.stopwatch.map.MapVisualStyle
import com.luckydev.stopwatch.map.OfflineMapUiState
import com.luckydev.stopwatch.ui.components.shortLabelRes
import com.luckydev.stopwatch.ui.components.swatchColor
import com.luckydev.stopwatch.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.stopwatch.ui.theme.LocalAthletimerColors
import com.luckydev.stopwatch.ui.theme.MapOptionActiveOrange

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
                        color = if (selected) MapOptionActiveOrange.copy(alpha = 0.16f) else colors.surfaceSubtle,
                        shape = RoundedCornerShape(10.dp),
                        border = if (selected) BorderStroke(1.dp, MapOptionActiveOrange) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSetMapType(option) }
                            .testTag("settings_map_type_${option.key}")
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (selected) MapOptionActiveOrange else colors.primaryText,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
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
                        color = if (selected) colors.accent.copy(alpha = 0.16f) else colors.surfaceSubtle,
                        shape = RoundedCornerShape(10.dp),
                        border = if (selected) BorderStroke(1.dp, colors.accent) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSetMapVisualStyle(style) }
                            .testTag("settings_map_theme_${style.key}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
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
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

        SettingsOfflineStatusBlock(offlineMapState = offlineMapState)

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

        // Download radius selector (default 3 km, max zoom 16)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceSubtle,
                border = BorderStroke(0.5.dp, colors.hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MapStyleProvider.SUPPORTED_RADIUS_OPTIONS_KM.forEach { radiusKm ->
                        val selected = offlineMapRadiusKm == radiusKm
                        Surface(
                            color = if (selected) colors.accent else Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSetOfflineMapRadiusKm(radiusKm) }
                                .testTag("map_radius_chip_$radiusKm")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.map_radius_km_format, radiusKm),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontFeatureSettings = "tnum",
                                        color = if (selected) colors.onAccent else colors.secondaryText,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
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
                    border = BorderStroke(0.5.dp, colors.danger.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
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
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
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
                border = BorderStroke(0.5.dp, colors.hairline),
                shape = RoundedCornerShape(12.dp),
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

        SettingsSavedRegionsList(
            regions = offlineMapState.regions,
            onDeleteRegion = onDeleteRegion
        )
    }
}
