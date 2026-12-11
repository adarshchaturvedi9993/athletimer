package com.luckydev.athletimer.share

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.luckydev.athletimer.util.TimeFormatter
import java.util.Locale

internal object MetricEditorialTemplates {

    fun drawVerticalStackPure(
        canvas: Canvas,
        width: Int,
        height: Int,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        TemplateDrawingUtils.drawVerticalMetricColumn(
            canvas = canvas,
            cx = width * 0.5f,
            startY = height * 0.19f,
            metrics = metrics,
            showBrand = config.showPromoFooter,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )
    }

    fun drawCapsuleCluster(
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
        val startY = height * 0.35f
        val rowGap = 78f * s

        val pillH = 64f * s
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TemplateBrandColors.BRAND_BURGUNDY_GLASS }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f * s
            color = TemplateBrandColors.BRAND_CHAMPAGNE
        }
        val pillTxtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 26f * s
            color = TemplateBrandColors.BRAND_CHAMPAGNE
        }
        val brandTxtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 38f * s
            letterSpacing = 0.07f
            color = TemplateBrandColors.BRAND_CHAMPAGNE
        }

        val markToken = "__CHRONO_MARK__"
        val boltIconToken = "__BOLT_ICON__"
        val brandToken = "__BRAND__"

        val rows: List<List<String>> = listOf(
            buildList {
                if (config.showPromoFooter) add(brandToken)
                add(metrics.upperDate)
                add(markToken)
            },
            listOf("DISTANCE ${metrics.distance.uppercase(Locale.US)}", "PACE ${metrics.pace.uppercase(Locale.US)}"),
            listOf("TIME ${metrics.time.uppercase(Locale.US)}", "ELEV ${metrics.elevGain.uppercase(Locale.US)}"),
            listOf(
                boltIconToken,
                "CAL ${metrics.calories.uppercase(Locale.US)}",
                "${metrics.maxMetricLabel.uppercase(Locale.US)} ${metrics.maxMetricValue.uppercase(Locale.US)}"
            )
        )

        rows.forEachIndexed { rIdx, items ->
            val widths = items.map { token ->
                when (token) {
                    markToken -> pillH
                    boltIconToken -> pillH
                    brandToken -> brandTxtPaint.measureText("ATHLETIMER") + 50f * s
                    else -> pillTxtPaint.measureText(token) + 44f * s
                }
            }
            val gap = 12f * s
            val totalW = widths.sum() + gap * (items.size - 1)
            var x = cx - totalW * 0.5f
            val y = startY + rIdx * rowGap
            items.forEachIndexed { iIdx, token ->
                val w = widths[iIdx]
                val rect = RectF(x, y, x + w, y + pillH)
                canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, pillBg)
                canvas.drawRoundRect(
                    rect,
                    pillH / 2f,
                    pillH / 2f,
                    if (token == brandToken) {
                        Paint(pillBorder).apply { color = TemplateBrandColors.BRAND_ROSE }
                    } else {
                        pillBorder
                    }
                )
                when (token) {
                    markToken -> {
                        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
                            canvas = canvas,
                            cx = rect.centerX(),
                            cy = rect.centerY(),
                            sizePx = 42f * s,
                            accentColor = TemplateBrandColors.BRAND_ROSE,
                            secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                            handColor = Color.WHITE
                        )
                    }
                    boltIconToken -> {
                        TemplateDrawingUtils.drawLightningBoltIcon(
                            canvas = canvas,
                            cx = rect.centerX(),
                            cy = rect.centerY(),
                            sizePx = 28f * s,
                            color = TemplateBrandColors.BRAND_ROSE
                        )
                    }
                    brandToken -> {
                        val tw = brandTxtPaint.measureText("ATHLETIMER")
                        val textY = rect.centerY() + (brandTxtPaint.textSize * 0.34f)
                        canvas.drawText("ATHLETIMER", rect.centerX() - tw * 0.5f, textY, brandTxtPaint)
                    }
                    else -> {
                        val tw = pillTxtPaint.measureText(token)
                        val textY = rect.centerY() + (pillTxtPaint.textSize * 0.34f)
                        canvas.drawText(token, rect.centerX() - tw * 0.5f, textY, pillTxtPaint)
                    }
                }
                x += w + gap
            }
        }
    }

    fun drawKmSplitsBars(
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val pad = 80f * s
        val splitsList = TemplateDrawingUtils.rememberDerivedSplits(data)
        val headerY = height * 0.39f

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 52f * s
            letterSpacing = 0.06f
            color = TemplateBrandColors.BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText(if (data.distance.isGpsTracked) "KM SPLITS" else "LAP SPLITS", pad, headerY, headerPaint)

        val fastestPace = splitsList.minOfOrNull { it.second }?.coerceAtLeast(60) ?: 240
        val slowestPace = splitsList.maxOfOrNull { it.second }?.coerceAtLeast(fastestPace + 20) ?: 360

        val barLeft = pad + 56f * s
        val barMaxRight = width - pad - 120f * s
        val rowGap = 48f * s
        val idxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 25f * s
            color = TemplateBrandColors.BRAND_ROSE
            setShadowLayer(6f * s, 0f, 1f * s, TemplateBrandColors.SHADOW_DARK)
        }
        val paceRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 34f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.RIGHT
            color = TemplateBrandColors.BRAND_CHAMPAGNE
            setShadowLayer(6f * s, 0f, 1f * s, TemplateBrandColors.SHADOW_DARK)
        }

        var lastRowY = headerY + 54f * s
        splitsList.take(5).forEachIndexed { idx, (labelNum, paceSec) ->
            val y = headerY + 54f * s + idx * rowGap
            lastRowY = y
            canvas.drawText(labelNum, pad, y + 8f * s, idxPaint)
            val speedNorm = if (slowestPace > fastestPace) {
                1f - ((paceSec - fastestPace).toFloat() / (slowestPace - fastestPace).toFloat()) * 0.55f
            } else {
                0.82f
            }
            val barW = (barMaxRight - barLeft) * speedNorm.coerceIn(0.35f, 1f)
            val barRect = RectF(barLeft, y - 10f * s, barLeft + barW, y + 10f * s)
            val isFastest = paceSec == fastestPace
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isFastest) TemplateBrandColors.BRAND_CHAMPAGNE else TemplateBrandColors.BRAND_CRIMSON
            }
            canvas.drawRoundRect(barRect, 10f * s, 10f * s, barPaint)
            canvas.drawText(TimeFormatter.formatPace(paceSec), width - pad, y + 10f * s, paceRightPaint)
        }

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = lastRowY + 78f * s,
                displayFont = displayFont,
                markSizePx = 44f * s,
                wordmarkSizePx = 46f * s,
                primaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                accentColor = TemplateBrandColors.BRAND_ROSE,
                secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                shadow = true
            )
        }
    }

    fun drawHeroTrioMiniRoute(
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
        val cx = width * 0.5f
        val startY = height * 0.26f
        val rows = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "TIME" to metrics.time
        )
        rows.forEachIndexed { idx, (lbl, valStr) ->
            TemplateDrawingUtils.drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = valStr,
                x = cx,
                y = startY + idx * 144f * s,
                labelSize = 23f * s,
                valueSize = 80f * s,
                labelColor = TemplateBrandColors.BRAND_ROSE,
                valueColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }

        val miniRect = RectF(width * 0.28f, height * 0.59f, width * 0.72f, height * 0.79f)
        TemplateMapDrawingUtils.drawRouteVectorOnly(
            canvas, miniRect, data, TemplateBrandColors.BRAND_CRIMSON, 9f * s, shadow = true
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawAthletimerLockup(
                canvas = canvas,
                cx = cx,
                cy = height * 0.87f,
                displayFont = displayFont,
                markSizePx = 44f * s,
                wordmarkSizePx = 46f * s,
                primaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                accentColor = TemplateBrandColors.BRAND_ROSE,
                secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                shadow = true
            )
        }
    }
}
