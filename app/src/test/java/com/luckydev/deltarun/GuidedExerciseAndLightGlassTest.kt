package com.luckydev.deltarun

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.ui.components.ExerciseAnimType
import com.luckydev.deltarun.ui.components.KineticExerciseCanvas
import com.luckydev.deltarun.ui.components.RealisticRunnerCanvas
import com.luckydev.deltarun.ui.screens.CoolDownStretchScreen
import com.luckydev.deltarun.ui.screens.LongRunWarmUpExercises
import com.luckydev.deltarun.ui.screens.WarmUpStretchScreen
import com.luckydev.deltarun.ui.theme.DeltaRunColors
import com.luckydev.deltarun.ui.theme.DeltaRunTheme
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class GuidedExerciseAndLightGlassTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `warmup screen renders in light glass theme and supports step jump reset and LR flip`() {
        var skipped = false
        var capturedColors: DeltaRunColors? = null
        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                capturedColors = LocalDeltaRunColors.current
                WarmUpStretchScreen(
                    animationsEnabled = false,
                    voiceCoachEnabled = false,
                    onToggleVoiceCoach = {},
                    onExerciseStartCue = {},
                    onExerciseSwitchCue = {},
                    onExerciseCountdownTick = {},
                    onCoachCompleteFanfare = {},
                    onStopVoiceCoach = {},
                    onUiClick = {},
                    onFinishWarmUp = {},
                    onSkipWarmUp = { skipped = true }
                )
            }
        }

        val colors = capturedColors
        assertNotNull(colors)
        assertFalse(colors!!.isDark)
        assertTrue(colors.glassFill.alpha in 0.45f..0.75f)
        assertTrue(colors.glassFillElevated.alpha in 0.65f..0.88f)
        assertTrue(colors.ambientGlowPrimary.alpha >= 0.35f)
        assertTrue(colors.ambientGlowSecondary.alpha >= 0.35f)

        composeRule.onNodeWithTag("warmup_stretch_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("warmup_active_limb_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("warmup_reset_button").assertIsDisplayed()

        // Jump directly to step 2 (index 1: Standing Quad Stretch with switchSidesHalfway)
        composeRule.onNodeWithTag("warmup_step_1").performClick()
        composeRule.waitForIdle()
        val quadExercise = LongRunWarmUpExercises[1]
        composeRule.onNodeWithTag("warmup_active_limb_banner")
            .assertTextContains(quadExercise.leftRightStartCue)

        // Tap active limb banner to flip between Right and Left side preview
        composeRule.onNodeWithTag("warmup_active_limb_banner").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("warmup_active_limb_banner")
            .assertTextContains(quadExercise.leftRightSwitchCue!!)

        // Reset restores default side & countdown
        composeRule.onNodeWithTag("warmup_reset_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("warmup_active_limb_banner")
            .assertTextContains(quadExercise.leftRightStartCue)

        composeRule.onNodeWithTag("warmup_skip_button").performClick()
        assertTrue(skipped)
    }

    @Test
    fun `cooldown screen renders in light glass theme with interactive controls and auto orbit`() {
        var finished = false
        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                CoolDownStretchScreen(
                    animationsEnabled = false,
                    voiceCoachEnabled = false,
                    onToggleVoiceCoach = {},
                    onExerciseStartCue = {},
                    onExerciseSwitchCue = {},
                    onExerciseCountdownTick = {},
                    onCoachCompleteFanfare = {},
                    onStopVoiceCoach = {},
                    onUiClick = {},
                    onFinishCoolDown = { finished = true },
                    onSkipCoolDown = {}
                )
            }
        }

        composeRule.onNodeWithTag("cooldown_stretch_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("cooldown_countdown_ring").assertIsDisplayed()
        composeRule.onNodeWithTag("cooldown_camera_auto_360").performClick()
        composeRule.onNodeWithTag("cooldown_step_6").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cooldown_next_button").performClick()
        assertTrue(finished)
    }

    @Test
    fun `photorealistic human canvases render cleanly across 360 degree views and running states`() {
        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                Column {
                    listOf(0f, 38f, 90f, 180f, 270f).forEach { yaw ->
                        KineticExerciseCanvas(
                            type = ExerciseAnimType.HIP_FLEXOR_LUNGE,
                            phase = 0.8f,
                            isCoolDown = true,
                            bodyColor = Color(0xFF21070C),
                            accentColor = Color(0xFFD93848),
                            secondaryColor = Color(0xFFF59E0B),
                            guideColor = Color(0xFF6D454D),
                            cameraYawDeg = yaw,
                            modifier = Modifier.size(160.dp)
                        )
                    }
                    RealisticRunnerCanvas(
                        isRunning = true,
                        isAutoPaused = false,
                        speedMps = 3.8f,
                        cadenceSpm = 174,
                        animationsEnabled = false,
                        accentColor = Color(0xFFD93848),
                        secondaryColor = Color(0xFFF59E0B),
                        guideColor = Color(0xFF6D454D),
                        modifier = Modifier.size(160.dp)
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}
