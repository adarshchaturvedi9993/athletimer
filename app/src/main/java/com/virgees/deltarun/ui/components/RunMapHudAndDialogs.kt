package com.virgees.deltarun.ui.components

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
import com.virgees.deltarun.R
import com.virgees.deltarun.map.MapDownloadStatus
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.ui.theme.DeltaRunAmberGold
import com.virgees.deltarun.ui.theme.DeltaRunTrackAccent
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.EmeraldSuccess
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.MapHudChipHighlight
import com.virgees.deltarun.ui.theme.MapHudChipOnHighlight
import com.virgees.deltarun.ui.theme.MapHudGlassBorderSoft
import com.virgees.deltarun.ui.theme.MapHudGlassDarkStrong
import com.virgees.deltarun.ui.theme.SkyHydration
import kotlin.math.roundToInt

internal val RouteCoreAccent = DeltaRunTrackAccent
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
        else -> DeltaRunAmberGold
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
    val colors = LocalDeltaRunColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground,
        contentColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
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
                ReferenceIconBadge(size = 40.dp) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = null,
                        tint = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.map_layers_picker_title).uppercase(),
                        style = TextStyle(
                            fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            letterSpacing = 0.8.sp,
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                        )
                    )
                    Text(
                        text = stringResource(R.string.map_layers_picker_subtitle),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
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
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        isSelected && colors.isDark -> ReferencePrimaryBtnTopDark.copy(alpha = 0.35f)
                        isSelected -> RouteCoreAccent.copy(alpha = 0.14f)
                        colors.isDark -> ReferenceInsetFillDark
                        else -> colors.secondaryBackground
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = when {
                            isSelected -> ReferencePrimaryBtnBorderDark
                            colors.isDark -> ReferenceInsetBorderDark
                            else -> colors.divider
                        }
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
                            border = BorderStroke(1.5.dp, if (colors.isDark) ReferenceModalBorderDark else colors.divider),
                            modifier = Modifier.size(28.dp)
                        ) {}

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(style.fullLabelRes),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = stringResource(style.descriptionRes),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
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
                                tint = if (colors.isDark) ReferenceEmeraldBright else colors.success,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
