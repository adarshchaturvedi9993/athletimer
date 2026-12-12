package com.luckydev.athletimer.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.luckydev.athletimer.R
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.adjustAlpha
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.ellipsizeText
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.fitTextSizeToWidth
import com.luckydev.athletimer.util.TimeFormatter
import kotlin.math.min

internal object RunHighlightTrackAndDeckLayout {

    fun drawSprintTrackVisual(
        context: Context,
        canvas: Canvas,
        rect: RectF,
        data: HighlightShareData,
        palette: HighlightRenderPalette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        if (!palette.isTransparentSticker) {
            RunHighlightMapStage.drawTacticalTopoBackdrop(canvas, rect, palette, s)
        }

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

        val centerNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 96f * s
            textAlign = Paint.Align.CENTER
            color = palette.primaryText
            if (palette.isTransparentSticker) {
                setShadowLayer(12f * s, 0f, 3f * s, ShareImagePalette.ShadowTextSticker)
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
        canvas.drawText(
            context.getString(R.string.share_img_official_track_chronograph),
            rect.centerX(),
            rect.centerY() + 62f * s,
            subPaint
        )
    }

    fun drawTelemetryDeck(
        context: Context,
        canvas: Canvas,
        rect: RectF,
        data: HighlightShareData,
        config: HighlightShareConfig,
        palette: HighlightRenderPalette,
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
        val heroLabel = if (isGps) {
            context.getString(
                R.string.share_img_distance_detail_format,
                TimeFormatter.formatCentimeterDistance(data.effectiveDistanceCm)
            )
        } else {
            context.getString(R.string.share_img_official_time)
        }

        val secondaryRow1Left = if (isGps) {
            context.getString(R.string.share_img_moving_time) to TimeFormatter.formatDurationCompact(data.elapsedTimeMs)
        } else {
            context.getString(R.string.share_img_event) to data.modeBadgeLabel(context)
        }
        val secondaryRow1Right = if (isGps) {
            context.getString(R.string.gps_avg_pace_label) to context.getString(
                R.string.share_img_pace_km_format,
                TimeFormatter.formatPace(data.avgPaceSecPerKm)
            )
        } else {
            val mps = if (data.elapsedTimeMs > 0L) (data.distanceMeters * 1000.0 / data.elapsedTimeMs) else 0.0
            context.getString(R.string.share_img_avg_speed) to context.getString(
                R.string.pro_speed_mps_format,
                mps
            )
        }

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

        val shadowColor = ShareImagePalette.ShadowTextStrong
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

        val rightLabelPaint = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        val rX = rect.right - innerPad
        canvas.drawText(secondaryRow1Left.first, rX, rect.top + topRowH * 0.25f, rightLabelPaint)
        canvas.drawText(secondaryRow1Left.second, rX, rect.top + topRowH * 0.45f, subValuePaint)

        canvas.drawText(secondaryRow1Right.first, rX, rect.top + topRowH * 0.67f, rightLabelPaint)
        canvas.drawText(secondaryRow1Right.second, rX, rect.top + topRowH * 0.87f, subValuePaint)

        if (config.showSecondaryMetrics) {
            val rowTop = rect.top + topRowH + 16f * s
            val rowH = (rect.bottom - rowTop).coerceAtLeast(80f * s)
            val gap = 14f * s
            val tileW = (rect.width() - gap * 2f) / 3f

            val tiles = if (isGps) {
                listOf(
                    context.getString(R.string.stats_metric_elevation) to context.getString(
                        R.string.widget_preview_elev_plus_m_format,
                        data.elevationGainMeters
                    ),
                    context.getString(R.string.stats_metric_top_speed) to TimeFormatter.formatSpeedKmh(data.topSpeedKmh),
                    if (data.cadenceSpm > 0) {
                        context.getString(R.string.gps_cadence_label) to context.getString(
                            R.string.stats_spm_format,
                            data.cadenceSpm
                        )
                    } else if (data.caloriesKcal > 0) {
                        context.getString(R.string.gps_calories_label) to context.getString(
                            R.string.history_calories_format,
                            data.caloriesKcal
                        )
                    } else {
                        context.getString(R.string.stats_metric_steps) to if (data.stepsCount > 0) {
                            "${data.stepsCount}"
                        } else {
                            context.getString(R.string.dash_placeholder)
                        }
                    }
                )
            } else {
                val trackPaceSecPerKm = if (data.distanceMeters > 0 && data.elapsedTimeMs > 0L) {
                    ((data.elapsedTimeMs / 1000.0) * (1000.0 / data.distanceMeters)).toInt().coerceIn(45, 3599)
                } else {
                    0
                }
                val middleTile = when {
                    data.caloriesKcal > 0 -> context.getString(R.string.gps_calories_label) to context.getString(
                        R.string.history_calories_format,
                        data.caloriesKcal
                    )
                    trackPaceSecPerKm > 0 -> context.getString(R.string.share_img_est_pace) to context.getString(
                        R.string.share_img_pace_km_format,
                        TimeFormatter.formatPace(trackPaceSecPerKm)
                    )
                    else -> context.getString(R.string.share_img_mode) to context.getString(R.string.share_img_track)
                }
                listOf(
                    context.getString(R.string.gps_distance_label) to data.distance.code,
                    middleTile,
                    context.getString(R.string.share_img_date) to TimeFormatter.formatDateUpper(data.timestampMs)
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
}
