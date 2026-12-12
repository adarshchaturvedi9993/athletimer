package com.luckydev.athletimer.ui.screens

import com.luckydev.athletimer.ui.components.ActiveSide
import com.luckydev.athletimer.ui.components.ExerciseAnimType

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
