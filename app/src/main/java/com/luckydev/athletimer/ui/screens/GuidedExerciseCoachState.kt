package com.luckydev.athletimer.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.luckydev.athletimer.ui.components.ActiveSide

@Stable
internal class GuidedExerciseCoachState(
    private val exercises: List<GuidedExercise>
) {
    var currentIndex by mutableIntStateOf(0)
        private set

    var secondsLeft by mutableIntStateOf(exercises.first().durationSeconds)
        private set

    var isPlaying by mutableStateOf(true)
        private set

    var lastAnnouncedIndex by mutableIntStateOf(-1)

    var autoOrbit360 by mutableStateOf(false)

    var manualCameraYawDeg by mutableFloatStateOf(40f)

    val exercise: GuidedExercise
        get() = exercises[currentIndex]

    val halfwayPoint: Int
        get() = exercise.durationSeconds / 2

    val isSwitchHalfway: Boolean
        get() = exercise.switchSidesHalfway && secondsLeft in 1..halfwayPoint

    val currentActiveSide: ActiveSide
        get() = if (exercise.switchSidesHalfway && isSwitchHalfway) {
            ActiveSide.LEFT
        } else {
            exercise.defaultActiveSide
        }

    val activeLimbBannerText: String
        get() = if (isSwitchHalfway && !exercise.leftRightSwitchCue.isNullOrBlank()) {
            exercise.leftRightSwitchCue!!
        } else {
            exercise.leftRightStartCue
        }

    val remainingTotalSeconds: Int
        get() = secondsLeft + exercises.drop(currentIndex + 1).sumOf { it.durationSeconds }

    val totalRemainingFormatted: String
        get() {
            val total = remainingTotalSeconds
            return "%d:%02d".format(total / 60, total % 60)
        }

    val isLast: Boolean
        get() = currentIndex == exercises.lastIndex

    fun decrementSecond(): Int {
        secondsLeft -= 1
        return secondsLeft
    }

    fun selectIndex(index: Int) {
        val clamped = index.coerceIn(0, exercises.lastIndex)
        currentIndex = clamped
        secondsLeft = exercises[clamped].durationSeconds
    }

    fun movePrevious(): Boolean {
        if (currentIndex <= 0) return false
        selectIndex(currentIndex - 1)
        return true
    }

    fun moveNextOrComplete(): Boolean {
        if (currentIndex < exercises.lastIndex) {
            selectIndex(currentIndex + 1)
            return true
        }
        return false
    }

    fun togglePlayPause(): Boolean {
        isPlaying = !isPlaying
        return isPlaying
    }

    fun orbitByDrag(dragAmount: Float) {
        autoOrbit360 = false
        manualCameraYawDeg += dragAmount * 0.65f
    }

    fun toggleAutoOrbit() {
        autoOrbit360 = !autoOrbit360
    }

    fun setManualYaw(yawDeg: Float) {
        autoOrbit360 = false
        manualCameraYawDeg = yawDeg
    }
}

@Composable
internal fun rememberGuidedExerciseCoachState(
    exercises: List<GuidedExercise>
): GuidedExerciseCoachState = remember(exercises) {
    GuidedExerciseCoachState(exercises)
}
