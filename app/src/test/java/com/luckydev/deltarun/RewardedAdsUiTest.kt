package com.luckydev.deltarun

import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.ads.nativead.NativeAd
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ads.AdManager
import com.luckydev.deltarun.ads.AdShowRules
import com.luckydev.deltarun.ads.AdsUiState
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import com.luckydev.deltarun.config.LocalFeatureFlagsProvider
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.share.FitnessStatsShareData
import com.luckydev.deltarun.ui.LocalRewardUnavailableNotice
import com.luckydev.deltarun.ui.RewardUnavailableNotice
import com.luckydev.deltarun.ui.components.ShareStatsStudioDialog
import com.luckydev.deltarun.ui.components.WidgetUnlockDialog
import com.luckydev.deltarun.ui.launchRewardedAdFlow
import com.luckydev.deltarun.ui.screens.settings.SettingsAdsRewardsSection
import com.luckydev.deltarun.ui.theme.DeltaRunTheme
import com.luckydev.deltarun.widget.DeltaRunWidgetCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RewardedAdsUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var context: Context
    private val uiTestDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(uiTestDispatcher)
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeFeatureFlagsProvider(
        override var enableHumanAnatomyRenderer: Boolean = DefaultFeatureFlagsProvider.enableHumanAnatomyRenderer,
        override var enable3DMapView: Boolean = DefaultFeatureFlagsProvider.enable3DMapView,
        override var enableBannerAds: Boolean = DefaultFeatureFlagsProvider.enableBannerAds,
        override var enablePostRunInterstitialAds: Boolean = DefaultFeatureFlagsProvider.enablePostRunInterstitialAds,
        override var enableRewardedAds: Boolean = true,
        override var enableRewardedInterstitialAds: Boolean = true,
        override var enableAppOpenAds: Boolean = DefaultFeatureFlagsProvider.enableAppOpenAds,
        override var enableNativeAds: Boolean = DefaultFeatureFlagsProvider.enableNativeAds,
        override var preferRewardedOnRunCompleted: Boolean = false,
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

    @Test
    fun `settings focus mode row shows when rewarded enabled, hides when disabled, and displays status plus retry flow`() {
        var shouldSucceedNext = false
        var showCalls = 0
        var primaryReloadCalls = 0
        var backupReloadCalls = 0

        val fakeAdManager = object : AdManager {
            private val _focusActive = MutableStateFlow(false)
            private val _focusUntil = MutableStateFlow(0L)
            private val _uiState = MutableStateFlow(
                AdsUiState(rewardedStatus = AdLoadStatus.UNAVAILABLE, isNetworkConnected = true)
            )
            override val canRequestAdsFlow: StateFlow<Boolean> = MutableStateFlow(true)
            override val isPrivacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false)
            override val isNetworkConnected: StateFlow<Boolean> = MutableStateFlow(true)
            override val appOpenStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
            override val interstitialStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
            override val rewardedStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.UNAVAILABLE)
            override val rewardedInterstitialStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
            override val nativeStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
            override val nativeAd: StateFlow<NativeAd?> = MutableStateFlow(null)
            override val isRewardedReady: StateFlow<Boolean> = MutableStateFlow(false)
            override val isInterstitialReady: StateFlow<Boolean> = MutableStateFlow(false)
            override val proInsightsUnlocked: StateFlow<Boolean> = MutableStateFlow(false)
            override val shareAndExportUnlocked: StateFlow<Boolean> = MutableStateFlow(false)
            override val focusModeUntilMs: StateFlow<Long> = _focusUntil
            override val isFocusModeActive: StateFlow<Boolean> = _focusActive
            override val adsUiState: StateFlow<AdsUiState> = _uiState

            override fun initialize() = Unit
            override fun release() = Unit
            override fun requestConsentAndInitializeAds(activity: Activity) = Unit
            override fun showPrivacyOptionsForm(activity: Activity, onComplete: (String?) -> Unit) = onComplete(null)
            override fun resetSessionRewards() = Unit
            override fun setUiSurfaceBlocked(blocked: Boolean) = Unit
            override fun preloadAll() = Unit
            override fun retryAllAds() = Unit
            override fun markColdStartSplashFinished(activity: Activity) = Unit
            override fun enableForegroundAppOpenOnly() = Unit
            override fun suppressNextAppOpen() = Unit
            override fun isAdFreeFocusActive(): Boolean = _focusActive.value
            override fun canShowAutoRunAd(runElapsedMs: Long, nowMs: Long): Boolean = true
            override fun grantFocusWindow(minutes: Int) {
                _focusActive.value = true
                _focusUntil.value = minutes * 60_000L
            }
            override fun remainingFocusMinutes(): Int = if (_focusActive.value) 15 else 0
            override fun loadAppOpenAd() = Unit
            override fun showAppOpenIfAvailable(activity: Activity, onComplete: () -> Unit) = onComplete()
            override fun loadInterstitialAd() = Unit
            override fun showInterstitialAfterRun(activity: Activity, onComplete: () -> Unit) = onComplete()
            override fun loadRewardedAd(forceRetry: Boolean) {
                primaryReloadCalls++
            }
            override fun loadRewardedInterstitialAd(forceRetry: Boolean) {
                backupReloadCalls++
            }
            override fun showRewardedAd(
                activity: Activity,
                onRewardEarned: () -> Unit,
                onUnavailable: () -> Unit,
                onDismissed: () -> Unit
            ) {
                showCalls++
                if (shouldSucceedNext) {
                    onRewardEarned()
                } else {
                    onUnavailable()
                }
            }
            override fun showRewardedOnRunCompleted(activity: Activity, runElapsedMs: Long, onComplete: () -> Unit) = onComplete()
            override fun loadNativeAd(forceRetry: Boolean) = Unit
        }

        val adsState = mutableStateOf(fakeAdManager.adsUiState.value)
        val focusActiveState = mutableStateOf(false)
        val rewardedEnabledState = mutableStateOf(true)
        val rewardedInterstitialEnabledState = mutableStateOf(true)

        composeRule.setContent {
            val scope = rememberCoroutineScope()
            val snackbarHostState = remember { SnackbarHostState() }
            DeltaRunTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalFeatureFlagsProvider provides FakeFeatureFlagsProvider(
                        enableRewardedAds = rewardedEnabledState.value,
                        enableRewardedInterstitialAds = rewardedInterstitialEnabledState.value
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SettingsAdsRewardsSection(
                            isFocusModeActive = focusActiveState.value,
                            remainingFocusMinutes = 15,
                            proInsightsUnlocked = false,
                            adsUiState = adsState.value,
                            onActivateFocusMode = {
                                launchRewardedAdFlow(
                                    activity = composeRule.activity,
                                    adManager = fakeAdManager,
                                    coroutineScope = scope,
                                    snackbarHostState = snackbarHostState,
                                    unavailableMessage = context.getString(R.string.ad_unavailable_retry_msg),
                                    offlineMessage = context.getString(R.string.ads_offline_notice),
                                    retryLabel = context.getString(R.string.action_retry)
                                ) {
                                    fakeAdManager.grantFocusWindow(AdShowRules.FOCUS_WINDOW_MINUTES)
                                    focusActiveState.value = true
                                }
                            },
                            onUnlockOrExportCsv = {}
                        )
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("focus_mode_ad_status").assertIsDisplayed().assertTextEquals(context.getString(R.string.ad_status_unavailable))
        composeRule.onNodeWithTag("activate_focus_mode_button").assertIsDisplayed()

        composeRule.onNodeWithTag("activate_focus_mode_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, showCalls)
        assertFalse(focusActiveState.value)
        composeRule.onNodeWithText(context.getString(R.string.ad_unavailable_retry_msg)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_retry)).assertIsDisplayed()

        shouldSucceedNext = true
        composeRule.onNodeWithText(context.getString(R.string.action_retry)).performClick()
        composeRule.waitForIdle()
        assertEquals(1, primaryReloadCalls)
        assertEquals(1, backupReloadCalls)
        assertEquals(2, showCalls)
        assertTrue(focusActiveState.value)

        focusActiveState.value = false
        adsState.value = AdsUiState(rewardedStatus = AdLoadStatus.LOADING, isNetworkConnected = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("focus_mode_ad_status").assertTextEquals(context.getString(R.string.ad_status_loading))

        adsState.value = AdsUiState(rewardedStatus = AdLoadStatus.READY, isNetworkConnected = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("focus_mode_ad_status").assertTextEquals(context.getString(R.string.ad_status_ready))

        // Even if primary rewarded is UNAVAILABLE, backup rewarded interstitial READY keeps status Ready
        adsState.value = AdsUiState(
            rewardedStatus = AdLoadStatus.UNAVAILABLE,
            rewardedInterstitialStatus = AdLoadStatus.READY,
            isNetworkConnected = true
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("focus_mode_ad_status").assertTextEquals(context.getString(R.string.ad_status_ready))

        // Row remains visible if primary is off while backup is on; hides only when both are disabled
        rewardedEnabledState.value = false
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("activate_focus_mode_button").assertCountEquals(1)

        rewardedInterstitialEnabledState.value = false
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("activate_focus_mode_button").assertCountEquals(0)
    }

    @Test
    fun `widget unlock dialog and share stats dialog show loading state and in-dialog retry notice`() {
        var retried = false
        val spec = DeltaRunWidgetCatalog.proWidgets.first()
        var showShareDialog by mutableStateOf(false)
        var noticeState by mutableStateOf<RewardUnavailableNotice?>(null)

        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                CompositionLocalProvider(LocalRewardUnavailableNotice provides noticeState) {
                    if (!showShareDialog) {
                        WidgetUnlockDialog(
                            widgetSpec = spec,
                            rewardedAdStatus = AdLoadStatus.LOADING,
                            isNetworkConnected = true,
                            onConfirmUnlock = {},
                            onDismiss = {}
                        )
                    } else {
                        ShareStatsStudioDialog(
                            data = FitnessStatsShareData(
                                timeframe = StatsTimeframe.TODAY,
                                isHealthConnectLive = false,
                                steps = 4200L,
                                distanceMeters = 3200L,
                                caloriesKcal = 210,
                                activeMinutes = 25,
                                workoutsCount = 1,
                                elevationGainMeters = 18,
                                stepsGoalProgress = 0.42f,
                                distanceGoalProgress = 0.64f,
                                caloriesGoalProgress = 0.42f,
                                activeMinutesGoalProgress = 0.55f,
                                avgPaceSecPerKm = 310,
                                peakSpeedKmh = 14.2f,
                                activeStreakDays = 3,
                                estimatedVo2Max = 48,
                                fitnessTier = "PRO",
                                chartBuckets = emptyList()
                            ),
                            isShareUnlocked = false,
                            rewardedAdStatus = AdLoadStatus.UNAVAILABLE,
                            isNetworkConnected = true,
                            onWatchRewardedAd = {},
                            onDismiss = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("widget_unlock_confirm_btn").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.ad_status_loading)).assertIsDisplayed()

        showShareDialog = true
        noticeState = RewardUnavailableNotice(
            id = 101L,
            message = context.getString(R.string.ad_unavailable_retry_msg),
            retryLabel = context.getString(R.string.action_retry),
            onRetry = { retried = true }
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("share_unlock_rewarded_button").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.ad_unavailable_retry_msg)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.action_retry)).performClick()
        composeRule.waitForIdle()
        assertTrue(retried)
    }
}
