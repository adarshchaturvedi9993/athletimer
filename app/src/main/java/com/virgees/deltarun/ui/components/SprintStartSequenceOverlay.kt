package com.virgees.deltarun.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.engine.StartSequencePhase
import com.virgees.deltarun.ui.theme.DeltaRunTrackAccent
import com.virgees.deltarun.ui.theme.EmeraldSuccess
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.MapHudBorder
import com.virgees.deltarun.ui.theme.MapHudGlassDarkStrong
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import java.util.Locale

@Composable
fun StartSequenceToggleChip(
    enabled: Boolean,
    marksPauseSec: Int,
    locked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    darkGlassStyle: Boolean = false
) {
    val colors = LocalDeltaRunColors.current
    val label = if (enabled) {
        stringResource(R.string.start_seq_chip_on_format, marksPauseSec)
    } else {
        stringResource(R.string.start_seq_chip_off)
    }
    val containerColor = when {
        darkGlassStyle && enabled -> DeltaRunTrackAccent.copy(alpha = 0.22f)
        darkGlassStyle -> MapHudGlassDarkStrong
        enabled -> colors.accent.copy(alpha = 0.14f)
        else -> colors.cardBackground
    }
    val borderColor = when {
        darkGlassStyle && enabled -> DeltaRunTrackAccent.copy(alpha = 0.85f)
        darkGlassStyle -> MapHudBorder
        enabled -> colors.accent.copy(alpha = 0.72f)
        else -> colors.hairline
    }
    val contentColor = when {
        darkGlassStyle -> Color.White
        enabled && colors.isDark -> colors.accent
        enabled -> colors.primaryText
        else -> colors.secondaryText
    }
    val iconColor = when {
        darkGlassStyle && enabled -> DeltaRunTrackAccent
        darkGlassStyle -> Color.White.copy(alpha = 0.8f)
        enabled -> colors.accent
        else -> colors.secondaryText
    }

    Surface(
        onClick = onToggle,
        enabled = !locked,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (enabled) 1.dp else 0.5.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("start_sequence_toggle_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = stringResource(R.string.start_seq_chip_desc),
                tint = iconColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = SoraFontFamily,
                    fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                    letterSpacing = 0.3.sp,
                    color = contentColor
                )
            )
        }
    }
}

@Composable
fun SprintStartSequenceOverlay(
    phase: StartSequencePhase,
    animationsEnabled: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleTheme: (() -> Unit)? = null
) {
    val isCountingDown = phase == StartSequencePhase.MARKS || phase == StartSequencePhase.SET
    BackHandler(enabled = isCountingDown) {
        onCancel()
    }

    AnimatedVisibility(
        visible = phase != StartSequencePhase.NONE,
        enter = fadeIn(tween(if (animationsEnabled) 140 else 0)) +
            scaleIn(initialScale = 0.94f, animationSpec = tween(if (animationsEnabled) 160 else 0)),
        exit = fadeOut(tween(if (animationsEnabled) 200 else 0)),
        modifier = modifier
    ) {
        val colors = LocalDeltaRunColors.current
        val isDark = colors.isDark
        val phaseTitle = when (phase) {
            StartSequencePhase.MARKS -> stringResource(R.string.start_seq_phase_marks)
            StartSequencePhase.SET -> stringResource(R.string.start_seq_phase_set)
            StartSequencePhase.GO -> stringResource(R.string.start_seq_phase_go)
            StartSequencePhase.NONE -> ""
        }
        val phaseTopLabel = when (phase) {
            StartSequencePhase.MARKS -> stringResource(R.string.start_seq_hint_marks)
            StartSequencePhase.SET -> stringResource(R.string.start_seq_phase_marks)
            StartSequencePhase.GO -> stringResource(R.string.start_seq_hint_go)
            StartSequencePhase.NONE -> ""
        }
        val ringAccent = when (phase) {
            StartSequencePhase.MARKS -> if (isDark) Color(0xFFDC354A) else colors.accent
            StartSequencePhase.SET -> if (isDark) Color(0xFFE53E54) else colors.warning
            StartSequencePhase.GO -> if (isDark) ReferenceEmeraldBright else EmeraldSuccess
            StartSequencePhase.NONE -> colors.accent
        }
        val headlineInk = when {
            phase == StartSequencePhase.GO -> ringAccent
            isDark -> Color(0xFFF3ECE0)
            else -> colors.primaryText
        }
        val subInk = if (isDark) ReferenceBodyMutedDark else colors.secondaryText

        val backdropBrush = if (isDark) {
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFF4A1320).copy(alpha = 0.96f),
                    Color(0xFF1F080F).copy(alpha = 0.96f),
                    Color(0xFF120408).copy(alpha = 0.97f)
                )
            )
        } else {
            Brush.radialGradient(
                colors = listOf(
                    colors.cardBackground.copy(alpha = 0.97f),
                    colors.background.copy(alpha = 0.96f),
                    colors.secondaryBackground.copy(alpha = 0.97f)
                )
            )
        }

        val pulseScale: Float
        val sweepRotation: Float
        if (animationsEnabled && phase != StartSequencePhase.NONE) {
            val transition = rememberInfiniteTransition(label = "start_seq_pulse")
            val scale by transition.animateFloat(
                initialValue = 0.97f,
                targetValue = 1.04f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = if (phase == StartSequencePhase.SET) 480 else 820,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "start_seq_ring_scale"
            )
            val rot by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "start_seq_ring_rot"
            )
            pulseScale = scale
            sweepRotation = rot
        } else {
            pulseScale = 1f
            sweepRotation = 0f
        }

        if (isCountingDown) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backdropBrush)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .testTag("start_sequence_overlay")
            ) {
                if (onToggleTheme != null) {
                    ReferenceCircularIconButton(
                        icon = Icons.Outlined.Contrast,
                        contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                        onClick = onToggleTheme,
                        visualSize = 42.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("start_sequence_theme_toggle")
                    )
                }

                // Centered sweeping crimson ring + ON YOUR MARKS / SET
                Box(
                    modifier = Modifier
                        .size(258.dp)
                        .align(Alignment.Center)
                        .scale(pulseScale),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 5.dp.toPx()
                        val inset = strokeW / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val center = Offset(size.width / 2f, size.height / 2f)

                        // Soft radial glow behind the ring
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ringAccent.copy(alpha = if (isDark) 0.22f else 0.14f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension / 2f
                            ),
                            radius = size.minDimension / 2f,
                            center = center
                        )

                        // Subtle base ring track
                        drawCircle(
                            color = (if (isDark) ReferenceModalBorderDark else colors.divider)
                                .copy(alpha = 0.65f),
                            radius = (size.minDimension - inset * 2f) / 2f,
                            center = center,
                            style = Stroke(width = strokeW)
                        )

                        // Sweeping crimson arc
                        val sweep = if (phase == StartSequencePhase.SET) 275f else 175f
                        rotate(degrees = sweepRotation, pivot = center) {
                            drawArc(
                                color = ringAccent,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = phaseTopLabel.uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                letterSpacing = 1.4.sp,
                                color = subInk
                            ),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = phaseTitle.uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (phase == StartSequencePhase.MARKS) 34.sp else 58.sp,
                                letterSpacing = 2.4.sp,
                                color = headlineInk
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("start_sequence_phase_text")
                        )
                    }
                }

                // Bottom clean CANCEL action matching reference
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onCancel)
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                        .testTag("start_sequence_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.start_seq_cancel_cta).uppercase(Locale.US),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 1.6.sp,
                            color = subInk
                        )
                    )
                }
            }
        } else if (phase == StartSequencePhase.GO) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .testTag("start_sequence_go_banner"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = if (isDark) ReferenceModalFillDark.copy(alpha = 0.94f) else colors.cardBackground.copy(alpha = 0.96f),
                    border = BorderStroke(2.dp, ringAccent),
                    modifier = Modifier.scale(pulseScale)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 46.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = phaseTitle.uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 60.sp,
                                letterSpacing = 4.sp,
                                color = ringAccent
                            ),
                            modifier = Modifier.testTag("start_sequence_phase_text")
                        )
                        Text(
                            text = phaseTopLabel.uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                letterSpacing = 1.2.sp,
                                color = subInk
                            )
                        )
                    }
                }
            }
        }
    }
}
