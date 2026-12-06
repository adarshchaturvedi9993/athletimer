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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.GpsRunTelemetry
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.domain.model.StopwatchStatus
import com.example.ui.StopwatchUiState
import com.example.ui.VolumeBannerType
import com.example.ui.components.AthletimerMark
import com.example.ui.components.RouteTraceCanvas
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
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    longestRunSession: StopwatchSession?,
    onSelectDistance: (SprintDistance, String) -> Unit,
    onSelectCustomRun: (Int, Boolean, String) -> Unit,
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
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val isLocked = uiState.status == StopwatchStatus.RUNNING || uiState.status == StopwatchStatus.PAUSED
    val distanceLockedMsg = stringResource(R.string.distance_locked_message)
    var showRunPickerSheet by remember { mutableStateOf(false) }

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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (settings.volumeControlsEnabled) {
                        Surface(
                            color = colors.cardBackground,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, colors.divider)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.settings_volume_controls),
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "VOL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.primaryText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    IconButton(
                        onClick = {
                            if (isLocked) {
                                onSelectDistance(uiState.selectedDistance, distanceLockedMsg)
                            } else {
                                showRunPickerSheet = true
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("custom_distance_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = stringResource(R.string.action_choose_run_mode),
                            tint = if (uiState.selectedDistance == SprintDistance.CUSTOM) {
                                colors.accent
                            } else {
                                colors.primaryText
                            }
                        )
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
            }

            Spacer(modifier = Modifier.height(14.dp))

            // B. Distance Selection Cards + Strava-style GPS Long Run Mode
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

            Spacer(modifier = Modifier.height(10.dp))

            LongRunSelectorCard(
                isSelected = uiState.selectedDistance == SprintDistance.LONG_RUN,
                isLocked = isLocked && uiState.selectedDistance != SprintDistance.LONG_RUN,
                gpsTelemetry = gpsTelemetry,
                animationsEnabled = settings.animationsEnabled,
                onClick = {
                    if (!isLocked && !gpsTelemetry.hasPermission) {
                        permissionLauncher.launch(permissionsToRequest)
                    }
                    onSelectDistance(SprintDistance.LONG_RUN, distanceLockedMsg)
                },
                onRequestPermission = { permissionLauncher.launch(permissionsToRequest) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("distance_card_long")
            )

            AnimatedVisibility(visible = uiState.selectedDistance == SprintDistance.CUSTOM) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    CustomRunActiveBanner(
                        targetMeters = uiState.customTargetMeters,
                        gpsEnabled = uiState.customGpsEnabled,
                        isLocked = isLocked,
                        onEditClick = {
                            if (isLocked) {
                                onSelectDistance(uiState.selectedDistance, distanceLockedMsg)
                            } else {
                                showRunPickerSheet = true
                            }
                        }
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
                onStartOrResume = {
                    if (uiState.isGpsActiveForCurrentRun && !gpsTelemetry.hasPermission) {
                        permissionLauncher.launch(permissionsToRequest)
                    }
                    onStartOrResume()
                },
                onPause = onPause,
                onStop = onStop,
                onNewRun = onNewRun
            )

            if (settings.volumeControlsEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.volume_hint_active),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.secondaryText,
                        fontSize = 12.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // F. Quick Statistics (Personal Bests)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PersonalBestMiniCard(
                    label = stringResource(R.string.personal_best_100m),
                    session = best100m,
                    showCentiseconds = settings.showCentiseconds,
                    isHighlighted = uiState.selectedDistance == SprintDistance.D100M,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_pb_100m")
                )
                PersonalBestMiniCard(
                    label = stringResource(R.string.personal_best_200m),
                    session = best200m,
                    showCentiseconds = settings.showCentiseconds,
                    isHighlighted = uiState.selectedDistance == SprintDistance.D200M,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_pb_200m")
                )
                PersonalBestMiniCard(
                    label = stringResource(R.string.personal_best_400m),
                    session = best400m,
                    showCentiseconds = settings.showCentiseconds,
                    isHighlighted = uiState.selectedDistance == SprintDistance.D400M,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_pb_400m")
                )
            }

            if (uiState.selectedDistance == SprintDistance.LONG_RUN || longestRunSession != null) {
                Spacer(modifier = Modifier.height(10.dp))
                LongestRunMiniBanner(
                    session = longestRunSession,
                    isHighlighted = uiState.selectedDistance == SprintDistance.LONG_RUN,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_pb_long")
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showRunPickerSheet) {
        RunModePickerSheet(
            currentDistance = uiState.selectedDistance,
            initialCustomMeters = uiState.customTargetMeters,
            initialCustomGpsEnabled = uiState.customGpsEnabled,
            onSelectStandardDistance = { distance ->
                showRunPickerSheet = false
                if (distance.isGpsTracked && !gpsTelemetry.hasPermission) {
                    permissionLauncher.launch(permissionsToRequest)
                }
                onSelectDistance(distance, distanceLockedMsg)
            },
            onSelectCustomRun = { meters, useGps ->
                showRunPickerSheet = false
                if (useGps && !gpsTelemetry.hasPermission) {
                    permissionLauncher.launch(permissionsToRequest)
                }
                onSelectCustomRun(meters, useGps, distanceLockedMsg)
            },
            onDismiss = { showRunPickerSheet = false }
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
                            contentColor = if (colors.isDark) colors.background else Color.White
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
    onNewRun: () -> Unit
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
private fun PersonalBestMiniCard(
    label: String,
    session: StopwatchSession?,
    showCentiseconds: Boolean,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val timeText = if (session != null) {
        TimeFormatter.formatStopwatch(session.elapsedTimeMs, showCentiseconds)
    } else {
        stringResource(R.string.empty_time_placeholder)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) colors.accent.copy(alpha = 0.55f) else colors.divider
        )
    ) {
        BoxWithConstraints {
            val isTight = maxWidth < 104.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                if (isHighlighted) colors.accent.copy(alpha = 0.10f) else colors.maroonSurface.copy(alpha = if (colors.isDark) 0.16f else 0.03f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = if (isTight) 7.dp else 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isHighlighted) colors.secondaryAccent else colors.secondaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isTight) 10.sp else 11.sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = timeText,
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = if (isTight) 18.sp else 22.sp,
                        letterSpacing = 0.7.sp,
                        fontFeatureSettings = "tnum",
                        color = if (session != null) colors.primaryText else colors.secondaryText.copy(alpha = 0.65f)
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LongRunSelectorCard(
    isSelected: Boolean,
    isLocked: Boolean,
    gpsTelemetry: GpsRunTelemetry,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected && animationsEnabled) 1.01f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "long_run_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.divider,
        animationSpec = tween(180),
        label = "long_run_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            colors.maroonSurface.copy(alpha = if (colors.isDark) 0.65f else 0.12f)
        } else {
            colors.cardBackground
        },
        animationSpec = tween(180),
        label = "long_run_bg"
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = if (isSelected) {
                            listOf(
                                colors.accent.copy(alpha = 0.12f),
                                Color.Transparent,
                                colors.secondaryAccent.copy(alpha = 0.08f)
                            )
                        } else {
                            listOf(Color.Transparent, Color.Transparent)
                        }
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (isSelected) colors.accent else colors.secondaryBackground
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsRun,
                        contentDescription = stringResource(R.string.distance_long_run),
                        tint = if (isSelected) {
                            if (colors.isDark) colors.background else Color.White
                        } else {
                            colors.accent
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.distance_long_run),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 22.sp,
                                letterSpacing = 1.2.sp,
                                color = if (isSelected && colors.isDark) colors.accent else colors.primaryText
                            )
                        )
                        Surface(
                            color = colors.secondaryAccent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = stringResource(R.string.long_run_mode_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                ),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.distance_long_run_desc),
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isLocked) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked while running",
                    tint = colors.secondaryText.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            } else if (isSelected && !gpsTelemetry.hasPermission) {
                TextButton(onClick = onRequestPermission) {
                    Text(
                        text = stringResource(R.string.gps_grant_permission),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            } else if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Long Run Selected",
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isCustomTarget) {
                                "CUSTOM TARGET · ${targetMeters}M"
                            } else {
                                stringResource(R.string.gps_distance_label)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryAccent,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (gpsTelemetry.sensorFusionActive) {
                            Surface(
                                color = colors.accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Sensors,
                                        contentDescription = stringResource(R.string.sensor_fusion_badge),
                                        tint = colors.accent,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "1CM",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (colors.isDark) colors.accent else colors.primaryText,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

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

        // Live Strava-style Route Trace Canvas Card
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
                    Text(
                        text = if (gpsTelemetry.routePoints.isNotEmpty()) {
                            "${gpsTelemetry.routePoints.size} pts"
                        } else {
                            "OFFLINE GPS"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, colors.divider, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    RouteTraceCanvas(
                        points = gpsTelemetry.routePoints,
                        isActive = isRunning,
                        animationsEnabled = animationsEnabled,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (gpsTelemetry.routePoints.isEmpty()) {
                        Text(
                            text = stringResource(R.string.gps_route_waiting),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.secondaryText,
                                fontSize = 12.sp
                            ),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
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
private fun LongestRunMiniBanner(
    session: StopwatchSession?,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) colors.accent.copy(alpha = 0.55f) else colors.divider
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.best_long_label),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.secondaryAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                )
            }
            Text(
                text = if (session != null && session.effectiveDistanceCm > 0L) {
                    "${TimeFormatter.formatCentimeterDistance(session.effectiveDistanceCm)} · ${
                        TimeFormatter.formatDurationCompact(session.elapsedTimeMs)
                    }"
                } else {
                    "—"
                },
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 20.sp,
                    letterSpacing = 0.9.sp,
                    fontFeatureSettings = "tnum",
                    color = colors.primaryText
                )
            )
        }
    }
}

@Composable
private fun CustomRunActiveBanner(
    targetMeters: Int,
    gpsEnabled: Boolean,
    isLocked: Boolean,
    onEditClick: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onEditClick)
            .testTag("custom_run_active_banner"),
        shape = RoundedCornerShape(14.dp),
        color = colors.accent.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.distance_custom_title, targetMeters),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 20.sp,
                            letterSpacing = 1.sp,
                            color = colors.primaryText
                        )
                    )
                    Text(
                        text = if (gpsEnabled) "1cm GPS + IMU Fusion · Target Alert" else "Manual Track Stopwatch Mode",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryAccent)
                    )
                }
            }
            if (!isLocked) {
                Text(
                    text = "EDIT",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RunModePickerSheet(
    currentDistance: SprintDistance,
    initialCustomMeters: Int,
    initialCustomGpsEnabled: Boolean,
    onSelectStandardDistance: (SprintDistance) -> Unit,
    onSelectCustomRun: (Int, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customInputText by remember { mutableStateOf(initialCustomMeters.toString()) }
    var customUseGps by remember { mutableStateOf(initialCustomGpsEnabled) }
    val parsedMeters = customInputText.toIntOrNull()?.coerceIn(1, 100_000)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        contentColor = colors.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.picker_sheet_title),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 28.sp,
                        letterSpacing = 1.4.sp,
                        color = colors.primaryText
                    )
                )
                Text(
                    text = stringResource(R.string.picker_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )
            }

            // Standard Sprints: 100M, 200M, 400M
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SprintDistance.sprintDistances.forEach { dist ->
                    val selected = currentDistance == dist
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectStandardDistance(dist) }
                            .testTag("picker_option_${dist.code.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.accent else colors.background,
                        border = BorderStroke(1.5.dp, if (selected) colors.accent else colors.divider)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = dist.code,
                                style = TextStyle(
                                    fontFamily = BebasNeueFontFamily,
                                    fontSize = 24.sp,
                                    letterSpacing = 1.sp,
                                    color = if (selected) {
                                        if (colors.isDark) colors.background else Color.White
                                    } else {
                                        colors.primaryText
                                    }
                                )
                            )
                            Text(
                                text = dist.description,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected) {
                                        (if (colors.isDark) colors.background else Color.White).copy(alpha = 0.85f)
                                    } else {
                                        colors.secondaryText
                                    },
                                    fontSize = 10.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Long Run 1cm GPS + IMU
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectStandardDistance(SprintDistance.LONG_RUN) }
                    .testTag("picker_option_long"),
                shape = RoundedCornerShape(16.dp),
                color = if (currentDistance == SprintDistance.LONG_RUN) {
                    colors.accent.copy(alpha = 0.14f)
                } else {
                    colors.background
                },
                border = BorderStroke(
                    1.5.dp,
                    if (currentDistance == SprintDistance.LONG_RUN) colors.accent else colors.divider
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "LONG RUN · 1CM ACCURACY",
                                style = TextStyle(
                                    fontFamily = BebasNeueFontFamily,
                                    fontSize = 21.sp,
                                    letterSpacing = 1.sp,
                                    color = colors.primaryText
                                )
                            )
                            Text(
                                text = "GPS + IMU 1-cm fusion, cadence, route & splits",
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                            )
                        }
                    }
                    if (currentDistance == SprintDistance.LONG_RUN) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            // Custom Target Distance Builder
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.background,
                border = BorderStroke(1.dp, colors.divider)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "CUSTOM TARGET DISTANCE",
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 21.sp,
                                letterSpacing = 1.sp,
                                color = colors.primaryText
                            )
                        )
                    }

                    // Quick custom distance presets
                    val presets = listOf(50, 60, 300, 800, 1500, 5000)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            val isPresetSelected = parsedMeters == preset
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { customInputText = preset.toString() },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isPresetSelected) colors.accent else colors.cardBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPresetSelected) colors.accent else colors.divider
                                )
                            ) {
                                Text(
                                    text = "${preset}m",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (isPresetSelected) {
                                            if (colors.isDark) colors.background else Color.White
                                        } else {
                                            colors.primaryText
                                        },
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customInputText,
                        onValueChange = { text ->
                            val digits = text.filter { it.isDigit() }.take(6)
                            customInputText = digits
                        },
                        label = { Text(stringResource(R.string.custom_meters_label)) },
                        placeholder = { Text(stringResource(R.string.custom_meters_placeholder)) },
                        suffix = { Text("metres") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.divider,
                            focusedLabelColor = colors.accent,
                            unfocusedLabelColor = colors.secondaryText,
                            focusedTextColor = colors.primaryText,
                            unfocusedTextColor = colors.primaryText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_meters_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { customUseGps = !customUseGps }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = stringResource(R.string.custom_gps_fusion_toggle),
                                style = MaterialTheme.typography.labelLarge.copy(color = colors.primaryText)
                            )
                            Text(
                                text = stringResource(R.string.custom_gps_fusion_desc),
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                            )
                        }
                        Switch(
                            checked = customUseGps,
                            onCheckedChange = { customUseGps = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (colors.isDark) colors.background else Color.White,
                                checkedTrackColor = colors.accent,
                                uncheckedThumbColor = colors.secondaryText,
                                uncheckedTrackColor = colors.cardBackground,
                                uncheckedBorderColor = colors.divider
                            )
                        )
                    }

                    Button(
                        onClick = {
                            val meters = (parsedMeters ?: initialCustomMeters).coerceIn(1, 100_000)
                            onSelectCustomRun(meters, customUseGps)
                        },
                        enabled = parsedMeters != null && parsedMeters >= 1,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = if (colors.isDark) colors.background else Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_custom_run_button")
                    ) {
                        Text(
                            text = stringResource(
                                R.string.action_set_custom_run,
                                parsedMeters ?: initialCustomMeters
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}


