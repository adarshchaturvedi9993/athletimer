package com.luckydev.deltarun.share

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.util.DeltaRunLog
import com.luckydev.deltarun.util.TimeFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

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
        context: Context,
        data: HighlightShareData,
        config: HighlightShareConfig
    ): FormattedRunMetrics {
        val locale = Locale.getDefault()
        val isGps = data.distance.isGpsTracked && data.effectiveDistanceCm > 0L
        val distStr = if (isGps) {
            context.getString(R.string.share_img_dist_km_format, data.distanceMeters / 1000.0)
        } else {
            context.getString(R.string.share_img_dist_m_format, data.distanceMeters)
        }
        val effectivePaceSec = when {
            data.avgPaceSecPerKm > 0 -> data.avgPaceSecPerKm
            data.distanceMeters > 0 && data.elapsedTimeMs > 0L ->
                ((data.elapsedTimeMs / 1000.0) * (1000.0 / data.distanceMeters)).toInt().coerceIn(30, 3599)
            else -> 0
        }
        val paceStr = if (effectivePaceSec > 0) {
            context.getString(R.string.share_img_pace_km_format, TimeFormatter.formatPace(effectivePaceSec))
        } else {
            context.getString(R.string.empty_pace_placeholder)
        }
        val timeStr = formatFriendlyDuration(context, data.elapsedTimeMs)
        val elevStr = if (isGps) {
            context.getString(R.string.share_img_dist_m_format, data.elevationGainMeters)
        } else {
            data.distance.code
        }
        val estCal = if (data.caloriesKcal > 0) {
            data.caloriesKcal
        } else {
            ((data.distanceMeters / 1000.0) * 65.0).toInt().coerceAtLeast(8)
        }
        val calStr = context.getString(R.string.share_img_calories_cal_format, estCal)
        val maxAlt = data.routePoints.maxOfOrNull { it.altitudeMeters }?.toInt() ?: 0
        val (maxLbl, maxVal) = when {
            maxAlt > 10 -> context.getString(R.string.share_img_metric_max_elev) to
                context.getString(R.string.share_img_dist_m_format, maxAlt)
            data.topSpeedKmh > 0.5f -> context.getString(R.string.share_img_metric_top_speed) to
                TimeFormatter.formatSpeedKmh(data.topSpeedKmh)
            data.cadenceSpm > 0 -> context.getString(R.string.share_img_metric_cadence) to
                context.getString(R.string.stats_spm_format, data.cadenceSpm)
            else -> context.getString(R.string.share_img_metric_effort) to
                context.getString(R.string.share_img_effort_pro_track)
        }

        val startTs = (data.timestampMs - data.elapsedTimeMs).coerceAtLeast(0L)
        val start24 = SimpleDateFormat("HH:mm", locale).format(Date(startTs))
        val weekday = SimpleDateFormat("EEEE", locale).format(Date(data.timestampMs)).uppercase(locale)
        val shortDate = SimpleDateFormat("d MMM", locale).format(Date(data.timestampMs)).uppercase(locale)
        val upperDate = SimpleDateFormat("d MMM yyyy", locale).format(Date(data.timestampMs)).uppercase(locale)

        val locTitle = config.locationTitle.trim().ifEmpty {
            when {
                data.hasGpsRoute -> {
                    val c = data.routePoints.first()
                    context.getString(R.string.share_img_coords_short_format, c.latitude, c.longitude)
                }
                else -> context.getString(R.string.share_img_code_track_format, data.distance.code)
            }
        }
        val locSub = config.locationSubtitle.trim().ifEmpty {
            when {
                data.distance == SprintDistance.CUSTOM && data.targetMeters > 0 ->
                    context.getString(R.string.distance_target_upper_format, data.targetMeters)
                data.distance == SprintDistance.CUSTOM && data.targetTimeSeconds > 0 ->
                    context.getString(
                        R.string.distance_custom_time_title,
                        TimeFormatter.formatDurationCompact(data.targetTimeSeconds * 1000L)
                    )
                else -> context.getString(R.string.share_img_gps_telemetry)
            }
        }

        val cleanHeadline = config.headline.trim().ifEmpty {
            when {
                data.isPersonalBest -> context.getString(R.string.share_img_headline_personal_best_run)
                data.distance == SprintDistance.LONG_RUN -> context.getString(R.string.share_preset_morning_run)
                data.distance == SprintDistance.CUSTOM && data.targetMeters > 0 ->
                    context.getString(R.string.share_img_headline_target_run_format, data.targetMeters)
                data.distance == SprintDistance.CUSTOM ->
                    context.getString(R.string.custom_run_screen_title)
                else -> context.getString(R.string.share_img_headline_track_sprint_format, data.distance.code)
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

    fun drawDeltaRunLockup(
        context: Context,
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
            if (shadow) setShadowLayer(wordmarkSizePx * 0.20f, 0f, 3f, ShareImagePalette.ShadowDark)
        }
        val wordW = brandPaint.measureText("DELTARUN")
        val gap = markSizePx * 0.28f
        val totalW = markSizePx + gap + wordW
        val startX = cx - totalW * 0.5f

        RunHighlightBitmapRenderer.drawDeltaRunChronographMark(
            context = context,
            canvas = canvas,
            cx = startX + markSizePx * 0.5f,
            cy = cy - wordmarkSizePx * 0.34f,
            sizePx = markSizePx,
            accentColor = accentColor,
            secondaryColor = secondaryColor,
            handColor = primaryColor,
            shadow = shadow
        )
        canvas.drawText("DELTARUN", startX + markSizePx + gap, cy, brandPaint)
    }

    fun drawVerticalMetricColumn(
        context: Context,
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
            drawDeltaRunLockup(
                context = context,
                canvas = canvas,
                cx = cx,
                cy = y,
                displayFont = displayFont,
                markSizePx = 46f * s,
                wordmarkSizePx = 48f * s,
                primaryColor = ShareImagePalette.BrandChampagne,
                accentColor = ShareImagePalette.BrandRose,
                secondaryColor = ShareImagePalette.BrandChampagne,
                shadow = true
            )
            y += 98f * s
        }
        val stack = listOf(
            context.getString(R.string.share_img_label_distance) to metrics.distance,
            context.getString(R.string.share_img_label_pace) to metrics.pace,
            context.getString(R.string.share_img_label_time) to metrics.time,
            context.getString(R.string.share_img_label_elev_gain) to metrics.elevGain,
            context.getString(R.string.share_img_label_calories) to metrics.calories,
            metrics.maxMetricLabel.uppercase(Locale.getDefault()) to metrics.maxMetricValue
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
                labelColor = ShareImagePalette.BrandRose,
                valueColor = ShareImagePalette.BrandChampagne,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }
    }

    fun drawDottedReceiptTable(
        context: Context,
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
            context.getString(R.string.share_img_label_distance) to metrics.distance,
            context.getString(R.string.share_img_label_pace) to metrics.pace,
            context.getString(R.string.share_img_label_time) to metrics.time,
            context.getString(R.string.share_img_label_elev_gain) to metrics.elevGain,
            context.getString(R.string.share_img_label_calories) to metrics.calories,
            metrics.maxMetricLabel.uppercase(Locale.getDefault()) to metrics.maxMetricValue
        )
        val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 23f * s
            letterSpacing = 0.06f
            color = ShareImagePalette.BrandRose
            setShadowLayer(6f * s, 0f, 1.5f * s, ShareImagePalette.ShadowDark)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 36f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.RIGHT
            color = ShareImagePalette.BrandChampagne
            setShadowLayer(6f * s, 0f, 1.5f * s, ShareImagePalette.ShadowDark)
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ShareImagePalette.DotRoseAlpha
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
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ShareImagePalette.BrandBurgundyGlass }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.2f * s
            color = ShareImagePalette.BrandRose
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
                color = ShareImagePalette.BrandChampagne
                strokeCap = Paint.Cap.ROUND
            }
        )
        val tri = Path().apply {
            moveTo(cx - 9f * s, cy - 13f * s)
            lineTo(cx + 15f * s, cy)
            lineTo(cx - 9f * s, cy + 13f * s)
            close()
        }
        canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ShareImagePalette.BrandChampagne })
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

    fun drawDeltaRunWordmark(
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
            if (shadow) setShadowLayer(sizePx * 0.20f, 0f, 3f, ShareImagePalette.ShadowDark)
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
            if (shadow) setShadowLayer(8f, 0f, 2f, ShareImagePalette.ShadowDark)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = valueFont
            textSize = valueSize
            letterSpacing = 0.03f
            textAlign = align
            color = valueColor
            if (shadow) setShadowLayer(10f, 0f, 3f, ShareImagePalette.ShadowDark)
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

    fun formatFriendlyDuration(context: Context, ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0L -> context.getString(R.string.vitals_sleep_duration_format, hours.toInt(), mins.toInt())
            mins > 0L -> context.getString(R.string.share_img_duration_ms_format, mins.toInt(), secs.toInt())
            else -> context.getString(R.string.pro_split_sec_format, ms.coerceAtLeast(0L) / 1000.0)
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
            DeltaRunLog.w("TemplateGalleryRenderer", "Failed loading fontRes=$fontRes; using fallback", t)
            fallback
        }
    }
}
