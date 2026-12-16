package com.luckydev.deltarun

import com.luckydev.deltarun.ads.BannerAdHolder
import com.luckydev.deltarun.ads.BannerAdViewFactory
import com.luckydev.deltarun.ads.BannerAdViewHandle
import com.luckydev.deltarun.ads.BannerLoadState
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BannerAdHolderTest {

    private class FakeFeatureFlagsProvider(
        override var enableHumanAnatomyRenderer: Boolean = DefaultFeatureFlagsProvider.enableHumanAnatomyRenderer,
        override var enable3DMapView: Boolean = DefaultFeatureFlagsProvider.enable3DMapView,
        override var enableBannerAds: Boolean = true,
        override var enablePostRunInterstitialAds: Boolean = DefaultFeatureFlagsProvider.enablePostRunInterstitialAds,
        override var enableRewardedAds: Boolean = DefaultFeatureFlagsProvider.enableRewardedAds,
        override var enableRewardedInterstitialAds: Boolean = DefaultFeatureFlagsProvider.enableRewardedInterstitialAds,
        override var enableAppOpenAds: Boolean = DefaultFeatureFlagsProvider.enableAppOpenAds,
        override var enableNativeAds: Boolean = DefaultFeatureFlagsProvider.enableNativeAds,
        override var preferRewardedOnRunCompleted: Boolean = DefaultFeatureFlagsProvider.preferRewardedOnRunCompleted,
        override var enableWidgetTodaySummary: Boolean = DefaultFeatureFlagsProvider.enableWidgetTodaySummary,
        override var enableWidgetTodayDistanceRuns: Boolean = DefaultFeatureFlagsProvider.enableWidgetTodayDistanceRuns,
        override var enableWidgetTodayStepsBurn: Boolean = DefaultFeatureFlagsProvider.enableWidgetTodayStepsBurn,
        override var enableWidgetDailySteps: Boolean = DefaultFeatureFlagsProvider.enableWidgetDailySteps,
        override var enableWidgetCaloriesBurn: Boolean = DefaultFeatureFlagsProvider.enableWidgetCaloriesBurn,
        override var enableWidgetRelativeEffort: Boolean = DefaultFeatureFlagsProvider.enableWidgetRelativeEffort,
        override var enableWidgetElevationClimb: Boolean = DefaultFeatureFlagsProvider.enableWidgetElevationClimb,
        override var enableWidgetAchievements: Boolean = DefaultFeatureFlagsProvider.enableWidgetAchievements,
        override var enableWidgetRacePredictor: Boolean = DefaultFeatureFlagsProvider.enableWidgetRacePredictor,
        override var enableWidgetWeeklyStreak: Boolean = DefaultFeatureFlagsProvider.enableWidgetWeeklyStreak,
        override var enableWidgetRoadPrs: Boolean = DefaultFeatureFlagsProvider.enableWidgetRoadPrs,
        override var enableWidgetCadenceSpeed: Boolean = DefaultFeatureFlagsProvider.enableWidgetCadenceSpeed,
        override var enableWidgetHydration: Boolean = DefaultFeatureFlagsProvider.enableWidgetHydration,
        override var enableWidgetRecoveryVitals: Boolean = DefaultFeatureFlagsProvider.enableWidgetRecoveryVitals,
        override var enableWidgetLastRun: Boolean = DefaultFeatureFlagsProvider.enableWidgetLastRun
    ) : FeatureFlagsProvider

    private class FakeBannerHandle(
        override val widthDp: Int,
        override val heightDp: Int,
        private val onLoadedCallback: (BannerAdViewHandle) -> Unit,
        private val onFailedCallback: (BannerAdViewHandle, Int, String) -> Unit
    ) : BannerAdViewHandle {
        var loadCalls = 0
            private set
        var pauseCalls = 0
            private set
        var resumeCalls = 0
            private set
        var destroyCalls = 0
            private set
        var autoDeliverSuccess = true
        var autoFailCode: Int? = null

        override fun loadAd() {
            loadCalls++
            val fail = autoFailCode
            if (fail != null) {
                onFailedCallback(this, fail, "Banner no fill")
            } else if (autoDeliverSuccess) {
                onLoadedCallback(this)
            }
        }

        fun deliverSuccess() = onLoadedCallback(this)
        fun deliverFailure(code: Int = 3) = onFailedCallback(this, code, "Async fail")

        override fun pause() {
            pauseCalls++
        }

        override fun resume() {
            resumeCalls++
        }

        override fun destroy() {
            destroyCalls++
        }
    }

    private class FakeBannerFactory : BannerAdViewFactory {
        val createdHandles = mutableListOf<FakeBannerHandle>()
        var nextHeightDp = 60
        var autoDeliverSuccess = true
        var autoFailCode: Int? = null

        override fun create(
            widthDp: Int,
            onAdLoaded: (BannerAdViewHandle) -> Unit,
            onAdFailedToLoad: (BannerAdViewHandle, Int, String) -> Unit
        ): BannerAdViewHandle {
            return FakeBannerHandle(
                widthDp = widthDp,
                heightDp = nextHeightDp,
                onLoadedCallback = onAdLoaded,
                onFailedCallback = onAdFailedToLoad
            ).also {
                it.autoDeliverSuccess = autoDeliverSuccess
                it.autoFailCode = autoFailCode
                createdHandles += it
            }
        }
    }

    @Test
    fun `reserved height is zero until loaded and hidden toggles pause or resume single AdView without destroying or reloading`() {
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val scope = CoroutineScope(dispatcher)
        val factory = FakeBannerFactory().apply { autoDeliverSuccess = false }
        val holder = BannerAdHolder(
            viewFactory = factory,
            scope = scope,
            ownsScope = false,
            featureFlags = FakeFeatureFlagsProvider()
        )
        try {
            // Before SDK init: creates handle cleanly, keeps height 0, makes 0 ad requests
            holder.updateHostState(
                isVisible = true,
                isSdkInitialized = false,
                isNetworkConnected = true,
                availableWidthDp = 411
            )
            scheduler.advanceTimeBy(BannerAdHolder.DEFAULT_INITIAL_LOAD_DELAY_MS + 100L)
            assertEquals(1, factory.createdHandles.size)
            val handle = factory.createdHandles.single()
            assertEquals(0, handle.loadCalls)
            assertEquals(BannerLoadState.IDLE, holder.state.value.loadState)
            assertEquals(0, holder.state.value.reservedHeightDp)
            assertFalse(holder.state.value.showDivider)
            assertFalse(holder.state.value.shouldShowBannerUi)

            // SDK initializes + network online -> transitions to LOADING, reservedHeight still 0
            holder.updateHostState(
                isVisible = true,
                isSdkInitialized = true,
                isNetworkConnected = true,
                availableWidthDp = 411
            )
            scheduler.advanceTimeBy(BannerAdHolder.DEFAULT_INITIAL_LOAD_DELAY_MS)
            scheduler.runCurrent()
            assertEquals(1, handle.loadCalls)
            assertEquals(BannerLoadState.LOADING, holder.state.value.loadState)
            assertEquals(0, holder.state.value.reservedHeightDp)
            assertFalse(holder.state.value.showDivider)

            // Ad finishes loading -> reserves real height and shows divider
            handle.deliverSuccess()
            assertEquals(BannerLoadState.LOADED, holder.state.value.loadState)
            assertEquals(60, holder.state.value.reservedHeightDp)
            assertTrue(holder.state.value.showDivider)
            assertTrue(holder.state.value.shouldShowBannerUi)

            // Toggle dialogs / focus mode / timer / network drop -> MUST NOT destroy or reload
            holder.updateHostState(isVisible = false, isSdkInitialized = true, isNetworkConnected = false, availableWidthDp = 411)
            assertEquals(1, factory.createdHandles.size)
            assertEquals(0, handle.destroyCalls)
            assertEquals(1, handle.loadCalls)
            assertEquals(1, handle.pauseCalls)
            assertEquals(0, holder.state.value.reservedHeightDp)
            assertFalse(holder.state.value.shouldShowBannerUi)
            assertFalse(holder.state.value.showDivider)

            // Show again + reconnect network + host ON_RESUME -> calls resume, still 1 load and 0 destroys
            holder.updateHostState(isVisible = true, isSdkInitialized = true, isNetworkConnected = true, availableWidthDp = 411)
            holder.onHostResume()
            scheduler.advanceTimeBy(5_000L)
            scheduler.runCurrent()
            assertSame(handle, holder.currentViewHandle())
            assertEquals(1, factory.createdHandles.size)
            assertEquals(0, handle.destroyCalls)
            assertEquals(1, handle.loadCalls)
            assertEquals(1, handle.resumeCalls)
            assertEquals(60, holder.state.value.reservedHeightDp)
            assertTrue(holder.state.value.showDivider)

            // Lifecycle pause & resume while visible does NOT send extra ad requests once LOADED
            holder.onHostPause()
            assertEquals(2, handle.pauseCalls)
            holder.onHostResume()
            assertEquals(2, handle.resumeCalls)
            scheduler.advanceTimeBy(5_000L)
            scheduler.runCurrent()
            assertEquals(1, handle.loadCalls)

            // Only explicit destroy/release destroys the session handle
            holder.destroy()
            assertEquals(1, handle.destroyCalls)
            assertEquals(0, holder.state.value.reservedHeightDp)
        } finally {
            holder.release()
            scope.cancel()
        }
    }

    @Test
    fun `width recomputes without 320 to 600 clamping and reloads only when width actually changes`() {
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val scope = CoroutineScope(dispatcher)
        val factory = FakeBannerFactory()
        val holder = BannerAdHolder(
            viewFactory = factory,
            scope = scope,
            ownsScope = false,
            featureFlags = FakeFeatureFlagsProvider()
        )
        try {
            // Narrow foldable outer display (280dp < 320dp): passed verbatim without clamping
            holder.updateHostState(isVisible = true, isSdkInitialized = true, isNetworkConnected = true, availableWidthDp = 280)
            scheduler.advanceTimeBy(BannerAdHolder.DEFAULT_INITIAL_LOAD_DELAY_MS)
            scheduler.runCurrent()
            assertEquals(1, factory.createdHandles.size)
            assertEquals(280, factory.createdHandles[0].widthDp)
            assertEquals(280, holder.state.value.adWidthDp)
            assertEquals(1, factory.createdHandles[0].loadCalls)

            // Same width again -> keeps same AdView without destroying or reloading
            holder.updateHostState(isVisible = true, isSdkInitialized = true, isNetworkConnected = true, availableWidthDp = 280)
            scheduler.advanceTimeBy(1_000L)
            assertEquals(1, factory.createdHandles.size)
            assertEquals(0, factory.createdHandles[0].destroyCalls)

            // Tablet / rotated width (840dp > 600dp): recomputes without clamping to 600dp and destroys old handle cleanly
            holder.updateHostState(isVisible = true, isSdkInitialized = true, isNetworkConnected = true, availableWidthDp = 840)
            scheduler.advanceTimeBy(BannerAdHolder.DEFAULT_INITIAL_LOAD_DELAY_MS)
            scheduler.runCurrent()
            assertEquals(1, factory.createdHandles[0].destroyCalls)
            assertEquals(2, factory.createdHandles.size)
            assertEquals(840, factory.createdHandles[1].widthDp)
            assertEquals(840, holder.state.value.adWidthDp)
            assertEquals(1, factory.createdHandles[1].loadCalls)
        } finally {
            holder.release()
            scope.cancel()
        }
    }

    @Test
    fun `failure triggers exponential backoff retry while online and zero height, and recovers when back online`() {
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val scope = CoroutineScope(dispatcher)
        val factory = FakeBannerFactory().apply {
            autoFailCode = 3
        }
        val holder = BannerAdHolder(
            viewFactory = factory,
            scope = scope,
            ownsScope = false,
            featureFlags = FakeFeatureFlagsProvider()
        )
        try {
            holder.updateHostState(isVisible = true, isSdkInitialized = true, isNetworkConnected = true, availableWidthDp = 411)
            scheduler.advanceTimeBy(BannerAdHolder.DEFAULT_INITIAL_LOAD_DELAY_MS)
            scheduler.runCurrent()

            val handle = factory.createdHandles.single()
            assertEquals(1, handle.loadCalls)
            assertEquals(BannerLoadState.FAILED, holder.state.value.loadState)
            assertEquals(0, holder.state.value.reservedHeightDp)
            assertFalse(holder.state.value.showDivider)

            // Backoff #1 = 4s
            scheduler.advanceTimeBy(BannerAdHolder.DEFAULT_BASE_RETRY_DELAY_MS - 1L)
            assertEquals(1, handle.loadCalls)
            scheduler.advanceTimeBy(1L)
            scheduler.runCurrent()
            assertEquals(2, handle.loadCalls)

            // Backoff #2 = 8s
            scheduler.advanceTimeBy(BannerAdHolder.DEFAULT_BASE_RETRY_DELAY_MS * 2 - 1L)
            assertEquals(2, handle.loadCalls)
            scheduler.advanceTimeBy(1L)
            scheduler.runCurrent()
            assertEquals(3, handle.loadCalls)

            // Drop offline then reconnect when fill returns -> immediate reload succeeds!
            holder.updateHostState(isVisible = true, isSdkInitialized = true, isNetworkConnected = false, availableWidthDp = 411)
            handle.autoFailCode = null
            handle.autoDeliverSuccess = true
            holder.updateHostState(isVisible = true, isSdkInitialized = true, isNetworkConnected = true, availableWidthDp = 411)
            scheduler.advanceTimeBy(BannerAdHolder.DEFAULT_INITIAL_LOAD_DELAY_MS)
            scheduler.runCurrent()

            assertEquals(4, handle.loadCalls)
            assertEquals(BannerLoadState.LOADED, holder.state.value.loadState)
            assertEquals(60, holder.state.value.reservedHeightDp)
            assertTrue(holder.state.value.showDivider)
        } finally {
            holder.release()
            scope.cancel()
        }
    }
}
