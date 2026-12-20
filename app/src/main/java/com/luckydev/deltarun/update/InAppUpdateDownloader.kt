package com.luckydev.deltarun.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()
    data class Downloading(
        val progress: Float,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : ApkDownloadState()
    data class ReadyToInstall(
        val apkFile: File,
        val fileName: String,
        val sizeBytes: Long
    ) : ApkDownloadState()
    data class Failed(val reason: String) : ApkDownloadState()
}

enum class ApkInstallLaunchResult {
    LAUNCHED,
    NEEDS_UNKNOWN_SOURCES_PERMISSION,
    FILE_MISSING,
    UNAVAILABLE
}

/**
 * Handles in-built HTTPS APK downloads into cacheDir/updates/ with live progress
 * updates and safe FileProvider-backed package installer launching for direct releases.
 */
class InAppUpdateDownloader(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val _state = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val state: StateFlow<ApkDownloadState> = _state.asStateFlow()

    @Volatile
    private var cancelled = false

    fun cancelDownload() {
        cancelled = true
        if (_state.value is ApkDownloadState.Downloading) {
            _state.value = ApkDownloadState.Idle
        }
    }

    fun reset() {
        cancelled = false
        _state.value = ApkDownloadState.Idle
    }

    suspend fun downloadApk(
        context: Context,
        release: GitHubReleaseInfo
    ): ApkDownloadState {
        val url = release.apkDownloadUrl?.trim()
        if (url.isNullOrBlank() || !url.startsWith("https://", ignoreCase = true)) {
            val failed = ApkDownloadState.Failed("No direct APK asset attached to this release.")
            _state.value = failed
            return failed
        }

        cancelled = false
        val safeFileName = (release.apkFileName ?: "deltarun-${release.displayVersion}.apk")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }

        val updatesDir = File(context.cacheDir, UPDATES_CACHE_DIR)
        val destinationFile = File(updatesDir, safeFileName)
        val tempFile = File(updatesDir, "$safeFileName.part")

        _state.value = ApkDownloadState.Downloading(
            progress = 0f,
            bytesDownloaded = 0L,
            totalBytes = release.apkSizeBytes
        )

        return withContext(ioDispatcher) {
            var connection: HttpURLConnection? = null
            try {
                if (!updatesDir.exists()) updatesDir.mkdirs()
                // Clean older cached APKs so cache stays compact
                updatesDir.listFiles()?.forEach { existing ->
                    if (existing.name != tempFile.name && existing.name != destinationFile.name) {
                        runCatching { existing.delete() }
                    }
                }

                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = UpdateConfig.REQUEST_TIMEOUT_MS
                    readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", UpdateConfig.buildUserAgent())
                    setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream")
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    val failed = ApkDownloadState.Failed("Server returned HTTP $code.")
                    _state.value = failed
                    return@withContext failed
                }

                val contentLength = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
                var downloaded = 0L
                var lastEmittedMs = 0L
                val buffer = ByteArray(16 * 1024)

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            if (cancelled) {
                                runCatching { tempFile.delete() }
                                _state.value = ApkDownloadState.Idle
                                return@withContext ApkDownloadState.Idle
                            }
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmittedMs >= 80L || (contentLength > 0L && downloaded >= contentLength)) {
                                lastEmittedMs = now
                                val fraction = if (contentLength > 0L) {
                                    (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    -1f
                                }
                                _state.value = ApkDownloadState.Downloading(
                                    progress = fraction,
                                    bytesDownloaded = downloaded,
                                    totalBytes = contentLength
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L || !tempFile.exists()) {
                    runCatching { tempFile.delete() }
                    val failed = ApkDownloadState.Failed("Downloaded file was empty.")
                    _state.value = failed
                    return@withContext failed
                }

                if (destinationFile.exists()) destinationFile.delete()
                if (!tempFile.renameTo(destinationFile)) {
                    tempFile.copyTo(destinationFile, overwrite = true)
                    tempFile.delete()
                }

                val ready = ApkDownloadState.ReadyToInstall(
                    apkFile = destinationFile,
                    fileName = safeFileName,
                    sizeBytes = destinationFile.length()
                )
                _state.value = ready
                ready
            } catch (ce: CancellationException) {
                runCatching { tempFile.delete() }
                _state.value = ApkDownloadState.Idle
                throw ce
            } catch (t: Throwable) {
                runCatching { tempFile.delete() }
                val message = t.message?.takeIf { it.isNotBlank() } ?: "Download failed. Please try again."
                val failed = ApkDownloadState.Failed(message)
                _state.value = failed
                failed
            } finally {
                connection?.disconnect()
            }
        }
    }

    companion object {
        const val UPDATES_CACHE_DIR = "updates"
        private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) {
                String.format("%.1f MB", mb)
            } else {
                String.format("%.0f KB", bytes / 1024.0)
            }
        }

        fun launchApkInstaller(context: Context, apkFile: File): ApkInstallLaunchResult {
            if (!apkFile.exists() || apkFile.length() <= 0L) {
                return ApkInstallLaunchResult.FILE_MISSING
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                runCatching {
                    val settingsIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                    context.startActivity(settingsIntent)
                }
                return ApkInstallLaunchResult.NEEDS_UNKNOWN_SOURCES_PERMISSION
            }
            return try {
                val apkUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
                ApkInstallLaunchResult.LAUNCHED
            } catch (_: ActivityNotFoundException) {
                ApkInstallLaunchResult.UNAVAILABLE
            } catch (_: Throwable) {
                ApkInstallLaunchResult.UNAVAILABLE
            }
        }
    }
}
