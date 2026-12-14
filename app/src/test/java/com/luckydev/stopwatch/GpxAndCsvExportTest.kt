package com.luckydev.stopwatch

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckydev.stopwatch.data.local.AthletimerDatabase
import com.luckydev.stopwatch.data.local.PreferencesRepository
import com.luckydev.stopwatch.data.repository.HistoryRepository
import com.luckydev.stopwatch.data.transfer.CsvExporter
import com.luckydev.stopwatch.data.transfer.DataTransferController
import com.luckydev.stopwatch.data.transfer.DataTransferModalState
import com.luckydev.stopwatch.data.transfer.DataTransferOutcomeMessage
import com.luckydev.stopwatch.data.transfer.GpxExporter
import com.luckydev.stopwatch.domain.model.RoutePoint
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.StopwatchSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GpxAndCsvExportTest {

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
    fun `gpx export produces valid GPX 1_1 XML, escapes special characters, preserves elevation when present, and skips runs without routes`() = runTest {
        val route = listOf(
            RoutePoint(latitude = 37.421998, longitude = -122.084000, altitudeMeters = 14.5, cumulativeMeters = 0.0),
            RoutePoint(latitude = 37.422500, longitude = -122.083500, altitudeMeters = 0.0, cumulativeMeters = 85.0),
            RoutePoint(latitude = 37.423000, longitude = -122.083000, altitudeMeters = 22.8, cumulativeMeters = 175.0)
        )
        val trickyNotes = """Hill & Track <5K> "Morning" 'Fast'"""
        repository.saveSession(
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 120_000L,
            timestampMs = 1_765_620_000_000L,
            notes = trickyNotes,
            distanceMeters = 175,
            distanceCm = 17_540L,
            routePoints = route
        )
        repository.saveSession(
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_240L,
            timestampMs = 1_765_621_000_000L,
            notes = "No route sprint"
        )
        repository.saveSession(
            distance = SprintDistance.D200M,
            elapsedTimeMs = 23_100L,
            timestampMs = 1_765_622_000_000L
        )

        val out = ByteArrayOutputStream()
        val summary = GpxExporter.exportAllWithRoutes(
            historyRepository = repository,
            outputStream = out,
            pageSize = 2
        )

        assertEquals(1, summary.exportedCount)
        assertEquals(2, summary.skippedWithoutRouteCount)

        val xmlBytes = out.toByteArray()
        val xmlText = xmlBytes.toString(Charsets.UTF_8)
        assertTrue(xmlText.contains("&amp;"))
        assertTrue(xmlText.contains("&lt;5K&gt;"))
        assertTrue(xmlText.contains("&quot;Morning&quot;"))
        assertTrue(xmlText.contains("&apos;Fast&apos;"))

        val doc = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))

        val gpxEl = doc.documentElement
        assertEquals("gpx", gpxEl.localName)
        assertEquals("1.1", gpxEl.getAttribute("version"))
        assertEquals("http://www.topografix.com/GPX/1/1", gpxEl.namespaceURI)

        val tracks = doc.getElementsByTagName("trk")
        assertEquals(1, tracks.length)
        val trkEl = tracks.item(0) as Element
        val trkDesc = trkEl.getElementsByTagName("desc").item(0).textContent
        assertTrue(trkDesc.contains(trickyNotes))

        val trkPts = doc.getElementsByTagName("trkpt")
        assertEquals(3, trkPts.length)

        val pt0 = trkPts.item(0) as Element
        assertEquals("37.4219980", pt0.getAttribute("lat"))
        assertEquals("-122.0840000", pt0.getAttribute("lon"))
        assertEquals("14.50", pt0.getElementsByTagName("ele").item(0).textContent)
        assertNotNull(pt0.getElementsByTagName("time").item(0).textContent)

        val pt1 = trkPts.item(1) as Element
        assertEquals(0, pt1.getElementsByTagName("ele").length) // 0.0 elevation omitted
        assertTrue(pt1.getElementsByTagName("time").item(0).textContent.endsWith("Z"))

        val pt2 = trkPts.item(2) as Element
        assertEquals("22.80", pt2.getElementsByTagName("ele").item(0).textContent)

        // Single-run export puts run name, date, and distance directly in metadata
        val singleSession = repository.allSessions.first().first { it.routePoints.isNotEmpty() }
        val singleOut = ByteArrayOutputStream()
        val singleSummary = GpxExporter.exportSingleSession(singleSession, singleOut)
        assertEquals(1, singleSummary.exportedCount)
        assertEquals(0, singleSummary.skippedWithoutRouteCount)

        val singleDoc = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }.newDocumentBuilder().parse(ByteArrayInputStream(singleOut.toByteArray()))
        val metadataEl = singleDoc.getElementsByTagName("metadata").item(0) as Element
        val metaName = metadataEl.getElementsByTagName("name").item(0).textContent
        val metaDesc = metadataEl.getElementsByTagName("desc").item(0).textContent
        assertTrue(metaName.contains("LONG RUN"))
        assertTrue(metaDesc.contains("175.40 m"))
        assertTrue(metaDesc.contains(trickyNotes))
    }

    @Test
    fun `csv export writes UTF8 BOM, fixed English header, dot decimal separator under comma locale, ISO date, and RFC4180 quoting`() = runTest {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.FRANCE)
        try {
            repository.saveSession(
                distance = SprintDistance.LONG_RUN,
                elapsedTimeMs = 1_512_340L,
                timestampMs = 1_765_620_000_000L, // 2025-12-13
                notes = "Windy, \"fast\" run\nSecond line",
                distanceMeters = 5000,
                distanceCm = 500_042L,
                avgPaceSecPerKm = 302,
                topSpeedKmh = 16.8f,
                elevationGainMeters = 45,
                caloriesKcal = 350,
                cadenceSpm = 176,
                stepsCount = 4410
            )

            val out = ByteArrayOutputStream()
            val summary = CsvExporter.exportSessions(repository, out)
            assertEquals(1, summary.exportedCount)

            val rawBytes = out.toByteArray()
            assertTrue(rawBytes.size >= 3)
            assertEquals(0xEF.toByte(), rawBytes[0])
            assertEquals(0xBB.toByte(), rawBytes[1])
            assertEquals(0xBF.toByte(), rawBytes[2])

            val content = rawBytes.copyOfRange(3, rawBytes.size).toString(Charsets.UTF_8)
            val firstLine = content.substringBefore("\r\n")
            assertEquals(
                "date,distance,time,pace,calories,elevation,top_speed,cadence,steps,notes",
                firstLine
            )
            val dataBody = content.substringAfter("\r\n")
            assertTrue(dataBody.contains("5000.42"))
            assertTrue(dataBody.contains("16.8"))
            assertTrue(dataBody.contains("05:02"))
            assertTrue(dataBody.contains("\"Windy, \"\"fast\"\" run\nSecond line\""))
            val dateField = dataBody.substringBefore(",")
            assertTrue(Regex("""^\d{4}-\d{2}-\d{2}$""").matches(dateField))
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun `cancelling long export stops streaming early and controller reports Cancelled`() = runTest {
        for (i in 1..25) {
            repository.saveSession(
                distance = SprintDistance.LONG_RUN,
                elapsedTimeMs = 600_000L + i,
                timestampMs = 1_765_000_000_000L + i * 1_000L,
                distanceMeters = 2000,
                distanceCm = 200_000L,
                routePoints = listOf(
                    RoutePoint(37.42, -122.08, 10.0, 0.0),
                    RoutePoint(37.43, -122.09, 15.0, 2000.0)
                )
            )
        }

        // Direct cancellation check during streamed CSV export
        var processedBeforeCancel = 0
        var threwCancellation = false
        try {
            kotlinx.coroutines.coroutineScope {
                CsvExporter.exportSessions(
                    historyRepository = repository,
                    outputStream = ByteArrayOutputStream(),
                    pageSize = 5,
                    onProgress = { processed, _ ->
                        processedBeforeCancel = processed
                        if (processed >= 3) {
                            this.cancel()
                        }
                    }
                )
            }
        } catch (_: CancellationException) {
            threwCancellation = true
        }
        assertTrue(threwCancellation)
        assertTrue(processedBeforeCancel < 25)

        // Controller-level cancellation check via cancelActiveTransfer()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val controller = DataTransferController(
            scope = this,
            historyRepository = repository,
            preferencesRepository = prefsRepo,
            ioDispatcher = dispatcher
        )
        val tempCsv = File(context.cacheDir, "cancel_export_test.csv")
        try {
            controller.exportCsvToUri(context, Uri.fromFile(tempCsv))
            // Dispatch starts IO work; cancelling right away triggers CancellationException inside coroutine
            controller.cancelActiveTransfer()
            advanceUntilIdle()
            val state = controller.state.value as DataTransferModalState.Outcome
            assertFalse(state.isError)
            assertEquals(DataTransferOutcomeMessage.Cancelled, state.message)
        } finally {
            tempCsv.delete()
        }

        val noRouteSession = StopwatchSession(
            id = 1L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_200L,
            sessionDate = "2026-12-13",
            sessionTimestamp = 1_765_620_000_000L,
            createdAt = 1_765_620_000_000L
        )
        var pickedFile = false
        controller.dismissModal()
        controller.prepareSingleGpxExport(noRouteSession) { pickedFile = true }
        assertFalse(pickedFile)
        val outcome = controller.state.value as DataTransferModalState.Outcome
        assertEquals(DataTransferOutcomeMessage.GpxSingleNoRoute, outcome.message)
    }
}
