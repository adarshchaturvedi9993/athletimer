package com.example.share

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.util.TimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

internal fun drawFitnessTopHeader(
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
    val modeText = "ATHLETIMER · ${data.timeframe.label}"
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
        val badgeText = "HEALTH CONNECT LIVE"
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 26f * s
            letterSpacing = 0.05f
            color = Color.parseColor("#34D399")
        }
        val badgeW = badgeTextPaint.measureText(badgeText) + 34f * s
        val badgeRect = RectF(right - badgeW, top, right, top + pillH)
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A34D399")
        }
        val badgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * s
            color = Color.parseColor("#34D399")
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
            val clippedDate = ellipsizeHighlightText(dateText, datePaint, maxDateW)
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

internal fun drawFitnessStage(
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
        val clipPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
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
                intArrayOf(adjustHighlightAlpha(palette.accent, 0.14f), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glowPaint)
    }

    val innerPad = 34f * s
    val numFmt = NumberFormat.getIntegerInstance(Locale.US)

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
        val pctText = "$pct%"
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
        val barsTitle = if (data.chartBuckets.isNotEmpty()) "ACTIVITY TREND (STEPS)" else data.fitnessTier
        canvas.drawText(
            ellipsizeHighlightText(barsTitle, barsTitlePaint, rightEndX - rightStartX),
            rightStartX,
            rect.top + innerPad + 20f * s,
            barsTitlePaint
        )

        val legendY = rect.top + innerPad + 54f * s
        drawLegendItem(canvas, rightStartX, legendY, palette.ringSteps, "STEPS ${numFmt.format(data.steps)}", bodyFont, s)
        drawLegendItem(
            canvas,
            rightStartX,
            legendY + 28f * s,
            palette.ringDistance,
            "DIST ${String.format(Locale.US, "%.2f km", data.distanceMeters / 1000.0)}",
            bodyFont,
            s
        )
        drawLegendItem(
            canvas,
            rightStartX,
            legendY + 56f * s,
            palette.ringCalories,
            "BURN ${numFmt.format(data.caloriesKcal)} kcal",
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
                    adjustHighlightAlpha(palette.accent, 0.35f),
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
        val heroVal = "${numFmt.format(data.steps)} STEPS"
        fitHighlightTextSizeToWidth(centerHeroPaint, heroVal, rect.width() - innerPad * 2f, minSizePx = 42f * s)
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
        color = adjustHighlightAlpha(ringColor, 0.20f)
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

internal fun drawFitnessStatsDeck(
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

    val numFmt = NumberFormat.getIntegerInstance(Locale.US)
    val colW = rect.width() / 3f
    val primaryRowBottom = if (showSecondary) rect.top + rect.height() * 0.53f else rect.bottom

    val distFormatted = String.format(Locale.US, "%.2f KM", data.distanceMeters / 1000.0)
    val primaryCells = listOf(
        "STEPS" to numFmt.format(data.steps),
        "DISTANCE" to distFormatted,
        "CALORIES" to "${numFmt.format(data.caloriesKcal)} KCAL"
    )

    primaryCells.forEachIndexed { idx, (label, value) ->
        val cellRect = RectF(
            rect.left + idx * colW,
            rect.top,
            rect.left + (idx + 1) * colW,
            primaryRowBottom
        )
        drawFitnessMetricCell(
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
            "ACTIVE MIN" to "${data.activeMinutes} MIN",
            "WORKOUTS" to "${data.workoutsCount}",
            if (data.activeStreakDays > 0) "STREAK" to "${data.activeStreakDays} DAYS"
            else if (data.avgPaceSecPerKm > 0) "AVG PACE" to "${TimeFormatter.formatPace(data.avgPaceSecPerKm)}/KM"
            else "TIER" to data.fitnessTier
        )
        secondaryCells.forEachIndexed { idx, (label, value) ->
            val cellRect = RectF(
                rect.left + idx * colW,
                primaryRowBottom,
                rect.left + (idx + 1) * colW,
                rect.bottom
            )
            drawFitnessMetricCell(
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

private fun drawFitnessMetricCell(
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
    fitHighlightTextSizeToWidth(
        paint = valuePaint,
        text = value,
        maxWidth = maxValWidth,
        minSizePx = (if (isPrimary) 30f else 22f) * s
    )
    val cx = rect.centerX()
    val cy = rect.centerY()
    val labelW = labelPaint.measureText(label)
    val clippedValue = ellipsizeHighlightText(value, valuePaint, maxValWidth)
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
