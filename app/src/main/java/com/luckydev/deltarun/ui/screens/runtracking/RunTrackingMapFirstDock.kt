package com.luckydev.deltarun.ui.screens.runtracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.map.MapHeatmapOption
import com.luckydev.deltarun.map.MapTerrainOption
import com.luckydev.deltarun.map.MapTypeOption
import com.luckydev.deltarun.ui.components.MapVisualStyle
import com.luckydev.deltarun.ui.components.ReferenceAmberSolid
import com.luckydev.deltarun.ui.components.ReferenceBodyMutedDark
import com.luckydev.deltarun.ui.components.ReferenceEmeraldBright
import com.luckydev.deltarun.ui.components.ReferenceModalBorderDark
import com.luckydev.deltarun.ui.components.ReferenceModalFillDark
import com.luckydev.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.luckydev.deltarun.ui.components.ReferencePrimaryBtnTopDark
import com.luckydev.deltarun.ui.components.swatchColor
import com.luckydev.deltarun.ui.theme.RobotoCondensedFontFamily
import kotlin.math.roundToInt

@Composable
internal fun RunTrackingFloatingTopBar(
    tagPrefix: String,
    screenTitle: String,
    @Suppress("UNUSED_PARAMETER") screenSubtitle: String,
    @Suppress("UNUSED_PARAMETER") isLocked: Boolean,
    @Suppress("UNUSED_PARAMETER") isRunning: Boolean,
    distanceLockedMsg: String,
    @Suppress("UNUSED_PARAMETER") hasEditTarget: Boolean,
    onExitToHome: (String) -> Unit,
    onOpenSettings: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onPillClick: () -> Unit,
    gpsTelemetry: GpsRunTelemetry? = null,
    onRequestLocationPermission: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    onOpenLayers: (() -> Unit)? = null
) {
    val accuracy = gpsTelemetry?.accuracyMeters?.roundToInt()
    val (dotColor, pillLabel) = when {
        gpsTelemetry == null -> ReferenceEmeraldBright to screenTitle.uppercase()
        !gpsTelemetry.hasPermission -> ReferenceBodyMutedDark to stringResource(R.string.home_gps_off_pill)
        gpsTelemetry.hasFix && accuracy != null ->
            ReferenceEmeraldBright to stringResource(R.string.home_gps_accuracy_pill_format, accuracy)
        gpsTelemetry.hasFix -> ReferenceEmeraldBright to stringResource(R.string.run_hud_gps_acquired).uppercase()
        else -> ReferenceAmberSolid to stringResource(R.string.home_gps_searching_pill)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            onClick = { onExitToHome(distanceLockedMsg) },
            shape = CircleShape,
            color = ReferenceModalFillDark.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, ReferenceModalBorderDark),
            modifier = Modifier
                .size(48.dp)
                .testTag("${tagPrefix}_home_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.CloseFullscreen,
                    contentDescription = stringResource(R.string.run_hud_back_desc),
                    tint = Color(0xFFF6ECE8),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Centered Live GPS Accuracy Pill
        Surface(
            shape = CircleShape,
            color = ReferenceModalFillDark.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, ReferenceModalBorderDark),
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .minimumInteractiveComponentSize()
                .height(40.dp)
                .clip(CircleShape)
                .clickable(
                    enabled = gpsTelemetry?.hasPermission == false && onRequestLocationPermission != null,
                    onClick = { onRequestLocationPermission?.invoke() }
                )
                .testTag("${tagPrefix}_top_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = pillLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 0.8.sp,
                        color = Color(0xFFF6ECE8)
                    )
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onToggleTheme != null) {
                Surface(
                    onClick = onToggleTheme,
                    shape = CircleShape,
                    color = ReferenceModalFillDark.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, ReferenceModalBorderDark),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${tagPrefix}_theme_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Contrast,
                            contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                            tint = Color(0xFFF6ECE8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = { onOpenLayers?.invoke() ?: onOpenSettings() },
                shape = CircleShape,
                color = ReferenceModalFillDark.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, ReferenceModalBorderDark),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${tagPrefix}_settings_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = stringResource(R.string.map_layers_button_desc),
                        tint = Color(0xFFF6ECE8),
                        modifier = Modifier.size(20.dp)
                    )
                }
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
        if (enable3DMapView) {
            Surface(
                onClick = onToggle3D,
                shape = CircleShape,
                color = if (is3DMode) ReferencePrimaryBtnTopDark else ReferenceModalFillDark.copy(alpha = 0.92f),
                border = BorderStroke(
                    1.dp,
                    if (is3DMode) ReferencePrimaryBtnBorderDark else ReferenceModalBorderDark
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("map_3d_toggle_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(if (is3DMode) R.string.map_hud_3d else R.string.map_hud_2d),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color(0xFFF6ECE8),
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
            color = if (!followRunner) ReferencePrimaryBtnTopDark else ReferenceModalFillDark.copy(alpha = 0.92f),
            border = BorderStroke(
                1.dp,
                if (!followRunner) ReferencePrimaryBtnBorderDark else ReferenceModalBorderDark
            ),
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
                            .background(ReferenceAmberSolid)
                    )
                    Text(
                        text = stringResource(R.string.map_hud_compass_north),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color(0xFFF6ECE8),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    )
                }
            }
        }

        Box {
            Surface(
                onClick = onOpenLayers,
                shape = CircleShape,
                color = if (activeOverlayCount > 0) ReferencePrimaryBtnTopDark else ReferenceModalFillDark.copy(alpha = 0.92f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (activeOverlayCount > 0) ReferencePrimaryBtnBorderDark else ReferenceModalBorderDark
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${tagPrefix}_map_layers_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = stringResource(R.string.map_layers_button_desc),
                        tint = Color(0xFFF6ECE8),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (activeOverlayCount > 0) {
                Surface(
                    color = ReferenceAmberSolid,
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeOverlayCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF18080D),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.sp
                            )
                        )
                    }
                }
            } else {
                // Keep subtle style swatch dot to indicate current map visual style
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-1).dp, y = 1.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(activeMapStyle.swatchColor)
                )
            }
        }
    }
}
