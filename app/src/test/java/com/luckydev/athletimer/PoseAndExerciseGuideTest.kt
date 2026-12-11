package com.luckydev.athletimer

import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.components.ActiveSide
import com.luckydev.athletimer.ui.components.ExerciseAnimType
import com.luckydev.athletimer.ui.components.computeHumanPose
import com.luckydev.athletimer.ui.components.computeRunningHumanPose
import com.luckydev.athletimer.ui.screens.LongRunCoolDownExercises
import com.luckydev.athletimer.ui.screens.LongRunWarmUpExercises
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PoseAndExerciseGuideTest {

    @Test
    fun `warmup has 5 exercises with 3D avatar LeftRight cues and cooldown has 7 exercises totaling 10 minutes`() {
        assertEquals(5, LongRunWarmUpExercises.size)
        LongRunWarmUpExercises.forEach { exercise ->
            assertTrue(exercise.leftRightStartCue.isNotBlank())
            assertTrue(exercise.voiceStartCue.isNotBlank())
            if (exercise.switchSidesHalfway) {
                assertFalse(exercise.leftRightSwitchCue.isNullOrBlank())
                assertFalse(exercise.voiceSwitchCue.isNullOrBlank())
            }
        }
        assertEquals(7, LongRunCoolDownExercises.size)
        assertEquals(600, LongRunCoolDownExercises.sumOf { it.durationSeconds })
        LongRunCoolDownExercises.forEach { exercise ->
            assertTrue(exercise.leftRightStartCue.isNotBlank())
            assertTrue(exercise.voiceStartCue.isNotBlank())
            if (exercise.switchSidesHalfway) {
                assertFalse(exercise.leftRightSwitchCue.isNullOrBlank())
                assertFalse(exercise.voiceSwitchCue.isNullOrBlank())
            }
        }
    }

    @Test
    fun `target pace computes sec per km and 360 degree pose flips cleanly between front and back`() {
        val ui = StopwatchUiState(
            selectedDistance = SprintDistance.CUSTOM,
            customTargetMeters = 800,
            customTargetTimeSeconds = 200
        )
        assertEquals(250, ui.targetPaceSecPerKm)

        val frontPose = computeHumanPose(
            type = ExerciseAnimType.HIGH_KNEE_MARCH,
            phase = 0.25f,
            activeSide = ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 0f
        )
        val backPose = computeHumanPose(
            type = ExerciseAnimType.HIGH_KNEE_MARCH,
            phase = 0.25f,
            activeSide = ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 180f
        )
        val leftSidePose = computeHumanPose(
            type = ExerciseAnimType.HIGH_KNEE_MARCH,
            phase = 0.25f,
            activeSide = ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 90f
        )
        val rightSidePose = computeHumanPose(
            type = ExerciseAnimType.HIGH_KNEE_MARCH,
            phase = 0.25f,
            activeSide = ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 270f
        )
        assertFalse(frontPose.isBackView)
        assertTrue(backPose.isBackView)
        assertTrue(leftSidePose.leftArmDepth > leftSidePose.rightArmDepth)
        assertTrue(rightSidePose.rightArmDepth > rightSidePose.leftArmDepth)
    }

    @Test
    fun `realistic running human pose solver differentiates running stride vs idle rest`() {
        val runningPose = computeRunningHumanPose(
            stridePhase = 1.1f,
            speedMps = 4.2f,
            cadenceSpm = 180,
            isRunning = true,
            cx = 200f,
            groundY = 340f,
            unit = 90f
        )
        val idlePose = computeRunningHumanPose(
            stridePhase = 0f,
            speedMps = 0f,
            cadenceSpm = 0,
            isRunning = false,
            cx = 200f,
            groundY = 340f,
            unit = 90f
        )
        val runningFootSpread = abs(runningPose.leftAnkle.x - runningPose.rightAnkle.x)
        val idleFootSpread = abs(idlePose.leftAnkle.x - idlePose.rightAnkle.x)
        assertTrue(
            "Expected wide running foot stride ($runningFootSpread) vs idle ($idleFootSpread)",
            runningFootSpread > idleFootSpread + 10f
        )
    }
}
