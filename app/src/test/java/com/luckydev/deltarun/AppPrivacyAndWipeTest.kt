package com.luckydev.deltarun

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.data.local.DeltaRunDatabase
import com.luckydev.deltarun.data.local.PreferencesRepository
import com.luckydev.deltarun.data.repository.HistoryRepository
import com.luckydev.deltarun.diagnostics.LocalCrashReporter
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.ThemeMode
import com.luckydev.deltarun.map.MapNetworkState
import com.luckydev.deltarun.map.OfflineMapRepository
import com.luckydev.deltarun.share.SocialShareDispatcher
import com.luckydev.deltarun.ui.HistoryUiState
import com.luckydev.deltarun.ui.legal.LegalCatalog
import com.luckydev.deltarun.ui.legal.LegalConfig
import com.luckydev.deltarun.ui.legal.LegalDocumentType
import com.luckydev.deltarun.widget.DeltaRunWidgetCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    private lateinit var db: DeltaRunDatabase
    private lateinit var repository: HistoryRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, DeltaRunDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HistoryRepository(db.stopwatchSessionDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app identity matches DeltaRun, com luckydev deltarun and version 1_0_0`() {
        assertEquals("DeltaRun", context.getString(R.string.app_name))
        assertEquals("com.luckydev.deltarun", BuildConfig.APPLICATION_ID)
        assertEquals(7, BuildConfig.VERSION_CODE)
        assertEquals("1.0.0", BuildConfig.VERSION_NAME)

        val loadingState: HistoryUiState = HistoryUiState.Loading
        val emptyState: HistoryUiState = HistoryUiState.Empty(hasAnySessions = false)
        assertTrue(loadingState is HistoryUiState.Loading)
        assertEquals(false, (emptyState as HistoryUiState.Empty).hasAnySessions)
    }

    @Test
    fun `built-in privacy strings accurately describe local storage, openfreemap, and google admob`() {
        val aboutPrivacy = context.getString(R.string.about_privacy_statement)
        assertTrue(aboutPrivacy.contains("Google AdMob"))
        assertTrue(aboutPrivacy.contains("device"))

        val hcPrivacy = context.getString(R.string.hc_rationale_privacy_desc)
        assertTrue(hcPrivacy.contains("Google AdMob"))
    }

    @Test
    fun `every built-in legal page has non-empty offline text and required disclosures`() {
        assertEquals("manusforadarsh001@gmail.com", LegalConfig.LEGAL_CONTACT_EMAIL)
        assertEquals(LegalConfig.LEGAL_CONTACT_EMAIL, context.getString(R.string.legal_contact_email))
        val mailIntent = com.luckydev.deltarun.diagnostics.FeedbackComposer.buildMailtoIntent(subject = "s", body = "b")
        assertEquals("manusforadarsh001@gmail.com", mailIntent.data?.schemeSpecificPart)
        assertEquals(
            listOf("manusforadarsh001@gmail.com"),
            mailIntent.getStringArrayExtra(android.content.Intent.EXTRA_EMAIL)?.toList()
        )
        assertTrue(LegalConfig.LEGAL_LAST_UPDATED.isNotBlank())
        assertEquals(LegalDocumentType.entries.size, LegalCatalog.allDocuments.size)

        LegalCatalog.allDocuments.forEach { doc ->
            val title = context.getString(doc.titleRes)
            val subtitle = context.getString(doc.subtitleRes)
            assertTrue("Title must be non-empty for ${doc.type}", title.isNotBlank())
            assertTrue("Subtitle must be non-empty for ${doc.type}", subtitle.isNotBlank())
            assertTrue(
                "Document ${doc.type} must have sections or attributions",
                doc.sections.isNotEmpty() || doc.attributions.isNotEmpty()
            )
            doc.sections.forEach { section ->
                assertTrue(context.getString(section.headingRes).isNotBlank())
                val body = if (section.formatContactEmail) {
                    context.getString(section.bodyRes, LegalConfig.LEGAL_CONTACT_EMAIL)
                } else {
                    context.getString(section.bodyRes)
                }
                assertTrue(body.isNotBlank())
            }
            doc.attributions.forEach { attribution ->
                assertTrue(context.getString(attribution.nameRes).isNotBlank())
                assertTrue(context.getString(attribution.licenseRes).isNotBlank())
                assertTrue(attribution.url.startsWith("https://"))
            }
        }

        val privacyText = LegalCatalog.privacyPolicy.sections.joinToString("\n") { section ->
            if (section.formatContactEmail) {
                context.getString(section.bodyRes, LegalConfig.LEGAL_CONTACT_EMAIL)
            } else {
                context.getString(section.bodyRes)
            }
        }
        assertTrue(privacyText.contains("Google AdMob"))
        assertTrue(privacyText.contains("Privacy Options"))
        assertTrue(privacyText.contains("OpenFreeMap"))
        assertTrue(privacyText.contains("IP address"))
        assertTrue(privacyText.contains("Delete All My Data"))
        assertTrue(privacyText.contains("13"))
        assertTrue(privacyText.contains("manusforadarsh001@gmail.com"))
    }

    @Test
    fun `first-launch legal consent shows once, hides after acceptance, and re-shows when legal version increases`() = runTest {
        val prefsRepo = PreferencesRepository(context)
        prefsRepo.clearAll()

        val initialAccepted = prefsRepo.acceptedLegalVersionFlow.first()
        assertEquals(0, initialAccepted)
        assertTrue(LegalConfig.shouldShowLegalConsent(initialAccepted))

        prefsRepo.setAcceptedLegalVersion(LegalConfig.LEGAL_VERSION)
        val afterAccept = prefsRepo.acceptedLegalVersionFlow.first()
        assertEquals(LegalConfig.LEGAL_VERSION, afterAccept)
        assertFalse(LegalConfig.shouldShowLegalConsent(afterAccept))

        assertTrue(LegalConfig.shouldShowLegalConsent(afterAccept, currentVersion = LegalConfig.LEGAL_VERSION + 1))

        prefsRepo.clearAll()
        assertTrue(LegalConfig.shouldShowLegalConsent(prefsRepo.acceptedLegalVersionFlow.first()))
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
        prefsRepo.unlockProWidget(DeltaRunWidgetCatalog.ID_DAILY_STEPS)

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
        val lastCrashFile = LocalCrashReporter.writeCrashReport(
            baseDir = context.filesDir,
            threadName = "main",
            throwable = IllegalStateException("Wipe test crash")
        )

        assertEquals(1, repository.totalSessionCount.first())
        assertTrue(offlineDbFile.exists())
        assertTrue(highlightFile.exists())
        assertTrue(csvExportFile.exists())
        assertTrue(lastCrashFile.exists())

        repository.clearAllHistory()
        prefsRepo.clearAll()
        mapRepo.clearCacheAndWait()
        SocialShareDispatcher.clearSavedShareFiles(context)
        LocalCrashReporter.clearReports(context)

        assertEquals(0, repository.totalSessionCount.first())
        assertEquals(AppSettings(), prefsRepo.getInitialSettings())
        assertEquals(emptySet<String>(), prefsRepo.getUnlockedProWidgets())
        assertEquals(false, prefsRepo.hasPromptedInitialPermissionsFlow.first())
        assertEquals(false, offlineDbFile.exists())
        assertEquals(false, File(context.cacheDir, "shared_highlights").exists())
        assertEquals(false, File(context.cacheDir, "shared_exports").exists())
        assertEquals(false, lastCrashFile.exists())
        assertEquals(0, mapRepo.uiState.value.regionCount)
        mapRepo.release()
    }
}
