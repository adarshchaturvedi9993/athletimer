package com.luckydev.athletimer.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.FitnessDashboardUiModel
import com.luckydev.athletimer.health.DailyFitnessBucket
import com.luckydev.athletimer.health.StatsTimeframe
import com.luckydev.athletimer.util.AthletimerLog
import com.luckydev.athletimer.util.TimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class FitnessStatsShareData(
    val timeframe: StatsTimeframe,
    val isHealthConnectLive: Boolean,
    val steps: Long,
    val distanceMeters: Long,
    val caloriesKcal: Int,
    val activeMinutes: Int,
    val workoutsCount: Int,
    val elevationGainMeters: Int,
    val stepsGoalProgress: Float,
    val distanceGoalProgress: Float,
    val caloriesGoalProgress: Float,
    val activeMinutesGoalProgress: Float,
    val avgPaceSecPerKm: Int,
    val peakSpeedKmh: Float,
    val activeStreakDays: Int,
    val estimatedVo2Max: Int,
    val fitnessTier: String,
    val chartBuckets: List<DailyFitnessBucket>,
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun defaultHeadline(): String = when (timeframe) {
        StatsTimeframe.TODAY -> "DAILY FITNESS SNAPSHOT"
        StatsTimeframe.WEEK_7D -> "7-DAY TRAINING PULSE"
        StatsTimeframe.MONTH_30D -> "30-DAY FITNESS REPORT"
    }

    companion object {
        fun fromDashboard(
            timeframe: StatsTimeframe,
            dashboard: FitnessDashboardUiModel,
            nowMs: Long = System.currentTimeMillis()
        ): FitnessStatsShareData {
            return FitnessStatsShareData(
                timeframe = timeframe,
                isHealthConnectLive = dashboard.isHealthConnectLive,
                steps = dashboard.periodSteps,
                distanceMeters = dashboard.periodDistanceMeters,
                caloriesKcal = dashboard.periodCaloriesKcal,
                activeMinutes = dashboard.periodActiveMinutes,
                workoutsCount = dashboard.periodWorkoutsCount,
                elevationGainMeters = dashboard.periodElevationGainMeters,
                stepsGoalProgress = dashboard.stepsGoalProgress,
                distanceGoalProgress = dashboard.distanceGoalProgress,
                caloriesGoalProgress = dashboard.caloriesGoalProgress,
                activeMinutesGoalProgress = dashboard.activeMinutesGoalProgress,
                avgPaceSecPerKm = dashboard.avgPaceSecPerKm,
                peakSpeedKmh = dashboard.peakSpeedKmh,
                activeStreakDays = dashboard.activeStreakDays,
                estimatedVo2Max = dashboard.analyticsSummary.estimatedVo2Max,
                fitnessTier = dashboard.analyticsSummary.fitnessTier,
                chartBuckets = dashboard.chartBuckets,
                timestampMs = nowMs
            )
        }
    }
}

fun buildFitnessStatsShareCaption(
    data: FitnessStatsShareData,
    headline: String
): String {
    val cleanTitle = headline.trim().ifEmpty { data.defaultHeadline() }
    val numFmt = NumberFormat.getIntegerInstance(Locale.US)
    val distKm = String.format(Locale.US, "%.2f km", data.distanceMeters / 1000.0)
    return buildString {
        append(cleanTitle)
        append(" (")
        append(data.timeframe.label)
        append(")\n")
        append(numFmt.format(data.steps))
        append(" steps · ")
        append(distKm)
        append(" · ")
        append(numFmt.format(data.caloriesKcal))
        append(" kcal · ")
        append(data.activeMinutes)
        append(" active min")
        if (data.activeStreakDays > 0) {
            append(" · ")
            append(data.activeStreakDays)
            append("d streak")
        }
        append("\nTracked on Android with Athletimer")
        if (data.isHealthConnectLive) {
            append(" · Synced with Health Connect")
        }
        append("\n#Athletimer #FitnessStats #RunWithAthletimer")
    }
}

object FitnessStatsHighlightRenderer {

    private data class Palette(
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

    private fun paletteFor(theme: HighlightCardTheme): Palette = when (theme) {
        HighlightCardTheme.SATELLITE_CRIMSON -> Palette(
            bgTop = Color.parseColor("#13070B"),
            bgBottom = Color.parseColor("#1F0A11"),
            surface = Color.parseColor("#D91D0B12"),
            surfaceBorder = Color.parseColor("#66FB7185"),
            primaryText = Color.parseColor("#FFF8F4"),
            secondaryText = Color.parseColor("#E6C6CE"),
            accent = Color.parseColor("#FB7185"),
            accentSecondary = Color.parseColor("#FDA4AF"),
            ringSteps = Color.parseColor("#FB7185"),
            ringDistance = Color.parseColor("#38BDF8"),
            ringCalories = Color.parseColor("#FBBF24"),
            badgeTextOnAccent = Color.parseColor("#140408")
        )
        HighlightCardTheme.DRONE_MONO -> Palette(
            bgTop = Color.parseColor("#0B0B0E"),
            bgBottom = Color.parseColor("#15151A"),
            surface = Color.parseColor("#DC15151A"),
            surfaceBorder = Color.parseColor("#4DFFFFFF"),
            primaryText = Color.parseColor("#FAFAFA"),
            secondaryText = Color.parseColor("#B8B8C2"),
            accent = Color.parseColor("#FFFFFF"),
            accentSecondary = Color.parseColor("#F43F5E"),
            ringSteps = Color.parseColor("#FFFFFF"),
            ringDistance = Color.parseColor("#38BDF8"),
            ringCalories = Color.parseColor("#F43F5E"),
            badgeTextOnAccent = Color.parseColor("#09090B")
        )
        HighlightCardTheme.EDITORIAL_CREAM -> Palette(
            bgTop = Color.parseColor("#FBF8F3"),
            bgBottom = Color.parseColor("#F1E9DD"),
            surface = Color.parseColor("#F5FFFFFF"),
            surfaceBorder = Color.parseColor("#447A162E"),
            primaryText = Color.parseColor("#2D0A14"),
            secondaryText = Color.parseColor("#6E4B55"),
            accent = Color.parseColor("#881337"),
            accentSecondary = Color.parseColor("#BE123C"),
            ringSteps = Color.parseColor("#881337"),
            ringDistance = Color.parseColor("#0284C7"),
            ringCalories = Color.parseColor("#D97706"),
            badgeTextOnAccent = Color.parseColor("#FFF8F4")
        )
        HighlightCardTheme.TRANSPARENT_STICKER -> Palette(
            bgTop = Color.TRANSPARENT,
            bgBottom = Color.TRANSPARENT,
            surface = Color.parseColor("#9E12060B"),
            surfaceBorder = Color.parseColor("#66FFFFFF"),
            primaryText = Color.parseColor("#FFFFFF"),
            secondaryText = Color.parseColor("#FFE4E8"),
            accent = Color.parseColor("#FB7185"),
            accentSecondary = Color.parseColor("#FBBF24"),
            ringSteps = Color.parseColor("#FB7185"),
            ringDistance = Color.parseColor("#38BDF8"),
            ringCalories = Color.parseColor("#FBBF24"),
            badgeTextOnAccent = Color.parseColor("#140408"),
            isTransparentSticker = true
        )
    }

    fun render(
        context: Context,
        data: FitnessStatsShareData,
        config: HighlightShareConfig,
        scaleFactor: Float = 1f
    ): Bitmap {
        val ratio = config.aspectRatio
        val width = (ratio.widthPx * scaleFactor).toInt().coerceAtLeast(360)
        val height = (ratio.heightPx * scaleFactor).toInt().coerceAtLeast(360)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val displayFont = loadFontSafe(context, R.font.bebas_neue, Typeface.DEFAULT_BOLD)
        val bodyFont = loadFontSafe(context, R.font.inter, Typeface.DEFAULT)
        val bodyBoldFont = Typeface.create(bodyFont, Typeface.BOLD)
        val palette = paletteFor(config.theme)

        val s = width / 1080f
        val pad = 64f * s

        if (!palette.isTransparentSticker) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    palette.bgTop, palette.bgBottom,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.85f, height * 0.14f, width * 0.72f,
                    intArrayOf(adjustAlpha(palette.accent, 0.16f), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), auraPaint)
        } else {
            canvas.drawColor(Color.TRANSPARENT)
        }

        // Top Header Strip
        val headerY = when (ratio) {
            HighlightAspectRatio.STORY_9_16 -> 84f * s
            HighlightAspectRatio.FEED_4_5 -> 62f * s
            HighlightAspectRatio.SQUARE_1_1 -> 52f * s
        }
        drawTopHeader(
            canvas = canvas,
            data = data,
            palette = palette,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            left = pad,
            right = width - pad,
            top = headerY,
            s = s
        )

        // Editable Headline
        val headlineTop = headerY + 76f * s
        val headlineText = config.headline.trim().ifEmpty { data.defaultHeadline() }.uppercase()
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = (if (ratio == HighlightAspectRatio.SQUARE_1_1) 64f else 74f) * s
            letterSpacing = 0.04f
            color = palette.primaryText
            if (palette.isTransparentSticker) {
                setShadowLayer(10f * s, 0f, 3f * s, Color.parseColor("#B0000000"))
            }
        }
        val clippedHeadline = ellipsizeText(headlineText, headlinePaint, width - pad * 2f)
        canvas.drawText(clippedHeadline, pad, headlineTop + 56f * s, headlinePaint)

        // Vertical Layout Budget
        val footerHeight = if (config.showPromoFooter) 96f * s else 24f * s
        val footerTop = height - pad * 0.65f - footerHeight
        val statsRowsHeight = if (config.showSecondaryMetrics) {
            when (ratio) {
                HighlightAspectRatio.STORY_9_16 -> 390f * s
                HighlightAspectRatio.FEED_4_5 -> 325f * s
                HighlightAspectRatio.SQUARE_1_1 -> 285f * s
            }
        } else {
            when (ratio) {
                HighlightAspectRatio.STORY_9_16 -> 225f * s
                HighlightAspectRatio.FEED_4_5 -> 200f * s
                HighlightAspectRatio.SQUARE_1_1 -> 185f * s
            }
        }
        val statsTop = footerTop - 24f * s - statsRowsHeight
        val stageTop = headlineTop + 86f * s
        val stageBottom = (statsTop - 26f * s).coerceAtLeast(stageTop + 260f * s)
        val stageRect = RectF(pad, stageTop, width - pad, stageBottom)

        // Fitness Hero Stage: Activity Rings + 7-Day Trend Bars
        drawFitnessStage(
            canvas = canvas,
            rect = stageRect,
            data = data,
            showVisualStage = config.showRouteProfile,
            palette = palette,
            displayFont = displayFont,
            bodyFont = bodyFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )

        // Telemetry Deck
        val statsRect = RectF(pad, statsTop, width - pad, footerTop - 24f * s)
        drawStatsDeck(
            canvas = canvas,
            rect = statsRect,
            data = data,
            showSecondary = config.showSecondaryMetrics,
            palette = palette,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )

        // Promo Footer
        if (config.showPromoFooter) {
            drawPromoFooter(
                canvas = canvas,
                left = pad,
                right = width - pad,
                top = footerTop,
                bottom = height - pad * 0.55f,
                data = data,
                palette = palette,
                displayFont = displayFont,
                bodyFont = bodyFont,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        }

        return bitmap
    }

    private fun drawTopHeader(
        canvas: Canvas,
        data: FitnessStatsShareData,
        palette: Palette,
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

    private fun drawFitnessStage(
        canvas: Canvas,
        rect: RectF,
        data: FitnessStatsShareData,
        showVisualStage: Boolean,
        palette: Palette,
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
        val numFmt = NumberFormat.getIntegerInstance(Locale.US)

        if (showVisualStage) {
            // Left: Concentric Activity Rings; Right: Daily Steps Trend Chart or Tier Summary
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

            // Right side: Weekly trend bars + ring legend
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
                ellipsizeText(barsTitle, barsTitlePaint, rightEndX - rightStartX),
                rightStartX,
                rect.top + innerPad + 20f * s,
                barsTitlePaint
            )

            // Draw mini legend pills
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

            // Mini bars below legend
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
            // Typography-focused stage when rings/bars toggle is off
            val centerHeroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = 128f * s
                textAlign = Paint.Align.CENTER
                color = palette.primaryText
            }
            val heroVal = "${numFmt.format(data.steps)} STEPS"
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

    private fun drawStatsDeck(
        canvas: Canvas,
        rect: RectF,
        data: FitnessStatsShareData,
        showSecondary: Boolean,
        palette: Palette,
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

    private fun drawMetricCell(
        canvas: Canvas,
        rect: RectF,
        label: String,
        value: String,
        accentValue: Boolean,
        isPrimary: Boolean,
        palette: Palette,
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

    private fun drawPromoFooter(
        canvas: Canvas,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        data: FitnessStatsShareData,
        palette: Palette,
        displayFont: Typeface,
        bodyFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val cy = (top + bottom) / 2f
        val markSize = 46f * s
        val markRect = RectF(left, cy - markSize / 2f, left + markSize, cy + markSize / 2f)
        val markBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
        canvas.drawRoundRect(markRect, 12f * s, 12f * s, markBg)

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = markRect.centerX(),
            cy = markRect.centerY(),
            sizePx = markSize * 0.78f,
            accentColor = palette.badgeTextOnAccent,
            secondaryColor = adjustAlpha(palette.badgeTextOnAccent, 0.78f),
            handColor = palette.badgeTextOnAccent
        )

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 36f * s
            letterSpacing = 0.06f
            color = palette.primaryText
        }
        canvas.drawText("ATHLETIMER", markRect.right + 16f * s, cy + 4f * s, brandPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 18f * s
            color = palette.secondaryText
        }
        val subText = if (data.isHealthConnectLive) "HEALTH CONNECT & FITNESS TELEMETRY" else "COMPLETE FITNESS & RUN TRACKER"
        canvas.drawText(subText, markRect.right + 16f * s, cy + 26f * s, subPaint)

        val ctaText = "ANDROID APP"
        val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 18f * s
            letterSpacing = 0.06f
            color = palette.accent
        }
        val ctaW = ctaPaint.measureText(ctaText)
        canvas.drawText(ctaText, right - ctaW, cy + 6f * s, ctaPaint)
    }

    private fun fitTextSizeToWidth(
        paint: Paint,
        text: String,
        maxWidth: Float,
        minSizePx: Float
    ) {
        while (paint.textSize > minSizePx && paint.measureText(text) > maxWidth) {
            paint.textSize = (paint.textSize - 2f).coerceAtLeast(minSizePx)
        }
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "..."
        var end = text.length
        while (end > 0 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return if (end <= 0) "" else text.substring(0, end) + ellipsis
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun loadFontSafe(context: Context, fontRes: Int, fallback: Typeface): Typeface {
        return try {
            ResourcesCompat.getFont(context, fontRes) ?: fallback
        } catch (t: Throwable) {
            AthletimerLog.w("FitnessStatsRenderer", "Failed loading fontRes=$fontRes; using fallback", t)
            fallback
        }
    }
}
