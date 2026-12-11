package com.luckydev.athletimer.share

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.util.Locale

internal object RouteReceiptTemplates {

    fun drawVerticalRouteEdge(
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
            RunHighlightBitmapRenderer.drawAthletimerChronographMark(
                canvas = canvas,
                cx = 104f * s,
                cy = height * 0.21f - 18f * s,
                sizePx = 52f * s,
                accentColor = TemplateBrandColors.BRAND_ROSE,
                secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = 148f * s,
                y = height * 0.21f,
                font = displayFont,
                sizePx = 54f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }

        if (drawRoute) {
            val routeRect = RectF(width * 0.14f, height * 0.28f, width * 0.72f, height * 0.84f)
            TemplateMapDrawingUtils.drawRouteVectorOnly(
                canvas, routeRect, data, TemplateBrandColors.BRAND_CRIMSON, 12f * s, shadow = true
            )
        }

        val pairs = listOf(
            listOf("DISTANCE" to metrics.distance, "ELEV GAIN" to metrics.elevGain),
            listOf("PACE" to metrics.pace, "CALORIES" to metrics.calories),
            listOf("TIME" to metrics.time, metrics.maxMetricLabel.uppercase(Locale.US) to metrics.maxMetricValue)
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
                    color = TemplateBrandColors.BRAND_ROSE
                    setShadowLayer(6f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
                }
                val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = displayFont
                    textSize = 34f * s
                    letterSpacing = 0.03f
                    color = TemplateBrandColors.BRAND_CHAMPAGNE
                    setShadowLayer(6f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
                }
                canvas.drawText(k, 0f, yOff, kPaint)
                canvas.drawText(v, 130f * s, yOff + 2f * s, vPaint)
            }
            canvas.restore()
        }
    }

    fun drawRouteDottedReceipt(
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
            canvas, routeRect, data, TemplateBrandColors.BRAND_CRIMSON, 12f * s, shadow = true
        )

        val receiptTop = height * 0.64f
        if (config.showPromoFooter) {
            RunHighlightBitmapRenderer.drawAthletimerChronographMark(
                canvas = canvas,
                cx = pad + 26f * s,
                cy = receiptTop - 16f * s,
                sizePx = 46f * s,
                accentColor = TemplateBrandColors.BRAND_ROSE,
                secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad + 64f * s,
                y = receiptTop,
                font = displayFont,
                sizePx = 54f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
        TemplateDrawingUtils.drawDottedReceiptTable(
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
            RunHighlightBitmapRenderer.drawAthletimerChronographMark(
                canvas = canvas,
                cx = pad + 26f * s,
                cy = receiptTop - 16f * s,
                sizePx = 46f * s,
                accentColor = TemplateBrandColors.BRAND_ROSE,
                secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad + 64f * s,
                y = receiptTop,
                font = displayFont,
                sizePx = 54f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
        TemplateDrawingUtils.drawDottedReceiptTable(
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
            canvas, routeRect, data, TemplateBrandColors.BRAND_CRIMSON, 14f * s, shadow = true
        )

        TemplateDrawingUtils.drawVerticalMetricColumn(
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
            canvas, routeRect, data, TemplateBrandColors.BRAND_CRIMSON, 11f * s, shadow = true
        )

        val cx = width * 0.5f
        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = cx,
                y = height * 0.61f,
                font = displayFont,
                sizePx = 50f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }

        val pad = 74f * s
        val cols = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "TIME" to metrics.time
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
                labelColor = TemplateBrandColors.BRAND_ROSE,
                valueColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = cx,
            cy = height * 0.80f,
            sizePx = 68f * s,
            accentColor = TemplateBrandColors.BRAND_ROSE,
            secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
            handColor = Color.WHITE,
            shadow = true
        )
    }

    fun drawMinimalRouteMark(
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
            canvas, routeRect, data, TemplateBrandColors.BRAND_CRIMSON, 12f * s, shadow = true
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = height * 0.68f,
                displayFont = displayFont,
                markSizePx = 52f * s,
                wordmarkSizePx = 56f * s,
                primaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                accentColor = TemplateBrandColors.BRAND_ROSE,
                secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                shadow = true
            )
        } else {
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyBoldFont
                textSize = 40f * s
                letterSpacing = 0.08f
                textAlign = Paint.Align.CENTER
                color = TemplateBrandColors.BRAND_CHAMPAGNE
                setShadowLayer(8f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
            }
            canvas.drawText(data.modeBadgeLabel, width * 0.5f, height * 0.69f, valPaint)
        }
    }
}
