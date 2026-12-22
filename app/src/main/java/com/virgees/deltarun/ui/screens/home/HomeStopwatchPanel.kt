package com.virgees.deltarun.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter
import java.util.Locale
import com.virgees.deltarun.ui.components.ReferenceDangerRed
import kotlin.math.abs

@Composable
internal fun StopwatchDial(
    uiState: StopwatchUiState,
    showCentiseconds: Boolean,
    animationsEnabled: Boolean,
    personalBestMs: Long? = null,
    latestSessionNumber: Int = 0,
    volumeHintEnabled: Boolean = true,
    onStartClick: (() -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val isRunning = uiState.status == StopwatchStatus.RUNNING
    val isPaused = uiState.status == StopwatchStatus.PAUSED
    val isCompleted = uiState.status == StopwatchStatus.COMPLETED
    val isCompletedPb = isCompleted && uiState.lastCompletedIsPersonalBest

    val cardBorderColor = when {
        isCompletedPb -> ReferenceAmber.copy(alpha = 0.9f)
        colors.isDark -> ReferenceModalBorderDark
        else -> colors.hairline
    }
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    val targetRingAccent = when {
        isCompletedPb -> ReferenceAmberSolid
        isRunning -> ReferenceDangerRed
        isPaused -> ReferenceAmberSolid
        isCompleted -> ReferencePrimaryBtnBorderDark
        colors.isDark -> ReferenceModalBorderDark
        else -> colors.hairline
    }
    val ringAccent by animateColorAsState(
        targetValue = targetRingAccent,
        animationSpec = tween(if (animationsEnabled) 220 else 0),
        label = "dial_ring_accent"
    )

    val runningPulse = if (isRunning && animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "dial_pulse")
        val animAlpha by infiniteTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dial_pulse_alpha"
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

    ReferenceModalCard(
        shape = RoundedCornerShape(28.dp),
        borderColor = cardBorderColor,
        borderWidth = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isCompletedPb) {
                Surface(
                    color = ReferenceAmberSolid,
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = stringResource(R.string.personal_best_badge),
                            tint = ReferenceAmberInk,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.personal_best_badge).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ReferenceAmberInk,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val dialDiameter = minOf(maxWidth * 0.88f, 256.dp).coerceAtLeast(200.dp)
                val dialScale = (dialDiameter / 256.dp).coerceIn(0.78f, 1.04f)
                val mainDigitsSp = (48f * dialScale).sp
                val centisecondsSp = (26f * dialScale).sp

                Box(
                    modifier = Modifier.size(dialDiameter),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val trackRadius = size.minDimension / 2f - 8.dp.toPx()
                        val trackStroke = if (isCompletedPb) 4.dp.toPx() else 2.2.dp.toPx()

                        drawCircle(
                            color = if (isCompletedPb) {
                                ReferenceAmberSolid
                            } else if (colors.isDark) {
                                Color.White.copy(alpha = 0.08f)
                            } else {
                                colors.hairline.copy(alpha = 0.55f)
                            },
                            radius = trackRadius,
                            center = center,
                            style = Stroke(width = trackStroke)
                        )

                        if (runningPulse > 0f) {
                            drawCircle(
                                color = ringAccent.copy(alpha = runningPulse * 0.25f),
                                radius = trackRadius + 4.dp.toPx(),
                                center = center,
                                style = Stroke(width = 6.dp.toPx())
                            )
                        }

                        if (!isCompletedPb && animatedSweep > 0f) {
                            drawArc(
                                color = ringAccent,
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                                size = Size(trackRadius * 2f, trackRadius * 2f),
                                style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.home_elapsed_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isPaused) ReferenceAmberSolid else mutedColor,
                                letterSpacing = 1.4.sp,
                                fontSize = 10.5.sp,
                                fontWeight = if (isPaused) FontWeight.Bold else FontWeight.Normal
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.testTag("stopwatch_display")
                        ) {
                            Text(
                                text = TimeFormatter.formatMainDigits(uiState.elapsedMs),
                                style = TextStyle(
                                    fontFamily = SoraFontFamily,
                                    fontSize = mainDigitsSp,
                                    fontWeight = FontWeight.Normal,
                                    lineHeight = (52f * dialScale).sp,
                                    letterSpacing = (-0.5).sp,
                                    fontFeatureSettings = "tnum",
                                    color = titleColor
                                ),
                                maxLines = 1
                            )
                            if (showCentiseconds) {
                                Text(
                                    text = TimeFormatter.formatCentiseconds(uiState.elapsedMs),
                                    style = TextStyle(
                                        fontFamily = SoraFontFamily,
                                        fontSize = centisecondsSp,
                                        fontWeight = FontWeight.Normal,
                                        lineHeight = (30f * dialScale).sp,
                                        fontFeatureSettings = "tnum",
                                        color = titleColor.copy(alpha = 0.9f)
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.padding(bottom = (4f * dialScale).dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        when {
                            isCompletedPb -> {
                                val distLabel = uiState.selectedDistance.code.uppercase()
                                val pbText = TimeFormatter.formatStopwatch(uiState.elapsedMs, showCentiseconds)
                                val pbTone = if (colors.isDark) ReferenceEmeraldBright else colors.success
                                Surface(
                                    color = if (colors.isDark) ReferenceInsetFillDark else colors.success.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                    border = BorderStroke(0.75.dp, pbTone.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_new_pb_badge_format, distLabel, pbText),
                                        style = TextStyle(
                                            fontFamily = SoraFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.5.sp,
                                            fontFeatureSettings = "tnum",
                                            color = pbTone
                                        ),
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            personalBestMs != null && personalBestMs > 0L -> {
                                PersonalBestBenchmarkChip(
                                    distanceCode = uiState.selectedDistance.code.uppercase(),
                                    personalBestMs = personalBestMs,
                                    elapsedMs = uiState.elapsedMs,
                                    isCompleted = isCompleted,
                                    showCentiseconds = showCentiseconds
                                )
                            }
                            isRunning || isPaused -> {
                                StatusPill(
                                    status = uiState.status,
                                    isPersonalBest = false,
                                    animationsEnabled = animationsEnabled
                                )
                            }
                        }
                    }
                }
            }

            when {
                isCompleted -> {
                    val footerText = if (latestSessionNumber > 0) {
                        stringResource(R.string.home_session_saved_format, latestSessionNumber)
                    } else {
                        stringResource(R.string.history_detail_on_device_badge)
                    }
                    Text(
                        text = footerText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedColor,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp,
                            fontSize = 10.5.sp
                        )
                    )
                }
                isPaused -> {
                    Text(
                        text = stringResource(R.string.home_tap_resume_hint),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontSize = 11.sp
                        )
                    )
                }
                isRunning && volumeHintEnabled -> {
                    Text(
                        text = stringResource(R.string.home_vol_stop_hint),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontSize = 11.sp
                        )
                    )
                }
                onStartClick != null -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.action_start),
                            onClick = onStartClick,
                            leadingIcon = Icons.Filled.PlayArrow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("start_button")
                        )
                        if (volumeHintEnabled) {
                            Text(
                                text = stringResource(R.string.home_vol_hint),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = mutedColor,
                                    letterSpacing = 0.9.sp,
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

@Composable
private fun PersonalBestBenchmarkChip(
    distanceCode: String,
    personalBestMs: Long,
    elapsedMs: Long,
    isCompleted: Boolean,
    showCentiseconds: Boolean
) {
    val colors = LocalDeltaRunColors.current
    val deltaMs = elapsedMs - personalBestMs
    val showDelta = (isCompleted && elapsedMs > 0L && deltaMs != 0L) ||
        (!isCompleted && elapsedMs > personalBestMs)

    val (labelText, textColor) = when {
        showDelta && deltaMs < 0L -> stringResource(
            R.string.stopwatch_delta_ahead_format,
            String.format(Locale.US, "%.2fs", abs(deltaMs) / 1000.0)
        ) to ReferenceEmeraldBright
        showDelta && deltaMs > 0L -> stringResource(
            R.string.stopwatch_delta_behind_format,
            String.format(Locale.US, "%.2fs", deltaMs / 1000.0)
        ) to colors.danger
        else -> "$distanceCode PB ${TimeFormatter.formatStopwatch(personalBestMs, showCentiseconds)}" to
            (if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText)
    }

    Surface(
        color = if (colors.isDark) Color.White.copy(alpha = 0.06f) else colors.surfaceSubtle,
        shape = CircleShape,
        border = BorderStroke(0.75.dp, if (colors.isDark) Color.White.copy(alpha = 0.12f) else colors.hairline),
        modifier = Modifier.testTag("stopwatch_pb_benchmark_chip")
    ) {
        Text(
            text = labelText,
            style = TextStyle(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 10.5.sp,
                fontFeatureSettings = "tnum",
                color = textColor
            ),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
        )
    }
}
