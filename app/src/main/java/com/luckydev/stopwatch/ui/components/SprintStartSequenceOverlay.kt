package com.luckydev.stopwatch.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.engine.StartSequencePhase
import com.luckydev.stopwatch.ui.theme.AthletimerTrackAccent
import com.luckydev.stopwatch.ui.theme.EmeraldSuccess
import com.luckydev.stopwatch.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.stopwatch.ui.theme.LocalAthletimerColors
import com.luckydev.stopwatch.ui.theme.MapHudBorder
import com.luckydev.stopwatch.ui.theme.MapHudGlassDarkStrong
import com.luckydev.stopwatch.ui.theme.PlusJakartaFontFamily

@Composable
fun StartSequenceToggleChip(
    enabled: Boolean,
    marksPauseSec: Int,
    locked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    darkGlassStyle: Boolean = false
) {
    val colors = LocalAthletimerColors.current
    val label = if (enabled) {
        stringResource(R.string.start_seq_chip_on_format, marksPauseSec)
    } else {
        stringResource(R.string.start_seq_chip_off)
    }
    val containerColor = when {
        darkGlassStyle && enabled -> AthletimerTrackAccent.copy(alpha = 0.22f)
        darkGlassStyle -> MapHudGlassDarkStrong
        enabled -> colors.accent.copy(alpha = 0.14f)
        else -> colors.cardBackground
    }
    val borderColor = when {
        darkGlassStyle && enabled -> AthletimerTrackAccent.copy(alpha = 0.85f)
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
        darkGlassStyle && enabled -> AthletimerTrackAccent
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
                    fontFamily = JetBrainsMonoFontFamily,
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
    modifier: Modifier = Modifier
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
        val colors = LocalAthletimerColors.current
        val phaseTitle = when (phase) {
            StartSequencePhase.MARKS -> stringResource(R.string.start_seq_phase_marks)
            StartSequencePhase.SET -> stringResource(R.string.start_seq_phase_set)
            StartSequencePhase.GO -> stringResource(R.string.start_seq_phase_go)
            StartSequencePhase.NONE -> ""
        }
        val phaseHint = when (phase) {
            StartSequencePhase.MARKS -> stringResource(R.string.start_seq_hint_marks)
            StartSequencePhase.SET -> stringResource(R.string.start_seq_hint_set)
            StartSequencePhase.GO -> stringResource(R.string.start_seq_hint_go)
            StartSequencePhase.NONE -> ""
        }
        val accentColor = when (phase) {
            StartSequencePhase.MARKS -> colors.accent
            StartSequencePhase.SET -> colors.warning
            StartSequencePhase.GO -> EmeraldSuccess
            StartSequencePhase.NONE -> colors.accent
        }

        val pulseScale = if (animationsEnabled && phase != StartSequencePhase.NONE) {
            val transition = rememberInfiniteTransition(label = "start_seq_pulse")
            val scale by transition.animateFloat(
                initialValue = 0.96f,
                targetValue = 1.06f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = if (phase == StartSequencePhase.SET) 420 else 750, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "start_seq_ring"
            )
            scale
        } else {
            1f
        }

        if (isCountingDown) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.86f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .navigationBarsPadding()
                    .testTag("start_sequence_overlay")
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(2.dp, accentColor),
                        modifier = Modifier
                            .size(220.dp)
                            .scale(pulseScale)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = phaseTitle,
                                style = TextStyle(
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 46.sp,
                                    letterSpacing = 3.sp,
                                    color = accentColor
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("start_sequence_phase_text")
                            )
                        }
                    }

                    Text(
                        text = phaseHint,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Medium
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("start_sequence_cancel_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.start_seq_cancel_cta),
                        style = TextStyle(
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            letterSpacing = 1.5.sp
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
                    shape = RoundedCornerShape(28.dp),
                    color = Color.Black.copy(alpha = 0.88f),
                    border = BorderStroke(2.dp, accentColor),
                    modifier = Modifier.scale(pulseScale)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 44.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = phaseTitle,
                            style = TextStyle(
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 58.sp,
                                letterSpacing = 4.sp,
                                color = accentColor
                            ),
                            modifier = Modifier.testTag("start_sequence_phase_text")
                        )
                        Text(
                            text = phaseHint,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        )
                    }
                }
            }
        }
    }
}
