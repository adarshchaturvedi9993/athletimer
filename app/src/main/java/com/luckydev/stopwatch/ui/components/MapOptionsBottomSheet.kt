package com.luckydev.stopwatch.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.map.MapHeatmapOption
import com.luckydev.stopwatch.map.MapTerrainOption
import com.luckydev.stopwatch.map.MapTypeOption
import com.luckydev.stopwatch.ui.theme.MapOptionActiveOrange
import com.luckydev.stopwatch.ui.theme.MapOptionSheetBg
import com.luckydev.stopwatch.ui.theme.MapOptionSubLabel
import com.luckydev.stopwatch.ui.theme.MapOptionTileBorderIdle
import com.luckydev.stopwatch.ui.theme.MapTileTealBg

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
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeInfoTopic by remember { mutableStateOf<MapInfoTopic?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MapOptionSheetBg,
        contentColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MapOptionSubLabel.copy(alpha = 0.55f),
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
                .padding(top = 6.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Map Types
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MapSectionHeader(
                    title = stringResource(R.string.map_options_types_title),
                    onInfoClick = null,
                    infoTag = null
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MapOptionTile(
                        label = stringResource(R.string.map_type_standard),
                        selected = selectedMapType == MapTypeOption.STANDARD,
                        testTag = "map_option_type_standard",
                        onClick = { onSelectMapType(MapTypeOption.STANDARD) },
                        modifier = Modifier.weight(1f)
                    ) { drawStandardTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_type_satellite),
                        selected = selectedMapType == MapTypeOption.SATELLITE,
                        testTag = "map_option_type_satellite",
                        onClick = { onSelectMapType(MapTypeOption.SATELLITE) },
                        modifier = Modifier.weight(1f)
                    ) { drawSatelliteTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_type_hybrid),
                        selected = selectedMapType == MapTypeOption.HYBRID,
                        testTag = "map_option_type_hybrid",
                        onClick = { onSelectMapType(MapTypeOption.HYBRID) },
                        modifier = Modifier.weight(1f)
                    ) { drawHybridTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_type_winter),
                        selected = selectedMapType == MapTypeOption.WINTER,
                        testTag = "map_option_type_winter",
                        onClick = { onSelectMapType(MapTypeOption.WINTER) },
                        modifier = Modifier.weight(1f)
                    ) { drawWinterTile() }
                }
            }

            // 2. Heatmaps
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MapSectionHeader(
                    title = stringResource(R.string.map_options_heatmaps_title),
                    onInfoClick = { activeInfoTopic = MapInfoTopic.HEATMAPS },
                    infoTag = "map_options_info_heatmaps"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MapOptionTile(
                        label = stringResource(R.string.map_heatmap_global),
                        subLabel = stringResource(R.string.map_heatmap_global_sub),
                        selected = selectedHeatmap == MapHeatmapOption.GLOBAL,
                        testTag = "map_option_heatmap_global",
                        onClick = {
                            val next = if (selectedHeatmap == MapHeatmapOption.GLOBAL) {
                                MapHeatmapOption.NONE
                            } else {
                                MapHeatmapOption.GLOBAL
                            }
                            onSelectHeatmap(next)
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawHeatmapGlobalTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_heatmap_weekly),
                        selected = selectedHeatmap == MapHeatmapOption.WEEKLY,
                        testTag = "map_option_heatmap_weekly",
                        onClick = {
                            val next = if (selectedHeatmap == MapHeatmapOption.WEEKLY) {
                                MapHeatmapOption.NONE
                            } else {
                                MapHeatmapOption.WEEKLY
                            }
                            onSelectHeatmap(next)
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawHeatmapWeeklyTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_heatmap_night),
                        selected = selectedHeatmap == MapHeatmapOption.NIGHT,
                        testTag = "map_option_heatmap_night",
                        onClick = {
                            val next = if (selectedHeatmap == MapHeatmapOption.NIGHT) {
                                MapHeatmapOption.NONE
                            } else {
                                MapHeatmapOption.NIGHT
                            }
                            onSelectHeatmap(next)
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawHeatmapNightTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_heatmap_personal),
                        selected = selectedHeatmap == MapHeatmapOption.PERSONAL,
                        testTag = "map_option_heatmap_personal",
                        onClick = {
                            val next = if (selectedHeatmap == MapHeatmapOption.PERSONAL) {
                                MapHeatmapOption.NONE
                            } else {
                                MapHeatmapOption.PERSONAL
                            }
                            onSelectHeatmap(next)
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawHeatmapPersonalTile() }
                }
            }

            // 3. Layers
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MapSectionHeader(
                    title = stringResource(R.string.map_options_layers_title),
                    onInfoClick = { activeInfoTopic = MapInfoTopic.LAYERS },
                    infoTag = "map_options_info_layers"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MapOptionTile(
                        label = stringResource(R.string.map_layer_poi),
                        selected = showPointsOfInterest,
                        testTag = "map_option_layer_poi",
                        onClick = { onTogglePointsOfInterest(!showPointsOfInterest) },
                        modifier = Modifier.weight(1f)
                    ) { drawPoiLayerTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_layer_bike_lanes),
                        selected = showBikeLanes,
                        testTag = "map_option_layer_bike",
                        onClick = { onToggleBikeLanes(!showBikeLanes) },
                        modifier = Modifier.weight(1f)
                    ) { drawBikeLanesTile() }

                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            // 4. Terrain
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MapSectionHeader(
                    title = stringResource(R.string.map_options_terrain_title),
                    onInfoClick = { activeInfoTopic = MapInfoTopic.TERRAIN },
                    infoTag = "map_options_info_terrain"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MapOptionTile(
                        label = stringResource(R.string.map_terrain_aspect),
                        selected = selectedTerrain == MapTerrainOption.ASPECT,
                        testTag = "map_option_terrain_aspect",
                        onClick = {
                            val next = if (selectedTerrain == MapTerrainOption.ASPECT) {
                                MapTerrainOption.NONE
                            } else {
                                MapTerrainOption.ASPECT
                            }
                            onSelectTerrain(next)
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawAspectTerrainTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_terrain_avalanche),
                        selected = selectedTerrain == MapTerrainOption.AVALANCHE_GRADIENT,
                        testTag = "map_option_terrain_avalanche",
                        onClick = {
                            val next = if (selectedTerrain == MapTerrainOption.AVALANCHE_GRADIENT) {
                                MapTerrainOption.NONE
                            } else {
                                MapTerrainOption.AVALANCHE_GRADIENT
                            }
                            onSelectTerrain(next)
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawAvalancheTerrainTile() }

                    MapOptionTile(
                        label = stringResource(R.string.map_terrain_gradient),
                        selected = selectedTerrain == MapTerrainOption.GRADIENT,
                        testTag = "map_option_terrain_gradient",
                        onClick = {
                            val next = if (selectedTerrain == MapTerrainOption.GRADIENT) {
                                MapTerrainOption.NONE
                            } else {
                                MapTerrainOption.GRADIENT
                            }
                            onSelectTerrain(next)
                        },
                        modifier = Modifier.weight(1f)
                    ) { drawGradientTerrainTile() }

                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    activeInfoTopic?.let { topic ->
        val (titleRes, bodyRes) = when (topic) {
            MapInfoTopic.HEATMAPS -> R.string.map_options_info_heatmaps_title to R.string.map_options_info_heatmaps_body
            MapInfoTopic.LAYERS -> R.string.map_options_info_layers_title to R.string.map_options_info_layers_body
            MapInfoTopic.TERRAIN -> R.string.map_options_info_terrain_title to R.string.map_options_info_terrain_body
        }
        AlertDialog(
            onDismissRequest = { activeInfoTopic = null },
            containerColor = MapOptionSheetBg,
            titleContentColor = Color.White,
            textContentColor = MapOptionSubLabel,
            title = {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = stringResource(bodyRes),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { activeInfoTopic = null }) {
                    Text(
                        text = stringResource(R.string.map_options_got_it),
                        color = MapOptionActiveOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun MapSectionHeader(
    title: String,
    onInfoClick: (() -> Unit)?,
    infoTag: String?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                fontSize = 18.sp,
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
                    tint = MapOptionSubLabel,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MapOptionTile(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    artwork: DrawScope.() -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MapTileTealBg,
            border = BorderStroke(
                width = if (selected) 2.2.dp else 1.dp,
                color = if (selected) MapOptionActiveOrange else MapOptionTileBorderIdle
            ),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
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
                    color = if (selected) MapOptionActiveOrange else Color.White,
                    fontSize = 12.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MapOptionSubLabel,
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}
