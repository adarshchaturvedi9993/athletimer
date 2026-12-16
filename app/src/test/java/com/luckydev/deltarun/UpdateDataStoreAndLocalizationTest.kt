package com.luckydev.deltarun

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.data.local.DeltaRunDatabase
import com.luckydev.deltarun.data.local.PreferencesRepository
import com.luckydev.deltarun.data.repository.HistoryRepository
import com.luckydev.deltarun.engine.StopwatchCoordinator
import com.luckydev.deltarun.engine.StopwatchEngine
import com.luckydev.deltarun.health.HealthConnectManager
import com.luckydev.deltarun.location.GpsRunTracker
import com.luckydev.deltarun.map.MapNetworkState
import com.luckydev.deltarun.map.OfflineMapRepository
import com.luckydev.deltarun.ui.DeltaRunViewModel
import com.luckydev.deltarun.ui.SettingsViewModel
import com.luckydev.deltarun.ui.legal.LegalCatalog
import com.luckydev.deltarun.update.GitHubUpdateChecker
import com.luckydev.deltarun.update.HttpResponse
import com.luckydev.deltarun.update.HttpTransport
import com.luckydev.deltarun.update.UpdateCheckError
import com.luckydev.deltarun.update.UpdateCheckResult
import com.luckydev.deltarun.update.UpdateConfig
import com.luckydev.deltarun.update.WhatsNewTracker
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
    fun `privacy policy discloses api_github_com only for GITHUB and omits GitHub for OPPO and PLAY`() {
        fun renderPrivacyText(channel: DistributionChannel): String =
            LegalCatalog.privacyPolicy(channel).sections.joinToString("\n") { section ->
                val heading = context.getString(section.headingRes)
                val body = if (section.formatContactEmail) {
                    context.getString(section.bodyRes, "manusforadarsh001@gmail.com")
                } else {
                    context.getString(section.bodyRes)
                }
                "$heading\n$body"
            }

        val githubPrivacyText = renderPrivacyText(DistributionChannel.GITHUB)
        assertTrue(githubPrivacyText.contains("api.github.com"))
        assertTrue(githubPrivacyText.contains("IP address"))
        assertTrue(githubPrivacyText.contains("Check for updates"))
        assertTrue(githubPrivacyText.contains("off by default", ignoreCase = true))
        assertTrue(githubPrivacyText.contains("last_crash.txt"))
        assertTrue(githubPrivacyText.contains("shared only if you choose to send it", ignoreCase = true))

        listOf(DistributionChannel.OPPO, DistributionChannel.PLAY).forEach { channel ->
            val privacyText = renderPrivacyText(channel)
            assertFalse("$channel privacy must not mention api.github.com", privacyText.contains("api.github.com"))
            assertFalse("$channel privacy must not mention GitHub", privacyText.contains("github", ignoreCase = true))
            assertFalse("$channel privacy must not mention Check for updates", privacyText.contains("Check for updates", ignoreCase = true))
            assertTrue("$channel privacy must still describe local crash reports", privacyText.contains("last_crash.txt"))
            assertTrue("$channel privacy must still describe user-initiated crash sharing", privacyText.contains("shared only if you choose to send it", ignoreCase = true))
        }
    }

    @Test
    fun `all update whats new feedback crash and privacy strings and changelog exist in English and non-English locales fall back to English`() {
        val fallbackConfig = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("hi"))
        }
        val fallbackContext = context.createConfigurationContext(fallbackConfig)

        val enChangelog = WhatsNewTracker.loadChangelog(context)
        val fallbackChangelog = WhatsNewTracker.loadChangelog(fallbackContext)
        assertEquals(1, enChangelog.size)
        assertEquals(enChangelog, fallbackChangelog)
        assertEquals("1.0.0", enChangelog.first().versionName)
        assertTrue(enChangelog.first().highlights.isNotEmpty())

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
            R.string.update_error_disabled_for_channel,
            R.string.update_snackbar_view_cta,
            R.string.whats_new_row_title,
            R.string.whats_new_row_desc,
            R.string.whats_new_dialog_title,
            R.string.whats_new_full_title,
            R.string.whats_new_dialog_cta,
            R.string.feedback_row_title,
            R.string.feedback_row_desc,
            R.string.feedback_row_desc_email,
            R.string.feedback_dialog_title,
            R.string.feedback_dialog_body,
            R.string.feedback_recipient_format,
            R.string.feedback_copy_email_desc,
            R.string.feedback_include_crash_label,
            R.string.feedback_no_crash_saved,
            R.string.feedback_send_cta,
            R.string.feedback_email_subject_format,
            R.string.feedback_clipboard_label,
            R.string.feedback_no_email_app_copied,
            R.string.legal_contact_email,
            R.string.legal_contact_email_cta,
            R.string.legal_contact_copy_cta,
            R.string.legal_contact_copied_toast,
            R.string.legal_privacy_email_subject,
            R.string.history_runs_count_badge,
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
            R.string.legal_privacy_sec_permissions_body,
            R.string.legal_privacy_sec_permissions_body_github,
            R.string.legal_privacy_sec_crash_reports_heading,
            R.string.legal_privacy_sec_crash_reports_body,
            R.string.legal_privacy_sec_updates_heading,
            R.string.legal_privacy_sec_updates_body,
            R.string.legal_privacy_sec_delete_heading,
            R.string.legal_privacy_sec_delete_body
        )

        keysToVerify.forEach { resId ->
            val en = context.getString(resId)
            val fallback = fallbackContext.getString(resId)
            assertTrue("English string empty for $resId", en.isNotBlank())
            assertEquals("Expected non-English locale to fall back to English for $resId", en, fallback)
        }
    }

    @Test
    fun `viewmodels handle manual update check silent auto-check errors 24h window and whats new gating`() = runTest(testDispatcher) {
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, DeltaRunDatabase::class.java)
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
                    """{"tag_name":"v2.10.0","html_url":"https://github.com/acme/deltarun/releases/tag/v2.10.0","body":"Big update"}"""
                )
            },
            ioDispatcher = testDispatcher,
            clock = { fakeWallMs },
            ownerProvider = { "acme" },
            repoProvider = { "deltarun" },
            currentVersionProvider = { "2.1.0" },
            distributionChannel = DistributionChannel.GITHUB
        )

        // Fresh install -> What's New never shows, silently sets versionCode 6
        val vmFresh = DeltaRunViewModel(
            coordinator = coordinator,
            historyRepository = fakeHistory,
            preferencesRepository = fakePrefs,
            clock = fakeClock,
            distributionChannel = DistributionChannel.GITHUB,
            updateChecker = checker
        )
        vmFresh.evaluateWhatsNewOnLaunch(currentVersionCode = 6)
        advanceUntilIdle()
        assertFalse(vmFresh.showWhatsNewDialog.value)
        assertEquals(6, fakePrefs.getLastSeenVersionCode())

        // Upgrade from 5 -> 6 -> shows once with minVersionCodeExclusive = 5
        fakePrefs.setLastSeenVersionCode(5)
        val vmUpgrade = DeltaRunViewModel(
            coordinator = coordinator,
            historyRepository = fakeHistory,
            preferencesRepository = fakePrefs,
            clock = fakeClock,
            distributionChannel = DistributionChannel.GITHUB,
            updateChecker = checker
        )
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
        val vmAutoOffline = DeltaRunViewModel(
            coordinator = coordinator,
            historyRepository = fakeHistory,
            preferencesRepository = fakePrefs,
            clock = fakeClock,
            distributionChannel = DistributionChannel.GITHUB,
            updateChecker = checker
        )
        vmAutoOffline.runAutoUpdateCheckIfDue()
        advanceUntilIdle()
        assertEquals(1, httpCalls)
        assertNull(vmAutoOffline.autoAvailableUpdate.value)

        // Within 24h -> skipped even if network returns
        shouldFailOffline = false
        fakeWallMs += UpdateConfig.AUTO_CHECK_INTERVAL_MS - 10L
        val vmAutoTooSoon = DeltaRunViewModel(
            coordinator = coordinator,
            historyRepository = fakeHistory,
            preferencesRepository = fakePrefs,
            clock = fakeClock,
            distributionChannel = DistributionChannel.GITHUB,
            updateChecker = checker
        )
        vmAutoTooSoon.runAutoUpdateCheckIfDue()
        advanceUntilIdle()
        assertEquals(1, httpCalls)

        // Past 24h -> checks and exposes autoAvailableUpdate
        fakeWallMs += 20L
        val vmAutoDue = DeltaRunViewModel(
            coordinator = coordinator,
            historyRepository = fakeHistory,
            preferencesRepository = fakePrefs,
            clock = fakeClock,
            distributionChannel = DistributionChannel.GITHUB,
            updateChecker = checker
        )
        vmAutoDue.runAutoUpdateCheckIfDue()
        advanceUntilIdle()
        assertEquals(2, httpCalls)
        assertNotNull(vmAutoDue.autoAvailableUpdate.value)
        assertEquals("2.10.0", vmAutoDue.autoAvailableUpdate.value!!.displayVersion)

        // SettingsViewModel manual check shows real error or result
        val settingsVm = SettingsViewModel(
            coordinator = coordinator,
            historyRepository = fakeHistory,
            preferencesRepository = fakePrefs,
            distributionChannel = DistributionChannel.GITHUB,
            updateChecker = checker
        )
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
