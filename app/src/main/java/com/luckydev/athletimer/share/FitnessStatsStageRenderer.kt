package com.luckydev.athletimer.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.luckydev.athletimer.R
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.adjustAlpha
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.ellipsizeText
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.fitTextSizeToWidth
import com.luckydev.athletimer.util.TimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

internal data class FitnessStatsPalette(
    val bgTop: Int,
    val bgBottom: Int,
    val surface: Int,
    val surfaceBorder: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accent: Int,
    val accentSecondary: Int,
    val ringSteps: Int,
    val ringDistance: Int,
    val ringCalories: Int,
    val badgeTextOnAccent: Int,
    val isTransparentSticker: Boolean = false
)

internal object FitnessStatsStageRenderer {

    fun paletteFor(theme: HighlightCardTheme): FitnessStatsPalette = when (theme) {
        HighlightCardTheme.SATELLITE_CRIMSON -> FitnessStatsPalette(
            bgTop = ShareImagePalette.SatCrimsonBgTop,
            bgBottom = ShareImagePalette.SatCrimsonBgBottom,
            surface = ShareImagePalette.SatCrimsonSurface,
            surfaceBorder = ShareImagePalette.SatCrimsonSurfaceBorder,
            primaryText = ShareImagePalette.SatCrimsonPrimaryText,
            secondaryText = ShareImagePalette.SatCrimsonSecondaryText,
            accent = ShareImagePalette.SatCrimsonAccent,
            accentSecondary = ShareImagePalette.SatCrimsonAccentSecondary,
            ringSteps = ShareImagePalette.SatCrimsonAccent,
            ringDistance = ShareImagePalette.SatCrimsonRingDistance,
            ringCalories = ShareImagePalette.SatCrimsonRouteEnd,
            badgeTextOnAccent = ShareImagePalette.SatCrimsonBadgeText
        )
        HighlightCardTheme.DRONE_MONO -> FitnessStatsPalette(
            bgTop = ShareImagePalette.DroneBgTop,
            bgBottom = ShareImagePalette.DroneBgBottom,
            surface = ShareImagePalette.DroneSurface,
            surfaceBorder = ShareImagePalette.DroneSurfaceBorder,
            primaryText = ShareImagePalette.DronePrimaryText,
            secondaryText = ShareImagePalette.DroneSecondaryText,
            accent = ShareImagePalette.DroneAccent,
            accentSecondary = ShareImagePalette.DroneAccentSecondary,
            ringSteps = ShareImagePalette.DroneAccent,
            ringDistance = ShareImagePalette.DroneRingDistance,
            ringCalories = ShareImagePalette.DroneAccentSecondary,
            badgeTextOnAccent = ShareImagePalette.DroneBadgeText
        )
        HighlightCardTheme.EDITORIAL_CREAM -> FitnessStatsPalette(
            bgTop = ShareImagePalette.EditorialBgTop,
            bgBottom = ShareImagePalette.EditorialBgBottom,
            surface = ShareImagePalette.EditorialSurface,
            surfaceBorder = ShareImagePalette.EditorialSurfaceBorder,
            primaryText = ShareImagePalette.EditorialPrimaryText,
            secondaryText = ShareImagePalette.EditorialSecondaryText,
            accent = ShareImagePalette.EditorialAccent,
            accentSecondary = ShareImagePalette.EditorialAccentSecondary,
            ringSteps = ShareImagePalette.EditorialAccent,
            ringDistance = ShareImagePalette.EditorialRingDistance,
            ringCalories = ShareImagePalette.EditorialRingCalories,
            badgeTextOnAccent = ShareImagePalette.EditorialBadgeText
        )
        HighlightCardTheme.TRANSPARENT_STICKER -> FitnessStatsPalette(
            bgTop = Color.TRANSPARENT,
            bgBottom = Color.TRANSPARENT,
            surface = ShareImagePalette.StickerSurface,
            surfaceBorder = ShareImagePalette.StickerSurfaceBorder,
            primaryText = ShareImagePalette.StickerPrimaryText,
            secondaryText = ShareImagePalette.StickerSecondaryText,
            accent = ShareImagePalette.StickerAccent,
            accentSecondary = ShareImagePalette.StickerAccentSecondary,
            ringSteps = ShareImagePalette.StickerAccent,
            ringDistance = ShareImagePalette.StickerRingDistance,
            ringCalories = ShareImagePalette.StickerAccentSecondary,
            badgeTextOnAccent = ShareImagePalette.StickerBadgeText,
            isTransparentSticker = true
        )
    }

    fun drawTopHeader(
        context: Context,
        canvas: Canvas,
        data: FitnessStatsShareData,
        palette: FitnessStatsPalette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        left: Float,
        right: Float,
        top: Float,
        s: Float
    ) {
        val modeText = context.getString(
            R.string.share_img_brand_timeframe_format,
            data.timeframe.localizedLabel(context)
        )
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 24f * s
            letterSpacing = 0.08f
            color = palette.badgeTextOnAccent
        }
        val modeBounds = Rect()
        pillTextPaint.getTextBounds(modeText, 0, modeText.length, modeBounds)
        val pillW = modeBounds.width() + 44f * s
        val pillH = 48f * s
        val pillRect = RectF(left, top, left + pillW, top + pillH)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)
        canvas.drawText(
            modeText,
            left + 22f * s,
            pillRect.centerY() + modeBounds.height() / 2f - 2f * s,
            pillTextPaint
        )

        val dateText = TimeFormatter.formatDateUpper(data.timestampMs)
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 22f * s
            letterSpacing = 0.08f
            color = palette.secondaryText
        }

        if (data.isHealthConnectLive) {
            val badgeText = context.getString(R.string.stats_badge_hc_live)
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = 26f * s
                letterSpacing = 0.05f
                color = ShareImagePalette.HealthLiveText
            }
            val badgeW = badgeTextPaint.measureText(badgeText) + 34f * s
            val badgeRect = RectF(right - badgeW, top, right, top + pillH)
            val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ShareImagePalette.HealthLiveBg
            }
            val badgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * s
                color = ShareImagePalette.HealthLiveText
            }
            canvas.drawRoundRect(badgeRect, pillH / 2f, pillH / 2f, badgeBg)
            canvas.drawRoundRect(badgeRect, pillH / 2f, pillH / 2f, badgeStroke)
            val bBounds = Rect()
            badgeTextPaint.getTextBounds(badgeText, 0, badgeText.length, bBounds)
            canvas.drawText(
                badgeText,
                badgeRect.centerX() - bBounds.width() / 2f,
                badgeRect.centerY() + bBounds.height() / 2f - 1f * s,
                badgeTextPaint
            )
            val maxDateW = max(0f, badgeRect.left - pillRect.right - 24f * s)
            if (maxDateW > 70f * s) {
                val clippedDate = ellipsizeText(dateText, datePaint, maxDateW)
                canvas.drawText(
                    clippedDate,
                    pillRect.right + 18f * s,
                    pillRect.centerY() + 7f * s,
                    datePaint
                )
            }
        } else {
            val dateW = datePaint.measureText(dateText)
            canvas.drawText(dateText, right - dateW, pillRect.centerY() + 7f * s, datePaint)
        }
    }

    fun drawFitnessStage(
        context: Context,
        canvas: Canvas,
        rect: RectF,
        data: FitnessStatsShareData,
        showVisualStage: Boolean,
        palette: FitnessStatsPalette,
        displayFont: Typeface,
        bodyFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val radius = 36f * s
        val saveCount = canvas.save()
        if (!palette.isTransparentSticker) {
            val clipPath = android.graphics.Path().apply {
                addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)

            val stageBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.surface
            }
            canvas.drawRect(rect, stageBgPaint)

            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    rect.left + rect.width() * 0.28f,
                    rect.centerY(),
                    rect.width() * 0.6f,
                    intArrayOf(adjustAlpha(palette.accent, 0.14f), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, glowPaint)
        }

        val innerPad = 34f * s
        val numFmt = NumberFormat.getIntegerInstance(Locale.getDefault())

        if (showVisualStage) {
            val ringCenterX = rect.left + rect.width() * 0.26f
            val ringCenterY = rect.centerY() - 6f * s
            val outerR = min(rect.width() * 0.19f, rect.height() * 0.34f)
            val strokeW = (18f * s).coerceAtMost(outerR * 0.18f)
            val gap = strokeW * 1.32f

            drawActivityRing(
                canvas, ringCenterX, ringCenterY, outerR, strokeW,
                progress = data.stepsGoalProgress,
                ringColor = palette.ringSteps
            )
            drawActivityRing(
                canvas, ringCenterX, ringCenterY, (outerR - gap).coerceAtLeast(10f), strokeW,
                progress = data.distanceGoalProgress,
                ringColor = palette.ringDistance
            )
            drawActivityRing(
                canvas, ringCenterX, ringCenterY, (outerR - gap * 2f).coerceAtLeast(6f), strokeW,
                progress = data.caloriesGoalProgress,
                ringColor = palette.ringCalories
            )

            val pct = ((data.stepsGoalProgress + data.distanceGoalProgress + data.caloriesGoalProgress) / 3f * 100f)
                .toInt().coerceIn(0, 100)
            val ringCenterValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = (outerR * 0.56f).coerceAtLeast(24f * s)
                textAlign = Paint.Align.CENTER
                color = palette.primaryText
            }
            val valBounds = Rect()
            val pctText = context.getString(R.string.percent_format, pct)
            ringCenterValPaint.getTextBounds(pctText, 0, pctText.length, valBounds)
            canvas.drawText(
                pctText,
                ringCenterX,
                ringCenterY + valBounds.height() / 2f - 4f * s,
                ringCenterValPaint
            )

            val rightStartX = rect.left + rect.width() * 0.50f
            val rightEndX = rect.right - innerPad
            val barsTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyBoldFont
                textSize = 20f * s
                letterSpacing = 0.08f
                color = palette.accentSecondary
            }
            val barsTitle = if (data.chartBuckets.isNotEmpty()) {
                context.getString(R.string.share_img_activity_trend_steps)
            } else {
                data.fitnessTier
            }
            canvas.drawText(
                ellipsizeText(barsTitle, barsTitlePaint, rightEndX - rightStartX),
                rightStartX,
                rect.top + innerPad + 20f * s,
                barsTitlePaint
            )

            val legendY = rect.top + innerPad + 54f * s
            drawLegendItem(
                canvas,
                rightStartX,
                legendY,
                palette.ringSteps,
                context.getString(R.string.share_img_legend_steps_format, numFmt.format(data.steps)),
                bodyFont,
                s
            )
            drawLegendItem(
                canvas,
                rightStartX,
                legendY + 28f * s,
                palette.ringDistance,
                context.getString(R.string.share_img_legend_dist_km_format, data.distanceMeters / 1000.0),
                bodyFont,
                s
            )
            drawLegendItem(
                canvas,
                rightStartX,
                legendY + 56f * s,
                palette.ringCalories,
                context.getString(R.string.share_img_legend_burn_kcal_format, numFmt.format(data.caloriesKcal)),
                bodyFont,
                s
            )

            val bars = data.chartBuckets.takeLast(7)
            val barsTop = legendY + 86f * s
            val barsBottom = rect.bottom - innerPad - 24f * s
            if (bars.isNotEmpty() && barsBottom - barsTop > 40f * s) {
                val maxSteps = bars.maxOfOrNull { it.steps }?.coerceAtLeast(1L) ?: 1L
                val slotW = (rightEndX - rightStartX) / bars.size
                val barW = (slotW * 0.52f).coerceAtMost(36f * s)
                val barAreaH = barsBottom - barsTop
                val barLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = bodyBoldFont
                    textSize = 15f * s
                    textAlign = Paint.Align.CENTER
                    color = palette.secondaryText
                }
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                bars.forEachIndexed { idx, bucket ->
                    val frac = (bucket.steps.toFloat() / maxSteps.toFloat()).coerceIn(0.10f, 1f)
                    val h = barAreaH * frac
                    val cx = rightStartX + slotW * idx + slotW * 0.5f
                    val top = barsBottom - h
                    barPaint.shader = LinearGradient(
                        cx, top, cx, barsBottom,
                        palette.accent,
                        adjustAlpha(palette.accent, 0.35f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRoundRect(
                        RectF(cx - barW / 2f, top, cx + barW / 2f, barsBottom),
                        8f * s, 8f * s, barPaint
                    )
                    val shortLbl = bucket.shortLabel.take(3)
                    canvas.drawText(shortLbl, cx, barsBottom + 20f * s, barLabelPaint)
                }
            }
        } else {
            val centerHeroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = 128f * s
                textAlign = Paint.Align.CENTER
                color = palette.primaryText
            }
            val heroVal = context.getString(R.string.share_img_hero_steps_format, numFmt.format(data.steps))
            fitTextSizeToWidth(centerHeroPaint, heroVal, rect.width() - innerPad * 2f, minSizePx = 42f * s)
            canvas.drawText(heroVal, rect.centerX(), rect.centerY() + 26f * s, centerHeroPaint)
        }

        canvas.restoreToCount(saveCount)

        if (!palette.isTransparentSticker) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f * s
                color = palette.surfaceBorder
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
        }
    }

    fun drawStatsDeck(
        context: Context,
        canvas: Canvas,
        rect: RectF,
        data: FitnessStatsShareData,
        showSecondary: Boolean,
        palette: FitnessStatsPalette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val deckRadius = 32f * s
        val deckBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface }
        val deckBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * s
            color = palette.surfaceBorder
        }
        canvas.drawRoundRect(rect, deckRadius, deckRadius, deckBg)
        canvas.drawRoundRect(rect, deckRadius, deckRadius, deckBorder)

        val numFmt = NumberFormat.getIntegerInstance(Locale.getDefault())
        val colW = rect.width() / 3f
        val primaryRowBottom = if (showSecondary) rect.top + rect.height() * 0.53f else rect.bottom

        val distFormatted = context.getString(R.string.share_img_dist_km_upper_format, data.distanceMeters / 1000.0)
        val primaryCells = listOf(
            context.getString(R.string.stats_metric_steps) to numFmt.format(data.steps),
            context.getString(R.string.stats_metric_distance) to distFormatted,
            context.getString(R.string.stats_metric_calories) to context.getString(
                R.string.share_img_calories_kcal_upper_format,
                numFmt.format(data.caloriesKcal)
            )
        )

        primaryCells.forEachIndexed { idx, (label, value) ->
            val cellRect = RectF(
                rect.left + idx * colW,
                rect.top,
                rect.left + (idx + 1) * colW,
                primaryRowBottom
            )
            drawMetricCell(
                canvas = canvas,
                rect = cellRect,
                label = label,
                value = value,
                accentValue = idx == 0,
                isPrimary = true,
                palette = palette,
                displayFont = displayFont,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        }

        if (showSecondary) {
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.surfaceBorder
                strokeWidth = 1.5f * s
            }
            canvas.drawLine(
                rect.left + 28f * s,
                primaryRowBottom,
                rect.right - 28f * s,
                primaryRowBottom,
                dividerPaint
            )

            val secondaryCells = listOf(
                context.getString(R.string.stats_metric_active_min_full) to context.getString(
                    R.string.stats_minutes_format,
                    data.activeMinutes
                ).uppercase(Locale.getDefault()),
                context.getString(R.string.stats_metric_workouts) to "${data.workoutsCount}",
                if (data.activeStreakDays > 0) {
                    context.getString(R.string.share_img_streak) to context.getString(
                        R.string.share_img_days_upper_format,
                        data.activeStreakDays
                    )
                } else if (data.avgPaceSecPerKm > 0) {
                    context.getString(R.string.gps_avg_pace_label) to context.getString(
                        R.string.share_img_pace_km_upper_format,
                        TimeFormatter.formatPace(data.avgPaceSecPerKm)
                    )
                } else {
                    context.getString(R.string.share_img_tier) to data.fitnessTier
                }
            )
            secondaryCells.forEachIndexed { idx, (label, value) ->
                val cellRect = RectF(
                    rect.left + idx * colW,
                    primaryRowBottom,
                    rect.left + (idx + 1) * colW,
                    rect.bottom
                )
                drawMetricCell(
                    canvas = canvas,
                    rect = cellRect,
                    label = label,
                    value = value,
                    accentValue = false,
                    isPrimary = false,
                    palette = palette,
                    displayFont = displayFont,
                    bodyBoldFont = bodyBoldFont,
                    s = s
                )
            }
        }
    }

    private fun drawActivityRing(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        strokeWidth: Float,
        progress: Float,
        ringColor: Int
    ) {
        val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = adjustAlpha(ringColor, 0.20f)
        }
        canvas.drawOval(oval, trackPaint)

        val sweep = (progress.coerceIn(0f, 1f) * 360f).coerceAtLeast(10f)
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            color = ringColor
        }
        canvas.drawArc(oval, -90f, sweep, false, arcPaint)
    }

    private fun drawLegendItem(
        canvas: Canvas,
        x: Float,
        y: Float,
        dotColor: Int,
        label: String,
        bodyFont: Typeface,
        s: Float
    ) {
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor }
        canvas.drawCircle(x + 7f * s, y - 6f * s, 6f * s, dotPaint)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 20f * s
            color = dotColor
        }
        canvas.drawText(label, x + 22f * s, y, textPaint)
    }

    private fun drawMetricCell(
        canvas: Canvas,
        rect: RectF,
        label: String,
        value: String,
        accentValue: Boolean,
        isPrimary: Boolean,
        palette: FitnessStatsPalette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = (if (isPrimary) 20f else 17f) * s
            letterSpacing = 0.08f
            color = palette.secondaryText
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = (if (isPrimary) 64f else 46f) * s
            letterSpacing = 0.02f
            color = if (accentValue) palette.accent else palette.primaryText
        }
        val maxValWidth = (rect.width() - 36f * s).coerceAtLeast(36f * s)
        fitTextSizeToWidth(
            paint = valuePaint,
            text = value,
            maxWidth = maxValWidth,
            minSizePx = (if (isPrimary) 30f else 22f) * s
        )
        val cx = rect.centerX()
        val cy = rect.centerY()
        val labelW = labelPaint.measureText(label)
        val clippedValue = ellipsizeText(value, valuePaint, maxValWidth)
        val valueW = valuePaint.measureText(clippedValue)

        canvas.drawText(
            label,
            cx - labelW / 2f,
            cy - (if (isPrimary) 18f else 10f) * s,
            labelPaint
        )
        canvas.drawText(
            clippedValue,
            cx - valueW / 2f,
            cy + (if (isPrimary) 40f else 32f) * s,
            valuePaint
        )
    }
}
