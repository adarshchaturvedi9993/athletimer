package com.luckydev.athletimer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.components.ActiveSide
import com.luckydev.athletimer.ui.components.ExerciseAnimType
import com.luckydev.athletimer.ui.components.KineticExerciseCanvas
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

data class GuidedExercise(
    val number: Int,
    val animType: ExerciseAnimType,
    val title: String,
    val targetArea: String,
    val simpleGuide: String,
    val tip: String,
    val durationSeconds: Int,
    val switchSidesHalfway: Boolean,
    val defaultActiveSide: ActiveSide = ActiveSide.RIGHT,
    val leftRightStartCue: String,
    val leftRightSwitchCue: String? = null,
    val voiceStartCue: String,
    val voiceSwitchCue: String? = null,
    val hasBreathingCue: Boolean = false
)

val LongRunWarmUpExercises = listOf(
    GuidedExercise(
        number = 1,
        animType = ExerciseAnimType.LEG_SWINGS,
        title = "LEG SWINGS",
        targetArea = "HIPS & HAMSTRINGS",
        simpleGuide = "Hold support with your left hand and swing your right leg smoothly, then turn and swing your left leg.",
        tip = "Keep your chest tall and let your leg swing loosely.",
        durationSeconds = 30,
        switchSidesHalfway = true,
        defaultActiveSide = ActiveSide.RIGHT,
        leftRightStartCue = "RIGHT LEG SWING · LEFT HAND HOLD",
        leftRightSwitchCue = "LEFT LEG SWING · RIGHT HAND HOLD",
        voiceStartCue = "Exercise 1, Leg Swings. Hold support with your left hand, and swing your right leg forward and back.",
        voiceSwitchCue = "Switch sides! Turn and hold with your right hand, and swing your left leg."
    ),
    GuidedExercise(
        number = 2,
        animType = ExerciseAnimType.QUAD_STRETCH,
        title = "QUAD STRETCH",
        targetArea = "FRONT THIGHS & KNEES",
        simpleGuide = "Stand on your left foot and hold your right ankle with your right hand. Switch to your left foot halfway.",
        tip = "Keep both knees close together without leaning forward.",
        durationSeconds = 30,
        switchSidesHalfway = true,
        defaultActiveSide = ActiveSide.RIGHT,
        leftRightStartCue = "RIGHT FOOT · RIGHT HAND HOLD",
        leftRightSwitchCue = "LEFT FOOT · LEFT HAND HOLD",
        voiceStartCue = "Exercise 2, Quad Stretch. Balance on your left leg and hold your right ankle with your right hand.",
        voiceSwitchCue = "Switch to your left foot! Hold your left ankle with your left hand."
    ),
    GuidedExercise(
        number = 3,
        animType = ExerciseAnimType.CALF_RAISES,
        title = "CALF & ANKLE RAISES",
        targetArea = "CALVES & ACHILLES",
        simpleGuide = "Rise slowly onto both tiptoes, pause 1 second at the top, then lower both heels gently back down.",
        tip = "Strengthens calves and ankles before your long run.",
        durationSeconds = 30,
        switchSidesHalfway = false,
        defaultActiveSide = ActiveSide.BOTH,
        leftRightStartCue = "LEFT & RIGHT HEELS UP TOGETHER",
        voiceStartCue = "Exercise 3, Calf Raises. Rise onto both tiptoes slowly, pause at the top, and lower your heels."
    ),
    GuidedExercise(
        number = 4,
        animType = ExerciseAnimType.HAMSTRING_SWEEP,
        title = "HAMSTRING SWEEP",
        targetArea = "BACK LEGS & LOWER BACK",
        simpleGuide = "Place your right heel ahead with toes lifted and sweep both hands down. Switch to your left heel halfway.",
        tip = "Move smoothly with each breath without bouncing.",
        durationSeconds = 30,
        switchSidesHalfway = true,
        defaultActiveSide = ActiveSide.RIGHT,
        leftRightStartCue = "RIGHT HEEL FORWARD · SWEEP",
        leftRightSwitchCue = "LEFT HEEL FORWARD · SWEEP",
        voiceStartCue = "Exercise 4, Hamstring Sweep. Step your right heel forward with toes lifted, and sweep down gently.",
        voiceSwitchCue = "Switch to your left heel! Extend your left heel forward and sweep both hands down."
    ),
    GuidedExercise(
        number = 5,
        animType = ExerciseAnimType.HIGH_KNEE_MARCH,
        title = "HIGH-KNEE MARCH",
        targetArea = "HEART RATE & JOINTS",
        simpleGuide = "Lift your left knee with your right arm, then alternate to your right knee with your left arm in rhythm.",
        tip = "Primes your stride cadence so the first kilometre feels effortless.",
        durationSeconds = 30,
        switchSidesHalfway = false,
        defaultActiveSide = ActiveSide.ALTERNATING,
        leftRightStartCue = "ALTERNATE LEFT & RIGHT KNEE",
        voiceStartCue = "Exercise 5, High Knee March. Lift left knee with right arm, then right knee with left arm."
    )
)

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
    var currentIndex by remember { mutableIntStateOf(0) }
    val exercise = exercises[currentIndex]
    var secondsLeft by remember(currentIndex) { mutableIntStateOf(exercise.durationSeconds) }
    var isPlaying by remember { mutableStateOf(true) }
    var lastAnnouncedIndex by remember { mutableIntStateOf(-1) }
    var autoOrbit360 by remember { mutableStateOf(false) }
    var manualCameraYawDeg by remember { mutableFloatStateOf(40f) }
    val halfwayPoint = exercise.durationSeconds / 2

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

    LaunchedEffect(currentIndex, isPlaying) {
        if (!isPlaying) return@LaunchedEffect

        if (lastAnnouncedIndex != currentIndex) {
            lastAnnouncedIndex = currentIndex
            onExerciseStartCue(exercise.voiceStartCue)
        }

        while (secondsLeft > 0 && isPlaying) {
            delay(1000L)
            if (!isPlaying) break
            secondsLeft -= 1
            if (exercise.switchSidesHalfway && secondsLeft == halfwayPoint) {
                onExerciseSwitchCue(exercise.voiceSwitchCue)
            } else if (secondsLeft in 1..10) {
                onExerciseCountdownTick(secondsLeft)
            }
        }
        if (secondsLeft == 0 && isPlaying) {
            if (currentIndex < exercises.lastIndex) {
                currentIndex += 1
            } else {
                onCoachCompleteFanfare(completionVoiceCue)
                onFinish()
            }
        }
    }

    val cycleDurationMs = if (isCoolDown) 3400 else 2100
    val animPhase: Float = if (animationsEnabled && isPlaying) {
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
    val orbitDegAnim: Float = if (autoOrbit360 && animationsEnabled) {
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
        manualCameraYawDeg
    }
    val animatedManualYaw by animateFloatAsState(
        targetValue = manualCameraYawDeg,
        animationSpec = tween(durationMillis = 160),
        label = "manual_yaw"
    )
    val activeCameraYawDeg = if (autoOrbit360 && animationsEnabled) {
        orbitDegAnim
    } else {
        animatedManualYaw
    }
    val displayYawDeg = (((activeCameraYawDeg % 360f) + 360f) % 360f).roundToInt()
    val effectivePhase = animPhase

    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val isSwitchHalfway = exercise.switchSidesHalfway && secondsLeft in 1..halfwayPoint
    val currentActiveSide = when {
        exercise.switchSidesHalfway && isSwitchHalfway -> ActiveSide.LEFT
        else -> exercise.defaultActiveSide
    }
    val activeLimbBannerText = if (isSwitchHalfway && !exercise.leftRightSwitchCue.isNullOrBlank()) {
        exercise.leftRightSwitchCue
    } else {
        exercise.leftRightStartCue
    }

    val remainingTotalSeconds = secondsLeft + exercises.drop(currentIndex + 1).sumOf { it.durationSeconds }
    val totalMins = remainingTotalSeconds / 60
    val totalSecs = remainingTotalSeconds % 60
    val totalRemainingFormatted = "%d:%02d".format(totalMins, totalSecs)

    val isInhale = sin(effectivePhase * 0.75f) >= 0f
    val ringAccent = if (isCoolDown) colors.secondaryAccent else colors.accent
    val isFinalCountdown = secondsLeft in 1..10
    val countdownRingColor by animateColorAsState(
        targetValue = if (secondsLeft in 1..3) colors.accent else ringAccent,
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
            // Top bar with Voice Coach toggle + Skip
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
                                        stringResource(R.string.cooldown_total_remaining, totalRemainingFormatted)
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

            // Segmented Step Progress Bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                exercises.forEachIndexed { idx, _ ->
                    val targetSegProgress = when {
                        idx < currentIndex -> 1f
                        idx == currentIndex -> (exercise.durationSeconds - secondsLeft).toFloat() /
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

            // Animated 3D Human Avatar Coach Card (zero scroll)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(22.dp),
                color = colors.cardBackground,
                border = BorderStroke(
                    width = if (isSwitchHalfway) 2.dp else 1.5.dp,
                    color = if (isSwitchHalfway) colors.secondaryAccent else ringAccent.copy(alpha = 0.45f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colors.maroonSurface.copy(alpha = if (colors.isDark) 0.28f else 0.05f),
                                    Color.Transparent,
                                    colors.secondaryBackground.copy(alpha = 0.32f)
                                )
                            )
                        )
                        .padding(if (isCompactScreen) 10.dp else 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 6.dp else 9.dp)
                ) {
                    // Target Muscle Badge + Breathing/Switch Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = ringAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ringAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = exercise.targetArea,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (colors.isDark) colors.accent else colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    fontSize = if (isCompactScreen) 9.5.sp else 11.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        if (isSwitchHalfway) {
                            Surface(
                                color = colors.secondaryAccent.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.secondaryAccent)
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
                                color = colors.secondaryBackground,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.divider)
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

                    // Active Left / Right Limb Guidance Banner
                    Surface(
                        color = if (isSwitchHalfway) {
                            colors.secondaryAccent.copy(alpha = 0.16f)
                        } else {
                            ringAccent.copy(alpha = 0.11f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSwitchHalfway) colors.secondaryAccent.copy(alpha = 0.6f) else ringAccent.copy(alpha = 0.35f)
                        ),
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
                                text = activeLimbBannerText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (colors.isDark) colors.primaryText else colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    fontSize = if (isCompactScreen) 10.sp else 11.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Full-Stage Real-Time 360° 3D Human Avatar Animation (Drag to orbit 360°)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        colors.secondaryBackground.copy(alpha = 0.65f),
                                        colors.background.copy(alpha = 0.45f)
                                    )
                                )
                            )
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    autoOrbit360 = false
                                    manualCameraYawDeg += dragAmount * 0.65f
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = Pair(exercise.animType, currentActiveSide),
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

                        // Subtle Live Studio Trainer + 360° Angle Indicator in Top-Left corner
                        Surface(
                            color = colors.background.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.55f)),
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
                                        .background(if (!isPlaying) colors.secondaryText else ringAccent)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.warmup_live_form_yaw_format,
                                        stringResource(R.string.studio_live_form_label),
                                        displayYawDeg
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.primaryText.copy(alpha = 0.88f),
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp,
                                        fontSize = 9.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        // Interactive 360° Camera Orbit Preset Strip at Bottom-Center of Stage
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
                                    autoOrbit360 = !autoOrbit360
                                },
                                color = if (autoOrbit360) ringAccent else colors.background.copy(alpha = 0.80f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(
                                    1.dp,
                                    if (autoOrbit360) ringAccent else colors.divider.copy(alpha = 0.7f)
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
                                        tint = if (autoOrbit360) primaryContentColor else ringAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.camera_orbit_auto),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (autoOrbit360) primaryContentColor else colors.primaryText,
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
                                val isSelected = !autoOrbit360 &&
                                    kotlin.math.abs((((manualCameraYawDeg - yawTarget) % 360f) + 540f) % 360f - 180f) < 12f
                                Surface(
                                    onClick = {
                                        onUiClick()
                                        autoOrbit360 = false
                                        manualCameraYawDeg = yawTarget
                                    },
                                    color = if (isSelected) ringAccent else colors.background.copy(alpha = 0.76f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) ringAccent else colors.divider.copy(alpha = 0.65f)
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

                        // Countdown Timer Ring in Top-Right corner
                        val targetFraction = secondsLeft.toFloat() / exercise.durationSeconds.toFloat()
                        val animatedFraction by animateFloatAsState(
                            targetValue = targetFraction,
                            animationSpec = tween(durationMillis = 360),
                            label = "countdown_ring"
                        )
                        Surface(
                            color = colors.background.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(50),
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
                                        color = colors.divider,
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
                                        text = stringResource(R.string.unit_seconds_format, secondsLeft),
                                        style = TextStyle(
                                            fontFamily = BebasNeueFontFamily,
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

                    // Screen-size adaptive instruction text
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
                                style = TextStyle(
                                    fontFamily = BebasNeueFontFamily,
                                    fontSize = titleFontSp,
                                    letterSpacing = 1.2.sp,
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

            // Bottom Navigation & Timer Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (currentIndex > 0) {
                            onStopVoiceCoach()
                            onUiClick()
                            currentIndex -= 1
                        }
                    },
                    enabled = currentIndex > 0,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.divider),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(controlHeight)
                        .testTag("${tagPrefix}_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.warmup_prev_action),
                        tint = if (currentIndex > 0) colors.primaryText else colors.secondaryText.copy(alpha = 0.4f)
                    )
                }

                OutlinedButton(
                    onClick = {
                        onUiClick()
                        val nextPlaying = !isPlaying
                        isPlaying = nextPlaying
                        if (!nextPlaying) {
                            onStopVoiceCoach()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, ringAccent.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(controlHeight)
                        .testTag("${tagPrefix}_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = ringAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_resume),
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactScreen) 12.sp else 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val isLast = currentIndex == exercises.lastIndex
                Button(
                    onClick = {
                        onStopVoiceCoach()
                        if (!isLast) {
                            currentIndex += 1
                        } else {
                            onCoachCompleteFanfare(completionVoiceCue)
                            onFinish()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1.28f)
                        .height(controlHeight)
                        .testTag("${tagPrefix}_next_button")
                ) {
                    Text(
                        text = if (isLast) finishLabel else stringResource(R.string.warmup_next_action),
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactScreen) 12.sp else 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = if (isLast) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
