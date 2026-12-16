package com.luckydev.deltarun

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.ui.components.DeltaRunMark
import com.luckydev.deltarun.ui.screens.SplashScreen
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SplashScreenUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun splashScreenDisplaysRoundedLogoRevealAndByLuckyDevAtBottom() {
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            DeltaRunTheme {
                SplashScreen(
                    isAppReady = false,
                    onFinished = {}
                )
            }
        }

        // Advance past staggered logo reveal, title/tagline glide, and footer fade-in
        composeRule.mainClock.advanceTimeBy(2200L)

        composeRule.onNodeWithTag("splash_logo_container").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_logo_image").assertIsDisplayed()
        composeRule.onNodeWithText("DELTARUN").assertIsDisplayed()
        composeRule.onNodeWithText("PRECISION IN EVERY SECOND").assertIsDisplayed()
        composeRule.onNodeWithText("By LuckyDev").assertIsDisplayed()

        val logoBounds = composeRule.onNodeWithTag("splash_logo_container").getUnclippedBoundsInRoot()
        val footerBounds = composeRule.onNodeWithTag("splash_branding_footer").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected bottom branding footer (${footerBounds.top}) below center logo (${logoBounds.bottom})",
            footerBounds.top > logoBounds.bottom
        )
    }

    @Test
    fun splashScreenHoldsForAtLeastFourSecondsEvenWhenAppIsImmediatelyReady() {
        composeRule.mainClock.autoAdvance = false
        var finished = false

        composeRule.setContent {
            DeltaRunTheme {
                SplashScreen(
                    isAppReady = true,
                    onFinished = { finished = true }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(2000L)
        assertFalse("Splash must remain visible at 2 seconds", finished)

        composeRule.mainClock.advanceTimeBy(1800L)
        assertFalse("Splash must remain visible before 4 seconds minimum elapse", finished)

        composeRule.mainClock.advanceTimeBy(700L)
        assertTrue("Splash should invoke onFinished after 4-second hold and exit transition", finished)
    }

    @Test
    fun deltaRunMarkRendersUploadedRoundedLogo() {
        composeRule.setContent {
            DeltaRunTheme {
                val colors = LocalDeltaRunColors.current
                DeltaRunMark(
                    accentColor = colors.accent,
                    secondaryColor = colors.secondaryAccent,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        composeRule.onNodeWithTag("deltarun_brand_mark_image").assertIsDisplayed()
    }

    @Test
    fun navigationRailDisplaysBrandLogo() {
        composeRule.setContent {
            DeltaRunTheme {
                com.luckydev.deltarun.ui.components.DeltaRunNavigationRail(
                    currentRoute = "home",
                    onNavigate = {}
                )
            }
        }

        composeRule.onNodeWithTag("rail_brand_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("deltarun_brand_mark_image").assertIsDisplayed()
    }

    @Test
    fun brandLogoAndLauncherIconResourcesResolveCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.deltarun_brand_logo))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.deltarun_brand_logo_round))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_background))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_notification_runner))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.widget_preview_deltarun))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.widget_preview_long_run))
        assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher))
        assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round))
    }
}
