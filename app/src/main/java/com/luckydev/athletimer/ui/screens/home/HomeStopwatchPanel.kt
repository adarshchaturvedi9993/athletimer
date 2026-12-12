package com.luckydev.athletimer.ui.screens.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun StopwatchDial(
    uiState: StopwatchUiState,
    showCentiseconds: Boolean,
    animationsEnabled: Boolean
) {
    val colors = LocalAthletimerColors.current
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isPaused = uiState.status == StopwatchStatus.PAUSED
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED

    val shouldAnimate = isRunning && animationsEnabled
    val pulseAlpha: Float
    val sweepRotation: Float
    if (shouldAnimate) {
        val infiniteTransition = rememberInfiniteTransition(label = "dial_pulse")
        val animPulse by infiniteTransition.animateFloat(
            initialValue = 0.22f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
        val animSweep by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dial_sweep_rot"
        )
        pulseAlpha = animPulse
        sweepRotation = animSweep
    } else {
        pulseAlpha = 0.22f
        sweepRotation = 0f
    }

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

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = if (isRunning) 0.14f else 0.06f),
                            colors.cardBackground.copy(alpha = 0.35f),
                            androidx.compose.ui.graphics.Color.Transparent
                        ),
                        center = center,
                        radius = outerRadius
                    ),
                    radius = outerRadius,
                    center = center
                )

                if (isRunning && animationsEnabled) {
                    drawCircle(
                        color = colors.accent.copy(alpha = pulseAlpha * 0.25f),
                        radius = outerRadius + 7.dp.toPx(),
                        center = center,
                        style = Stroke(width = 4.dp.toPx())
                    )
                    drawArc(
                        color = colors.accent.copy(alpha = 0.65f),
                        startAngle = sweepRotation,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = Offset(center.x - outerRadius - 3.dp.toPx(), center.y - outerRadius - 3.dp.toPx()),
                        size = Size((outerRadius + 3.dp.toPx()) * 2f, (outerRadius + 3.dp.toPx()) * 2f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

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

                drawCircle(
                    color = colors.divider.copy(alpha = 0.65f),
                    radius = outerRadius + 3.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )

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
            text = stringResource(
                R.string.target_goal_chip_format,
                TimeFormatter.formatDurationCompact(targetMs),
                TimeFormatter.formatPace(targetPaceSecPerKm)
            ),
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (overBudget) colors.danger else colors.primaryText,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}
