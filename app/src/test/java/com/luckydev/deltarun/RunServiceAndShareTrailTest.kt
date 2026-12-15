package com.luckydev.deltarun

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.location.RunTrackingService
import com.luckydev.deltarun.share.HighlightAspectRatio
import com.luckydev.deltarun.share.HighlightShareConfig
import com.luckydev.deltarun.share.HighlightShareData
import com.luckydev.deltarun.share.HighlightTemplateStyle
import com.luckydev.deltarun.share.RunHighlightBitmapRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RunServiceAndShareTrailTest {

    private lateinit var app: DeltaRunApp
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        app = context as DeltaRunApp
    }

    @Test
    fun `live run notification builds compact and expanded views safely and stop dispatches cleanly`() {
        val controller = Robolectric.buildService(RunTrackingService::class.java).create()
        val service = controller.get()

        val notification = service.buildNotification(app)
        assertNotNull(notification.contentView)
        assertNotNull(notification.bigContentView)
        assertTrue((notification.flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0)
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertEquals("deltarun_live_run_tracking", notification.channelId)

        // Dispatch stop command safely without throwing even before foreground entered
        val stopIntent = Intent(context, RunTrackingService::class.java).apply {
            action = RunTrackingService.ACTION_STOP_SERVICE
        }
        val startMode = service.onStartCommand(stopIntent, 0, 1)
        assertTrue(startMode >= 0)

        RunTrackingService.stop(context)
        val stoppedIntent = Shadows.shadowOf(app).nextStoppedService
        assertNotNull(stoppedIntent)
        assertEquals(RunTrackingService::class.java.name, stoppedIntent.component?.className)
        controller.destroy()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `share templates draw visible trail pixels between start and end coordinates`() {
        val trail = listOf(
            RoutePoint(28.6100, 77.2050, 210.0, 0.0),
            RoutePoint(28.6130, 77.2080, 212.0, 440.0),
            RoutePoint(28.6150, 77.2120, 215.0, 920.0),
            RoutePoint(28.6185, 77.2155, 218.0, 1450.0)
        )
        val dataWithTrail = HighlightShareData(
            sessionId = 777L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 420_000L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 1450,
            distanceCm = 145_000L,
            avgPaceSecPerKm = 290,
            routePoints = trail
        )
        val dataEmptyTrail = dataWithTrail.copy(routePoints = emptyList())

        listOf(
            HighlightTemplateStyle.LIGHT_MAP_POSTER,
            HighlightTemplateStyle.DARK_FRAME_INSET_MAP,
            HighlightTemplateStyle.VERTICAL_ROUTE_EDGE
        ).forEach { style ->
            val withTrailBmp = RunHighlightBitmapRenderer.render(
                context = context,
                data = dataWithTrail,
                config = HighlightShareConfig(
                    aspectRatio = HighlightAspectRatio.FEED_4_5,
                    templateStyle = style
                ),
                scaleFactor = 0.4f
            )
            val withoutTrailBmp = RunHighlightBitmapRenderer.render(
                context = context,
                data = dataEmptyTrail,
                config = HighlightShareConfig(
                    aspectRatio = HighlightAspectRatio.FEED_4_5,
                    templateStyle = style
                ),
                scaleFactor = 0.4f
            )

            var changedPixels = 0
            for (y in 0 until withTrailBmp.height step 3) {
                for (x in 0 until withTrailBmp.width step 3) {
                    if (withTrailBmp.getPixel(x, y) != withoutTrailBmp.getPixel(x, y)) {
                        changedPixels++
                    }
                }
            }
            assertTrue(
                "Expected visible trail + Start/Finish marker difference for ${style.id}, changedPixels=$changedPixels",
                changedPixels > 30
            )
            withTrailBmp.recycle()
            withoutTrailBmp.recycle()
        }

        // Verify two-point minimum trail does not crash and renders transparent sticker safely
        val twoPointBmp = RunHighlightBitmapRenderer.render(
            context = context,
            data = dataWithTrail.copy(routePoints = trail.take(2)),
            config = HighlightShareConfig(
                aspectRatio = HighlightAspectRatio.STORY_9_16,
                templateStyle = HighlightTemplateStyle.MINIMAL_ROUTE_MARK
            ),
            scaleFactor = 0.4f
        )
        assertEquals(0, Color.alpha(twoPointBmp.getPixel(2, 2)))
        twoPointBmp.recycle()
    }
}
