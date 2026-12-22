package com.virgees.deltarun.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.virgees.deltarun.R
import com.virgees.deltarun.config.LocalFeatureFlagsProvider
import com.virgees.deltarun.domain.model.RoutePoint
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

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
    onToggleTheme: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val featureFlags = LocalFeatureFlagsProvider.current
    var pitchSlider by remember {
        mutableFloatStateOf(if (featureFlags.enable3DMapView) DEFAULT_DRONE_PITCH else MIN_PITCH_DEG)
    }
    var is3DMode by remember { mutableStateOf(featureFlags.enable3DMapView) }
    var selectedStyle by remember(initialVisualStyle) { mutableStateOf(initialVisualStyle) }
    var showLayersPanel by remember { mutableStateOf(false) }
    var recenterTick by remember { mutableIntStateOf(0) }
    var resetNorthTick by remember { mutableIntStateOf(0) }
    var followRunner by remember { mutableStateOf(true) }
    var liveBearingDeg by remember { mutableFloatStateOf(currentBearingDeg) }

    val glassBg = if (colors.isDark) ReferenceModalFillDark.copy(alpha = 0.92f) else colors.cardBackground.copy(alpha = 0.94f)
    val cardBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val activeChipBg = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent
    val activeChipBorder = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
    val emeraldTint = if (colors.isDark) ReferenceEmeraldBright else colors.success

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            // Full-bleed edge-to-edge live map matching 21_run_map_full_screen.png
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
                showBuiltInHud = false,
                pitchOverrideDeg = if (is3DMode) pitchSlider else 0f,
                is3DModeOverride = is3DMode,
                recenterRequestTick = recenterTick,
                resetNorthRequestTick = resetNorthTick,
                onFollowRunnerChanged = { followRunner = it },
                onBearingChanged = { liveBearingDeg = it },
                visualStyleOverride = selectedStyle,
                onVisualStyleChange = { selectedStyle = it },
                modifier = Modifier.fillMaxSize()
            )

            // Top Floating Bar: Close X | Stacked GPS & NORTH UP pills | Theme + Share
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                ReferenceCircularIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.map_hud_close_desc),
                    onClick = onDismiss,
                    visualSize = 42.dp,
                    modifier = Modifier.testTag("close_fullscreen_map_button")
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Surface(
                        color = glassBg,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(emeraldTint)
                            )
                            Text(
                                text = mapState.sessionDataText.uppercase(Locale.US),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.8.sp,
                                    color = titleColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        color = glassBg,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        val headingLabel = if (kotlin.math.abs(liveBearingDeg) < 2f) {
                            stringResource(R.string.map_north_up_badge)
                        } else {
                            "${((liveBearingDeg % 360f + 360f) % 360f).roundToInt()}°"
                        }
                        Text(
                            text = headingLabel.uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.9.sp,
                                color = mutedColor
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (onToggleTheme != null) {
                        ReferenceCircularIconButton(
                            icon = Icons.Outlined.Contrast,
                            contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                            onClick = onToggleTheme,
                            visualSize = 42.dp,
                            modifier = Modifier.testTag("fullscreen_map_theme_toggle")
                        )
                    }
                    if (onShareClick != null) {
                        Surface(
                            color = activeChipBg,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, activeChipBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onShareClick)
                                .testTag("fullscreen_map_share_button")
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = stringResource(R.string.map_hud_share_desc),
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Right Floating Vertical Control Rail matching 21_run_map_full_screen.png
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (featureFlags.enable3DMapView) {
                    Surface(
                        color = glassBg,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (is3DMode) activeChipBorder else cardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable {
                                is3DMode = !is3DMode
                                pitchSlider = if (is3DMode) DEFAULT_DRONE_PITCH else MIN_PITCH_DEG
                            }
                            .testTag("fullscreen_map_3d_toggle")
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (is3DMode) "3D" else "2D",
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    letterSpacing = 0.6.sp,
                                    color = titleColor
                                )
                            )
                        }
                    }
                }

                ReferenceCircularIconButton(
                    icon = Icons.Filled.Explore,
                    contentDescription = stringResource(R.string.map_north_up_badge),
                    onClick = { resetNorthTick++ },
                    visualSize = 44.dp,
                    modifier = Modifier.testTag("fullscreen_map_compass_button")
                )

                Surface(
                    color = if (followRunner) glassBg else activeChipBg,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (followRunner) cardBorder else activeChipBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            followRunner = true
                            recenterTick++
                        }
                        .testTag("fullscreen_map_recenter_button")
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = stringResource(R.string.map_recenter_desc),
                            tint = if (followRunner) {
                                if (colors.isDark) ReferenceRoseAccent else colors.accent
                            } else {
                                Color.White
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    color = if (showLayersPanel) activeChipBg else glassBg,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (showLayersPanel) activeChipBorder else cardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { showLayersPanel = !showLayersPanel }
                        .testTag("fullscreen_map_layers_button")
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = stringResource(R.string.map_hud_look_label),
                            tint = if (showLayersPanel) Color.White else titleColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Bottom Floating Area: expandable Look/Tilt panel + 3-column Glass Telemetry HUD
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = showLayersPanel,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = glassBg,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MapVisualStyle.entries.forEach { style ->
                                    val active = style == selectedStyle
                                    Surface(
                                        color = if (active) activeChipBg else {
                                            if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, if (active) activeChipBorder else cardBorder),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable {
                                                selectedStyle = style
                                                onVisualStyleSelected?.invoke(style)
                                            }
                                            .testTag("map_theme_chip_${style.key}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(style.swatchColor)
                                            )
                                            Text(
                                                text = stringResource(style.fullLabelRes).uppercase(Locale.US),
                                                style = TextStyle(
                                                    fontFamily = RobotoCondensedFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    letterSpacing = 0.5.sp,
                                                    color = if (active) Color.White else titleColor
                                                ),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            if (featureFlags.enable3DMapView && is3DMode) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.map_hud_tilt_format, pitchSlider.roundToInt())
                                            .uppercase(Locale.US),
                                        style = TextStyle(
                                            fontFamily = RobotoCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            letterSpacing = 0.5.sp,
                                            fontFeatureSettings = "tnum",
                                            color = mutedColor
                                        )
                                    )
                                    Slider(
                                        value = pitchSlider,
                                        onValueChange = { pitchSlider = it },
                                        valueRange = MIN_PITCH_DEG..MAX_PITCH_DEG,
                                        colors = SliderDefaults.colors(
                                            thumbColor = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent,
                                            activeTrackColor = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent,
                                            inactiveTrackColor = cardBorder
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom 3-column floating HUD card matching 21_run_map_full_screen.png
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = glassBg,
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FullMapHudStatCell(
                            label = stringResource(R.string.home_distance_col),
                            value = TimeFormatter.formatCentimeterDistance(exactDistanceCm).uppercase(Locale.US),
                            valueColor = titleColor,
                            labelColor = mutedColor,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(32.dp),
                            thickness = 1.dp,
                            color = cardBorder
                        )
                        FullMapHudStatCell(
                            label = stringResource(R.string.home_avg_pace_col),
                            value = TimeFormatter.formatPace(avgPaceSecPerKm),
                            valueColor = titleColor,
                            labelColor = mutedColor,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(32.dp),
                            thickness = 1.dp,
                            color = cardBorder
                        )
                        FullMapHudStatCell(
                            label = stringResource(R.string.map_hud_points_label),
                            value = points.size.toString(),
                            valueColor = titleColor,
                            labelColor = mutedColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullMapHudStatCell(
    label: String,
    value: String,
    valueColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label.uppercase(Locale.US),
            style = TextStyle(
                fontFamily = RobotoCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = labelColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                fontFeatureSettings = "tnum",
                color = valueColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
