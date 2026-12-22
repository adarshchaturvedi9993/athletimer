package com.virgees.deltarun.ui.screens.history

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.RoutePoint
import com.virgees.deltarun.domain.model.SessionLogMetadata
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.TrailMapStylePreset
import com.virgees.deltarun.engine.RouteReplayInterpolator
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceCreamPillButton
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceModalFillDark
import com.virgees.deltarun.ui.components.ReferenceRoseAccent
import com.virgees.deltarun.ui.components.RunMapView
import com.virgees.deltarun.ui.theme.DeltaRunTrackAccent
import com.virgees.deltarun.ui.theme.DeltaRunTrackGlow
import com.virgees.deltarun.ui.theme.EmeraldSuccess
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.MapNoirWave
import com.virgees.deltarun.ui.theme.MapSlateDark
import com.virgees.deltarun.ui.theme.MapSlateLight
import com.virgees.deltarun.ui.theme.MapSlateMid
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SkyHydration
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private val REPLAY_SPEEDS = listOf(1f, 2f, 4f, 8f)
private const val BASE_REPLAY_DURATION_MS = 14_000L

@Composable
internal fun RouteReplayDialog(
    session: StopwatchSession,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    onUpdateNotes: (Long, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val styleSavedMsg = stringResource(R.string.route_replay_style_saved)

    val validPoints = remember(session.routePoints) {
        session.routePoints.filter {
            it.latitude.isFinite() && it.longitude.isFinite() &&
                it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
        }
    }
    val cumulativeDistances = remember(validPoints) {
        RouteReplayInterpolator.computeCumulativeDistances(validPoints)
    }
    val meta = remember(session.notes) { SessionLogMetadata.parse(session.notes) }
    val initialPreset = remember(meta.mapStylePreset, settings.mapVisualStyle, settings.mapType) {
        meta.mapStylePreset ?: TrailMapStylePreset.fromCurrentSettings(settings.mapVisualStyle, settings.mapType)
    }

    var selectedMapPreset by remember { mutableStateOf(initialPreset) }
    var useMapMode by remember { mutableStateOf(true) }
    var followRunner by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(validPoints.size >= 2) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, playbackSpeed, validPoints.size) {
        if (!isPlaying || validPoints.size < 2) return@LaunchedEffect
        var lastFrameNs = 0L
        while (isPlaying) {
            withFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val deltaMs = (frameNs - lastFrameNs) / 1_000_000.0
                    val step = ((deltaMs * playbackSpeed) / BASE_REPLAY_DURATION_MS).toFloat()
                    val next = progress + step
                    if (next >= 1f) {
                        progress = 1f
                        isPlaying = false
                    } else {
                        progress = next
                    }
                }
                lastFrameNs = frameNs
            }
        }
    }

    val frame = remember(validPoints, cumulativeDistances, session.elapsedTimeMs, progress) {
        RouteReplayInterpolator.sampleFrame(
            points = validPoints,
            cumulativeDistances = cumulativeDistances,
            totalDurationMs = session.elapsedTimeMs,
            rawProgress = progress
        )
    }

    val sheetBg = if (colors.isDark) ReferenceModalFillDark else colors.background
    val panelBg = if (colors.isDark) ReferenceInsetFillDark else colors.cardBackground
    val borderColor = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val accentColor = if (colors.isDark) ReferenceRoseAccent else colors.accent

    val runTitle = meta.title.takeIf { it.isNotBlank() }?.uppercase()
        ?: meta.activityType?.label?.uppercase()
        ?: session.distance.title.uppercase()

    val hasElevationData = remember(validPoints) {
        val alts = validPoints.map { it.altitudeMeters }.filter { it.isFinite() }
        alts.size >= 2 && (alts.max() - alts.min()) > 1.0
    }

    val totalDistKm = remember(session.effectiveDistanceCm, cumulativeDistances) {
        if (session.effectiveDistanceCm > 0L) {
            session.effectiveDistanceCm / 100_000.0
        } else {
            (cumulativeDistances.lastOrNull() ?: 0.0) / 1000.0
        }
    }
    val currentDistKm = ((frame?.distanceMeters ?: 0.0) / 1000.0).coerceAtMost(totalDistKm.coerceAtLeast(0.01))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(sheetBg)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("route_replay_dialog")
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = ReferenceAmberSolid,
                            shape = CircleShape
                        ) {
                            Text(
                                text = stringResource(R.string.route_replay_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    fontSize = 9.5.sp,
                                    color = ReferenceAmberInk
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        meta.activityType?.let { activity ->
                            Text(
                                text = activity.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    fontSize = 10.sp,
                                    color = accentColor
                                )
                            )
                        }
                    }
                    Text(
                        text = runTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = titleColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // MAP / TRACE toggle
                    Surface(
                        color = panelBg,
                        border = BorderStroke(0.75.dp, borderColor),
                        shape = CircleShape,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { useMapMode = !useMapMode }
                            .testTag("route_replay_mode_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = if (useMapMode) Icons.Filled.Route else Icons.Filled.Map,
                                contentDescription = null,
                                tint = titleColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (useMapMode) R.string.route_replay_trace_mode else R.string.route_replay_map_mode
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    fontSize = 10.5.sp,
                                    color = titleColor
                                )
                            )
                        }
                    }

                    ReferenceCircularIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close),
                        onClick = onDismiss,
                        visualSize = 38.dp,
                        modifier = Modifier.testTag("route_replay_close_button")
                    )
                }
            }

            // Trail Map Style Picker (persists style to this run's metadata when changed)
            if (useMapMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrailMapStylePreset.entries.forEach { preset ->
                        val selected = selectedMapPreset == preset
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    if (selectedMapPreset != preset) {
                                        selectedMapPreset = preset
                                        val updatedNotes = meta.copy(mapStylePreset = preset).encodeToNotes()
                                        onUpdateNotes(session.id, updatedNotes)
                                        Toast.makeText(context, styleSavedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .testTag("replay_map_style_${preset.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = if (selected) accentColor.copy(alpha = 0.24f) else panelBg,
                                border = BorderStroke(
                                    if (selected) 1.25.dp else 0.75.dp,
                                    if (selected) accentColor else borderColor
                                ),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = preset.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        fontSize = 10.5.sp,
                                        color = if (selected) titleColor else mutedColor
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Main Replay Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(panelBg)
                    .border(1.dp, borderColor, RoundedCornerShape(22.dp))
            ) {
                if (validPoints.size < 2 || frame == null) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Route,
                            contentDescription = null,
                            tint = mutedColor.copy(alpha = 0.55f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = stringResource(R.string.route_replay_no_points),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = SoraFontFamily,
                                color = mutedColor
                            )
                        )
                    }
                } else if (useMapMode) {
                    RunMapView(
                        points = if (followRunner) frame.visiblePoints else validPoints,
                        currentLat = if (followRunner) frame.currentPoint.latitude else null,
                        currentLon = if (followRunner) frame.currentPoint.longitude else null,
                        currentBearingDeg = frame.bearingDeg,
                        isActive = followRunner && isPlaying,
                        animationsEnabled = settings.animationsEnabled,
                        mapState = offlineMapState,
                        interactiveGestures = true,
                        showBuiltInHud = false,
                        is3DModeOverride = followRunner,
                        visualStyleOverride = selectedMapPreset.visualStyle,
                        mapType = selectedMapPreset.mapType,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Follow vs Fit Trail chip
                    Surface(
                        color = sheetBg.copy(alpha = 0.9f),
                        border = BorderStroke(0.75.dp, borderColor),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { followRunner = !followRunner }
                            .testTag("route_replay_camera_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (followRunner) Icons.Filled.FitScreen else Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = titleColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (followRunner) R.string.route_replay_fit_trail else R.string.route_replay_follow
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    fontSize = 10.sp,
                                    color = titleColor
                                )
                            )
                        }
                    }

                    // Mini distance badge overlay
                    Surface(
                        color = sheetBg.copy(alpha = 0.9f),
                        border = BorderStroke(0.75.dp, borderColor),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.2f", currentDistKm)} / ${String.format(Locale.US, "%.2f", totalDistKm)} KM",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum",
                                color = titleColor
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    ReplayTraceCanvas(
                        fullPoints = validPoints,
                        visiblePoints = frame.visiblePoints,
                        currentPoint = frame.currentPoint,
                        bearingDeg = frame.bearingDeg,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Bottom Control Deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(sheetBg)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Synced Telemetry Strip
                Surface(
                    color = panelBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.75.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ReplayMetricCol(
                            label = "TIME",
                            value = TimeFormatter.formatDurationCompact(frame?.estimatedElapsedMs ?: 0L),
                            modifier = Modifier.weight(1f)
                        )
                        ReplayMetricCol(
                            label = "DISTANCE",
                            value = String.format(Locale.US, "%.2f KM", currentDistKm),
                            modifier = Modifier.weight(1f)
                        )
                        ReplayMetricCol(
                            label = "AVG PACE",
                            value = if (session.avgPaceSecPerKm > 0) {
                                "${TimeFormatter.formatPace(session.avgPaceSecPerKm)} /KM"
                            } else "—",
                            modifier = Modifier.weight(1f)
                        )
                        ReplayMetricCol(
                            label = "ELEV",
                            value = if (hasElevationData && frame != null) {
                                String.format(Locale.US, "%.0f M", frame.currentPoint.altitudeMeters)
                            } else "—",
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                }

                // Elevation Profile Sparkline
                if (hasElevationData && validPoints.size >= 2) {
                    ElevationProfileStrip(
                        points = validPoints,
                        progress = progress,
                        accentColor = accentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    )
                }

                // Progress Scrubber
                Slider(
                    value = progress,
                    onValueChange = { next ->
                        isPlaying = false
                        progress = next.coerceIn(0f, 1f)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = borderColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("route_replay_scrubber")
                )

                // Playback Actions: Restart | Play/Pause | Speed chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReferenceCircularIconButton(
                        icon = Icons.Filled.Replay,
                        contentDescription = stringResource(R.string.route_replay_restart_desc),
                        onClick = {
                            progress = 0f
                            isPlaying = true
                        },
                        visualSize = 46.dp,
                        modifier = Modifier.testTag("route_replay_restart_button")
                    )

                    ReferenceCreamPillButton(
                        text = stringResource(
                            if (isPlaying) R.string.route_replay_pause else R.string.route_replay_play
                        ),
                        leadingIcon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        onClick = {
                            if (progress >= 1f) progress = 0f
                            isPlaying = !isPlaying
                        },
                        enabled = validPoints.size >= 2,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("route_replay_play_pause_button")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        REPLAY_SPEEDS.forEach { speed ->
                            val selected = playbackSpeed == speed
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { playbackSpeed = speed }
                                    .testTag("route_replay_speed_${speed.toInt()}x"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = if (selected) ReferenceAmberSolid else panelBg,
                                    border = BorderStroke(
                                        0.75.dp,
                                        if (selected) ReferenceAmberSolid else borderColor
                                    ),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "${speed.toInt()}×",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = RobotoCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = if (selected) ReferenceAmberInk else mutedColor
                                        ),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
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
private fun ReplayMetricCol(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = RobotoCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                fontSize = 9.5.sp,
                color = mutedColor
            ),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum",
                color = titleColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReplayTraceCanvas(
    fullPoints: List<RoutePoint>,
    visiblePoints: List<RoutePoint>,
    currentPoint: RoutePoint,
    bearingDeg: Float,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val backdropBrush = if (colors.isDark) {
        Brush.linearGradient(colors = listOf(MapSlateDark, MapSlateMid, MapSlateLight))
    } else {
        Brush.linearGradient(colors = listOf(colors.secondaryBackground, colors.maroonSurface.copy(alpha = 0.08f)))
    }

    Box(modifier = modifier.background(brush = backdropBrush)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (!w.isFinite() || !h.isFinite() || w <= 2f || h <= 2f || fullPoints.isEmpty()) return@Canvas

            val gridSteps = 6
            val gridColor = if (colors.isDark) MapNoirWave else colors.divider.copy(alpha = 0.45f)
            val tickColor = if (colors.isDark) SkyHydration.copy(alpha = 0.22f) else colors.accent.copy(alpha = 0.25f)
            val tickArm = 4.dp.toPx()
            for (i in 1 until gridSteps) {
                val x = (w / gridSteps) * i
                val y = (h / gridSteps) * i
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }
            for (ix in 1 until gridSteps) {
                val x = (w / gridSteps) * ix
                for (iy in 1 until gridSteps) {
                    val y = (h / gridSteps) * iy
                    drawLine(tickColor, Offset(x - tickArm, y), Offset(x + tickArm, y), strokeWidth = 1.2.dp.toPx())
                    drawLine(tickColor, Offset(x, y - tickArm), Offset(x, y + tickArm), strokeWidth = 1.2.dp.toPx())
                }
            }

            val pad = 28.dp.toPx()
            val usableW = (w - pad * 2f).coerceAtLeast(1f)
            val usableH = (h - pad * 2f).coerceAtLeast(1f)
            val centerLat = fullPoints.map { it.latitude }.average()
            val lonScale = cos(Math.toRadians(centerLat)).coerceIn(0.2, 1.0)

            val minX = fullPoints.minOf { it.longitude * lonScale }
            val maxX = fullPoints.maxOf { it.longitude * lonScale }
            val minY = fullPoints.minOf { it.latitude }
            val maxY = fullPoints.maxOf { it.latitude }
            val spanX = max(maxX - minX, 1e-5)
            val spanY = max(maxY - minY, 1e-5)
            val scale = minOf(usableW / spanX.toFloat(), usableH / spanY.toFloat())
            val drawnW = spanX.toFloat() * scale
            val drawnH = spanY.toFloat() * scale
            val offsetX = pad + (usableW - drawnW) / 2f
            val offsetY = pad + (usableH - drawnH) / 2f

            fun mapPoint(p: RoutePoint): Offset = Offset(
                x = offsetX + (((p.longitude * lonScale) - minX).toFloat() * scale),
                y = offsetY + drawnH - ((p.latitude - minY).toFloat() * scale)
            )

            // Full ghost route path
            if (fullPoints.size >= 2) {
                val ghostPath = Path().apply {
                    val first = mapPoint(fullPoints.first())
                    moveTo(first.x, first.y)
                    for (i in 1 until fullPoints.size) {
                        val pt = mapPoint(fullPoints[i])
                        lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = ghostPath,
                    color = Color.White.copy(alpha = if (colors.isDark) 0.18f else 0.35f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Completed glowing animated path
            if (visiblePoints.size >= 2) {
                val donePath = Path().apply {
                    val first = mapPoint(visiblePoints.first())
                    moveTo(first.x, first.y)
                    for (i in 1 until visiblePoints.size) {
                        val pt = mapPoint(visiblePoints[i])
                        lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = donePath,
                    color = DeltaRunTrackAccent.copy(alpha = 0.34f),
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = donePath,
                    color = Color.White.copy(alpha = 0.9f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = donePath,
                    brush = Brush.linearGradient(listOf(DeltaRunTrackAccent, DeltaRunTrackGlow)),
                    style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Start anchor (emerald) & Finish marker (amber ring)
            val start = mapPoint(fullPoints.first())
            val finish = mapPoint(fullPoints.last())
            drawCircle(Color.White, radius = 6.dp.toPx(), center = start)
            drawCircle(EmeraldSuccess, radius = 4.dp.toPx(), center = start)
            drawCircle(Color.White, radius = 6.dp.toPx(), center = finish)
            drawCircle(ReferenceAmber, radius = 3.8.dp.toPx(), center = finish)

            // Moving Runner Beacon with directional nose tick
            val current = mapPoint(currentPoint)
            drawCircle(DeltaRunTrackAccent.copy(alpha = 0.3f), radius = 15.dp.toPx(), center = current)
            drawCircle(Color.White, radius = 8.dp.toPx(), center = current)
            drawCircle(DeltaRunTrackAccent, radius = 5.2.dp.toPx(), center = current)
            val rad = Math.toRadians(bearingDeg.toDouble())
            val tip = Offset(
                x = current.x + (sin(rad) * 14.dp.toPx()).toFloat(),
                y = current.y - (cos(rad) * 14.dp.toPx()).toFloat()
            )
            drawLine(Color.White, start = current, end = tip, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun ElevationProfileStrip(
    points: List<RoutePoint>,
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Surface(
        color = insetBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.75.dp, insetBorder),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                val w = size.width
                val h = size.height
                if (w <= 2f || h <= 2f || points.size < 2) return@Canvas
                val minAlt = points.minOf { it.altitudeMeters }
                val maxAlt = points.maxOf { it.altitudeMeters }
                val span = (maxAlt - minAlt).coerceAtLeast(1.0)

                val linePath = Path()
                val fillPath = Path()
                points.forEachIndexed { idx, p ->
                    val x = (idx.toFloat() / points.lastIndex) * w
                    val y = h - (((p.altitudeMeters - minAlt) / span).toFloat() * h)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(w, h)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.28f), Color.Transparent))
                )
                drawPath(
                    path = linePath,
                    color = accentColor.copy(alpha = 0.85f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val cursorX = progress.coerceIn(0f, 1f) * w
                val idxF = progress.coerceIn(0f, 1f) * points.lastIndex
                val i0 = idxF.toInt().coerceIn(0, points.lastIndex)
                val i1 = (i0 + 1).coerceAtMost(points.lastIndex)
                val frac = idxF - i0
                val altNow = points[i0].altitudeMeters + (points[i1].altitudeMeters - points[i0].altitudeMeters) * frac
                val cursorY = h - (((altNow - minAlt) / span).toFloat() * h)

                drawLine(Color.White.copy(alpha = 0.4f), Offset(cursorX, 0f), Offset(cursorX, h), strokeWidth = 1.dp.toPx())
                drawCircle(Color.White, radius = 4.5.dp.toPx(), center = Offset(cursorX, cursorY))
                drawCircle(accentColor, radius = 2.8.dp.toPx(), center = Offset(cursorX, cursorY))
            }

            Text(
                text = stringResource(R.string.route_replay_elevation_label),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    fontSize = 8.5.sp,
                    color = mutedColor.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
