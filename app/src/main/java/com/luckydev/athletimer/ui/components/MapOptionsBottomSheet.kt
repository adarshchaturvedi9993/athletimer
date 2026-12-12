package com.luckydev.athletimer.ui.components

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.map.MapHeatmapOption
import com.luckydev.athletimer.map.MapTerrainOption
import com.luckydev.athletimer.map.MapTypeOption
import com.luckydev.athletimer.ui.theme.AthletimerTrackAccent
import com.luckydev.athletimer.ui.theme.EmeraldSuccess
import com.luckydev.athletimer.ui.theme.MapOptionActiveOrange
import com.luckydev.athletimer.ui.theme.MapOptionSheetBg
import com.luckydev.athletimer.ui.theme.MapOptionSubLabel
import com.luckydev.athletimer.ui.theme.MapOptionTileBorderIdle
import com.luckydev.athletimer.ui.theme.MapTileHeatAmber
import com.luckydev.athletimer.ui.theme.MapTileHeatBlue
import com.luckydev.athletimer.ui.theme.MapTileHeatCyan
import com.luckydev.athletimer.ui.theme.MapTileHeatPurple
import com.luckydev.athletimer.ui.theme.MapTileSatGreenDark
import com.luckydev.athletimer.ui.theme.MapTileSatGreenLight
import com.luckydev.athletimer.ui.theme.MapTileSatGreenMid
import com.luckydev.athletimer.ui.theme.MapTileTealBg
import com.luckydev.athletimer.ui.theme.MapTileTealRoad
import com.luckydev.athletimer.ui.theme.MapTileTerrainCrimson
import com.luckydev.athletimer.ui.theme.MapTileTerrainLime
import com.luckydev.athletimer.ui.theme.MapTileTerrainOrange
import com.luckydev.athletimer.ui.theme.MapTileWinterShadow
import com.luckydev.athletimer.ui.theme.MapTileWinterSky
import com.luckydev.athletimer.ui.theme.MapTileWinterSnow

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

private fun DrawScope.sCurvePath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.42f, 0f)
    cubicTo(w * 0.34f, h * 0.32f, w * 0.72f, h * 0.48f, w * 0.56f, h * 0.70f)
    cubicTo(w * 0.44f, h * 0.85f, w * 0.46f, h * 0.94f, w * 0.48f, h)
}

private fun DrawScope.drawStandardTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val minorRoad = Path().apply {
        moveTo(0f, h * 0.36f)
        lineTo(w * 0.44f, h * 0.52f)
        lineTo(w, h * 0.74f)
    }
    drawPath(
        minorRoad,
        color = MapTileTealRoad.copy(alpha = 0.6f),
        style = Stroke(
            width = w * 0.03f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.06f, w * 0.04f))
        )
    )
    drawLine(
        color = MapTileTealRoad,
        start = Offset(w * 0.72f, 0f),
        end = Offset(w * 0.86f, h * 0.65f),
        strokeWidth = w * 0.025f
    )
    val road = sCurvePath(w, h)
    drawPath(
        road,
        color = MapTileTealRoad,
        style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        road,
        color = EmeraldSuccess,
        style = Stroke(width = w * 0.038f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawSatelliteTile() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(MapTileSatGreenDark, MapTileSatGreenMid, MapTileSatGreenLight),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    )
    drawCircle(MapTileSatGreenLight.copy(alpha = 0.55f), radius = w * 0.24f, center = Offset(w * 0.22f, h * 0.28f))
    drawCircle(MapTileSatGreenDark.copy(alpha = 0.72f), radius = w * 0.28f, center = Offset(w * 0.76f, h * 0.36f))
    drawCircle(MapTileSatGreenLight.copy(alpha = 0.45f), radius = w * 0.22f, center = Offset(w * 0.72f, h * 0.78f))
    val trail = sCurvePath(w, h)
    drawPath(trail, color = MapTileSatGreenDark, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
}

private fun DrawScope.drawHybridTile() {
    drawSatelliteTile()
    val w = size.width
    val h = size.height
    val whiteRoad = Path().apply {
        moveTo(w * 0.08f, h * 0.28f)
        lineTo(w * 0.48f, h * 0.42f)
        lineTo(w * 0.92f, h * 0.22f)
    }
    drawPath(whiteRoad, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = w * 0.028f, cap = StrokeCap.Round))
    val route = sCurvePath(w, h)
    drawPath(route, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
    drawPath(route, color = EmeraldSuccess, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round))
}

private fun DrawScope.drawWinterTile() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(listOf(MapTileWinterSky, MapTileWinterSnow))
    )
    val ridge = Path().apply {
        moveTo(0f, h * 0.48f)
        lineTo(w * 0.34f, h * 0.24f)
        lineTo(w * 0.68f, h * 0.38f)
        lineTo(w, h * 0.28f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(ridge, color = MapTileWinterSnow)
    val shadowSlope = Path().apply {
        moveTo(w * 0.34f, h * 0.24f)
        lineTo(w * 0.54f, h * 0.62f)
        lineTo(w * 0.20f, h * 0.68f)
        close()
    }
    drawPath(shadowSlope, color = MapTileWinterShadow.copy(alpha = 0.55f))
    val skiLine = Path().apply {
        moveTo(0f, h * 0.44f)
        lineTo(w * 0.92f, h)
    }
    drawPath(skiLine, color = Color(0xFF1E293B), style = Stroke(width = w * 0.045f, cap = StrokeCap.Round))
}

private fun DrawScope.drawHeatmapGlobalTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val p1 = sCurvePath(w, h)
    val p2 = Path().apply {
        moveTo(0f, h * 0.62f)
        cubicTo(w * 0.38f, h * 0.55f, w * 0.64f, h * 0.32f, w, h * 0.35f)
    }
    listOf(p1, p2).forEach { p ->
        drawPath(p, color = MapTileHeatBlue.copy(alpha = 0.6f), style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
        drawPath(p, color = MapTileHeatCyan, style = Stroke(width = w * 0.08f, cap = StrokeCap.Round))
        drawPath(p, color = Color.White, style = Stroke(width = w * 0.03f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawHeatmapWeeklyTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val p = sCurvePath(w, h)
    drawPath(
        p,
        brush = Brush.horizontalGradient(listOf(MapTileHeatCyan, EmeraldSuccess, MapTileHeatAmber, MapTileTerrainCrimson)),
        style = Stroke(width = w * 0.24f, cap = StrokeCap.Round)
    )
    drawPath(p, color = MapTileHeatBlue.copy(alpha = 0.7f), style = Stroke(width = w * 0.12f, cap = StrokeCap.Round))
    drawPath(p, color = MapTileHeatCyan, style = Stroke(width = w * 0.045f, cap = StrokeCap.Round))
}

private fun DrawScope.drawHeatmapNightTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val p = sCurvePath(w, h)
    drawPath(p, color = MapTileHeatAmber.copy(alpha = 0.4f), style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
    drawPath(p, color = MapTileHeatAmber, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round))
}

private fun DrawScope.drawHeatmapPersonalTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val p1 = sCurvePath(w, h)
    val p2 = Path().apply {
        moveTo(0f, h * 0.56f)
        lineTo(w * 0.52f, h * 0.45f)
        lineTo(w, h * 0.60f)
    }
    listOf(p1, p2).forEach { p ->
        drawPath(p, color = MapTileHeatPurple.copy(alpha = 0.48f), style = Stroke(width = w * 0.15f, cap = StrokeCap.Round))
        drawPath(p, color = MapTileHeatPurple, style = Stroke(width = w * 0.06f, cap = StrokeCap.Round))
        drawPath(p, color = Color.White, style = Stroke(width = w * 0.025f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawPoiLayerTile() {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF282D30))
    drawLine(Color(0xFF474E54), Offset(w * 0.1f, h * 0.85f), Offset(w * 0.85f, h * 0.15f), strokeWidth = w * 0.09f)
    // Teal Parking Pin
    drawCircle(Color.White, radius = w * 0.19f, center = Offset(w * 0.34f, h * 0.58f))
    drawCircle(Color(0xFF4F7C82), radius = w * 0.16f, center = Offset(w * 0.34f, h * 0.58f))
    drawLine(Color.White, Offset(w * 0.30f, h * 0.51f), Offset(w * 0.30f, h * 0.65f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
    drawArc(
        color = Color.White,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.30f, h * 0.51f),
        size = Size(w * 0.09f, h * 0.08f),
        style = Stroke(width = w * 0.038f)
    )
    // Coral Cafe/POI Pin
    drawCircle(Color.White, radius = w * 0.21f, center = Offset(w * 0.68f, h * 0.38f))
    drawCircle(AthletimerTrackAccent, radius = w * 0.18f, center = Offset(w * 0.68f, h * 0.38f))
    drawLine(Color.White, Offset(w * 0.64f, h * 0.30f), Offset(w * 0.64f, h * 0.45f), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(w * 0.72f, h * 0.30f), Offset(w * 0.72f, h * 0.45f), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
}

private fun DrawScope.drawBikeLanesTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    drawLine(
        color = MapTileTealRoad,
        start = Offset(w * 0.48f, 0f),
        end = Offset(w * 0.68f, h),
        strokeWidth = w * 0.08f
    )
    drawLine(
        color = EmeraldSuccess,
        start = Offset(0f, h * 0.68f),
        end = Offset(w * 0.76f, h * 0.22f),
        strokeWidth = w * 0.06f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = EmeraldSuccess,
        start = Offset(w * 0.68f, 0f),
        end = Offset(w * 0.24f, h),
        strokeWidth = w * 0.045f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.08f, w * 0.05f))
    )
}

private fun DrawScope.drawAspectTerrainTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileWinterSky)
    val warmPeak = Path().apply {
        moveTo(w * 0.35f, h * 0.85f)
        lineTo(w * 0.68f, h * 0.28f)
        lineTo(w, h * 0.56f)
        lineTo(w, h)
        lineTo(w * 0.25f, h)
        close()
    }
    drawPath(warmPeak, color = MapTileTerrainOrange)
    val snowPeak = Path().apply {
        moveTo(0f, h * 0.56f)
        lineTo(w * 0.28f, h * 0.22f)
        lineTo(w * 0.56f, h * 0.86f)
        lineTo(0f, h)
        close()
    }
    drawPath(snowPeak, color = MapTileWinterSnow)
    val blueShade = Path().apply {
        moveTo(w * 0.28f, h * 0.22f)
        lineTo(w * 0.56f, h * 0.86f)
        lineTo(w * 0.30f, h * 0.90f)
        close()
    }
    drawPath(blueShade, color = Color(0xFF93C5FD))
}

private fun DrawScope.drawAvalancheTerrainTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileWinterSky)
    val base = Path().apply {
        moveTo(0f, h * 0.38f)
        lineTo(w * 0.42f, h * 0.24f)
        lineTo(w, h * 0.36f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        base,
        brush = Brush.verticalGradient(listOf(MapTileTerrainCrimson, MapTileHeatAmber, Color(0xFF1F2937)))
    )
    drawCircle(MapTileHeatAmber.copy(alpha = 0.72f), radius = w * 0.18f, center = Offset(w * 0.30f, h * 0.46f))
    drawCircle(MapTileTerrainCrimson.copy(alpha = 0.85f), radius = w * 0.15f, center = Offset(w * 0.70f, h * 0.52f))
}

private fun DrawScope.drawGradientTerrainTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileWinterSky)
    val slope = Path().apply {
        moveTo(0f, h * 0.34f)
        lineTo(w * 0.50f, h * 0.20f)
        lineTo(w, h * 0.34f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        slope,
        brush = Brush.linearGradient(
            listOf(MapTileTerrainLime, MapTileHeatAmber, MapTileTerrainOrange, MapTileTerrainCrimson),
            start = Offset(0f, h * 0.3f),
            end = Offset(w, h)
        )
    )
    val valley = Path().apply {
        moveTo(w * 0.44f, h * 0.32f)
        lineTo(w * 0.64f, h)
        lineTo(w * 0.32f, h)
        close()
    }
    drawPath(valley, color = MapTileTerrainLime.copy(alpha = 0.75f))
}
