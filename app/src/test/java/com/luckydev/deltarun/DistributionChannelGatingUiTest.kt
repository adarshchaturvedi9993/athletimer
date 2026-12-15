package com.luckydev.deltarun

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ads.AdManager
import com.luckydev.deltarun.ads.AdsUiState
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.config.LocalDistributionChannel
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.engine.StopwatchCoordinator
import com.luckydev.deltarun.engine.StopwatchEngine
import com.luckydev.deltarun.health.HealthConnectManager
import com.luckydev.deltarun.location.GpsRunTracker
import com.luckydev.deltarun.map.MapNetworkState
import com.luckydev.deltarun.map.OfflineMapRepository
import com.luckydev.deltarun.ui.DeltaRunRootLifecycleEffects
import com.luckydev.deltarun.ui.DeltaRunRootStageDialogs
import com.luckydev.deltarun.ui.DeltaRunViewModel
import com.luckydev.deltarun.ui.SettingsViewModel
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.components.SendFeedbackDialog
import com.luckydev.deltarun.ui.legal.LegalDocumentType
import com.luckydev.deltarun.ui.screens.LegalDocumentScreen
import com.luckydev.deltarun.ui.screens.SettingsScreen
import com.luckydev.deltarun.ui.theme.DeltaRunTheme
import com.luckydev.deltarun.update.GitHubReleaseInfo
import com.luckydev.deltarun.update.GitHubUpdateChecker
import com.luckydev.deltarun.update.HttpResponse
import com.luckydev.deltarun.update.HttpTransport
import com.luckydev.deltarun.update.UpdateCheckError
import com.luckydev.deltarun.update.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(ExperimentalCoroutinesApi::class)
class DistributionChannelGatingUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var context: Context
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildDeps(
        channel: DistributionChannel,
        onHttpCall: () -> Unit = {}
    ): TestDeps {
        val fakePrefs = FakePreferencesRepository()
        val fakeHistory = FakeHistoryRepository()
        val fakeClock = FakeMonotonicClock()
        val mapRepo = OfflineMapRepository(context, FakeOfflineMapBackend()) { MapNetworkState.OFFLINE }
        val hc = HealthConnectManager(context)
        val coordinator = StopwatchCoordinator(
            appContext = context,
            engine = StopwatchEngine(clock = fakeClock),
            gpsRunTracker = GpsRunTracker(),
            historyRepository = fakeHistory,
            preferencesRepository = fakePrefs,
            tickSoundPlayer = FakeTickSoundPlayer(),
            voiceCoach = FakeVoiceCoach(),
            offlineMapRepository = mapRepo,
            healthConnectManager = hc,
            clock = fakeClock
        )
        val checker = GitHubUpdateChecker(
            transport = HttpTransport { _, _, _ ->
                onHttpCall()
                HttpResponse(
                    200,
                    """{"tag_name":"v2.10.0","html_url":"https://github.com/acme/deltarun/releases/tag/v2.10.0","body":"Release notes"}"""
                )
            },
            ioDispatcher = testDispatcher,
            clock = { 5_000_000L },
            ownerProvider = { "acme" },
            repoProvider = { "deltarun" },
            currentVersionProvider = { "2.1.0" },
            distributionChannel = channel
        )
        return TestDeps(fakePrefs, fakeHistory, fakeClock, mapRepo, hc, coordinator, checker)
    }

    private data class TestDeps(
        val fakePrefs: FakePreferencesRepository,
        val fakeHistory: FakeHistoryRepository,
        val fakeClock: FakeMonotonicClock,
        val mapRepo: OfflineMapRepository,
        val hc: HealthConnectManager,
        val coordinator: StopwatchCoordinator,
        val checker: GitHubUpdateChecker
    ) {
        fun close() {
            mapRepo.release()
            hc.release()
        }
    }

    private class FakeNoOpAdManager : AdManager {
        override val canRequestAdsFlow: StateFlow<Boolean> = MutableStateFlow(false)
        override val isPrivacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false)
        override val isNetworkConnected: StateFlow<Boolean> = MutableStateFlow(false)
        override val appOpenStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
        override val interstitialStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
        override val rewardedStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
        override val rewardedInterstitialStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
        override val nativeStatus: StateFlow<AdLoadStatus> = MutableStateFlow(AdLoadStatus.IDLE)
        override val nativeAd: StateFlow<com.google.android.gms.ads.nativead.NativeAd?> = MutableStateFlow(null)
        override val isRewardedReady: StateFlow<Boolean> = MutableStateFlow(false)
        override val isRewardedInterstitialReady: StateFlow<Boolean> = MutableStateFlow(false)
        override val isInterstitialReady: StateFlow<Boolean> = MutableStateFlow(false)
        override val proInsightsUnlocked: StateFlow<Boolean> = MutableStateFlow(false)
        override val shareAndExportUnlocked: StateFlow<Boolean> = MutableStateFlow(false)
        override val focusModeUntilMs: StateFlow<Long> = MutableStateFlow(0L)
        override val isFocusModeActive: StateFlow<Boolean> = MutableStateFlow(false)
        override val adsUiState: StateFlow<AdsUiState> = MutableStateFlow(AdsUiState())
        override fun initialize() = Unit
        override fun release() = Unit
        override fun requestConsentAndInitializeAds(activity: android.app.Activity) = Unit
        override fun showPrivacyOptionsForm(activity: android.app.Activity, onComplete: (String?) -> Unit) = onComplete(null)
        override fun resetSessionRewards() = Unit
        override fun setUiSurfaceBlocked(blocked: Boolean) = Unit
        override fun preloadAll() = Unit
        override fun retryAllAds() = Unit
        override fun markColdStartSplashFinished(activity: android.app.Activity) = Unit
        override fun enableForegroundAppOpenOnly() = Unit
        override fun isAdFreeFocusActive(): Boolean = false
        override fun canShowAutoRunAd(runElapsedMs: Long, nowMs: Long): Boolean = false
        override fun remainingFocusMinutes(): Int = 0
        override fun loadAppOpenAd() = Unit
        override fun showAppOpenIfAvailable(activity: android.app.Activity, onComplete: () -> Unit) = onComplete()
        override fun loadInterstitialAd() = Unit
        override fun showInterstitialAfterRun(activity: android.app.Activity, onComplete: () -> Unit) = onComplete()
        override fun loadRewardedAd(forceRetry: Boolean) = Unit
        override fun showRewardedAd(
            activity: android.app.Activity,
            onRewardEarned: () -> Unit,
            onUnavailable: () -> Unit,
            onDismissed: () -> Unit
        ) = Unit
        override fun showRewardedOnRunCompleted(
            activity: android.app.Activity,
            runElapsedMs: Long,
            onComplete: () -> Unit
        ) = onComplete()
        override fun loadRewardedInterstitialAd(forceRetry: Boolean) = Unit
        override fun showRewardedInterstitialAd(
            activity: android.app.Activity,
            onRewardEarned: () -> Unit,
            onUnavailable: () -> Unit,
            onDismissed: () -> Unit
        ) = Unit
        override fun loadNativeAd(forceRetry: Boolean) = Unit
    }

    @Test
    fun `settings UI hides update row and switch for OPPO`() = verifySettingsUiForChannel(DistributionChannel.OPPO)

    @Test
    fun `settings UI hides update row and switch for PLAY`() = verifySettingsUiForChannel(DistributionChannel.PLAY)

    @Test
    fun `settings UI shows update row and switch for GITHUB`() = verifySettingsUiForChannel(DistributionChannel.GITHUB)

    private fun verifySettingsUiForChannel(channel: DistributionChannel) = runTest(testDispatcher) {
        val deps = buildDeps(channel)
        advanceUntilIdle()
        val settingsVm = SettingsViewModel(
            coordinator = deps.coordinator,
            historyRepository = deps.fakeHistory,
            preferencesRepository = deps.fakePrefs,
            distributionChannel = channel,
            updateChecker = deps.checker,
            ioDispatcher = testDispatcher
        )

        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDistributionChannel provides channel) {
                    SettingsScreen(
                        settingsViewModel = settingsVm,
                        isFocusModeActive = false,
                        remainingFocusMinutes = 0,
                        proInsightsUnlocked = false,
                        onActivateFocusMode = {},
                        onUnlockOrExportCsv = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        if (channel == DistributionChannel.GITHUB) {
            composeRule.onNodeWithTag("check_updates_row").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("auto_check_updates_switch").performScrollTo().assertIsDisplayed()
        } else {
            composeRule.onAllNodesWithTag("check_updates_row").assertCountEquals(0)
            composeRule.onAllNodesWithTag("auto_check_updates_switch").assertCountEquals(0)
            composeRule.onAllNodesWithText("Check for updates", ignoreCase = true).assertCountEquals(0)
            composeRule.onAllNodesWithText("api.github.com", substring = true, ignoreCase = true).assertCountEquals(0)
        }

        // What's new, Send feedback, Local Crash Report, and Legal remain available in ALL channels
        composeRule.onNodeWithTag("whats_new_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("send_feedback_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("crash_reports_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("legal_privacy_policy_row").performScrollTo().assertIsDisplayed()

        deps.close()
    }

    @Test
    fun `auto check and manual check and network calls are suppressed for OPPO and PLAY and enabled for GITHUB`() = runTest(testDispatcher) {
        DistributionChannel.entries.forEach { channel ->
            var httpCalls = 0
            val deps = buildDeps(channel) { httpCalls++ }
            advanceUntilIdle()
            deps.fakePrefs.setAutoCheckUpdates(true)

            val mainVm = DeltaRunViewModel(
                coordinator = deps.coordinator,
                historyRepository = deps.fakeHistory,
                preferencesRepository = deps.fakePrefs,
                clock = deps.fakeClock,
                distributionChannel = channel,
                updateChecker = deps.checker,
                ioDispatcher = testDispatcher
            )
            val settingsVm = SettingsViewModel(
                coordinator = deps.coordinator,
                historyRepository = deps.fakeHistory,
                preferencesRepository = deps.fakePrefs,
                distributionChannel = channel,
                updateChecker = deps.checker,
                ioDispatcher = testDispatcher
            )

            // 1. Direct checker guard
            val directResult = deps.checker.checkForUpdates()
            if (channel == DistributionChannel.GITHUB) {
                assertTrue(directResult is UpdateCheckResult.UpdateAvailable)
                assertEquals(1, httpCalls)
            } else {
                assertEquals(UpdateCheckResult.Failure(UpdateCheckError.DisabledForDistribution), directResult)
                assertEquals(0, httpCalls)
            }

            // 2. Startup auto-check via DeltaRunViewModel
            mainVm.runAutoUpdateCheckIfDue()
            advanceUntilIdle()
            if (channel == DistributionChannel.GITHUB) {
                assertEquals(2, httpCalls)
                assertNotNull(mainVm.autoAvailableUpdate.value)
            } else {
                assertEquals(0, httpCalls)
                assertNull(mainVm.autoAvailableUpdate.value)
            }

            // 3. Manual check via SettingsViewModel
            settingsVm.checkForUpdatesManually()
            advanceUntilIdle()
            if (channel == DistributionChannel.GITHUB) {
                assertEquals(3, httpCalls)
                assertTrue(settingsVm.uiState.value.dialogs.updateCheckResult is UpdateCheckResult.UpdateAvailable)
            } else {
                assertEquals(0, httpCalls)
                assertNull(settingsVm.uiState.value.dialogs.updateCheckResult)
                assertFalse(settingsVm.uiState.value.dialogs.isCheckingUpdates)
            }

            deps.close()
        }
    }

    @Test
    fun `update available banner and dialog suppressed for OPPO`() =
        verifyUpdateBannerAndDialogForChannel(DistributionChannel.OPPO)

    @Test
    fun `update available banner and dialog suppressed for PLAY`() =
        verifyUpdateBannerAndDialogForChannel(DistributionChannel.PLAY)

    @Test
    fun `update available banner and dialog shown for GITHUB`() =
        verifyUpdateBannerAndDialogForChannel(DistributionChannel.GITHUB)

    private fun verifyUpdateBannerAndDialogForChannel(channel: DistributionChannel) = runTest(testDispatcher) {
        val fakeRelease = GitHubReleaseInfo(
            tagName = "v2.10.0",
            displayVersion = "2.10.0",
            title = "DeltaRun v2.10.0",
            releaseNotesPlainText = "New release notes",
            htmlUrl = "https://github.com/acme/deltarun/releases/tag/v2.10.0",
            isPreRelease = false
        )
        val deps = buildDeps(channel)
        advanceUntilIdle()
        val mainVm = DeltaRunViewModel(
            coordinator = deps.coordinator,
            historyRepository = deps.fakeHistory,
            preferencesRepository = deps.fakePrefs,
            clock = deps.fakeClock,
            distributionChannel = channel,
            updateChecker = deps.checker,
            ioDispatcher = testDispatcher
        )
        val settingsVm = SettingsViewModel(
            coordinator = deps.coordinator,
            historyRepository = deps.fakeHistory,
            preferencesRepository = deps.fakePrefs,
            distributionChannel = channel,
            updateChecker = deps.checker,
            ioDispatcher = testDispatcher
        )
        val snackbarHostState = SnackbarHostState()

        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                DeltaRunRootLifecycleEffects(
                    activity = composeRule.activity,
                    viewModel = mainVm,
                    settingsViewModel = settingsVm,
                    adManager = FakeNoOpAdManager(),
                    stopwatchState = StopwatchUiState(),
                    settings = AppSettings(),
                    isDark = false,
                    showSplash = false,
                    needsLegalConsent = false,
                    showWarmUpGuide = false,
                    showCoolDownGuide = false,
                    hasActiveModal = false,
                    supportsSelfUpdateCheck = channel.supportsSelfUpdateCheck,
                    autoAvailableUpdate = fakeRelease,
                    snackbarHostState = snackbarHostState,
                    onShowCoolDownGuide = {}
                )
                DeltaRunRootStageDialogs(
                    activity = composeRule.activity,
                    viewModel = mainVm,
                    stopwatchState = StopwatchUiState(),
                    animationsEnabled = false,
                    showSplash = false,
                    needsLegalConsent = false,
                    showWarmUpGuide = false,
                    showCoolDownGuide = false,
                    hasOtherModal = false,
                    showVolumeMusicDialog = false,
                    showWhatsNewDialog = false,
                    whatsNewMinVersionExclusive = null,
                    onboardingLegalDoc = null,
                    supportsSelfUpdateCheck = channel.supportsSelfUpdateCheck,
                    autoUpdateDialogRelease = fakeRelease,
                    onDismissOnboardingLegalDoc = {}
                )
            }
        }
        composeRule.waitForIdle()

        if (channel == DistributionChannel.GITHUB) {
            composeRule.onNodeWithTag("update_available_dialog").assertIsDisplayed()
            assertNotNull(snackbarHostState.currentSnackbarData)
        } else {
            composeRule.onAllNodesWithTag("update_available_dialog").assertCountEquals(0)
            assertNull(snackbarHostState.currentSnackbarData)
        }

        deps.close()
    }

    @Test
    fun `in-app privacy policy screen omits github for OPPO`() =
        verifyPrivacyPolicyScreenForChannel(DistributionChannel.OPPO)

    @Test
    fun `in-app privacy policy screen omits github for PLAY`() =
        verifyPrivacyPolicyScreenForChannel(DistributionChannel.PLAY)

    @Test
    fun `in-app privacy policy screen includes api_github_com for GITHUB`() =
        verifyPrivacyPolicyScreenForChannel(DistributionChannel.GITHUB)

    private fun verifyPrivacyPolicyScreenForChannel(channel: DistributionChannel) {
        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                CompositionLocalProvider(LocalDistributionChannel provides channel) {
                    LegalDocumentScreen(
                        docType = LegalDocumentType.PRIVACY_POLICY,
                        onBack = {},
                        distributionChannel = channel
                    )
                }
            }
        }
        composeRule.waitForIdle()

        if (channel == DistributionChannel.GITHUB) {
            composeRule.onNodeWithText("6. Update Checks & Local Crash Reports").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("api.github.com", substring = true).performScrollTo().assertIsDisplayed()
        } else {
            composeRule.onNodeWithText("6. Local Crash Reports").performScrollTo().assertIsDisplayed()
            composeRule.onAllNodesWithText("api.github.com", substring = true, ignoreCase = true).assertCountEquals(0)
            composeRule.onAllNodesWithText("github", substring = true, ignoreCase = true).assertCountEquals(0)
        }
        composeRule.onNodeWithText(
            "If the app crashes, technical details are written only to the local last_crash.txt file",
            substring = true
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("legal_contact_email_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("legal_contact_copy_button").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("manusforadarsh001@gmail.com", substring = true).fetchSemanticsNodes().let {
            assertTrue("Expected developer contact email to be rendered", it.isNotEmpty())
        }
    }

    @Test
    fun `send feedback dialog displays developer email and copies to clipboard`() {
        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                SendFeedbackDialog(
                    lastCrashReport = null,
                    onSendFeedback = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("send_feedback_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("To: manusforadarsh001@gmail.com").assertIsDisplayed()
        composeRule.onNodeWithTag("feedback_copy_email_button").assertIsDisplayed().performClick()

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals(
            "manusforadarsh001@gmail.com",
            clipboard.primaryClip?.getItemAt(0)?.text?.toString()
        )
    }

    @Test
    fun `PRIVACY_POLICY_md omits github and mentions last_crash_txt`() {
        val privacyMd = listOf(File("../PRIVACY_POLICY.md"), File("PRIVACY_POLICY.md")).firstOrNull { it.exists() }
        assertNotNull("Expected PRIVACY_POLICY.md to exist in repository root", privacyMd)
        val mdText = privacyMd!!.readText(Charsets.UTF_8)
        assertFalse("PRIVACY_POLICY.md must not mention api.github.com", mdText.contains("api.github.com", ignoreCase = true))
        assertFalse("PRIVACY_POLICY.md must not mention GitHub", mdText.contains("github", ignoreCase = true))
        assertTrue(mdText.contains("last_crash.txt"))
    }
}
