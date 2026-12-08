package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.GpsRunTelemetry
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.domain.model.StopwatchStatus
import com.example.location.BackgroundReadinessState
import com.example.map.OfflineMapUiState
import com.example.map.TileLookupResult
import com.example.ui.StopwatchUiState
import com.example.ui.VolumeBannerType
import com.example.ui.components.BackgroundStatusPill
import com.example.ui.components.FullScreenSatelliteMapDialog
import com.example.ui.components.Satellite3DMapView
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors
import com.example.util.TimeFormatter
import kotlin.math.roundToInt

@Composable
fun LongRunFullScreen(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    longestRunSession: StopwatchSession?,
    backgroundReadiness: BackgroundReadinessState = BackgroundReadinessState(),
    offlineMapState: OfflineMapUiState = OfflineMapUiState(),
    tileLookup: (Int, Int, Int) -> TileLookupResult? = { _, _, _ -> null },
    onDownload10KmMap: () -> Unit = {},
    onCancelMapDownload: () -> Unit = {},
    onClearMapCache: () -> Unit = {},
    onOpenBackgroundPermissions: () -> Unit = {},
    onExitLongRun: (String) -> Unit,
    onOpenWarmUp: () -> Unit,
    onOpenCoolDown: () -> Unit,
    onOpenHistory: () -> Unit,
    onLocationPermissionResult: () -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onNewRun: () -> Unit,
    onConfirmStop: () -> Unit,
    onDismissStopConfirmation: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onSaveInterrupted: () -> Unit,
    onResumeInterrupted: () -> Unit,
    onDiscardInterrupted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val distanceLockedMsg = stringResource(R.string.distance_locked_message)
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    var showFullScreenMap by remember { mutableStateOf(false) }

    val liveTransition = rememberInfiniteTransition(label = "long_run_live")
    val livePulse by liveTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "long_run_pulse"
    )
    val dotScale = if (isRunning && settings.animationsEnabled) 0.9f + livePulse * 0.35f else 1f

    BackHandler {
        onExitLongRun(distanceLockedMsg)
    }

    val permissionsToRequest = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onLocationPermissionResult()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.background,
                        colors.secondaryBackground.copy(alpha = 0.72f),
                        colors.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("long_run_fullscreen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactScreen = maxHeight < 680.dp || maxWidth < 360.dp
        val isWideScreen = maxWidth >= 600.dp
        val heroMetersSp = when {
            isCompactScreen -> 38.sp
            isWideScreen -> 52.sp
            else -> 46.sp
        }
        val heroCmSp = if (isCompactScreen) 15.sp else 18.sp
        val durationSp = when {
            isCompactScreen -> 27.sp
            isWideScreen -> 36.sp
            else -> 32.sp
        }
        val statTileValueSp = when {
            isCompactScreen -> 16.sp
            isWideScreen -> 21.sp
            else -> 19.sp
        }
        val btnHeight = if (isCompactScreen) 48.dp else 54.dp

        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(horizontal = if (isCompactScreen) 11.dp else 14.dp, vertical = if (isCompactScreen) 6.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 6.dp else 8.dp)
        ) {
            // 1. Compact Top Bar: Back to Sprints + Title + Warm-Up + GPS Lock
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
                    Surface(
                        color = colors.cardBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onExitLongRun(distanceLockedMsg) }
                            .testTag("long_run_back_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.long_run_exit_sprints),
                                tint = colors.primaryText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.long_run_exit_sprints),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.distance_long_run_title),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 20.sp,
                                letterSpacing = 1.2.sp,
                                color = colors.primaryText
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = stringResource(R.string.long_run_real_tracking_note),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryAccent,
                                fontSize = 9.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {

                    Surface(
                        color = colors.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenWarmUp)
                            .testTag("long_run_warmup_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SelfImprovement,
                                contentDescription = stringResource(R.string.long_run_warmup_pill),
                                tint = colors.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "WarmUp",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (colors.isDark) colors.accent else colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
                            )
                        }
                    }

                    FullScreenGpsChip(
                        gpsTelemetry = gpsTelemetry,
                        onRequestPermission = { permissionLauncher.launch(permissionsToRequest) }
                    )
                }
            }

            // 2. Hero Distance + Live Duration Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.cardBackground,
                border = BorderStroke(
                    width = if (isRunning) 1.6.dp else 1.dp,
                    color = if (isRunning) {
                        colors.accent.copy(alpha = if (settings.animationsEnabled) 0.55f + livePulse * 0.45f else 0.9f)
                    } else {
                        colors.divider
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    colors.maroonSurface.copy(alpha = if (colors.isDark) 0.46f else 0.10f),
                                    Color.Transparent,
                                    colors.accent.copy(alpha = if (isRunning) 0.08f else 0.03f)
                                )
                            )
                        )
                        .padding(horizontal = 15.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.gps_distance_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.testTag("long_run_distance_readout")
                        ) {
                            Text(
                                text = TimeFormatter.formatMetersIntegerPart(gpsTelemetry.exactDistanceCm),
                                style = TextStyle(
                                    fontFamily = BebasNeueFontFamily,
                                    fontSize = heroMetersSp,
                                    lineHeight = heroMetersSp,
                                    letterSpacing = 1.2.sp,
                                    fontFeatureSettings = "tnum",
                                    color = colors.primaryText
                                ),
                                maxLines = 1
                            )
                            Column(modifier = Modifier.padding(bottom = 3.dp)) {
                                Text(
                                    text = TimeFormatter.formatRemainderCm(gpsTelemetry.exactDistanceCm),
                                    style = TextStyle(
                                        fontFamily = BebasNeueFontFamily,
                                        fontSize = heroCmSp,
                                        lineHeight = heroCmSp,
                                        fontFeatureSettings = "tnum",
                                        color = colors.accent
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = TimeFormatter.formatKilometers(gpsTelemetry.exactMeters),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryText,
                                        fontSize = 10.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = TimeFormatter.formatStopwatch(uiState.elapsedMs, settings.showCentiseconds),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = durationSp,
                                lineHeight = durationSp,
                                letterSpacing = 1.sp,
                                fontFeatureSettings = "tnum",
                                color = if (isRunning && colors.isDark) colors.accent else colors.primaryText
                            ),
                            maxLines = 1,
                            modifier = Modifier.testTag("long_run_duration_readout")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val statusLabel = when (uiState.status) {
                                StopwatchStatus.READY -> stringResource(R.string.status_ready)
                                StopwatchStatus.RUNNING -> stringResource(R.string.status_running)
                                StopwatchStatus.PAUSED -> stringResource(R.string.status_paused)
                                StopwatchStatus.COMPLETED -> stringResource(R.string.status_completed)
                            }
                            Surface(
                                color = colors.accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .scale(dotScale)
                                            .clip(CircleShape)
                                            .background(
                                                if (isRunning) {
                                                    colors.accent.copy(alpha = if (settings.animationsEnabled) livePulse else 1f)
                                                } else {
                                                    colors.secondaryAccent
                                                }
                                            )
                                    )
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.primaryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }

                            if (isCompleted && uiState.lastCompletedIsPersonalBest) {
                                Surface(
                                    color = colors.accent,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = primaryContentColor,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "PB",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = primaryContentColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Optional compact banner (Auto-pause / Hydration cue / Volume feedback)
            val showHydrationCue = isRunning && (uiState.elapsedMs >= 1_200_000L || gpsTelemetry.exactMeters >= 3000)
            AnimatedVisibility(visible = uiState.volumeBanner != null || showHydrationCue) {
                val msg = when (uiState.volumeBanner?.type) {
                    VolumeBannerType.STARTED -> stringResource(R.string.volume_started_notice)
                    VolumeBannerType.PAUSED -> stringResource(R.string.volume_paused_notice)
                    VolumeBannerType.RESUMED -> stringResource(R.string.volume_resumed_notice)
                    VolumeBannerType.STOPPED -> stringResource(R.string.volume_stopped_notice)
                    VolumeBannerType.AUTO_PAUSED -> stringResource(R.string.auto_paused_notice)
                    VolumeBannerType.TARGET_REACHED -> stringResource(R.string.target_reached_notice)
                    null -> stringResource(R.string.long_run_hydration_cue)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (uiState.volumeBanner == null && showHydrationCue) {
                            Icon(
                                imageVector = Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (colors.isDark) colors.accent else colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // 3. 3x2 Live Metrics Grid (6 compact icon-enhanced cells)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FullScreenStatTile(
                    icon = Icons.Filled.Speed,
                    label = stringResource(R.string.gps_pace_label),
                    value = "${TimeFormatter.formatPace(gpsTelemetry.currentPaceSecPerKm)} /km",
                    highlight = gpsTelemetry.currentPaceSecPerKm > 0,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                FullScreenStatTile(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.gps_avg_pace_label),
                    value = "${TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm)} /km",
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                FullScreenStatTile(
                    icon = Icons.Filled.Bolt,
                    label = stringResource(R.string.gps_speed_label),
                    value = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f),
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FullScreenStatTile(
                    icon = Icons.Filled.DirectionsRun,
                    label = if (gpsTelemetry.stepsCount > 0) "CADENCE · ${gpsTelemetry.stepsCount} ST" else stringResource(R.string.gps_cadence_label),
                    value = TimeFormatter.formatCadence(gpsTelemetry.cadenceSpm),
                    highlight = gpsTelemetry.cadenceSpm > 0,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                FullScreenStatTile(
                    icon = Icons.Filled.Terrain,
                    label = stringResource(R.string.gps_elevation_label),
                    value = "+${gpsTelemetry.elevationGainMeters} m",
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                FullScreenStatTile(
                    icon = Icons.Filled.LocalFireDepartment,
                    label = stringResource(R.string.gps_calories_label),
                    value = "${gpsTelemetry.caloriesKcal} kcal",
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
            }

            // 4. Live Route Trace Card (weights remaining vertical space so ZERO scroll needed)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.divider)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Route,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.gps_route_title),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    letterSpacing = 1.1.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        val rightText = if (gpsTelemetry.routePoints.isNotEmpty()) {
                            "${gpsTelemetry.routePoints.size} pts · Top ${TimeFormatter.formatSpeedKmh(gpsTelemetry.topSpeedKmh)}"
                        } else if (longestRunSession != null && longestRunSession.effectiveDistanceCm > 0L) {
                            "Best ${TimeFormatter.formatCentimeterDistance(longestRunSession.effectiveDistanceCm)}"
                        } else {
                            "LIVE TERRAIN"
                        }
                        Text(
                            text = rightText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontSize = 10.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, colors.divider, RoundedCornerShape(12.dp))
                    ) {
                        Satellite3DMapView(
                            points = gpsTelemetry.routePoints,
                            currentLat = gpsTelemetry.currentLatitude,
                            currentLon = gpsTelemetry.currentLongitude,
                            currentBearingDeg = gpsTelemetry.currentBearingDeg,
                            isActive = isRunning,
                            animationsEnabled = settings.animationsEnabled,
                            mapState = offlineMapState,
                            tileLookup = tileLookup,
                            onDownload10Km = onDownload10KmMap,
                            onCancelDownload = onCancelMapDownload,
                            interactiveGestures = true,
                            onExpandClick = { showFullScreenMap = true },
                            compactHud = true,
                            modifier = Modifier.fillMaxSize()
                        )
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
                                    color = colors.secondaryBackground,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, colors.divider)
                                ) {
                                    Text(
                                        text = "${split.distanceMeters}m · ${TimeFormatter.formatPace(split.paceSecPerKm)}/km",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.primaryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Bottom Controls (Always visible, anchored cleanly)
            when (uiState.status) {
                StopwatchStatus.READY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!gpsTelemetry.hasPermission) {
                                    permissionLauncher.launch(permissionsToRequest)
                                }
                                onStartOrResume()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = primaryContentColor
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(btnHeight)
                                .testTag("long_run_start_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_start),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }

                StopwatchStatus.RUNNING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPause,
                            border = BorderStroke(1.5.dp, colors.secondaryAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(btnHeight)
                                .testTag("long_run_pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = null,
                                tint = colors.primaryText
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_pause),
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onStop,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.danger,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(btnHeight)
                                .testTag("long_run_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_stop),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                StopwatchStatus.PAUSED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onStartOrResume,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = primaryContentColor
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(btnHeight)
                                .testTag("long_run_resume_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_resume),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onStop,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.danger,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(btnHeight)
                                .testTag("long_run_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_stop),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onNewRun,
                            border = BorderStroke(1.dp, colors.divider),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(btnHeight)
                                .testTag("long_run_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.action_new_run),
                                tint = colors.primaryText
                            )
                        }
                    }
                }

                StopwatchStatus.COMPLETED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onNewRun,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = primaryContentColor
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1.05f)
                                .height(btnHeight)
                                .testTag("long_run_new_run_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_new_run),
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompactScreen) 11.5.sp else 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenCoolDown,
                            border = BorderStroke(1.2.dp, colors.secondaryAccent.copy(alpha = 0.75f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1.18f)
                                .height(btnHeight)
                                .testTag("long_run_cooldown_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Spa,
                                contentDescription = null,
                                tint = colors.secondaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.long_run_cooldown_pill),
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompactScreen) 11.5.sp else 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenHistory,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(0.82f)
                                .height(btnHeight)
                                .testTag("long_run_history_button")
                        ) {
                            Text(
                                text = stringResource(R.string.long_run_view_history),
                                color = colors.accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompactScreen) 11.5.sp else 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFullScreenMap) {
        FullScreenSatelliteMapDialog(
            points = gpsTelemetry.routePoints,
            currentLat = gpsTelemetry.currentLatitude,
            currentLon = gpsTelemetry.currentLongitude,
            currentBearingDeg = gpsTelemetry.currentBearingDeg,
            exactDistanceCm = gpsTelemetry.exactDistanceCm,
            avgPaceSecPerKm = gpsTelemetry.avgPaceSecPerKm,
            isActive = isRunning,
            animationsEnabled = settings.animationsEnabled,
            mapState = offlineMapState,
            tileLookup = tileLookup,
            onDownload10Km = onDownload10KmMap,
            onCancelDownload = onCancelMapDownload,
            onClearCache = onClearMapCache,
            onDismiss = { showFullScreenMap = false }
        )
    }

    // Dialogs (Stop Confirmation, Discard Confirmation, Interrupted Session)
    if (uiState.pendingStopConfirmation) {
        val formattedTime = TimeFormatter.formatStopwatch(uiState.elapsedMs, settings.showCentiseconds)
        AlertDialog(
            onDismissRequest = onDismissStopConfirmation,
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = { Text(stringResource(R.string.dialog_stop_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(
                        R.string.dialog_stop_message,
                        SprintDistance.LONG_RUN.code,
                        formattedTime
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    )
                ) {
                    Text(stringResource(R.string.action_save_record), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissStopConfirmation) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        )
    }

    if (uiState.pendingDiscardConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissDiscard,
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = { Text(stringResource(R.string.dialog_discard_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(R.string.dialog_discard_message),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmDiscard,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.action_discard), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDiscard) {
                    Text(stringResource(R.string.action_keep_running), color = colors.accent)
                }
            }
        )
    }

    uiState.interruptedSession?.let { interrupted ->
        val formattedTime = TimeFormatter.formatStopwatch(interrupted.elapsedMs, settings.showCentiseconds)
        AlertDialog(
            onDismissRequest = {},
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = { Text(stringResource(R.string.dialog_recovered_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = stringResource(
                        R.string.dialog_recovered_message,
                        interrupted.distance.code,
                        formattedTime
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDiscardInterrupted) {
                        Text(stringResource(R.string.action_discard), color = colors.danger)
                    }
                    OutlinedButton(onClick = onResumeInterrupted) {
                        Text(stringResource(R.string.action_resume), color = colors.primaryText)
                    }
                    Button(
                        onClick = onSaveInterrupted,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = primaryContentColor
                        )
                    ) {
                        Text(stringResource(R.string.action_save_record), fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }
}

@Composable
private fun FullScreenGpsChip(
    gpsTelemetry: GpsRunTelemetry,
    onRequestPermission: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val accuracy = gpsTelemetry.accuracyMeters?.roundToInt()

    val (text, tint) = when {
        !gpsTelemetry.hasPermission -> "Enable GPS" to colors.danger
        gpsTelemetry.hasFix && accuracy != null -> "±${accuracy}m" to colors.accent
        else -> "GPS…" to colors.secondaryAccent
    }

    Surface(
        color = colors.secondaryBackground,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(enabled = !gpsTelemetry.hasPermission, onClick = onRequestPermission)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.GpsFixed,
                contentDescription = text,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = tint,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            )
        }
    }
}

@Composable
private fun FullScreenStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    highlight: Boolean,
    valueFontSize: TextUnit = 19.sp,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(13.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlight) colors.accent.copy(alpha = 0.55f) else colors.divider
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (highlight) colors.accent.copy(alpha = 0.08f) else colors.maroonSurface.copy(alpha = if (colors.isDark) 0.16f else 0.03f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlight) colors.accent else colors.secondaryAccent,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.45.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = valueFontSize,
                    letterSpacing = 0.6.sp,
                    fontFeatureSettings = "tnum",
                    color = if (highlight && colors.isDark) colors.accent else colors.primaryText
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
