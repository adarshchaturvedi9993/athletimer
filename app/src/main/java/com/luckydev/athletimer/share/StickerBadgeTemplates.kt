package com.luckydev.athletimer.share

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import java.util.Locale

internal object StickerBadgeTemplates {

    fun drawStickerHud3Col(
        canvas: Canvas,
        width: Int,
        height: Int,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val pad = 54f * s
        val centerY = height * 0.52f

        if (config.showPromoFooter) {
            RunHighlightBitmapRenderer.drawAthletimerChronographMark(
                canvas = canvas,
                cx = pad + 28f * s,
                cy = centerY - 68f * s,
                sizePx = 50f * s,
                accentColor = TemplateBrandColors.BRAND_ROSE,
                secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad + 72f * s,
                y = centerY - 52f * s,
                font = displayFont,
                sizePx = 48f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TemplateBrandColors.BRAND_CRIMSON
            strokeWidth = 3f * s
        }
        canvas.drawLine(pad, centerY - 26f * s, width - pad, centerY - 26f * s, rulePaint)

        val cols = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "TIME" to metrics.time
        )
        val colW = (width - pad * 2f) / 3f
        cols.forEachIndexed { idx, (lbl, v) ->
            TemplateDrawingUtils.drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = v,
                x = pad + idx * colW,
                y = centerY + 78f * s,
                labelSize = 21f * s,
                valueSize = 58f * s,
                labelColor = TemplateBrandColors.BRAND_ROSE,
                valueColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
    }

    fun drawStickerHud6Col(
        canvas: Canvas,
        width: Int,
        height: Int,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val pad = 54f * s
        val startY = height * 0.44f

        if (config.showPromoFooter) {
            RunHighlightBitmapRenderer.drawAthletimerChronographMark(
                canvas = canvas,
                cx = pad + 28f * s,
                cy = startY - 68f * s,
                sizePx = 50f * s,
                accentColor = TemplateBrandColors.BRAND_ROSE,
                secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad + 72f * s,
                y = startY - 52f * s,
                font = displayFont,
                sizePx = 48f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TemplateBrandColors.BRAND_CRIMSON
            strokeWidth = 3f * s
        }
        canvas.drawLine(pad, startY - 26f * s, width - pad, startY - 26f * s, rulePaint)

        val row1 = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "CALORIES" to metrics.calories
        )
        val row2 = listOf(
            "TIME" to metrics.time,
            "ELEV GAIN" to metrics.elevGain,
            metrics.maxMetricLabel.uppercase(Locale.US) to metrics.maxMetricValue
        )
        val colW = (width - pad * 2f) / 3f
        row1.forEachIndexed { idx, (lbl, v) ->
            TemplateDrawingUtils.drawMetricPair(
                canvas = canvas, label = lbl, value = v,
                x = pad + idx * colW, y = startY + 72f * s,
                labelSize = 20f * s, valueSize = 54f * s,
                labelColor = TemplateBrandColors.BRAND_ROSE, valueColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont, valueFont = displayFont, align = Paint.Align.LEFT, shadow = true
            )
        }
        row2.forEachIndexed { idx, (lbl, v) ->
            TemplateDrawingUtils.drawMetricPair(
                canvas = canvas, label = lbl, value = v,
                x = pad + idx * colW, y = startY + 206f * s,
                labelSize = 20f * s, valueSize = 54f * s,
                labelColor = TemplateBrandColors.BRAND_ROSE, valueColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont, valueFont = displayFont, align = Paint.Align.LEFT, shadow = true
            )
        }
    }

    fun drawStartTimePill(
        canvas: Canvas,
        width: Int,
        height: Int,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val cx = width * 0.5f
        val cy = height * 0.49f

        val topLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 23f * s
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
            color = TemplateBrandColors.BRAND_ROSE
            setShadowLayer(8f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText("SESSION START", cx, cy - 96f * s, topLblPaint)

        val pillW = 540f * s
        val pillH = 152f * s
        val pillRect = RectF(cx - pillW * 0.5f, cy - pillH * 0.5f, cx + pillW * 0.5f, cy + pillH * 0.5f)
        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TemplateBrandColors.BRAND_BURGUNDY_GLASS }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * s
            color = TemplateBrandColors.BRAND_ROSE
        }
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillFill)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStroke)

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = pillRect.left + 84f * s,
            cy = pillRect.centerY(),
            sizePx = 74f * s,
            accentColor = TemplateBrandColors.BRAND_CRIMSON,
            secondaryColor = TemplateBrandColors.BRAND_ROSE,
            handColor = TemplateBrandColors.BRAND_CHAMPAGNE
        )

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 104f * s
            letterSpacing = 0.04f
            color = TemplateBrandColors.BRAND_CHAMPAGNE
        }
        canvas.drawText(metrics.startTime24h, pillRect.left + 168f * s, pillRect.centerY() + 36f * s, timePaint)

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = cx,
                y = pillRect.bottom + 64f * s,
                font = displayFont,
                sizePx = 42f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }
    }

    fun drawLocationBadge(
        canvas: Canvas,
        width: Int,
        height: Int,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val pad = 80f * s
        val cy = height * 0.48f

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = pad + 38f * s,
            cy = cy - 30f * s,
            sizePx = 70f * s,
            accentColor = TemplateBrandColors.BRAND_ROSE,
            secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
            handColor = Color.WHITE,
            shadow = true
        )

        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 72f * s
            letterSpacing = 0.03f
            textAlign = Paint.Align.RIGHT
            color = TemplateBrandColors.BRAND_CHAMPAGNE
            setShadowLayer(10f * s, 0f, 3f * s, TemplateBrandColors.SHADOW_DARK)
        }
        TemplateDrawingUtils.fitTextSizeToWidth(locPaint, metrics.locationTitle, width - pad * 2f - 120f * s, 36f * s)
        canvas.drawText(
            TemplateDrawingUtils.ellipsizeText(metrics.locationTitle.uppercase(Locale.US), locPaint, width - pad * 2f - 110f * s),
            width - pad,
            cy - 6f * s,
            locPaint
        )

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TemplateBrandColors.BRAND_CRIMSON
            strokeWidth = 3f * s
        }
        canvas.drawLine(pad, cy + 26f * s, width - pad, cy + 26f * s, rulePaint)

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad,
                y = cy + 78f * s,
                font = displayFont,
                sizePx = 44f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 24f * s
            letterSpacing = 0.08f
            textAlign = Paint.Align.RIGHT
            color = TemplateBrandColors.BRAND_ROSE
            setShadowLayer(8f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText(
            TemplateDrawingUtils.ellipsizeText("${metrics.distance} · ${metrics.locationSubtitle}", subPaint, width * 0.56f),
            width - pad,
            cy + 74f * s,
            subPaint
        )
    }

    fun drawStampTicket(
        canvas: Canvas,
        width: Int,
        height: Int,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val cardW = 476f * s
        val cardH = 668f * s
        val left = (width - cardW) * 0.5f
        val top = (height - cardH) * 0.50f
        val right = left + cardW
        val bottom = top + cardH
        val cham = 36f * s

        val passPath = Path().apply {
            moveTo(left + cham, top)
            lineTo(right - cham, top)
            lineTo(right, top + cham)
            lineTo(right, bottom - cham)
            lineTo(right - cham, bottom)
            lineTo(left + cham, bottom)
            lineTo(left, bottom - cham)
            lineTo(left, top + cham)
            close()
        }

        val bgFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TemplateBrandColors.BRAND_BURGUNDY_GLASS }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * s
            color = TemplateBrandColors.BRAND_CHAMPAGNE
        }
        canvas.drawPath(passPath, bgFill)
        canvas.drawPath(passPath, borderPaint)

        val inset = 14f * s
        val iCham = 26f * s
        val innerPath = Path().apply {
            moveTo(left + inset + iCham, top + inset)
            lineTo(right - inset - iCham, top + inset)
            lineTo(right - inset, top + inset + iCham)
            lineTo(right - inset, bottom - inset - iCham)
            lineTo(right - inset - iCham, bottom - inset)
            lineTo(left + inset + iCham, bottom - inset)
            lineTo(left + inset, bottom - inset - iCham)
            lineTo(left + inset, top + inset + iCham)
            close()
        }
        canvas.drawPath(
            innerPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * s
                color = TemplateBrandColors.BRAND_ROSE
            }
        )

        val cx = width * 0.5f
        if (config.showPromoFooter) {
            val headerBand = RectF(left + 44f * s, top + 40f * s, right - 44f * s, top + 102f * s)
            canvas.drawRoundRect(
                headerBand,
                16f * s,
                16f * s,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TemplateBrandColors.BRAND_CRIMSON }
            )
            TemplateDrawingUtils.drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = cx,
                y = headerBand.centerY() + 18f * s,
                font = displayFont,
                sizePx = 46f * s,
                color = TemplateBrandColors.BRAND_CHAMPAGNE,
                align = Paint.Align.CENTER,
                shadow = false
            )
        }

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = cx,
            cy = top + cardH * 0.45f,
            sizePx = 178f * s,
            accentColor = TemplateBrandColors.BRAND_ROSE,
            secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
            handColor = Color.WHITE,
            shadow = true
        )

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 58f * s
            letterSpacing = 0.05f
            textAlign = Paint.Align.CENTER
            color = TemplateBrandColors.BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText(metrics.weekday, cx, bottom - 118f * s, dayPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 25f * s
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            color = TemplateBrandColors.BRAND_ROSE
        }
        canvas.drawText("${metrics.shortDate} · ${metrics.distance}", cx, bottom - 68f * s, datePaint)
    }
}
