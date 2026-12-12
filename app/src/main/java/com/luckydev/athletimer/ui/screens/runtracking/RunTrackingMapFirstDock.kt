package com.luckydev.athletimer.ui.screens.runtracking

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.map.MapHeatmapOption
import com.luckydev.athletimer.map.MapTerrainOption
import com.luckydev.athletimer.map.MapTypeOption
import com.luckydev.athletimer.ui.components.MapVisualStyle
import com.luckydev.athletimer.ui.components.RealisticRunnerCanvas
import com.luckydev.athletimer.ui.components.swatchColor
import com.luckydev.athletimer.ui.theme.AthletimerAmberGold
import com.luckydev.athletimer.ui.theme.AthletimerTrackAccent
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.EmeraldSuccess
import com.luckydev.athletimer.ui.theme.MapHudBorder
import com.luckydev.athletimer.ui.theme.MapHudGlassDarkStrong
import com.luckydev.athletimer.ui.theme.MapOptionActiveOrange
import com.luckydev.athletimer.ui.theme.RunHudButtonBorder
import com.luckydev.athletimer.ui.theme.RunHudButtonDark
import com.luckydev.athletimer.ui.theme.RunHudGpsOffBg
import com.luckydev.athletimer.ui.theme.RunHudGpsOffText
import com.luckydev.athletimer.ui.theme.RunHudGpsReadyBg
import com.luckydev.athletimer.ui.theme.RunHudGpsReadyText
import com.luckydev.athletimer.ui.theme.RunHudGpsSearchingBg
import com.luckydev.athletimer.ui.theme.RunHudGpsSearchingText
import com.luckydev.athletimer.ui.theme.RunHudPanelDark
import com.luckydev.athletimer.ui.theme.RunHudSheetDark
import com.luckydev.athletimer.ui.theme.RunHudSubText
import com.luckydev.athletimer.ui.theme.RunHudWarmTintBg
import com.luckydev.athletimer.util.TimeFormatter
import kotlin.math.roundToInt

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
            border = BorderStroke(1.dp, MapHudBorder),
            modifier = Modifier
                .size(48.dp)
                .testTag("${tagPrefix}_home_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.run_hud_back_desc),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Surface(
            onClick = onPillClick,
            enabled = !isLocked,
            shape = RoundedCornerShape(50),
            color = MapHudGlassDarkStrong,
            border = BorderStroke(
                width = 1.dp,
                color = if (isRunning) AthletimerTrackAccent.copy(alpha = 0.8f) else AthletimerTrackAccent.copy(alpha = 0.45f)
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
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(AthletimerTrackAccent, AthletimerAmberGold)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hasEditTarget) Icons.Filled.Tune else Icons.Filled.DirectionsRun,
                        contentDescription = null,
                        tint = Color.White,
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
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 16.sp,
                            letterSpacing = 1.sp,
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
            border = BorderStroke(1.dp, MapHudBorder),
            modifier = Modifier
                .size(48.dp)
                .testTag("${tagPrefix}_settings_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.run_hud_settings_desc),
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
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
                    width = 1.2.dp,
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
                border = BorderStroke(1.dp, Color.White),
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
                border = BorderStroke(1.dp, if (is3DMode) Color.White.copy(alpha = 0.7f) else MapHudBorder),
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
            border = BorderStroke(1.dp, MapHudBorder),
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

@Composable
internal fun RunTrackingDockedTelemetryPanel(
    tagPrefix: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    targetMeters: Int?,
    progressFraction: Float,
    remainingCm: Long,
    isRunning: Boolean,
    isCompleted: Boolean,
    isLocked: Boolean,
    livePulse: Float,
    dotScale: Float,
    metricsExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onEditTargetClick: (() -> Unit)?
) {
    val accuracy = gpsTelemetry.accuracyMeters?.roundToInt()
    val (gpsBg, gpsFg, gpsLabel) = when {
        !gpsTelemetry.hasPermission -> Triple(
            RunHudGpsOffBg,
            RunHudGpsOffText,
            stringResource(R.string.run_hud_gps_disabled)
        )
        gpsTelemetry.hasFix && accuracy != null -> Triple(
            RunHudGpsReadyBg,
            RunHudGpsReadyText,
            "${stringResource(R.string.run_hud_gps_acquired)} · ±${accuracy}m"
        )
        gpsTelemetry.hasFix -> Triple(
            RunHudGpsReadyBg,
            RunHudGpsReadyText,
            stringResource(R.string.run_hud_gps_acquired)
        )
        else -> Triple(
            RunHudGpsSearchingBg,
            RunHudGpsSearchingText,
            stringResource(R.string.run_hud_gps_acquiring)
        )
    }

    val isAutoPaused = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity
    val statusLabel = when {
        isAutoPaused -> stringResource(R.string.status_auto_paused)
        uiState.status == StopwatchStatus.READY -> stringResource(R.string.status_ready)
        uiState.status == StopwatchStatus.RUNNING -> stringResource(R.string.status_running)
        uiState.status == StopwatchStatus.PAUSED -> stringResource(R.string.status_paused)
        else -> stringResource(R.string.status_completed)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = RunHudPanelDark,
        border = BorderStroke(
            width = if (isRunning) 1.2.dp else 1.dp,
            color = if (isRunning) AthletimerTrackAccent.copy(alpha = 0.55f) else RunHudButtonBorder
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Colored GPS Readiness Strip + Expand Metrics Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(gpsBg)
                    .clickable(enabled = !gpsTelemetry.hasPermission, onClick = onRequestLocationPermission)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GpsFixed,
                        contentDescription = gpsLabel,
                        tint = gpsFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = gpsLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = gpsFg,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .scale(dotScale)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isRunning -> AthletimerTrackAccent.copy(alpha = livePulse)
                                            isAutoPaused -> AthletimerAmberGold
                                            else -> EmeraldSuccess
                                        }
                                    )
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
                            )
                        }
                    }

                    if (isCompleted && uiState.lastCompletedIsPersonalBest) {
                        Surface(
                            color = AthletimerTrackAccent,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = stringResource(R.string.badge_pb_short),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onToggleExpanded)
                            .testTag("${tagPrefix}_expand_metrics_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (metricsExpanded) Icons.Filled.UnfoldLess else Icons.Filled.UnfoldMore,
                            contentDescription = stringResource(
                                if (metricsExpanded) R.string.run_hud_collapse_metrics_desc
                                else R.string.run_hud_expand_metrics_desc
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (targetMeters != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = AthletimerTrackAccent,
                        trackColor = RunHudButtonBorder
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.targetReached) {
                                stringResource(R.string.target_reached_badge)
                            } else {
                                stringResource(
                                    R.string.distance_remaining_format,
                                    TimeFormatter.formatCentimeterDistance(remainingCm)
                                )
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (uiState.targetReached) EmeraldSuccess else RunHudSubText,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp
                            )
                        )
                        Text(
                            text = stringResource(R.string.percent_format, (progressFraction * 100f).roundToInt()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = AthletimerTrackAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                        )
                    }
                }
            }

            // 3-Column Primary Readout Row (Time | Avg Pace | Distance)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimaryHudColumn(
                    value = TimeFormatter.formatStopwatch(uiState.elapsedMs, settings.showCentiseconds),
                    label = stringResource(R.string.run_hud_time_col),
                    highlight = isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_duration_readout")
                )
                VerticalDivider(
                    modifier = Modifier.height(34.dp),
                    thickness = 1.dp,
                    color = RunHudButtonBorder
                )
                PrimaryHudColumn(
                    value = TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm),
                    label = stringResource(R.string.run_hud_avg_pace_col),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(
                    modifier = Modifier.height(34.dp),
                    thickness = 1.dp,
                    color = RunHudButtonBorder
                )
                val distDisplay = if (gpsTelemetry.exactMeters >= 1000) {
                    String.format(java.util.Locale.US, "%.2f", gpsTelemetry.exactDistanceCm / 100_000.0)
                } else {
                    "${gpsTelemetry.exactMeters}"
                }
                val distLabel = if (gpsTelemetry.exactMeters >= 1000) {
                    stringResource(R.string.run_hud_distance_km_col)
                } else if (targetMeters != null) {
                    "${stringResource(R.string.run_hud_distance_m_col)} / $targetMeters"
                } else {
                    stringResource(R.string.run_hud_distance_m_col)
                }
                PrimaryHudColumn(
                    value = distDisplay,
                    label = distLabel,
                    highlight = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_distance_readout")
                )
            }

            AnimatedVisibility(
                visible = metricsExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (targetMeters != null && onEditTargetClick != null) {
                        UnifiedPaceHapticCoachCard(
                            targetTimeSeconds = uiState.customTargetTimeSeconds,
                            targetPaceSecPerKm = uiState.targetPaceSecPerKm,
                            paceStatus = uiState.targetPaceStatus,
                            paceDeltaSecPerKm = uiState.paceDeltaSecPerKm,
                            currentPaceSecPerKm = gpsTelemetry.currentPaceSecPerKm.takeIf { it > 0 }
                                ?: gpsTelemetry.avgPaceSecPerKm,
                            isLocked = isLocked,
                            isCompactScreen = true,
                            onEditGoal = onEditTargetClick
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RunHudButtonDark)
                                .testTag("${tagPrefix}_live_runner_avatar"),
                            contentAlignment = Alignment.Center
                        ) {
                            RealisticRunnerCanvas(
                                isRunning = isRunning,
                                isAutoPaused = isAutoPaused,
                                speedMps = gpsTelemetry.currentSpeedMps,
                                cadenceSpm = gpsTelemetry.cadenceSpm,
                                animationsEnabled = settings.animationsEnabled,
                                accentColor = AthletimerTrackAccent,
                                secondaryColor = AthletimerAmberGold,
                                guideColor = RunHudButtonBorder,
                                modifier = Modifier.padding(2.dp)
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            UnifiedCleanMetricsStrip(
                                gpsTelemetry = gpsTelemetry,
                                isCompactScreen = true,
                                statTileValueSp = 17.sp
                            )
                        }
                    }

                    if (gpsTelemetry.splits.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            gpsTelemetry.splits.forEach { split ->
                                Surface(
                                    color = RunHudButtonDark,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, RunHudButtonBorder)
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.split_chip_format,
                                            split.distanceMeters,
                                            TimeFormatter.formatPace(split.paceSecPerKm)
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryHudColumn(
    value: String,
    label: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontFamily = BebasNeueFontFamily,
                fontSize = 27.sp,
                lineHeight = 29.sp,
                letterSpacing = 0.6.sp,
                fontFeatureSettings = "tnum",
                color = if (highlight) AthletimerTrackAccent else Color.White
            )
        )
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(
                color = RunHudSubText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

@Composable
internal fun RunTrackingSheetControls(
    tagPrefix: String,
    status: StopwatchStatus,
    metricsExpanded: Boolean,
    onToggleMetrics: () -> Unit,
    onOpenWarmUp: () -> Unit,
    onEditTargetClick: (() -> Unit)?,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onNewRun: () -> Unit,
    onShareClick: () -> Unit,
    onOpenCoolDown: () -> Unit,
    onOpenHistory: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = RunHudSheetDark,
        border = BorderStroke(1.dp, RunHudButtonBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(RunHudButtonBorder)
                    .clickable(onClick = onToggleMetrics)
            )

            when (status) {
                StopwatchStatus.READY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SheetActionCircle(
                            icon = Icons.Filled.SelfImprovement,
                            label = stringResource(R.string.run_hud_warmup_label),
                            containerColor = RunHudWarmTintBg,
                            iconTint = AthletimerAmberGold,
                            size = 54.dp,
                            testTag = "${tagPrefix}_warmup_button",
                            onClick = onOpenWarmUp
                        )
                        SheetPrimaryActionCircle(
                            icon = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.action_start),
                            containerColor = AthletimerTrackAccent,
                            testTag = "${tagPrefix}_start_button",
                            onClick = onStartOrResume
                        )
                        if (onEditTargetClick != null) {
                            SheetActionCircle(
                                icon = Icons.Filled.Tune,
                                label = stringResource(R.string.run_hud_target_label),
                                containerColor = RunHudButtonDark,
                                iconTint = Color.White,
                                size = 54.dp,
                                testTag = "${tagPrefix}_edit_button",
                                onClick = onEditTargetClick
                            )
                        } else {
                            SheetActionCircle(
                                icon = Icons.Filled.History,
                                label = stringResource(R.string.run_hud_history_label),
                                containerColor = RunHudButtonDark,
                                iconTint = Color.White,
                                size = 54.dp,
                                testTag = "${tagPrefix}_history_button",
                                onClick = onOpenHistory
                            )
                        }
                    }
                }

                StopwatchStatus.RUNNING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SheetActionCircle(
                            icon = Icons.Filled.Pause,
                            label = stringResource(R.string.action_pause),
                            containerColor = RunHudButtonDark,
                            iconTint = Color.White,
                            size = 56.dp,
                            testTag = "${tagPrefix}_pause_button",
                            onClick = onPause
                        )
                        SheetPrimaryActionCircle(
                            icon = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.action_stop),
                            containerColor = AthletimerTrackAccent,
                            testTag = "${tagPrefix}_stop_button",
                            onClick = onStop
                        )
                        SheetActionCircle(
                            icon = if (metricsExpanded) Icons.Filled.UnfoldLess else Icons.Filled.UnfoldMore,
                            label = stringResource(R.string.pro_tab_splits),
                            containerColor = RunHudButtonDark,
                            iconTint = Color.White,
                            size = 56.dp,
                            testTag = "${tagPrefix}_metrics_toggle_button",
                            onClick = onToggleMetrics
                        )
                    }
                }

                StopwatchStatus.PAUSED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SheetActionCircle(
                            icon = Icons.Filled.Refresh,
                            label = stringResource(R.string.action_new_run),
                            containerColor = RunHudButtonDark,
                            iconTint = Color.White,
                            size = 54.dp,
                            testTag = "${tagPrefix}_reset_button",
                            onClick = onNewRun
                        )
                        SheetPrimaryActionCircle(
                            icon = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.action_resume),
                            containerColor = AthletimerTrackAccent,
                            testTag = "${tagPrefix}_resume_button",
                            onClick = onStartOrResume
                        )
                        SheetActionCircle(
                            icon = Icons.Filled.Stop,
                            label = stringResource(R.string.action_stop),
                            containerColor = RunHudGpsOffBg,
                            iconTint = RunHudGpsOffText,
                            size = 54.dp,
                            testTag = "${tagPrefix}_stop_button",
                            onClick = onStop
                        )
                    }
                }

                StopwatchStatus.COMPLETED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SheetActionCircle(
                            icon = Icons.Filled.Spa,
                            label = stringResource(R.string.run_hud_cooldown_label),
                            containerColor = RunHudButtonDark,
                            iconTint = AthletimerAmberGold,
                            size = 50.dp,
                            testTag = "${tagPrefix}_cooldown_button",
                            onClick = onOpenCoolDown
                        )
                        SheetActionCircle(
                            icon = Icons.Filled.Share,
                            label = stringResource(R.string.action_share_card),
                            containerColor = AthletimerTrackAccent,
                            iconTint = Color.White,
                            size = 58.dp,
                            testTag = "${tagPrefix}_share_button",
                            onClick = onShareClick
                        )
                        SheetActionCircle(
                            icon = Icons.Filled.Refresh,
                            label = stringResource(R.string.action_new_run),
                            containerColor = RunHudButtonDark,
                            iconTint = Color.White,
                            size = 50.dp,
                            testTag = "${tagPrefix}_new_run_button",
                            onClick = onNewRun
                        )
                        SheetActionCircle(
                            icon = Icons.Filled.History,
                            label = stringResource(R.string.run_hud_history_label),
                            containerColor = RunHudButtonDark,
                            iconTint = Color.White,
                            size = 50.dp,
                            testTag = "${tagPrefix}_history_button",
                            onClick = onOpenHistory
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetPrimaryActionCircle(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        shadowElevation = 8.dp,
        modifier = Modifier
            .size(68.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun SheetActionCircle(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    iconTint: Color,
    size: androidx.compose.ui.unit.Dp,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(1.dp, RunHudButtonBorder),
            modifier = Modifier
                .size(size)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        )
    }
}
