package com.luckydev.stopwatch

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckydev.stopwatch.data.local.AthletimerDatabase
import com.luckydev.stopwatch.data.local.PreferencesRepository
import com.luckydev.stopwatch.data.repository.HistoryRepository
import com.luckydev.stopwatch.data.repository.RestoreMode
import com.luckydev.stopwatch.data.transfer.BackupConstants
import com.luckydev.stopwatch.data.transfer.BackupJsonCodec
import com.luckydev.stopwatch.data.transfer.BackupValidationError
import com.luckydev.stopwatch.data.transfer.BackupValidationResult
import com.luckydev.stopwatch.data.transfer.CsvExporter
import com.luckydev.stopwatch.data.transfer.DataTransferController
import com.luckydev.stopwatch.data.transfer.DataTransferModalState
import com.luckydev.stopwatch.data.transfer.DataTransferOutcomeMessage
import com.luckydev.stopwatch.data.transfer.GpxExporter
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.RoutePoint
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.ThemeMode
import com.luckydev.stopwatch.domain.model.TickVolume
import com.luckydev.stopwatch.map.MapHeatmapOption
import com.luckydev.stopwatch.map.MapTerrainOption
import com.luckydev.stopwatch.map.MapTypeOption
import com.luckydev.stopwatch.map.MapVisualStyle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataExportAndBackupTest {

    private lateinit var context: Context
    private lateinit var db: AthletimerDatabase
    private lateinit var repository: HistoryRepository
    private lateinit var prefsRepo: PreferencesRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AthletimerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HistoryRepository(db.stopwatchSessionDao(), db)
        prefsRepo = PreferencesRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `backup omits device-private state and round-trips large session history and settings with zero loss`() = runTest {
        prefsRepo.clearAll()
        prefsRepo.unlockProWidget("pro_widget_xyz")
        prefsRepo.markInitialPermissionsPrompted()
        prefsRepo.setAcceptedLegalVersion(1)
        val customSettings = AppSettings(
            themeMode = ThemeMode.DARK,
            tickSoundEnabled = false,
            tickVolume = TickVolume.HIGH,
            defaultDistance = SprintDistance.D400M,
            volumeControlsEnabled = false,
            volumeAllowWhenMusicPlaying = true,
            stopConfirmation = true,
            keepScreenAwake = false,
            showCentiseconds = false,
            animationsEnabled = false,
            hapticFeedbackEnabled = false,
            customTargetMeters = 1500,
            customTargetTimeSeconds = 360,
            customGpsEnabled = true,
            autoPauseEnabled = false,
            warmUpGuideEnabled = false,
            coolDownGuideEnabled = false,
            voiceCoachEnabled = false,
            mapVisualStyle = MapVisualStyle.LIBERTY,
            mapType = MapTypeOption.HYBRID,
            mapHeatmap = MapHeatmapOption.WEEKLY,
            showPointsOfInterest = false,
            showBikeLanes = true,
            mapTerrain = MapTerrainOption.GRADIENT,
            autoDownloadOfflineMap = true,
            offlineMapRadiusKm = 10,
            offlineMapWifiOnly = false,
            dailyStepsGoal = 12_500,
            dailyDistanceGoalMeters = 8_000,
            dailyCaloriesGoalKcal = 750,
            dailyActiveMinutesGoal = 60,
            dailyHydrationGoalMl = 3_000,
            weeklyRunsGoal = 6,
            weeklyDistanceGoalMeters = 45_000,
            autoCheckUpdates = true,
            sprintStartSequenceEnabled = true,
            sprintStartMarksPauseSec = 7
        )
        prefsRepo.restoreSettings(customSettings)

        // Seed 235 sessions (> 2 import batches of 100) including GPS routes and sprint PBs
        val baseTs = 1_765_000_000_000L
        for (i in 0 until 235) {
            val isLong = i % 3 == 0
            repository.saveSession(
                distance = if (isLong) SprintDistance.LONG_RUN else SprintDistance.D100M,
                elapsedTimeMs = if (isLong) 900_000L + i * 100L else 11_000L + i * 10L,
                timestampMs = baseTs + i * 60_000L,
                notes = if (i % 5 == 0) "Note #$i" else null,
                distanceMeters = if (isLong) 3000 + i else 0,
                distanceCm = if (isLong) (3000L + i) * 100L + 25L else 0L,
                avgPaceSecPerKm = if (isLong) 295 else 0,
                topSpeedKmh = if (isLong) 14.5f else 0f,
                elevationGainMeters = if (isLong) 25 else 0,
                caloriesKcal = if (isLong) 210 else 12,
                cadenceSpm = if (isLong) 170 else 0,
                stepsCount = if (isLong) 2500 else 0,
                routePoints = if (isLong) {
                    listOf(
                        RoutePoint(37.4 + i * 0.0001, -122.0, 12.0, 0.0),
                        RoutePoint(37.41 + i * 0.0001, -122.01, 18.5, 1100.0)
                    )
                } else {
                    emptyList()
                }
            )
        }

        val pbBefore = repository.getPersonalBest(SprintDistance.D100M).first()
        val longestBefore = repository.longestRunSession.first()
        val totalMetersBefore = repository.totalLongRunMeters.first()

        val backupOut = ByteArrayOutputStream()
        val exportSummary = BackupJsonCodec.writeBackup(
            outputStream = backupOut,
            historyRepository = repository,
            settings = prefsRepo.getInitialSettings(),
            appVersion = "2.1.0",
            appVersionCode = 6,
            exportedAtMs = 1_765_700_000_000L
        )
        assertEquals(235, exportSummary.exportedCount)

        val backupBytes = backupOut.toByteArray()
        val jsonString = backupBytes.toString(Charsets.UTF_8)
        assertTrue(jsonString.contains("\"formatVersion\": 1"))
        assertTrue(jsonString.contains("\"appVersion\": \"2.1.0\""))
        assertFalse(jsonString.contains("pro_widget_xyz"))
        assertFalse(jsonString.contains("unlockedProWidgets"))
        assertFalse(jsonString.contains("last_crash"))
        assertFalse(jsonString.contains("consent"))
        assertFalse(jsonString.contains("acceptedLegalVersion"))

        val validation = BackupJsonCodec.validateBackup(ByteArrayInputStream(backupBytes))
        assertTrue(validation is BackupValidationResult.Valid)
        val preview = (validation as BackupValidationResult.Valid).preview
        assertEquals(235, preview.sessionCount)
        assertEquals(customSettings, preview.settings)

        // Wipe local DB and reset settings, then restore
        repository.clearAllHistory()
        prefsRepo.resetSettings()
        assertEquals(0, repository.totalSessionCount.first())
        assertEquals(AppSettings(), prefsRepo.getInitialSettings())

        var restoredSettingsFromStream: AppSettings? = null
        val importCounts = repository.importSessionsTransactionally(RestoreMode.REPLACE) { onBatch ->
            BackupJsonCodec.streamReadBackupForImport(
                inputStream = ByteArrayInputStream(backupBytes),
                onSettingsParsed = { restoredSettingsFromStream = it },
                onBatch = onBatch
            )
        }
        prefsRepo.restoreSettings(restoredSettingsFromStream!!)

        assertEquals(235, importCounts.importedCount)
        assertEquals(0, importCounts.skippedDuplicateCount)
        assertEquals(235, repository.totalSessionCount.first())
        assertEquals(customSettings, prefsRepo.getInitialSettings())
        assertEquals(pbBefore?.elapsedTimeMs, repository.getPersonalBest(SprintDistance.D100M).first()?.elapsedTimeMs)
        assertEquals(longestBefore?.effectiveDistanceCm, repository.longestRunSession.first()?.effectiveDistanceCm)
        assertEquals(totalMetersBefore, repository.totalLongRunMeters.first())

        val restoredLongSample = repository.allSessions.first().first { it.distance == SprintDistance.LONG_RUN && it.notes == "Note #0" }
        assertEquals(2, restoredLongSample.routePoints.size)
        assertEquals(18.5, restoredLongSample.routePoints[1].altitudeMeters, 0.001)
    }

    @Test
    fun `merge skips duplicate sessions matched by timestamp and distance and keeps distinct runs`() = runTest {
        repository.saveSession(SprintDistance.D100M, 11_500L, timestampMs = 1_765_000_000_000L, notes = "Existing 100M")
        repository.saveSession(
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_500_000L,
            timestampMs = 1_765_010_000_000L,
            distanceMeters = 5000,
            distanceCm = 500_000L,
            notes = "Existing 5K"
        )

        val mergeJson = """
            {
              "formatVersion": 1,
              "appVersion": "2.1.0",
              "appVersionCode": 6,
              "exportedAtMs": 1765100000000,
              "settings": { "themeMode": "dark" },
              "sessions": [
                {
                  "distance": "100M",
                  "elapsedTimeMs": 11500,
                  "sessionDate": "2025-12-06",
                  "sessionTimestamp": 1765000000000
                },
                {
                  "distance": "LONG",
                  "elapsedTimeMs": 1500000,
                  "sessionDate": "2025-12-06",
                  "sessionTimestamp": 1765010000000,
                  "distanceMeters": 5000,
                  "distanceCm": 500000
                },
                {
                  "distance": "200M",
                  "elapsedTimeMs": 22800,
                  "sessionDate": "2025-12-06",
                  "sessionTimestamp": 1765000000000
                },
                {
                  "distance": "LONG",
                  "elapsedTimeMs": 920000,
                  "sessionDate": "2025-12-07",
                  "sessionTimestamp": 1765090000000,
                  "distanceMeters": 3000,
                  "distanceCm": 300000
                }
              ]
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val validation = BackupJsonCodec.validateBackup(ByteArrayInputStream(mergeJson))
        assertTrue(validation is BackupValidationResult.Valid)
        assertEquals(4, (validation as BackupValidationResult.Valid).preview.sessionCount)

        val counts = repository.importSessionsTransactionally(RestoreMode.MERGE) { onBatch ->
            BackupJsonCodec.streamReadBackupForImport(
                inputStream = ByteArrayInputStream(mergeJson),
                onSettingsParsed = {},
                onBatch = onBatch
            )
        }
        assertEquals(2, counts.importedCount)
        assertEquals(2, counts.skippedDuplicateCount)
        assertEquals(4, repository.totalSessionCount.first())
        assertEquals(22_800L, repository.getPersonalBest(SprintDistance.D200M).first()?.elapsedTimeMs)
    }

    @Test
    fun `replace wipes previous runs and restores backup runs and settings`() = runTest {
        repository.saveSession(SprintDistance.D100M, 10_990L, timestampMs = 1_765_000_000_000L, notes = "Old PB")
        prefsRepo.setThemeMode(ThemeMode.DARK)

        val replaceJson = """
            {
              "formatVersion": 1,
              "appVersion": "2.1.0",
              "appVersionCode": 6,
              "exportedAtMs": 1765200000000,
              "settings": { "themeMode": "light", "dailyStepsGoal": 15000 },
              "sessions": [
                {
                  "distance": "400M",
                  "elapsedTimeMs": 54000,
                  "sessionDate": "2025-12-08",
                  "sessionTimestamp": 1765200000000,
                  "notes": "Restored 400M"
                }
              ]
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)

        var restoredSettings: AppSettings? = null
        val counts = repository.importSessionsTransactionally(RestoreMode.REPLACE) { onBatch ->
            BackupJsonCodec.streamReadBackupForImport(
                inputStream = ByteArrayInputStream(replaceJson),
                onSettingsParsed = { restoredSettings = it },
                onBatch = onBatch
            )
        }
        prefsRepo.restoreSettings(restoredSettings!!)

        assertEquals(1, counts.importedCount)
        val remaining = repository.allSessions.first()
        assertEquals(1, remaining.size)
        assertEquals(SprintDistance.D400M, remaining.first().distance)
        assertEquals("Restored 400M", remaining.first().notes)
        assertEquals(null, repository.getPersonalBest(SprintDistance.D100M).first())
        assertEquals(ThemeMode.LIGHT, prefsRepo.getInitialSettings().themeMode)
        assertEquals(15_000, prefsRepo.getInitialSettings().dailyStepsGoal)
    }

    @Test
    fun `corrupted, truncated, oversized, and newer-version files fail safely without touching existing Room data`() = runTest {
        repository.saveSession(SprintDistance.D100M, 11_400L, timestampMs = 1_765_000_000_000L, notes = "Safe existing")

        val garbage = BackupJsonCodec.validateBackup(ByteArrayInputStream("not-json-at-all{{{".toByteArray()))
        assertTrue(garbage is BackupValidationResult.Invalid)

        val badLat = """
            {
              "formatVersion": 1, "appVersion": "2.1.0", "settings": {},
              "sessions": [{
                "distance": "LONG", "elapsedTimeMs": 5000, "sessionDate": "2025-12-08", "sessionTimestamp": 1765200000000,
                "routePoints": [{"lat": 120.0, "lon": 10.0}]
              }]
            }
        """.trimIndent()
        val badLatResult = BackupJsonCodec.validateBackup(ByteArrayInputStream(badLat.toByteArray()))
        assertTrue(badLatResult is BackupValidationResult.Invalid)

        val fullBuf = ByteArrayOutputStream()
        for (i in 1..15) {
            repository.saveSession(SprintDistance.D200M, 24_000L + i, timestampMs = 1_765_000_000_000L + i * 1000L)
        }
        BackupJsonCodec.writeBackup(fullBuf, repository, AppSettings(), "2.1.0", 6)
        val validBytes = fullBuf.toByteArray()
        val truncatedBytes = validBytes.copyOf((validBytes.size * 0.55).toInt())

        val truncatedResult = BackupJsonCodec.validateBackup(ByteArrayInputStream(truncatedBytes))
        assertTrue(truncatedResult is BackupValidationResult.Invalid)

        repository.clearAllHistory()
        repository.saveSession(SprintDistance.D100M, 11_400L, timestampMs = 1_765_000_000_000L, notes = "Must survive rollback")
        var caughtImportError = false
        try {
            repository.importSessionsTransactionally(RestoreMode.REPLACE) { onBatch ->
                BackupJsonCodec.streamReadBackupForImport(
                    inputStream = ByteArrayInputStream(truncatedBytes),
                    batchSize = 3,
                    onSettingsParsed = {},
                    onBatch = onBatch
                )
            }
        } catch (_: Throwable) {
            caughtImportError = true
        }
        assertTrue(caughtImportError)
        val afterRollback = repository.allSessions.first()
        assertEquals(1, afterRollback.size)
        assertEquals("Must survive rollback", afterRollback.first().notes)

        val newerVersionJson = """{"formatVersion": 99, "appVersion": "9.0.0", "settings": {}, "sessions": []}"""
        val newerRes = BackupJsonCodec.validateBackup(ByteArrayInputStream(newerVersionJson.toByteArray()))
        assertTrue(newerRes is BackupValidationResult.Invalid)
        val err = (newerRes as BackupValidationResult.Invalid).error
        assertTrue(err is BackupValidationError.NewerFormatVersion)
        assertEquals(99, (err as BackupValidationError.NewerFormatVersion).foundVersion)
        assertEquals(BackupConstants.CURRENT_FORMAT_VERSION, err.supportedVersion)

        val tooLargeRes = BackupJsonCodec.validateBackup(
            inputStream = ByteArrayInputStream(validBytes),
            knownByteSize = 100_000_000L,
            maxBytes = 1024L
        )
        assertTrue(tooLargeRes is BackupValidationResult.Invalid)
        assertTrue((tooLargeRes as BackupValidationResult.Invalid).error is BackupValidationError.FileTooLarge)
    }

    @Test
    fun `empty database exports and backup restore round-trip cleanly`() = runTest {
        assertEquals(0, repository.getSessionCountOnce())

        val csvOut = ByteArrayOutputStream()
        val csvSummary = CsvExporter.exportSessions(repository, csvOut)
        assertEquals(0, csvSummary.exportedCount)
        assertTrue(csvOut.toString(Charsets.UTF_8).contains(CsvExporter.CSV_HEADER))

        val gpxOut = ByteArrayOutputStream()
        val gpxSummary = GpxExporter.exportAllWithRoutes(repository, gpxOut)
        assertEquals(0, gpxSummary.exportedCount)
        assertEquals(0, gpxSummary.skippedWithoutRouteCount)

        val backupOut = ByteArrayOutputStream()
        val backupSummary = BackupJsonCodec.writeBackup(backupOut, repository, AppSettings(), "2.1.0", 6)
        assertEquals(0, backupSummary.exportedCount)

        val backupBytes = backupOut.toByteArray()
        val validation = BackupJsonCodec.validateBackup(ByteArrayInputStream(backupBytes))
        assertTrue(validation is BackupValidationResult.Valid)
        assertEquals(0, (validation as BackupValidationResult.Valid).preview.sessionCount)

        val counts = repository.importSessionsTransactionally(RestoreMode.REPLACE) { onBatch ->
            BackupJsonCodec.streamReadBackupForImport(
                inputStream = ByteArrayInputStream(backupBytes),
                onSettingsParsed = {},
                onBatch = onBatch
            )
        }
        assertEquals(0, counts.importedCount)
        assertEquals(0, repository.totalSessionCount.first())
    }

    @Test
    fun `DataTransferController surfaces newer version error on backup inspection via file URI`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controller = DataTransferController(
            scope = this,
            historyRepository = repository,
            preferencesRepository = prefsRepo,
            ioDispatcher = dispatcher
        )
        val tempBackup = File(context.cacheDir, "newer_backup_test.json").apply {
            writeText("""{"formatVersion": 42, "appVersion": "5.0.0", "settings": {}, "sessions": []}""")
        }
        try {
            controller.inspectBackupUri(context, Uri.fromFile(tempBackup))
            advanceUntilIdle()
            val inspectState = controller.state.value as DataTransferModalState.Outcome
            assertTrue(inspectState.isError)
            assertEquals(
                DataTransferOutcomeMessage.BackupNewerVersion(42, BackupConstants.CURRENT_FORMAT_VERSION),
                inspectState.message
            )
        } finally {
            tempBackup.delete()
        }
    }
}
