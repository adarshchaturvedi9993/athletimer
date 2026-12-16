package com.luckydev.deltarun.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.luckydev.deltarun.R
import com.luckydev.deltarun.util.TimeFormatter
import java.util.Locale

internal object MetricEditorialTemplates {

    fun drawVerticalStackPure(
        context: Context,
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
            context = context,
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
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val locale = Locale.getDefault()
        val cx = width * 0.5f
        val startY = height * 0.35f
        val rowGap = 78f * s

        val pillH = 64f * s
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ShareImagePalette.BrandBurgundyGlass }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f * s
            color = ShareImagePalette.BrandChampagne
        }
        val pillTxtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 26f * s
            color = ShareImagePalette.BrandChampagne
        }
        val brandTxtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 38f * s
            letterSpacing = 0.07f
            color = ShareImagePalette.BrandChampagne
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
            listOf(
                context.getString(R.string.share_img_capsule_distance_format, metrics.distance.uppercase(locale)),
                context.getString(R.string.share_img_capsule_pace_format, metrics.pace.uppercase(locale))
            ),
            listOf(
                context.getString(R.string.share_img_capsule_time_format, metrics.time.uppercase(locale)),
                context.getString(R.string.share_img_capsule_elev_format, metrics.elevGain.uppercase(locale))
            ),
            listOf(
                boltIconToken,
                context.getString(R.string.share_img_capsule_cal_format, metrics.calories.uppercase(locale)),
                context.getString(
                    R.string.share_img_capsule_pair_format,
                    metrics.maxMetricLabel.uppercase(locale),
                    metrics.maxMetricValue.uppercase(locale)
                )
            )
        )

        rows.forEachIndexed { rIdx, items ->
            val widths = items.map { token ->
                when (token) {
                    markToken -> pillH
                    boltIconToken -> pillH
                    brandToken -> brandTxtPaint.measureText("DELTARUN") + 50f * s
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
                        Paint(pillBorder).apply { color = ShareImagePalette.BrandRose }
                    } else {
                        pillBorder
                    }
                )
                when (token) {
                    markToken -> {
                        RunHighlightBitmapRenderer.drawDeltaRunChronographMark(
                            context = context,
                            canvas = canvas,
                            cx = rect.centerX(),
                            cy = rect.centerY(),
                            sizePx = 42f * s,
                            accentColor = ShareImagePalette.BrandRose,
                            secondaryColor = ShareImagePalette.BrandChampagne,
                            handColor = Color.WHITE
                        )
                    }
                    boltIconToken -> {
                        TemplateDrawingUtils.drawLightningBoltIcon(
                            canvas = canvas,
                            cx = rect.centerX(),
                            cy = rect.centerY(),
                            sizePx = 28f * s,
                            color = ShareImagePalette.BrandRose
                        )
                    }
                    brandToken -> {
                        val tw = brandTxtPaint.measureText("DELTARUN")
                        val textY = rect.centerY() + (brandTxtPaint.textSize * 0.34f)
                        canvas.drawText("DELTARUN", rect.centerX() - tw * 0.5f, textY, brandTxtPaint)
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
        val pad = 80f * s
        val splitsList = TemplateDrawingUtils.rememberDerivedSplits(data)
        val headerY = height * 0.39f

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 52f * s
            letterSpacing = 0.06f
            color = ShareImagePalette.BrandChampagne
            setShadowLayer(8f * s, 0f, 2f * s, ShareImagePalette.ShadowDark)
        }
        val headerText = if (data.distance.isGpsTracked) {
            context.getString(R.string.share_img_km_splits)
        } else {
            context.getString(R.string.share_img_lap_splits)
        }
        canvas.drawText(headerText, pad, headerY, headerPaint)

        val fastestPace = splitsList.minOfOrNull { it.second }?.coerceAtLeast(60) ?: 240
        val slowestPace = splitsList.maxOfOrNull { it.second }?.coerceAtLeast(fastestPace + 20) ?: 360

        val barLeft = pad + 56f * s
        val barMaxRight = width - pad - 120f * s
        val rowGap = 48f * s
        val idxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 25f * s
            color = ShareImagePalette.BrandRose
            setShadowLayer(6f * s, 0f, 1f * s, ShareImagePalette.ShadowDark)
        }
        val paceRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 34f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.RIGHT
            color = ShareImagePalette.BrandChampagne
            setShadowLayer(6f * s, 0f, 1f * s, ShareImagePalette.ShadowDark)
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
                color = if (isFastest) ShareImagePalette.BrandChampagne else ShareImagePalette.BrandCrimson
            }
            canvas.drawRoundRect(barRect, 10f * s, 10f * s, barPaint)
            canvas.drawText(TimeFormatter.formatPace(paceSec), width - pad, y + 10f * s, paceRightPaint)
        }

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawDeltaRunLockup(
                context = context,
                canvas = canvas,
                cx = width * 0.5f,
                cy = lastRowY + 78f * s,
                displayFont = displayFont,
                markSizePx = 44f * s,
                wordmarkSizePx = 46f * s,
                primaryColor = ShareImagePalette.BrandChampagne,
                accentColor = ShareImagePalette.BrandRose,
                secondaryColor = ShareImagePalette.BrandChampagne,
                shadow = true
            )
        }
    }

    fun drawHeroTrioMiniRoute(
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
        val cx = width * 0.5f
        val startY = height * 0.26f
        val rows = listOf(
            context.getString(R.string.share_img_label_distance) to metrics.distance,
            context.getString(R.string.share_img_label_pace) to metrics.pace,
            context.getString(R.string.share_img_label_time) to metrics.time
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
                labelColor = ShareImagePalette.BrandRose,
                valueColor = ShareImagePalette.BrandChampagne,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }

        val miniRect = RectF(width * 0.28f, height * 0.59f, width * 0.72f, height * 0.79f)
        TemplateMapDrawingUtils.drawRouteVectorOnly(
            canvas, miniRect, data, ShareImagePalette.BrandCrimson, 9f * s, shadow = true
        )

        if (config.showPromoFooter) {
            TemplateDrawingUtils.drawDeltaRunLockup(
                context = context,
                canvas = canvas,
                cx = cx,
                cy = height * 0.87f,
                displayFont = displayFont,
                markSizePx = 44f * s,
                wordmarkSizePx = 46f * s,
                primaryColor = ShareImagePalette.BrandChampagne,
                accentColor = ShareImagePalette.BrandRose,
                secondaryColor = ShareImagePalette.BrandChampagne,
                shadow = true
            )
        }
    }
}
