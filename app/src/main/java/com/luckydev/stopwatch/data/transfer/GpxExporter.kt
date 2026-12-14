package com.luckydev.stopwatch.data.transfer

import com.luckydev.stopwatch.data.repository.SessionHistoryRepository
import com.luckydev.stopwatch.domain.model.RoutePoint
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

object GpxExporter {

    private const val GPX_HEADER =
        """<?xml version="1.0" encoding="UTF-8"?>""" + "\n" +
            """<gpx version="1.1" creator="Athletimer" xmlns="http://www.topografix.com/GPX/1/1" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://www.topografix.com/GPX/1/1 http://www.topografix.com/GPX/1/1/gpx.xsd">"""

    suspend fun exportSingleSession(
        session: StopwatchSession,
        outputStream: OutputStream,
        exportedAtMs: Long = session.sessionTimestamp
    ): GpxExportSummary {
        currentCoroutineContext().ensureActive()
        val validPoints = filterValidRoutePoints(session.routePoints)
        val writer = BufferedWriter(OutputStreamWriter(outputStream, Charsets.UTF_8))
        writer.use { out ->
            out.append(GPX_HEADER).append('\n')
            writeSingleSessionMetadata(out, session, exportedAtMs)
            if (validPoints.isEmpty()) {
                out.append("</gpx>\n")
                out.flush()
                return GpxExportSummary(exportedCount = 0, skippedWithoutRouteCount = 1)
            }
            writeTrack(out, session, validPoints)
            out.append("</gpx>\n")
            out.flush()
        }
        return GpxExportSummary(exportedCount = 1, skippedWithoutRouteCount = 0)
    }

    suspend fun exportAllWithRoutes(
        historyRepository: SessionHistoryRepository,
        outputStream: OutputStream,
        pageSize: Int = BackupConstants.EXPORT_PAGE_SIZE,
        exportedAtMs: Long = System.currentTimeMillis(),
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> }
    ): GpxExportSummary {
        currentCoroutineContext().ensureActive()
        val totalSessions = historyRepository.getSessionCountOnce()
        val writer = BufferedWriter(OutputStreamWriter(outputStream, Charsets.UTF_8))
        var processed = 0
        var exported = 0
        var skipped = 0

        writer.use { out ->
            out.append(GPX_HEADER).append('\n')
            writeCollectionMetadata(out, totalSessions, exportedAtMs)

            var offset = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val page = historyRepository.getSessionsPage(limit = pageSize, offset = offset)
                if (page.isEmpty()) break
                for (session in page) {
                    currentCoroutineContext().ensureActive()
                    val validPoints = filterValidRoutePoints(session.routePoints)
                    if (validPoints.isEmpty()) {
                        skipped++
                    } else {
                        writeTrack(out, session, validPoints)
                        exported++
                    }
                    processed++
                    onProgress(processed, totalSessions)
                }
                offset += page.size
                if (page.size < pageSize) break
            }

            out.append("</gpx>\n")
            out.flush()
        }
        return GpxExportSummary(exportedCount = exported, skippedWithoutRouteCount = skipped)
    }

    private fun writeSingleSessionMetadata(
        out: Appendable,
        session: StopwatchSession,
        exportedAtMs: Long
    ) {
        val title = sessionDisplayName(session)
        val isoDate = formatIsoDate(session.sessionTimestamp)
        val distanceMeters = effectiveDistanceMeters(session)
        val distanceText = String.format(Locale.US, "%.2f m", distanceMeters)
        val descBuilder = StringBuilder()
            .append("Date: ").append(isoDate)
            .append(" | Distance: ").append(distanceText)
            .append(" | Time: ").append(TimeFormatter.formatStopwatch(session.elapsedTimeMs, true))
        val notes = session.notes?.trim().orEmpty()
        if (notes.isNotEmpty()) {
            descBuilder.append(" | Notes: ").append(notes)
        }

        out.append("  <metadata>\n")
        out.append("    <name>").append(escapeXml("Athletimer - $title")).append("</name>\n")
        out.append("    <desc>").append(escapeXml(descBuilder.toString())).append("</desc>\n")
        out.append("    <time>").append(formatIsoUtcTimestamp(exportedAtMs)).append("</time>\n")
        out.append("  </metadata>\n")
    }

    private fun writeCollectionMetadata(
        out: Appendable,
        totalSessions: Int,
        exportedAtMs: Long
    ) {
        val isoDate = formatIsoDate(exportedAtMs)
        out.append("  <metadata>\n")
        out.append("    <name>").append(escapeXml("Athletimer Routes Export")).append("</name>\n")
        out.append("    <desc>")
            .append(escapeXml("Date: $isoDate | Sessions scanned: $totalSessions | Total distance varies per track"))
            .append("</desc>\n")
        out.append("    <time>").append(formatIsoUtcTimestamp(exportedAtMs)).append("</time>\n")
        out.append("  </metadata>\n")
    }

    private fun writeTrack(
        out: Appendable,
        session: StopwatchSession,
        points: List<RoutePoint>
    ) {
        val title = sessionDisplayName(session)
        val isoDate = formatIsoDate(session.sessionTimestamp)
        val distanceText = String.format(Locale.US, "%.2f m", effectiveDistanceMeters(session))
        val trackName = "$title - $isoDate ($distanceText)"
        val descBuilder = StringBuilder()
            .append("Date: ").append(isoDate)
            .append(" | Distance: ").append(distanceText)
            .append(" | Duration: ").append(TimeFormatter.formatStopwatch(session.elapsedTimeMs, true))
        val notes = session.notes?.trim().orEmpty()
        if (notes.isNotEmpty()) {
            descBuilder.append(" | Notes: ").append(notes)
        }

        out.append("  <trk>\n")
        out.append("    <name>").append(escapeXml(trackName)).append("</name>\n")
        out.append("    <desc>").append(escapeXml(descBuilder.toString())).append("</desc>\n")
        out.append("    <type>running</type>\n")
        out.append("    <trkseg>\n")

        val endMs = session.sessionTimestamp.coerceAtLeast(1L)
        val elapsedMs = session.elapsedTimeMs.coerceAtLeast(0L)
        val startMs = (endMs - elapsedMs).coerceAtLeast(0L)
        val firstCumMeters = points.first().cumulativeMeters
        val totalRouteMeters = (points.last().cumulativeMeters - firstCumMeters).coerceAtLeast(0.0)
        var prevTimeMs = startMs

        for (index in points.indices) {
            val pt = points[index]
            val fraction = when {
                points.size <= 1 -> 0.0
                totalRouteMeters > 0.0 -> ((pt.cumulativeMeters - firstCumMeters) / totalRouteMeters).coerceIn(0.0, 1.0)
                else -> index.toDouble() / (points.size - 1).toDouble()
            }
            val pointTimeMs = (startMs + (elapsedMs * fraction).toLong()).coerceAtLeast(prevTimeMs)
            prevTimeMs = pointTimeMs

            val latStr = String.format(Locale.US, "%.7f", pt.latitude)
            val lonStr = String.format(Locale.US, "%.7f", pt.longitude)
            out.append("      <trkpt lat=\"").append(latStr).append("\" lon=\"").append(lonStr).append("\">\n")
            if (pt.altitudeMeters.isFinite() && pt.altitudeMeters != 0.0) {
                out.append("        <ele>")
                    .append(String.format(Locale.US, "%.2f", pt.altitudeMeters))
                    .append("</ele>\n")
            }
            out.append("        <time>").append(formatIsoUtcTimestamp(pointTimeMs)).append("</time>\n")
            out.append("      </trkpt>\n")
        }

        out.append("    </trkseg>\n")
        out.append("  </trk>\n")
    }

    internal fun filterValidRoutePoints(points: List<RoutePoint>): List<RoutePoint> {
        return points.filter { pt ->
            pt.latitude.isFinite() &&
                pt.longitude.isFinite() &&
                pt.latitude in -90.0..90.0 &&
                pt.longitude in -180.0..180.0
        }
    }

    internal fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length + 16)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\t', '\n', '\r' -> sb.append(ch)
                else -> {
                    if (ch.code >= 0x20) sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    private fun sessionDisplayName(session: StopwatchSession): String {
        return if (session.distance == SprintDistance.CUSTOM && session.targetMeters > 0) {
            "TARGET RUN (${session.targetMeters} m)"
        } else {
            session.distance.title
        }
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

    private fun formatIsoDate(timestampMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(timestampMs))
    }

    internal fun formatIsoUtcTimestamp(timestampMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(timestampMs))
    }
}
