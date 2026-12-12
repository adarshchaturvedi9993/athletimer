package com.luckydev.athletimer.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.map.MapLibreInitializer
import com.luckydev.athletimer.map.MapStyleProvider
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.Style
import org.maplibre.android.snapshotter.MapSnapshotter
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tan

data class CapturedMapSnapshot(
    val bitmap: Bitmap,
    val normalizedRoutePoints: List<Pair<Float, Float>>
)

data class RouteMapSnapshots(
    val lightSnapshot: CapturedMapSnapshot? = null,
    val darkSnapshot: CapturedMapSnapshot? = null
) {
    val hasAny: Boolean
        get() = lightSnapshot != null || darkSnapshot != null

    val cacheToken: Int
        get() = ((lightSnapshot?.hashCode() ?: 0) * 31) xor (darkSnapshot?.hashCode() ?: 0)

    fun recycle() {
        lightSnapshot?.bitmap?.takeIf { !it.isRecycled }?.recycle()
        darkSnapshot?.bitmap?.takeIf { !it.isRecycled }?.recycle()
    }
}

internal object MapSnapshotHelper {

    private const val TAG = "MapSnapshotHelper"
    private const val SNAPSHOT_TIMEOUT_MS = 3_500L

    suspend fun captureRouteSnapshots(
        context: Context,
        routePoints: List<RoutePoint>,
        aspectRatio: HighlightAspectRatio
    ): RouteMapSnapshots = coroutineScope {
        if (routePoints.size < 2) return@coroutineScope RouteMapSnapshots()
        if (!MapLibreInitializer.ensureInitialized(context)) return@coroutineScope RouteMapSnapshots()

        val targetWidth = 720
        val targetHeight = kotlin.math.round(targetWidth / aspectRatio.ratio).toInt().coerceIn(480, 1280)

        val lightDeferred = async {
            captureSingleSnapshot(
                context = context,
                routePoints = routePoints,
                styleUrl = MapStyleProvider.LIBERTY_STYLE_URL,
                widthPx = targetWidth,
                heightPx = targetHeight
            )
        }
        val darkDeferred = async {
            captureSingleSnapshot(
                context = context,
                routePoints = routePoints,
                styleUrl = MapStyleProvider.DARK_STYLE_URL,
                widthPx = targetWidth,
                heightPx = targetHeight
            )
        }
        RouteMapSnapshots(
            lightSnapshot = lightDeferred.await(),
            darkSnapshot = darkDeferred.await()
        )
    }

    suspend fun captureSingleSnapshot(
        context: Context,
        routePoints: List<RoutePoint>,
        styleUrl: String,
        widthPx: Int,
        heightPx: Int
    ): CapturedMapSnapshot? {
        if (routePoints.size < 2) return null
        if (!MapLibreInitializer.ensureInitialized(context)) return null

        val minLat = routePoints.minOf { it.latitude }
        val maxLat = routePoints.maxOf { it.latitude }
        val minLon = routePoints.minOf { it.longitude }
        val maxLon = routePoints.maxOf { it.longitude }
        val midLat = (minLat + maxLat) * 0.5
        val midLon = (minLon + maxLon) * 0.5
        val halfLat = maxOf((maxLat - minLat) * 0.5, 0.0012) * 1.48
        val halfLon = maxOf((maxLon - minLon) * 0.5, 0.0012) * 1.48
        val bounds = LatLngBounds.from(
            (midLat + halfLat).coerceIn(-85.0, 85.0),
            (midLon + halfLon).coerceIn(-179.9, 179.9),
            (midLat - halfLat).coerceIn(-85.0, 85.0),
            (midLon - halfLon).coerceIn(-179.9, 179.9)
        )

        return withTimeoutOrNull(SNAPSHOT_TIMEOUT_MS) {
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { cont ->
                    var snapshotter: MapSnapshotter? = null
                    try {
                        val options = MapSnapshotter.Options(widthPx, heightPx)
                            .withStyleBuilder(Style.Builder().fromUri(styleUrl))
                            .withRegion(bounds)
                            .withPixelRatio(1f)
                            .withLogo(false)

                        val created = MapSnapshotter(context.applicationContext, options)
                        snapshotter = created

                        cont.invokeOnCancellation {
                            try {
                                created.cancel()
                            } catch (_: Throwable) {
                            }
                        }

                        created.start(
                            object : MapSnapshotter.SnapshotReadyCallback {
                                override fun onSnapshotReady(snapshot: org.maplibre.android.snapshotter.MapSnapshot) {
                                    if (!cont.isActive) return
                                    try {
                                        val bmp = snapshot.bitmap
                                        val safeBmp = bmp.copy(Bitmap.Config.ARGB_8888, false)
                                        val w = safeBmp.width.coerceAtLeast(1).toFloat()
                                        val h = safeBmp.height.coerceAtLeast(1).toFloat()
                                        val projected = routePoints.map { pt ->
                                            val pf = snapshot.pixelForLatLng(LatLng(pt.latitude, pt.longitude))
                                            (pf.x / w) to (pf.y / h)
                                        }
                                        cont.resume(
                                            CapturedMapSnapshot(
                                                bitmap = safeBmp,
                                                normalizedRoutePoints = projected
                                            )
                                        )
                                    } catch (t: Throwable) {
                                        AthletimerLog.w(TAG, "Failed extracting snapshot bitmap", t)
                                        cont.resume(null)
                                    }
                                }
                            },
                            object : MapSnapshotter.ErrorHandler {
                                override fun onError(error: String) {
                                    AthletimerLog.w(TAG, "MapSnapshotter error for $styleUrl: $error")
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    } catch (t: Throwable) {
                        AthletimerLog.w(TAG, "MapSnapshotter unavailable", t)
                        try {
                            snapshotter?.cancel()
                        } catch (_: Throwable) {
                        }
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
    }

    /**
     * Draws [snapshot] centered over [routeRect] while covering all of [clipRect],
     * returning exact screen coordinates corresponding to the route points.
     */
    fun drawSnapshotAndProjectRoute(
        canvas: Canvas,
        snapshot: CapturedMapSnapshot,
        clipRect: RectF,
        routeRect: RectF,
        paint: Paint? = null
    ): List<Pair<Float, Float>>? {
        if (snapshot.bitmap.isRecycled) return null
        val srcW = snapshot.bitmap.width.toFloat().coerceAtLeast(1f)
        val srcH = snapshot.bitmap.height.toFloat().coerceAtLeast(1f)
        val dcx = routeRect.centerX()
        val dcy = routeRect.centerY()
        val halfW = max(dcx - clipRect.left, clipRect.right - dcx).coerceAtLeast(1f)
        val halfH = max(dcy - clipRect.top, clipRect.bottom - dcy).coerceAtLeast(1f)
        val scale = max((halfW * 2f) / srcW, (halfH * 2f) / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val drawLeft = dcx - drawW * 0.5f
        val drawTop = dcy - drawH * 0.5f
        val dstRect = RectF(drawLeft, drawTop, drawLeft + drawW, drawTop + drawH)
        canvas.drawBitmap(snapshot.bitmap, null, dstRect, paint)
        return snapshot.normalizedRoutePoints.map { (nx, ny) ->
            (drawLeft + nx * drawW) to (drawTop + ny * drawH)
        }
    }

    /**
     * Pure local Web Mercator route projection onto [routeRect] when MapSnapshotter is unavailable.
     */
    fun projectRouteMercator(
        points: List<RoutePoint>,
        routeRect: RectF,
        fillRatio: Float = 0.72f
    ): List<Pair<Float, Float>> {
        if (points.isEmpty()) return emptyList()
        val mercatorPts = points.map { pt ->
            val latRad = Math.toRadians(pt.latitude.coerceIn(-85.05112878, 85.05112878))
            val x = (pt.longitude + 180.0) / 360.0
            val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0
            x to y
        }
        val minX = mercatorPts.minOf { it.first }
        val maxX = mercatorPts.maxOf { it.first }
        val minY = mercatorPts.minOf { it.second }
        val maxY = mercatorPts.maxOf { it.second }
        val spanX = abs(maxX - minX).coerceAtLeast(1e-7)
        val spanY = abs(maxY - minY).coerceAtLeast(1e-7)
        val usableW = routeRect.width() * fillRatio
        val usableH = routeRect.height() * fillRatio
        val scale = min(usableW / spanX, usableH / spanY).toFloat()
        val centerX = (minX + maxX) * 0.5
        val centerY = (minY + maxY) * 0.5
        val dstCx = routeRect.centerX()
        val dstCy = routeRect.centerY()
        return mercatorPts.map { (mx, my) ->
            (dstCx + ((mx - centerX) * scale).toFloat()) to (dstCy + ((my - centerY) * scale).toFloat())
        }
    }

    /**
     * Draws required OpenFreeMap / OpenStreetMap contributor attribution inside map share images.
     */
    fun drawAttributionBadge(
        canvas: Canvas,
        bounds: RectF,
        bodyFont: Typeface,
        s: Float,
        topMarginPx: Float = 20f * s,
        rightMarginPx: Float = 20f * s,
        maxWidthPx: Float = bounds.width() * 0.72f
    ) {
        val text = MapStyleProvider.ATTRIBUTION_TEXT
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 15f * s
            color = ShareImagePalette.AttributionText
        }
        val horizontalPad = 12f * s
        val maxTextW = (maxWidthPx - horizontalPad * 2f).coerceAtLeast(60f * s)
        while (textPaint.textSize > 9.5f * s && textPaint.measureText(text) > maxTextW) {
            textPaint.textSize = (textPaint.textSize - 0.8f * s).coerceAtLeast(9.5f * s)
        }
        val textW = textPaint.measureText(text)
        val pillW = textW + horizontalPad * 2f
        val pillH = textPaint.textSize * 1.9f
        val pillRight = bounds.right - rightMarginPx
        val pillTop = bounds.top + topMarginPx
        val pillRect = RectF(pillRight - pillW, pillTop, pillRight, pillTop + pillH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ShareImagePalette.AttributionPillBg
        }
        canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, bgPaint)

        val fm = textPaint.fontMetrics
        val baseline = pillRect.centerY() - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(text, pillRect.left + horizontalPad, baseline, textPaint)
    }
}
