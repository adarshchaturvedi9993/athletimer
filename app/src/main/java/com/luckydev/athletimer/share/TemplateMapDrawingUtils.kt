package com.luckydev.athletimer.share

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min

internal object TemplateMapDrawingUtils {

    fun drawMapBackgroundAndRoute(
        canvas: Canvas,
        clipRect: RectF,
        routeRect: RectF,
        data: HighlightShareData,
        mapSnapshots: RouteMapSnapshots,
        isDarkMap: Boolean,
        showPins: Boolean,
        attributionFont: Typeface,
        s: Float
    ) {
        canvas.save()
        canvas.clipRect(clipRect)

        canvas.drawRect(
            clipRect,
            Paint().apply {
                color = if (isDarkMap) ShareImagePalette.MapDarkBg else ShareImagePalette.MapLightBg
            }
        )

        if (data.hasGpsRoute) {
            val preferredSnapshot = if (isDarkMap) {
                mapSnapshots.darkSnapshot ?: mapSnapshots.lightSnapshot
            } else {
                mapSnapshots.lightSnapshot ?: mapSnapshots.darkSnapshot
            }
            val projectedPts = preferredSnapshot?.let { snapshot ->
                MapSnapshotHelper.drawSnapshotAndProjectRoute(
                    canvas = canvas,
                    snapshot = snapshot,
                    clipRect = clipRect,
                    routeRect = routeRect
                )
            }
            if (projectedPts == null) {
                if (isDarkMap) {
                    drawDarkVectorMapBackdrop(canvas, clipRect, s)
                } else {
                    drawCleanLightCartographicMap(canvas, clipRect, s)
                }
            }

            val screenPts = projectedPts ?: MapSnapshotHelper.projectRouteMercator(
                points = data.routePoints,
                routeRect = routeRect,
                fillRatio = 0.70f
            )
            drawCrispMapRoutePath(canvas, screenPts, isDarkMap, showPins, s)
        } else {
            if (isDarkMap) {
                drawDarkVectorMapBackdrop(canvas, clipRect, s)
            } else {
                drawCleanLightCartographicMap(canvas, clipRect, s)
            }
            drawOlympicTrackPath(canvas, routeRect, ShareImagePalette.BrandCrimson, 12f * s)
        }

        // OpenMapTiles / OpenStreetMap attribution on every map-backed image
        MapSnapshotHelper.drawAttributionBadge(
            canvas = canvas,
            bounds = clipRect,
            bodyFont = attributionFont,
            s = s,
            topMarginPx = 22f * s,
            rightMarginPx = 24f * s
        )

        canvas.restore()
    }

    fun drawCleanLightCartographicMap(canvas: Canvas, rect: RectF, s: Float) {
        val parkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ShareImagePalette.MapLightPark }
        val p1 = Path().apply {
            moveTo(rect.left + rect.width() * 0.04f, rect.top + rect.height() * 0.14f)
            lineTo(rect.left + rect.width() * 0.36f, rect.top + rect.height() * 0.08f)
            lineTo(rect.left + rect.width() * 0.42f, rect.top + rect.height() * 0.32f)
            lineTo(rect.left + rect.width() * 0.12f, rect.top + rect.height() * 0.38f)
            close()
        }
        canvas.drawPath(p1, parkPaint)

        val p2 = Path().apply {
            moveTo(rect.left + rect.width() * 0.56f, rect.top + rect.height() * 0.42f)
            lineTo(rect.left + rect.width() * 0.94f, rect.top + rect.height() * 0.36f)
            lineTo(rect.left + rect.width() * 0.96f, rect.top + rect.height() * 0.68f)
            lineTo(rect.left + rect.width() * 0.52f, rect.top + rect.height() * 0.62f)
            close()
        }
        canvas.drawPath(p2, parkPaint)

        val p3 = Path().apply {
            moveTo(rect.left, rect.top + rect.height() * 0.56f)
            lineTo(rect.left + rect.width() * 0.34f, rect.top + rect.height() * 0.64f)
            lineTo(rect.left + rect.width() * 0.28f, rect.bottom)
            lineTo(rect.left, rect.bottom)
            close()
        }
        canvas.drawPath(p3, parkPaint)

        val majorRoad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 22f * s
            strokeCap = Paint.Cap.ROUND
        }
        val minorRoad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ShareImagePalette.MapLightMinorRoad
            style = Paint.Style.STROKE
            strokeWidth = 10f * s
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(rect.left + rect.width() * 0.42f, rect.top, rect.left + rect.width() * 0.54f, rect.bottom, majorRoad)
        canvas.drawLine(rect.left, rect.top + rect.height() * 0.44f, rect.right, rect.top + rect.height() * 0.32f, majorRoad)
        for (i in 1..4) {
            val fy = rect.top + rect.height() * (0.15f + i * 0.16f)
            canvas.drawLine(rect.left, fy, rect.right, fy + (if (i % 2 == 0) 40f else -36f) * s, minorRoad)
        }
        for (j in 1..3) {
            val fx = rect.left + rect.width() * (0.20f + j * 0.22f)
            canvas.drawLine(fx, rect.top, fx - 32f * s, rect.bottom, minorRoad)
        }
    }

    fun drawDarkVectorMapBackdrop(canvas: Canvas, rect: RectF, s: Float) {
        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                ShareImagePalette.MapDarkBg, ShareImagePalette.MapDarkBgEnd,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, base)

        val blockColors = ShareImagePalette.MapDarkBlockColors
        val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0..8) {
            blockPaint.color = blockColors[i % blockColors.size]
            val l = rect.left + ((i * 197) % 80) / 100f * rect.width()
            val t = rect.top + ((i * 251) % 85) / 100f * rect.height()
            canvas.drawRoundRect(
                RectF(l, t, l + rect.width() * 0.28f, t + rect.height() * 0.18f),
                12f * s, 12f * s, blockPaint
            )
        }

        val minorRoad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ShareImagePalette.MapDarkMinorRoad
            style = Paint.Style.STROKE
            strokeWidth = 9f * s
            strokeCap = Paint.Cap.ROUND
        }
        val majorRoad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ShareImagePalette.MapDarkMajorRoad
            style = Paint.Style.STROKE
            strokeWidth = 18f * s
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 1..4) {
            val fy = rect.top + rect.height() * (0.14f + i * 0.17f)
            canvas.drawLine(rect.left, fy, rect.right, fy + (if (i % 2 == 0) 34f else -28f) * s, minorRoad)
        }
        canvas.drawLine(rect.left, rect.top + rect.height() * 0.36f, rect.right, rect.top + rect.height() * 0.56f, majorRoad)
        canvas.drawLine(rect.left + rect.width() * 0.44f, rect.top, rect.left + rect.width() * 0.52f, rect.bottom, majorRoad)
    }

    fun drawCrispMapRoutePath(
        canvas: Canvas,
        screenPts: List<Pair<Float, Float>>,
        isDarkMap: Boolean,
        showPins: Boolean,
        s: Float
    ) {
        if (screenPts.size < 2) return
        val path = Path()
        screenPts.forEachIndexed { idx, (x, y) ->
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val first = screenPts.first()
        val last = screenPts.last()
        val minX = screenPts.minOf { it.first }
        val maxX = screenPts.maxOf { it.first }
        val minY = screenPts.minOf { it.second }
        val maxY = screenPts.maxOf { it.second }
        val gradEndX = if (kotlin.math.abs(last.first - first.first) < 8f && kotlin.math.abs(last.second - first.second) < 8f) {
            maxX.coerceAtLeast(first.first + 32f)
        } else {
            last.first
        }
        val gradEndY = if (kotlin.math.abs(last.first - first.first) < 8f && kotlin.math.abs(last.second - first.second) < 8f) {
            maxY.coerceAtLeast(first.second + 32f)
        } else {
            last.second
        }

        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (if (isDarkMap) 24f else 20f) * s
            color = if (isDarkMap) ShareImagePalette.SatCrimsonRouteGlow else ShareImagePalette.EditorialRouteGlow
        }
        canvas.drawPath(path, glow)

        val casing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (if (isDarkMap) 16f else 13f) * s
            color = if (isDarkMap) ShareImagePalette.MapRouteCasingDark else ShareImagePalette.MapRouteCasingLight
        }
        canvas.drawPath(path, casing)

        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (if (isDarkMap) 9.5f else 8f) * s
            shader = LinearGradient(
                first.first,
                first.second,
                gradEndX,
                gradEndY,
                intArrayOf(
                    ShareImagePalette.BrandGreen,
                    ShareImagePalette.PbBadgeGradEnd,
                    ShareImagePalette.BrandCrimson
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(path, core)

        drawDirectionChevron(canvas, screenPts, (if (isDarkMap) 11f else 9.5f) * s)

        if (showPins) {
            canvas.drawCircle(first.first, first.second, 14.5f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawCircle(first.first, first.second, 10.5f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ShareImagePalette.BrandGreen })
            canvas.drawCircle(first.first, first.second, 4f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

            val pinRadius = 15.5f * s
            val innerR = 11.5f * s
            canvas.drawCircle(last.first, last.second, pinRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.save()
            val pinClip = Path().apply { addCircle(last.first, last.second, innerR, Path.Direction.CW) }
            canvas.clipPath(pinClip)
            val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ShareImagePalette.BrandBurgundyDark }
            val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ShareImagePalette.BrandChampagne }
            canvas.drawRect(last.first - innerR, last.second - innerR, last.first, last.second, darkPaint)
            canvas.drawRect(last.first, last.second - innerR, last.first + innerR, last.second, lightPaint)
            canvas.drawRect(last.first - innerR, last.second, last.first, last.second + innerR, lightPaint)
            canvas.drawRect(last.first, last.second, last.first + innerR, last.second + innerR, darkPaint)
            canvas.restore()
            canvas.drawCircle(
                last.first,
                last.second,
                innerR,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f * s
                    color = ShareImagePalette.BrandCrimson
                }
            )
        }
    }

    private fun drawDirectionChevron(
        canvas: Canvas,
        screenPts: List<Pair<Float, Float>>,
        chevronSize: Float
    ) {
        if (screenPts.size < 2) return
        val midIdx = (screenPts.size / 2).coerceIn(1, screenPts.lastIndex)
        val p1 = screenPts[midIdx - 1]
        val p2 = screenPts[midIdx]
        val dx = p2.first - p1.first
        val dy = p2.second - p1.second
        val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (len < 4f) return
        val ux = dx / len
        val uy = dy / len
        val cx = (p1.first + p2.first) * 0.5f
        val cy = (p1.second + p2.second) * 0.5f
        val tipX = cx + ux * chevronSize
        val tipY = cy + uy * chevronSize
        val backX = cx - ux * (chevronSize * 0.65f)
        val backY = cy - uy * (chevronSize * 0.65f)
        val perpX = -uy * (chevronSize * 0.72f)
        val perpY = ux * (chevronSize * 0.72f)
        val arrowPath = Path().apply {
            moveTo(tipX, tipY)
            lineTo(backX + perpX, backY + perpY)
            lineTo(cx - ux * (chevronSize * 0.25f), cy - uy * (chevronSize * 0.25f))
            lineTo(backX - perpX, backY - perpY)
            close()
        }
        canvas.drawPath(
            arrowPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
        )
    }

    fun drawRouteVectorOnly(
        canvas: Canvas,
        rect: RectF,
        data: HighlightShareData,
        color: Int,
        strokeWidthPx: Float,
        shadow: Boolean
    ) {
        if (!data.hasGpsRoute) {
            drawOlympicTrackPath(canvas, rect, color, strokeWidthPx)
            return
        }
        val points = data.routePoints
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLon = points.minOf { it.longitude }
        val maxLon = points.maxOf { it.longitude }
        val latMidRad = ((minLat + maxLat) * 0.5) * PI / 180.0
        val lonScale = cos(latMidRad).coerceIn(0.2, 1.0)

        val dLat = (maxLat - minLat).coerceAtLeast(1e-5)
        val dLon = ((maxLon - minLon) * lonScale).coerceAtLeast(1e-5)
        val scale = min(rect.width() * 0.84f / dLon, rect.height() * 0.84f / dLat).toFloat()
        val drawW = (dLon * scale).toFloat()
        val drawH = (dLat * scale).toFloat()
        val offsetX = rect.left + (rect.width() - drawW) * 0.5f
        val offsetY = rect.top + (rect.height() - drawH) * 0.5f

        val screenPts = points.map { pt ->
            val px = offsetX + ((pt.longitude - minLon) * lonScale * scale).toFloat()
            val py = offsetY + ((maxLat - pt.latitude) * scale).toFloat()
            px to py
        }
        val path = Path()
        screenPts.forEachIndexed { idx, (px, py) ->
            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        if (shadow) {
            val casingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = strokeWidthPx * 1.48f
                this.color = ShareImagePalette.MapRouteCasingDark
                setShadowLayer(strokeWidthPx * 0.7f, 0f, 3f, ShareImagePalette.ShadowDark)
            }
            canvas.drawPath(path, casingPaint)
        }

        val first = screenPts.first()
        val last = screenPts.last()
        val gradEndX = if (kotlin.math.abs(last.first - first.first) < 6f && kotlin.math.abs(last.second - first.second) < 6f) {
            rect.centerX() + drawW * 0.4f
        } else {
            last.first
        }
        val gradEndY = if (kotlin.math.abs(last.first - first.first) < 6f && kotlin.math.abs(last.second - first.second) < 6f) {
            rect.centerY() + drawH * 0.4f
        } else {
            last.second
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = strokeWidthPx
            shader = LinearGradient(
                first.first,
                first.second,
                gradEndX,
                gradEndY,
                intArrayOf(
                    ShareImagePalette.BrandGreen,
                    ShareImagePalette.PbBadgeGradEnd,
                    color
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(path, paint)

        val pinR = (strokeWidthPx * 1.05f).coerceAtLeast(7f)
        canvas.drawCircle(first.first, first.second, pinR * 1.25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.WHITE })
        canvas.drawCircle(first.first, first.second, pinR * 0.85f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = ShareImagePalette.BrandGreen })

        canvas.drawCircle(last.first, last.second, pinR * 1.25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.WHITE })
        canvas.drawCircle(last.first, last.second, pinR * 0.85f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    fun drawOlympicTrackPath(
        canvas: Canvas,
        rect: RectF,
        color: Int,
        strokeWidthPx: Float
    ) {
        val w = rect.width() * 0.62f
        val h = rect.height() * 0.72f
        val trackRect = RectF(
            rect.centerX() - w * 0.5f,
            rect.centerY() - h * 0.5f,
            rect.centerX() + w * 0.5f,
            rect.centerY() + h * 0.5f
        )
        val rad = min(trackRect.width(), trackRect.height()) * 0.48f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            this.color = color
        }
        canvas.drawRoundRect(trackRect, rad, rad, p)
    }
}
