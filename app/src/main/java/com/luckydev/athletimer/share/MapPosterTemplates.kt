package com.luckydev.athletimer.share

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Locale

internal object MapPosterTemplates {

    fun drawLightMapPoster(
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        mapSnapshots: RouteMapSnapshots,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val fullRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val mapRect = RectF(0f, 0f, width.toFloat(), height * 0.86f)
        TemplateMapDrawingUtils.drawMapBackgroundAndRoute(
            canvas = canvas,
            clipRect = fullRect,
            routeRect = mapRect,
            data = data,
            mapSnapshots = mapSnapshots,
            isDarkMap = false,
            showPins = false,
            attributionFont = bodyBoldFont,
            s = s
        )

        val hazePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height * 0.56f, 0f, height.toFloat(),
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.parseColor("#99240B14"),
                    Color.parseColor("#EB14070B"),
                    Color.parseColor("#FA14070B")
                ),
                floatArrayOf(0f, 0.36f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, hazePaint)

        val pad = 54f * s
        val rowTop = height - 228f * s

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = pad + 24f * s,
            cy = rowTop + 14f * s,
            sizePx = 46f * s,
            accentColor = TemplateBrandColors.BRAND_ROSE,
            secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
            handColor = Color.WHITE,
            shadow = true
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 36f * s
            color = TemplateBrandColors.BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText(
            TemplateDrawingUtils.ellipsizeText(metrics.headline, titlePaint, width * 0.50f),
            pad + 60f * s,
            rowTop + 26f * s,
            titlePaint
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = width - pad,
                y = rowTop + 28f * s,
                font = displayFont,
                sizePx = 44f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.RIGHT,
                shadow = true
            )
        }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TemplateBrandColors.BRAND_ROSE
            strokeWidth = 2.5f * s
        }
        canvas.drawLine(pad, rowTop + 52f * s, width - pad, rowTop + 52f * s, rulePaint)

        val metricY = height - 74f * s
        val cols = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "TIME" to metrics.time
        )
        val colSpan = (width - pad * 2f) / 3f
        cols.forEachIndexed { idx, (lbl, valStr) ->
            TemplateDrawingUtils.drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = valStr,
                x = pad + idx * colSpan,
                y = metricY,
                labelSize = 20f * s,
                valueSize = 54f * s,
                labelColor = TemplateBrandColors.BRAND_ROSE,
                valueColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
    }

    fun drawDarkFrameInsetMap(
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        mapSnapshots: RouteMapSnapshots,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                TemplateBrandColors.BRAND_BURGUNDY_DARK, TemplateBrandColors.BRAND_BURGUNDY_MID,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * s
            strokeCap = Paint.Cap.SQUARE
            color = TemplateBrandColors.BRAND_ROSE
        }
        val m = 48f * s
        val arm = 64f * s
        canvas.drawLine(m, m, m + arm, m, bracketPaint)
        canvas.drawLine(m, m, m, m + arm, bracketPaint)
        canvas.drawLine(width - m - arm, m, width - m, m, bracketPaint)
        canvas.drawLine(width - m, m, width - m, m + arm, bracketPaint)
        canvas.drawLine(m, height - m, m + arm, height - m, bracketPaint)
        canvas.drawLine(m, height - m - arm, m, height - m, bracketPaint)
        canvas.drawLine(width - m - arm, height - m, width - m, height - m, bracketPaint)
        canvas.drawLine(width - m, height - m - arm, width - m, height - m, bracketPaint)

        val topBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TemplateBrandColors.BRAND_CRIMSON
            strokeWidth = 5f * s
        }
        canvas.drawLine(m + arm + 18f * s, m + 10f * s, width - m - arm - 18f * s, m + 10f * s, topBarPaint)

        val mapPadX = 98f * s
        val mapRect = RectF(mapPadX, 128f * s, width - mapPadX, height * 0.59f)
        val cornerR = 28f * s
        val mapClip = Path().apply { addRoundRect(mapRect, cornerR, cornerR, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(mapClip)
        TemplateMapDrawingUtils.drawMapBackgroundAndRoute(
            canvas = canvas,
            clipRect = mapRect,
            routeRect = RectF(mapRect.left, mapRect.top, mapRect.right, mapRect.bottom - 122f * s),
            data = data,
            mapSnapshots = mapSnapshots,
            isDarkMap = false,
            showPins = false,
            attributionFont = bodyBoldFont,
            s = s * 0.85f
        )

        val cardMist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, mapRect.bottom - 220f * s, 0f, mapRect.bottom,
                intArrayOf(Color.TRANSPARENT, Color.parseColor("#BA240B14"), Color.parseColor("#F514070B")),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(mapRect, cardMist)

        val insetCols = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "TIME" to metrics.time
        )
        val insetSpan = mapRect.width() / 3f
        insetCols.forEachIndexed { idx, (lbl, valStr) ->
            TemplateDrawingUtils.drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = valStr,
                x = mapRect.left + insetSpan * (idx + 0.5f),
                y = mapRect.bottom - 42f * s,
                labelSize = 18f * s,
                valueSize = 42f * s,
                labelColor = TemplateBrandColors.BRAND_ROSE,
                valueColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }
        canvas.restore()

        val mapBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.8f * s
            color = TemplateBrandColors.BRAND_CHAMPAGNE
        }
        canvas.drawRoundRect(mapRect, cornerR, cornerR, mapBorder)

        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 62f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.CENTER
            color = TemplateBrandColors.BRAND_CHAMPAGNE
        }
        canvas.drawText(
            TemplateDrawingUtils.ellipsizeText(metrics.headline.uppercase(Locale.US), headlinePaint, width - 140f * s),
            width * 0.5f,
            mapRect.bottom + 88f * s,
            headlinePaint
        )

        val pillW = 500f * s
        val pillH = 68f * s
        val pillRect = RectF(
            width * 0.5f - pillW * 0.5f,
            mapRect.bottom + 124f * s,
            width * 0.5f + pillW * 0.5f,
            mapRect.bottom + 124f * s + pillH
        )
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (data.isPersonalBest) TemplateBrandColors.BRAND_CRIMSON else Color.parseColor("#407D1628")
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * s
            color = if (data.isPersonalBest) TemplateBrandColors.BRAND_CHAMPAGNE else TemplateBrandColors.BRAND_ROSE
        }
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillBg)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStroke)

        val pillTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 23f * s
            letterSpacing = 0.07f
            textAlign = Paint.Align.CENTER
            color = TemplateBrandColors.BRAND_CHAMPAGNE
        }
        canvas.drawText(
            if (data.isPersonalBest) "NEW PERSONAL BEST" else "${metrics.upperDate} · TRACK TELEMETRY",
            pillRect.centerX(),
            pillRect.centerY() + 8f * s,
            pillTxt
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = pillRect.bottom + 94f * s,
                displayFont = displayFont,
                markSizePx = 56f * s,
                wordmarkSizePx = 58f * s,
                primaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                accentColor = TemplateBrandColors.BRAND_CRIMSON,
                secondaryColor = TemplateBrandColors.BRAND_ROSE,
                shadow = false
            )
        }
    }

    fun drawMapFlyoverPoster(
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        mapSnapshots: RouteMapSnapshots,
        displayFont: Typeface,
        bodyFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val fullRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val routeRect = RectF(width * 0.08f, height * 0.16f, width * 0.92f, height * 0.76f)
        TemplateMapDrawingUtils.drawMapBackgroundAndRoute(
            canvas = canvas,
            clipRect = fullRect,
            routeRect = routeRect,
            data = data,
            mapSnapshots = mapSnapshots,
            isDarkMap = true,
            showPins = true,
            attributionFont = bodyBoldFont,
            s = s
        )

        val vig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    Color.parseColor("#8814070B"),
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    Color.parseColor("#EB14070B")
                ),
                floatArrayOf(0f, 0.22f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, vig)

        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 25f * s
            letterSpacing = 0.06f
            color = TemplateBrandColors.BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText(metrics.locationTitle.uppercase(Locale.US), 52f * s, 96f * s, locPaint)

        TemplateDrawingUtils.drawChronographReplayEmblem(canvas, cx = width * 0.5f, cy = height - 266f * s, s = s)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 52f * s
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            color = TemplateBrandColors.BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText("ROUTE FLYOVER", width * 0.5f, height - 178f * s, headPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 25f * s
            textAlign = Paint.Align.CENTER
            color = TemplateBrandColors.BRAND_CHAMPAGNE_MUTED
            setShadowLayer(6f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText(
            "${metrics.distance} · ${metrics.pace} · ${metrics.time}",
            width * 0.5f,
            height - 134f * s,
            subPaint
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = height - 68f * s,
                displayFont = displayFont,
                markSizePx = 38f * s,
                wordmarkSizePx = 38f * s,
                primaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                accentColor = TemplateBrandColors.BRAND_CRIMSON,
                secondaryColor = TemplateBrandColors.BRAND_ROSE,
                shadow = true
            )
        }
    }

    fun drawLightMapMinimalReplay(
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        mapSnapshots: RouteMapSnapshots,
        displayFont: Typeface,
        @Suppress("UNUSED_PARAMETER") bodyFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val fullRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val routeRect = RectF(0f, 0f, width.toFloat(), height * 0.82f)
        TemplateMapDrawingUtils.drawMapBackgroundAndRoute(
            canvas = canvas,
            clipRect = fullRect,
            routeRect = routeRect,
            data = data,
            mapSnapshots = mapSnapshots,
            isDarkMap = false,
            showPins = false,
            attributionFont = bodyBoldFont,
            s = s
        )

        val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height * 0.62f, 0f, height.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.parseColor("#B8240B14"), Color.parseColor("#F514070B")),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, fogPaint)

        TemplateDrawingUtils.drawChronographReplayEmblem(canvas, cx = width * 0.5f, cy = height - 266f * s, s = s)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 52f * s
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            color = TemplateBrandColors.BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText("TRACK REPLAY", width * 0.5f, height - 178f * s, headPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 24f * s
            textAlign = Paint.Align.CENTER
            color = TemplateBrandColors.BRAND_CHAMPAGNE_MUTED
            setShadowLayer(6f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText(
            "${metrics.distance} · ${metrics.pace} · ${metrics.time}",
            width * 0.5f,
            height - 134f * s,
            subPaint
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = height - 68f * s,
                displayFont = displayFont,
                markSizePx = 38f * s,
                wordmarkSizePx = 38f * s,
                primaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                accentColor = TemplateBrandColors.BRAND_CRIMSON,
                secondaryColor = TemplateBrandColors.BRAND_ROSE,
                shadow = true
            )
        }
    }
}
