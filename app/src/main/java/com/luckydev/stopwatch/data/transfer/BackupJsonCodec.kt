package com.luckydev.stopwatch.data.transfer

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import android.util.MalformedJsonException
import com.luckydev.stopwatch.data.repository.SessionHistoryRepository
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.StopwatchSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.BufferedInputStream
import java.io.BufferedWriter
import java.io.EOFException
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter

object BackupJsonCodec {

    suspend fun writeBackup(
        outputStream: OutputStream,
        historyRepository: SessionHistoryRepository,
        settings: AppSettings,
        appVersion: String,
        appVersionCode: Int,
        exportedAtMs: Long = System.currentTimeMillis(),
        pageSize: Int = BackupConstants.EXPORT_PAGE_SIZE,
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> }
    ): BackupExportSummary {
        currentCoroutineContext().ensureActive()
        val total = historyRepository.getSessionCountOnce()
        var exported = 0

        val writer = JsonWriter(BufferedWriter(OutputStreamWriter(outputStream, Charsets.UTF_8)))
        writer.setIndent("  ")
        writer.use { out ->
            out.beginObject()
            out.name("formatVersion").value(BackupConstants.CURRENT_FORMAT_VERSION)
            out.name("appVersion").value(appVersion)
            out.name("appVersionCode").value(appVersionCode)
            out.name("exportedAtMs").value(exportedAtMs)

            out.name("settings")
            BackupSettingsJsonCodec.writeSettings(out, settings)

            out.name("sessions").beginArray()
            var offset = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val page = historyRepository.getSessionsPage(limit = pageSize, offset = offset)
                if (page.isEmpty()) break
                for (session in page) {
                    currentCoroutineContext().ensureActive()
                    BackupSessionJsonCodec.writeSession(out, session)
                    exported++
                    onProgress(exported, total)
                }
                offset += page.size
                if (page.size < pageSize) break
            }
            out.endArray()
            out.endObject()
            out.flush()
        }
        return BackupExportSummary(exportedCount = exported)
    }

    suspend fun validateBackup(
        inputStream: InputStream,
        knownByteSize: Long? = null,
        maxBytes: Long = BackupConstants.MAX_BACKUP_FILE_BYTES,
        onProgress: (sessionsValidated: Int) -> Unit = {}
    ): BackupValidationResult {
        if (knownByteSize != null && knownByteSize > maxBytes) {
            return BackupValidationResult.Invalid(
                BackupValidationError.FileTooLarge(knownByteSize, maxBytes)
            )
        }
        if (knownByteSize != null && knownByteSize == 0L) {
            return BackupValidationResult.Invalid(
                BackupValidationError.EmptyOrTruncated("Backup file is empty.")
            )
        }
        return try {
            var previewSettings = AppSettings()
            var validatedSessions = 0
            val header = streamParseBackup(
                inputStream = inputStream,
                maxBytes = maxBytes,
                batchSize = BackupConstants.IMPORT_BATCH_SIZE,
                onSettingsParsed = { previewSettings = it },
                onBatch = { batch ->
                    validatedSessions += batch.size
                    onProgress(validatedSessions)
                }
            )
            BackupValidationResult.Valid(
                BackupPreview(
                    formatVersion = header.formatVersion,
                    appVersion = header.appVersion,
                    appVersionCode = header.appVersionCode,
                    exportedAtMs = header.exportedAtMs,
                    sessionCount = validatedSessions,
                    settings = previewSettings
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (bve: BackupValidationException) {
            BackupValidationResult.Invalid(bve.error)
        } catch (mje: MalformedJsonException) {
            BackupValidationResult.Invalid(
                BackupValidationError.InvalidFormat(mje.message ?: "Malformed JSON.")
            )
        } catch (eof: EOFException) {
            BackupValidationResult.Invalid(
                BackupValidationError.EmptyOrTruncated(eof.message ?: "Backup file ended unexpectedly.")
            )
        } catch (ise: IllegalStateException) {
            BackupValidationResult.Invalid(
                BackupValidationError.InvalidFormat(ise.message ?: "Unexpected JSON structure.")
            )
        } catch (nfe: NumberFormatException) {
            BackupValidationResult.Invalid(
                BackupValidationError.InvalidFormat(nfe.message ?: "Invalid numeric value.")
            )
        } catch (ioe: IOException) {
            BackupValidationResult.Invalid(
                BackupValidationError.IoReadError(ioe.message ?: "Unable to read backup file.")
            )
        } catch (t: Throwable) {
            BackupValidationResult.Invalid(
                BackupValidationError.InvalidFormat(t.message ?: "Corrupted backup file.")
            )
        }
    }

    suspend fun streamReadBackupForImport(
        inputStream: InputStream,
        knownByteSize: Long? = null,
        maxBytes: Long = BackupConstants.MAX_BACKUP_FILE_BYTES,
        batchSize: Int = BackupConstants.IMPORT_BATCH_SIZE,
        onSettingsParsed: (AppSettings) -> Unit,
        onBatch: suspend (List<StopwatchSession>) -> Unit
    ) {
        if (knownByteSize != null && knownByteSize > maxBytes) {
            throw BackupValidationException(BackupValidationError.FileTooLarge(knownByteSize, maxBytes))
        }
        streamParseBackup(
            inputStream = inputStream,
            maxBytes = maxBytes,
            batchSize = batchSize,
            onSettingsParsed = onSettingsParsed,
            onBatch = onBatch
        )
    }

    private data class ParsedHeader(
        val formatVersion: Int,
        val appVersion: String,
        val appVersionCode: Int,
        val exportedAtMs: Long
    )

    private suspend fun streamParseBackup(
        inputStream: InputStream,
        maxBytes: Long,
        batchSize: Int,
        onSettingsParsed: (AppSettings) -> Unit,
        onBatch: suspend (List<StopwatchSession>) -> Unit
    ): ParsedHeader {
        val limited = LimitedCountingInputStream(BufferedInputStream(inputStream), maxBytes)
        val reader = JsonReader(InputStreamReader(limited, Charsets.UTF_8)).apply {
            isLenient = false
        }

        return reader.use { jr ->
            val firstToken = try {
                jr.peek()
            } catch (eof: EOFException) {
                throw BackupValidationException(
                    BackupValidationError.EmptyOrTruncated("Backup file is empty or truncated.")
                )
            }
            if (firstToken == JsonToken.END_DOCUMENT) {
                throw BackupValidationException(
                    BackupValidationError.EmptyOrTruncated("Backup file is empty.")
                )
            }
            if (firstToken != JsonToken.BEGIN_OBJECT) {
                throw BackupValidationException(
                    BackupValidationError.InvalidFormat("Backup root must be a JSON object.")
                )
            }

            var formatVersion: Int? = null
            var appVersion: String? = null
            var appVersionCode = 0
            var exportedAtMs = 0L
            var hasSettings = false
            var hasSessions = false

            jr.beginObject()
            while (jr.hasNext()) {
                currentCoroutineContext().ensureActive()
                when (jr.nextName()) {
                    "formatVersion" -> {
                        val ver = jr.nextInt()
                        if (ver > BackupConstants.CURRENT_FORMAT_VERSION) {
                            throw BackupValidationException(
                                BackupValidationError.NewerFormatVersion(
                                    foundVersion = ver,
                                    supportedVersion = BackupConstants.CURRENT_FORMAT_VERSION
                                )
                            )
                        }
                        if (ver <= 0) {
                            throw BackupValidationException(
                                BackupValidationError.InvalidFormat("Invalid backup format version: $ver")
                            )
                        }
                        formatVersion = ver
                    }
                    "appVersion" -> {
                        val v = jr.nextString().trim()
                        if (v.isEmpty() || v.length > 64) {
                            throw BackupValidationException(
                                BackupValidationError.InvalidFormat("Invalid appVersion in backup.")
                            )
                        }
                        appVersion = v
                    }
                    "appVersionCode" -> {
                        val code = jr.nextInt()
                        if (code < 0) {
                            throw BackupValidationException(
                                BackupValidationError.InvalidFormat("Invalid appVersionCode: $code")
                            )
                        }
                        appVersionCode = code
                    }
                    "exportedAtMs" -> {
                        val ts = jr.nextLong()
                        if (ts < 0L || ts > BackupSessionJsonCodec.MAX_TIMESTAMP_MS) {
                            throw BackupValidationException(
                                BackupValidationError.InvalidFormat("Invalid exportedAtMs: $ts")
                            )
                        }
                        exportedAtMs = ts
                    }
                    "settings" -> {
                        hasSettings = true
                        onSettingsParsed(BackupSettingsJsonCodec.readSettings(jr))
                    }
                    "sessions" -> {
                        hasSessions = true
                        readSessionsArray(jr, batchSize, onBatch)
                    }
                    else -> jr.skipValue()
                }
            }
            jr.endObject()

            if (jr.peek() != JsonToken.END_DOCUMENT) {
                throw BackupValidationException(
                    BackupValidationError.InvalidFormat("Unexpected trailing content after backup JSON.")
                )
            }

            val resolvedFormat = formatVersion
                ?: throw BackupValidationException(
                    BackupValidationError.InvalidFormat("Missing required field: formatVersion")
                )
            val resolvedAppVersion = appVersion
                ?: throw BackupValidationException(
                    BackupValidationError.InvalidFormat("Missing required field: appVersion")
                )
            if (!hasSettings) {
                throw BackupValidationException(
                    BackupValidationError.InvalidFormat("Missing required field: settings")
                )
            }
            if (!hasSessions) {
                throw BackupValidationException(
                    BackupValidationError.InvalidFormat("Missing required field: sessions")
                )
            }

            ParsedHeader(
                formatVersion = resolvedFormat,
                appVersion = resolvedAppVersion,
                appVersionCode = appVersionCode,
                exportedAtMs = exportedAtMs
            )
        }
    }

    private suspend fun readSessionsArray(
        jr: JsonReader,
        batchSize: Int,
        onBatch: suspend (List<StopwatchSession>) -> Unit
    ) {
        jr.beginArray()
        val batch = ArrayList<StopwatchSession>(batchSize)
        while (jr.hasNext()) {
            currentCoroutineContext().ensureActive()
            batch.add(BackupSessionJsonCodec.readSession(jr))
            if (batch.size >= batchSize) {
                onBatch(batch.toList())
                batch.clear()
            }
        }
        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
            batch.clear()
        }
        jr.endArray()
    }

    private class LimitedCountingInputStream(
        input: InputStream,
        private val maxBytes: Long
    ) : FilterInputStream(input) {
        private var bytesRead: Long = 0L

        override fun read(): Int {
            val b = super.read()
            if (b != -1) {
                advanceCount(1L)
            }
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val count = super.read(b, off, len)
            if (count > 0) {
                advanceCount(count.toLong())
            }
            return count
        }

        private fun advanceCount(delta: Long) {
            bytesRead += delta
            if (bytesRead > maxBytes) {
                throw BackupValidationException(
                    BackupValidationError.FileTooLarge(actualBytes = bytesRead, maxBytes = maxBytes)
                )
            }
        }
    }
}
