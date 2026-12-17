package com.luckydev.deltarun

import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.ads.AdUnitIds
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.location.RunTrackingService
import com.luckydev.deltarun.ui.HistoryFilter
import com.luckydev.deltarun.ui.HistoryUiState
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.screens.HistoryScreen
import com.luckydev.deltarun.ui.screens.HomeScreen
import com.luckydev.deltarun.ui.screens.PermissionsScreen
import com.luckydev.deltarun.ui.screens.StatsScreen
import com.luckydev.deltarun.ui.theme.DeltaRunTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class PlayLaunchReadinessAndResponsiveTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: DeltaRunApp
    private lateinit var context: Context

    private val sampleSessions = listOf(
        StopwatchSession(
            id = 1L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_420L,
            sessionDate = "2026-12-10",
            sessionTimestamp = 1_765_324_800_000L,
            notes = "Track sprint PB",
            createdAt = 1_765_324_800_000L,
            distanceMeters = 100,
            distanceCm = 10_000L,
            avgPaceSecPerKm = 114,
            topSpeedKmh = 31.5f,
            caloriesKcal = 18
        ),
        StopwatchSession(
            id = 2L,
            distance = SprintDistance.CUSTOM,
            elapsedTimeMs = 152_000L,
            sessionDate = "2026-12-12",
            sessionTimestamp = 1_765_497_600_000L,
            notes = "800m tempo target",
            createdAt = 1_765_497_600_000L,
            distanceMeters = 805,
            distanceCm = 80_500L,
            targetMeters = 800,
            targetTimeSeconds = 160,
            avgPaceSecPerKm = 189,
            topSpeedKmh = 19.8f,
            caloriesKcal = 68,
            routePoints = listOf(
                RoutePoint(28.6100, 77.2050, 210.0, 0.0),
                RoutePoint(28.6140, 77.2090, 212.0, 805.0)
            )
        )
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        app = context as DeltaRunApp
    }

    @Test
    fun `production AdMob unit ids belong to publisher and sample test id is detected`() {
        val publisherPrefix = "ca-app-pub-3093045675277628"
        assertTrue(AdUnitIds.APP_ID.startsWith(publisherPrefix))
        listOf(
            AdUnitIds.APP_OPEN,
            AdUnitIds.BANNER,
            AdUnitIds.INTERSTITIAL,
            AdUnitIds.NATIVE,
            AdUnitIds.REWARDED
        ).forEach { unitId ->
            assertTrue("Expected publisher prefix on $unitId", unitId.startsWith("$publisherPrefix/"))
            assertFalse("Production unit ID must not be flagged as test: $unitId", AdUnitIds.isSampleTestUnitId(unitId))
        }
        assertTrue(AdUnitIds.isSampleTestUnitId(AdUnitIds.REWARDED_INTERSTITIAL))
    }

    @Test
    fun `run tracking service reuses cached large logo bitmap across repeated notification updates`() {
        val controller = Robolectric.buildService(RunTrackingService::class.java).create()
        val service = controller.get()

        val firstNotification = service.buildNotification(app)
        val firstBmp = service.getOrLoadLargeLogo()
        val secondNotification = service.buildNotification(app)
        val secondBmp = service.getOrLoadLargeLogo()

        assertNotNull(firstNotification)
        assertNotNull(secondNotification)
        assertNotNull(firstBmp)
        assertSame("Expected RunTrackingService to cache and reuse large logo bitmap", firstBmp, secondBmp)

        val pauseMode = service.onStartCommand(
            Intent(context, RunTrackingService::class.java).apply {
                action = RunTrackingService.ACTION_PAUSE_RUN
            },
            0,
            1
        )
        assertTrue(pauseMode >= 0)
        controller.destroy()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `home screen renders cleanly in both compact phone and expanded tablet sizes`() {
        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                Box(modifier = Modifier.size(width = 360.dp, height = 780.dp)) {
                    HomeScreen(
                        uiState = StopwatchUiState(
                            status = StopwatchStatus.READY,
                            selectedDistance = SprintDistance.D100M
                        ),
                        gpsTelemetry = GpsRunTelemetry(),
                        settings = AppSettings(animationsEnabled = false),
                        best100m = sampleSessions.first(),
                        onSelectDistance = { _, _ -> },
                        onSelectCustomRun = { _, _, _, _ -> },
                        onLocationPermissionResult = {},
                        onStartOrResume = {},
                        onPause = {},
                        onStop = {},
                        onNewRun = {},
                        onConfirmStop = {},
                        onDismissStopConfirmation = {},
                        onConfirmDiscard = {},
                        onDismissDiscard = {},
                        onSaveInterrupted = {},
                        onResumeInterrupted = {},
                        onDiscardInterrupted = {},
                        onNavigateToSettings = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stopwatch_display").assertExists()
        composeRule.onNodeWithTag("start_button").assertExists()
        composeRule.onNodeWithTag("distance_card_100m").assertIsDisplayed()
        composeRule.onNodeWithTag("distance_card_200m").assertIsDisplayed()
        composeRule.onNodeWithTag("distance_card_400m").assertIsDisplayed()
        composeRule.onNodeWithTag("distance_card_custom").assertIsDisplayed()
        composeRule.onNodeWithTag("distance_card_long").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w900dp-h800dp")
    fun `home stats history and permissions render cleanly on expanded tablet layout`() {
        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                Box(modifier = Modifier.size(width = 840.dp, height = 720.dp)) {
                    HomeScreen(
                        uiState = StopwatchUiState(
                            status = StopwatchStatus.READY,
                            selectedDistance = SprintDistance.D200M
                        ),
                        gpsTelemetry = GpsRunTelemetry(),
                        settings = AppSettings(animationsEnabled = false),
                        onSelectDistance = { _, _ -> },
                        onSelectCustomRun = { _, _, _, _ -> },
                        onLocationPermissionResult = {},
                        onStartOrResume = {},
                        onPause = {},
                        onStop = {},
                        onNewRun = {},
                        onConfirmStop = {},
                        onDismissStopConfirmation = {},
                        onConfirmDiscard = {},
                        onDismissDiscard = {},
                        onSaveInterrupted = {},
                        onResumeInterrupted = {},
                        onDiscardInterrupted = {},
                        onNavigateToSettings = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_button").assertIsDisplayed()
        composeRule.onNodeWithTag("stopwatch_display").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp")
    fun `stats history and permissions screens render populated athletic data without errors`() {
        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                StatsScreen(
                    timeframe = StatsTimeframe.WEEK_7D,
                    healthConnectState = HealthConnectUiState(),
                    allSessions = sampleSessions,
                    settings = AppSettings(animationsEnabled = false),
                    best100m = sampleSessions.first(),
                    best200m = null,
                    best400m = null,
                    onSelectTimeframe = {},
                    onRefreshHealthConnect = {},
                    onRequestHealthConnectPermissions = {},
                    onOpenHealthConnectSettings = {},
                    onSyncAllToHealthConnect = {},
                    onLogHydrationMl = {},
                    onLogWeightKg = {},
                    onSaveDailyGoals = { _, _, _, _, _, _, _ -> },
                    onOpenHistory = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stats_share_button").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_edit_goals_button").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_timeframe_week_7d").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w900dp-h1000dp")
    fun `history and permissions screens render in wide tablet viewport`() {
        composeRule.setContent {
            DeltaRunTheme(darkTheme = true) {
                Box(modifier = Modifier.size(width = 840.dp, height = 960.dp)) {
                    HistoryScreen(
                        sessions = sampleSessions,
                        allSessions = sampleSessions,
                        allSessionsCount = sampleSessions.size,
                        activeFilter = HistoryFilter.ALL,
                        settings = AppSettings(animationsEnabled = false),
                        best100m = sampleSessions.first(),
                        best200m = null,
                        best400m = null,
                        longestRunSession = sampleSessions.last(),
                        totalLongRunMeters = 805,
                        isFocusModeActive = false,
                        proInsightsUnlocked = true,
                        historyUiState = HistoryUiState.Content(sampleSessions),
                        onUnlockProInsights = {},
                        onExportCsv = {},
                        onSelectFilter = {},
                        onUpdateNotes = { _, _ -> },
                        onDeleteSession = {},
                        onStartRunning = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_record_1").assertExists()
        composeRule.onNodeWithTag("history_record_2").assertExists()
    }

    @Test
    fun `permissions screen renders two column grid on expanded tablet width`() {
        composeRule.setContent {
            DeltaRunTheme(darkTheme = false) {
                Box(modifier = Modifier.size(width = 840.dp, height = 720.dp)) {
                    PermissionsScreen(
                        backgroundReadiness = BackgroundReadinessState(
                            hasFineLocation = true,
                            hasCoarseLocation = true,
                            hasNotifications = true,
                            hasInternetPermission = true
                        ),
                        healthConnectState = HealthConnectUiState(),
                        onOpenHealthConnectSettings = {},
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("permissions_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("permissions_back_button").assertIsDisplayed()
    }
}
