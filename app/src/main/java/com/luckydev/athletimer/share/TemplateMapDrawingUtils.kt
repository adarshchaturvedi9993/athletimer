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
                color = if (isDarkMap) Color.parseColor("#131A24") else Color.parseColor("#EFECE6")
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
            drawOlympicTrackPath(canvas, routeRect, TemplateBrandColors.BRAND_CRIMSON, 12f * s)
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
        val parkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DDEBD2") }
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
            color = Color.parseColor("#F9F7F3")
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
                Color.parseColor("#131A24"), Color.parseColor("#1A2332"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, base)

        val blockColors = listOf("#1B2D2A", "#192230", "#161E2B", "#1E2838")
        val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0..8) {
            blockPaint.color = Color.parseColor(blockColors[i % blockColors.size])
            val l = rect.left + ((i * 197) % 80) / 100f * rect.width()
            val t = rect.top + ((i * 251) % 85) / 100f * rect.height()
            canvas.drawRoundRect(
                RectF(l, t, l + rect.width() * 0.28f, t + rect.height() * 0.18f),
                12f * s, 12f * s, blockPaint
            )
        }

        val minorRoad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#253142")
            style = Paint.Style.STROKE
            strokeWidth = 9f * s
            strokeCap = Paint.Cap.ROUND
        }
        val majorRoad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#35455C")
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
        val casing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (if (isDarkMap) 17f else 13f) * s
            color = if (isDarkMap) Color.parseColor("#D814070B") else Color.parseColor("#F5FFFFFF")
        }
        canvas.drawPath(path, casing)

        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (if (isDarkMap) 10f else 8f) * s
            color = TemplateBrandColors.BRAND_CRIMSON
        }
        canvas.drawPath(path, core)

        if (showPins) {
            val first = screenPts.first()
            val last = screenPts.last()
            canvas.drawCircle(first.first, first.second, 14f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawCircle(first.first, first.second, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TemplateBrandColors.BRAND_GREEN })
            val pinRadius = 15f * s
            val innerR = 11.5f * s
            canvas.drawCircle(last.first, last.second, pinRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.save()
            val pinClip = Path().apply { addCircle(last.first, last.second, innerR, Path.Direction.CW) }
            canvas.clipPath(pinClip)
            val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TemplateBrandColors.BRAND_BURGUNDY_DARK }
            val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TemplateBrandColors.BRAND_CHAMPAGNE }
            canvas.drawRect(last.first - innerR, last.second - innerR, last.first, last.second, darkPaint)
            canvas.drawRect(last.first, last.second - innerR, last.first + innerR, last.second, lightPaint)
            canvas.drawRect(last.first - innerR, last.second, last.first, last.second + innerR, lightPaint)
            canvas.drawRect(last.first, last.second, last.first + innerR, last.second + innerR, darkPaint)
            canvas.restore()
        }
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
        val scale = min(rect.width() * 0.86f / dLon, rect.height() * 0.86f / dLat).toFloat()
        val drawW = (dLon * scale).toFloat()
        val drawH = (dLat * scale).toFloat()
        val offsetX = rect.left + (rect.width() - drawW) * 0.5f
        val offsetY = rect.top + (rect.height() - drawH) * 0.5f

        val path = Path()
        points.forEachIndexed { idx, pt ->
            val px = offsetX + ((pt.longitude - minLon) * lonScale * scale).toFloat()
            val py = offsetY + ((maxLat - pt.latitude) * scale).toFloat()
            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = strokeWidthPx
            this.color = color
            if (shadow) setShadowLayer(strokeWidthPx * 0.7f, 0f, 3f, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawPath(path, paint)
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
