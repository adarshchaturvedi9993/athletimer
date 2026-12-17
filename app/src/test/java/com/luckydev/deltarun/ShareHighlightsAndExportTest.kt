package com.luckydev.deltarun

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.FitnessDashboardCalculator
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.RunSplit
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.share.FitnessStatsHighlightRenderer
import com.luckydev.deltarun.share.FitnessStatsShareData
import com.luckydev.deltarun.share.HighlightAspectRatio
import com.luckydev.deltarun.share.HighlightCardTheme
import com.luckydev.deltarun.share.HighlightShareConfig
import com.luckydev.deltarun.share.HighlightShareData
import com.luckydev.deltarun.share.HighlightTemplateStyle
import com.luckydev.deltarun.share.RunHighlightBitmapRenderer
import com.luckydev.deltarun.share.SocialShareDispatcher
import com.luckydev.deltarun.share.buildFitnessStatsShareCaption
import com.luckydev.deltarun.share.buildPromoShareCaption
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.round

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShareHighlightsAndExportTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `maps highlight bitmap renderer generates all aspect ratios and transparent stickers cleanly`() {
        val route = listOf(
            RoutePoint(28.6139, 77.2090, 210.0, 0.0),
            RoutePoint(28.6152, 77.2106, 214.0, 210.0),
            RoutePoint(28.6170, 77.2118, 218.0, 440.0),
            RoutePoint(28.6185, 77.2134, 215.0, 680.0)
        )
        val gpsData = HighlightShareData(
            sessionId = 99L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_512_340L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 5020,
            distanceCm = 502_045L,
            avgPaceSecPerKm = 301,
            topSpeedKmh = 16.4f,
            elevationGainMeters = 42,
            caloriesKcal = 335,
            cadenceSpm = 176,
            stepsCount = 4200,
            isPersonalBest = true,
            routePoints = route
        )

        HighlightAspectRatio.entries.forEach { ratio ->
            val bmp = RunHighlightBitmapRenderer.render(
                context = context,
                data = gpsData,
                config = HighlightShareConfig(
                    theme = HighlightCardTheme.SATELLITE_CRIMSON,
                    aspectRatio = ratio
                ),
                scaleFactor = 0.5f
            )
            assertEquals((ratio.widthPx * 0.5f).toInt().coerceAtLeast(360), bmp.width)
            assertEquals((ratio.heightPx * 0.5f).toInt().coerceAtLeast(360), bmp.height)
            bmp.recycle()
        }

        val stickerBmp = RunHighlightBitmapRenderer.render(
            context = context,
            data = gpsData,
            config = HighlightShareConfig(
                theme = HighlightCardTheme.TRANSPARENT_STICKER,
                aspectRatio = HighlightAspectRatio.STORY_9_16
            ),
            scaleFactor = 0.5f
        )
        assertEquals(0, Color.alpha(stickerBmp.getPixel(4, 4)))
        stickerBmp.recycle()

        val sprintData = HighlightShareData(
            sessionId = 100L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_180L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 100,
            distanceCm = 10_000L,
            isPersonalBest = true
        )
        val droneSprint = RunHighlightBitmapRenderer.render(
            context = context,
            data = sprintData,
            config = HighlightShareConfig(
                theme = HighlightCardTheme.DRONE_MONO,
                aspectRatio = HighlightAspectRatio.SQUARE_1_1
            ),
            scaleFactor = 0.5f
        )
        assertEquals(540, droneSprint.width)
        assertEquals(540, droneSprint.height)
        droneSprint.recycle()

        val caption = buildPromoShareCaption(gpsData, headline = "MORNING 5K")
        assertTrue(caption.contains("MORNING 5K"))
        assertTrue(caption.contains("[PERSONAL BEST]"))
        assertTrue(caption.contains("#DeltaRun"))

        val targetMetData = HighlightShareData(
            sessionId = 101L,
            distance = SprintDistance.CUSTOM,
            elapsedTimeMs = 230_000L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 1050,
            distanceCm = 105_000L,
            targetMeters = 1000,
            targetTimeSeconds = 240,
            avgPaceSecPerKm = 219,
            isPersonalBest = false
        )
        assertEquals("TARGET 1000M", targetMetData.modeBadgeLabel)
        val targetBmp = RunHighlightBitmapRenderer.render(
            context = context,
            data = targetMetData,
            config = HighlightShareConfig(
                theme = HighlightCardTheme.EDITORIAL_CREAM,
                aspectRatio = HighlightAspectRatio.FEED_4_5
            ),
            scaleFactor = 0.5f
        )
        assertEquals(540, targetBmp.width)
        targetBmp.recycle()
    }

    @Test
    fun `csv and png sticker export write full fileprovider uris and clipboard entries`() {
        val session = StopwatchSession(
            id = 42L,
            distance = SprintDistance.CUSTOM,
            elapsedTimeMs = 195_420L,
            sessionDate = "2026-12-08",
            sessionTimestamp = 1_733_600_000_000L,
            createdAt = 1_733_600_000_000L,
            distanceMeters = 800,
            targetMeters = 800,
            avgPaceSecPerKm = 244,
            topSpeedKmh = 17.2f,
            elevationGainMeters = 14,
            caloriesKcal = 68,
            cadenceSpm = 182,
            stepsCount = 620,
            notes = "Felt strong, \"fast\" finish\non final straight"
        )
        val csv = SocialShareDispatcher.buildTrainingCsv(
            sessions = listOf(session),
            showCentiseconds = true
        )
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        assertTrue(lines[0].contains("target_meters"))
        assertTrue(lines[0].contains("steps_count"))
        assertTrue(lines[1].contains(",800,"))
        assertTrue(lines[1].contains(",620,"))
        assertTrue(lines[1].contains("\"\"fast\"\""))

        val uri = SocialShareDispatcher.writeCsvToShareUri(context, csv)
        assertEquals("com.luckydev.deltarun.fileprovider", uri.authority)
        assertTrue(uri.toString().endsWith(".csv"))

        val stickerBmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val stickerUri = SocialShareDispatcher.writeBitmapToShareUri(
            context = context,
            bitmap = stickerBmp,
            fileStem = "test_sticker"
        )
        assertEquals("com.luckydev.deltarun.fileprovider", stickerUri.authority)
        assertTrue(stickerUri.toString().endsWith(".png"))
        val copied = SocialShareDispatcher.copyStickerUriToClipboard(
            context = context,
            imageUri = stickerUri,
            label = "DeltaRun Start Time"
        )
        assertTrue(copied)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals(stickerUri, clipboard.primaryClip?.getItemAt(0)?.uri)
        stickerBmp.recycle()
    }

    @Test
    fun `fitness stats highlight renderer generates all themes ratios and transparent stickers cleanly`() {
        val now = 1_733_600_000_000L
        val session = StopwatchSession(
            id = 7L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_500_000L,
            sessionDate = "2026-12-08",
            sessionTimestamp = now,
            createdAt = now,
            distanceMeters = 5000,
            distanceCm = 500_000L,
            avgPaceSecPerKm = 300,
            topSpeedKmh = 15.8f,
            elevationGainMeters = 36,
            caloriesKcal = 320,
            cadenceSpm = 174,
            stepsCount = 4150
        )
        val dashboard = FitnessDashboardCalculator.compute(
            timeframe = StatsTimeframe.WEEK_7D,
            healthState = HealthConnectUiState(),
            sessions = listOf(session),
            settings = AppSettings(),
            nowMs = now
        )
        val statsShareData = FitnessStatsShareData.fromDashboard(
            timeframe = StatsTimeframe.WEEK_7D,
            dashboard = dashboard,
            nowMs = now
        )
        val caption = buildFitnessStatsShareCaption(statsShareData, "WEEKLY GRIND")
        assertTrue(caption.contains("WEEKLY GRIND"))
        assertTrue(caption.contains("#FitnessStats"))

        HighlightAspectRatio.entries.forEach { ratio ->
            val bmp = FitnessStatsHighlightRenderer.render(
                context = context,
                data = statsShareData,
                config = HighlightShareConfig(
                    theme = HighlightCardTheme.SATELLITE_CRIMSON,
                    aspectRatio = ratio,
                    headline = "VERY LONG TRAINING HEADLINE THAT MUST SHRINK CLEANLY WITHOUT OVERLAP"
                ),
                scaleFactor = 0.5f
            )
            assertEquals((ratio.widthPx * 0.5f).toInt().coerceAtLeast(360), bmp.width)
            assertEquals((ratio.heightPx * 0.5f).toInt().coerceAtLeast(360), bmp.height)
            bmp.recycle()
        }

        val stickerBmp = FitnessStatsHighlightRenderer.render(
            context = context,
            data = statsShareData,
            config = HighlightShareConfig(
                theme = HighlightCardTheme.TRANSPARENT_STICKER,
                aspectRatio = HighlightAspectRatio.STORY_9_16
            ),
            scaleFactor = 0.5f
        )
        assertEquals(0, Color.alpha(stickerBmp.getPixel(4, 4)))
        stickerBmp.recycle()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `all 20 highlight template styles render cleanly across ratio and sprint variants`() {
        val route = listOf(
            RoutePoint(24.0226, 81.3812, 385.0, 0.0),
            RoutePoint(24.0278, 81.3834, 388.0, 620.0),
            RoutePoint(24.0332, 81.3821, 394.0, 1280.0),
            RoutePoint(24.0410, 81.3845, 391.0, 2060.0)
        )
        val splits = listOf(
            RunSplit(splitIndex = 1, distanceMeters = 1000, splitTimeMs = 282_000L, paceSecPerKm = 282),
            RunSplit(splitIndex = 2, distanceMeters = 2000, splitTimeMs = 564_000L, paceSecPerKm = 282)
        )
        val gpsData = HighlightShareData(
            sessionId = 505L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 582_000L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 2060,
            distanceCm = 206_000L,
            avgPaceSecPerKm = 282,
            topSpeedKmh = 14.8f,
            elevationGainMeters = 7,
            caloriesKcal = 158,
            cadenceSpm = 172,
            stepsCount = 2140,
            isPersonalBest = true,
            routePoints = route,
            splits = splits
        )

        assertEquals(20, HighlightTemplateStyle.entries.size)
        assertEquals("Map 3D", HighlightTemplateStyle.SATELLITE_FLYOVER_POSTER.displayName)

        HighlightTemplateStyle.entries.forEach { style ->
            val cfg = HighlightShareConfig(
                aspectRatio = HighlightAspectRatio.STORY_9_16,
                headline = "Morning Run",
                templateStyle = style,
                locationTitle = "Beohari",
                locationSubtitle = "MADHYA PRADESH"
            )
            assertEquals(style.isTransparent, cfg.isEffectivelyTransparent)
            val bmp = RunHighlightBitmapRenderer.render(
                context = context,
                data = gpsData,
                config = cfg,
                scaleFactor = 0.35f
            )
            assertEquals((cfg.aspectRatio.widthPx * 0.35f).toInt().coerceAtLeast(240), bmp.width)
            assertEquals((cfg.aspectRatio.heightPx * 0.35f).toInt().coerceAtLeast(240), bmp.height)
            if (style.isTransparent) {
                val cornerAlpha = Color.alpha(bmp.getPixel(2, 2))
                assertEquals("Expected transparent corner for ${style.id}", 0, cornerAlpha)
            }
            bmp.recycle()
        }

        val routeEdgeBmp = RunHighlightBitmapRenderer.render(
            context = context,
            data = gpsData,
            config = HighlightShareConfig(
                aspectRatio = HighlightAspectRatio.STORY_9_16,
                templateStyle = HighlightTemplateStyle.VERTICAL_ROUTE_EDGE
            ),
            scaleFactor = 0.35f
        )
        val cleanEdgeBmp = RunHighlightBitmapRenderer.render(
            context = context,
            data = gpsData,
            config = HighlightShareConfig(
                aspectRatio = HighlightAspectRatio.STORY_9_16,
                templateStyle = HighlightTemplateStyle.VERTICAL_EDGE_CLEAN
            ),
            scaleFactor = 0.35f
        )
        var diffPixels = 0
        for (y in 0 until routeEdgeBmp.height step 4) {
            for (x in 0 until routeEdgeBmp.width step 4) {
                if (routeEdgeBmp.getPixel(x, y) != cleanEdgeBmp.getPixel(x, y)) diffPixels++
            }
        }
        assertTrue(
            "VERTICAL_ROUTE_EDGE and VERTICAL_EDGE_CLEAN should differ where center route renders",
            diffPixels > 10
        )
        routeEdgeBmp.recycle()
        cleanEdgeBmp.recycle()

        val minScaleBmp = RunHighlightBitmapRenderer.render(
            context = context,
            data = gpsData,
            config = HighlightShareConfig(
                aspectRatio = HighlightAspectRatio.STORY_9_16,
                templateStyle = HighlightTemplateStyle.CAPSULE_CLUSTER
            ),
            scaleFactor = 0.15f
        )
        assertEquals(240, minScaleBmp.width)
        assertEquals(round(240f / (9f / 16f)).toInt(), minScaleBmp.height)
        minScaleBmp.recycle()

        val sprintData = HighlightShareData(
            sessionId = 506L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_420L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 100,
            distanceCm = 10_000L
        )
        listOf(
            HighlightTemplateStyle.LIGHT_MAP_POSTER,
            HighlightTemplateStyle.STAMP_TICKET,
            HighlightTemplateStyle.STICKER_HUD_3COL,
            HighlightTemplateStyle.KM_SPLITS_BARS
        ).forEach { style ->
            val bmp = RunHighlightBitmapRenderer.render(
                context = context,
                data = sprintData,
                config = HighlightShareConfig(
                    aspectRatio = HighlightAspectRatio.STORY_9_16,
                    templateStyle = style
                ),
                scaleFactor = 0.35f
            )
            assertTrue(bmp.width > 0 && bmp.height > 0)
            bmp.recycle()
        }
    }

    @Test
    fun `top 6 highlight templates are free and remaining 14 require rewarded unlock persistence`() = runTest {
        val expectedFree = listOf(
            HighlightTemplateStyle.LIGHT_MAP_POSTER,
            HighlightTemplateStyle.DARK_FRAME_INSET_MAP,
            HighlightTemplateStyle.STICKER_HUD_3COL,
            HighlightTemplateStyle.STICKER_HUD_6COL,
            HighlightTemplateStyle.START_TIME_PILL,
            HighlightTemplateStyle.LOCATION_BADGE
        )
        assertEquals(6, HighlightTemplateStyle.freeTemplates.size)
        assertEquals(expectedFree, HighlightTemplateStyle.freeTemplates)
        assertEquals(expectedFree, HighlightTemplateStyle.entries.take(6))
        assertEquals(14, HighlightTemplateStyle.proTemplates.size)
        assertEquals(HighlightTemplateStyle.entries.drop(6), HighlightTemplateStyle.proTemplates)

        val prefs = FakePreferencesRepository()
        assertEquals(emptySet<String>(), prefs.getUnlockedShareTemplates())

        HighlightTemplateStyle.freeTemplates.forEach { style ->
            assertTrue(
                "Free template ${style.id} must be unlocked with empty unlocked set",
                HighlightTemplateStyle.isTemplateUnlocked(style, prefs.getUnlockedShareTemplates())
            )
        }
        HighlightTemplateStyle.proTemplates.forEach { style ->
            assertFalse(
                "Pro template ${style.id} must be locked initially",
                HighlightTemplateStyle.isTemplateUnlocked(style, prefs.getUnlockedShareTemplates())
            )
        }

        val targetPro = HighlightTemplateStyle.STAMP_TICKET
        prefs.unlockShareTemplate(targetPro.id)
        assertTrue(HighlightTemplateStyle.isTemplateUnlocked(targetPro, prefs.getUnlockedShareTemplates()))
        assertFalse(
            HighlightTemplateStyle.isTemplateUnlocked(
                HighlightTemplateStyle.KM_SPLITS_BARS,
                prefs.getUnlockedShareTemplates()
            )
        )

        prefs.clearAll()
        assertEquals(emptySet<String>(), prefs.getUnlockedShareTemplates())
        assertFalse(HighlightTemplateStyle.isTemplateUnlocked(targetPro, prefs.getUnlockedShareTemplates()))
    }
}
