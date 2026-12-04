package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.domain.model.AppSettings
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.domain.model.StopwatchStatus
import com.example.ui.StopwatchUiState
import com.example.ui.VolumeBannerType
import com.example.ui.components.AthletimerMark
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors
import com.example.util.TimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    uiState: StopwatchUiState,
    settings: AppSettings,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    onSelectDistance: (SprintDistance, String) -> Unit,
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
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

            // B. Distance Selection Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SprintDistance.entries.forEach { distance ->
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

            Spacer(modifier = Modifier.height(18.dp))

            // C. Stopwatch Display Centrepiece
            StopwatchDial(
                uiState = uiState,
                showCentiseconds = settings.showCentiseconds,
                animationsEnabled = settings.animationsEnabled
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Volume-button action banner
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

            Spacer(modifier = Modifier.height(12.dp))
        }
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
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        fontSize = 26.sp,
                        letterSpacing = 1.sp,
                        color = if (isSelected) {
                            if (colors.isDark) colors.accent else colors.primaryText
                        } else {
                            colors.primaryText.copy(alpha = if (isLocked) 0.55f else 1f)
                        }
                    )
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "${distance.code} selected",
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                } else if (isLocked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked while running",
                        tint = colors.secondaryText.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Text(
                text = distance.description,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    letterSpacing = 0.2.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
        initialValue = 0.20f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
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
        val dialDiameter = minOf(maxWidth * 0.84f, 290.dp)

        Box(
            modifier = Modifier.size(dialDiameter),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension / 2f - 10.dp.toPx()

                // Pulsing halo while running
                if (isRunning && animationsEnabled) {
                    drawCircle(
                        color = colors.accent.copy(alpha = pulseAlpha * 0.24f),
                        radius = outerRadius + 7.dp.toPx(),
                        center = center,
                        style = Stroke(width = 6.dp.toPx())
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
                        color = if (isMajor) colors.secondaryText.copy(alpha = 0.55f) else colors.divider,
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Inner chronograph progress track
                val trackRadius = outerRadius - 16.dp.toPx()
                drawCircle(
                    color = colors.divider.copy(alpha = 0.55f),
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
                }
            }

            // Centre Numerals + Status
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = uiState.selectedDistance.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.secondaryAccent,
                        letterSpacing = 1.6.sp
                    )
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
                            fontSize = 66.sp,
                            lineHeight = 68.sp,
                            letterSpacing = 2.sp,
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
                                fontSize = 40.sp,
                                lineHeight = 46.sp,
                                letterSpacing = 1.5.sp,
                                fontFeatureSettings = "tnum",
                                color = if (isRunning || isCompleted) {
                                    if (colors.isDark) colors.accent else colors.primaryText
                                } else {
                                    colors.secondaryText
                                }
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 5.dp)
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

        if (isPersonalBest) {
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (status) {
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
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isHighlighted) colors.secondaryAccent else colors.secondaryText,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = timeText,
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 22.sp,
                    letterSpacing = 1.sp,
                    fontFeatureSettings = "tnum",
                    color = if (session != null) colors.primaryText else colors.secondaryText.copy(alpha = 0.65f)
                ),
                maxLines = 1
            )
        }
    }
}
