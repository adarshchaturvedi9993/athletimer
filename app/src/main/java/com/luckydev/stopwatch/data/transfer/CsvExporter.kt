package com.luckydev.stopwatch.data.transfer

import com.luckydev.stopwatch.data.repository.SessionHistoryRepository
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.StopwatchSession
import com.luckydev.stopwatch.util.TimeFormatter
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.BufferedWriter
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object CsvExporter {

    private val UTF8_BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    const val CSV_HEADER = "date,distance,time,pace,calories,elevation,top_speed,cadence,steps,notes"
    private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")

    suspend fun exportSessions(
        historyRepository: SessionHistoryRepository,
        outputStream: OutputStream,
        pageSize: Int = BackupConstants.EXPORT_PAGE_SIZE,
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> }
    ): CsvExportSummary {
        currentCoroutineContext().ensureActive()
        val total = historyRepository.getSessionCountOnce()
        var exported = 0

        outputStream.write(UTF8_BOM)
        val writer = BufferedWriter(OutputStreamWriter(outputStream, Charsets.UTF_8))
        writer.use { out ->
            out.append(CSV_HEADER).append("\r\n")

            var offset = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val page = historyRepository.getSessionsPage(limit = pageSize, offset = offset)
                if (page.isEmpty()) break
                for (session in page) {
                    currentCoroutineContext().ensureActive()
                    writeCsvRow(out, session)
                    exported++
                    onProgress(exported, total)
                }
                offset += page.size
                if (page.size < pageSize) break
            }
            out.flush()
        }
        return CsvExportSummary(exportedCount = exported)
    }

    internal fun writeCsvRow(out: Appendable, session: StopwatchSession) {
        val isoDate = resolveIsoDate(session)
        val distanceMeters = effectiveDistanceMeters(session)
        val distanceCell = String.format(Locale.US, "%.2f", distanceMeters)
        val timeCell = TimeFormatter.formatStopwatch(session.elapsedTimeMs, showCentiseconds = true)
        val paceCell = if (session.avgPaceSecPerKm > 0) {
            TimeFormatter.formatPace(session.avgPaceSecPerKm)
        } else {
            ""
        }
        val caloriesCell = session.caloriesKcal.coerceAtLeast(0).toString()
        val elevationCell = session.elevationGainMeters.coerceAtLeast(0).toString()
        val topSpeedCell = String.format(Locale.US, "%.1f", session.topSpeedKmh.coerceAtLeast(0f))
        val cadenceCell = session.cadenceSpm.coerceAtLeast(0).toString()
        val stepsCell = session.stepsCount.coerceAtLeast(0).toString()
        val notesCell = session.notes.orEmpty()

        val rowCells = arrayOf(
            isoDate,
            distanceCell,
            timeCell,
            paceCell,
            caloriesCell,
            elevationCell,
            topSpeedCell,
            cadenceCell,
            stepsCell,
            notesCell
        )
        for (i in rowCells.indices) {
            if (i > 0) out.append(',')
            out.append(escapeCsvCell(rowCells[i]))
        }
        out.append("\r\n")
    }

    internal fun escapeCsvCell(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return value
        val sb = StringBuilder(value.length + 4)
        sb.append('"')
        for (ch in value) {
            if (ch == '"') sb.append("\"\"") else sb.append(ch)
        }
        sb.append('"')
        return sb.toString()
    }

    private fun resolveIsoDate(session: StopwatchSession): String {
        val stored = session.sessionDate.trim()
        if (ISO_DATE_REGEX.matches(stored)) return stored
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(session.sessionTimestamp.coerceAtLeast(0L)))
    }

    private fun effectiveDistanceMeters(session: StopwatchSession): Double {
        return when {
            session.effectiveDistanceCm > 0L -> session.effectiveDistanceCm / 100.0
            session.distance == SprintDistance.D100M -> 100.0
            session.distance == SprintDistance.D200M -> 200.0
            session.distance == SprintDistance.D400M -> 400.0
            session.targetMeters > 0 -> session.targetMeters.toDouble()
            else -> 0.0
        }
    }
}
