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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.ads.AdLoadStatus
import com.example.domain.model.AppSettings
import com.example.domain.model.GpsRunTelemetry
import com.example.domain.model.StopwatchStatus
import com.example.map.OfflineMapUiState
import com.example.map.TileLookupResult
import com.example.share.HighlightShareData
import com.example.ui.StopwatchUiState
import com.example.ui.TargetPaceStatus
import com.example.ui.VolumeBannerType
import com.example.ui.components.FullScreenSatelliteMapDialog
import com.example.ui.components.RealisticRunnerCanvas
import com.example.ui.components.Satellite3DMapView
import com.example.ui.components.ShareHighlightStudioDialog
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors
import com.example.util.TimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Unified full-screen live GPS run workspace shared identically between Long Run and Target Run
 * so both modes share exact screen structure, metrics grid, controls, WarmUp/CoolDown/History,
 * top-right Home button, and tilted follow-chase drone terrain view.
 */
@Composable
fun UnifiedGpsRunScreen(
    tagPrefix: String,
    screenTitle: String,
    screenSubtitle: String,
    distanceHeaderLabel: String,
    stopDialogModeName: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    tileLookup: (Int, Int, Int) -> TileLookupResult?,
    onDownload10KmMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    onClearMapCache: () -> Unit,
    onExitToHome: (String) -> Unit,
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
    modifier: Modifier = Modifier,
    targetMetersGoal: Int? = null,
    bestRouteRightText: String? = null,
    showHydrationCue: Boolean = false,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onEditTargetClick: (() -> Unit)? = null
) {
    val colors = LocalAthletimerColors.current
    val distanceLockedMsg = stringResource(R.string.distance_locked_message)
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val isLocked = isRunning || uiState.status == StopwatchStatus.PAUSED
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    var showFullScreenMap by remember { mutableStateOf(false) }
    var showShareHighlightDialog by remember { mutableStateOf(false) }

    val targetMeters = targetMetersGoal?.coerceAtLeast(1)
    val targetCm = targetMeters?.let { it.toLong() * 100L } ?: 0L
    val progressFraction = if (targetCm > 0L) {
        (gpsTelemetry.exactDistanceCm.toFloat() / targetCm.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingCm = (targetCm - gpsTelemetry.exactDistanceCm).coerceAtLeast(0L)

    val liveTransition = rememberInfiniteTransition(label = "${tagPrefix}_live")
    val livePulse by liveTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${tagPrefix}_pulse"
    )
    val dotScale = if (isRunning && settings.animationsEnabled) 0.9f + livePulse * 0.35f else 1f

    BackHandler {
        onExitToHome(distanceLockedMsg)
    }

    val permissionsToRequest = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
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
            .testTag("${tagPrefix}_fullscreen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactScreen = maxHeight < 680.dp || maxWidth < 360.dp
        val isWideScreen = maxWidth >= 600.dp
        val heroMetersSp = when {
            isCompactScreen -> 36.sp
            isWideScreen -> 50.sp
            else -> 44.sp
        }
        val heroCmSp = if (isCompactScreen) 14.sp else 17.sp
        val durationSp = when {
            isCompactScreen -> 26.sp
            isWideScreen -> 36.sp
            else -> 32.sp
        }
        val statTileValueSp = when {
            isCompactScreen -> 15.sp
            isWideScreen -> 20.sp
            else -> 18.sp
        }
        val btnHeight = if (isCompactScreen) 48.dp else 54.dp

        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(
                    horizontal = if (isCompactScreen) 11.dp else 14.dp,
                    vertical = if (isCompactScreen) 6.dp else 8.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 6.dp else 8.dp)
        ) {
            // 1. Unified Top Bar: Title + WarmUp (+ optional Goal Edit) on Left | GPS + Home on Opposite Right Corner
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = screenTitle,
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = if (isCompactScreen) 20.sp else 23.sp,
                                letterSpacing = 1.2.sp,
                                color = colors.primaryText
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = screenSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryAccent,
                                fontSize = if (isCompactScreen) 9.sp else 10.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!isLocked) {
                        HeaderActionPill(
                            icon = Icons.Filled.SelfImprovement,
                            label = "WarmUp",
                            onClick = onOpenWarmUp,
                            isCompact = isCompactScreen,
                            testTag = "${tagPrefix}_warmup_button"
                        )
                    }

                    if (onEditTargetClick != null && !isLocked) {
                        HeaderActionPill(
                            icon = Icons.Filled.Tune,
                            label = stringResource(R.string.custom_run_edit_target),
                            onClick = onEditTargetClick,
                            isCompact = isCompactScreen,
                            testTag = "${tagPrefix}_edit_button"
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    UnifiedGpsChip(
                        gpsTelemetry = gpsTelemetry,
                        onRequestPermission = { permissionLauncher.launch(permissionsToRequest) }
                    )

                    Surface(
                        color = colors.cardBackground,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onExitToHome(distanceLockedMsg) }
                            .testTag("${tagPrefix}_home_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Home,
                                contentDescription = stringResource(R.string.nav_home),
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.nav_home),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactScreen) 10.5.sp else 11.5.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 2. Unified Hero Distance + Live Duration Card (+ optional Target Progress Bar)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.cardBackground,
                border = BorderStroke(
                    width = if (isRunning) 1.6.dp else 1.dp,
                    color = when {
                        targetMeters != null && uiState.targetPaceStatus == TargetPaceStatus.SLOWER && isRunning ->
                            colors.danger.copy(alpha = 0.85f)
                        isRunning ->
                            colors.accent.copy(alpha = if (settings.animationsEnabled) 0.55f + livePulse * 0.45f else 0.9f)
                        else -> colors.divider
                    }
                )
            ) {
                Column(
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
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = distanceHeaderLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.testTag("${tagPrefix}_distance_readout")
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
                                        text = if (targetMeters != null) {
                                            "/ ${targetMeters}m"
                                        } else {
                                            TimeFormatter.formatKilometers(gpsTelemetry.exactMeters)
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.secondaryText,
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Live Biomechanical Human Runner UI synced to speed, cadence & auto-pause
                        Surface(
                            color = colors.secondaryBackground.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isRunning) colors.accent.copy(alpha = 0.4f) else colors.divider
                            ),
                            modifier = Modifier
                                .size(
                                    width = if (isCompactScreen) 48.dp else 58.dp,
                                    height = if (isCompactScreen) 60.dp else 72.dp
                                )
                                .testTag("${tagPrefix}_live_runner_avatar")
                        ) {
                            RealisticRunnerCanvas(
                                isRunning = isRunning,
                                isAutoPaused = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity,
                                speedMps = gpsTelemetry.currentSpeedMps,
                                cadenceSpm = gpsTelemetry.cadenceSpm,
                                animationsEnabled = settings.animationsEnabled,
                                accentColor = colors.accent,
                                secondaryColor = colors.secondaryAccent,
                                guideColor = colors.divider,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                            )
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
                                modifier = Modifier.testTag("${tagPrefix}_duration_readout")
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                val isAutoPaused = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity
                                val statusLabel = when {
                                    isAutoPaused -> stringResource(R.string.status_auto_paused)
                                    uiState.status == StopwatchStatus.READY -> stringResource(R.string.status_ready)
                                    uiState.status == StopwatchStatus.RUNNING -> stringResource(R.string.status_running)
                                    uiState.status == StopwatchStatus.PAUSED -> stringResource(R.string.status_paused)
                                    else -> stringResource(R.string.status_completed)
                                }
                                Surface(
                                    color = if (isAutoPaused) colors.secondaryAccent.copy(alpha = 0.22f) else colors.accent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAutoPaused) colors.secondaryAccent.copy(alpha = 0.70f) else colors.accent.copy(alpha = 0.45f)
                                    )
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

                    if (targetMeters != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (uiState.targetReached) {
                                        stringResource(R.string.target_reached_badge)
                                    } else {
                                        "Remaining ${TimeFormatter.formatCentimeterDistance(remainingCm)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (uiState.targetReached) colors.accent else colors.secondaryText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "${(progressFraction * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = colors.accent,
                                trackColor = colors.divider
                            )
                        }
                    }
                }
            }

            // Optional Target Pace Haptic Coach Card (Target Run only)
            if (targetMeters != null && onEditTargetClick != null) {
                UnifiedPaceHapticCoachCard(
                    targetTimeSeconds = uiState.customTargetTimeSeconds,
                    targetPaceSecPerKm = uiState.targetPaceSecPerKm,
                    paceStatus = uiState.targetPaceStatus,
                    paceDeltaSecPerKm = uiState.paceDeltaSecPerKm,
                    currentPaceSecPerKm = gpsTelemetry.currentPaceSecPerKm.takeIf { it > 0 } ?: gpsTelemetry.avgPaceSecPerKm,
                    isLocked = isLocked,
                    isCompactScreen = isCompactScreen,
                    onEditGoal = onEditTargetClick
                )
            }

            // Optional Hydration / Volume / Auto-Pause / Target Reached Banner
            val showAutoPausedBanner = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity
            AnimatedVisibility(visible = uiState.volumeBanner != null || showAutoPausedBanner || showHydrationCue) {
                val msg = when (uiState.volumeBanner?.type) {
                    VolumeBannerType.STARTED -> stringResource(R.string.volume_started_notice)
                    VolumeBannerType.PAUSED -> stringResource(R.string.volume_paused_notice)
                    VolumeBannerType.RESUMED -> stringResource(R.string.volume_resumed_notice)
                    VolumeBannerType.STOPPED -> stringResource(R.string.volume_stopped_notice)
                    VolumeBannerType.AUTO_PAUSED -> stringResource(R.string.auto_paused_notice)
                    VolumeBannerType.AUTO_RESUMED -> stringResource(R.string.auto_resumed_notice)
                    VolumeBannerType.TARGET_REACHED -> stringResource(R.string.target_reached_notice)
                    null -> if (showAutoPausedBanner) {
                        stringResource(R.string.auto_paused_notice)
                    } else {
                        stringResource(R.string.long_run_hydration_cue)
                    }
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
                        } else if (uiState.volumeBanner?.type == VolumeBannerType.TARGET_REACHED) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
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

            // 3. Unified 3x2 Live Metrics Grid (Identical 6 metrics on both Long Run & Target Run)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnifiedRunStatTile(
                    icon = Icons.Filled.Speed,
                    label = stringResource(R.string.gps_pace_label),
                    value = "${TimeFormatter.formatPace(gpsTelemetry.currentPaceSecPerKm)} /km",
                    highlight = gpsTelemetry.currentPaceSecPerKm > 0,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                UnifiedRunStatTile(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.gps_avg_pace_label),
                    value = "${TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm)} /km",
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                UnifiedRunStatTile(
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
                UnifiedRunStatTile(
                    icon = Icons.Filled.DirectionsRun,
                    label = if (gpsTelemetry.stepsCount > 0) "CADENCE · ${gpsTelemetry.stepsCount} ST" else stringResource(R.string.gps_cadence_label),
                    value = TimeFormatter.formatCadence(gpsTelemetry.cadenceSpm),
                    highlight = gpsTelemetry.cadenceSpm > 0,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                UnifiedRunStatTile(
                    icon = Icons.Filled.Terrain,
                    label = stringResource(R.string.gps_elevation_label),
                    value = "+${gpsTelemetry.elevationGainMeters} m",
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
                UnifiedRunStatTile(
                    icon = Icons.Filled.LocalFireDepartment,
                    label = stringResource(R.string.gps_calories_label),
                    value = "${gpsTelemetry.caloriesKcal} kcal",
                    highlight = false,
                    valueFontSize = statTileValueSp,
                    modifier = Modifier.weight(1f)
                )
            }

            // 4. Unified Live 3D Drone Terrain Map Card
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

                        val rightText = when {
                            gpsTelemetry.routePoints.isNotEmpty() ->
                                "${gpsTelemetry.routePoints.size} pts · Top ${TimeFormatter.formatSpeedKmh(gpsTelemetry.topSpeedKmh)}"
                            !bestRouteRightText.isNullOrBlank() -> bestRouteRightText
                            else -> "LIVE TERRAIN"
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

            // 5. Unified Bottom Action Buttons (Exact same controls across both screens)
            when (uiState.status) {
                StopwatchStatus.READY -> {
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
                                .weight(1f)
                                .height(btnHeight)
                                .testTag("${tagPrefix}_start_button")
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
                                .testTag("${tagPrefix}_pause_button")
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
                                .testTag("${tagPrefix}_stop_button")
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
                                .testTag("${tagPrefix}_resume_button")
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
                                .testTag("${tagPrefix}_stop_button")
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
                                .testTag("${tagPrefix}_reset_button")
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
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showShareHighlightDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = primaryContentColor
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(btnHeight)
                                    .testTag("${tagPrefix}_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (gpsTelemetry.routePoints.size >= 2) {
                                        stringResource(R.string.share_highlight_cta)
                                    } else {
                                        stringResource(R.string.share_run_highlight_cta)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactScreen) 12.sp else 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = onNewRun,
                                border = BorderStroke(1.2.dp, colors.accent.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(btnHeight)
                                    .testTag("${tagPrefix}_new_run_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.action_new_run),
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactScreen) 12.sp else 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenCoolDown,
                                border = BorderStroke(1.dp, colors.secondaryAccent.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .testTag("${tagPrefix}_cooldown_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Spa,
                                    contentDescription = null,
                                    tint = colors.secondaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.long_run_cooldown_pill),
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactScreen) 11.5.sp else 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = onOpenHistory,
                                border = BorderStroke(1.dp, colors.divider),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("${tagPrefix}_history_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.long_run_view_history),
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactScreen) 11.5.sp else 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
            onShareClick = {
                showFullScreenMap = false
                showShareHighlightDialog = true
            },
            onDismiss = { showFullScreenMap = false }
        )
    }

    if (showShareHighlightDialog) {
        ShareHighlightStudioDialog(
            data = HighlightShareData.fromLiveRun(uiState, gpsTelemetry),
            showCentiseconds = settings.showCentiseconds,
            tileLookup = tileLookup,
            isShareUnlocked = isShareUnlocked,
            rewardedAdStatus = rewardedAdStatus,
            isNetworkConnected = isNetworkConnected,
            onWatchRewardedAd = onWatchRewardedAd,
            onDismiss = { showShareHighlightDialog = false }
        )
    }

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
                        stopDialogModeName,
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
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSaveInterrupted,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = primaryContentColor
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(stringResource(R.string.action_save_record), fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = onDiscardInterrupted,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(stringResource(R.string.action_discard), color = colors.danger)
                        }
                        OutlinedButton(
                            onClick = onResumeInterrupted,
                            border = BorderStroke(1.dp, colors.divider),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(stringResource(R.string.action_resume), color = colors.primaryText)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun HeaderActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    isCompact: Boolean,
    testTag: String
) {
    val colors = LocalAthletimerColors.current
    Surface(
        color = colors.accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = colors.accent,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (colors.isDark) colors.accent else colors.primaryText,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 9.sp else 9.5.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun UnifiedPaceHapticCoachCard(
    targetTimeSeconds: Int,
    targetPaceSecPerKm: Int,
    paceStatus: TargetPaceStatus,
    paceDeltaSecPerKm: Int,
    currentPaceSecPerKm: Int,
    isLocked: Boolean,
    isCompactScreen: Boolean,
    onEditGoal: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val hasTimeGoal = targetTimeSeconds > 0 && targetPaceSecPerKm > 0

    val (badgeText, badgeColor, statusIcon) = when (paceStatus) {
        TargetPaceStatus.AHEAD -> Triple(
            stringResource(R.string.pace_status_ahead),
            colors.accent,
            Icons.Filled.CheckCircle
        )
        TargetPaceStatus.ON_PACE -> Triple(
            stringResource(R.string.pace_status_on_pace),
            colors.accent,
            Icons.Filled.CheckCircle
        )
        TargetPaceStatus.SLOWER -> Triple(
            stringResource(R.string.pace_status_slower),
            colors.danger,
            Icons.Filled.Warning
        )
        TargetPaceStatus.NONE -> Triple(
            if (hasTimeGoal) {
                stringResource(R.string.custom_run_target_pace_short, TimeFormatter.formatPace(targetPaceSecPerKm))
            } else {
                "NO TARGET TIME SET"
            },
            colors.secondaryAccent,
            Icons.Filled.Vibration
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_pace_haptic_coach_card"),
        shape = RoundedCornerShape(14.dp),
        color = if (paceStatus == TargetPaceStatus.SLOWER) {
            colors.danger.copy(alpha = 0.12f)
        } else {
            colors.cardBackground
        },
        border = BorderStroke(
            width = 1.dp,
            color = when (paceStatus) {
                TargetPaceStatus.SLOWER -> colors.danger.copy(alpha = 0.65f)
                TargetPaceStatus.ON_PACE, TargetPaceStatus.AHEAD -> colors.accent.copy(alpha = 0.65f)
                TargetPaceStatus.NONE -> colors.divider
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = badgeColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = badgeText,
                        tint = if (badgeColor == colors.accent && !colors.isDark) colors.primaryText else badgeColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (badgeColor == colors.accent && !colors.isDark) colors.primaryText else badgeColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompactScreen) 9.5.sp else 10.5.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            if (hasTimeGoal) {
                val rightInfo = when (paceStatus) {
                    TargetPaceStatus.AHEAD -> "-${abs(paceDeltaSecPerKm)}s/km · ${TimeFormatter.formatPace(currentPaceSecPerKm)}/km"
                    TargetPaceStatus.ON_PACE -> "On Pace · ${TimeFormatter.formatPace(currentPaceSecPerKm)}/km"
                    TargetPaceStatus.SLOWER -> "+${abs(paceDeltaSecPerKm)}s/km slower"
                    TargetPaceStatus.NONE -> stringResource(R.string.custom_run_pace_waiting)
                }
                Text(
                    text = rightInfo,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (paceStatus == TargetPaceStatus.SLOWER) colors.danger else colors.secondaryText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompactScreen) 10.sp else 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            } else if (!isLocked) {
                Text(
                    text = stringResource(R.string.custom_run_edit_target),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onEditGoal)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun UnifiedGpsChip(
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
private fun UnifiedRunStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    highlight: Boolean,
    valueFontSize: TextUnit,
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
