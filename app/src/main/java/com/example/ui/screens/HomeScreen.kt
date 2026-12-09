package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.AdLoadStatus
import com.example.domain.model.AppSettings
import com.example.domain.model.GpsRunTelemetry
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchStatus
import com.example.location.BackgroundReadinessState
import com.example.map.OfflineMapUiState
import com.example.map.TileLookupResult
import com.example.share.HighlightShareData
import com.example.ui.StopwatchUiState
import com.example.ui.TargetPaceStatus
import com.example.ui.VolumeBannerType
import com.example.ui.components.AthletimerMark
import com.example.ui.components.CustomTargetConfigModalSheet
import com.example.ui.components.FullScreenSatelliteMapDialog
import com.example.ui.components.RealisticRunnerCanvas
import com.example.ui.components.Satellite3DMapView
import com.example.ui.components.ShareHighlightStudioDialog
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors
import com.example.util.TimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    backgroundReadiness: BackgroundReadinessState = BackgroundReadinessState(),
    offlineMapState: OfflineMapUiState = OfflineMapUiState(),
    tileLookup: (Int, Int, Int) -> TileLookupResult? = { _, _, _ -> null },
    onDownload10KmMap: () -> Unit = {},
    onCancelMapDownload: () -> Unit = {},
    onClearMapCache: () -> Unit = {},
    onOpenBackgroundPermissions: () -> Unit = {},
    onSelectDistance: (SprintDistance, String) -> Unit,
    onSelectCustomRun: (Int, Boolean, Int, String) -> Unit,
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
    onNavigateToSettings: () -> Unit,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val isLocked = uiState.status == StopwatchStatus.RUNNING || uiState.status == StopwatchStatus.PAUSED
    val distanceLockedMsg = stringResource(R.string.distance_locked_message)
    var showTargetConfigSheet by remember { mutableStateOf(false) }
    var showShareHighlightDialog by remember { mutableStateOf(false) }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.background,
                        colors.secondaryBackground.copy(alpha = 0.62f),
                        colors.background
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // A. Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AthletimerMark(
                        accentColor = colors.accent,
                        secondaryColor = colors.secondaryAccent,
                        modifier = Modifier.size(34.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.app_name).uppercase(),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 24.sp,
                                letterSpacing = 2.2.sp,
                                color = colors.primaryText
                            )
                        )
                        Text(
                            text = stringResource(R.string.header_status_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryAccent,
                                letterSpacing = 1.4.sp
                            )
                        )
                    }
                }

                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("header_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.nav_settings),
                        tint = colors.primaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // B. Sprint Distance Selection Row (100M / 200M / 400M)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SprintDistance.sprintDistances.forEach { distance ->
                    val isSelected = uiState.selectedDistance == distance
                    DistanceCard(
                        distance = distance,
                        isSelected = isSelected,
                        isLocked = isLocked && !isSelected,
                        animationsEnabled = settings.animationsEnabled,
                        onClick = { onSelectDistance(distance, distanceLockedMsg) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("distance_card_${distance.code.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 50-50 Side-by-Side Pill Compartments: Target Run & Long Run
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val pillWidth = (maxWidth - 10.dp) / 2f
                val isCompactPill = pillWidth < 164.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TargetRunPillCard(
                        targetMeters = uiState.customTargetMeters,
                        targetTimeSeconds = uiState.customTargetTimeSeconds,
                        isSelected = uiState.selectedDistance == SprintDistance.CUSTOM,
                        isLocked = isLocked && uiState.selectedDistance != SprintDistance.CUSTOM,
                        isCompact = isCompactPill,
                        animationsEnabled = settings.animationsEnabled,
                        onClick = {
                            if (isLocked) {
                                onSelectDistance(uiState.selectedDistance, distanceLockedMsg)
                            } else {
                                showTargetConfigSheet = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("distance_card_custom")
                    )

                    LongRunPillCard(
                        isSelected = uiState.selectedDistance == SprintDistance.LONG_RUN,
                        isLocked = isLocked && uiState.selectedDistance != SprintDistance.LONG_RUN,
                        isCompact = isCompactPill,
                        animationsEnabled = settings.animationsEnabled,
                        onClick = {
                            onSelectDistance(SprintDistance.LONG_RUN, distanceLockedMsg)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("distance_card_long")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // C. Stopwatch Dial OR Live Strava-style 1cm GPS+IMU Telemetry Deck
            AnimatedContent(
                targetState = uiState.isGpsActiveForCurrentRun,
                transitionSpec = {
                    if (settings.animationsEnabled) {
                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(targetScale = 0.96f))
                    } else {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    }
                },
                label = "centerpiece_mode"
            ) { isGpsMode ->
                if (isGpsMode) {
                    LongRunTelemetryDeck(
                        uiState = uiState,
                        gpsTelemetry = gpsTelemetry,
                        showCentiseconds = settings.showCentiseconds,
                        animationsEnabled = settings.animationsEnabled,
                        backgroundReadiness = backgroundReadiness,
                        offlineMapState = offlineMapState,
                        tileLookup = tileLookup,
                        onDownload10KmMap = onDownload10KmMap,
                        onCancelMapDownload = onCancelMapDownload,
                        onClearMapCache = onClearMapCache,
                        onOpenBackgroundPermissions = onOpenBackgroundPermissions,
                        onRequestPermission = { permissionLauncher.launch(permissionsToRequest) }
                    )
                } else {
                    StopwatchDial(
                        uiState = uiState,
                        showCentiseconds = settings.showCentiseconds,
                        animationsEnabled = settings.animationsEnabled
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Volume-button / Auto-pause / Target-reached feedback banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.volumeBanner != null,
                    enter = fadeIn(tween(150)) + slideInVertically { -it / 2 },
                    exit = fadeOut(tween(220)) + slideOutVertically { -it / 2 }
                ) {
                    val bannerText = when (uiState.volumeBanner?.type) {
                        VolumeBannerType.STARTED -> stringResource(R.string.volume_started_notice)
                        VolumeBannerType.PAUSED -> stringResource(R.string.volume_paused_notice)
                        VolumeBannerType.RESUMED -> stringResource(R.string.volume_resumed_notice)
                        VolumeBannerType.STOPPED -> stringResource(R.string.volume_stopped_notice)
                        VolumeBannerType.AUTO_PAUSED -> stringResource(R.string.auto_paused_notice)
                        VolumeBannerType.AUTO_RESUMED -> stringResource(R.string.auto_resumed_notice)
                        VolumeBannerType.TARGET_REACHED -> stringResource(R.string.target_reached_notice)
                        null -> ""
                    }
                    Surface(
                        color = colors.accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("volume_feedback_banner")
                    ) {
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (colors.isDark) colors.accent else colors.primaryText,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // D. Stopwatch Controls
            StopwatchControls(
                status = uiState.status,
                animationsEnabled = settings.animationsEnabled,
                onStartOrResume = onStartOrResume,
                onPause = onPause,
                onStop = onStop,
                onNewRun = onNewRun,
                onShareHighlight = { showShareHighlightDialog = true }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showTargetConfigSheet) {
        CustomTargetConfigModalSheet(
            initialCustomMeters = uiState.customTargetMeters,
            initialCustomTargetTimeSeconds = uiState.customTargetTimeSeconds,
            initialCustomGpsEnabled = uiState.customGpsEnabled,
            onConfirmCustomRun = { meters, useGps, targetTimeSec ->
                showTargetConfigSheet = false
                onSelectCustomRun(meters, useGps, targetTimeSec, distanceLockedMsg)
            },
            onDismiss = { showTargetConfigSheet = false }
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

    // Dialogs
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
                        uiState.selectedDistance.code,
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
                        contentColor = if (colors.isDark) colors.background else Color.White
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
                            contentColor = if (colors.isDark) colors.background else Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.action_save_record), fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = onDiscardInterrupted,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.action_discard), color = colors.danger)
                        }
                        OutlinedButton(
                            onClick = onResumeInterrupted,
                            modifier = Modifier.weight(1f)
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
private fun DistanceCard(
    distance: SprintDistance,
    isSelected: Boolean,
    isLocked: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected && animationsEnabled) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "distance_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.divider,
        animationSpec = tween(180),
        label = "distance_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent.copy(alpha = 0.13f) else colors.cardBackground,
        animationSpec = tween(180),
        label = "distance_bg"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        BoxWithConstraints {
            val isTight = maxWidth < 104.dp
            val codeSize = if (isTight) 22.sp else 26.sp
            val padH = if (isTight) 9.dp else 12.dp
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = if (isSelected) {
                                listOf(
                                    colors.accent.copy(alpha = 0.14f),
                                    colors.maroonSurface.copy(alpha = if (colors.isDark) 0.25f else 0.05f)
                                )
                            } else {
                                listOf(Color.Transparent, Color.Transparent)
                            }
                        )
                    )
                    .padding(horizontal = padH, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = distance.code,
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = codeSize,
                            letterSpacing = 0.9.sp,
                            color = if (isSelected) {
                                if (colors.isDark) colors.accent else colors.primaryText
                            } else {
                                colors.primaryText.copy(alpha = if (isLocked) 0.55f else 1f)
                            }
                        ),
                        maxLines = 1
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "${distance.code} selected",
                            tint = colors.accent,
                            modifier = Modifier.size(if (isTight) 14.dp else 16.dp)
                        )
                    } else if (isLocked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked while running",
                            tint = colors.secondaryText.copy(alpha = 0.6f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Text(
                    text = distance.description,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = if (isTight) 10.sp else 11.sp,
                        letterSpacing = 0.2.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StopwatchDial(
    uiState: StopwatchUiState,
    showCentiseconds: Boolean,
    animationsEnabled: Boolean
) {
    val colors = LocalAthletimerColors.current
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isPaused = uiState.status == StopwatchStatus.PAUSED
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED

    val infiniteTransition = rememberInfiniteTransition(label = "dial_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val sweepRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dial_sweep_rot"
    )

    val ringAccent = when {
        isRunning -> colors.accent
        isPaused -> colors.secondaryAccent
        isCompleted -> colors.accent
        else -> colors.divider
    }

    val secondsFraction = ((uiState.elapsedMs % 60_000L) / 60_000f)

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val dialDiameter = minOf(maxWidth * 0.84f, 290.dp).coerceAtLeast(208.dp)
        val dialScale = (dialDiameter / 290.dp).coerceIn(0.74f, 1.05f)
        val mainDigitsSp = (66f * dialScale).sp
        val centisecondsSp = (40f * dialScale).sp

        Box(
            modifier = Modifier.size(dialDiameter),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension / 2f - 10.dp.toPx()

                // Soft luxury radial aura behind dial
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.maroonSurface.copy(
                                alpha = if (isRunning && animationsEnabled) pulseAlpha * 0.42f else 0.18f
                            ),
                            colors.accent.copy(alpha = if (isRunning && animationsEnabled) 0.08f else 0.02f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = outerRadius + 20.dp.toPx()
                    ),
                    radius = outerRadius + 20.dp.toPx(),
                    center = center
                )

                // Pulsing halo & luminous sweeping highlight arc while running
                if (isRunning && animationsEnabled) {
                    drawCircle(
                        color = colors.secondaryAccent.copy(alpha = pulseAlpha * 0.36f),
                        radius = outerRadius + 7.dp.toPx(),
                        center = center,
                        style = Stroke(width = 6.dp.toPx())
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                colors.accent.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        startAngle = sweepRotation,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(center.x - outerRadius - 3.dp.toPx(), center.y - outerRadius - 3.dp.toPx()),
                        size = Size((outerRadius + 3.dp.toPx()) * 2f, (outerRadius + 3.dp.toPx()) * 2f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // 60 instrument tick marks
                for (i in 0 until 60) {
                    val angleRad = (i * 6.0 - 90.0) * (PI / 180.0)
                    val isMajor = i % 5 == 0
                    val tickLength = if (isMajor) 10.dp.toPx() else 5.dp.toPx()
                    val rStart = outerRadius - tickLength
                    val start = Offset(
                        center.x + (rStart * cos(angleRad)).toFloat(),
                        center.y + (rStart * sin(angleRad)).toFloat()
                    )
                    val end = Offset(
                        center.x + (outerRadius * cos(angleRad)).toFloat(),
                        center.y + (outerRadius * sin(angleRad)).toFloat()
                    )
                    drawLine(
                        color = if (isMajor) colors.secondaryText.copy(alpha = 0.65f) else colors.divider,
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Precision outer instrument bezel ring
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = 0.28f),
                            colors.divider.copy(alpha = 0.55f),
                            colors.secondaryAccent.copy(alpha = 0.22f)
                        )
                    ),
                    radius = outerRadius + 3.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Inner chronograph progress track
                val trackRadius = outerRadius - 16.dp.toPx()
                drawCircle(
                    color = colors.divider.copy(alpha = 0.6f),
                    radius = trackRadius,
                    center = center,
                    style = Stroke(width = 5.dp.toPx())
                )

                val sweep = when {
                    isCompleted -> 360f
                    uiState.elapsedMs > 0L -> (secondsFraction * 360f).coerceAtLeast(4f)
                    else -> 0f
                }
                if (sweep > 0f) {
                    drawArc(
                        color = ringAccent,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                        size = Size(trackRadius * 2f, trackRadius * 2f),
                        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    if (isRunning || isPaused) {
                        val tipAngleRad = (-90.0 + sweep) * (PI / 180.0)
                        val tipOffset = Offset(
                            center.x + (trackRadius * cos(tipAngleRad)).toFloat(),
                            center.y + (trackRadius * sin(tipAngleRad)).toFloat()
                        )
                        drawCircle(
                            color = colors.secondaryAccent.copy(alpha = 0.45f),
                            radius = 7.dp.toPx(),
                            center = tipOffset
                        )
                        drawCircle(
                            color = ringAccent,
                            radius = 4.dp.toPx(),
                            center = tipOffset
                        )
                    }
                }
            }

            // Centre Numerals + Status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Text(
                    text = if (uiState.selectedDistance == SprintDistance.CUSTOM) {
                        stringResource(R.string.distance_custom_title, uiState.customTargetMeters)
                    } else {
                        uiState.selectedDistance.title
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.secondaryAccent,
                        letterSpacing = 1.4.sp,
                        fontSize = (12f * dialScale).coerceIn(10f, 13f).sp
                    ),
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.testTag("stopwatch_display")
                ) {
                    Text(
                        text = TimeFormatter.formatMainDigits(uiState.elapsedMs),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = mainDigitsSp,
                            lineHeight = (68f * dialScale).sp,
                            letterSpacing = 1.6.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.primaryText
                        ),
                        maxLines = 1
                    )
                    if (showCentiseconds) {
                        Text(
                            text = TimeFormatter.formatCentiseconds(uiState.elapsedMs),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = centisecondsSp,
                                lineHeight = (46f * dialScale).sp,
                                letterSpacing = 1.2.sp,
                                fontFeatureSettings = "tnum",
                                color = if (isRunning || isCompleted) {
                                    if (colors.isDark) colors.accent else colors.primaryText
                                } else {
                                    colors.secondaryText
                                }
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = (5f * dialScale).dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                StatusPill(
                    status = uiState.status,
                    isPersonalBest = isCompleted && uiState.lastCompletedIsPersonalBest,
                    animationsEnabled = animationsEnabled
                )

                if (uiState.selectedDistance == SprintDistance.CUSTOM && uiState.customTargetTimeSeconds > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TargetGoalCompactChip(
                        targetTimeSeconds = uiState.customTargetTimeSeconds,
                        targetPaceSecPerKm = uiState.targetPaceSecPerKm,
                        elapsedMs = uiState.elapsedMs,
                        isRunning = isRunning
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    status: StopwatchStatus,
    isPersonalBest: Boolean,
    animationsEnabled: Boolean
) {
    val colors = LocalAthletimerColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "dot_pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    val (label, dotColor, containerColor) = when (status) {
        StopwatchStatus.READY -> Triple(
            stringResource(R.string.status_ready),
            colors.secondaryText,
            colors.cardBackground
        )
        StopwatchStatus.RUNNING -> Triple(
            stringResource(R.string.status_running),
            colors.accent,
            colors.accent.copy(alpha = 0.14f)
        )
        StopwatchStatus.PAUSED -> Triple(
            stringResource(R.string.status_paused),
            colors.secondaryAccent,
            colors.secondaryAccent.copy(alpha = 0.14f)
        )
        StopwatchStatus.COMPLETED -> Triple(
            stringResource(R.string.status_completed),
            colors.accent,
            colors.accent.copy(alpha = 0.16f)
        )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
            modifier = Modifier.testTag("stopwatch_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            dotColor.copy(
                                alpha = if (status == StopwatchStatus.RUNNING && animationsEnabled) dotAlpha else 1f
                            )
                        )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        AnimatedVisibility(
            visible = isPersonalBest,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.78f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f)
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
        ) {
            Column {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = stringResource(R.string.personal_best_badge),
                        tint = if (colors.isDark) colors.background else Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.personal_best_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (colors.isDark) colors.background else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun StopwatchControls(
    status: StopwatchStatus,
    animationsEnabled: Boolean,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onNewRun: () -> Unit,
    onShareHighlight: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White

    AnimatedContent(
        targetState = status,
        transitionSpec = {
            if (animationsEnabled) {
                (fadeIn(tween(200)) + scaleIn(
                    initialScale = 0.96f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 450f)
                )) togetherWith (fadeOut(tween(140)) + scaleOut(targetScale = 0.97f))
            } else {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            }
        },
        label = "controls_transition"
    ) { currentStatus ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (currentStatus) {
                StopwatchStatus.READY -> {
                ScalePressButton(
                    onClick = onStartOrResume,
                    animationsEnabled = animationsEnabled,
                    containerColor = colors.accent,
                    contentColor = primaryContentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("start_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_start),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                    )
                }
            }

            StopwatchStatus.RUNNING -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScalePressButton(
                        onClick = onPause,
                        animationsEnabled = animationsEnabled,
                        containerColor = colors.cardBackground,
                        contentColor = colors.primaryText,
                        border = BorderStroke(1.5.dp, colors.secondaryAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = null,
                            tint = colors.secondaryAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_pause),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        )
                    }

                    ScalePressButton(
                        onClick = onStop,
                        animationsEnabled = animationsEnabled,
                        containerColor = colors.danger,
                        contentColor = Color.White,
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_stop),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        )
                    }
                }
            }

            StopwatchStatus.PAUSED -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScalePressButton(
                        onClick = onStartOrResume,
                        animationsEnabled = animationsEnabled,
                        containerColor = colors.accent,
                        contentColor = primaryContentColor,
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("resume_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_resume),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        )
                    }

                    ScalePressButton(
                        onClick = onStop,
                        animationsEnabled = animationsEnabled,
                        containerColor = colors.danger,
                        contentColor = Color.White,
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_stop),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        )
                    }
                }

                OutlinedButton(
                    onClick = onNewRun,
                    border = BorderStroke(1.dp, colors.divider),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("discard_paused_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_new_run),
                        style = MaterialTheme.typography.labelLarge.copy(color = colors.secondaryText)
                    )
                }
            }

            StopwatchStatus.COMPLETED -> {
                ScalePressButton(
                    onClick = onNewRun,
                    animationsEnabled = animationsEnabled,
                    containerColor = colors.accent,
                    contentColor = primaryContentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("new_run_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_new_run),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                    )
                }

                OutlinedButton(
                    onClick = onShareHighlight,
                    border = BorderStroke(1.2.dp, colors.accent.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("share_highlight_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.share_sprint_highlight_cta),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    )
                }
            }
        }
    }
}
}

@Composable
private fun ScalePressButton(
    onClick: () -> Unit,
    animationsEnabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "btn_scale"
    )

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = border,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
    ) {
        content()
    }
}

@Composable
private fun TargetRunPillCard(
    targetMeters: Int,
    targetTimeSeconds: Int,
    isSelected: Boolean,
    isLocked: Boolean,
    isCompact: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected && animationsEnabled) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "target_pill_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.divider,
        animationSpec = tween(180),
        label = "target_pill_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent.copy(alpha = 0.14f) else colors.cardBackground,
        animationSpec = tween(180),
        label = "target_pill_bg"
    )
    val subtitleText = if (targetTimeSeconds > 0) {
        "${targetMeters}m · ${TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)}"
    } else {
        "${targetMeters}m Goal"
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 32.dp else 36.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.accent else colors.secondaryBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.Flag,
                    contentDescription = stringResource(R.string.distance_custom),
                    tint = if (isSelected) {
                        if (colors.isDark) colors.background else Color.White
                    } else {
                        colors.accent
                    },
                    modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(R.string.distance_custom),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = if (isCompact) 17.sp else 20.sp,
                        letterSpacing = 0.9.sp,
                        color = if (isSelected && colors.isDark) colors.accent else colors.primaryText
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = if (isCompact) 10.sp else 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LongRunPillCard(
    isSelected: Boolean,
    isLocked: Boolean,
    isCompact: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected && animationsEnabled) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "long_pill_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.divider,
        animationSpec = tween(180),
        label = "long_pill_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            colors.maroonSurface.copy(alpha = if (colors.isDark) 0.65f else 0.12f)
        } else {
            colors.cardBackground
        },
        animationSpec = tween(180),
        label = "long_pill_bg"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 32.dp else 36.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.accent else colors.secondaryBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.DirectionsRun,
                    contentDescription = stringResource(R.string.distance_long_run),
                    tint = if (isSelected) {
                        if (colors.isDark) colors.background else Color.White
                    } else {
                        colors.accent
                    },
                    modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(R.string.distance_long_run),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = if (isCompact) 17.sp else 20.sp,
                        letterSpacing = 0.9.sp,
                        color = if (isSelected && colors.isDark) colors.accent else colors.primaryText
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.distance_long_run_desc),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = if (isCompact) 10.sp else 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LongRunTelemetryDeck(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    showCentiseconds: Boolean,
    animationsEnabled: Boolean,
    backgroundReadiness: BackgroundReadinessState,
    offlineMapState: OfflineMapUiState,
    tileLookup: (Int, Int, Int) -> TileLookupResult?,
    onDownload10KmMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    onClearMapCache: () -> Unit,
    onOpenBackgroundPermissions: () -> Unit,
    onRequestPermission: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val isCustomTarget = uiState.selectedDistance == SprintDistance.CUSTOM
    val targetMeters = uiState.customTargetMeters.coerceAtLeast(1)
    val targetCm = targetMeters.toLong() * 100L
    val progressFraction = if (isCustomTarget && targetCm > 0L) {
        (gpsTelemetry.exactDistanceCm.toFloat() / targetCm.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingCm = (targetCm - gpsTelemetry.exactDistanceCm).coerceAtLeast(0L)
    var showFullScreenMap by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("long_run_telemetry_deck"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero 1cm Distance + Sensor Fusion Badge + GPS Signal + Custom Target Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.cardBackground,
            border = BorderStroke(
                width = if (isRunning) 1.5.dp else 1.dp,
                color = if (isRunning) colors.accent.copy(alpha = 0.65f) else colors.divider
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.maroonSurface.copy(alpha = if (colors.isDark) 0.45f else 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCustomTarget) {
                            "TARGET ${targetMeters}M"
                        } else {
                            stringResource(R.string.gps_distance_label)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryAccent,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    GpsSignalChip(
                        gpsTelemetry = gpsTelemetry,
                        onRequestPermission = onRequestPermission
                    )
                }

                // Exact 1cm distance readout: integer metres + .XX m (centimetres)
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("gps_exact_meters_readout")
                ) {
                    Text(
                        text = TimeFormatter.formatMetersIntegerPart(gpsTelemetry.exactDistanceCm),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 62.sp,
                            lineHeight = 62.sp,
                            letterSpacing = 1.8.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.primaryText
                        )
                    )
                    Column(
                        modifier = Modifier.padding(bottom = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = TimeFormatter.formatRemainderCm(gpsTelemetry.exactDistanceCm),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 24.sp,
                                lineHeight = 24.sp,
                                letterSpacing = 1.sp,
                                fontFeatureSettings = "tnum",
                                color = colors.accent
                            ),
                            modifier = Modifier.testTag("gps_exact_cm_readout")
                        )
                        Surface(
                            color = colors.secondaryBackground,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, colors.divider)
                        ) {
                            Text(
                                text = TimeFormatter.formatKilometers(gpsTelemetry.exactMeters),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = colors.secondaryBackground.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isRunning) colors.accent.copy(alpha = 0.45f) else colors.divider
                        ),
                        modifier = Modifier.size(width = 56.dp, height = 68.dp)
                    ) {
                        RealisticRunnerCanvas(
                            isRunning = isRunning,
                            isAutoPaused = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity,
                            speedMps = gpsTelemetry.currentSpeedMps,
                            cadenceSpm = gpsTelemetry.cadenceSpm,
                            animationsEnabled = animationsEnabled,
                            accentColor = colors.accent,
                            secondaryColor = colors.secondaryAccent,
                            guideColor = colors.divider,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                        )
                    }
                }

                if (isCustomTarget) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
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
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (uiState.targetReached) colors.accent else colors.secondaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "${(progressFraction * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = colors.accent,
                            trackColor = colors.divider
                        )

                        if (uiState.customTargetTimeSeconds > 0) {
                            Spacer(modifier = Modifier.height(2.dp))
                            TargetPaceStatusBar(
                                targetTimeSeconds = uiState.customTargetTimeSeconds,
                                targetPaceSecPerKm = uiState.targetPaceSecPerKm,
                                paceStatus = uiState.targetPaceStatus,
                                paceDeltaSecPerKm = uiState.paceDeltaSecPerKm
                            )
                        }
                    }
                }

                StatusPill(
                    status = uiState.status,
                    isPersonalBest = isCompleted && uiState.lastCompletedIsPersonalBest,
                    animationsEnabled = animationsEnabled
                )
            }
        }

        // 3x2 Live Metrics Grid: Duration, Current Pace, Avg Pace, Speed, Cadence/Steps, Elevation+Kcal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryStatCell(
                label = "DURATION",
                value = TimeFormatter.formatStopwatch(uiState.elapsedMs, showCentiseconds),
                highlight = isRunning,
                modifier = Modifier.weight(1f)
            )
            TelemetryStatCell(
                label = stringResource(R.string.gps_pace_label),
                value = "${TimeFormatter.formatPace(gpsTelemetry.currentPaceSecPerKm)} /km",
                highlight = gpsTelemetry.currentPaceSecPerKm > 0,
                modifier = Modifier.weight(1f)
            )
            TelemetryStatCell(
                label = stringResource(R.string.gps_avg_pace_label),
                value = "${TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm)} /km",
                highlight = false,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryStatCell(
                label = stringResource(R.string.gps_speed_label),
                value = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f),
                highlight = false,
                modifier = Modifier.weight(1f)
            )
            TelemetryStatCell(
                label = if (gpsTelemetry.stepsCount > 0) {
                    "CADENCE · ${gpsTelemetry.stepsCount} ST"
                } else {
                    stringResource(R.string.gps_cadence_label)
                },
                value = TimeFormatter.formatCadence(gpsTelemetry.cadenceSpm),
                highlight = gpsTelemetry.cadenceSpm > 0,
                modifier = Modifier.weight(1f)
            )
            TelemetryStatCell(
                label = "ELEV · KCAL",
                value = "+${gpsTelemetry.elevationGainMeters}m · ${gpsTelemetry.caloriesKcal}",
                highlight = false,
                modifier = Modifier.weight(1f)
            )
        }

        // 3D Live Satellite Route Card (with 10 km Offline Map & Background Guard pill)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.divider)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Route,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.gps_route_title),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.secondaryAccent,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, colors.divider, RoundedCornerShape(14.dp))
                ) {
                    Satellite3DMapView(
                        points = gpsTelemetry.routePoints,
                        currentLat = gpsTelemetry.currentLatitude,
                        currentLon = gpsTelemetry.currentLongitude,
                        currentBearingDeg = gpsTelemetry.currentBearingDeg,
                        isActive = isRunning,
                        animationsEnabled = animationsEnabled,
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        gpsTelemetry.splits.forEach { split ->
                            Surface(
                                color = colors.secondaryBackground,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.divider)
                            ) {
                                Text(
                                    text = "${split.distanceMeters}m · ${TimeFormatter.formatPace(split.paceSecPerKm)}/km",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.primaryText,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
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
            animationsEnabled = animationsEnabled,
            mapState = offlineMapState,
            tileLookup = tileLookup,
            onDownload10Km = onDownload10KmMap,
            onCancelDownload = onCancelMapDownload,
            onClearCache = onClearMapCache,
            onDismiss = { showFullScreenMap = false }
        )
    }
}

@Composable
private fun GpsSignalChip(
    gpsTelemetry: GpsRunTelemetry,
    onRequestPermission: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val accuracy = gpsTelemetry.accuracyMeters?.roundToInt()

    val (text, tint) = when {
        !gpsTelemetry.hasPermission -> stringResource(R.string.gps_grant_permission) to colors.danger
        gpsTelemetry.hasFix && accuracy != null ->
            stringResource(R.string.gps_signal_ready, accuracy) to colors.accent
        else -> stringResource(R.string.gps_signal_searching) to colors.secondaryAccent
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
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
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
private fun TelemetryStatCell(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlight) colors.accent.copy(alpha = 0.5f) else colors.divider
        )
    ) {
        BoxWithConstraints {
            val isTight = maxWidth < 106.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTight) 6.dp else 10.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = if (isTight) 8.sp else 9.sp,
                        letterSpacing = 0.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = if (isTight) 18.sp else 22.sp,
                        letterSpacing = 0.6.sp,
                        fontFeatureSettings = "tnum",
                        color = if (highlight && colors.isDark) colors.accent else colors.primaryText
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TargetGoalCompactChip(
    targetTimeSeconds: Int,
    targetPaceSecPerKm: Int,
    elapsedMs: Long,
    isRunning: Boolean
) {
    val colors = LocalAthletimerColors.current
    val targetMs = targetTimeSeconds * 1000L
    val overBudget = isRunning && elapsedMs > targetMs
    val tint = if (overBudget) colors.danger else colors.secondaryAccent
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
    ) {
        Text(
            text = "GOAL ${TimeFormatter.formatDurationCompact(targetMs)} · ${
                TimeFormatter.formatPace(targetPaceSecPerKm)
            }/km",
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (overBudget) colors.danger else colors.primaryText,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun TargetPaceStatusBar(
    targetTimeSeconds: Int,
    targetPaceSecPerKm: Int,
    paceStatus: TargetPaceStatus,
    paceDeltaSecPerKm: Int
) {
    val colors = LocalAthletimerColors.current
    val (statusLabel, badgeColor) = when (paceStatus) {
        TargetPaceStatus.AHEAD -> stringResource(R.string.pace_status_ahead) to colors.accent
        TargetPaceStatus.ON_PACE -> stringResource(R.string.pace_status_on_pace) to colors.accent
        TargetPaceStatus.SLOWER -> stringResource(R.string.pace_status_slower) to colors.danger
        TargetPaceStatus.NONE -> "GOAL ${TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)}" to colors.secondaryAccent
    }
    val deltaText = when (paceStatus) {
        TargetPaceStatus.AHEAD -> "${paceDeltaSecPerKm}s/km"
        TargetPaceStatus.ON_PACE -> if (paceDeltaSecPerKm <= 0) "${paceDeltaSecPerKm}s/km" else "+${paceDeltaSecPerKm}s/km"
        TargetPaceStatus.SLOWER -> "+${paceDeltaSecPerKm}s/km"
        TargetPaceStatus.NONE -> "${TimeFormatter.formatPace(targetPaceSecPerKm)} /km"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_target_pace_status_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = badgeColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
        ) {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (badgeColor == colors.accent && !colors.isDark) colors.primaryText else badgeColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                ),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
        Text(
            text = "Goal ${TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)} · $deltaText",
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.secondaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp
            )
        )
    }
}




