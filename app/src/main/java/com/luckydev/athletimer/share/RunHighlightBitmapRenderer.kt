package com.luckydev.athletimer.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.map.SatelliteTileMath
import com.luckydev.athletimer.map.TileLookupResult
import com.luckydev.athletimer.util.AthletimerLog
import com.luckydev.athletimer.util.TimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

object RunHighlightBitmapRenderer {

    private data class Palette(
        val bgTop: Int,
        val bgBottom: Int,
        val surface: Int,
        val surfaceBorder: Int,
        val primaryText: Int,
        val secondaryText: Int,
        val accent: Int,
        val accentSecondary: Int,
        val routeGlow: Int,
        val routeStartColor: Int,
        val routeMidColor: Int,
        val routeEndColor: Int,
        val mapFallbackBg: Int,
        val mapGridLine: Int,
        val tileSaturation: Float,
        val tileContrast: Float,
        val tileBrightness: Float,
        val mapVignetteColor: Int,
        val badgeTextOnAccent: Int,
        val isTransparentSticker: Boolean = false
    )

    private fun paletteFor(theme: HighlightCardTheme): Palette = when (theme) {
        HighlightCardTheme.SATELLITE_CRIMSON -> Palette(
            bgTop = Color.parseColor("#13070B"),
            bgBottom = Color.parseColor("#1F0A11"),
            surface = Color.parseColor("#D91D0B12"),
            surfaceBorder = Color.parseColor("#66FB7185"),
            primaryText = Color.parseColor("#FFF8F4"),
            secondaryText = Color.parseColor("#E6C6CE"),
            accent = Color.parseColor("#FB7185"),
            accentSecondary = Color.parseColor("#FDA4AF"),
            routeGlow = Color.parseColor("#88F43F5E"),
            routeStartColor = Color.parseColor("#34D399"),
            routeMidColor = Color.parseColor("#FB7185"),
            routeEndColor = Color.parseColor("#FBBF24"),
            mapFallbackBg = Color.parseColor("#120A0E"),
            mapGridLine = Color.parseColor("#2E4A2531"),
            tileSaturation = 0.65f,
            tileContrast = 1.20f,
            tileBrightness = -18f,
            mapVignetteColor = Color.parseColor("#CC13070B"),
            badgeTextOnAccent = Color.parseColor("#140408")
        )
        HighlightCardTheme.DRONE_MONO -> Palette(
            bgTop = Color.parseColor("#0B0B0E"),
            bgBottom = Color.parseColor("#15151A"),
            surface = Color.parseColor("#DC15151A"),
            surfaceBorder = Color.parseColor("#4DFFFFFF"),
            primaryText = Color.parseColor("#FAFAFA"),
            secondaryText = Color.parseColor("#B8B8C2"),
            accent = Color.parseColor("#FFFFFF"),
            accentSecondary = Color.parseColor("#F43F5E"),
            routeGlow = Color.parseColor("#80FFFFFF"),
            routeStartColor = Color.parseColor("#34D399"),
            routeMidColor = Color.parseColor("#FFFFFF"),
            routeEndColor = Color.parseColor("#FB7185"),
            mapFallbackBg = Color.parseColor("#101014"),
            mapGridLine = Color.parseColor("#2AFFFFFF"),
            tileSaturation = 0f,
            tileContrast = 1.32f,
            tileBrightness = -8f,
            mapVignetteColor = Color.parseColor("#C80B0B0E"),
            badgeTextOnAccent = Color.parseColor("#09090B")
        )
        HighlightCardTheme.EDITORIAL_CREAM -> Palette(
            bgTop = Color.parseColor("#FBF8F3"),
            bgBottom = Color.parseColor("#F1E9DD"),
            surface = Color.parseColor("#F5FFFFFF"),
            surfaceBorder = Color.parseColor("#447A162E"),
            primaryText = Color.parseColor("#2D0A14"),
            secondaryText = Color.parseColor("#6E4B55"),
            accent = Color.parseColor("#881337"),
            accentSecondary = Color.parseColor("#BE123C"),
            routeGlow = Color.parseColor("#66BE123C"),
            routeStartColor = Color.parseColor("#059669"),
            routeMidColor = Color.parseColor("#881337"),
            routeEndColor = Color.parseColor("#E11D48"),
            mapFallbackBg = Color.parseColor("#EDE4D6"),
            mapGridLine = Color.parseColor("#247A162E"),
            tileSaturation = 0.25f,
            tileContrast = 1.12f,
            tileBrightness = 14f,
            mapVignetteColor = Color.parseColor("#482D0A14"),
            badgeTextOnAccent = Color.parseColor("#FFF8F4")
        )
        HighlightCardTheme.TRANSPARENT_STICKER -> Palette(
            bgTop = Color.TRANSPARENT,
            bgBottom = Color.TRANSPARENT,
            surface = Color.parseColor("#9E12060B"),
            surfaceBorder = Color.parseColor("#66FFFFFF"),
            primaryText = Color.parseColor("#FFFFFF"),
            secondaryText = Color.parseColor("#FFE4E8"),
            accent = Color.parseColor("#FB7185"),
            accentSecondary = Color.parseColor("#FBBF24"),
            routeGlow = Color.parseColor("#B3FB7185"),
            routeStartColor = Color.parseColor("#34D399"),
            routeMidColor = Color.parseColor("#FFFFFF"),
            routeEndColor = Color.parseColor("#FB7185"),
            mapFallbackBg = Color.TRANSPARENT,
            mapGridLine = Color.TRANSPARENT,
            tileSaturation = 0f,
            tileContrast = 1f,
            tileBrightness = 0f,
            mapVignetteColor = Color.TRANSPARENT,
            badgeTextOnAccent = Color.parseColor("#140408"),
            isTransparentSticker = true
        )
    }

    fun render(
        context: Context,
        data: HighlightShareData,
        config: HighlightShareConfig,
        tileLookup: (z: Int, x: Int, y: Int) -> TileLookupResult? = { _, _, _ -> null },
        scaleFactor: Float = 1f
    ): Bitmap {
        config.templateStyle?.let { templateStyle ->
            return TemplateGalleryRenderer.renderTemplate(
                context = context,
                data = data,
                config = config,
                style = templateStyle,
                tileLookup = tileLookup,
                scaleFactor = scaleFactor
            )
        }
        val ratio = config.aspectRatio
        val width = (ratio.widthPx * scaleFactor).toInt().coerceAtLeast(360)
        val height = (ratio.heightPx * scaleFactor).toInt().coerceAtLeast(360)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val displayFont = loadFontSafe(context, R.font.bebas_neue, Typeface.DEFAULT_BOLD)
        val bodyFont = loadFontSafe(context, R.font.inter, Typeface.DEFAULT)
        val bodyBoldFont = Typeface.create(bodyFont, Typeface.BOLD)
        val palette = paletteFor(config.theme)

        val s = width / 1080f
        val pad = 64f * s

        // 1. Background
        if (!palette.isTransparentSticker) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    palette.bgTop, palette.bgBottom,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Subtle luxury ambient glow
            val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.85f, height * 0.14f, width * 0.72f,
                    intArrayOf(adjustAlpha(palette.accent, 0.16f), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), auraPaint)
        } else {
            canvas.drawColor(Color.TRANSPARENT)
        }

        // 2. Top Header Strip (Mode Pill + Date + PB Trophy Badge)
        val headerY = when (ratio) {
            HighlightAspectRatio.STORY_9_16 -> 84f * s
            HighlightAspectRatio.FEED_4_5 -> 62f * s
            HighlightAspectRatio.SQUARE_1_1 -> 52f * s
        }
        drawTopHeader(
            canvas = canvas,
            data = data,
            palette = palette,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            left = pad,
            right = width - pad,
            top = headerY,
            s = s
        )

        // 3. Editable Headline
        val headlineTop = headerY + 76f * s
        val headlineText = config.headline.trim().ifEmpty { data.defaultHeadline() }.uppercase()
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = (if (ratio == HighlightAspectRatio.SQUARE_1_1) 64f else 74f) * s
            letterSpacing = 0.04f
            color = palette.primaryText
            if (palette.isTransparentSticker) {
                setShadowLayer(10f * s, 0f, 3f * s, Color.parseColor("#B0000000"))
            }
        }
        val clippedHeadline = ellipsizeText(headlineText, headlinePaint, width - pad * 2f)
        canvas.drawText(clippedHeadline, pad, headlineTop + 56f * s, headlinePaint)

        // 4. Layout vertical budget for Map Stage, Stats Deck, and Promo Footer
        val footerHeight = if (config.showPromoFooter) 96f * s else 24f * s
        val footerTop = height - pad * 0.65f - footerHeight
        val statsRowsHeight = if (config.showSecondaryMetrics) {
            when (ratio) {
                HighlightAspectRatio.STORY_9_16 -> 390f * s
                HighlightAspectRatio.FEED_4_5 -> 325f * s
                HighlightAspectRatio.SQUARE_1_1 -> 285f * s
            }
        } else {
            when (ratio) {
                HighlightAspectRatio.STORY_9_16 -> 225f * s
                HighlightAspectRatio.FEED_4_5 -> 200f * s
                HighlightAspectRatio.SQUARE_1_1 -> 185f * s
            }
        }
        val statsTop = footerTop - 24f * s - statsRowsHeight
        val mapTop = headlineTop + 86f * s
        val mapBottom = (statsTop - 26f * s).coerceAtLeast(mapTop + 260f * s)
        val mapRect = RectF(pad, mapTop, width - pad, mapBottom)

        // 5. Render Map Highlight Stage (or Track Sprint Oval Visual)
        drawMapHighlightStage(
            canvas = canvas,
            rect = mapRect,
            data = data,
            palette = palette,
            config = config,
            tileLookup = tileLookup,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )

        // 6. Render Hero Telemetry & Grid Cards
        val statsRect = RectF(pad, statsTop, width - pad, footerTop - 24f * s)
        drawTelemetryDeck(
            canvas = canvas,
            rect = statsRect,
            data = data,
            config = config,
            palette = palette,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )

        // 7. Render Athletimer Promotional Watermark Footer
        if (config.showPromoFooter) {
            val footerRect = RectF(pad, footerTop, width - pad, footerTop + footerHeight)
            drawPromoFooter(
                canvas = canvas,
                rect = footerRect,
                palette = palette,
                displayFont = displayFont,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        }

        return bitmap
    }

    private fun drawTopHeader(
        canvas: Canvas,
        data: HighlightShareData,
        palette: Palette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        left: Float,
        right: Float,
        top: Float,
        s: Float
    ) {
        val pillH = 50f * s
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(palette.accent, if (palette.isTransparentSticker) 0.94f else 0.18f)
            style = Paint.Style.FILL
        }
        val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(palette.accent, 0.72f)
            style = Paint.Style.STROKE
            strokeWidth = 2f * s
        }
        val modeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 23f * s
            letterSpacing = 0.08f
            color = if (palette.isTransparentSticker) palette.badgeTextOnAccent else palette.accent
        }
        val modeLabel = data.modeBadgeLabel
        val modeW = modeTextPaint.measureText(modeLabel) + 40f * s
        val pillRect = RectF(left, top, left + modeW, top + pillH)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStrokePaint)
        canvas.drawText(
            modeLabel,
            pillRect.left + 20f * s,
            pillRect.centerY() + 8f * s,
            modeTextPaint
        )

        // Date stamp next to pill or on right
        val dateText = "${TimeFormatter.formatDateUpper(data.timestampMs)} · ${
            TimeFormatter.formatTimeOfDay(data.timestampMs)
        }"
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 22f * s
            color = palette.secondaryText
            if (palette.isTransparentSticker) {
                setShadowLayer(8f * s, 0f, 2f * s, Color.parseColor("#B0000000"))
            }
        }
        if (data.isPersonalBest) {
            val pbLabel = "PERSONAL BEST"
            val pbTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = 28f * s
                letterSpacing = 0.06f
                color = Color.parseColor("#1B0F02")
            }
            val pbW = pbTextPaint.measureText(pbLabel) + 42f * s
            val pbRect = RectF(right - pbW, top, right, top + pillH)
            val pbBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    pbRect.left, pbRect.top, pbRect.right, pbRect.bottom,
                    Color.parseColor("#FDE047"), Color.parseColor("#F59E0B"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(pbRect, pillH / 2f, pillH / 2f, pbBgPaint)
            canvas.drawText(
                pbLabel,
                pbRect.left + 21f * s,
                pbRect.centerY() + 10f * s,
                pbTextPaint
            )

            // Draw date subtly between pills if space permits
            val availW = pbRect.left - pillRect.right - 24f * s
            if (availW > 180f * s) {
                val shortDate = TimeFormatter.formatDateUpper(data.timestampMs)
                val dw = datePaint.measureText(shortDate)
                if (dw <= availW) {
                    canvas.drawText(shortDate, pillRect.right + 16f * s, pillRect.centerY() + 8f * s, datePaint)
                }
            }
        } else {
            datePaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(dateText, right, pillRect.centerY() + 8f * s, datePaint)
        }
    }

    private fun drawMapHighlightStage(
        canvas: Canvas,
        rect: RectF,
        data: HighlightShareData,
        palette: Palette,
        config: HighlightShareConfig,
        tileLookup: (z: Int, x: Int, y: Int) -> TileLookupResult?,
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
                canvas = canvas,
                rect = rect,
                points = data.routePoints,
                palette = palette,
                showProfile = config.showRouteProfile,
                tileLookup = tileLookup,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        } else {
            drawSprintTrackVisual(
                canvas = canvas,
                rect = rect,
                data = data,
                palette = palette,
                displayFont = displayFont,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        }

        // Subtle vignette edge on solid themes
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
        canvas: Canvas,
        rect: RectF,
        points: List<RoutePoint>,
        palette: Palette,
        showProfile: Boolean,
        tileLookup: (z: Int, x: Int, y: Int) -> TileLookupResult?,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLon = points.minOf { it.longitude }
        val maxLon = points.maxOf { it.longitude }
        val centerLat = (minLat + maxLat) * 0.5
        val centerLon = (minLon + maxLon) * 0.5

        val padFactor = 0.72f
        val profileReserveH = if (showProfile && points.size >= 4) 84f * s else 0f
        val usableW = rect.width() * padFactor
        val usableH = (rect.height() - profileReserveH) * padFactor

        // Pick zoom so bounding box fits inside usableW x usableH
        var chosenZoom = 16.5
        for (zTest in 18 downTo 11) {
            val (px1, py1) = SatelliteTileMath.latLonToWorldPixel(maxLat, minLon, zTest.toDouble())
            val (px2, py2) = SatelliteTileMath.latLonToWorldPixel(minLat, maxLon, zTest.toDouble())
            val spanW = abs(px2 - px1).coerceAtLeast(1.0)
            val spanH = abs(py2 - py1).coerceAtLeast(1.0)
            if (spanW <= usableW && spanH <= usableH) {
                chosenZoom = zTest.toDouble()
                break
            }
            if (zTest == 11) chosenZoom = 11.0
        }

        // Refine fractional zoom nicely
        run {
            val (px1, py1) = SatelliteTileMath.latLonToWorldPixel(maxLat, minLon, chosenZoom)
            val (px2, py2) = SatelliteTileMath.latLonToWorldPixel(minLat, maxLon, chosenZoom)
            val spanW = abs(px2 - px1).coerceAtLeast(8.0)
            val spanH = abs(px2 - px1).coerceAtLeast(8.0).let {
                abs(py2 - py1).coerceAtLeast(8.0)
            }
            val scaleAdjust = min(usableW / spanW, usableH / spanH)
            if (scaleAdjust in 0.4..4.0) {
                chosenZoom = (chosenZoom + ln(scaleAdjust) / ln(2.0)).coerceIn(11.0, 18.2)
            }
        }

        val virtualZoomInt = chosenZoom.toInt().coerceIn(11, 18)
        val zoomScale = 2.0.pow(chosenZoom - virtualZoomInt).toFloat()
        val (centerWorldPx, centerWorldPy) = SatelliteTileMath.latLonToWorldPixel(
            centerLat,
            centerLon,
            virtualZoomInt.toDouble()
        )
        val stageCenterX = rect.centerX()
        val stageCenterY = rect.top + (rect.height() - profileReserveH) * 0.5f

        // Draw satellite tiles when not transparent sticker
        var tilesDrawn = 0
        if (!palette.isTransparentSticker) {
            val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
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

            val halfWWorld = rect.width() * 0.5f / zoomScale
            val halfHWorld = rect.height() * 0.5f / zoomScale
            val minTx = floor((centerWorldPx - halfWWorld) / SatelliteTileMath.TILE_SIZE).toInt()
            val maxTx = ceil((centerWorldPx + halfWWorld) / SatelliteTileMath.TILE_SIZE).toInt()
            val nTiles = 1 shl virtualZoomInt
            val minTy = floor((centerWorldPy - halfHWorld) / SatelliteTileMath.TILE_SIZE).toInt().coerceIn(0, nTiles - 1)
            val maxTy = ceil((centerWorldPy + halfHWorld) / SatelliteTileMath.TILE_SIZE).toInt().coerceIn(0, nTiles - 1)
            val tilePxSize = SatelliteTileMath.TILE_SIZE * zoomScale
            val dst = RectF()

            for (tx in minTx..maxTx) {
                val wrappedX = SatelliteTileMath.wrapX(tx, virtualZoomInt)
                for (ty in minTy..maxTy) {
                    val left = stageCenterX + ((tx * SatelliteTileMath.TILE_SIZE - centerWorldPx) * zoomScale).toFloat()
                    val top = stageCenterY + ((ty * SatelliteTileMath.TILE_SIZE - centerWorldPy) * zoomScale).toFloat()
                    dst.set(left - 1f, top - 1f, left + tilePxSize + 1f, top + tilePxSize + 1f)
                    val tile = tileLookup(virtualZoomInt, wrappedX, ty)
                    if (tile != null) {
                        canvas.drawBitmap(tile.bitmap, tile.srcRect, dst, tilePaint)
                        tilesDrawn++
                    }
                }
            }

            // If no offline satellite tiles were cached for this spot, render tactical topo contour backdrop
            if (tilesDrawn == 0) {
                drawTacticalTopoBackdrop(canvas, rect, palette, s)
            } else {
                // Darken / unify satellite layer slightly for crisp route contrast
                val scrim = Paint().apply {
                    color = adjustAlpha(palette.mapFallbackBg, 0.28f)
                }
                canvas.drawRect(rect, scrim)
            }
        }

        // Map route points to screen pixels
        val screenPts = points.map { pt ->
            val (wx, wy) = SatelliteTileMath.latLonToWorldPixel(pt.latitude, pt.longitude, virtualZoomInt.toDouble())
            val sx = stageCenterX + ((wx - centerWorldPx) * zoomScale).toFloat()
            val sy = stageCenterY + ((wy - centerWorldPy) * zoomScale).toFloat()
            sx to sy
        }

        val routePath = Path()
        screenPts.forEachIndexed { idx, (x, y) ->
            if (idx == 0) routePath.moveTo(x, y) else routePath.lineTo(x, y)
        }

        // Glow + shadow + luminous gradient ribbon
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
            color = Color.parseColor("#B8000000")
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

        // Start & Finish markers
        drawPinMarker(canvas, firstPt.first, firstPt.second, palette.routeStartColor, "S", bodyBoldFont, s)
        drawPinMarker(canvas, lastPt.first, lastPt.second, palette.routeEndColor, "F", bodyBoldFont, s)

        // Top-left live GPS coordinate tag on map
        val coordLabel = String.format(
            java.util.Locale.US,
            "%.4f°, %.4f°",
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
            color = Color.parseColor("#AA0D0A0C")
        }
        canvas.drawRoundRect(coordRect, 14f * s, 14f * s, coordBg)
        canvas.drawText(coordLabel, coordRect.left + 14f * s, coordRect.centerY() + 7f * s, coordTextPaint)

        // Bottom Elevation / Route Profile strip
        if (showProfile && points.size >= 4) {
            drawElevationStrip(
                canvas = canvas,
                rect = RectF(rect.left + 20f * s, rect.bottom - 76f * s, rect.right - 20f * s, rect.bottom - 18f * s),
                points = points,
                palette = palette,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        }
    }

    private fun drawTacticalTopoBackdrop(
        canvas: Canvas,
        rect: RectF,
        palette: Palette,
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

        // Subtle topographic contour rings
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
            this.color = Color.parseColor("#0B0B0E")
        }
        canvas.drawText(letter, x, y + 5.2f * s, txt)
    }

    private fun drawElevationStrip(
        canvas: Canvas,
        rect: RectF,
        points: List<RoutePoint>,
        palette: Palette,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (palette.isTransparentSticker) Color.parseColor("#880D070A") else adjustAlpha(palette.surface, 0.85f)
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
        canvas.drawText("ROUTE TRACE", rect.right - 18f * s, rect.centerY() + 7f * s, labelPaint)
    }

    private fun drawSprintTrackVisual(
        canvas: Canvas,
        rect: RectF,
        data: HighlightShareData,
        palette: Palette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        if (!palette.isTransparentSticker) {
            drawTacticalTopoBackdrop(canvas, rect, palette, s)
        }

        // Draw stylized 400m Olympic oval track with active glowing highlight arc
        val trackPadX = rect.width() * 0.14f
        val trackPadY = rect.height() * 0.20f
        val baseRect = RectF(
            rect.left + trackPadX,
            rect.top + trackPadY,
            rect.right - trackPadX,
            rect.bottom - trackPadY
        )
        val lanePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f * s
            color = adjustAlpha(palette.primaryText, 0.22f)
        }
        for (lane in 0..4) {
            val inset = lane * 14f * s
            val r = RectF(
                baseRect.left + inset,
                baseRect.top + inset,
                baseRect.right - inset,
                baseRect.bottom - inset
            )
            val rad = min(r.width(), r.height()) * 0.5f
            canvas.drawRoundRect(r, rad, rad, lanePaint)
        }

        // Highlight sprint lane ribbon
        val activeInset = 28f * s
        val activeRect = RectF(
            baseRect.left + activeInset,
            baseRect.top + activeInset,
            baseRect.right - activeInset,
            baseRect.bottom - activeInset
        )
        val rad = min(activeRect.width(), activeRect.height()) * 0.5f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 18f * s
            color = palette.routeGlow
        }
        canvas.drawRoundRect(activeRect, rad, rad, glowPaint)

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f * s
            color = palette.accent
            pathEffect = DashPathEffect(floatArrayOf(28f * s, 14f * s), 0f)
        }
        canvas.drawRoundRect(activeRect, rad, rad, dashPaint)

        // Center sprint distance callout
        val centerNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 96f * s
            textAlign = Paint.Align.CENTER
            color = palette.primaryText
            if (palette.isTransparentSticker) {
                setShadowLayer(12f * s, 0f, 3f * s, Color.parseColor("#B0000000"))
            }
        }
        canvas.drawText(data.distance.code, rect.centerX(), rect.centerY() + 26f * s, centerNumPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 22f * s
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.1f
            color = palette.secondaryText
        }
        canvas.drawText("OFFICIAL TRACK CHRONOGRAPH", rect.centerX(), rect.centerY() + 62f * s, subPaint)
    }

    private fun drawTelemetryDeck(
        canvas: Canvas,
        rect: RectF,
        data: HighlightShareData,
        config: HighlightShareConfig,
        palette: Palette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val isGps = data.distance.isGpsTracked && data.effectiveDistanceCm > 0L
        val heroValue = if (isGps) {
            TimeFormatter.formatKilometers(data.distanceMeters)
        } else {
            TimeFormatter.formatStopwatch(data.elapsedTimeMs, showCentiseconds = true)
        }
        val heroLabel = if (isGps) "DISTANCE · ${TimeFormatter.formatCentimeterDistance(data.effectiveDistanceCm)}" else "OFFICIAL TIME"

        val secondaryRow1Left = if (isGps) {
            "MOVING TIME" to TimeFormatter.formatDurationCompact(data.elapsedTimeMs)
        } else {
            "EVENT" to data.modeBadgeLabel
        }
        val secondaryRow1Right = if (isGps) {
            "AVG PACE" to "${TimeFormatter.formatPace(data.avgPaceSecPerKm)} /km"
        } else {
            val mps = if (data.elapsedTimeMs > 0L) (data.distanceMeters * 1000.0 / data.elapsedTimeMs) else 0.0
            "AVG SPEED" to String.format(java.util.Locale.US, "%.2f m/s", mps)
        }

        // Top hero row inside stats deck
        val topRowH = if (config.showSecondaryMetrics) rect.height() * 0.56f else rect.height()
        val cardRadius = 28f * s

        if (!palette.isTransparentSticker) {
            val cardRect = RectF(rect.left, rect.top, rect.right, rect.top + topRowH)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.surfaceBorder
                style = Paint.Style.STROKE
                strokeWidth = 2f * s
            }
            canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardPaint)
            canvas.drawRoundRect(cardRect, cardRadius, cardRadius, borderPaint)
        }

        // Draw Hero Metric on Left + Time & Pace on Right
        val shadowColor = Color.parseColor("#C0000000")
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 21f * s
            letterSpacing = 0.08f
            color = palette.secondaryText
            if (palette.isTransparentSticker) setShadowLayer(8f * s, 0f, 2f * s, shadowColor)
        }
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = (if (config.showSecondaryMetrics) 104f else 112f) * s
            letterSpacing = 0.03f
            color = palette.primaryText
            if (palette.isTransparentSticker) setShadowLayer(12f * s, 0f, 3f * s, shadowColor)
        }
        val subValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 54f * s
            letterSpacing = 0.03f
            color = palette.accent
            textAlign = Paint.Align.RIGHT
            if (palette.isTransparentSticker) setShadowLayer(10f * s, 0f, 2f * s, shadowColor)
        }

        val innerPad = 32f * s
        val totalInnerW = (rect.width() - innerPad * 2f).coerceAtLeast(120f * s)
        val rightColBudget = totalInnerW * 0.36f
        val leftColBudget = totalInnerW - rightColBudget - 24f * s

        fitTextSizeToWidth(subValuePaint, secondaryRow1Left.second, rightColBudget, 28f * s)
        fitTextSizeToWidth(subValuePaint, secondaryRow1Right.second, rightColBudget, 28f * s)
        fitTextSizeToWidth(heroPaint, heroValue, leftColBudget, 42f * s)

        val heroCenterY = rect.top + topRowH * 0.5f
        val clippedHeroLabel = ellipsizeText(heroLabel, labelPaint, leftColBudget)
        canvas.drawText(clippedHeroLabel, rect.left + innerPad, heroCenterY - 40f * s, labelPaint)
        canvas.drawText(heroValue, rect.left + innerPad, heroCenterY + 56f * s, heroPaint)

        // Right column stacked Time & Pace
        val rightLabelPaint = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        val rX = rect.right - innerPad
        canvas.drawText(secondaryRow1Left.first, rX, rect.top + topRowH * 0.25f, rightLabelPaint)
        canvas.drawText(secondaryRow1Left.second, rX, rect.top + topRowH * 0.45f, subValuePaint)

        canvas.drawText(secondaryRow1Right.first, rX, rect.top + topRowH * 0.67f, rightLabelPaint)
        canvas.drawText(secondaryRow1Right.second, rX, rect.top + topRowH * 0.87f, subValuePaint)

        // Secondary 3-tile metrics strip (Elevation, Top Speed, Cadence/Calories)
        if (config.showSecondaryMetrics) {
            val rowTop = rect.top + topRowH + 16f * s
            val rowH = (rect.bottom - rowTop).coerceAtLeast(80f * s)
            val gap = 14f * s
            val tileW = (rect.width() - gap * 2f) / 3f

            val tiles = if (isGps) {
                listOf(
                    "ELEVATION" to "+${data.elevationGainMeters} m",
                    "TOP SPEED" to TimeFormatter.formatSpeedKmh(data.topSpeedKmh),
                    if (data.cadenceSpm > 0) {
                        "CADENCE" to "${data.cadenceSpm} spm"
                    } else if (data.caloriesKcal > 0) {
                        "CALORIES" to "${data.caloriesKcal} kcal"
                    } else {
                        "STEPS" to if (data.stepsCount > 0) "${data.stepsCount}" else "—"
                    }
                )
            } else {
                val trackPaceSecPerKm = if (data.distanceMeters > 0 && data.elapsedTimeMs > 0L) {
                    ((data.elapsedTimeMs / 1000.0) * (1000.0 / data.distanceMeters)).toInt().coerceIn(45, 3599)
                } else {
                    0
                }
                val middleTile = when {
                    data.caloriesKcal > 0 -> "CALORIES" to "${data.caloriesKcal} kcal"
                    trackPaceSecPerKm > 0 -> "EST PACE" to "${TimeFormatter.formatPace(trackPaceSecPerKm)} /km"
                    else -> "MODE" to "TRACK"
                }
                listOf(
                    "DISTANCE" to data.distance.code,
                    middleTile,
                    "DATE" to TimeFormatter.formatDateUpper(data.timestampMs)
                )
            }

            tiles.forEachIndexed { idx, (k, v) ->
                val tx = rect.left + idx * (tileW + gap)
                val tRect = RectF(tx, rowTop, tx + tileW, rowTop + rowH)
                if (!palette.isTransparentSticker) {
                    val tileBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface }
                    val tileBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.surfaceBorder
                        style = Paint.Style.STROKE
                        strokeWidth = 1.8f * s
                    }
                    canvas.drawRoundRect(tRect, 22f * s, 22f * s, tileBg)
                    canvas.drawRoundRect(tRect, 22f * s, 22f * s, tileBorder)
                }
                val kPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = bodyBoldFont
                    textSize = 19f * s
                    letterSpacing = 0.07f
                    color = palette.secondaryText
                    if (palette.isTransparentSticker) setShadowLayer(8f * s, 0f, 2f * s, shadowColor)
                }
                val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = displayFont
                    textSize = 44f * s
                    color = palette.primaryText
                    if (palette.isTransparentSticker) setShadowLayer(10f * s, 0f, 2f * s, shadowColor)
                }
                canvas.drawText(k, tRect.left + 22f * s, tRect.top + 38f * s, kPaint)
                val clippedV = ellipsizeText(v, vPaint, tileW - 40f * s)
                canvas.drawText(clippedV, tRect.left + 22f * s, tRect.bottom - 24f * s, vPaint)
            }
        }
    }

    private fun drawPromoFooter(
        canvas: Canvas,
        rect: RectF,
        palette: Palette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (palette.isTransparentSticker) Color.parseColor("#AA12060B") else palette.surface
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(palette.accent, 0.55f)
            style = Paint.Style.STROKE
            strokeWidth = 2f * s
        }
        canvas.drawRoundRect(rect, 26f * s, 26f * s, pillBg)
        canvas.drawRoundRect(rect, 26f * s, 26f * s, pillBorder)

        // Draw Athletimer Chronograph Mark on left
        val markCx = rect.left + 48f * s
        val markCy = rect.centerY()
        drawAthletimerChronographMark(
            canvas = canvas,
            cx = markCx,
            cy = markCy,
            sizePx = 56f * s,
            accentColor = palette.accent,
            secondaryColor = palette.accentSecondary,
            handColor = palette.primaryText
        )

        // Brand title & free promo tagline
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 40f * s
            letterSpacing = 0.08f
            color = palette.primaryText
        }
        canvas.drawText("ATHLETIMER", rect.left + 88f * s, rect.centerY() + 14f * s, brandPaint)

        val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 20f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.RIGHT
            color = palette.accent
        }
        canvas.drawText("PRO GPS & TRACK · FREE ON ANDROID", rect.right - 26f * s, rect.centerY() + 7f * s, ctaPaint)
    }

    internal fun drawAthletimerChronographMark(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        sizePx: Float,
        accentColor: Int,
        secondaryColor: Int,
        handColor: Int = accentColor,
        sweepDegrees: Float = 265f,
        shadow: Boolean = false,
        shadowColor: Int = Color.parseColor("#B5000000")
    ) {
        val strokeW = (sizePx * 0.095f).coerceAtLeast(2.2f)
        val centerY = cy + sizePx * 0.04f
        val radius = sizePx * 0.36f
        val crownTop = centerY - radius - sizePx * 0.13f

        fun makeStrokePaint(colorInt: Int, width: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            if (shadow) setShadowLayer(sizePx * 0.12f, 0f, 2f, shadowColor)
        }

        // Top crown stem & T-bar
        val crownPaint = makeStrokePaint(accentColor, strokeW * 0.9f)
        canvas.drawLine(cx, centerY - radius, cx, crownTop, crownPaint)
        val tBarPaint = makeStrokePaint(accentColor, strokeW * 1.05f)
        canvas.drawLine(cx - sizePx * 0.09f, crownTop, cx + sizePx * 0.09f, crownTop, tBarPaint)

        // Angled side pusher (-45 deg)
        val pusherRad = Math.toRadians(-45.0)
        val pCos = kotlin.math.cos(pusherRad).toFloat()
        val pSin = kotlin.math.sin(pusherRad).toFloat()
        val pusherPaint = makeStrokePaint(secondaryColor, strokeW * 0.8f)
        canvas.drawLine(
            cx + radius * pCos,
            centerY + radius * pSin,
            cx + (radius + sizePx * 0.095f) * pCos,
            centerY + (radius + sizePx * 0.095f) * pSin,
            pusherPaint
        )

        // Outer subtle base ring (28% alpha)
        val baseRingPaint = makeStrokePaint(adjustAlpha(secondaryColor, 0.28f), strokeW)
        canvas.drawCircle(cx, centerY, radius, baseRingPaint)

        // Dynamic accent arc
        val arcRect = RectF(cx - radius, centerY - radius, cx + radius, centerY + radius)
        val arcPaint = makeStrokePaint(accentColor, strokeW)
        canvas.drawArc(arcRect, -90f, sweepDegrees, false, arcPaint)

        // Chronograph hand (-52 deg)
        val handRad = Math.toRadians(-52.0)
        val handEndX = cx + (radius * 0.65f * kotlin.math.cos(handRad)).toFloat()
        val handEndY = centerY + (radius * 0.65f * kotlin.math.sin(handRad)).toFloat()
        val handPaint = makeStrokePaint(handColor, strokeW * 0.78f)
        canvas.drawLine(cx, centerY, handEndX, handEndY, handPaint)

        // Center pivot
        val pivotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, centerY, strokeW * 0.72f, pivotPaint)
    }

    private fun loadFontSafe(context: Context, fontRes: Int, fallback: Typeface): Typeface {
        return try {
            ResourcesCompat.getFont(context, fontRes) ?: fallback
        } catch (t: Throwable) {
            AthletimerLog.w("RunHighlightRenderer", "Failed loading fontRes=$fontRes; using fallback", t)
            fallback
        }
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun fitTextSizeToWidth(paint: Paint, text: String, maxWidth: Float, minSizePx: Float) {
        if (text.isEmpty() || maxWidth <= 0f) return
        var currentSize = paint.textSize
        while (currentSize > minSizePx && paint.measureText(text) > maxWidth) {
            currentSize -= 2f
            paint.textSize = currentSize.coerceAtLeast(minSizePx)
        }
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.length > 3 && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return "$trimmed…"
    }
}
