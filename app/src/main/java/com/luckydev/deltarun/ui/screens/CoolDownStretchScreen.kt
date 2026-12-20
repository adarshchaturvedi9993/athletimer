package com.luckydev.deltarun.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Contrast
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.components.ActiveSide
import com.luckydev.deltarun.ui.components.DeltaRunAtmosphericCanvas
import com.luckydev.deltarun.ui.components.ExerciseAnimType
import com.luckydev.deltarun.ui.components.ReferenceCircularIconButton
import com.luckydev.deltarun.ui.components.ReferenceCreamFill
import com.luckydev.deltarun.ui.components.ReferenceCreamInk
import com.luckydev.deltarun.ui.components.ReferenceCreamPillButton
import com.luckydev.deltarun.ui.components.ReferenceEmeraldBright
import com.luckydev.deltarun.ui.components.ReferenceInsetBorderDark
import com.luckydev.deltarun.ui.components.ReferenceModalBorderDark
import com.luckydev.deltarun.ui.components.ReferenceModalCard
import com.luckydev.deltarun.ui.components.ReferenceSecondaryPillButton
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import kotlinx.coroutines.delay

// 7 Post-Long-Run Cool-Down Exercises totaling exactly 600 seconds (10:00 minutes)
val LongRunCoolDownExercises = listOf(
    GuidedExercise(
        number = 1,
        animType = ExerciseAnimType.RECOVERY_WALK_BREATH,
        title = "SLOW WALK & BREATHING",
        targetArea = "HEART RATE COOLDOWN",
        simpleGuide = "Walk softly in place while lifting both arms overhead on an inhale and lowering them on a slow exhale.",
        tip = "Lowers your heart rate gradually so blood circulates smoothly.",
        durationSeconds = 90,
        switchSidesHalfway = false,
        defaultActiveSide = ActiveSide.BOTH,
        leftRightStartCue = "LEFT & RIGHT ARMS LIFT SLOWLY",
        voiceStartCue = "Cool down 1, Slow Walk and Breathing. Walk gently and lift both arms overhead as you inhale.",
        hasBreathingCue = true
    ),
    GuidedExercise(
        number = 2,
        animType = ExerciseAnimType.WALL_CALF_STRETCH,
        title = "WALL CALF STRETCH",
        targetArea = "CALVES & ACHILLES",
        simpleGuide = "Place both hands on the wall, step your right foot back with heel flat, and bend your left knee forward. Switch halfway.",
        tip = "Hold steady without bouncing.",
        durationSeconds = 80,
        switchSidesHalfway = true,
        defaultActiveSide = ActiveSide.RIGHT,
        leftRightStartCue = "RIGHT HEEL BACK · LEFT KNEE BENT",
        leftRightSwitchCue = "LEFT HEEL BACK · RIGHT KNEE BENT",
        voiceStartCue = "Cool down 2, Wall Calf Stretch. Place hands on the wall, step your right foot back flat, and bend your left knee.",
        voiceSwitchCue = "Switch legs! Step your left foot back with heel flat, and bend your right knee forward.",
        hasBreathingCue = true
    ),
    GuidedExercise(
        number = 3,
        animType = ExerciseAnimType.HIP_FLEXOR_LUNGE,
        title = "DEEP HIP FLEXOR LUNGE",
        targetArea = "HIP FLEXORS & PSOAS",
        simpleGuide = "Step your left foot forward and kneel softly onto your right knee. Tuck your pelvis gently, then switch legs halfway.",
        tip = "Relieves tight hips caused by long endurance strides.",
        durationSeconds = 80,
        switchSidesHalfway = true,
        defaultActiveSide = ActiveSide.RIGHT,
        leftRightStartCue = "RIGHT KNEE DOWN · LEFT FOOT FRONT",
        leftRightSwitchCue = "LEFT KNEE DOWN · RIGHT FOOT FRONT",
        voiceStartCue = "Cool down 3, Hip Flexor Lunge. Step your left foot forward and kneel softly onto your right knee.",
        voiceSwitchCue = "Switch sides! Bring your right foot forward and kneel softly onto your left knee.",
        hasBreathingCue = true
    ),
    GuidedExercise(
        number = 4,
        animType = ExerciseAnimType.HAMSTRING_HOLD,
        title = "STANDING HAMSTRING HOLD",
        targetArea = "HAMSTRINGS & BACK THIGH",
        simpleGuide = "Extend your right heel forward with toes lifted, hinge gently from your hips with a flat back. Switch to your left leg halfway.",
        tip = "Feel a gentle lengthening along the back of your thigh.",
        durationSeconds = 90,
        switchSidesHalfway = true,
        defaultActiveSide = ActiveSide.RIGHT,
        leftRightStartCue = "RIGHT HEEL FORWARD · HOLD",
        leftRightSwitchCue = "LEFT HEEL FORWARD · HOLD",
        voiceStartCue = "Cool down 4, Standing Hamstring Hold. Extend your right heel forward with toes up and hinge gently.",
        voiceSwitchCue = "Switch to your left leg! Extend your left heel forward and breathe smoothly.",
        hasBreathingCue = true
    ),
    GuidedExercise(
        number = 5,
        animType = ExerciseAnimType.STANDING_QUAD_HOLD,
        title = "RELAXED QUAD RELEASE",
        targetArea = "QUADS & KNEE TENDON",
        simpleGuide = "Balance on your left foot and hold your right ankle behind you with your right hand. Switch to your left foot halfway.",
        tip = "Relax your shoulders and keep both thighs aligned.",
        durationSeconds = 80,
        switchSidesHalfway = true,
        defaultActiveSide = ActiveSide.RIGHT,
        leftRightStartCue = "RIGHT FOOT · RIGHT HAND HOLD",
        leftRightSwitchCue = "LEFT FOOT · LEFT HAND HOLD",
        voiceStartCue = "Cool down 5, Relaxed Quad Release. Hold your right ankle behind you with your right hand.",
        voiceSwitchCue = "Switch to your left foot! Turn and hold your left ankle with your left hand.",
        hasBreathingCue = true
    ),
    GuidedExercise(
        number = 6,
        animType = ExerciseAnimType.FIGURE_FOUR_GLUTE,
        title = "FIGURE-4 GLUTE & IT-BAND",
        targetArea = "GLUTES & OUTER HIPS",
        simpleGuide = "Cross your right ankle over your left thigh and sit back slightly. Switch and cross your left ankle over your right thigh halfway.",
        tip = "Prevents tight glutes and runner's knee soreness.",
        durationSeconds = 90,
        switchSidesHalfway = true,
        defaultActiveSide = ActiveSide.RIGHT,
        leftRightStartCue = "RIGHT ANKLE OVER LEFT THIGH",
        leftRightSwitchCue = "LEFT ANKLE OVER RIGHT THIGH",
        voiceStartCue = "Cool down 6, Figure Four Stretch. Cross your right ankle over your left thigh and sit back slightly.",
        voiceSwitchCue = "Switch sides! Cross your left ankle over your right thigh and hold steady.",
        hasBreathingCue = true
    ),
    GuidedExercise(
        number = 7,
        animType = ExerciseAnimType.SPINE_ROLL_FOLD,
        title = "SPINE ROLL & SHOULDER DROP",
        targetArea = "SPINE, NECK & SHOULDERS",
        simpleGuide = "Soften both knees, tuck your chin, and let both arms hang heavy in a slow forward fold.",
        tip = "Take slow belly breaths, then roll up one vertebra at a time.",
        durationSeconds = 90,
        switchSidesHalfway = false,
        defaultActiveSide = ActiveSide.BOTH,
        leftRightStartCue = "BOTH ARMS RELAXED · SOFT KNEES",
        voiceStartCue = "Final stretch, Spine Roll and Shoulder Drop. Soften both knees and roll down slowly.",
        hasBreathingCue = true
    )
)

@Composable
fun CoolDownStretchScreen(
    animationsEnabled: Boolean,
    voiceCoachEnabled: Boolean,
    onToggleVoiceCoach: () -> Unit,
    onExerciseStartCue: (String) -> Unit,
    onExerciseSwitchCue: (String?) -> Unit,
    onExerciseCountdownTick: (Int) -> Unit,
    onCoachCompleteFanfare: (String) -> Unit,
    onStopVoiceCoach: () -> Unit,
    onUiClick: () -> Unit,
    onFinishCoolDown: () -> Unit,
    onSkipCoolDown: () -> Unit,
    onToggleTheme: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val completionCue = stringResource(R.string.voice_cooldown_complete)
    val state = rememberGuidedExerciseCoachState(LongRunCoolDownExercises)
    val exercise = state.exercise
    val emerald = if (colors.isDark) ReferenceEmeraldBright else colors.success
    val titleColor = if (colors.isDark) Color.White else colors.primaryText
    val pillTextOnEmerald = if (colors.isDark) ReferenceCreamInk else Color.White

    BackHandler {
        onStopVoiceCoach()
        onUiClick()
        onSkipCoolDown()
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopVoiceCoach()
        }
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
            if (exercise.switchSidesHalfway && remaining == state.halfwayPoint && state.manualSideOverride == null) {
                onExerciseSwitchCue(exercise.voiceSwitchCue)
            } else if (remaining in 1..10) {
                onExerciseCountdownTick(remaining)
            }
        }
        if (state.secondsLeft == 0 && state.isPlaying) {
            if (!state.moveNextOrComplete()) {
                onCoachCompleteFanfare(completionCue)
                onFinishCoolDown()
            }
        }
    }

    val rawFraction = (state.secondsLeft.toFloat() / exercise.durationSeconds.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val progressFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = if (animationsEnabled) 260 else 0),
        label = "cooldown_ring_progress"
    )

    val displaySeconds = "%02d:%02d".format(state.secondsLeft / 60, state.secondsLeft % 60)
    val sequenceGroups = buildCoolDownDisplayGroups(
        exercises = LongRunCoolDownExercises,
        currentIndex = state.currentIndex
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("cooldown_stretch_screen")
    ) {
        DeltaRunAtmosphericCanvas()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReferenceCircularIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = {
                        onStopVoiceCoach()
                        onUiClick()
                        onSkipCoolDown()
                    },
                    modifier = Modifier.testTag("cooldown_back_button")
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cooldown_header_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = emerald
                    ) {
                        Text(
                            text = stringResource(
                                R.string.cooldown_total_remaining,
                                state.totalRemainingFormatted
                            ).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SoraFontFamily,
                                color = pillTextOnEmerald,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                }

                if (onToggleTheme != null) {
                    ReferenceCircularIconButton(
                        icon = Icons.Outlined.Contrast,
                        contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                        onClick = {
                            onUiClick()
                            onToggleTheme()
                        },
                        modifier = Modifier.testTag("cooldown_theme_toggle_button")
                    )
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Progress Dots Indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LongRunCoolDownExercises.forEachIndexed { idx, _ ->
                    val isDone = idx < state.currentIndex
                    val isActive = idx == state.currentIndex
                    val dotColor = when {
                        isDone -> emerald
                        isActive -> if (colors.isDark) ReferenceCreamFill else colors.accent
                        else -> if (colors.isDark) Color(0xFF562837) else colors.divider
                    }
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (isActive) 24.dp else 7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main scrollable body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Centerpiece Breathing Timer Ring Card
                ReferenceModalCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cooldown_countdown_ring")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUiClick()
                                state.togglePlayPause()
                            }
                            .padding(vertical = 28.dp)
                    ) {
                        val trackColor = if (colors.isDark) Color(0xFF3E1C27) else colors.divider
                        val innerRingColor = if (colors.isDark) Color(0xFF6B4F58) else colors.hairline

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(184.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeOuter = 5.5.dp.toPx()
                                val inset = strokeOuter / 2f + 2.dp.toPx()
                                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                val topLeft = Offset(inset, inset)

                                drawCircle(
                                    color = trackColor,
                                    radius = arcSize.width / 2f,
                                    center = center,
                                    style = Stroke(width = strokeOuter)
                                )
                                drawArc(
                                    color = emerald,
                                    startAngle = -90f,
                                    sweepAngle = progressFraction * 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                                )
                                drawCircle(
                                    color = innerRingColor,
                                    radius = (arcSize.width / 2f) - 16.dp.toPx(),
                                    center = center,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.cooldown_breathe_in_cue),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = emerald,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                )
                                Text(
                                    text = displaySeconds,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = SoraFontFamily,
                                        color = titleColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 34.sp,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                                Text(
                                    text = stringResource(R.string.cooldown_exhale_relax_cue),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryText,
                                        letterSpacing = 0.8.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // Recovery Sequence Header
                Text(
                    text = stringResource(
                        R.string.cooldown_sequence_header_format,
                        LongRunCoolDownExercises.size
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (colors.isDark) Color(0xFFE7DCE0) else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    ),
                    modifier = Modifier.padding(top = 4.dp)
                )

                // Recovery Sequence Rows
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sequenceGroups.forEach { group ->
                        when (group) {
                            is CoolDownDisplayGroup.Single -> {
                                val idx = group.index
                                val item = group.exercise
                                val isDone = idx < state.currentIndex
                                val isActive = idx == state.currentIndex
                                val rowBorder = when {
                                    isActive -> emerald.copy(alpha = 0.75f)
                                    colors.isDark -> ReferenceModalBorderDark
                                    else -> colors.hairline
                                }
                                val rowFill = if (colors.isDark) Color(0xFF230E15) else colors.surfaceSubtle

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = rowFill,
                                    border = BorderStroke(if (isActive) 1.dp else 0.75.dp, rowBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            onUiClick()
                                            state.selectIndex(idx)
                                        }
                                        .testTag("cooldown_step_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${item.number}. ${item.title}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = if (isDone) colors.secondaryText else titleColor,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp,
                                                textDecoration = if (isDone) {
                                                    TextDecoration.LineThrough
                                                } else {
                                                    TextDecoration.None
                                                }
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp)
                                        )
                                        when {
                                            isDone -> {
                                                Surface(shape = CircleShape, color = emerald.copy(alpha = 0.85f)) {
                                                    Text(
                                                        text = stringResource(R.string.cooldown_badge_done),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = pillTextOnEmerald,
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.5.sp
                                                        ),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            isActive -> {
                                                Surface(shape = CircleShape, color = emerald) {
                                                    Text(
                                                        text = stringResource(R.string.cooldown_badge_active),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = pillTextOnEmerald,
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.5.sp
                                                        ),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            else -> {
                                                Text(
                                                    text = "%02d:%02d".format(
                                                        item.durationSeconds / 60,
                                                        item.durationSeconds % 60
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = SoraFontFamily,
                                                        color = colors.secondaryText,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            is CoolDownDisplayGroup.Paired -> {
                                val rowFill = if (colors.isDark) Color(0xFF230E15) else colors.surfaceSubtle
                                val rowBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = rowFill,
                                    border = BorderStroke(0.75.dp, rowBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${group.firstExercise.number}. ${group.firstExercise.title}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = titleColor,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.4.sp
                                            ),
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    onUiClick()
                                                    state.selectIndex(group.firstIndex)
                                                }
                                                .padding(vertical = 4.dp)
                                                .testTag("cooldown_step_${group.firstIndex}")
                                        )
                                        Text(
                                            text = "  ·  ",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = colors.secondaryText,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "${group.secondExercise.number}. ${group.secondExercise.title}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = titleColor,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.4.sp
                                            ),
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    onUiClick()
                                                    state.selectIndex(group.secondIndex)
                                                }
                                                .padding(vertical = 4.dp)
                                                .testTag("cooldown_step_${group.secondIndex}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Bottom Pinned Dual-Pill Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReferenceSecondaryPillButton(
                    text = stringResource(R.string.cooldown_skip_action),
                    onClick = {
                        onStopVoiceCoach()
                        onUiClick()
                        onSkipCoolDown()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cooldown_skip_button")
                )
                ReferenceCreamPillButton(
                    text = stringResource(R.string.cooldown_finish_action),
                    onClick = {
                        onStopVoiceCoach()
                        onUiClick()
                        onCoachCompleteFanfare(completionCue)
                        onFinishCoolDown()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cooldown_next_button")
                )
            }
        }
    }
}

private sealed interface CoolDownDisplayGroup {
    data class Single(val index: Int, val exercise: GuidedExercise) : CoolDownDisplayGroup
    data class Paired(
        val firstIndex: Int,
        val firstExercise: GuidedExercise,
        val secondIndex: Int,
        val secondExercise: GuidedExercise
    ) : CoolDownDisplayGroup
}

private fun buildCoolDownDisplayGroups(
    exercises: List<GuidedExercise>,
    currentIndex: Int
): List<CoolDownDisplayGroup> {
    val result = mutableListOf<CoolDownDisplayGroup>()
    var i = 0
    while (i < exercises.size) {
        val showIndividually = i <= currentIndex + 1
        if (showIndividually || i + 1 >= exercises.size || i + 1 <= currentIndex + 1) {
            result.add(CoolDownDisplayGroup.Single(i, exercises[i]))
            i += 1
        } else {
            result.add(
                CoolDownDisplayGroup.Paired(
                    firstIndex = i,
                    firstExercise = exercises[i],
                    secondIndex = i + 1,
                    secondExercise = exercises[i + 1]
                )
            )
            i += 2
        }
    }
    return result
}

