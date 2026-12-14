package com.luckydev.stopwatch.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.map.MapDownloadStatus
import com.luckydev.stopwatch.map.OfflineMapUiState
import com.luckydev.stopwatch.ui.theme.AthletimerAmberGold
import com.luckydev.stopwatch.ui.theme.AthletimerTrackAccent
import com.luckydev.stopwatch.ui.theme.BebasNeueFontFamily
import com.luckydev.stopwatch.ui.theme.EmeraldSuccess
import com.luckydev.stopwatch.ui.theme.LocalAthletimerColors
import com.luckydev.stopwatch.ui.theme.MapHudChipHighlight
import com.luckydev.stopwatch.ui.theme.MapHudChipOnHighlight
import com.luckydev.stopwatch.ui.theme.MapHudGlassBorderSoft
import com.luckydev.stopwatch.ui.theme.MapHudGlassDarkStrong
import com.luckydev.stopwatch.ui.theme.SkyHydration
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
