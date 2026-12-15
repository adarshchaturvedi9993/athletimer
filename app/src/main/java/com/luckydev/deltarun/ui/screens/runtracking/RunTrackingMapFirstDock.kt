package com.luckydev.deltarun.ui.screens.runtracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.map.MapHeatmapOption
import com.luckydev.deltarun.map.MapTerrainOption
import com.luckydev.deltarun.map.MapTypeOption
import com.luckydev.deltarun.ui.components.MapVisualStyle
import com.luckydev.deltarun.ui.components.swatchColor
import com.luckydev.deltarun.ui.theme.DeltaRunTrackAccent
import com.luckydev.deltarun.ui.theme.MapHudBorder
import com.luckydev.deltarun.ui.theme.MapHudGlassDarkStrong
import com.luckydev.deltarun.ui.theme.MapOptionActiveOrange
import com.luckydev.deltarun.ui.theme.RunHudSubText

@Composable
internal fun RunTrackingFloatingTopBar(
    tagPrefix: String,
    screenTitle: String,
    screenSubtitle: String,
    isLocked: Boolean,
    isRunning: Boolean,
    distanceLockedMsg: String,
    hasEditTarget: Boolean,
    onExitToHome: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onPillClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = { onExitToHome(distanceLockedMsg) },
            shape = CircleShape,
            color = MapHudGlassDarkStrong,
            border = BorderStroke(0.5.dp, MapHudBorder),
            modifier = Modifier
                .size(48.dp)
                .testTag("${tagPrefix}_home_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.run_hud_back_desc),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Surface(
            onClick = onPillClick,
            enabled = !isLocked,
            shape = RoundedCornerShape(16.dp),
            color = MapHudGlassDarkStrong,
            border = BorderStroke(
                width = if (isRunning) 1.dp else 0.5.dp,
                color = if (isRunning) DeltaRunTrackAccent.copy(alpha = 0.75f) else MapHudBorder
            ),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("${tagPrefix}_top_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DeltaRunTrackAccent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hasEditTarget) Icons.Filled.Tune else Icons.AutoMirrored.Filled.DirectionsRun,
                        contentDescription = null,
                        tint = DeltaRunTrackAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = screenTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = screenSubtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = RunHudSubText,
                            fontSize = 10.sp
                        )
                    )
                }
            }
        }

        Surface(
            onClick = onOpenSettings,
            shape = CircleShape,
            color = MapHudGlassDarkStrong,
            border = BorderStroke(0.5.dp, MapHudBorder),
            modifier = Modifier
                .size(48.dp)
                .testTag("${tagPrefix}_settings_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.run_hud_settings_desc),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun RunTrackingRightMapControls(
    tagPrefix: String,
    activeMapStyle: MapVisualStyle,
    activeMapType: MapTypeOption = MapTypeOption.STANDARD,
    activeHeatmap: MapHeatmapOption = MapHeatmapOption.NONE,
    showBikeLanes: Boolean = false,
    activeTerrain: MapTerrainOption = MapTerrainOption.NONE,
    enable3DMapView: Boolean,
    is3DMode: Boolean,
    followRunner: Boolean,
    cameraBearingDeg: Float,
    onOpenLayers: () -> Unit,
    onToggle3D: () -> Unit,
    onRecenterOrResetNorth: () -> Unit
) {
    val activeOverlayCount = buildList {
        if (activeMapType != MapTypeOption.STANDARD) add(1)
        if (activeHeatmap != MapHeatmapOption.NONE) add(1)
        if (showBikeLanes) add(1)
        if (activeTerrain != MapTerrainOption.NONE) add(1)
    }.size

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box {
            Surface(
                onClick = onOpenLayers,
                shape = CircleShape,
                color = if (activeOverlayCount > 0) MapOptionActiveOrange.copy(alpha = 0.22f) else MapHudGlassDarkStrong,
                border = BorderStroke(
                    width = if (activeOverlayCount > 0) 1.dp else 0.5.dp,
                    color = if (activeOverlayCount > 0) MapOptionActiveOrange else MapHudBorder
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${tagPrefix}_map_layers_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = stringResource(R.string.map_layers_button_desc),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                color = if (activeOverlayCount > 0) MapOptionActiveOrange else activeMapStyle.swatchColor,
                shape = CircleShape,
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.85f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (activeOverlayCount > 0) {
                            activeOverlayCount.toString()
                        } else {
                            stringResource(R.string.map_layers_badge_count)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (activeOverlayCount == 0 &&
                                (activeMapStyle == MapVisualStyle.BRIGHT || activeMapStyle == MapVisualStyle.MINIMAL)
                            ) {
                                Color.Black
                            } else {
                                Color.White
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp
                        )
                    )
                }
            }
        }

        if (enable3DMapView) {
            Surface(
                onClick = onToggle3D,
                shape = CircleShape,
                color = if (is3DMode) MapOptionActiveOrange else MapHudGlassDarkStrong,
                border = BorderStroke(0.5.dp, if (is3DMode) Color.White.copy(alpha = 0.7f) else MapHudBorder),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("map_3d_toggle_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(if (is3DMode) R.string.map_hud_3d else R.string.map_hud_2d),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    )
                }
            }
        }

        Surface(
            onClick = onRecenterOrResetNorth,
            shape = CircleShape,
            color = if (!followRunner) MapOptionActiveOrange else MapHudGlassDarkStrong,
            border = BorderStroke(0.5.dp, MapHudBorder),
            modifier = Modifier
                .size(48.dp)
                .testTag("map_recenter_button")
        ) {
            if (!followRunner) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = stringResource(R.string.map_hud_recenter_desc),
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.rotate(-cameraBearingDeg)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MapOptionActiveOrange)
                    )
                    Text(
                        text = stringResource(R.string.map_hud_compass_north),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    )
                }
            }
        }
    }
}
