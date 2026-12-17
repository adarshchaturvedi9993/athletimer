package com.luckydev.deltarun

import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.components.ActiveSide
import com.luckydev.deltarun.ui.components.ExerciseAnimType
import com.luckydev.deltarun.ui.components.computeHumanPose
import com.luckydev.deltarun.ui.components.computeRunningHumanPose
import com.luckydev.deltarun.ui.screens.GuidedExerciseCoachState
import com.luckydev.deltarun.ui.screens.LongRunCoolDownExercises
import com.luckydev.deltarun.ui.screens.LongRunWarmUpExercises
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun `wall calf stretch emits 4 projected wall panel corners and rail prop`() {
        val wallPose = computeHumanPose(
            type = ExerciseAnimType.WALL_CALF_STRETCH,
            phase = 0.5f,
            activeSide = ActiveSide.RIGHT,
            cx = 220f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 40f
        )
        assertEquals(4, wallPose.wallPanelCorners.size)
        assertNotNull(wallPose.propLineStart)
        assertNotNull(wallPose.propLineEnd)
    }

    @Test
    fun `guided coach state supports step jumping, reset, manual side flip, and up-next preview`() {
        val state = GuidedExerciseCoachState(LongRunWarmUpExercises)
        assertEquals(0, state.currentIndex)
        assertEquals(LongRunWarmUpExercises[1], state.upNextExercise)

        state.selectIndex(1) // Standing Quad Stretch (switchSidesHalfway = true)
        assertEquals(1, state.currentIndex)
        assertEquals(LongRunWarmUpExercises[1].durationSeconds, state.secondsLeft)
        assertTrue(state.exercise.switchSidesHalfway)
        assertEquals(ActiveSide.RIGHT, state.currentActiveSide)

        state.toggleManualSide()
        assertEquals(ActiveSide.LEFT, state.currentActiveSide)

        state.decrementSecond()
        state.decrementSecond()
        assertEquals(LongRunWarmUpExercises[1].durationSeconds - 2, state.secondsLeft)

        state.resetCurrentExercise()
        assertEquals(LongRunWarmUpExercises[1].durationSeconds, state.secondsLeft)
        assertNull(state.manualSideOverride)

        state.selectIndex(LongRunWarmUpExercises.lastIndex)
        assertNull(state.upNextExercise)
    }

    @Test
    fun `all 12 exercises and running gait stay finite across full 360 degree orbit`() {
        val angles = listOf(0f, 38f, 90f, 135f, 180f, 225f, 270f, 320f)
        val palette = com.luckydev.deltarun.ui.components.HumanAnatomyGeometry.computeLimbSkinPalette(0.4f)
        assertTrue(palette.subsurfaceWarm.alpha > 0.9f)
        assertTrue(palette.crease.alpha > 0.9f)

        ExerciseAnimType.entries.forEach { exerciseType ->
            angles.forEach { yaw ->
                val pose = computeHumanPose(
                    type = exerciseType,
                    phase = 1.15f,
                    activeSide = ActiveSide.RIGHT,
                    cx = 220f,
                    groundY = 380f,
                    unit = 92f,
                    cameraYawDeg = yaw
                )
                assertTrue(pose.headCenter.x.isFinite() && pose.headCenter.y.isFinite())
                assertTrue(pose.pelvisCenter.x.isFinite() && pose.pelvisCenter.y.isFinite())
                assertTrue(pose.leftHand.x.isFinite() && pose.rightToe.y.isFinite())
            }
        }

        angles.forEach { yaw ->
            val runPose = computeRunningHumanPose(
                stridePhase = 0.85f,
                speedMps = 4.0f,
                cadenceSpm = 176,
                isRunning = true,
                cx = 200f,
                groundY = 340f,
                unit = 88f,
                cameraYawDeg = yaw
            )
            assertTrue(runPose.headCenter.x.isFinite() && runPose.headCenter.y.isFinite())
            assertTrue(runPose.leftToe.x.isFinite() && runPose.rightAnkle.y.isFinite())
        }
    }

    @Test
    fun `adult male frame proportions and Start-Execution-Hold-Finish exercise curves are biomechanically accurate`() {
        val calfStart = computeHumanPose(
            type = ExerciseAnimType.CALF_RAISES,
            phase = 0.25f, // Start position
            activeSide = ActiveSide.BOTH,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 0f
        )
        val calfPeak = computeHumanPose(
            type = ExerciseAnimType.CALF_RAISES,
            phase = 3.2f, // Peak top hold
            activeSide = ActiveSide.BOTH,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 0f
        )
        val calfFinish = computeHumanPose(
            type = ExerciseAnimType.CALF_RAISES,
            phase = 6.0f, // Return / finish position
            activeSide = ActiveSide.BOTH,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 0f
        )

        // Adult male athletic V-taper: shoulder span noticeably wider than hip span
        val shoulderWidth = abs(calfStart.leftShoulder.x - calfStart.rightShoulder.x)
        val hipWidth = abs(calfStart.leftHip.x - calfStart.rightHip.x)
        assertTrue(
            "Expected adult male V-taper shoulders ($shoulderWidth) > 1.6x hips ($hipWidth)",
            shoulderWidth > hipWidth * 1.6f
        )

        // Smaller y = higher on screen; ankle lifts cleanly on calf raise peak and returns flat on finish
        assertTrue(calfPeak.leftAnkle.y < calfStart.leftAnkle.y - 12f)
        assertEquals(calfStart.leftAnkle.y, calfFinish.leftAnkle.y, 0.5f)
        assertEquals(calfStart.leftToe.y, calfPeak.leftToe.y, 0.5f)

        // Verify Hamstring Sweep progresses clearly from upright start to deep hinge hold and back
        val sweepStart = computeHumanPose(
            type = ExerciseAnimType.HAMSTRING_SWEEP,
            phase = 0.25f,
            activeSide = ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 90f
        )
        val sweepHold = computeHumanPose(
            type = ExerciseAnimType.HAMSTRING_SWEEP,
            phase = 3.2f,
            activeSide = ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 90f
        )
        assertTrue(
            "Expected chest to hinge forward & lower during hamstring sweep peak",
            sweepHold.chestCenter.y > sweepStart.chestCenter.y + 8f
        )
    }
}
