package com.luckydev.stopwatch.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.ui.components.KineticExerciseCanvas
import com.luckydev.stopwatch.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.stopwatch.ui.theme.LocalAthletimerColors
import kotlin.math.abs

@Composable
internal fun ColumnScope.GuidedExerciseStageCard(
    state: GuidedExerciseCoachState,
    isCoolDown: Boolean,
    isCompactScreen: Boolean,
    ringAccent: Color,
    countdownRingColor: Color,
    primaryContentColor: Color,
    effectivePhase: Float,
    activeCameraYawDeg: Float,
    displayYawDeg: Int,
    isInhale: Boolean,
    tagPrefix: String,
    ringSize: Dp,
    ringFontSp: TextUnit,
    titleFontSp: TextUnit,
    guideFontSp: TextUnit,
    tipFontSp: TextUnit,
    onUiClick: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val exercise = state.exercise
    val isSwitchHalfway = state.isSwitchHalfway
    val isFinalCountdown = state.secondsLeft in 1..10

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = if (isSwitchHalfway) 1.5.dp else 0.5.dp,
            color = if (isSwitchHalfway) colors.secondaryAccent else colors.hairline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isCompactScreen) 10.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 6.dp else 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = ringAccent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = exercise.targetArea,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (colors.isDark) colors.accent else colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            fontSize = if (isCompactScreen) 9.5.sp else 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                if (isSwitchHalfway) {
                    Surface(
                        color = colors.secondaryAccent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.5.dp, colors.secondaryAccent.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = null,
                                tint = colors.secondaryAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.warmup_switch_sides),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactScreen) 9.5.sp else 10.5.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                } else if (exercise.hasBreathingCue) {
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Air,
                                contentDescription = null,
                                tint = colors.secondaryAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isInhale) {
                                    stringResource(R.string.breathe_inhale)
                                } else {
                                    stringResource(R.string.breathe_exhale)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Surface(
                color = if (isSwitchHalfway) {
                    colors.secondaryAccent.copy(alpha = 0.16f)
                } else {
                    colors.surfaceSubtle
                },
                shape = RoundedCornerShape(12.dp),
                border = if (isSwitchHalfway) {
                    BorderStroke(0.5.dp, colors.secondaryAccent.copy(alpha = 0.5f))
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_active_limb_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isSwitchHalfway) colors.secondaryAccent else colors.accent)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = state.activeLimbBannerText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            fontSize = if (isCompactScreen) 10.sp else 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceSubtle)
                    .border(0.5.dp, colors.hairline, RoundedCornerShape(18.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            state.orbitByDrag(dragAmount)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = Pair(exercise.animType, state.currentActiveSide),
                    transitionSpec = {
                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f)) togetherWith
                            (fadeOut(tween(150)) + scaleOut(targetScale = 0.94f))
                    },
                    label = "avatar_3d_stage",
                    modifier = Modifier.fillMaxSize()
                ) { (animType, side) ->
                    KineticExerciseCanvas(
                        type = animType,
                        phase = effectivePhase,
                        activeSide = side,
                        isCoolDown = isCoolDown,
                        bodyColor = colors.primaryText,
                        accentColor = colors.accent,
                        secondaryColor = colors.secondaryAccent,
                        guideColor = colors.divider,
                        showCalloutBadges = true,
                        cameraYawDeg = activeCameraYawDeg,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }

                Surface(
                    color = colors.background.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (!state.isPlaying) colors.secondaryText else ringAccent)
                        )
                        Text(
                            text = stringResource(
                                R.string.warmup_live_form_yaw_format,
                                stringResource(R.string.studio_live_form_label),
                                displayYawDeg
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = colors.primaryText.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                fontSize = 9.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp, start = 8.dp, end = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            onUiClick()
                            state.toggleAutoOrbit()
                        },
                        color = if (state.autoOrbit360) ringAccent else colors.background.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            0.5.dp,
                            if (state.autoOrbit360) ringAccent else colors.hairline
                        ),
                        modifier = Modifier.testTag("${tagPrefix}_camera_auto_360")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = if (state.autoOrbit360) primaryContentColor else ringAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.camera_orbit_auto),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (state.autoOrbit360) primaryContentColor else colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    val cameraPresets = listOf(
                        stringResource(R.string.camera_orbit_front) to 0f,
                        stringResource(R.string.camera_orbit_quarter) to 40f,
                        stringResource(R.string.camera_orbit_side) to 90f,
                        stringResource(R.string.camera_orbit_back) to 180f
                    )
                    cameraPresets.forEach { (presetLabel, yawTarget) ->
                        val isSelected = !state.autoOrbit360 &&
                            abs((((state.manualCameraYawDeg - yawTarget) % 360f) + 540f) % 360f - 180f) < 12f
                        Surface(
                            onClick = {
                                onUiClick()
                                state.setManualYaw(yawTarget)
                            },
                            color = if (isSelected) ringAccent else colors.background.copy(alpha = 0.80f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                0.5.dp,
                                if (isSelected) ringAccent else colors.hairline
                            )
                        ) {
                            Text(
                                text = presetLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isSelected) primaryContentColor else colors.primaryText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 9.5.sp
                                ),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                val targetFraction = state.secondsLeft.toFloat() / exercise.durationSeconds.toFloat()
                val animatedFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = tween(durationMillis = 360),
                    label = "countdown_ring"
                )
                Surface(
                    color = colors.background.copy(alpha = 0.84f),
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(ringSize)
                        .testTag("${tagPrefix}_countdown_ring")
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                            val strokeW = (if (isCompactScreen) 3.8 else 4.5).dp.toPx()
                            drawCircle(
                                color = colors.hairline,
                                style = Stroke(width = strokeW)
                            )
                            drawArc(
                                color = countdownRingColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedFraction,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.unit_seconds_format, state.secondsLeft),
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ringFontSp,
                                    fontFeatureSettings = "tnum",
                                    color = if (isFinalCountdown) countdownRingColor else colors.primaryText
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = exercise,
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically { it / 6 }) togetherWith fadeOut(tween(150))
                },
                label = "stretch_text"
            ) { item ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.warmup_step_title_format, item.number, item.title),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = titleFontSp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.simpleGuide,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.primaryText,
                            fontSize = guideFontSp,
                            lineHeight = (guideFontSp.value + 4.5f).sp
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.warmup_tip_format, item.tip),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.secondaryAccent,
                            fontSize = tipFontSp
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
