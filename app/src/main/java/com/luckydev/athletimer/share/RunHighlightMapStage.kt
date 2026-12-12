package com.luckydev.athletimer.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.adjustAlpha
import kotlin.math.abs

internal object RunHighlightMapStage {

    fun drawMapHighlightStage(
        context: Context,
        canvas: Canvas,
        rect: RectF,
        data: HighlightShareData,
        palette: HighlightRenderPalette,
        config: HighlightShareConfig,
        mapSnapshots: RouteMapSnapshots,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val cornerR = 36f * s
        val clipPath = Path().apply {
            addRoundRect(rect, cornerR, cornerR, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)

        if (!palette.isTransparentSticker) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.mapFallbackBg
            }
            canvas.drawRect(rect, bgPaint)
        }

        if (data.hasGpsRoute) {
            drawGpsRouteOnStage(
                context = context,
                canvas = canvas,
                rect = rect,
                points = data.routePoints,
                palette = palette,
                showProfile = config.showRouteProfile,
                mapSnapshots = mapSnapshots,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        } else {
            RunHighlightTrackAndDeckLayout.drawSprintTrackVisual(
                context = context,
                canvas = canvas,
                rect = rect,
                data = data,
                palette = palette,
                displayFont = displayFont,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        }

        if (!palette.isTransparentSticker) {
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, rect.top, 0f, rect.bottom,
                    intArrayOf(
                        adjustAlpha(palette.mapVignetteColor, 0.35f),
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                        adjustAlpha(palette.mapVignetteColor, 0.55f)
                    ),
                    floatArrayOf(0f, 0.16f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, vignettePaint)
        }

        canvas.restore()

        if (!palette.isTransparentSticker) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.surfaceBorder
                style = Paint.Style.STROKE
                strokeWidth = 2.5f * s
            }
            canvas.drawRoundRect(rect, cornerR, cornerR, borderPaint)
        }
    }

    private fun drawGpsRouteOnStage(
        context: Context,
        canvas: Canvas,
        rect: RectF,
        points: List<RoutePoint>,
        palette: HighlightRenderPalette,
        showProfile: Boolean,
        mapSnapshots: RouteMapSnapshots,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLon = points.minOf { it.longitude }
        val maxLon = points.maxOf { it.longitude }
        val centerLat = (minLat + maxLat) * 0.5
        val centerLon = (minLon + maxLon) * 0.5

        val profileReserveH = if (showProfile && points.size >= 4) 84f * s else 0f
        val routeStageRect = RectF(
            rect.left,
            rect.top,
            rect.right,
            (rect.bottom - profileReserveH).coerceAtLeast(rect.top + 80f * s)
        )

        var projectedPts: List<Pair<Float, Float>>? = null
        if (!palette.isTransparentSticker) {
            val preferredSnapshot = if (palette.isLightMap) {
                mapSnapshots.lightSnapshot ?: mapSnapshots.darkSnapshot
            } else {
                mapSnapshots.darkSnapshot ?: mapSnapshots.lightSnapshot
            }
            if (preferredSnapshot != null) {
                val mapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    val sat = ColorMatrix().apply { setSaturation(palette.tileSaturation) }
                    val c = palette.tileContrast
                    val b = palette.tileBrightness
                    val contrast = ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, b,
                            0f, c, 0f, 0f, b,
                            0f, 0f, c, 0f, b,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    sat.postConcat(contrast)
                    colorFilter = ColorMatrixColorFilter(sat)
                }
                projectedPts = MapSnapshotHelper.drawSnapshotAndProjectRoute(
                    canvas = canvas,
                    snapshot = preferredSnapshot,
                    clipRect = rect,
                    routeRect = routeStageRect,
                    paint = mapPaint
                )
            }
            if (projectedPts == null) {
                drawTacticalTopoBackdrop(canvas, rect, palette, s)
            } else {
                val scrim = Paint().apply {
                    color = adjustAlpha(palette.mapFallbackBg, 0.22f)
                }
                canvas.drawRect(rect, scrim)
            }
        }

        val screenPts = projectedPts ?: MapSnapshotHelper.projectRouteMercator(
            points = points,
            routeRect = routeStageRect,
            fillRatio = 0.72f
        )
        if (screenPts.size < 2) return

        val routePath = Path()
        screenPts.forEachIndexed { idx, (x, y) ->
            if (idx == 0) routePath.moveTo(x, y) else routePath.lineTo(x, y)
        }

        val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 24f * s
            color = palette.routeGlow
        }
        canvas.drawPath(routePath, outerGlowPaint)

        val casingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 13f * s
            color = ShareImagePalette.RouteCasingDark
        }
        canvas.drawPath(routePath, casingPaint)

        val firstPt = screenPts.first()
        val lastPt = screenPts.last()
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 8.5f * s
            shader = LinearGradient(
                firstPt.first, firstPt.second,
                if (abs(lastPt.first - firstPt.first) < 4f && abs(lastPt.second - firstPt.second) < 4f) {
                    firstPt.first + rect.width() * 0.4f
                } else {
                    lastPt.first
                },
                lastPt.second,
                intArrayOf(palette.routeStartColor, palette.routeMidColor, palette.routeEndColor),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(routePath, corePaint)

        drawPinMarker(
            canvas,
            firstPt.first,
            firstPt.second,
            palette.routeStartColor,
            context.getString(R.string.share_img_pin_start),
            bodyBoldFont,
            s
        )
        drawPinMarker(
            canvas,
            lastPt.first,
            lastPt.second,
            palette.routeEndColor,
            context.getString(R.string.share_img_pin_finish),
            bodyBoldFont,
            s
        )

        val coordLabel = context.getString(
            R.string.share_img_coords_precise_format,
            centerLat,
            centerLon
        )
        val coordTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 20f * s
            color = Color.WHITE
        }
        val coordW = coordTextPaint.measureText(coordLabel) + 28f * s
        val coordRect = RectF(rect.left + 20f * s, rect.top + 20f * s, rect.left + 20f * s + coordW, rect.top + 56f * s)
        val coordBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ShareImagePalette.CoordPillBg
        }
        canvas.drawRoundRect(coordRect, 14f * s, 14f * s, coordBg)
        canvas.drawText(coordLabel, coordRect.left + 14f * s, coordRect.centerY() + 7f * s, coordTextPaint)

        if (!palette.isTransparentSticker) {
            val availAttrWidth = (rect.right - coordRect.right - 36f * s).coerceAtLeast(180f * s)
            MapSnapshotHelper.drawAttributionBadge(
                canvas = canvas,
                bounds = rect,
                bodyFont = bodyBoldFont,
                s = s,
                topMarginPx = 20f * s,
                rightMarginPx = 20f * s,
                maxWidthPx = availAttrWidth
            )
        }

        if (showProfile && points.size >= 4) {
            drawElevationStrip(
                context = context,
                canvas = canvas,
                rect = RectF(rect.left + 20f * s, rect.bottom - 76f * s, rect.right - 20f * s, rect.bottom - 18f * s),
                points = points,
                palette = palette,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        }
    }

    fun drawTacticalTopoBackdrop(
        canvas: Canvas,
        rect: RectF,
        palette: HighlightRenderPalette,
        s: Float
    ) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.mapGridLine
            strokeWidth = 1.6f * s
            style = Paint.Style.STROKE
        }
        val step = 72f * s
        var x = rect.left
        while (x <= rect.right) {
            canvas.drawLine(x, rect.top, x, rect.bottom, gridPaint)
            x += step
        }
        var y = rect.top
        while (y <= rect.bottom) {
            canvas.drawLine(rect.left, y, rect.right, y, gridPaint)
            y += step
        }

        val contourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(palette.accent, 0.14f)
            strokeWidth = 2f * s
            style = Paint.Style.STROKE
        }
        val cx = rect.centerX() + rect.width() * 0.18f
        val cy = rect.centerY() - rect.height() * 0.08f
        for (i in 1..6) {
            val rx = rect.width() * (0.14f + i * 0.11f)
            val ry = rect.height() * (0.10f + i * 0.09f)
            canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), contourPaint)
        }
    }

    private fun drawPinMarker(
        canvas: Canvas,
        x: Float,
        y: Float,
        color: Int,
        letter: String,
        font: Typeface,
        s: Float
    ) {
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = adjustAlpha(color, 0.35f)
        }
        canvas.drawCircle(x, y, 22f * s, halo)

        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
        }
        canvas.drawCircle(x, y, 15f * s, ring)

        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
        }
        canvas.drawCircle(x, y, 11.5f * s, core)

        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            textSize = 15f * s
            textAlign = Paint.Align.CENTER
            this.color = ShareImagePalette.PinLetterDark
        }
        canvas.drawText(letter, x, y + 5.2f * s, txt)
    }

    private fun drawElevationStrip(
        context: Context,
        canvas: Canvas,
        rect: RectF,
        points: List<RoutePoint>,
        palette: HighlightRenderPalette,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (palette.isTransparentSticker) ShareImagePalette.ElevStripStickerBg else adjustAlpha(palette.surface, 0.85f)
        }
        canvas.drawRoundRect(rect, 18f * s, 18f * s, bg)

        val minAlt = points.minOf { it.altitudeMeters }
        val maxAlt = points.maxOf { it.altitudeMeters }
        val altSpan = (maxAlt - minAlt).coerceAtLeast(1.0)

        val sparkLeft = rect.left + 18f * s
        val sparkRight = rect.right - 150f * s
        val sparkTop = rect.top + 12f * s
        val sparkBottom = rect.bottom - 10f * s

        val sparkPath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, pt ->
            val fx = idx.toFloat() / (points.size - 1).coerceAtLeast(1)
            val normY = ((pt.altitudeMeters - minAlt) / altSpan).toFloat().coerceIn(0f, 1f)
            val px = sparkLeft + fx * (sparkRight - sparkLeft)
            val py = sparkBottom - normY * (sparkBottom - sparkTop)
            if (idx == 0) {
                sparkPath.moveTo(px, py)
                fillPath.moveTo(px, sparkBottom)
                fillPath.lineTo(px, py)
            } else {
                sparkPath.lineTo(px, py)
                fillPath.lineTo(px, py)
            }
        }
        fillPath.lineTo(sparkRight, sparkBottom)
        fillPath.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, sparkTop, 0f, sparkBottom,
                adjustAlpha(palette.accent, 0.42f), Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(fillPath, fillPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            strokeWidth = 3f * s
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(sparkPath, linePaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 20f * s
            textAlign = Paint.Align.RIGHT
            color = palette.primaryText
        }
        canvas.drawText(
            context.getString(R.string.share_img_route_trace),
            rect.right - 18f * s,
            rect.centerY() + 7f * s,
            labelPaint
        )
    }
}
