package com.luckydev.athletimer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun WarmUpStretchScreen(
    animationsEnabled: Boolean,
    voiceCoachEnabled: Boolean,
    onToggleVoiceCoach: () -> Unit,
    onExerciseStartCue: (String) -> Unit,
    onExerciseSwitchCue: (String?) -> Unit,
    onExerciseCountdownTick: (Int) -> Unit,
    onCoachCompleteFanfare: (String) -> Unit,
    onStopVoiceCoach: () -> Unit,
    onUiClick: () -> Unit,
    onFinishWarmUp: () -> Unit,
    onSkipWarmUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completionCue = stringResource(R.string.voice_warmup_complete)
    GuidedExerciseCoach(
        exercises = LongRunWarmUpExercises,
        headerTitle = stringResource(R.string.warmup_header_title),
        skipLabel = stringResource(R.string.warmup_skip_action),
        finishLabel = stringResource(R.string.warmup_start_run_action),
        completionVoiceCue = completionCue,
        headerIcon = Icons.Filled.SelfImprovement,
        isCoolDown = false,
        animationsEnabled = animationsEnabled,
        voiceCoachEnabled = voiceCoachEnabled,
        screenTag = "warmup_stretch_screen",
        tagPrefix = "warmup",
        onToggleVoiceCoach = onToggleVoiceCoach,
        onExerciseStartCue = onExerciseStartCue,
        onExerciseSwitchCue = onExerciseSwitchCue,
        onExerciseCountdownTick = onExerciseCountdownTick,
        onCoachCompleteFanfare = onCoachCompleteFanfare,
        onStopVoiceCoach = onStopVoiceCoach,
        onUiClick = onUiClick,
        onFinish = onFinishWarmUp,
        onSkip = onSkipWarmUp,
        modifier = modifier
    )
}

@Composable
fun GuidedExerciseCoach(
    exercises: List<GuidedExercise>,
    headerTitle: String,
    skipLabel: String,
    finishLabel: String,
    completionVoiceCue: String,
    headerIcon: ImageVector,
    isCoolDown: Boolean,
    animationsEnabled: Boolean,
    voiceCoachEnabled: Boolean,
    screenTag: String,
    tagPrefix: String,
    onToggleVoiceCoach: () -> Unit,
    onExerciseStartCue: (String) -> Unit,
    onExerciseSwitchCue: (String?) -> Unit,
    onExerciseCountdownTick: (Int) -> Unit,
    onCoachCompleteFanfare: (String) -> Unit,
    onStopVoiceCoach: () -> Unit,
    onUiClick: () -> Unit,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val state = rememberGuidedExerciseCoachState(exercises)
    val exercise = state.exercise
    val halfwayPoint = state.halfwayPoint

    BackHandler {
        onStopVoiceCoach()
        onUiClick()
        onSkip()
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopVoiceCoach()
        }
    }

    LaunchedEffect(state.currentIndex, state.isPlaying) {
        if (!state.isPlaying) return@LaunchedEffect

        if (state.lastAnnouncedIndex != state.currentIndex) {
            state.lastAnnouncedIndex = state.currentIndex
            onExerciseStartCue(exercise.voiceStartCue)
        }

        while (state.secondsLeft > 0 && state.isPlaying) {
            delay(1000L)
            if (!state.isPlaying) break
            val remaining = state.decrementSecond()
            if (exercise.switchSidesHalfway && remaining == halfwayPoint) {
                onExerciseSwitchCue(exercise.voiceSwitchCue)
            } else if (remaining in 1..10) {
                onExerciseCountdownTick(remaining)
            }
        }
        if (state.secondsLeft == 0 && state.isPlaying) {
            if (!state.moveNextOrComplete()) {
                onCoachCompleteFanfare(completionVoiceCue)
                onFinish()
            }
        }
    }

    val cycleDurationMs = if (isCoolDown) 3400 else 2100
    val animPhase: Float = if (animationsEnabled && state.isPlaying) {
        val stretchTransition = rememberInfiniteTransition(label = "stretch_anim")
        val anim by stretchTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = cycleDurationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "stretch_phase"
        )
        anim
    } else {
        0.9f
    }
    val orbitDegAnim: Float = if (state.autoOrbit360 && animationsEnabled) {
        val orbitTransition = rememberInfiniteTransition(label = "orbit_anim")
        val anim by orbitTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_360"
        )
        anim
    } else {
        state.manualCameraYawDeg
    }
    val animatedManualYaw by animateFloatAsState(
        targetValue = state.manualCameraYawDeg,
        animationSpec = tween(durationMillis = 160),
        label = "manual_yaw"
    )
    val activeCameraYawDeg = if (state.autoOrbit360 && animationsEnabled) {
        orbitDegAnim
    } else {
        animatedManualYaw
    }
    val displayYawDeg = (((activeCameraYawDeg % 360f) + 360f) % 360f).roundToInt()

    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val isInhale = sin(animPhase * 0.75f) >= 0f
    val ringAccent = if (isCoolDown) colors.secondaryAccent else colors.accent
    val countdownRingColor by animateColorAsState(
        targetValue = if (state.secondsLeft in 1..3) colors.accent else ringAccent,
        animationSpec = tween(220),
        label = "countdown_color"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.background,
                        colors.secondaryBackground.copy(alpha = 0.85f),
                        colors.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag(screenTag),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactScreen = maxHeight < 680.dp || maxWidth < 360.dp
        val isLargeScreen = maxWidth >= 560.dp && maxHeight >= 800.dp

        val headerFontSp = if (isCompactScreen) 19.sp else if (isLargeScreen) 25.sp else 22.sp
        val titleFontSp = if (isCompactScreen) 23.sp else if (isLargeScreen) 31.sp else 27.sp
        val guideFontSp = if (isCompactScreen) 12.5.sp else if (isLargeScreen) 15.sp else 13.5.sp
        val tipFontSp = if (isCompactScreen) 11.sp else 12.sp
        val ringSize = if (isCompactScreen) 54.dp else if (isLargeScreen) 72.dp else 64.dp
        val ringFontSp = if (isCompactScreen) 19.sp else if (isLargeScreen) 25.sp else 22.sp
        val controlHeight = if (isCompactScreen) 48.dp else 54.dp
        val outerPadH = if (isCompactScreen) 12.dp else 18.dp
        val outerGap = if (isCompactScreen) 7.dp else 10.dp

        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(horizontal = outerPadH, vertical = if (isCompactScreen) 6.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(outerGap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = ringAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ringAccent.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = ringAccent,
                            modifier = Modifier
                                .padding(if (isCompactScreen) 6.dp else 8.dp)
                                .size(if (isCompactScreen) 18.dp else 22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = headerTitle,
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = headerFontSp,
                                letterSpacing = 1.4.sp,
                                color = colors.primaryText
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.warmup_step_counter,
                                    exercise.number,
                                    exercises.size
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactScreen) 10.sp else 11.sp
                                )
                            )
                            if (isCoolDown) {
                                Text(
                                    text = stringResource(
                                        R.string.warmup_cooldown_remaining_dot_format,
                                        stringResource(R.string.cooldown_total_remaining, state.totalRemainingFormatted)
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryText,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = if (isCompactScreen) 10.sp else 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            onUiClick()
                            onToggleVoiceCoach()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("${tagPrefix}_voice_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (voiceCoachEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = stringResource(R.string.settings_voice_coach),
                            tint = if (voiceCoachEnabled) ringAccent else colors.secondaryText
                        )
                    }

                    TextButton(
                        onClick = {
                            onStopVoiceCoach()
                            onUiClick()
                            onSkip()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("${tagPrefix}_skip_button")
                    ) {
                        Text(
                            text = skipLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.secondaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompactScreen) 12.sp else 13.sp
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                exercises.forEachIndexed { idx, _ ->
                    val targetSegProgress = when {
                        idx < state.currentIndex -> 1f
                        idx == state.currentIndex -> (exercise.durationSeconds - state.secondsLeft).toFloat() /
                            exercise.durationSeconds.toFloat()
                        else -> 0f
                    }
                    val animatedSeg by animateFloatAsState(
                        targetValue = targetSegProgress.coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 350),
                        label = "seg_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isCompactScreen) 5.dp else 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.divider)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedSeg)
                                .height(if (isCompactScreen) 5.dp else 6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(ringAccent, colors.accent)
                                    )
                                )
                        )
                    }
                }
            }

            GuidedExerciseStageCard(
                state = state,
                isCoolDown = isCoolDown,
                isCompactScreen = isCompactScreen,
                ringAccent = ringAccent,
                countdownRingColor = countdownRingColor,
                primaryContentColor = primaryContentColor,
                effectivePhase = animPhase,
                activeCameraYawDeg = activeCameraYawDeg,
                displayYawDeg = displayYawDeg,
                isInhale = isInhale,
                tagPrefix = tagPrefix,
                ringSize = ringSize,
                ringFontSp = ringFontSp,
                titleFontSp = titleFontSp,
                guideFontSp = guideFontSp,
                tipFontSp = tipFontSp,
                onUiClick = onUiClick
            )

            GuidedExercisePlayerControls(
                state = state,
                finishLabel = finishLabel,
                completionVoiceCue = completionVoiceCue,
                ringAccent = ringAccent,
                primaryContentColor = primaryContentColor,
                isCompactScreen = isCompactScreen,
                controlHeight = controlHeight,
                tagPrefix = tagPrefix,
                onStopVoiceCoach = onStopVoiceCoach,
                onUiClick = onUiClick,
                onCoachCompleteFanfare = onCoachCompleteFanfare,
                onFinish = onFinish
            )
        }
    }
}
