package com.luckydev.athletimer

import android.app.Activity
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.ads.AdShowRules
import com.luckydev.athletimer.ads.AdsUiState
import com.luckydev.athletimer.ads.AthletimerAdManager
import com.luckydev.athletimer.config.FeatureFlags
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.ui.StopwatchUiState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdShowRulesAndConsentTest {

    @Before
    fun setup() {
        FeatureFlags.resetToDefaults()
    }

    @After
    fun tearDown() {
        FeatureFlags.resetToDefaults()
    }

    @Test
    fun `ads ui state defaults to idle formats and locked gates`() {
        val state = AdsUiState()
        assertEquals(AdLoadStatus.IDLE, state.appOpenStatus)
        assertEquals(AdLoadStatus.IDLE, state.interstitialStatus)
        assertEquals(AdLoadStatus.IDLE, state.rewardedStatus)
        assertEquals(AdLoadStatus.IDLE, state.rewardedInterstitialStatus)
        assertEquals(AdLoadStatus.IDLE, state.nativeStatus)
        assertEquals(true, state.isNetworkConnected)
        assertFalse(state.canRequestAds)
        assertFalse(state.isSdkInitialized)
        assertFalse(state.shareAndExportUnlocked)
        assertFalse(state.proInsightsUnlocked)
    }

    @Test
    fun `ump consent gate keeps mobile ads uninitialized and blocks ads before consent`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val adManager = AthletimerAdManager(app) { false }
        try {
            adManager.initialize()
            adManager.preloadAll()

            val state = adManager.adsUiState.value
            assertFalse(state.isSdkInitialized)
            assertFalse(state.canRequestAds)
            assertEquals(AdLoadStatus.IDLE, state.appOpenStatus)
            assertEquals(AdLoadStatus.IDLE, state.interstitialStatus)
            assertEquals(AdLoadStatus.IDLE, state.rewardedStatus)
            assertEquals(AdLoadStatus.IDLE, state.rewardedInterstitialStatus)
            assertEquals(AdLoadStatus.IDLE, state.nativeStatus)

            // Full-screen callbacks execute immediately without showing any ad before consent
            var appOpenCallbackInvoked = false
            var postRunCallbackInvoked = false
            FeatureFlags.enableAll()
            adManager.showAppOpenIfAvailable(activity) { appOpenCallbackInvoked = true }
            adManager.showInterstitialAfterRun(activity) { postRunCallbackInvoked = true }
            assertTrue(appOpenCallbackInvoked)
            assertTrue(postRunCallbackInvoked)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `ad show rules block interruptive ads while running or paused and respect cooldowns`() {
        var uiState = StopwatchUiState(status = StopwatchStatus.READY)
        val rules = AdShowRules(
            shouldBlockInterruptiveAd = {
                uiState.status == StopwatchStatus.RUNNING ||
                    uiState.status == StopwatchStatus.PAUSED ||
                    uiState.pendingStopConfirmation ||
                    uiState.pendingDiscardConfirmation ||
                    uiState.interruptedSession != null
            }
        )
        FeatureFlags.enableAll()
        val now = 2_000_000L

        // Blocked while RUNNING
        uiState = uiState.copy(status = StopwatchStatus.RUNNING)
        assertFalse(rules.canShowAppOpen(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowInterstitialAfterRun(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowAutoRunAd(runElapsedMs = 30_000L, nowMs = now))

        // Blocked while PAUSED
        uiState = uiState.copy(status = StopwatchStatus.PAUSED)
        assertFalse(rules.canShowAppOpen(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowInterstitialAfterRun(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertFalse(rules.canShowAutoRunAd(runElapsedMs = 30_000L, nowMs = now))

        // Allowed once COMPLETED and free of confirmations
        uiState = uiState.copy(status = StopwatchStatus.COMPLETED)
        assertTrue(rules.canShowAppOpen(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertTrue(rules.canShowInterstitialAfterRun(nowMs = now, isShowingFullScreenAd = false, isConsentFlowInProgress = false))
        assertTrue(rules.canShowAutoRunAd(runElapsedMs = 30_000L, nowMs = now))

        // Cooldown enforcement across Interstitial, AutoRun, and AppOpen
        rules.recordInterstitialShown(now)
        assertFalse(
            rules.canShowInterstitialAfterRun(
                nowMs = now + AdShowRules.INTERSTITIAL_COOLDOWN_MS - 500L,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )
        assertFalse(
            rules.canShowAutoRunAd(
                runElapsedMs = 30_000L,
                nowMs = now + AdShowRules.AUTO_RUN_AD_COOLDOWN_MS - 500L
            )
        )
        assertTrue(
            rules.canShowInterstitialAfterRun(
                nowMs = now + AdShowRules.INTERSTITIAL_COOLDOWN_MS,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )

        rules.recordAppOpenShown(now)
        assertFalse(
            rules.canShowAppOpen(
                nowMs = now + AdShowRules.APP_OPEN_COOLDOWN_MS - 500L,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )
        assertTrue(
            rules.canShowAppOpen(
                nowMs = now + AdShowRules.APP_OPEN_COOLDOWN_MS,
                isShowingFullScreenAd = false,
                isConsentFlowInProgress = false
            )
        )
    }
}
