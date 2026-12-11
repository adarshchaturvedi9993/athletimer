package com.luckydev.athletimer.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Spa
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.components.ActiveSide
import com.luckydev.athletimer.ui.components.ExerciseAnimType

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
    modifier: Modifier = Modifier
) {
    val completionCue = stringResource(R.string.voice_cooldown_complete)
    GuidedExerciseCoach(
        exercises = LongRunCoolDownExercises,
        headerTitle = stringResource(R.string.cooldown_header_title),
        skipLabel = stringResource(R.string.cooldown_skip_action),
        finishLabel = stringResource(R.string.cooldown_finish_action),
        completionVoiceCue = completionCue,
        headerIcon = Icons.Filled.Spa,
        isCoolDown = true,
        animationsEnabled = animationsEnabled,
        voiceCoachEnabled = voiceCoachEnabled,
        screenTag = "cooldown_stretch_screen",
        tagPrefix = "cooldown",
        onToggleVoiceCoach = onToggleVoiceCoach,
        onExerciseStartCue = onExerciseStartCue,
        onExerciseSwitchCue = onExerciseSwitchCue,
        onExerciseCountdownTick = onExerciseCountdownTick,
        onCoachCompleteFanfare = onCoachCompleteFanfare,
        onStopVoiceCoach = onStopVoiceCoach,
        onUiClick = onUiClick,
        onFinish = onFinishCoolDown,
        onSkip = onSkipCoolDown,
        modifier = modifier
    )
}
