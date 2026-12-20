package com.luckydev.deltarun.update

import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.config.DistributionChannel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

data class HttpResponse(
    val statusCode: Int,
    val body: String
)

fun interface HttpTransport {
    @Throws(IOException::class)
    fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse
}

class HttpUrlConnectionTransport : HttpTransport {
    override fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResponse {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            useCaches = false
            headers.forEach { (key, value) -> setRequestProperty(key, value) }
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResponse(statusCode = code, body = body)
        } finally {
            connection.disconnect()
        }
    }
}

data class GitHubReleaseInfo(
    val tagName: String,
    val displayVersion: String,
    val title: String,
    val releaseNotesPlainText: String,
    val htmlUrl: String,
    val isPreRelease: Boolean,
    val apkDownloadUrl: String? = null,
    val apkFileName: String? = null,
    val apkSizeBytes: Long = 0L,
    val publishedAtIso: String? = null
)

sealed class UpdateCheckError {
    data object NotConfigured : UpdateCheckError()
    data object Offline : UpdateCheckError()
    data object Timeout : UpdateCheckError()
    data object RateLimited : UpdateCheckError()
    data class HttpError(val statusCode: Int) : UpdateCheckError()
    data object BadResponse : UpdateCheckError()
    data object DisabledForDistribution : UpdateCheckError()
}

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String, val latestTag: String) : UpdateCheckResult()
    data class Failure(val error: UpdateCheckError) : UpdateCheckResult()
}

class GitHubUpdateChecker(
    private val transport: HttpTransport = HttpUrlConnectionTransport(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
    private val ownerProvider: () -> String = { UpdateConfig.GITHUB_OWNER },
    private val repoProvider: () -> String = { UpdateConfig.GITHUB_REPO },
    private val currentVersionProvider: () -> String = { BuildConfig.VERSION_NAME },
    private val timeoutMs: Int = UpdateConfig.REQUEST_TIMEOUT_MS,
    private val distributionChannel: DistributionChannel = DistributionChannel.fromBuildConfig()
) {

    val supportsSelfUpdateCheck: Boolean
        get() = distributionChannel.supportsSelfUpdateCheck

    fun nowEpochMs(): Long = clock()

    fun isConfigured(): Boolean =
        !UpdateConfig.isPlaceholderConfig(ownerProvider(), repoProvider())

    fun shouldRunAutomaticCheck(
        autoCheckEnabled: Boolean,
        lastCheckedEpochMs: Long,
        nowMs: Long = clock()
    ): Boolean {
        if (!distributionChannel.supportsSelfUpdateCheck) return false
        if (!autoCheckEnabled) return false
        if (lastCheckedEpochMs <= 0L) return true
        if (nowMs < lastCheckedEpochMs) return true
        return (nowMs - lastCheckedEpochMs) >= UpdateConfig.AUTO_CHECK_INTERVAL_MS
    }

    suspend fun checkForUpdates(): UpdateCheckResult {
        if (!distributionChannel.supportsSelfUpdateCheck) {
            return UpdateCheckResult.Failure(UpdateCheckError.DisabledForDistribution)
        }
        val owner = ownerProvider().trim()
        val repo = repoProvider().trim()
        if (UpdateConfig.isPlaceholderConfig(owner, repo)) {
            return UpdateCheckResult.Failure(UpdateCheckError.NotConfigured)
        }

        val currentVersion = currentVersionProvider().trim()
        val url = UpdateConfig.latestReleaseApiUrl(owner, repo)
        val headers = mapOf(
            "Accept" to "application/vnd.github+json",
            "User-Agent" to UpdateConfig.buildUserAgent(currentVersion)
        )

        val response = try {
            withContext(ioDispatcher) {
                transport.get(url, headers, timeoutMs)
            }
        } catch (e: SocketTimeoutException) {
            return UpdateCheckResult.Failure(UpdateCheckError.Timeout)
        } catch (e: UnknownHostException) {
            return UpdateCheckResult.Failure(UpdateCheckError.Offline)
        } catch (e: ConnectException) {
            return UpdateCheckResult.Failure(UpdateCheckError.Offline)
        } catch (e: NoRouteToHostException) {
            return UpdateCheckResult.Failure(UpdateCheckError.Offline)
        } catch (e: SocketException) {
            return UpdateCheckResult.Failure(UpdateCheckError.Offline)
        } catch (e: IOException) {
            val msg = e.message?.lowercase().orEmpty()
            val error = if ("timed out" in msg || "timeout" in msg) {
                UpdateCheckError.Timeout
            } else {
                UpdateCheckError.Offline
            }
            return UpdateCheckResult.Failure(error)
        }

        return interpretHttpResponse(response, currentVersion)
    }

    internal fun interpretHttpResponse(
        response: HttpResponse,
        currentVersion: String = currentVersionProvider().trim()
    ): UpdateCheckResult {
        return when (response.statusCode) {
            in 200..299 -> {
                val release = parseReleaseJson(response.body)
                    ?: return UpdateCheckResult.Failure(UpdateCheckError.BadResponse)
                val remoteVersion = SemanticVersion.parse(release.tagName)
                    ?: return UpdateCheckResult.Failure(UpdateCheckError.BadResponse)
                val localVersion = SemanticVersion.parse(currentVersion)
                    ?: return UpdateCheckResult.Failure(UpdateCheckError.BadResponse)
                if (remoteVersion > localVersion) {
                    UpdateCheckResult.UpdateAvailable(release)
                } else {
                    UpdateCheckResult.UpToDate(
                        currentVersion = localVersion.normalizedLabel(),
                        latestTag = release.tagName
                    )
                }
            }
            403, 429 -> UpdateCheckResult.Failure(UpdateCheckError.RateLimited)
            else -> UpdateCheckResult.Failure(UpdateCheckError.HttpError(response.statusCode))
        }
    }

    companion object {
        fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? {
            if (rawJson.isBlank()) return null
            return try {
                val json = JSONObject(rawJson)
                if (json.optBoolean("draft", false)) return null

                val tagName = json.optString("tag_name", "").trim()
                val parsedVersion = SemanticVersion.parse(tagName) ?: return null

                val htmlUrl = json.optString("html_url", "").trim()
                if (!htmlUrl.startsWith("https://", ignoreCase = true) &&
                    !htmlUrl.startsWith("http://", ignoreCase = true)
                ) {
                    return null
                }

                val releaseName = json.optString("name", "").trim()
                val rawBody = if (json.isNull("body")) "" else json.optString("body", "")
                val plainNotes = cleanAndTrimReleaseNotes(rawBody)
                val isPreRelease = json.optBoolean("prerelease", parsedVersion.isPreRelease)
                val publishedAt = json.optString("published_at", "").trim().ifBlank { null }

                var apkUrl: String? = null
                var apkName: String? = null
                var apkSize = 0L
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "").trim()
                        val downloadUrl = asset.optString("browser_download_url", "").trim()
                        val isApk = name.endsWith(".apk", ignoreCase = true) ||
                            downloadUrl.endsWith(".apk", ignoreCase = true)
                        if (isApk && downloadUrl.startsWith("https://", ignoreCase = true)) {
                            apkUrl = downloadUrl
                            apkName = name.ifBlank { "deltarun-${parsedVersion.normalizedLabel()}.apk" }
                            apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                            break
                        }
                    }
                }

                GitHubReleaseInfo(
                    tagName = tagName,
                    displayVersion = parsedVersion.normalizedLabel(),
                    title = releaseName.ifBlank { "v${parsedVersion.normalizedLabel()}" },
                    releaseNotesPlainText = plainNotes,
                    htmlUrl = htmlUrl,
                    isPreRelease = isPreRelease,
                    apkDownloadUrl = apkUrl,
                    apkFileName = apkName,
                    apkSizeBytes = apkSize,
                    publishedAtIso = publishedAt
                )
            } catch (_: JSONException) {
                null
            }
        }

        fun cleanAndTrimReleaseNotes(
            rawMarkdown: String,
            maxLength: Int = UpdateConfig.MAX_RELEASE_NOTES_LENGTH
        ): String {
            if (rawMarkdown.isBlank()) return ""

            // Convert markdown formatting into clean plain text
            val cleaned = rawMarkdown
                .replace("\r\n", "\n")
                .replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), "")
                .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
                .replace(Regex("`([^`]+)`"), "$1")
                .lines()
                .map { line ->
                    line.trimEnd()
                        .replace(Regex("^#{1,6}\\s+"), "")
                        .replace(Regex("^[-*+]\\s+"), "• ")
                        .replace(Regex("^>\\s?"), "")
                        .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
                        .replace(Regex("__([^_]+)__"), "$1")
                }
                .joinToString("\n")
                .replace(Regex("\n{3,}"), "\n\n")
                .trim()

            if (cleaned.length <= maxLength) return cleaned
            val safeLimit = (maxLength - 1).coerceAtLeast(1)
            val slice = cleaned.substring(0, safeLimit)
            val lastWordBoundary = slice.lastIndexOf(' ')
            val trimmed = if (lastWordBoundary > safeLimit / 2) {
                slice.substring(0, lastWordBoundary).trimEnd()
            } else {
                slice.trimEnd()
            }
            return "$trimmed…"
        }
    }
}
