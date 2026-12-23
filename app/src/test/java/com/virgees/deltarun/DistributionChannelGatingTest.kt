package com.virgees.deltarun

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.virgees.deltarun.config.DistributionChannel
import com.virgees.deltarun.engine.StopwatchCoordinator
import com.virgees.deltarun.engine.StopwatchEngine
import com.virgees.deltarun.health.HealthConnectManager
import com.virgees.deltarun.location.GpsRunTracker
import com.virgees.deltarun.map.MapNetworkState
import com.virgees.deltarun.map.OfflineMapRepository
import com.virgees.deltarun.ui.DeltaRunViewModel
import com.virgees.deltarun.ui.SettingsViewModel
import com.virgees.deltarun.update.GitHubUpdateChecker
import com.virgees.deltarun.update.HttpResponse
import com.virgees.deltarun.update.HttpTransport
import com.virgees.deltarun.update.UpdateCheckError
import com.virgees.deltarun.update.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(ExperimentalCoroutinesApi::class)
class DistributionChannelGatingTest {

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
}
