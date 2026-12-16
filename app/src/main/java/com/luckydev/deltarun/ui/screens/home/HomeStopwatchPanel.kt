package com.luckydev.deltarun.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun StopwatchDial(
    uiState: StopwatchUiState,
    showCentiseconds: Boolean,
    animationsEnabled: Boolean
) {
    val colors = LocalDeltaRunColors.current
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isPaused = uiState.status == StopwatchStatus.PAUSED
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED

    val targetRingAccent = when {
        isRunning -> colors.accent
        isPaused -> colors.warning
        isCompleted -> colors.accent
        else -> colors.hairline
    }
    val ringAccent by animateColorAsState(
        targetValue = targetRingAccent,
        animationSpec = tween(if (animationsEnabled) 220 else 0),
        label = "dial_ring_accent"
    )
    val runningHaloAlpha = if (isRunning && animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "dial_running_halo")
        val animAlpha by infiniteTransition.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.38f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dial_halo_alpha"
        )
        animAlpha
    } else {
        0f
    }

    val secondsFraction = ((uiState.elapsedMs % 60_000L) / 60_000f)
    val rawSweep = when {
        isCompleted -> 360f
        uiState.elapsedMs > 0L -> (secondsFraction * 360f).coerceAtLeast(3f)
        else -> 0f
    }
    val animatedSweep by animateFloatAsState(
        targetValue = rawSweep,
        animationSpec = tween(
            durationMillis = if (animationsEnabled && (isCompleted || uiState.elapsedMs == 0L)) 240 else 0
        ),
        label = "dial_sweep_angle"
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val dialDiameter = minOf(maxWidth * 0.84f, 286.dp).coerceAtLeast(208.dp)
        val dialScale = (dialDiameter / 286.dp).coerceIn(0.74f, 1.05f)
        val mainDigitsSp = (66f * dialScale).sp
        val centisecondsSp = (36f * dialScale).sp

        Box(
            modifier = Modifier.size(dialDiameter),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension / 2f - 8.dp.toPx()

                // Instrument dial disc
                drawCircle(
                    color = colors.cardBackground,
                    radius = outerRadius + 2.dp.toPx(),
                    center = center
                )

                // Hairline outer bezel
                drawCircle(
                    color = colors.hairline,
                    radius = outerRadius + 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Precision 60-second tick index
                for (i in 0 until 60) {
                    val angleRad = (i * 6.0 - 90.0) * (PI / 180.0)
                    val isCardinal = i % 15 == 0
                    val isMajor = i % 5 == 0
                    val tickLength = when {
                        isCardinal -> 11.dp.toPx()
                        isMajor -> 7.dp.toPx()
                        else -> 4.dp.toPx()
                    }
                    val rEnd = outerRadius - 3.dp.toPx()
                    val rStart = rEnd - tickLength
                    drawLine(
                        color = when {
                            isCardinal -> colors.primaryText.copy(alpha = 0.55f)
                            isMajor -> colors.secondaryText.copy(alpha = 0.48f)
                            else -> colors.divider.copy(alpha = 0.65f)
                        },
                        start = Offset(
                            center.x + (rStart * cos(angleRad)).toFloat(),
                            center.y + (rStart * sin(angleRad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (rEnd * cos(angleRad)).toFloat(),
                            center.y + (rEnd * sin(angleRad)).toFloat()
                        ),
                        strokeWidth = when {
                            isCardinal -> 2.dp.toPx()
                            isMajor -> 1.5.dp.toPx()
                            else -> 1.dp.toPx()
                        },
                        cap = StrokeCap.Round
                    )
                }

                val trackRadius = outerRadius - 19.dp.toPx()
                drawCircle(
                    color = colors.surfaceSubtle,
                    radius = trackRadius,
                    center = center,
                    style = Stroke(width = 5.dp.toPx())
                )

                val sweep = animatedSweep
                if (sweep > 0f) {
                    if (runningHaloAlpha > 0f) {
                        drawArc(
                            color = ringAccent.copy(alpha = runningHaloAlpha * 0.45f),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                            size = Size(trackRadius * 2f, trackRadius * 2f),
                            style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    drawArc(
                        color = ringAccent,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                        size = Size(trackRadius * 2f, trackRadius * 2f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    if (isRunning || isPaused) {
                        val tipAngleRad = (-90.0 + sweep) * (PI / 180.0)
                        val tipOffset = Offset(
                            center.x + (trackRadius * cos(tipAngleRad)).toFloat(),
                            center.y + (trackRadius * sin(tipAngleRad)).toFloat()
                        )
                        drawCircle(
                            color = ringAccent.copy(alpha = if (runningHaloAlpha > 0f) runningHaloAlpha else 0.25f),
                            radius = if (runningHaloAlpha > 0f) 8.5.dp.toPx() else 7.dp.toPx(),
                            center = tipOffset
                        )
                        drawCircle(
                            color = ringAccent,
                            radius = 3.5.dp.toPx(),
                            center = tipOffset
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = when {
                        uiState.selectedDistance == SprintDistance.CUSTOM && uiState.customTargetMeters > 0 ->
                            stringResource(R.string.distance_custom_title, uiState.customTargetMeters)
                        uiState.selectedDistance == SprintDistance.CUSTOM && uiState.customTargetTimeSeconds > 0 ->
                            stringResource(
                                R.string.distance_custom_time_title,
                                TimeFormatter.formatDurationCompact(uiState.customTargetTimeSeconds * 1000L)
                            )
                        else -> uiState.selectedDistance.title
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.secondaryText,
                        letterSpacing = 1.4.sp,
                        fontSize = (11.5f * dialScale).coerceIn(10f, 12.5f).sp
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
                            letterSpacing = 1.5.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.primaryText
                        ),
                        maxLines = 1
                    )
                    if (showCentiseconds) {
                        val centisecondsColor by animateColorAsState(
                            targetValue = if (isRunning || isCompleted) {
                                if (colors.isDark) colors.accent else colors.primaryText
                            } else {
                                colors.secondaryText
                            },
                            animationSpec = tween(if (animationsEnabled) 220 else 0),
                            label = "dial_centiseconds_color"
                        )
                        Text(
                            text = TimeFormatter.formatCentiseconds(uiState.elapsedMs),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = centisecondsSp,
                                lineHeight = (42f * dialScale).sp,
                                letterSpacing = 1.sp,
                                fontFeatureSettings = "tnum",
                                color = centisecondsColor
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = (6f * dialScale).dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                        targetReached = uiState.targetReached,
                        elapsedMs = uiState.elapsedMs,
                        isRunning = isRunning,
                        animationsEnabled = animationsEnabled
                    )
                }
            }
        }
    }
}

@Composable
private fun TargetGoalCompactChip(
    targetTimeSeconds: Int,
    targetPaceSecPerKm: Int,
    targetReached: Boolean,
    elapsedMs: Long,
    isRunning: Boolean,
    animationsEnabled: Boolean
) {
    val colors = LocalDeltaRunColors.current
    val targetMs = targetTimeSeconds * 1000L
    val overBudget = isRunning && targetPaceSecPerKm > 0 && elapsedMs > targetMs
    val tint by animateColorAsState(
        targetValue = when {
            targetReached -> colors.success
            overBudget -> colors.danger
            else -> colors.secondaryAccent
        },
        animationSpec = tween(if (animationsEnabled) 200 else 0),
        label = "target_goal_tint"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            targetReached -> colors.success
            overBudget -> colors.danger
            else -> colors.primaryText
        },
        animationSpec = tween(if (animationsEnabled) 200 else 0),
        label = "target_goal_text"
    )
    val chipText = when {
        targetReached -> stringResource(R.string.target_reached_badge)
        targetPaceSecPerKm > 0 -> stringResource(
            R.string.target_goal_chip_format,
            TimeFormatter.formatDurationCompact(targetMs),
            TimeFormatter.formatPace(targetPaceSecPerKm)
        )
        else -> stringResource(
            R.string.target_goal_time_only_chip_format,
            TimeFormatter.formatDurationCompact(targetMs)
        )
    }
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = chipText,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                fontFeatureSettings = "tnum",
                color = textColor
            ),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}
