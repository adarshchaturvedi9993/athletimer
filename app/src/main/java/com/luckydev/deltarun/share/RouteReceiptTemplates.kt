package com.luckydev.deltarun.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.luckydev.deltarun.R
import java.util.Locale

internal object RouteReceiptTemplates {

    fun drawVerticalRouteEdge(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float,
        drawRoute: Boolean
    ) {
        if (config.showPromoFooter) {
            RunHighlightBitmapRenderer.drawDeltaRunChronographMark(
                context = context,
                canvas = canvas,
                cx = 104f * s,
                cy = height * 0.21f - 18f * s,
                sizePx = 52f * s,
                accentColor = ShareImagePalette.BrandRose,
                secondaryColor = ShareImagePalette.BrandChampagne,
                handColor = Color.WHITE,
                shadow = true
            )
            TemplateDrawingUtils.drawDeltaRunWordmark(
                canvas = canvas,
                text = "DELTARUN",
                x = 148f * s,
                y = height * 0.21f,
                font = displayFont,
                sizePx = 54f * s,
                color = ShareImagePalette.BrandChampagne,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }

        if (drawRoute) {
            val routeRect = RectF(width * 0.14f, height * 0.28f, width * 0.72f, height * 0.84f)
            TemplateMapDrawingUtils.drawRouteVectorOnly(
                canvas, routeRect, data, ShareImagePalette.BrandCrimson, 12f * s, shadow = true
            )
        }

        val pairs = listOf(
            listOf(
                context.getString(R.string.share_img_label_distance) to metrics.distance,
                context.getString(R.string.share_img_label_elev_gain) to metrics.elevGain
            ),
            listOf(
                context.getString(R.string.share_img_label_pace) to metrics.pace,
                context.getString(R.string.share_img_label_calories) to metrics.calories
            ),
            listOf(
                context.getString(R.string.share_img_label_time) to metrics.time,
                metrics.maxMetricLabel.uppercase(Locale.getDefault()) to metrics.maxMetricValue
            )
        )
        val anchorYs = listOf(height * 0.78f, height * 0.49f, height * 0.22f)
        pairs.forEachIndexed { idx, group ->
            canvas.save()
            canvas.translate(width - 96f * s, anchorYs[idx])
            canvas.rotate(-90f)
            group.forEachIndexed { lineIdx, (k, v) ->
                val yOff = lineIdx * 54f * s
                val kPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = bodyBoldFont
                    textSize = 19f * s
                    letterSpacing = 0.06f
                    color = ShareImagePalette.BrandRose
                    setShadowLayer(6f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
                }
                val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = displayFont
                    textSize = 34f * s
                    letterSpacing = 0.03f
                    color = ShareImagePalette.BrandChampagne
                    setShadowLayer(6f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
                }
                canvas.drawText(k, 0f, yOff, kPaint)
                canvas.drawText(v, 130f * s, yOff + 2f * s, vPaint)
            }
            canvas.restore()
        }
    }

    fun drawRouteDottedReceipt(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val pad = 74f * s
        val routeRect = RectF(pad + 40f * s, 110f * s, width - pad - 40f * s, height * 0.60f)
        TemplateMapDrawingUtils.drawRouteVectorOnly(
            canvas, routeRect, data, ShareImagePalette.BrandCrimson, 12f * s, shadow = true
        )

        val receiptTop = height * 0.64f
        if (config.showPromoFooter) {
            RunHighlightBitmapRenderer.drawDeltaRunChronographMark(
                context = context,
                canvas = canvas,
                cx = pad + 26f * s,
                cy = receiptTop - 16f * s,
                sizePx = 46f * s,
                accentColor = ShareImagePalette.BrandRose,
                secondaryColor = ShareImagePalette.BrandChampagne,
                handColor = Color.WHITE,
                shadow = true
            )
            TemplateDrawingUtils.drawDeltaRunWordmark(
                canvas = canvas,
                text = "DELTARUN",
                x = pad + 64f * s,
                y = receiptTop,
                font = displayFont,
                sizePx = 54f * s,
                color = ShareImagePalette.BrandChampagne,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
        TemplateDrawingUtils.drawDottedReceiptTable(
            context = context,
            canvas = canvas,
            left = pad,
            right = width - pad,
            startY = receiptTop + 56f * s,
            rowGap = 44f * s,
            metrics = metrics,
            displayFont = displayFont,
            bodyFont = bodyFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )
    }

    fun drawReceiptClean(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val pad = 74f * s
        val receiptTop = height * 0.62f
        if (config.showPromoFooter) {
            RunHighlightBitmapRenderer.drawDeltaRunChronographMark(
                context = context,
                canvas = canvas,
                cx = pad + 26f * s,
                cy = receiptTop - 16f * s,
                sizePx = 46f * s,
                accentColor = ShareImagePalette.BrandRose,
                secondaryColor = ShareImagePalette.BrandChampagne,
                handColor = Color.WHITE,
                shadow = true
            )
            TemplateDrawingUtils.drawDeltaRunWordmark(
                canvas = canvas,
                text = "DELTARUN",
                x = pad + 64f * s,
                y = receiptTop,
                font = displayFont,
                sizePx = 54f * s,
                color = ShareImagePalette.BrandChampagne,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
        TemplateDrawingUtils.drawDottedReceiptTable(
            context = context,
            canvas = canvas,
            left = pad,
            right = width - pad,
            startY = receiptTop + 58f * s,
            rowGap = 45f * s,
            metrics = metrics,
            displayFont = displayFont,
            bodyFont = bodyFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )
    }

    fun drawCenterStackOverRoute(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val routeRect = RectF(width * 0.14f, height * 0.13f, width * 0.86f, height * 0.88f)
        TemplateMapDrawingUtils.drawRouteVectorOnly(
            canvas, routeRect, data, ShareImagePalette.BrandCrimson, 14f * s, shadow = true
        )

        TemplateDrawingUtils.drawVerticalMetricColumn(
            context = context,
            canvas = canvas,
            cx = width * 0.5f,
            startY = height * 0.23f,
            metrics = metrics,
            showBrand = config.showPromoFooter,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )
    }

    fun drawRouteTrioChronograph(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val routeRect = RectF(width * 0.16f, height * 0.14f, width * 0.84f, height * 0.53f)
        TemplateMapDrawingUtils.drawRouteVectorOnly(
            canvas, routeRect, data, ShareImagePalette.BrandCrimson, 11f * s, shadow = true
        )

        val cx = width * 0.5f
        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawDeltaRunWordmark(
                canvas = canvas,
                text = "DELTARUN",
                x = cx,
                y = height * 0.61f,
                font = displayFont,
                sizePx = 50f * s,
                color = ShareImagePalette.BrandChampagne,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }

        val pad = 74f * s
        val cols = listOf(
            context.getString(R.string.share_img_label_distance) to metrics.distance,
            context.getString(R.string.share_img_label_pace) to metrics.pace,
            context.getString(R.string.share_img_label_time) to metrics.time
        )
        val colSpan = (width - pad * 2f) / 3f
        cols.forEachIndexed { idx, (lbl, v) ->
            TemplateDrawingUtils.drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = v,
                x = pad + colSpan * (idx + 0.5f),
                y = height * 0.71f,
                labelSize = 20f * s,
                valueSize = 54f * s,
                labelColor = ShareImagePalette.BrandRose,
                valueColor = ShareImagePalette.BrandChampagne,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }

        RunHighlightBitmapRenderer.drawDeltaRunChronographMark(
            context = context,
            canvas = canvas,
            cx = cx,
            cy = height * 0.80f,
            sizePx = 68f * s,
            accentColor = ShareImagePalette.BrandRose,
            secondaryColor = ShareImagePalette.BrandChampagne,
            handColor = Color.WHITE,
            shadow = true
        )
    }

    fun drawMinimalRouteMark(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val routeRect = RectF(width * 0.16f, height * 0.21f, width * 0.84f, height * 0.59f)
        TemplateMapDrawingUtils.drawRouteVectorOnly(
            canvas, routeRect, data, ShareImagePalette.BrandCrimson, 12f * s, shadow = true
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawDeltaRunLockup(
                context = context,
                canvas = canvas,
                cx = width * 0.5f,
                cy = height * 0.68f,
                displayFont = displayFont,
                markSizePx = 52f * s,
                wordmarkSizePx = 56f * s,
                primaryColor = ShareImagePalette.BrandChampagne,
                accentColor = ShareImagePalette.BrandRose,
                secondaryColor = ShareImagePalette.BrandChampagne,
                shadow = true
            )
        } else {
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyBoldFont
                textSize = 40f * s
                letterSpacing = 0.08f
                textAlign = Paint.Align.CENTER
                color = ShareImagePalette.BrandChampagne
                setShadowLayer(8f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
            }
            canvas.drawText(data.modeBadgeLabel(context), width * 0.5f, height * 0.69f, valPaint)
        }
    }
}
