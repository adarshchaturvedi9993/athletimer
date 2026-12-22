package com.virgees.deltarun.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.map.MapDownloadStatus
import com.virgees.deltarun.map.MapStyleProvider
import com.virgees.deltarun.map.MapTypeOption
import com.virgees.deltarun.map.MapVisualStyle
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberBgDark
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceDangerPillButton
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceEmeraldInk
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnTopDark
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.components.ReferenceRoseAccent
import com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton
import com.virgees.deltarun.ui.components.shortLabelRes
import com.virgees.deltarun.ui.components.swatchColor
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import kotlin.math.abs

/**
 * Matches 22_settings.png OFFLINE MAPS & DATA SAVER card:
 * Title inside card, CACHE RADIUS + value + slim rose slider, WI-FI ONLY & AUTO-DOWNLOAD toggles,
 * full-width crimson DOWNLOAD X KM button, compact saved region row with emerald OFFLINE READY pill,
 * and an expandable drawer for extra map style/layer/cache controls.
 */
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
    val colors = LocalDeltaRunColors.current
    var showAdvancedMapOptions by remember { mutableStateOf(false) }
    val radiusOptions = MapStyleProvider.SUPPORTED_RADIUS_OPTIONS_KM
    val minRadius = radiusOptions.first().toFloat()
    val maxRadius = radiusOptions.last().toFloat()
    val roseAccent = if (colors.isDark) ReferenceRoseAccent else colors.accent

    SettingsSection(title = stringResource(R.string.map_section_title)) {
        // Cache Radius + value + rose slider matching 22_settings.png
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.map_radius_label).uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 0.6.sp
                    )
                )
                Text(
                    text = stringResource(R.string.map_radius_km_format, offlineMapRadiusKm).uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = SoraFontFamily,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Slider(
                value = offlineMapRadiusKm.toFloat().coerceIn(minRadius, maxRadius),
                onValueChange = { raw ->
                    val nearest = radiusOptions.minByOrNull { abs(it - raw) } ?: offlineMapRadiusKm
                    if (nearest != offlineMapRadiusKm) onSetOfflineMapRadiusKm(nearest)
                },
                valueRange = minRadius..maxRadius,
                colors = SliderDefaults.colors(
                    thumbColor = roseAccent,
                    activeTrackColor = roseAccent,
                    inactiveTrackColor = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_radius_slider")
            )
        }

        SettingsToggleRow(
            title = stringResource(R.string.map_wifi_only_title),
            checked = offlineMapWifiOnly,
            onCheckedChange = onSetOfflineMapWifiOnly,
            testTag = "switch_wifi_only_map"
        )

        SettingsToggleRow(
            title = stringResource(R.string.map_auto_download_title),
            checked = autoDownloadOfflineMap,
            onCheckedChange = onSetAutoDownloadOfflineMap,
            testTag = "switch_auto_download_map"
        )

        if (offlineMapState.downloadStatus == MapDownloadStatus.DOWNLOADING) {
            ReferenceSecondaryPillButton(
                text = stringResource(R.string.map_cancel_cta),
                onClick = onCancelMapDownload,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cancel_offline_map_button")
            )
        } else {
            ReferencePrimaryPillButton(
                text = stringResource(R.string.map_download_area_cta, offlineMapRadiusKm),
                onClick = onDownloadMap,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("download_offline_map_button")
            )
        }

        // Compact saved region pill row matching 22_settings.png (MORNING LOOP | OFFLINE READY)
        val firstRegion = offlineMapState.regions.firstOrNull()
        if (firstRegion != null) {
            Surface(
                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                shape = CircleShape,
                border = BorderStroke(
                    0.75.dp,
                    if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = firstRegion.name.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 0.6.sp,
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Surface(
                        color = ReferenceEmeraldBright,
                        shape = CircleShape
                    ) {
                        Text(
                            text = stringResource(R.string.map_status_ready).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.5.sp,
                                color = ReferenceEmeraldInk
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Subtle expandable trigger for map styles, layers, local cache size & all saved regions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showAdvancedMapOptions = !showAdvancedMapOptions }
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("toggle_advanced_map_options"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.offline_local_cache_size).uppercase()} · ${offlineMapState.cachedSizeMbText.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
            )
            Icon(
                imageVector = if (showAdvancedMapOptions) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.map_options_types_title),
                tint = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(
            visible = showAdvancedMapOptions,
            enter = fadeIn(tween(160)) + expandVertically(tween(200)),
            exit = fadeOut(tween(130)) + shrinkVertically(tween(160))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.map_options_types_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = colors.secondaryText
                    )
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
                            color = when {
                                selected && colors.isDark -> ReferenceAmberBgDark
                                selected -> colors.warning.copy(alpha = 0.14f)
                                colors.isDark -> ReferenceInsetFillDark
                                else -> colors.surfaceSubtle
                            },
                            shape = CircleShape,
                            border = BorderStroke(
                                if (selected) 1.dp else 0.75.dp,
                                when {
                                    selected -> if (colors.isDark) ReferenceAmber else colors.warning
                                    colors.isDark -> ReferenceInsetBorderDark
                                    else -> colors.hairline
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onSetMapType(option) }
                                .testTag("settings_map_type_${option.key}")
                        ) {
                            Text(
                                text = stringResource(labelRes).uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = if (selected) {
                                        if (colors.isDark) ReferenceAmber else colors.warning
                                    } else {
                                        colors.primaryText
                                    },
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                SettingsToggleRow(
                    title = stringResource(R.string.map_layer_poi_single),
                    checked = showPointsOfInterest,
                    onCheckedChange = onSetShowPointsOfInterest,
                    testTag = "switch_map_poi"
                )
                SettingsToggleRow(
                    title = stringResource(R.string.map_layer_bike_lanes),
                    checked = showBikeLanes,
                    onCheckedChange = onSetShowBikeLanes,
                    testTag = "switch_map_bike_lanes"
                )

                Text(
                    text = stringResource(R.string.settings_map_theme_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = colors.secondaryText
                    )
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
                            color = when {
                                selected && colors.isDark -> ReferencePrimaryBtnTopDark.copy(alpha = 0.35f)
                                selected -> colors.accent.copy(alpha = 0.16f)
                                colors.isDark -> ReferenceInsetFillDark
                                else -> colors.surfaceSubtle
                            },
                            shape = CircleShape,
                            border = BorderStroke(
                                if (selected) 1.dp else 0.75.dp,
                                when {
                                    selected && colors.isDark -> ReferencePrimaryBtnBorderDark
                                    selected -> colors.accent
                                    colors.isDark -> ReferenceInsetBorderDark
                                    else -> colors.hairline
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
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
                                        color = colors.primaryText,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                SettingsOfflineStatusBlock(offlineMapState = offlineMapState)
                SettingsSavedRegionsList(
                    regions = offlineMapState.regions,
                    onDeleteRegion = onDeleteRegion
                )
                Spacer(modifier = Modifier.height(2.dp))
                ReferenceDangerPillButton(
                    text = stringResource(R.string.map_clear_cache_cta),
                    enabled = offlineMapState.regionCount > 0 || offlineMapState.cachedBytes > 0L,
                    onClick = onClearMapCache,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_offline_map_button")
                )
            }
        }
    }
}
