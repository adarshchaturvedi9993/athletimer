package com.virgees.deltarun.ui.screens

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.components.DeltaRunAtmosphericCanvas
import com.virgees.deltarun.ui.components.ReferenceAmberBgDark
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceBadgeBgDark
import com.virgees.deltarun.ui.components.ReferenceBadgeBorderDark
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnTopDark
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import kotlinx.coroutines.delay
import java.util.Locale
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
    onToggleTheme: (() -> Unit)? = null,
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
        onToggleTheme = onToggleTheme,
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
    onToggleTheme: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val state = rememberGuidedExerciseCoachState(exercises)
    val exercise = state.exercise
    val halfwayPoint = state.halfwayPoint

    BackHandler {
        onStopVoiceCoach()
        onUiClick()
        onSkip()
    }

    DisposableEffect(Unit) {
        onDispose { onStopVoiceCoach() }
    }

    LaunchedEffect(state.currentIndex, state.isPlaying, state.lastAnnouncedIndex) {
        if (!state.isPlaying) return@LaunchedEffect

        if (state.lastAnnouncedIndex != state.currentIndex) {
            state.lastAnnouncedIndex = state.currentIndex
            onExerciseStartCue(exercise.voiceStartCue)
        }

        while (state.secondsLeft > 0 && state.isPlaying) {
            delay(1000L)
            if (!state.isPlaying) break
            val remaining = state.decrementSecond()
            if (exercise.switchSidesHalfway && remaining == halfwayPoint && state.manualSideOverride == null) {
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

    val baseCycleMs = if (isCoolDown) 4600f else 3200f
    val cycleDurationMs = (baseCycleMs / state.playbackSpeed.coerceIn(0.5f, 2.0f)).roundToInt()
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
        3.2f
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

    val primaryContentColor = if (colors.isDark) Color.White else Color.White
    val isInhale = sin(animPhase * 0.75f) >= 0f
    val ringAccent = if (isCoolDown) {
        if (colors.isDark) ReferenceEmeraldBright else colors.success
    } else {
        if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
    }
    val countdownRingColor by animateColorAsState(
        targetValue = if (state.secondsLeft in 1..3) ReferenceAmberSolid else ringAccent,
        animationSpec = tween(220),
        label = "countdown_color"
    )

    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val pillBg = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
    val pillBorder = if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline
    val amberFill = if (colors.isDark) ReferenceAmberBgDark else ReferenceAmberSolid.copy(alpha = 0.16f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(screenTag)
    ) {
        DeltaRunAtmosphericCanvas()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            val isCompactScreen = maxHeight < 680.dp || maxWidth < 360.dp
            val isLargeScreen = maxWidth >= 560.dp && maxHeight >= 800.dp

            val titleFontSp = if (isCompactScreen) 18.sp else if (isLargeScreen) 25.sp else 22.sp
            val guideFontSp = if (isCompactScreen) 11.5.sp else if (isLargeScreen) 14.sp else 12.5.sp
            val tipFontSp = if (isCompactScreen) 10.sp else 11.5.sp
            val ringSize = if (isCompactScreen) 50.dp else if (isLargeScreen) 66.dp else 58.dp
            val ringFontSp = if (isCompactScreen) 15.sp else if (isLargeScreen) 21.sp else 18.sp
            val controlHeight = if (isCompactScreen) 48.dp else 50.dp
            val outerPadH = if (isCompactScreen) 12.dp else 16.dp
            val outerGap = if (isCompactScreen) 6.dp else 9.dp

            val stepScrollState = rememberScrollState()
            LaunchedEffect(state.currentIndex) {
                val approxPx = (state.currentIndex * 76).coerceAtLeast(0)
                stepScrollState.animateScrollTo(approxPx)
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize()
                    .padding(horizontal = outerPadH, vertical = if (isCompactScreen) 6.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(outerGap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header matching 28_warmup_coach.png
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        ReferenceCircularIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            onClick = {
                                onStopVoiceCoach()
                                onUiClick()
                                onSkip()
                            },
                            visualSize = 40.dp,
                            modifier = Modifier.testTag("${tagPrefix}_back_button")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = if (isCoolDown) {
                                    (if (colors.isDark) ReferenceEmeraldBright else colors.success).copy(alpha = 0.18f)
                                } else {
                                    amberFill
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isCoolDown) {
                                        if (colors.isDark) ReferenceEmeraldBright else colors.success
                                    } else {
                                        (if (colors.isDark) ReferenceAmberSolid else colors.warning).copy(alpha = 0.7f)
                                    }
                                )
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.warmup_exercise_badge_format,
                                        exercise.number,
                                        exercises.size
                                    ),
                                    style = TextStyle(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.7.sp,
                                        color = if (colors.isDark) {
                                            if (isCoolDown) ReferenceEmeraldBright else ReferenceAmberSolid
                                        } else {
                                            if (isCoolDown) colors.success else ReferenceAmberInk
                                        }
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = headerTitle.uppercase(Locale.US),
                                    style = TextStyle(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isCompactScreen) 17.sp else 20.sp,
                                        letterSpacing = 0.6.sp,
                                        color = titleColor
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.totalRemainingFormatted,
                                    style = TextStyle(
                                        fontFamily = SoraFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        fontFeatureSettings = "tnum",
                                        color = mutedColor
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReferenceCircularIconButton(
                            icon = if (voiceCoachEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = stringResource(R.string.settings_voice_coach),
                            onClick = {
                                onUiClick()
                                onToggleVoiceCoach()
                            },
                            visualSize = 38.dp,
                            modifier = Modifier.testTag("${tagPrefix}_voice_toggle_button")
                        )

                        if (onToggleTheme != null) {
                            ReferenceCircularIconButton(
                                icon = Icons.Outlined.Contrast,
                                contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                                onClick = {
                                    onUiClick()
                                    onToggleTheme()
                                },
                                visualSize = 38.dp,
                                modifier = Modifier.testTag("${tagPrefix}_theme_toggle_button")
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = pillBg,
                            border = BorderStroke(1.dp, pillBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    onStopVoiceCoach()
                                    onUiClick()
                                    onSkip()
                                }
                                .testTag("${tagPrefix}_skip_button")
                        ) {
                            Text(
                                text = skipLabel.uppercase(Locale.US),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.7.sp,
                                    color = titleColor
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                // Sequence Timeline Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(stepScrollState),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    exercises.forEachIndexed { idx, item ->
                        val isDone = idx < state.currentIndex
                        val isCurrent = idx == state.currentIndex
                        val targetSegProgress = when {
                            isDone -> 1f
                            isCurrent -> (exercise.durationSeconds - state.secondsLeft).toFloat() /
                                exercise.durationSeconds.toFloat()
                            else -> 0f
                        }
                        val animatedSeg by animateFloatAsState(
                            targetValue = targetSegProgress.coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 350),
                            label = "seg_$idx"
                        )
                        val stepContentDesc = stringResource(
                            R.string.warmup_step_select_desc,
                            item.number,
                            item.title
                        )

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(role = Role.Button) {
                                    onStopVoiceCoach()
                                    onUiClick()
                                    state.selectIndex(idx)
                                }
                                .semantics { contentDescription = stepContentDesc }
                                .testTag("${tagPrefix}_step_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isCurrent -> if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent
                                    isDone -> if (colors.isDark) ReferenceEmeraldBright.copy(alpha = 0.22f) else colors.success.copy(alpha = 0.16f)
                                    else -> if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isCurrent -> if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
                                        isDone -> if (colors.isDark) ReferenceEmeraldBright.copy(alpha = 0.65f) else colors.success.copy(alpha = 0.55f)
                                        else -> if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                                    }
                                ),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = if (isCurrent) 12.dp else 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = if (colors.isDark) ReferenceEmeraldBright else colors.success,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isCurrent) {
                                            "${item.number}. ${item.title}"
                                        } else {
                                            "${item.number}"
                                        },
                                        style = TextStyle(
                                            fontFamily = RobotoCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            letterSpacing = 0.5.sp,
                                            color = when {
                                                isCurrent -> Color.White
                                                isDone -> if (colors.isDark) ReferenceEmeraldBright else colors.success
                                                else -> mutedColor
                                            }
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 18.dp, height = 4.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.3f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(animatedSeg)
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(ReferenceAmberSolid)
                                            )
                                        }
                                    }
                                }
                            }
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
}
