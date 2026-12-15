package com.luckydev.deltarun

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.diagnostics.FeedbackComposer
import com.luckydev.deltarun.diagnostics.FeedbackLaunchOutcome
import com.luckydev.deltarun.diagnostics.LocalCrashReporter
import com.luckydev.deltarun.ui.legal.LegalConfig
import com.luckydev.deltarun.update.GitHubUpdateChecker
import com.luckydev.deltarun.update.HttpResponse
import com.luckydev.deltarun.update.HttpTransport
import com.luckydev.deltarun.update.SemanticVersion
import com.luckydev.deltarun.update.UpdateCheckError
import com.luckydev.deltarun.update.UpdateCheckResult
import com.luckydev.deltarun.update.UpdateConfig
import com.luckydev.deltarun.update.WhatsNewTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(ExperimentalCoroutinesApi::class)
class UpdateCheckerUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `semantic version compares numerically including 2_1_0 vs 2_10_0 leading v and pre-release`() {
        val v2_1_0 = SemanticVersion.parse("2.1.0")!!
        val v2_10_0 = SemanticVersion.parse("2.10.0")!!
        val vLeading = SemanticVersion.parse("v2.1.0")!!
        val vTwoSegment = SemanticVersion.parse("V2.1")!!
        val vAlpha2 = SemanticVersion.parse("v2.2.0-alpha.2")!!
        val vAlpha10 = SemanticVersion.parse("2.2.0-alpha.10")!!
        val vBeta = SemanticVersion.parse("2.2.0-beta")!!
        val vRc1 = SemanticVersion.parse("2.2.0-rc.1")!!
        val vStable = SemanticVersion.parse("2.2.0+build99")!!

        assertTrue(v2_10_0 > v2_1_0)
        assertEquals(0, v2_1_0.compareTo(vLeading))
        assertEquals(0, v2_1_0.compareTo(vTwoSegment))

        assertTrue(vAlpha2 < vAlpha10)
        assertTrue(vAlpha10 < vBeta)
        assertTrue(vBeta < vRc1)
        assertTrue(vRc1 < vStable)
        assertTrue(SemanticVersion.isNewer("v2.10.0", "2.1.0"))
        assertFalse(SemanticVersion.isNewer("v2.1.0-rc.1", "2.1.0"))
        assertFalse(SemanticVersion.isNewer("v2.1.0", "2.1.0"))
        assertNull(SemanticVersion.parse(""))
        assertNull(SemanticVersion.parse("not-a-version"))
    }

    @Test
    fun `json parser strips markdown trims long notes and rejects drafts or bad json`() {
        val longParagraph = "Fixed GPS accuracy and notification issues. ".repeat(30)
        val json = """
            {
              "tag_name": "v2.3.0",
              "name": "DeltaRun v2.3.0",
              "html_url": "https://github.com/example/deltarun/releases/tag/v2.3.0",
              "draft": false,
              "prerelease": false,
              "body": "## Highlights\n- **Faster** GPS lock\n- See [changelog](https://example.com)\n$longParagraph"
            }
        """.trimIndent()

        val parsed = GitHubUpdateChecker.parseReleaseJson(json)
        assertNotNull(parsed)
        assertEquals("v2.3.0", parsed!!.tagName)
        assertEquals("2.3.0", parsed.displayVersion)
        assertEquals("https://github.com/example/deltarun/releases/tag/v2.3.0", parsed.htmlUrl)
        assertFalse(parsed.releaseNotesPlainText.contains("**"))
        assertFalse(parsed.releaseNotesPlainText.contains("##"))
        assertTrue(parsed.releaseNotesPlainText.contains("• Faster GPS lock"))
        assertTrue(parsed.releaseNotesPlainText.contains("See changelog"))
        assertTrue(parsed.releaseNotesPlainText.length <= UpdateConfig.MAX_RELEASE_NOTES_LENGTH)
        assertTrue(parsed.releaseNotesPlainText.endsWith("…"))

        assertNull(GitHubUpdateChecker.parseReleaseJson("{invalid json"))
        assertNull(
            GitHubUpdateChecker.parseReleaseJson(
                """{"tag_name":"v2.3.0","html_url":"https://github.com/x","draft":true}"""
            )
        )
        assertNull(
            GitHubUpdateChecker.parseReleaseJson(
                """{"tag_name":"v2.3.0","html_url":"javascript:alert(1)"}"""
            )
        )
    }

    @Test
    fun `fake http transport verifies placeholder config success up-to-date rate limit timeout offline and bad json`() = runTest(testDispatcher) {
        var transportCalls = 0
        val placeholderChecker = GitHubUpdateChecker(
            transport = HttpTransport { _, _, _ ->
                transportCalls++
                HttpResponse(200, "{}")
            },
            ioDispatcher = testDispatcher,
            ownerProvider = { "TODO_GITHUB_OWNER" },
            repoProvider = { "TODO_GITHUB_REPO" },
            currentVersionProvider = { "2.1.0" },
            distributionChannel = DistributionChannel.GITHUB
        )
        assertEquals(
            UpdateCheckResult.Failure(UpdateCheckError.NotConfigured),
            placeholderChecker.checkForUpdates()
        )
        assertEquals(0, transportCalls)

        var capturedUrl = ""
        var capturedUserAgent = ""
        var capturedTimeout = 0
        val updateAvailableChecker = GitHubUpdateChecker(
            transport = HttpTransport { url, headers, timeoutMs ->
                capturedUrl = url
                capturedUserAgent = headers["User-Agent"].orEmpty()
                capturedTimeout = timeoutMs
                HttpResponse(
                    200,
                    """{"tag_name":"v2.10.0","html_url":"https://github.com/acme/deltarun/releases/tag/v2.10.0","body":"New features"}"""
                )
            },
            ioDispatcher = testDispatcher,
            ownerProvider = { "acme" },
            repoProvider = { "deltarun" },
            currentVersionProvider = { "2.1.0" },
            distributionChannel = DistributionChannel.GITHUB
        )
        val resAvailable = updateAvailableChecker.checkForUpdates()
        assertTrue(resAvailable is UpdateCheckResult.UpdateAvailable)
        assertEquals("https://api.github.com/repos/acme/deltarun/releases/latest", capturedUrl)
        assertTrue(capturedUserAgent.startsWith("DeltaRun/2.1.0"))
        assertEquals(10_000, capturedTimeout)

        val upToDateChecker = makeChecker(currentVersion = "2.1.0") {
            HttpResponse(200, """{"tag_name":"v2.1.0","html_url":"https://github.com/acme/deltarun/releases/tag/v2.1.0"}""")
        }
        assertEquals(
            UpdateCheckResult.UpToDate(currentVersion = "2.1.0", latestTag = "v2.1.0"),
            upToDateChecker.checkForUpdates()
        )

        assertEquals(
            UpdateCheckResult.Failure(UpdateCheckError.RateLimited),
            makeChecker { HttpResponse(403, """{"message":"API rate limit exceeded"}""") }.checkForUpdates()
        )
        assertEquals(
            UpdateCheckResult.Failure(UpdateCheckError.HttpError(404)),
            makeChecker { HttpResponse(404, """{"message":"Not Found"}""") }.checkForUpdates()
        )
        assertEquals(
            UpdateCheckResult.Failure(UpdateCheckError.Timeout),
            makeChecker { throw SocketTimeoutException("Read timed out") }.checkForUpdates()
        )
        assertEquals(
            UpdateCheckResult.Failure(UpdateCheckError.Offline),
            makeChecker { throw UnknownHostException("api.github.com") }.checkForUpdates()
        )
        assertEquals(
            UpdateCheckResult.Failure(UpdateCheckError.BadResponse),
            makeChecker { HttpResponse(200, "<html>bad gateway</html>") }.checkForUpdates()
        )
    }

    @Test
    fun `once per 24 hours auto check logic with fake clock respects switch and suppresses errors`() = runTest(testDispatcher) {
        var fakeNow = 1_000_000L
        val dayMs = UpdateConfig.AUTO_CHECK_INTERVAL_MS

        val checker = GitHubUpdateChecker(
            transport = HttpTransport { _, _, _ -> throw UnknownHostException("offline") },
            ioDispatcher = testDispatcher,
            clock = { fakeNow },
            ownerProvider = { "acme" },
            repoProvider = { "deltarun" },
            currentVersionProvider = { "2.1.0" },
            distributionChannel = DistributionChannel.GITHUB
        )

        assertFalse(checker.shouldRunAutomaticCheck(autoCheckEnabled = false, lastCheckedEpochMs = 0L))
        assertTrue(checker.shouldRunAutomaticCheck(autoCheckEnabled = true, lastCheckedEpochMs = 0L))
        assertFalse(
            checker.shouldRunAutomaticCheck(
                autoCheckEnabled = true,
                lastCheckedEpochMs = fakeNow,
                nowMs = fakeNow + dayMs - 1L
            )
        )
        assertTrue(
            checker.shouldRunAutomaticCheck(
                autoCheckEnabled = true,
                lastCheckedEpochMs = fakeNow,
                nowMs = fakeNow + dayMs
            )
        )
        assertTrue(
            checker.shouldRunAutomaticCheck(
                autoCheckEnabled = true,
                lastCheckedEpochMs = fakeNow + 5_000L,
                nowMs = fakeNow
            )
        )
    }

    @Test
    fun `whats new tracker never shows on fresh install and filters changelog entries newer than last seen version`() {
        val fresh = WhatsNewTracker.evaluateOnLaunch(
            lastSeenVersionCode = 0,
            currentVersionCode = 6,
            hasPriorInstallEvidence = false
        )
        assertFalse(fresh.shouldShowDialog)
        assertEquals(6, fresh.versionCodeToPersist)

        val upgrade = WhatsNewTracker.evaluateOnLaunch(
            lastSeenVersionCode = 5,
            currentVersionCode = 6,
            hasPriorInstallEvidence = true
        )
        assertTrue(upgrade.shouldShowDialog)
        assertEquals(6, upgrade.versionCodeToPersist)
        assertEquals(5, upgrade.minVersionCodeExclusive)

        val repeatLaunch = WhatsNewTracker.evaluateOnLaunch(
            lastSeenVersionCode = 6,
            currentVersionCode = 6,
            hasPriorInstallEvidence = true
        )
        assertFalse(repeatLaunch.shouldShowDialog)
        assertNull(repeatLaunch.versionCodeToPersist)

        val parsed = WhatsNewTracker.parseChangelog(
            """
            ## 7 | v2.2.0
            - Added intervals
            ## 6 | v2.1.0
            - Added update check
            ## 5 | v2.0.0
            - Added offline maps
            """.trimIndent()
        )
        assertEquals(listOf(7, 6, 5), parsed.map { it.versionCode })
        val newerThan5 = WhatsNewTracker.entriesNewerThan(
            entries = parsed,
            lastSeenVersionCode = 5,
            currentVersionCode = 7
        )
        assertEquals(listOf(7, 6), newerThan5.map { it.versionCode })
    }

    @Test
    fun `local crash reporter writes capped 20KB last_crash_txt overwrites previous file and calls previous handler`() {
        val baseDir = tempFolder.newFolder("crash_base")
        val crashFile = File(baseDir, LocalCrashReporter.LAST_CRASH_FILE_NAME)

        // First crash
        LocalCrashReporter.writeCrashReport(
            baseDir = baseDir,
            threadName = "main",
            throwable = IllegalStateException("First crash"),
            nowMs = 1_700_000_000_000L,
            versionName = "2.1.0",
            versionCode = 6,
            androidVersion = "Android 15 (API 35)",
            deviceModel = "Pixel 9"
        )
        assertTrue(crashFile.exists())
        val firstContent = crashFile.readText(Charsets.UTF_8)
        assertTrue(firstContent.contains("First crash"))
        assertTrue(firstContent.contains("v2.1.0 (6)"))
        assertTrue(firstContent.contains("Android 15 (API 35)"))
        assertTrue(firstContent.contains("Pixel 9"))

        // Huge second crash overwrites first and obeys strict 20 KB byte cap
        val hugeMessage = "अतिरिक्त-त्रुटि-".repeat(4_000)
        var previousCalled = false
        var previousThread: Thread? = null
        var previousThrowable: Throwable? = null
        val previousHandler = Thread.UncaughtExceptionHandler { thread, ex ->
            previousCalled = true
            previousThread = thread
            previousThrowable = ex
        }
        val handler = LocalCrashReporter.createUncaughtExceptionHandler(
            baseDir = baseDir,
            previousHandler = previousHandler,
            nowProvider = { 1_700_000_100_000L },
            versionName = "2.1.0",
            versionCode = 6,
            androidVersion = "Android 15 (API 35)",
            deviceModel = "Pixel 9"
        )
        val boom = RuntimeException("Second crash: $hugeMessage")
        handler.uncaughtException(Thread.currentThread(), boom)

        assertTrue(previousCalled)
        assertEquals(Thread.currentThread(), previousThread)
        assertEquals(boom, previousThrowable)
        assertTrue(crashFile.exists())
        assertTrue(crashFile.length() <= LocalCrashReporter.MAX_CRASH_FILE_BYTES.toLong())
        val secondContent = crashFile.readText(Charsets.UTF_8)
        assertFalse(secondContent.contains("First crash"))
        assertTrue(secondContent.contains("Second crash"))
        assertTrue(secondContent.contains("... [truncated]"))

        // Even if write fails (baseDir points to an existing regular file), previousHandler must still run
        val badBase = tempFolder.newFile("not_a_dir")
        var fallbackCalled = false
        val failingHandler = LocalCrashReporter.createUncaughtExceptionHandler(
            baseDir = badBase,
            previousHandler = Thread.UncaughtExceptionHandler { _, _ -> fallbackCalled = true }
        )
        failingHandler.uncaughtException(Thread.currentThread(), IllegalArgumentException("test"))
        assertTrue(fallbackCalled)

        // Clearing removes last_crash.txt
        assertTrue(LocalCrashReporter.clearReports(baseDir))
        assertFalse(crashFile.exists())
        assertNull(LocalCrashReporter.readLastCrash(baseDir))
    }

    @Test
    fun `feedback composer builds body with or without crash report and falls back to clipboard`() {
        val sampleCrash = "Exception: Boom\n" + "at Frame.run(File.kt:10)\n".repeat(400)

        val bodyWithoutCrash = FeedbackComposer.buildFeedbackBody(
            appVersion = "v2.1.0 (6)",
            androidVersion = "Android 15 (API 35)",
            deviceModel = "Pixel 9",
            includeCrashReport = false,
            crashText = sampleCrash
        )
        assertTrue(bodyWithoutCrash.contains("v2.1.0 (6)"))
        assertTrue(bodyWithoutCrash.contains("Android 15 (API 35)"))
        assertTrue(bodyWithoutCrash.contains("Pixel 9"))
        assertFalse(bodyWithoutCrash.contains("Boom"))
        assertFalse(bodyWithoutCrash.contains("Last Crash Report"))

        val bodyWithCrash = FeedbackComposer.buildFeedbackBody(
            appVersion = "v2.1.0 (6)",
            androidVersion = "Android 15 (API 35)",
            deviceModel = "Pixel 9",
            includeCrashReport = true,
            crashText = sampleCrash,
            maxCrashChars = 250
        )
        assertTrue(bodyWithCrash.contains("Last Crash Report"))
        assertTrue(bodyWithCrash.contains("Exception: Boom"))
        assertTrue(bodyWithCrash.contains("... [trimmed]"))

        val mailIntent = FeedbackComposer.buildMailtoIntent(
            recipientEmail = LegalConfig.LEGAL_CONTACT_EMAIL,
            subject = "DeltaRun v2.1.0 Feedback",
            body = bodyWithoutCrash
        )
        assertEquals(Intent.ACTION_SENDTO, mailIntent.action)
        assertEquals("mailto", mailIntent.data?.scheme)
        assertTrue(mailIntent.dataString.orEmpty().contains("mailto:"))
        assertEquals("DeltaRun v2.1.0 Feedback", mailIntent.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals(bodyWithoutCrash, mailIntent.getStringExtra(Intent.EXTRA_TEXT))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val outcome = FeedbackComposer.sendFeedbackEmailOrCopy(
            context = context,
            recipientEmail = LegalConfig.LEGAL_CONTACT_EMAIL,
            subject = "Subject Test",
            body = bodyWithCrash,
            clipboardLabel = "DeltaRun Feedback",
            copiedFallbackMessage = "Copied to clipboard",
            activityStarter = { throw android.content.ActivityNotFoundException("No mail app") }
        )
        assertEquals(FeedbackLaunchOutcome.COPIED_TO_CLIPBOARD, outcome)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue(clipText.contains(LegalConfig.LEGAL_CONTACT_EMAIL))
        assertTrue(clipText.contains("Subject Test"))
        assertTrue(clipText.contains("Pixel 9"))
    }

    @Test
    fun `checker refuses automatic and manual checks with zero network calls when distribution does not support self updates`() = runTest(testDispatcher) {
        listOf(DistributionChannel.OPPO, DistributionChannel.PLAY).forEach { channel ->
            var transportCalls = 0
            val checker = GitHubUpdateChecker(
                transport = HttpTransport { _, _, _ ->
                    transportCalls++
                    HttpResponse(200, """{"tag_name":"v2.10.0","html_url":"https://github.com/acme/deltarun/releases/tag/v2.10.0"}""")
                },
                ioDispatcher = testDispatcher,
                ownerProvider = { "acme" },
                repoProvider = { "deltarun" },
                currentVersionProvider = { "2.1.0" },
                distributionChannel = channel
            )

            assertFalse(checker.supportsSelfUpdateCheck)
            assertFalse(checker.shouldRunAutomaticCheck(autoCheckEnabled = true, lastCheckedEpochMs = 0L))
            assertEquals(
                UpdateCheckResult.Failure(UpdateCheckError.DisabledForDistribution),
                checker.checkForUpdates()
            )
            assertEquals(0, transportCalls)
        }
    }

    private fun makeChecker(
        currentVersion: String = "2.1.0",
        distributionChannel: DistributionChannel = DistributionChannel.GITHUB,
        block: () -> HttpResponse
    ): GitHubUpdateChecker = GitHubUpdateChecker(
        transport = HttpTransport { _, _, _ -> block() },
        ioDispatcher = testDispatcher,
        ownerProvider = { "acme" },
        repoProvider = { "deltarun" },
        currentVersionProvider = { currentVersion },
        distributionChannel = distributionChannel
    )
}
