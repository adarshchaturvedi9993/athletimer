package com.luckydev.athletimer.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.util.AthletimerLog
import com.luckydev.athletimer.util.TimeFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

internal object TemplateBrandColors {
    val BRAND_CRIMSON = Color.parseColor("#D93848")
    val BRAND_BURGUNDY = Color.parseColor("#7D1628")
    val BRAND_BURGUNDY_DARK = Color.parseColor("#14070B")
    val BRAND_BURGUNDY_MID = Color.parseColor("#240B14")
    val BRAND_BURGUNDY_GLASS = Color.parseColor("#B814070B")
    val BRAND_ROSE = Color.parseColor("#E85C75")
    val BRAND_CHAMPAGNE = Color.parseColor("#F3E5CF")
    val BRAND_CHAMPAGNE_MUTED = Color.parseColor("#D8C3B0")
    val BRAND_GREEN = Color.parseColor("#22C55E")
    val SHADOW_DARK = Color.parseColor("#B5000000")
}

internal data class FormattedRunMetrics(
    val distance: String,
    val pace: String,
    val time: String,
    val elevGain: String,
    val calories: String,
    val maxMetricLabel: String,
    val maxMetricValue: String,
    val headline: String,
    val startTime24h: String,
    val weekday: String,
    val shortDate: String,
    val upperDate: String,
    val locationTitle: String,
    val locationSubtitle: String
)

internal object TemplateDrawingUtils {

    fun formatMetrics(
        data: HighlightShareData,
        config: HighlightShareConfig
    ): FormattedRunMetrics {
        val isGps = data.distance.isGpsTracked && data.effectiveDistanceCm > 0L
        val distStr = if (isGps) {
            String.format(Locale.US, "%.2f km", data.distanceMeters / 1000.0)
        } else {
            "${data.distanceMeters} m"
        }
        val effectivePaceSec = when {
            data.avgPaceSecPerKm > 0 -> data.avgPaceSecPerKm
            data.distanceMeters > 0 && data.elapsedTimeMs > 0L ->
                ((data.elapsedTimeMs / 1000.0) * (1000.0 / data.distanceMeters)).toInt().coerceIn(30, 3599)
            else -> 0
        }
        val paceStr = if (effectivePaceSec > 0) "${TimeFormatter.formatPace(effectivePaceSec)} /km" else "--:--"
        val timeStr = formatFriendlyDuration(data.elapsedTimeMs)
        val elevStr = if (isGps) "${data.elevationGainMeters} m" else data.distance.code
        val estCal = if (data.caloriesKcal > 0) {
            data.caloriesKcal
        } else {
            ((data.distanceMeters / 1000.0) * 65.0).toInt().coerceAtLeast(8)
        }
        val calStr = "$estCal Cal"
        val maxAlt = data.routePoints.maxOfOrNull { it.altitudeMeters }?.toInt() ?: 0
        val (maxLbl, maxVal) = when {
            maxAlt > 10 -> "Max Elev" to "$maxAlt m"
            data.topSpeedKmh > 0.5f -> "Top Speed" to TimeFormatter.formatSpeedKmh(data.topSpeedKmh)
            data.cadenceSpm > 0 -> "Cadence" to "${data.cadenceSpm} spm"
            else -> "Effort" to "PRO TRACK"
        }

        val startTs = (data.timestampMs - data.elapsedTimeMs).coerceAtLeast(0L)
        val start24 = SimpleDateFormat("HH:mm", Locale.US).format(Date(startTs))
        val weekday = SimpleDateFormat("EEEE", Locale.US).format(Date(data.timestampMs)).uppercase(Locale.US)
        val shortDate = SimpleDateFormat("d MMM", Locale.US).format(Date(data.timestampMs)).uppercase(Locale.US)
        val upperDate = SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(data.timestampMs)).uppercase(Locale.US)

        val locTitle = config.locationTitle.trim().ifEmpty {
            when {
                data.hasGpsRoute -> {
                    val c = data.routePoints.first()
                    String.format(Locale.US, "%.2f°, %.2f°", c.latitude, c.longitude)
                }
                else -> "${data.distance.code} TRACK"
            }
        }
        val locSub = config.locationSubtitle.trim().ifEmpty {
            if (data.distance == SprintDistance.CUSTOM && data.targetMeters > 0) {
                "TARGET ${data.targetMeters}M"
            } else {
                "GPS TELEMETRY"
            }
        }

        val cleanHeadline = config.headline.trim().ifEmpty {
            when {
                data.isPersonalBest -> "Personal Best Run"
                data.distance == SprintDistance.LONG_RUN -> "Morning Run"
                data.distance == SprintDistance.CUSTOM -> "Target ${data.targetMeters}m Run"
                else -> "${data.distance.code} Track Sprint"
            }
        }

        return FormattedRunMetrics(
            distance = distStr,
            pace = paceStr,
            time = timeStr,
            elevGain = elevStr,
            calories = calStr,
            maxMetricLabel = maxLbl,
            maxMetricValue = maxVal,
            headline = cleanHeadline,
            startTime24h = start24,
            weekday = weekday,
            shortDate = shortDate,
            upperDate = upperDate,
            locationTitle = locTitle,
            locationSubtitle = locSub
        )
    }

    fun drawAthletimerLockup(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        displayFont: Typeface,
        markSizePx: Float,
        wordmarkSizePx: Float,
        primaryColor: Int,
        accentColor: Int,
        secondaryColor: Int,
        shadow: Boolean
    ) {
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = wordmarkSizePx
            letterSpacing = 0.09f
            color = primaryColor
            if (shadow) setShadowLayer(wordmarkSizePx * 0.20f, 0f, 3f, TemplateBrandColors.SHADOW_DARK)
        }
        val wordW = brandPaint.measureText("ATHLETIMER")
        val gap = markSizePx * 0.28f
        val totalW = markSizePx + gap + wordW
        val startX = cx - totalW * 0.5f

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = startX + markSizePx * 0.5f,
            cy = cy - wordmarkSizePx * 0.34f,
            sizePx = markSizePx,
            accentColor = accentColor,
            secondaryColor = secondaryColor,
            handColor = primaryColor,
            shadow = shadow
        )
        canvas.drawText("ATHLETIMER", startX + markSizePx + gap, cy, brandPaint)
    }

    fun drawVerticalMetricColumn(
        canvas: Canvas,
        cx: Float,
        startY: Float,
        metrics: FormattedRunMetrics,
        showBrand: Boolean,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        var y = startY
        if (showBrand) {
            drawAthletimerLockup(
                canvas = canvas,
                cx = cx,
                cy = y,
                displayFont = displayFont,
                markSizePx = 46f * s,
                wordmarkSizePx = 48f * s,
                primaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                accentColor = TemplateBrandColors.BRAND_ROSE,
                secondaryColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                shadow = true
            )
            y += 98f * s
        }
        val stack = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "TIME" to metrics.time,
            "ELEV GAIN" to metrics.elevGain,
            "CALORIES" to metrics.calories,
            metrics.maxMetricLabel.uppercase(Locale.US) to metrics.maxMetricValue
        )
        stack.forEachIndexed { idx, (lbl, v) ->
            drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = v,
                x = cx,
                y = y + idx * 144f * s,
                labelSize = 21f * s,
                valueSize = 68f * s,
                labelColor = TemplateBrandColors.BRAND_ROSE,
                valueColor = TemplateBrandColors.BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }
    }

    fun drawDottedReceiptTable(
        canvas: Canvas,
        left: Float,
        right: Float,
        startY: Float,
        rowGap: Float,
        metrics: FormattedRunMetrics,
        displayFont: Typeface,
        @Suppress("UNUSED_PARAMETER") bodyFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val rows = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "TIME" to metrics.time,
            "ELEV GAIN" to metrics.elevGain,
            "CALORIES" to metrics.calories,
            metrics.maxMetricLabel.uppercase(Locale.US) to metrics.maxMetricValue
        )
        val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 23f * s
            letterSpacing = 0.06f
            color = TemplateBrandColors.BRAND_ROSE
            setShadowLayer(6f * s, 0f, 1.5f * s, TemplateBrandColors.SHADOW_DARK)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 36f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.RIGHT
            color = TemplateBrandColors.BRAND_CHAMPAGNE
            setShadowLayer(6f * s, 0f, 1.5f * s, TemplateBrandColors.SHADOW_DARK)
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A6E85C75")
            strokeWidth = 2.6f * s
            strokeCap = Paint.Cap.ROUND
            pathEffect = DashPathEffect(floatArrayOf(2.5f * s, 10f * s), 0f)
        }
        rows.forEachIndexed { idx, (k, v) ->
            val y = startY + idx * rowGap
            val kw = keyPaint.measureText(k)
            val vw = valPaint.measureText(v)
            canvas.drawText(k, left, y, keyPaint)
            canvas.drawText(v, right, y + 3f * s, valPaint)
            val dStart = left + kw + 14f * s
            val dEnd = right - vw - 14f * s
            if (dEnd > dStart + 12f * s) {
                canvas.drawLine(dStart, y - 3f * s, dEnd, y - 3f * s, dotPaint)
            }
        }
    }

    fun drawChronographReplayEmblem(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float
    ) {
        val radius = 38f * s
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TemplateBrandColors.BRAND_BURGUNDY_GLASS }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.2f * s
            color = TemplateBrandColors.BRAND_ROSE
        }
        val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, strokePaint)
        canvas.drawArc(
            arcRect,
            -90f,
            245f,
            false,
            Paint(strokePaint).apply {
                color = TemplateBrandColors.BRAND_CHAMPAGNE
                strokeCap = Paint.Cap.ROUND
            }
        )
        val tri = Path().apply {
            moveTo(cx - 9f * s, cy - 13f * s)
            lineTo(cx + 15f * s, cy)
            lineTo(cx - 9f * s, cy + 13f * s)
            close()
        }
        canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TemplateBrandColors.BRAND_CHAMPAGNE })
    }

    fun drawLightningBoltIcon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        sizePx: Float,
        color: Int
    ) {
        val r = sizePx * 0.5f
        val path = Path().apply {
            moveTo(cx + r * 0.12f, cy - r * 0.95f)
            lineTo(cx - r * 0.62f, cy + r * 0.12f)
            lineTo(cx - r * 0.05f, cy + r * 0.12f)
            lineTo(cx - r * 0.22f, cy + r * 0.95f)
            lineTo(cx + r * 0.62f, cy - r * 0.12f)
            lineTo(cx + r * 0.05f, cy - r * 0.12f)
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    fun drawAthletimerWordmark(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        font: Typeface,
        sizePx: Float,
        color: Int,
        align: Paint.Align,
        shadow: Boolean
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            textSize = sizePx
            letterSpacing = 0.09f
            textAlign = align
            this.color = color
            if (shadow) setShadowLayer(sizePx * 0.20f, 0f, 3f, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText(text, x, y, paint)
    }

    fun drawMetricPair(
        canvas: Canvas,
        label: String,
        value: String,
        x: Float,
        y: Float,
        labelSize: Float,
        valueSize: Float,
        labelColor: Int,
        valueColor: Int,
        labelFont: Typeface,
        valueFont: Typeface,
        align: Paint.Align,
        shadow: Boolean
    ) {
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = labelFont
            textSize = labelSize
            letterSpacing = 0.08f
            textAlign = align
            color = labelColor
            if (shadow) setShadowLayer(8f, 0f, 2f, TemplateBrandColors.SHADOW_DARK)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = valueFont
            textSize = valueSize
            letterSpacing = 0.03f
            textAlign = align
            color = valueColor
            if (shadow) setShadowLayer(10f, 0f, 3f, TemplateBrandColors.SHADOW_DARK)
        }
        canvas.drawText(label, x, y - valueSize * 0.86f, lblPaint)
        canvas.drawText(value, x, y, valPaint)
    }

    fun rememberDerivedSplits(data: HighlightShareData): List<Pair<String, Int>> {
        if (data.splits.isNotEmpty()) {
            return data.splits.mapIndexed { i, split ->
                "${i + 1}" to split.paceSecPerKm
            }
        }
        val basePace = when {
            data.avgPaceSecPerKm > 0 -> data.avgPaceSecPerKm
            data.distanceMeters > 0 && data.elapsedTimeMs > 0L ->
                ((data.elapsedTimeMs / 1000.0) * (1000.0 / data.distanceMeters)).toInt().coerceIn(90, 900)
            else -> 300
        }
        val kmCount = max(2, (data.distanceMeters / 1000).coerceIn(2, 4))
        return (1..kmCount).map { idx ->
            val offset = ((idx % 2) * 2 - 1) * (10 + idx * 4)
            "$idx" to (basePace + offset).coerceIn(120, 900)
        }
    }

    fun formatFriendlyDuration(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0L -> String.format(Locale.US, "%dh %dm", hours, mins)
            mins > 0L -> String.format(Locale.US, "%dm %02ds", mins, secs)
            else -> String.format(Locale.US, "%.2fs", ms.coerceAtLeast(0L) / 1000.0)
        }
    }

    fun fitTextSizeToWidth(paint: Paint, text: String, maxWidth: Float, minSizePx: Float) {
        while (paint.textSize > minSizePx && paint.measureText(text) > maxWidth) {
            paint.textSize = (paint.textSize - 2f).coerceAtLeast(minSizePx)
        }
    }

    fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "..."
        var end = text.length
        while (end > 0 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return if (end <= 0) "" else text.substring(0, end) + ellipsis
    }

    fun loadFontSafe(context: Context, fontRes: Int, fallback: Typeface): Typeface {
        return try {
            ResourcesCompat.getFont(context, fontRes) ?: fallback
        } catch (t: Throwable) {
            AthletimerLog.w("TemplateGalleryRenderer", "Failed loading fontRes=$fontRes; using fallback", t)
            fallback
        }
    }
}
