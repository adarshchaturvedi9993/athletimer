package com.luckydev.deltarun.diagnostics

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import com.luckydev.deltarun.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicBoolean

data class CrashReportSummary(
    val fileName: String,
    val timestampMs: Long,
    val formattedDate: String,
    val previewLine: String,
    val fullText: String
)

/**
 * Captures uncaught exceptions into internal app storage (`filesDir/last_crash.txt`,
 * capped at 20 KB and overwriting the previous report). Nothing is ever sent automatically.
 */
object LocalCrashReporter {

    const val LAST_CRASH_FILE_NAME = "last_crash.txt"
    const val MAX_CRASH_FILE_BYTES = 20 * 1024
    private const val LEGACY_CRASH_DIR_NAME = "crash_reports"
    private const val TRUNCATION_SUFFIX = "\n... [truncated]"

    private val installed = AtomicBoolean(false)

    fun install(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        val handler = createUncaughtExceptionHandler(
            baseDir = appContext.filesDir,
            previousHandler = previousHandler
        )
        Thread.setDefaultUncaughtExceptionHandler(handler)
    }

    internal fun createUncaughtExceptionHandler(
        baseDir: File,
        previousHandler: Thread.UncaughtExceptionHandler?,
        nowProvider: () -> Long = System::currentTimeMillis,
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        androidVersion: String = currentAndroidVersionLabel(),
        deviceModel: String = currentDeviceModelLabel()
    ): Thread.UncaughtExceptionHandler {
        return Thread.UncaughtExceptionHandler { thread, throwable ->
            try {
                writeCrashReport(
                    baseDir = baseDir,
                    threadName = thread.name,
                    throwable = throwable,
                    nowMs = nowProvider(),
                    versionName = versionName,
                    versionCode = versionCode,
                    androidVersion = androidVersion,
                    deviceModel = deviceModel
                )
            } catch (_: Throwable) {
                // Never mask the original exception if writing to disk fails
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun currentAndroidVersionLabel(): String =
        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

    fun currentDeviceModelLabel(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return when {
            manufacturer.isEmpty() && model.isEmpty() -> "Android Device"
            model.startsWith(manufacturer, ignoreCase = true) -> model
            manufacturer.isEmpty() -> model
            model.isEmpty() -> manufacturer
            else -> "$manufacturer $model"
        }
    }

    fun lastCrashFile(baseDir: File): File = File(baseDir, LAST_CRASH_FILE_NAME)

    fun writeCrashReport(
        baseDir: File,
        threadName: String,
        throwable: Throwable,
        nowMs: Long = System.currentTimeMillis(),
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        androidVersion: String = currentAndroidVersionLabel(),
        deviceModel: String = currentDeviceModelLabel()
    ): File {
        if (!baseDir.exists()) {
            baseDir.mkdirs()
        }
        val file = lastCrashFile(baseDir)

        val stackTraceWriter = StringWriter()
        throwable.printStackTrace(PrintWriter(stackTraceWriter))
        val rawTrace = stackTraceWriter.toString()

        val formattedTimestamp = formatUtcTimestamp(nowMs)
        val header = buildString {
            appendLine("DeltaRun Local Crash Report")
            appendLine("Time (UTC): $formattedTimestamp")
            appendLine("App Version: v$versionName ($versionCode)")
            appendLine("Android Version: $androidVersion")
            appendLine("Device Model: $deviceModel")
            appendLine("Thread: $threadName")
            appendLine("Exception: ${throwable::class.java.name}: ${throwable.message.orEmpty()}")
            appendLine("--- Stack Trace ---")
        }
        val boundedText = truncateUtf8ToMaxBytes(header + rawTrace, MAX_CRASH_FILE_BYTES)
        file.writeText(boundedText, Charsets.UTF_8)
        return file
    }

    fun readLastCrash(context: Context): CrashReportSummary? =
        readLastCrash(context.applicationContext.filesDir)

    fun readLastCrash(baseDir: File): CrashReportSummary? {
        val file = lastCrashFile(baseDir)
        if (!file.exists() || !file.isFile) return null
        val content = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()?.takeIf {
            it.isNotBlank()
        } ?: return null

        val ts = file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
        val exceptionLine = content.lineSequence()
            .firstOrNull { it.startsWith("Exception:") }
            ?.removePrefix("Exception:")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: content.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()

        return CrashReportSummary(
            fileName = file.name,
            timestampMs = ts,
            formattedDate = formatLocalTimestamp(ts),
            previewLine = exceptionLine.take(140),
            fullText = content
        )
    }

    fun listReports(context: Context): List<CrashReportSummary> =
        listReports(context.applicationContext.filesDir)

    fun listReports(baseDir: File): List<CrashReportSummary> =
        listOfNotNull(readLastCrash(baseDir))

    fun clearReports(context: Context): Boolean = clearReports(context.applicationContext.filesDir)

    fun clearReports(baseDir: File): Boolean {
        val lastCrash = lastCrashFile(baseDir)
        val lastDeleted = if (lastCrash.exists()) lastCrash.delete() else true
        val legacyDir = File(baseDir, LEGACY_CRASH_DIR_NAME)
        val legacyDeleted = if (legacyDir.exists()) legacyDir.deleteRecursively() else true
        return lastDeleted && legacyDeleted
    }

    fun shareCrashReport(
        context: Context,
        report: CrashReportSummary,
        subject: String,
        chooserTitle: String,
        noAppError: String
    ) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, report.fullText)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, noAppError, Toast.LENGTH_SHORT).show()
        }
    }

    internal fun truncateUtf8ToMaxBytes(text: String, maxBytes: Int): String {
        val rawBytes = text.toByteArray(Charsets.UTF_8)
        if (rawBytes.size <= maxBytes) return text

        val suffixBytes = TRUNCATION_SUFFIX.toByteArray(Charsets.UTF_8)
        val budget = (maxBytes - suffixBytes.size).coerceAtLeast(0)
        if (budget == 0) return ""

        // Walk back to a valid UTF-8 character boundary
        var endIndex = budget.coerceAtMost(rawBytes.size)
        while (endIndex > 0 && (rawBytes[endIndex].toInt() and 0xC0) == 0x80) {
            endIndex--
        }
        return String(rawBytes, 0, endIndex, Charsets.UTF_8) + TRUNCATION_SUFFIX
    }

    private fun formatUtcTimestamp(timestampMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(timestampMs))
    }

    private fun formatLocalTimestamp(timestampMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }
}
