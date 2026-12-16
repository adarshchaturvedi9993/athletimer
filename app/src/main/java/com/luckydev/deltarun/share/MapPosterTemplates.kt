package com.luckydev.deltarun.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.luckydev.deltarun.R
import java.util.Locale

internal object MapPosterTemplates {

    fun drawLightMapPoster(
        context: Context,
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
            showPins = true,
            attributionFont = bodyBoldFont,
            s = s
        )

        val hazePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height * 0.56f, 0f, height.toFloat(),
                intArrayOf(
                    Color.TRANSPARENT,
                    ShareImagePalette.PosterHazeMid,
                    ShareImagePalette.PosterHazeDeep,
                    ShareImagePalette.PosterHazeSolid
                ),
                floatArrayOf(0f, 0.36f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, hazePaint)

        val pad = 54f * s
        val rowTop = height - 228f * s

        RunHighlightBitmapRenderer.drawDeltaRunChronographMark(
            context = context,
            canvas = canvas,
            cx = pad + 24f * s,
            cy = rowTop + 14f * s,
            sizePx = 46f * s,
            accentColor = ShareImagePalette.BrandRose,
            secondaryColor = ShareImagePalette.BrandChampagne,
            handColor = Color.WHITE,
            shadow = true
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 36f * s
            color = ShareImagePalette.BrandChampagne
            setShadowLayer(8f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
        }
        canvas.drawText(
            TemplateDrawingUtils.ellipsizeText(metrics.headline, titlePaint, width * 0.50f),
            pad + 60f * s,
            rowTop + 26f * s,
            titlePaint
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawDeltaRunWordmark(
                canvas = canvas,
                text = "DELTARUN",
                x = width - pad,
                y = rowTop + 28f * s,
                font = displayFont,
                sizePx = 44f * s,
                color = ShareImagePalette.BrandChampagne,
                align = Paint.Align.RIGHT,
                shadow = true
            )
        }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ShareImagePalette.BrandRose
            strokeWidth = 2.5f * s
        }
        canvas.drawLine(pad, rowTop + 52f * s, width - pad, rowTop + 52f * s, rulePaint)

        val metricY = height - 74f * s
        val cols = listOf(
            context.getString(R.string.share_img_label_distance) to metrics.distance,
            context.getString(R.string.share_img_label_pace) to metrics.pace,
            context.getString(R.string.share_img_label_time) to metrics.time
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
                labelColor = ShareImagePalette.BrandRose,
                valueColor = ShareImagePalette.BrandChampagne,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
    }

    fun drawDarkFrameInsetMap(
        context: Context,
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
                ShareImagePalette.BrandBurgundyDark, ShareImagePalette.BrandBurgundyMid,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * s
            strokeCap = Paint.Cap.SQUARE
            color = ShareImagePalette.BrandRose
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
            color = ShareImagePalette.BrandCrimson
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
            showPins = true,
            attributionFont = bodyBoldFont,
            s = s * 0.85f
        )

        val cardMist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, mapRect.bottom - 220f * s, 0f, mapRect.bottom,
                intArrayOf(
                    Color.TRANSPARENT,
                    ShareImagePalette.PosterInsetMistMid,
                    ShareImagePalette.PosterInsetMistSolid
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(mapRect, cardMist)

        val insetCols = listOf(
            context.getString(R.string.share_img_label_distance) to metrics.distance,
            context.getString(R.string.share_img_label_pace) to metrics.pace,
            context.getString(R.string.share_img_label_time) to metrics.time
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
                labelColor = ShareImagePalette.BrandRose,
                valueColor = ShareImagePalette.BrandChampagne,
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
            color = ShareImagePalette.BrandChampagne
        }
        canvas.drawRoundRect(mapRect, cornerR, cornerR, mapBorder)

        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 62f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.CENTER
            color = ShareImagePalette.BrandChampagne
        }
        canvas.drawText(
            TemplateDrawingUtils.ellipsizeText(metrics.headline.uppercase(Locale.getDefault()), headlinePaint, width - 140f * s),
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
            color = if (data.isPersonalBest) ShareImagePalette.BrandCrimson else ShareImagePalette.PosterPillMutedBg
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * s
            color = if (data.isPersonalBest) ShareImagePalette.BrandChampagne else ShareImagePalette.BrandRose
        }
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillBg)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStroke)

        val pillTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 23f * s
            letterSpacing = 0.07f
            textAlign = Paint.Align.CENTER
            color = ShareImagePalette.BrandChampagne
        }
        canvas.drawText(
            if (data.isPersonalBest) {
                context.getString(R.string.share_img_headline_new_pb)
            } else {
                context.getString(R.string.share_img_date_track_telemetry_format, metrics.upperDate)
            },
            pillRect.centerX(),
            pillRect.centerY() + 8f * s,
            pillTxt
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawDeltaRunLockup(
                context = context,
                canvas = canvas,
                cx = width * 0.5f,
                cy = pillRect.bottom + 94f * s,
                displayFont = displayFont,
                markSizePx = 56f * s,
                wordmarkSizePx = 58f * s,
                primaryColor = ShareImagePalette.BrandChampagne,
                accentColor = ShareImagePalette.BrandCrimson,
                secondaryColor = ShareImagePalette.BrandRose,
                shadow = false
            )
        }
    }

    fun drawMapFlyoverPoster(
        context: Context,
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
                    ShareImagePalette.PosterVignetteTop,
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    ShareImagePalette.PosterHazeDeep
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
            color = ShareImagePalette.BrandChampagne
            setShadowLayer(8f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
        }
        canvas.drawText(metrics.locationTitle.uppercase(Locale.getDefault()), 52f * s, 96f * s, locPaint)

        TemplateDrawingUtils.drawChronographReplayEmblem(canvas, cx = width * 0.5f, cy = height - 266f * s, s = s)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 52f * s
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            color = ShareImagePalette.BrandChampagne
            setShadowLayer(8f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
        }
        canvas.drawText(context.getString(R.string.share_img_route_flyover), width * 0.5f, height - 178f * s, headPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 25f * s
            textAlign = Paint.Align.CENTER
            color = ShareImagePalette.BrandChampagneMuted
            setShadowLayer(6f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
        }
        canvas.drawText(
            context.getString(R.string.three_part_dot_format, metrics.distance, metrics.pace, metrics.time),
            width * 0.5f,
            height - 134f * s,
            subPaint
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawDeltaRunLockup(
                context = context,
                canvas = canvas,
                cx = width * 0.5f,
                cy = height - 68f * s,
                displayFont = displayFont,
                markSizePx = 38f * s,
                wordmarkSizePx = 38f * s,
                primaryColor = ShareImagePalette.BrandChampagne,
                accentColor = ShareImagePalette.BrandCrimson,
                secondaryColor = ShareImagePalette.BrandRose,
                shadow = true
            )
        }
    }

    fun drawLightMapMinimalReplay(
        context: Context,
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
            showPins = true,
            attributionFont = bodyBoldFont,
            s = s
        )

        val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height * 0.62f, 0f, height.toFloat(),
                intArrayOf(
                    Color.TRANSPARENT,
                    ShareImagePalette.PosterFogMid,
                    ShareImagePalette.PosterInsetMistSolid
                ),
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
            color = ShareImagePalette.BrandChampagne
            setShadowLayer(8f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
        }
        canvas.drawText(context.getString(R.string.share_img_track_replay), width * 0.5f, height - 178f * s, headPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 24f * s
            textAlign = Paint.Align.CENTER
            color = ShareImagePalette.BrandChampagneMuted
            setShadowLayer(6f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
        }
        canvas.drawText(
            context.getString(R.string.three_part_dot_format, metrics.distance, metrics.pace, metrics.time),
            width * 0.5f,
            height - 134f * s,
            subPaint
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawDeltaRunLockup(
                context = context,
                canvas = canvas,
                cx = width * 0.5f,
                cy = height - 68f * s,
                displayFont = displayFont,
                markSizePx = 38f * s,
                wordmarkSizePx = 38f * s,
                primaryColor = ShareImagePalette.BrandChampagne,
                accentColor = ShareImagePalette.BrandCrimson,
                secondaryColor = ShareImagePalette.BrandRose,
                shadow = true
            )
        }
    }
}
