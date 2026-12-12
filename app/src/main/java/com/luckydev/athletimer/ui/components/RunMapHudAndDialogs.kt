package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.athletimer.R
import com.luckydev.athletimer.config.LocalFeatureFlagsProvider
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.map.MapDownloadStatus
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.ui.theme.AthletimerAmberGold
import com.luckydev.athletimer.ui.theme.AthletimerTrackAccent
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.EmeraldSuccess
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.MapHudChipHighlight
import com.luckydev.athletimer.ui.theme.MapHudChipOnHighlight
import com.luckydev.athletimer.ui.theme.MapHudGlassBorderSoft
import com.luckydev.athletimer.ui.theme.MapHudGlassDarkStrong
import com.luckydev.athletimer.ui.theme.SkyHydration
import com.luckydev.athletimer.util.TimeFormatter
import kotlin.math.roundToInt

internal val RouteCoreAccent = AthletimerTrackAccent
internal val HudGlassDark = MapHudGlassDarkStrong
internal val HudGlassBorder = MapHudGlassBorderSoft

@Composable
internal fun BoxScope.RunMapHudOverlay(
    isActive: Boolean,
    mapState: OfflineMapUiState,
    followRunner: Boolean,
    enable3DMapView: Boolean,
    is3DMode: Boolean,
    effectivePitch: Float,
    cameraBearingDeg: Float,
    compactHud: Boolean,
    activeStyle: MapVisualStyle,
    pitchOverrideDeg: Float?,
    onVisualStyleChange: ((MapVisualStyle) -> Unit)?,
    onResetNorth: () -> Unit,
    onCycleStyle: () -> Unit,
    onToggle3D: () -> Unit,
    onRecenter: () -> Unit,
    onExpandClick: (() -> Unit)?
) {
    val statusDotColor = when {
        isActive -> EmeraldSuccess
        mapState.downloadStatus == MapDownloadStatus.READY_OFFLINE -> EmeraldSuccess
        mapState.isOnline -> SkyHydration
        else -> AthletimerAmberGold
    }
    val statusText = when {
        !followRunner -> stringResource(R.string.map_hud_free_pan_format, cameraBearingDeg.roundToInt())
        enable3DMapView && is3DMode -> stringResource(R.string.map_hud_drone_deg_format, effectivePitch.roundToInt())
        else -> stringResource(R.string.map_hud_drone_2d)
    }

    Surface(
        color = HudGlassDark,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, HudGlassBorder),
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusDotColor)
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = HudGlassDark,
            shape = CircleShape,
            border = BorderStroke(1.dp, HudGlassBorder),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onResetNorth)
        ) {
            Icon(
                imageVector = Icons.Filled.Explore,
                contentDescription = stringResource(R.string.map_hud_recenter_desc),
                tint = Color.White,
                modifier = Modifier
                    .padding(7.dp)
                    .size(16.dp)
                    .rotate(-cameraBearingDeg)
            )
        }

        if (!compactHud || onVisualStyleChange != null) {
            MapHudActionPill(
                label = stringResource(activeStyle.shortLabelRes),
                highlighted = false,
                testTag = "map_style_toggle_button",
                onClick = onCycleStyle
            )
        }

        if (pitchOverrideDeg == null && enable3DMapView) {
            MapHudActionPill(
                label = stringResource(if (is3DMode) R.string.map_hud_3d else R.string.map_hud_2d),
                highlighted = is3DMode,
                testTag = "map_3d_toggle_button",
                onClick = onToggle3D
            )
        }

        if (!followRunner) {
            Surface(
                color = RouteCoreAccent,
                shape = CircleShape,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onRecenter)
                    .testTag("map_recenter_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.MyLocation,
                    contentDescription = stringResource(R.string.map_hud_recenter_desc),
                    tint = Color.White,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(16.dp)
                )
            }
        }

        if (onExpandClick != null) {
            Surface(
                color = HudGlassDark,
                shape = CircleShape,
                border = BorderStroke(1.dp, HudGlassBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onExpandClick)
                    .testTag("map_expand_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.OpenInFull,
                    contentDescription = stringResource(R.string.map_hud_expand_desc),
                    tint = Color.White,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun MapHudActionPill(
    label: String,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (highlighted) MapHudChipHighlight else HudGlassDark,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (highlighted) RouteCoreAccent else HudGlassBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (highlighted) MapHudChipOnHighlight else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun FullScreenRunMapDialog(
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?,
    currentBearingDeg: Float,
    exactDistanceCm: Long,
    avgPaceSecPerKm: Int,
    isActive: Boolean,
    animationsEnabled: Boolean,
    mapState: OfflineMapUiState,
    initialVisualStyle: MapVisualStyle = MapVisualStyle.AUTO,
    onVisualStyleSelected: ((MapVisualStyle) -> Unit)? = null,
    onDownloadMap: () -> Unit = {},
    onCancelDownload: () -> Unit = {},
    onShareClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val featureFlags = LocalFeatureFlagsProvider.current
    var pitchSlider by remember {
        mutableFloatStateOf(if (featureFlags.enable3DMapView) DEFAULT_DRONE_PITCH else MIN_PITCH_DEG)
    }
    var selectedStyle by remember(initialVisualStyle) { mutableStateOf(initialVisualStyle) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Terrain,
                            contentDescription = null,
                            tint = RouteCoreAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.map_hud_drone_title),
                                style = TextStyle(
                                    fontFamily = BebasNeueFontFamily,
                                    fontSize = 22.sp,
                                    letterSpacing = 1.3.sp,
                                    color = colors.primaryText
                                )
                            )
                            Text(
                                text = stringResource(
                                    R.string.three_part_dot_format,
                                    TimeFormatter.formatCentimeterDistance(exactDistanceCm),
                                    stringResource(
                                        R.string.pace_per_km_spaced_format,
                                        TimeFormatter.formatPace(avgPaceSecPerKm)
                                    ),
                                    mapState.sessionDataText
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onShareClick != null) {
                            Surface(
                                color = RouteCoreAccent,
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onShareClick)
                                    .testTag("fullscreen_map_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = stringResource(R.string.map_hud_share_desc),
                                    tint = Color.White,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Surface(
                            color = colors.cardBackground,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.divider),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                                .testTag("close_fullscreen_map_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.map_hud_close_desc),
                                tint = colors.primaryText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    RunMapView(
                        points = points,
                        currentLat = currentLat,
                        currentLon = currentLon,
                        currentBearingDeg = currentBearingDeg,
                        isActive = isActive,
                        animationsEnabled = animationsEnabled,
                        mapState = mapState,
                        onDownloadMap = onDownloadMap,
                        onCancelDownload = onCancelDownload,
                        interactiveGestures = true,
                        onExpandClick = null,
                        compactHud = false,
                        pitchOverrideDeg = pitchSlider,
                        visualStyleOverride = selectedStyle,
                        onVisualStyleChange = { selectedStyle = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.divider)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Layers,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.map_hud_look_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MapVisualStyle.entries.forEach { style ->
                                    val active = style == selectedStyle
                                    Surface(
                                        color = if (active) RouteCoreAccent else colors.secondaryBackground,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) RouteCoreAccent else colors.divider
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                selectedStyle = style
                                                onVisualStyleSelected?.invoke(style)
                                            }
                                            .testTag("map_theme_chip_${style.key}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(style.swatchColor)
                                            )
                                            Text(
                                                text = stringResource(style.fullLabelRes),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (active) Color.White else colors.primaryText,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (featureFlags.enable3DMapView) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.map_hud_tilt_format, pitchSlider.roundToInt()),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Slider(
                                    value = pitchSlider,
                                    onValueChange = { pitchSlider = it },
                                    valueRange = MIN_PITCH_DEG..MAX_PITCH_DEG,
                                    colors = SliderDefaults.colors(
                                        thumbColor = RouteCoreAccent,
                                        activeTrackColor = RouteCoreAccent,
                                        inactiveTrackColor = colors.divider
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapThemePickerSheet(
    selectedStyle: MapVisualStyle,
    onSelectStyle: (MapVisualStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        contentColor = colors.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Layers,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.map_layers_picker_title),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 22.sp,
                            letterSpacing = 1.2.sp,
                            color = colors.primaryText
                        )
                    )
                    Text(
                        text = stringResource(R.string.map_layers_picker_subtitle),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText
                        )
                    )
                }
            }

            MapVisualStyle.entries.forEach { style ->
                val isSelected = style == selectedStyle
                Surface(
                    onClick = {
                        onSelectStyle(style)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) RouteCoreAccent.copy(alpha = 0.14f) else colors.secondaryBackground,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) RouteCoreAccent else colors.divider
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_sheet_theme_${style.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = style.swatchColor,
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, colors.divider),
                            modifier = Modifier.size(28.dp)
                        ) {}

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(style.fullLabelRes),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = stringResource(style.descriptionRes),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.secondaryText,
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = RouteCoreAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

