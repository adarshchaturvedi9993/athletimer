package com.luckydev.athletimer

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.luckydev.athletimer.data.local.AthletimerDatabase
import com.luckydev.athletimer.data.local.PreferencesRepository
import com.luckydev.athletimer.data.repository.HistoryRepository
import com.luckydev.athletimer.engine.StopwatchCoordinator
import com.luckydev.athletimer.engine.StopwatchEngine
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.map.MapNetworkState
import com.luckydev.athletimer.map.OfflineMapRepository
import com.luckydev.athletimer.ui.AthletimerViewModel
import com.luckydev.athletimer.ui.SettingsViewModel
import com.luckydev.athletimer.ui.legal.LegalCatalog
import com.luckydev.athletimer.update.GitHubUpdateChecker
import com.luckydev.athletimer.update.HttpResponse
import com.luckydev.athletimer.update.HttpTransport
import com.luckydev.athletimer.update.UpdateCheckError
import com.luckydev.athletimer.update.UpdateCheckResult
import com.luckydev.athletimer.update.UpdateConfig
import com.luckydev.athletimer.update.WhatsNewTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.UnknownHostException
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(ExperimentalCoroutinesApi::class)
class UpdateDataStoreAndLocalizationTest {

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

    @Test
    fun `auto check defaults to false and datastore persists update and whats new preferences`() = runTest {
        val repo = PreferencesRepository(context)
        repo.clearAll()

        val initial = repo.getInitialSettings()
        assertFalse(initial.autoCheckUpdates)
        assertEquals(0L, repo.getLastUpdateCheckEpochMs())
        assertEquals(0, repo.getLastSeenVersionCode())

        repo.setAutoCheckUpdates(true)
        repo.setLastUpdateCheckEpochMs(1_700_000_000_000L)
        repo.setLastSeenVersionCode(6)

        assertTrue(repo.settingsFlow.first().autoCheckUpdates)
        assertEquals(1_700_000_000_000L, repo.getLastUpdateCheckEpochMs())
        assertEquals(6, repo.getLastSeenVersionCode())

        repo.resetSettings()
        assertFalse(repo.settingsFlow.first().autoCheckUpdates)
        assertEquals(6, repo.getLastSeenVersionCode())

        repo.clearAll()
        assertEquals(0L, repo.getLastUpdateCheckEpochMs())
        assertEquals(0, repo.getLastSeenVersionCode())
    }

    @Test
    fun `privacy policy discloses api_github_com IP visibility and on-request update checks`() {
        val privacyText = LegalCatalog.privacyPolicy.sections.joinToString("\n") { section ->
            if (section.formatContactEmail) {
                context.getString(section.bodyRes, "TODO-add-your-email@example.com")
            } else {
                context.getString(section.bodyRes)
            }
        }
        assertTrue(privacyText.contains("api.github.com"))
        assertTrue(privacyText.contains("IP address"))
        assertTrue(privacyText.contains("Check for updates"))
        assertTrue(privacyText.contains("off by default", ignoreCase = true))
        assertTrue(privacyText.contains("last_crash.txt"))
        assertTrue(privacyText.contains("shared only if you choose to send it", ignoreCase = true))
    }

    @Test
    fun `all new update whats new feedback crash and privacy strings and changelog exist in English and Hindi`() {
        val hiConfig = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("hi"))
        }
        val hiContext = context.createConfigurationContext(hiConfig)

        val enChangelog = WhatsNewTracker.loadChangelog(context)
        val hiChangelog = WhatsNewTracker.loadChangelog(hiContext)
        assertTrue(enChangelog.size >= 2)
        assertEquals(enChangelog.map { it.versionCode }, hiChangelog.map { it.versionCode })
        assertTrue(enChangelog[0].versionCode > enChangelog[1].versionCode)
        assertNotEquals(enChangelog[0].highlights.first(), hiChangelog[0].highlights.first())

        val keysToVerify = listOf(
            R.string.update_check_row_title,
            R.string.update_check_row_desc,
            R.string.update_checking_status,
            R.string.update_auto_check_title,
            R.string.update_auto_check_desc,
            R.string.update_dialog_available_title,
            R.string.update_dialog_open_download,
            R.string.update_dialog_later,
            R.string.update_dialog_ok,
            R.string.update_dialog_uptodate_title,
            R.string.update_dialog_error_title,
            R.string.update_error_not_configured,
            R.string.update_error_offline,
            R.string.update_error_timeout,
            R.string.update_error_rate_limited,
            R.string.update_error_bad_response,
            R.string.update_snackbar_view_cta,
            R.string.whats_new_row_title,
            R.string.whats_new_row_desc,
            R.string.whats_new_dialog_title,
            R.string.whats_new_full_title,
            R.string.whats_new_dialog_cta,
            R.string.feedback_row_title,
            R.string.feedback_row_desc,
            R.string.feedback_dialog_title,
            R.string.feedback_dialog_body,
            R.string.feedback_include_crash_label,
            R.string.feedback_no_crash_saved,
            R.string.feedback_send_cta,
            R.string.feedback_email_subject_format,
            R.string.feedback_clipboard_label,
            R.string.feedback_no_email_app_copied,
            R.string.crash_reports_row_title,
            R.string.crash_reports_row_empty,
            R.string.crash_reports_dialog_title,
            R.string.crash_reports_dialog_empty,
            R.string.crash_reports_privacy_note,
            R.string.crash_reports_send_cta,
            R.string.crash_reports_clear_cta,
            R.string.crash_reports_close_cta,
            R.string.crash_reports_share_chooser,
            R.string.crash_reports_no_app,
            R.string.legal_privacy_sec_updates_heading,
            R.string.legal_privacy_sec_updates_body,
            R.string.legal_privacy_sec_delete_heading,
            R.string.legal_privacy_sec_delete_body
        )

        keysToVerify.forEach { resId ->
            val en = context.getString(resId)
            val hi = hiContext.getString(resId)
            assertTrue("English string empty for $resId", en.isNotBlank())
            assertTrue("Hindi string empty for $resId", hi.isNotBlank())
            assertNotEquals("Hindi string fell back to English for $resId ($en)", en, hi)
        }
    }

    @Test
    fun `viewmodels handle manual update check silent auto-check errors 24h window and whats new gating`() = runTest(testDispatcher) {
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, AthletimerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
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
        advanceUntilIdle()

        var fakeWallMs = 5_000_000L
        var httpCalls = 0
        var shouldFailOffline = false
        val checker = GitHubUpdateChecker(
            transport = HttpTransport { _, _, _ ->
                httpCalls++
                if (shouldFailOffline) throw UnknownHostException("offline")
                HttpResponse(
                    200,
                    """{"tag_name":"v2.10.0","html_url":"https://github.com/acme/athletimer/releases/tag/v2.10.0","body":"Big update"}"""
                )
            },
            ioDispatcher = testDispatcher,
            clock = { fakeWallMs },
            ownerProvider = { "acme" },
            repoProvider = { "athletimer" },
            currentVersionProvider = { "2.1.0" }
        )

        // Fresh install -> What's New never shows, silently sets versionCode 6
        val vmFresh = AthletimerViewModel(coordinator, fakeHistory, fakePrefs, fakeClock, checker)
        vmFresh.evaluateWhatsNewOnLaunch(currentVersionCode = 6)
        advanceUntilIdle()
        assertFalse(vmFresh.showWhatsNewDialog.value)
        assertEquals(6, fakePrefs.getLastSeenVersionCode())

        // Upgrade from 5 -> 6 -> shows once with minVersionCodeExclusive = 5
        fakePrefs.setLastSeenVersionCode(5)
        val vmUpgrade = AthletimerViewModel(coordinator, fakeHistory, fakePrefs, fakeClock, checker)
        vmUpgrade.evaluateWhatsNewOnLaunch(currentVersionCode = 6)
        advanceUntilIdle()
        assertTrue(vmUpgrade.showWhatsNewDialog.value)
        assertEquals(5, vmUpgrade.whatsNewMinVersionExclusive.value)
        assertEquals(6, fakePrefs.getLastSeenVersionCode())
        vmUpgrade.dismissWhatsNewDialog()
        assertFalse(vmUpgrade.showWhatsNewDialog.value)
        assertNull(vmUpgrade.whatsNewMinVersionExclusive.value)

        // Auto check disabled -> no HTTP call
        vmUpgrade.runAutoUpdateCheckIfDue()
        advanceUntilIdle()
        assertEquals(0, httpCalls)
        assertNull(vmUpgrade.autoAvailableUpdate.value)

        // Auto check enabled + offline -> silently ignored (no snackbar/error)
        fakePrefs.setAutoCheckUpdates(true)
        shouldFailOffline = true
        val vmAutoOffline = AthletimerViewModel(coordinator, fakeHistory, fakePrefs, fakeClock, checker)
        vmAutoOffline.runAutoUpdateCheckIfDue()
        advanceUntilIdle()
        assertEquals(1, httpCalls)
        assertNull(vmAutoOffline.autoAvailableUpdate.value)

        // Within 24h -> skipped even if network returns
        shouldFailOffline = false
        fakeWallMs += UpdateConfig.AUTO_CHECK_INTERVAL_MS - 10L
        val vmAutoTooSoon = AthletimerViewModel(coordinator, fakeHistory, fakePrefs, fakeClock, checker)
        vmAutoTooSoon.runAutoUpdateCheckIfDue()
        advanceUntilIdle()
        assertEquals(1, httpCalls)

        // Past 24h -> checks and exposes autoAvailableUpdate
        fakeWallMs += 20L
        val vmAutoDue = AthletimerViewModel(coordinator, fakeHistory, fakePrefs, fakeClock, checker)
        vmAutoDue.runAutoUpdateCheckIfDue()
        advanceUntilIdle()
        assertEquals(2, httpCalls)
        assertNotNull(vmAutoDue.autoAvailableUpdate.value)
        assertEquals("2.10.0", vmAutoDue.autoAvailableUpdate.value!!.displayVersion)

        // SettingsViewModel manual check shows real error or result
        val settingsVm = SettingsViewModel(coordinator, fakeHistory, fakePrefs, checker)
        shouldFailOffline = true
        settingsVm.checkForUpdatesManually()
        advanceUntilIdle()
        assertEquals(
            UpdateCheckResult.Failure(UpdateCheckError.Offline),
            settingsVm.uiState.value.dialogs.updateCheckResult
        )

        mapRepo.release()
        hc.release()
        db.close()
    }
}
