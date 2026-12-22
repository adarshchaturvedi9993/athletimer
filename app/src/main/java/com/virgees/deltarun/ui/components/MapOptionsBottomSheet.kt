package com.virgees.deltarun.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.map.MapHeatmapOption
import com.virgees.deltarun.map.MapTerrainOption
import com.virgees.deltarun.map.MapTypeOption
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily

private enum class MapInfoTopic {
    HEATMAPS,
    LAYERS,
    TERRAIN
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapOptionsBottomSheet(
    selectedMapType: MapTypeOption,
    selectedHeatmap: MapHeatmapOption,
    showPointsOfInterest: Boolean,
    showBikeLanes: Boolean,
    selectedTerrain: MapTerrainOption,
    onSelectMapType: (MapTypeOption) -> Unit,
    onSelectHeatmap: (MapHeatmapOption) -> Unit,
    onTogglePointsOfInterest: (Boolean) -> Unit,
    onToggleBikeLanes: (Boolean) -> Unit,
    onSelectTerrain: (MapTerrainOption) -> Unit,
    onDismiss: () -> Unit,
    onToggleTheme: (() -> Unit)? = null,
    onDownloadOfflineRegion: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeInfoTopic by remember { mutableStateOf<MapInfoTopic?>(null) }

    val sheetBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val sheetBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetFill = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val activeAccent = if (colors.isDark) ReferenceAmberSolid else colors.warning

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = titleColor,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = if (colors.isDark) ReferenceBadgeBorderDark else colors.divider,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.size(width = 40.dp, height = 4.dp)
                ) {}
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Reference Header: CARTOGRAPHY amber pill + MAP OPTIONS + Theme & Close buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = activeAccent,
                        shape = CircleShape
                    ) {
                        Text(
                            text = stringResource(R.string.map_options_badge),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                                color = if (colors.isDark) ReferenceAmberInk else Color.White
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.map_options_title),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            letterSpacing = 0.8.sp,
                            color = titleColor
                        )
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onToggleTheme != null) {
                        ReferenceCircularIconButton(
                            icon = Icons.Outlined.Contrast,
                            contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                            onClick = onToggleTheme,
                            visualSize = 40.dp,
                            modifier = Modifier.testTag("map_options_theme_button")
                        )
                    }
                    ReferenceCircularIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.map_hud_close_desc),
                        onClick = onDismiss,
                        visualSize = 40.dp,
                        modifier = Modifier.testTag("map_options_close_button")
                    )
                }
            }

            // 1. Map Types (Artwork tile previews preserved + theme-adaptive borders & amber active state)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MapSectionHeader(
                    title = stringResource(R.string.map_options_types_title).uppercase(),
                    titleColor = mutedColor,
                    mutedColor = mutedColor,
                    onInfoClick = null,
                    infoTag = null
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MapOptionTile(
                        label = stringResource(R.string.map_type_standard),
                        selected = selectedMapType == MapTypeOption.STANDARD,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_type_standard",
                        onClick = { onSelectMapType(MapTypeOption.STANDARD) },
                        modifier = Modifier.weight(1f)
                    ) { drawStandardTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_type_satellite),
                        selected = selectedMapType == MapTypeOption.SATELLITE,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_type_satellite",
                        onClick = { onSelectMapType(MapTypeOption.SATELLITE) },
                        modifier = Modifier.weight(1f)
                    ) { drawSatelliteTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_type_hybrid),
                        selected = selectedMapType == MapTypeOption.HYBRID,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_type_hybrid",
                        onClick = { onSelectMapType(MapTypeOption.HYBRID) },
                        modifier = Modifier.weight(1f)
                    ) { drawHybridTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_type_winter),
                        selected = selectedMapType == MapTypeOption.WINTER,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_type_winter",
                        onClick = { onSelectMapType(MapTypeOption.WINTER) },
                        modifier = Modifier.weight(1f)
                    ) { drawWinterTile() }
                }
            }

            // 2. Heatmaps
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MapSectionHeader(
                    title = stringResource(R.string.map_options_heatmaps_title).uppercase(),
                    titleColor = mutedColor,
                    mutedColor = mutedColor,
                    onInfoClick = { activeInfoTopic = MapInfoTopic.HEATMAPS },
                    infoTag = "map_options_info_heatmaps"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MapOptionTile(
                        label = stringResource(R.string.map_heatmap_global),
                        subLabel = stringResource(R.string.map_heatmap_global_sub),
                        selected = selectedHeatmap == MapHeatmapOption.GLOBAL,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_heatmap_global",
                        onClick = {
                            onSelectHeatmap(
                                if (selectedHeatmap == MapHeatmapOption.GLOBAL) MapHeatmapOption.NONE
                                else MapHeatmapOption.GLOBAL
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawHeatmapGlobalTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_heatmap_weekly),
                        selected = selectedHeatmap == MapHeatmapOption.WEEKLY,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_heatmap_weekly",
                        onClick = {
                            onSelectHeatmap(
                                if (selectedHeatmap == MapHeatmapOption.WEEKLY) MapHeatmapOption.NONE
                                else MapHeatmapOption.WEEKLY
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawHeatmapWeeklyTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_heatmap_night),
                        selected = selectedHeatmap == MapHeatmapOption.NIGHT,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_heatmap_night",
                        onClick = {
                            onSelectHeatmap(
                                if (selectedHeatmap == MapHeatmapOption.NIGHT) MapHeatmapOption.NONE
                                else MapHeatmapOption.NIGHT
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawHeatmapNightTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_heatmap_personal),
                        selected = selectedHeatmap == MapHeatmapOption.PERSONAL,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_heatmap_personal",
                        onClick = {
                            onSelectHeatmap(
                                if (selectedHeatmap == MapHeatmapOption.PERSONAL) MapHeatmapOption.NONE
                                else MapHeatmapOption.PERSONAL
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawHeatmapPersonalTile() }
                }
            }

            // 3. Overlays / Layers Toggle Pills (reference dark inset capsule rows with amber switches)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MapSectionHeader(
                    title = stringResource(R.string.map_options_layers_title).uppercase(),
                    titleColor = mutedColor,
                    mutedColor = mutedColor,
                    onInfoClick = { activeInfoTopic = MapInfoTopic.LAYERS },
                    infoTag = "map_options_info_layers"
                )
                MapOptionTogglePill(
                    label = stringResource(R.string.map_layer_poi),
                    checked = showPointsOfInterest,
                    fill = insetFill,
                    border = insetBorder,
                    textColor = titleColor,
                    activeAccent = activeAccent,
                    testTag = "map_option_layer_poi",
                    onToggle = { onTogglePointsOfInterest(!showPointsOfInterest) }
                )
                MapOptionTogglePill(
                    label = stringResource(R.string.map_layer_bike_lanes),
                    checked = showBikeLanes,
                    fill = insetFill,
                    border = insetBorder,
                    textColor = titleColor,
                    activeAccent = activeAccent,
                    testTag = "map_option_layer_bike",
                    onToggle = { onToggleBikeLanes(!showBikeLanes) }
                )
            }

            // 4. Terrain
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MapSectionHeader(
                    title = stringResource(R.string.map_options_terrain_title).uppercase(),
                    titleColor = mutedColor,
                    mutedColor = mutedColor,
                    onInfoClick = { activeInfoTopic = MapInfoTopic.TERRAIN },
                    infoTag = "map_options_info_terrain"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MapOptionTile(
                        label = stringResource(R.string.map_terrain_aspect),
                        selected = selectedTerrain == MapTerrainOption.ASPECT,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_terrain_aspect",
                        onClick = {
                            onSelectTerrain(
                                if (selectedTerrain == MapTerrainOption.ASPECT) MapTerrainOption.NONE
                                else MapTerrainOption.ASPECT
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawAspectTerrainTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_terrain_avalanche),
                        selected = selectedTerrain == MapTerrainOption.AVALANCHE_GRADIENT,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_terrain_avalanche",
                        onClick = {
                            onSelectTerrain(
                                if (selectedTerrain == MapTerrainOption.AVALANCHE_GRADIENT) MapTerrainOption.NONE
                                else MapTerrainOption.AVALANCHE_GRADIENT
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawAvalancheTerrainTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_terrain_gradient),
                        selected = selectedTerrain == MapTerrainOption.GRADIENT,
                        activeAccent = activeAccent,
                        idleBorder = sheetBorder,
                        labelColor = titleColor,
                        subLabelColor = mutedColor,
                        testTag = "map_option_terrain_gradient",
                        onClick = {
                            onSelectTerrain(
                                if (selectedTerrain == MapTerrainOption.GRADIENT) MapTerrainOption.NONE
                                else MapTerrainOption.GRADIENT
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawGradientTerrainTile() }

                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            if (onDownloadOfflineRegion != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = insetFill,
                    border = BorderStroke(1.dp, insetBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onDismiss()
                            onDownloadOfflineRegion()
                        }
                        .testTag("map_options_download_offline_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.map_options_download_offline),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    letterSpacing = 0.7.sp,
                                    color = titleColor
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = mutedColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Primary Cream (Dark mode) / Rose-Maroon (Light mode) CTA
            ReferenceCreamPillButton(
                text = stringResource(R.string.map_options_apply_cta),
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("map_options_apply_button")
            )
        }
    }

    activeInfoTopic?.let { topic ->
        val (titleRes, bodyRes) = when (topic) {
            MapInfoTopic.HEATMAPS -> R.string.map_options_info_heatmaps_title to R.string.map_options_info_heatmaps_body
            MapInfoTopic.LAYERS -> R.string.map_options_info_layers_title to R.string.map_options_info_layers_body
            MapInfoTopic.TERRAIN -> R.string.map_options_info_terrain_title to R.string.map_options_info_terrain_body
        }
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { activeInfoTopic = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            ReferenceModalCard(
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(titleRes).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    )
                    Text(
                        text = stringResource(bodyRes),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = mutedColor,
                            lineHeight = 20.sp
                        )
                    )
                    ReferencePrimaryPillButton(
                        text = stringResource(R.string.map_options_got_it),
                        onClick = { activeInfoTopic = null },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MapOptionTogglePill(
    label: String,
    checked: Boolean,
    fill: Color,
    border: Color,
    textColor: Color,
    activeAccent: Color,
    testTag: String,
    onToggle: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = fill,
        border = BorderStroke(1.dp, if (checked) activeAccent.copy(alpha = 0.55f) else border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label.uppercase(),
                style = TextStyle(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    letterSpacing = 0.7.sp,
                    color = textColor
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = if (colors.isDark) ReferenceAmberInk else Color.White,
                    checkedTrackColor = activeAccent,
                    uncheckedThumbColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                    uncheckedTrackColor = if (colors.isDark) ReferenceSecondaryBtnDark else colors.surfaceElevated,
                    uncheckedBorderColor = if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline
                )
            )
        }
    }
}

@Composable
private fun MapSectionHeader(
    title: String,
    titleColor: Color,
    mutedColor: Color,
    onInfoClick: (() -> Unit)?,
    infoTag: String?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = RobotoCondensedFontFamily,
                color = titleColor,
                fontSize = 12.sp,
                letterSpacing = 0.85.sp,
                fontWeight = FontWeight.Bold
            )
        )
        if (onInfoClick != null) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onInfoClick)
                    .then(if (infoTag != null) Modifier.testTag(infoTag) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.map_options_info_desc, title),
                    tint = mutedColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun MapOptionTile(
    label: String,
    selected: Boolean,
    activeAccent: Color,
    idleBorder: Color,
    labelColor: Color,
    subLabelColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    artwork: DrawScope.() -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) activeAccent else idleBorder,
        animationSpec = tween(180),
        label = "map_tile_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) activeAccent else labelColor,
        animationSpec = tween(180),
        label = "map_tile_text"
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (selected) activeAccent.copy(alpha = 0.14f) else Color.Transparent,
            border = BorderStroke(
                width = if (selected) 2.2.dp else 1.dp,
                color = borderColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .testTag(testTag)
        ) {
            Canvas(modifier = Modifier.fillMaxSize(), onDraw = artwork)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = textColor,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = subLabelColor,
                        fontSize = 10.sp
                    )
                )
            }
        }
    }
}
