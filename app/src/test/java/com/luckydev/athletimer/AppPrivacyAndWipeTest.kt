package com.luckydev.athletimer

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckydev.athletimer.data.local.AthletimerDatabase
import com.luckydev.athletimer.data.local.PreferencesRepository
import com.luckydev.athletimer.data.repository.HistoryRepository
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.map.MapNetworkState
import com.luckydev.athletimer.map.OfflineMapRepository
import com.luckydev.athletimer.share.SocialShareDispatcher
import com.luckydev.athletimer.ui.HistoryUiState
import com.luckydev.athletimer.ui.screens.settings.PRIVACY_POLICY_URL
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppPrivacyAndWipeTest {

    private lateinit var context: Context
    private lateinit var db: AthletimerDatabase
    private lateinit var repository: HistoryRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AthletimerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HistoryRepository(db.stopwatchSessionDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app identity matches Athletimer com luckydev stopwatch and version 2_0_3`() {
        assertEquals("Athletimer", context.getString(R.string.app_name))
        assertEquals("com.luckydev.stopwatch", BuildConfig.APPLICATION_ID)
        assertEquals(5, BuildConfig.VERSION_CODE)
        assertEquals("2.0.3", BuildConfig.VERSION_NAME)

        val loadingState: HistoryUiState = HistoryUiState.Loading
        val emptyState: HistoryUiState = HistoryUiState.Empty(hasAnySessions = false)
        assertTrue(loadingState is HistoryUiState.Loading)
        assertEquals(false, (emptyState as HistoryUiState.Empty).hasAnySessions)
    }

    @Test
    fun `privacy policy url constant and strings accurately describe local storage and google admob`() {
        assertTrue(PRIVACY_POLICY_URL.startsWith("https://"))
        val aboutPrivacy = context.getString(R.string.about_privacy_statement)
        assertTrue(aboutPrivacy.contains("Google AdMob"))
        assertTrue(aboutPrivacy.contains("device"))

        val hcPrivacy = context.getString(R.string.hc_rationale_privacy_desc)
        assertTrue(hcPrivacy.contains("Google AdMob"))
    }

    @Test
    fun `delete all data helpers clear room history datastore prefs map cache and saved share files`() = runTest {
        val prefsRepo = PreferencesRepository(context)
        val mapRepo = OfflineMapRepository(
            context = context,
            backend = FakeOfflineMapBackend(),
            initialNetworkDetector = { MapNetworkState.ONLINE_WIFI }
        )

        repository.saveSession(SprintDistance.D100M, 11_300L, timestampMs = 5_000L)
        prefsRepo.setThemeMode(ThemeMode.DARK)
        prefsRepo.setCustomRunConfig(targetMeters = 1500, gpsEnabled = false, targetTimeSeconds = 320)
        prefsRepo.markInitialPermissionsPrompted()
        prefsRepo.unlockProWidget(AthletimerWidgetCatalog.ID_DAILY_STEPS)

        val offlineDbFile = File(context.filesDir, "mbgl-offline.db").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        val highlightFile = File(context.cacheDir, "shared_highlights/delete_test.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(5, 6, 7, 8))
        }
        val csvExportFile = File(context.cacheDir, "shared_exports/delete_test.csv").apply {
            parentFile?.mkdirs()
            writeText("a,b\n1,2\n")
        }

        assertEquals(1, repository.totalSessionCount.first())
        assertTrue(offlineDbFile.exists())
        assertTrue(highlightFile.exists())
        assertTrue(csvExportFile.exists())

        repository.clearAllHistory()
        prefsRepo.clearAll()
        mapRepo.clearCacheAndWait()
        SocialShareDispatcher.clearSavedShareFiles(context)

        assertEquals(0, repository.totalSessionCount.first())
        assertEquals(AppSettings(), prefsRepo.getInitialSettings())
        assertEquals(emptySet<String>(), prefsRepo.getUnlockedProWidgets())
        assertEquals(false, prefsRepo.hasPromptedInitialPermissionsFlow.first())
        assertEquals(false, offlineDbFile.exists())
        assertEquals(false, File(context.cacheDir, "shared_highlights").exists())
        assertEquals(false, File(context.cacheDir, "shared_exports").exists())
        assertEquals(0, mapRepo.uiState.value.regionCount)
        mapRepo.release()
    }
}
