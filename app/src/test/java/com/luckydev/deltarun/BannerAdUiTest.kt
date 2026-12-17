package com.luckydev.deltarun

import android.content.Context
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.ads.BannerAdHolder
import com.luckydev.deltarun.ads.BannerAdViewFactory
import com.luckydev.deltarun.ads.BannerAdViewHandle
import com.luckydev.deltarun.ads.BannerLoadState
import com.luckydev.deltarun.ads.DeltaRunBannerAd
import com.luckydev.deltarun.ui.theme.DeltaRunTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h1280dp-xhdpi")
class BannerAdUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var context: Context
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeUiBannerHandle(
        private val androidView: View,
        override val widthDp: Int,
        override val heightDp: Int,
        private val onLoadedCallback: (BannerAdViewHandle) -> Unit
    ) : BannerAdViewHandle {
        var loadCalls = 0
            private set
        var pauseCalls = 0
            private set
        var resumeCalls = 0
            private set
        var destroyCalls = 0
            private set

        override fun loadAd() {
            loadCalls++
        }

        fun completeLoad() = onLoadedCallback(this)

        override fun pause() {
            pauseCalls++
        }

        override fun resume() {
            resumeCalls++
        }

        override fun destroy() {
            destroyCalls++
        }

        override fun asAndroidView(): View = androidView
    }

    private class FakeUiBannerFactory(
        private val context: Context
    ) : BannerAdViewFactory {
        val handles = mutableListOf<FakeUiBannerHandle>()

        override fun create(
            widthDp: Int,
            onAdLoaded: (BannerAdViewHandle) -> Unit,
            onAdFailedToLoad: (BannerAdViewHandle, Int, String) -> Unit
        ): BannerAdViewHandle {
            return FakeUiBannerHandle(
                androidView = View(context),
                widthDp = widthDp,
                heightDp = 64,
                onLoadedCallback = onAdLoaded
            ).also { handles += it }
        }
    }

    @Test
    fun `banner container takes zero height until loaded, renders 8dp and 12dp spacers without clamping width, and pauses on hide`() {
        val factory = FakeUiBannerFactory(context)
        val scope = CoroutineScope(SupervisorJob() + testDispatcher)
        val holder = BannerAdHolder(
            viewFactory = factory,
            scope = scope,
            ownsScope = false,
            initialLoadDelayMs = 0L
        )

        var widthDp by mutableIntStateOf(720)
        var isFocusModeActive by mutableStateOf(false)
        var isTimerRunning by mutableStateOf(false)
        var isDialogOpen by mutableStateOf(false)
        var isHiddenByScreen by mutableStateOf(false)
        var isConsentFlowInProgress by mutableStateOf(false)
        var density: Density = Density(1f)

        composeRule.setContent {
            density = LocalDensity.current
            DeltaRunTheme(darkTheme = false) {
                Box(modifier = Modifier.width(widthDp.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        DeltaRunBannerAd(
                            bannerAdHolder = holder,
                            isFocusModeActive = isFocusModeActive,
                            isTimerRunning = isTimerRunning,
                            isNetworkConnected = true,
                            isSdkInitialized = true,
                            isDialogOpen = isDialogOpen,
                            isHiddenByScreen = isHiddenByScreen,
                            isConsentFlowInProgress = isConsentFlowInProgress
                        )
                    }
                }
            }
        }

        testDispatcher.scheduler.runCurrent()
        composeRule.waitForIdle()

        // While loading: container height is 0dp and divider/spacers are not rendered
        assertEquals(1, factory.handles.size)
        val handle = factory.handles.single()
        assertEquals(720, handle.widthDp) // no 320..600 clamp!
        assertEquals(BannerLoadState.LOADING, holder.state.value.loadState)
        assertEquals(0, composeRule.onNodeWithTag("admob_banner_container").fetchSemanticsNode().size.height)
        composeRule.onAllNodesWithTag("admob_banner_divider").assertCountEquals(0)
        composeRule.onAllNodesWithTag("admob_banner_top_spacer").assertCountEquals(0)
        composeRule.onAllNodesWithTag("admob_banner_bottom_spacer").assertCountEquals(0)

        // Complete ad load -> divider, 8dp top spacer, 64dp banner, 12dp bottom spacer appear cleanly
        handle.completeLoad()
        composeRule.waitForIdle()

        assertEquals(BannerLoadState.LOADED, holder.state.value.loadState)
        composeRule.onNodeWithTag("admob_banner_top_spacer").assertIsDisplayed()
        composeRule.onNodeWithTag("admob_banner_divider").assertIsDisplayed()
        composeRule.onNodeWithTag("admob_banner_bottom_spacer").assertIsDisplayed()

        val containerNode = composeRule.onNodeWithTag("admob_banner_container").fetchSemanticsNode()
        val topSpacerHeightPx = composeRule.onNodeWithTag("admob_banner_top_spacer").fetchSemanticsNode().size.height
        val bottomSpacerHeightPx = composeRule.onNodeWithTag("admob_banner_bottom_spacer").fetchSemanticsNode().size.height
        with(density) {
            assertEquals(8.dp.toPx().roundToInt(), topSpacerHeightPx)
            assertEquals(12.dp.toPx().roundToInt(), bottomSpacerHeightPx)
            assertEquals(720.dp.toPx().roundToInt(), containerNode.size.width)
            assertTrue(containerNode.size.height >= (8.dp + 1.dp + 64.dp + 12.dp).toPx().roundToInt())
        }

        // Verify all hide conditions collapse height to 0dp and pause WITHOUT destroying/reloading
        val hideToggles: List<Pair<() -> Unit, () -> Unit>> = listOf(
            { isDialogOpen = true } to { isDialogOpen = false },
            { isTimerRunning = true } to { isTimerRunning = false },
            { isFocusModeActive = true } to { isFocusModeActive = false },
            { isHiddenByScreen = true } to { isHiddenByScreen = false },
            { isConsentFlowInProgress = true } to { isConsentFlowInProgress = false }
        )
        hideToggles.forEach { (hide, show) ->
            hide()
            composeRule.waitForIdle()
            assertEquals(0, composeRule.onNodeWithTag("admob_banner_container").fetchSemanticsNode().size.height)
            composeRule.onAllNodesWithTag("admob_banner_divider").assertCountEquals(0)

            show()
            composeRule.waitForIdle()
            assertTrue(composeRule.onNodeWithTag("admob_banner_container").fetchSemanticsNode().size.height > 0)
            composeRule.onNodeWithTag("admob_banner_divider").assertIsDisplayed()
        }

        assertEquals(1, factory.handles.size)
        assertEquals(0, handle.destroyCalls)
        assertEquals(1, handle.loadCalls)
        assertEquals(5, handle.pauseCalls)
        assertEquals(5, handle.resumeCalls)

        holder.release()
        scope.cancel()
    }
}
