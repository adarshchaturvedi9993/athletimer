package com.luckydev.athletimer.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.map.SatelliteTileMath
import com.luckydev.athletimer.map.TileLookupResult
import com.luckydev.athletimer.util.AthletimerLog
import com.luckydev.athletimer.util.TimeFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

internal object TemplateGalleryRenderer {

    // Athletimer Brand Palette (Crimson Track + Deep Burgundy + Champagne Cream + Rose)
    private val BRAND_CRIMSON = Color.parseColor("#D93848")
    private val BRAND_BURGUNDY = Color.parseColor("#7D1628")
    private val BRAND_BURGUNDY_DARK = Color.parseColor("#14070B")
    private val BRAND_BURGUNDY_MID = Color.parseColor("#240B14")
    private val BRAND_BURGUNDY_GLASS = Color.parseColor("#B814070B")
    private val BRAND_ROSE = Color.parseColor("#E85C75")
    private val BRAND_CHAMPAGNE = Color.parseColor("#F3E5CF")
    private val BRAND_CHAMPAGNE_MUTED = Color.parseColor("#D8C3B0")
    private val BRAND_GREEN = Color.parseColor("#22C55E")
    private val SHADOW_DARK = Color.parseColor("#B5000000")

    private data class FormattedRunMetrics(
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

    fun renderTemplate(
        context: Context,
        data: HighlightShareData,
        config: HighlightShareConfig,
        style: HighlightTemplateStyle,
        tileLookup: (z: Int, x: Int, y: Int) -> TileLookupResult?,
        scaleFactor: Float = 1f
    ): Bitmap {
        val ratio = config.aspectRatio
        val width = (ratio.widthPx * scaleFactor).toInt().coerceAtLeast(240)
        val height = kotlin.math.round(width / ratio.ratio).toInt().coerceAtLeast(240)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val displayFont = loadFontSafe(context, R.font.bebas_neue, Typeface.DEFAULT_BOLD)
        val bodyFont = loadFontSafe(context, R.font.inter, Typeface.DEFAULT)
        val bodyBoldFont = Typeface.create(bodyFont, Typeface.BOLD)
        val s = width / 1080f
        val metrics = formatMetrics(data, config)

        if (style.isTransparent) {
            canvas.drawColor(Color.TRANSPARENT)
        }

        when (style) {
            HighlightTemplateStyle.LIGHT_MAP_POSTER -> drawLightMapPoster(
                canvas, width, height, data, metrics, config, tileLookup, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.DARK_FRAME_INSET_MAP -> drawDarkFrameInsetMap(
                canvas, width, height, data, metrics, config, tileLookup, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.SATELLITE_FLYOVER_POSTER -> drawSatelliteFlyoverPoster(
                canvas, width, height, data, metrics, config, tileLookup, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.LIGHT_MAP_MINIMAL_REPLAY -> drawLightMapMinimalReplay(
                canvas, width, height, data, metrics, config, tileLookup, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.STICKER_HUD_3COL -> drawStickerHud3Col(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.STICKER_HUD_6COL -> drawStickerHud6Col(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.START_TIME_PILL -> drawStartTimePill(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.LOCATION_BADGE -> drawLocationBadge(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.STAMP_TICKET -> drawStampTicket(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.VERTICAL_ROUTE_EDGE -> drawVerticalRouteEdge(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s, drawRoute = true
            )
            HighlightTemplateStyle.VERTICAL_EDGE_CLEAN -> drawVerticalRouteEdge(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s, drawRoute = false
            )
            HighlightTemplateStyle.ROUTE_DOTTED_RECEIPT -> drawRouteDottedReceipt(
                canvas, width, height, data, metrics, config, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.RECEIPT_CLEAN -> drawReceiptClean(
                canvas, width, height, metrics, config, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.CENTER_STACK_OVER_ROUTE -> drawCenterStackOverRoute(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.ROUTE_TRIO_SHOE -> drawRouteTrioChronograph(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.MINIMAL_ROUTE_MARK -> drawMinimalRouteMark(
                canvas, width, height, data, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.VERTICAL_STACK_PURE -> drawVerticalStackPure(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.CAPSULE_CLUSTER -> drawCapsuleCluster(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.KM_SPLITS_BARS -> drawKmSplitsBars(
                canvas, width, height, data, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.HERO_TRIO_MINI_ROUTE -> drawHeroTrioMiniRoute(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s
            )
        }

        return bitmap
    }

    private fun formatMetrics(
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

    // -------------------------------------------------------------------------
    // 1. LIGHT EDITORIAL MAP POSTER
    // -------------------------------------------------------------------------
    private fun drawLightMapPoster(
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        tileLookup: (Int, Int, Int) -> TileLookupResult?,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val fullRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val mapRect = RectF(0f, 0f, width.toFloat(), height * 0.86f)
        drawMapBackgroundAndRoute(
            canvas = canvas,
            clipRect = fullRect,
            routeRect = mapRect,
            data = data,
            tileLookup = tileLookup,
            isSatellite = false,
            showPins = false,
            s = s
        )

        // Deep Burgundy bottom band fade for clean Champagne readability
        val hazePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height * 0.56f, 0f, height.toFloat(),
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.parseColor("#99240B14"),
                    Color.parseColor("#EB14070B"),
                    Color.parseColor("#FA14070B")
                ),
                floatArrayOf(0f, 0.36f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, hazePaint)

        val pad = 54f * s
        val rowTop = height - 228f * s

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = pad + 24f * s,
            cy = rowTop + 14f * s,
            sizePx = 46f * s,
            accentColor = BRAND_ROSE,
            secondaryColor = BRAND_CHAMPAGNE,
            handColor = Color.WHITE,
            shadow = true
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 36f * s
            color = BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, SHADOW_DARK)
        }
        canvas.drawText(
            ellipsizeText(metrics.headline, titlePaint, width * 0.50f),
            pad + 60f * s,
            rowTop + 26f * s,
            titlePaint
        )

        if (config.showPromoFooter) {
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = width - pad,
                y = rowTop + 28f * s,
                font = displayFont,
                sizePx = 44f * s,
                color = BRAND_CHAMPAGNE,
                align = Paint.Align.RIGHT,
                shadow = true
            )
        }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_ROSE
            strokeWidth = 2.5f * s
        }
        canvas.drawLine(pad, rowTop + 52f * s, width - pad, rowTop + 52f * s, rulePaint)

        val metricY = height - 74f * s
        val cols = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "TIME" to metrics.time
        )
        val colSpan = (width - pad * 2f) / 3f
        cols.forEachIndexed { idx, (lbl, valStr) ->
            drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = valStr,
                x = pad + idx * colSpan,
                y = metricY,
                labelSize = 20f * s,
                valueSize = 54f * s,
                labelColor = BRAND_ROSE,
                valueColor = BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
    }

    // -------------------------------------------------------------------------
    // 2. BURGUNDY ARCHITECTURAL FRAME INSET MAP (Athletimer Signature)
    // -------------------------------------------------------------------------
    private fun drawDarkFrameInsetMap(
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        tileLookup: (Int, Int, Int) -> TileLookupResult?,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                BRAND_BURGUNDY_DARK, BRAND_BURGUNDY_MID,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle Athletimer Chronograph corner rules (architectural L-brackets)
        val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * s
            strokeCap = Paint.Cap.SQUARE
            color = BRAND_ROSE
        }
        val m = 48f * s
        val arm = 64f * s
        // Top-left & Top-right brackets
        canvas.drawLine(m, m, m + arm, m, bracketPaint)
        canvas.drawLine(m, m, m, m + arm, bracketPaint)
        canvas.drawLine(width - m - arm, m, width - m, m, bracketPaint)
        canvas.drawLine(width - m, m, width - m, m + arm, bracketPaint)
        // Bottom-left & Bottom-right brackets
        canvas.drawLine(m, height - m, m + arm, height - m, bracketPaint)
        canvas.drawLine(m, height - m - arm, m, height - m, bracketPaint)
        canvas.drawLine(width - m - arm, height - m, width - m, height - m, bracketPaint)
        canvas.drawLine(width - m, height - m - arm, width - m, height - m, bracketPaint)

        // Top Crimson accent rule strip
        val topBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_CRIMSON
            strokeWidth = 5f * s
        }
        canvas.drawLine(m + arm + 18f * s, m + 10f * s, width - m - arm - 18f * s, m + 10f * s, topBarPaint)

        // Inset rounded map window
        val mapPadX = 98f * s
        val mapRect = RectF(mapPadX, 128f * s, width - mapPadX, height * 0.59f)
        val cornerR = 28f * s
        val mapClip = Path().apply { addRoundRect(mapRect, cornerR, cornerR, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(mapClip)
        drawMapBackgroundAndRoute(
            canvas = canvas,
            clipRect = mapRect,
            routeRect = RectF(mapRect.left, mapRect.top, mapRect.right, mapRect.bottom - 122f * s),
            data = data,
            tileLookup = tileLookup,
            isSatellite = false,
            showPins = false,
            s = s * 0.85f
        )

        val cardMist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, mapRect.bottom - 220f * s, 0f, mapRect.bottom,
                intArrayOf(Color.TRANSPARENT, Color.parseColor("#BA240B14"), Color.parseColor("#F514070B")),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(mapRect, cardMist)

        val insetCols = listOf(
            "DISTANCE" to metrics.distance,
            "PACE" to metrics.pace,
            "TIME" to metrics.time
        )
        val insetSpan = mapRect.width() / 3f
        insetCols.forEachIndexed { idx, (lbl, valStr) ->
            drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = valStr,
                x = mapRect.left + insetSpan * (idx + 0.5f),
                y = mapRect.bottom - 42f * s,
                labelSize = 18f * s,
                valueSize = 42f * s,
                labelColor = BRAND_ROSE,
                valueColor = BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }
        canvas.restore()

        val mapBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.8f * s
            color = BRAND_CHAMPAGNE
        }
        canvas.drawRoundRect(mapRect, cornerR, cornerR, mapBorder)

        // Bold display headline below card
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 62f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.CENTER
            color = BRAND_CHAMPAGNE
        }
        canvas.drawText(
            ellipsizeText(metrics.headline.uppercase(Locale.US), headlinePaint, width - 140f * s),
            width * 0.5f,
            mapRect.bottom + 88f * s,
            headlinePaint
        )

        // Crisp bordered metadata pill (Burgundy fill + Champagne hairline)
        val pillW = 500f * s
        val pillH = 68f * s
        val pillRect = RectF(
            width * 0.5f - pillW * 0.5f,
            mapRect.bottom + 124f * s,
            width * 0.5f + pillW * 0.5f,
            mapRect.bottom + 124f * s + pillH
        )
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (data.isPersonalBest) BRAND_CRIMSON else Color.parseColor("#407D1628")
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * s
            color = if (data.isPersonalBest) BRAND_CHAMPAGNE else BRAND_ROSE
        }
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillBg)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStroke)

        val pillTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 23f * s
            letterSpacing = 0.07f
            textAlign = Paint.Align.CENTER
            color = BRAND_CHAMPAGNE
        }
        canvas.drawText(
            if (data.isPersonalBest) "NEW PERSONAL BEST" else "${metrics.upperDate} · TRACK TELEMETRY",
            pillRect.centerX(),
            pillRect.centerY() + 8f * s,
            pillTxt
        )

        if (config.showPromoFooter) {
            drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = pillRect.bottom + 94f * s,
                displayFont = displayFont,
                markSizePx = 56f * s,
                wordmarkSizePx = 58f * s,
                primaryColor = BRAND_CHAMPAGNE,
                accentColor = BRAND_CRIMSON,
                secondaryColor = BRAND_ROSE,
                shadow = false
            )
        }
    }

    // -------------------------------------------------------------------------
    // 3. SATELLITE ROUTE FLYOVER POSTER
    // -------------------------------------------------------------------------
    private fun drawSatelliteFlyoverPoster(
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        tileLookup: (Int, Int, Int) -> TileLookupResult?,
        displayFont: Typeface,
        bodyFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val fullRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val routeRect = RectF(width * 0.08f, height * 0.16f, width * 0.92f, height * 0.76f)
        drawMapBackgroundAndRoute(
            canvas = canvas,
            clipRect = fullRect,
            routeRect = routeRect,
            data = data,
            tileLookup = tileLookup,
            isSatellite = true,
            showPins = true,
            s = s
        )

        val vig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    Color.parseColor("#8814070B"),
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    Color.parseColor("#EB14070B")
                ),
                floatArrayOf(0f, 0.22f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, vig)

        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 25f * s
            letterSpacing = 0.06f
            color = BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, SHADOW_DARK)
        }
        canvas.drawText(metrics.locationTitle.uppercase(Locale.US), 52f * s, 88f * s, locPaint)

        drawChronographReplayEmblem(canvas, cx = width * 0.5f, cy = height - 266f * s, s = s)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 52f * s
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            color = BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, SHADOW_DARK)
        }
        canvas.drawText("ROUTE FLYOVER", width * 0.5f, height - 178f * s, headPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont
            textSize = 25f * s
            textAlign = Paint.Align.CENTER
            color = BRAND_CHAMPAGNE_MUTED
            setShadowLayer(6f * s, 0f, 2f * s, SHADOW_DARK)
        }
        canvas.drawText(
            "${metrics.distance} · ${metrics.pace} · ${metrics.time}",
            width * 0.5f,
            height - 134f * s,
            subPaint
        )

        if (config.showPromoFooter) {
            drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = height - 68f * s,
                displayFont = displayFont,
                markSizePx = 38f * s,
                wordmarkSizePx = 38f * s,
                primaryColor = BRAND_CHAMPAGNE,
                accentColor = BRAND_CRIMSON,
                secondaryColor = BRAND_ROSE,
                shadow = true
            )
        }
    }

    // -------------------------------------------------------------------------
    // 4. LIGHT MAP TRACK REPLAY POSTER
    // -------------------------------------------------------------------------
    private fun drawLightMapMinimalReplay(
        canvas: Canvas,
        width: Int,
        height: Int,
        data: HighlightShareData,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        tileLookup: (Int, Int, Int) -> TileLookupResult?,
        displayFont: Typeface,
        bodyFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val fullRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val routeRect = RectF(0f, 0f, width.toFloat(), height * 0.82f)
        drawMapBackgroundAndRoute(
            canvas = canvas,
            clipRect = fullRect,
            routeRect = routeRect,
            data = data,
            tileLookup = tileLookup,
            isSatellite = false,
            showPins = false,
            s = s
        )

        val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height * 0.62f, 0f, height.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.parseColor("#B8240B14"), Color.parseColor("#F514070B")),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(fullRect, fogPaint)

        drawChronographReplayEmblem(canvas, cx = width * 0.5f, cy = height - 266f * s, s = s)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 52f * s
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            color = BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, SHADOW_DARK)
        }
        canvas.drawText("TRACK REPLAY", width * 0.5f, height - 178f * s, headPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 24f * s
            textAlign = Paint.Align.CENTER
            color = BRAND_CHAMPAGNE_MUTED
            setShadowLayer(6f * s, 0f, 2f * s, SHADOW_DARK)
        }
        canvas.drawText(
            "${metrics.distance} · ${metrics.pace} · ${metrics.time}",
            width * 0.5f,
            height - 134f * s,
            subPaint
        )

        if (config.showPromoFooter) {
            drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = height - 68f * s,
                displayFont = displayFont,
                markSizePx = 38f * s,
                wordmarkSizePx = 38f * s,
                primaryColor = BRAND_CHAMPAGNE,
                accentColor = BRAND_CRIMSON,
                secondaryColor = BRAND_ROSE,
                shadow = true
            )
        }
    }

    // -------------------------------------------------------------------------
    // 5. STICKER HUD 3-COL
    // -------------------------------------------------------------------------
    private fun drawStickerHud3Col(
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
                accentColor = BRAND_ROSE,
                secondaryColor = BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad + 72f * s,
                y = centerY - 52f * s,
                font = displayFont,
                sizePx = 48f * s,
                color = BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_CRIMSON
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
            drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = v,
                x = pad + idx * colW,
                y = centerY + 78f * s,
                labelSize = 21f * s,
                valueSize = 58f * s,
                labelColor = BRAND_ROSE,
                valueColor = BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
    }

    // -------------------------------------------------------------------------
    // 6. STICKER HUD 6-COL
    // -------------------------------------------------------------------------
    private fun drawStickerHud6Col(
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
                accentColor = BRAND_ROSE,
                secondaryColor = BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad + 72f * s,
                y = startY - 52f * s,
                font = displayFont,
                sizePx = 48f * s,
                color = BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_CRIMSON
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
            drawMetricPair(
                canvas = canvas, label = lbl, value = v,
                x = pad + idx * colW, y = startY + 72f * s,
                labelSize = 20f * s, valueSize = 54f * s,
                labelColor = BRAND_ROSE, valueColor = BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont, valueFont = displayFont, align = Paint.Align.LEFT, shadow = true
            )
        }
        row2.forEachIndexed { idx, (lbl, v) ->
            drawMetricPair(
                canvas = canvas, label = lbl, value = v,
                x = pad + idx * colW, y = startY + 206f * s,
                labelSize = 20f * s, valueSize = 54f * s,
                labelColor = BRAND_ROSE, valueColor = BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont, valueFont = displayFont, align = Paint.Align.LEFT, shadow = true
            )
        }
    }

    // -------------------------------------------------------------------------
    // 7. START TIME CHRONOGRAPH CAPSULE
    // -------------------------------------------------------------------------
    private fun drawStartTimePill(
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
            color = BRAND_ROSE
            setShadowLayer(8f * s, 0f, 2f * s, SHADOW_DARK)
        }
        canvas.drawText("SESSION START", cx, cy - 96f * s, topLblPaint)

        val pillW = 540f * s
        val pillH = 152f * s
        val pillRect = RectF(cx - pillW * 0.5f, cy - pillH * 0.5f, cx + pillW * 0.5f, cy + pillH * 0.5f)
        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_BURGUNDY_GLASS }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * s
            color = BRAND_ROSE
        }
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillFill)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStroke)

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = pillRect.left + 84f * s,
            cy = pillRect.centerY(),
            sizePx = 74f * s,
            accentColor = BRAND_CRIMSON,
            secondaryColor = BRAND_ROSE,
            handColor = BRAND_CHAMPAGNE
        )

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 104f * s
            letterSpacing = 0.04f
            color = BRAND_CHAMPAGNE
        }
        canvas.drawText(metrics.startTime24h, pillRect.left + 168f * s, pillRect.centerY() + 36f * s, timePaint)

        if (config.showPromoFooter) {
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = cx,
                y = pillRect.bottom + 64f * s,
                font = displayFont,
                sizePx = 42f * s,
                color = BRAND_CHAMPAGNE,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }
    }

    // -------------------------------------------------------------------------
    // 8. LOCATION TELEMETRY BADGE
    // -------------------------------------------------------------------------
    private fun drawLocationBadge(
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
            accentColor = BRAND_ROSE,
            secondaryColor = BRAND_CHAMPAGNE,
            handColor = Color.WHITE,
            shadow = true
        )

        val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 72f * s
            letterSpacing = 0.03f
            textAlign = Paint.Align.RIGHT
            color = BRAND_CHAMPAGNE
            setShadowLayer(10f * s, 0f, 3f * s, SHADOW_DARK)
        }
        fitTextSizeToWidth(locPaint, metrics.locationTitle, width - pad * 2f - 120f * s, 36f * s)
        canvas.drawText(
            ellipsizeText(metrics.locationTitle.uppercase(Locale.US), locPaint, width - pad * 2f - 110f * s),
            width - pad,
            cy - 6f * s,
            locPaint
        )

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_CRIMSON
            strokeWidth = 3f * s
        }
        canvas.drawLine(pad, cy + 26f * s, width - pad, cy + 26f * s, rulePaint)

        if (config.showPromoFooter) {
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad,
                y = cy + 78f * s,
                font = displayFont,
                sizePx = 44f * s,
                color = BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 24f * s
            letterSpacing = 0.08f
            textAlign = Paint.Align.RIGHT
            color = BRAND_ROSE
            setShadowLayer(8f * s, 0f, 2f * s, SHADOW_DARK)
        }
        canvas.drawText(
            ellipsizeText("${metrics.distance} · ${metrics.locationSubtitle}", subPaint, width * 0.56f),
            width - pad,
            cy + 74f * s,
            subPaint
        )
    }

    // -------------------------------------------------------------------------
    // 9. CHRONOGRAPH TRACK PASS STICKER (Chamfered Octagonal Pass)
    // -------------------------------------------------------------------------
    private fun drawStampTicket(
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

        val bgFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_BURGUNDY_GLASS }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * s
            color = BRAND_CHAMPAGNE
        }
        canvas.drawPath(passPath, bgFill)
        canvas.drawPath(passPath, borderPaint)

        // Inner rose hairline frame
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
                color = BRAND_ROSE
            }
        )

        val cx = width * 0.5f
        if (config.showPromoFooter) {
            val headerBand = RectF(left + 44f * s, top + 40f * s, right - 44f * s, top + 102f * s)
            canvas.drawRoundRect(
                headerBand,
                16f * s,
                16f * s,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_CRIMSON }
            )
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = cx,
                y = headerBand.centerY() + 18f * s,
                font = displayFont,
                sizePx = 46f * s,
                color = BRAND_CHAMPAGNE,
                align = Paint.Align.CENTER,
                shadow = false
            )
        }

        RunHighlightBitmapRenderer.drawAthletimerChronographMark(
            canvas = canvas,
            cx = cx,
            cy = top + cardH * 0.45f,
            sizePx = 178f * s,
            accentColor = BRAND_ROSE,
            secondaryColor = BRAND_CHAMPAGNE,
            handColor = Color.WHITE,
            shadow = true
        )

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 58f * s
            letterSpacing = 0.05f
            textAlign = Paint.Align.CENTER
            color = BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, SHADOW_DARK)
        }
        canvas.drawText(metrics.weekday, cx, bottom - 118f * s, dayPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 25f * s
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            color = BRAND_ROSE
        }
        canvas.drawText("${metrics.shortDate} · ${metrics.distance}", cx, bottom - 68f * s, datePaint)
    }

    // -------------------------------------------------------------------------
    // 10 & 11. VERTICAL ROUTE EDGE & CLEAN EDGE
    // -------------------------------------------------------------------------
    private fun drawVerticalRouteEdge(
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
                accentColor = BRAND_ROSE,
                secondaryColor = BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = 148f * s,
                y = height * 0.21f,
                font = displayFont,
                sizePx = 54f * s,
                color = BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }

        if (drawRoute) {
            val routeRect = RectF(width * 0.14f, height * 0.28f, width * 0.72f, height * 0.84f)
            drawRouteVectorOnly(canvas, routeRect, data, BRAND_CRIMSON, 12f * s, shadow = true)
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
                    color = BRAND_ROSE
                    setShadowLayer(6f * s, 0f, 2f * s, SHADOW_DARK)
                }
                val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = displayFont
                    textSize = 34f * s
                    letterSpacing = 0.03f
                    color = BRAND_CHAMPAGNE
                    setShadowLayer(6f * s, 0f, 2f * s, SHADOW_DARK)
                }
                canvas.drawText(k, 0f, yOff, kPaint)
                canvas.drawText(v, 130f * s, yOff + 2f * s, vPaint)
            }
            canvas.restore()
        }
    }

    // -------------------------------------------------------------------------
    // 12. ROUTE DOTTED RECEIPT
    // -------------------------------------------------------------------------
    private fun drawRouteDottedReceipt(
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
        drawRouteVectorOnly(canvas, routeRect, data, BRAND_CRIMSON, 12f * s, shadow = true)

        val receiptTop = height * 0.64f
        if (config.showPromoFooter) {
            RunHighlightBitmapRenderer.drawAthletimerChronographMark(
                canvas = canvas,
                cx = pad + 26f * s,
                cy = receiptTop - 16f * s,
                sizePx = 46f * s,
                accentColor = BRAND_ROSE,
                secondaryColor = BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad + 64f * s,
                y = receiptTop,
                font = displayFont,
                sizePx = 54f * s,
                color = BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
        drawDottedReceiptTable(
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

    // -------------------------------------------------------------------------
    // 13. RECEIPT CLEAN
    // -------------------------------------------------------------------------
    private fun drawReceiptClean(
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
                accentColor = BRAND_ROSE,
                secondaryColor = BRAND_CHAMPAGNE,
                handColor = Color.WHITE,
                shadow = true
            )
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = pad + 64f * s,
                y = receiptTop,
                font = displayFont,
                sizePx = 54f * s,
                color = BRAND_CHAMPAGNE,
                align = Paint.Align.LEFT,
                shadow = true
            )
        }
        drawDottedReceiptTable(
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

    // -------------------------------------------------------------------------
    // 14. CENTER STACK OVER ROUTE
    // -------------------------------------------------------------------------
    private fun drawCenterStackOverRoute(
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
        drawRouteVectorOnly(canvas, routeRect, data, BRAND_CRIMSON, 14f * s, shadow = true)

        drawVerticalMetricColumn(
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

    // -------------------------------------------------------------------------
    // 15. ROUTE TRIO WITH CHRONOGRAPH SEAL
    // -------------------------------------------------------------------------
    private fun drawRouteTrioChronograph(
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
        drawRouteVectorOnly(canvas, routeRect, data, BRAND_CRIMSON, 11f * s, shadow = true)

        val cx = width * 0.5f
        if (config.showPromoFooter) {
            drawAthletimerWordmark(
                canvas = canvas,
                text = "ATHLETIMER",
                x = cx,
                y = height * 0.61f,
                font = displayFont,
                sizePx = 50f * s,
                color = BRAND_CHAMPAGNE,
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
            drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = v,
                x = pad + colSpan * (idx + 0.5f),
                y = height * 0.71f,
                labelSize = 20f * s,
                valueSize = 54f * s,
                labelColor = BRAND_ROSE,
                valueColor = BRAND_CHAMPAGNE,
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
            accentColor = BRAND_ROSE,
            secondaryColor = BRAND_CHAMPAGNE,
            handColor = Color.WHITE,
            shadow = true
        )
    }

    // -------------------------------------------------------------------------
    // 16. MINIMAL ROUTE MARK
    // -------------------------------------------------------------------------
    private fun drawMinimalRouteMark(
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
        drawRouteVectorOnly(canvas, routeRect, data, BRAND_CRIMSON, 12f * s, shadow = true)

        if (config.showPromoFooter) {
            drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = height * 0.68f,
                displayFont = displayFont,
                markSizePx = 52f * s,
                wordmarkSizePx = 56f * s,
                primaryColor = BRAND_CHAMPAGNE,
                accentColor = BRAND_ROSE,
                secondaryColor = BRAND_CHAMPAGNE,
                shadow = true
            )
        } else {
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bodyBoldFont
                textSize = 40f * s
                letterSpacing = 0.08f
                textAlign = Paint.Align.CENTER
                color = BRAND_CHAMPAGNE
                setShadowLayer(8f * s, 0f, 2f * s, SHADOW_DARK)
            }
            canvas.drawText(data.modeBadgeLabel, width * 0.5f, height * 0.69f, valPaint)
        }
    }

    // -------------------------------------------------------------------------
    // 17. VERTICAL STACK PURE
    // -------------------------------------------------------------------------
    private fun drawVerticalStackPure(
        canvas: Canvas,
        width: Int,
        height: Int,
        metrics: FormattedRunMetrics,
        config: HighlightShareConfig,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        drawVerticalMetricColumn(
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

    // -------------------------------------------------------------------------
    // 18. BURGUNDY CAPSULE CLUSTER
    // -------------------------------------------------------------------------
    private fun drawCapsuleCluster(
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
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_BURGUNDY_GLASS }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f * s
            color = BRAND_CHAMPAGNE
        }
        val pillTxtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 26f * s
            color = BRAND_CHAMPAGNE
        }
        val brandTxtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 38f * s
            letterSpacing = 0.07f
            color = BRAND_CHAMPAGNE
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
                        Paint(pillBorder).apply { color = BRAND_ROSE }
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
                            accentColor = BRAND_ROSE,
                            secondaryColor = BRAND_CHAMPAGNE,
                            handColor = Color.WHITE
                        )
                    }
                    boltIconToken -> {
                        drawLightningBoltIcon(
                            canvas = canvas,
                            cx = rect.centerX(),
                            cy = rect.centerY(),
                            sizePx = 28f * s,
                            color = BRAND_ROSE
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

    // -------------------------------------------------------------------------
    // 19. KM SPLITS BARS
    // -------------------------------------------------------------------------
    private fun drawKmSplitsBars(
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
        val splitsList = rememberDerivedSplits(data)
        val headerY = height * 0.39f

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 52f * s
            letterSpacing = 0.06f
            color = BRAND_CHAMPAGNE
            setShadowLayer(8f * s, 0f, 2f * s, SHADOW_DARK)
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
            color = BRAND_ROSE
            setShadowLayer(6f * s, 0f, 1f * s, SHADOW_DARK)
        }
        val paceRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 34f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.RIGHT
            color = BRAND_CHAMPAGNE
            setShadowLayer(6f * s, 0f, 1f * s, SHADOW_DARK)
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
                color = if (isFastest) BRAND_CHAMPAGNE else BRAND_CRIMSON
            }
            canvas.drawRoundRect(barRect, 10f * s, 10f * s, barPaint)
            canvas.drawText(TimeFormatter.formatPace(paceSec), width - pad, y + 10f * s, paceRightPaint)
        }

        if (config.showPromoFooter) {
            drawAthletimerLockup(
                canvas = canvas,
                cx = width * 0.5f,
                cy = lastRowY + 78f * s,
                displayFont = displayFont,
                markSizePx = 44f * s,
                wordmarkSizePx = 46f * s,
                primaryColor = BRAND_CHAMPAGNE,
                accentColor = BRAND_ROSE,
                secondaryColor = BRAND_CHAMPAGNE,
                shadow = true
            )
        }
    }

    // -------------------------------------------------------------------------
    // 20. HERO TRIO + MINI ROUTE
    // -------------------------------------------------------------------------
    private fun drawHeroTrioMiniRoute(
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
            drawMetricPair(
                canvas = canvas,
                label = lbl,
                value = valStr,
                x = cx,
                y = startY + idx * 144f * s,
                labelSize = 23f * s,
                valueSize = 80f * s,
                labelColor = BRAND_ROSE,
                valueColor = BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }

        val miniRect = RectF(width * 0.28f, height * 0.59f, width * 0.72f, height * 0.79f)
        drawRouteVectorOnly(canvas, miniRect, data, BRAND_CRIMSON, 9f * s, shadow = true)

        if (config.showPromoFooter) {
            drawAthletimerLockup(
                canvas = canvas,
                cx = cx,
                cy = height * 0.87f,
                displayFont = displayFont,
                markSizePx = 44f * s,
                wordmarkSizePx = 46f * s,
                primaryColor = BRAND_CHAMPAGNE,
                accentColor = BRAND_ROSE,
                secondaryColor = BRAND_CHAMPAGNE,
                shadow = true
            )
        }
    }

    // -------------------------------------------------------------------------
    // SHARED DRAWING PRIMITIVES
    // -------------------------------------------------------------------------
    private fun drawAthletimerLockup(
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
            if (shadow) setShadowLayer(wordmarkSizePx * 0.20f, 0f, 3f, SHADOW_DARK)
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

    private fun drawVerticalMetricColumn(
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
                primaryColor = BRAND_CHAMPAGNE,
                accentColor = BRAND_ROSE,
                secondaryColor = BRAND_CHAMPAGNE,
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
                labelColor = BRAND_ROSE,
                valueColor = BRAND_CHAMPAGNE,
                labelFont = bodyBoldFont,
                valueFont = displayFont,
                align = Paint.Align.CENTER,
                shadow = true
            )
        }
    }

    private fun drawDottedReceiptTable(
        canvas: Canvas,
        left: Float,
        right: Float,
        startY: Float,
        rowGap: Float,
        metrics: FormattedRunMetrics,
        displayFont: Typeface,
        bodyFont: Typeface,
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
            color = BRAND_ROSE
            setShadowLayer(6f * s, 0f, 1.5f * s, SHADOW_DARK)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 36f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.RIGHT
            color = BRAND_CHAMPAGNE
            setShadowLayer(6f * s, 0f, 1.5f * s, SHADOW_DARK)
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

    private fun drawMapBackgroundAndRoute(
        canvas: Canvas,
        clipRect: RectF,
        routeRect: RectF,
        data: HighlightShareData,
        tileLookup: (Int, Int, Int) -> TileLookupResult?,
        isSatellite: Boolean,
        showPins: Boolean,
        s: Float
    ) {
        canvas.save()
        canvas.clipRect(clipRect)

        canvas.drawRect(
            clipRect,
            Paint().apply {
                color = if (isSatellite) Color.parseColor("#2A3B22") else Color.parseColor("#EFECE6")
            }
        )

        if (data.hasGpsRoute) {
            val points = data.routePoints
            val minLat = points.minOf { it.latitude }
            val maxLat = points.maxOf { it.latitude }
            val minLon = points.minOf { it.longitude }
            val maxLon = points.maxOf { it.longitude }
            val centerLat = (minLat + maxLat) * 0.5
            val centerLon = (minLon + maxLon) * 0.5

            val usableW = routeRect.width() * 0.70f
            val usableH = routeRect.height() * 0.70f
            var chosenZoom = 16.5
            for (zTest in 18 downTo 11) {
                val (px1, py1) = SatelliteTileMath.latLonToWorldPixel(maxLat, minLon, zTest.toDouble())
                val (px2, py2) = SatelliteTileMath.latLonToWorldPixel(minLat, maxLon, zTest.toDouble())
                if (abs(px2 - px1) <= usableW && abs(py2 - py1) <= usableH) {
                    chosenZoom = zTest.toDouble()
                    break
                }
                if (zTest == 11) chosenZoom = 11.0
            }
            val virtualZoomInt = chosenZoom.toInt().coerceIn(11, 18)
            val zoomScale = 2.0.pow(chosenZoom - virtualZoomInt).toFloat()
            val (cwx, cwy) = SatelliteTileMath.latLonToWorldPixel(centerLat, centerLon, virtualZoomInt.toDouble())
            val stageCx = routeRect.centerX()
            val stageCy = routeRect.centerY()

            var tilesDrawn = 0
            val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                if (!isSatellite) {
                    val sat = ColorMatrix().apply { setSaturation(0.35f) }
                    val bright = ColorMatrix(
                        floatArrayOf(
                            0.42f, 0f, 0f, 0f, 145f,
                            0f, 0.44f, 0f, 0f, 146f,
                            0f, 0f, 0.40f, 0f, 140f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    sat.postConcat(bright)
                    colorFilter = ColorMatrixColorFilter(sat)
                }
            }

            val halfW = clipRect.width() * 0.5f / zoomScale
            val halfH = clipRect.height() * 0.5f / zoomScale
            val minTx = floor((cwx - halfW) / SatelliteTileMath.TILE_SIZE).toInt()
            val maxTx = ceil((cwx + halfW) / SatelliteTileMath.TILE_SIZE).toInt()
            val nTiles = 1 shl virtualZoomInt
            val minTy = floor((cwy - halfH) / SatelliteTileMath.TILE_SIZE).toInt().coerceIn(0, nTiles - 1)
            val maxTy = ceil((cwy + halfH) / SatelliteTileMath.TILE_SIZE).toInt().coerceIn(0, nTiles - 1)
            val tileSizePx = SatelliteTileMath.TILE_SIZE * zoomScale
            val dst = RectF()

            for (tx in minTx..maxTx) {
                val wx = SatelliteTileMath.wrapX(tx, virtualZoomInt)
                for (ty in minTy..maxTy) {
                    val left = stageCx + ((tx * SatelliteTileMath.TILE_SIZE - cwx) * zoomScale).toFloat()
                    val top = stageCy + ((ty * SatelliteTileMath.TILE_SIZE - cwy) * zoomScale).toFloat()
                    dst.set(left - 1f, top - 1f, left + tileSizePx + 1f, top + tileSizePx + 1f)
                    val tile = tileLookup(virtualZoomInt, wx, ty)
                    if (tile != null) {
                        canvas.drawBitmap(tile.bitmap, tile.srcRect, dst, tilePaint)
                        tilesDrawn++
                    }
                }
            }

            if (tilesDrawn == 0) {
                if (isSatellite) {
                    drawProceduralSatelliteTerrain(canvas, clipRect, s)
                } else {
                    drawCleanLightCartographicMap(canvas, clipRect, s)
                }
            }

            val screenPts = points.map { pt ->
                val (wx, wy) = SatelliteTileMath.latLonToWorldPixel(pt.latitude, pt.longitude, virtualZoomInt.toDouble())
                (stageCx + ((wx - cwx) * zoomScale).toFloat()) to (stageCy + ((wy - cwy) * zoomScale).toFloat())
            }
            drawCrispMapRoutePath(canvas, screenPts, isSatellite, showPins, s)
        } else {
            if (isSatellite) {
                drawProceduralSatelliteTerrain(canvas, clipRect, s)
            } else {
                drawCleanLightCartographicMap(canvas, clipRect, s)
            }
            drawOlympicTrackPath(canvas, routeRect, BRAND_CRIMSON, 12f * s)
        }

        canvas.restore()
    }

    private fun drawCleanLightCartographicMap(canvas: Canvas, rect: RectF, s: Float) {
        val parkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DDEBD2") }
        val p1 = Path().apply {
            moveTo(rect.left + rect.width() * 0.04f, rect.top + rect.height() * 0.14f)
            lineTo(rect.left + rect.width() * 0.36f, rect.top + rect.height() * 0.08f)
            lineTo(rect.left + rect.width() * 0.42f, rect.top + rect.height() * 0.32f)
            lineTo(rect.left + rect.width() * 0.12f, rect.top + rect.height() * 0.38f)
            close()
        }
        canvas.drawPath(p1, parkPaint)

        val p2 = Path().apply {
            moveTo(rect.left + rect.width() * 0.56f, rect.top + rect.height() * 0.42f)
            lineTo(rect.left + rect.width() * 0.94f, rect.top + rect.height() * 0.36f)
            lineTo(rect.left + rect.width() * 0.96f, rect.top + rect.height() * 0.68f)
            lineTo(rect.left + rect.width() * 0.52f, rect.top + rect.height() * 0.62f)
            close()
        }
        canvas.drawPath(p2, parkPaint)

        val p3 = Path().apply {
            moveTo(rect.left, rect.top + rect.height() * 0.56f)
            lineTo(rect.left + rect.width() * 0.34f, rect.top + rect.height() * 0.64f)
            lineTo(rect.left + rect.width() * 0.28f, rect.bottom)
            lineTo(rect.left, rect.bottom)
            close()
        }
        canvas.drawPath(p3, parkPaint)

        val majorRoad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 22f * s
            strokeCap = Paint.Cap.ROUND
        }
        val minorRoad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F9F7F3")
            style = Paint.Style.STROKE
            strokeWidth = 10f * s
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(rect.left + rect.width() * 0.42f, rect.top, rect.left + rect.width() * 0.54f, rect.bottom, majorRoad)
        canvas.drawLine(rect.left, rect.top + rect.height() * 0.44f, rect.right, rect.top + rect.height() * 0.32f, majorRoad)
        for (i in 1..4) {
            val fy = rect.top + rect.height() * (0.15f + i * 0.16f)
            canvas.drawLine(rect.left, fy, rect.right, fy + (if (i % 2 == 0) 40f else -36f) * s, minorRoad)
        }
        for (j in 1..3) {
            val fx = rect.left + rect.width() * (0.20f + j * 0.22f)
            canvas.drawLine(fx, rect.top, fx - 32f * s, rect.bottom, minorRoad)
        }
    }

    private fun drawProceduralSatelliteTerrain(canvas: Canvas, rect: RectF, s: Float) {
        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                Color.parseColor("#314424"), Color.parseColor("#475732"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, base)

        val fieldColors = listOf("#3B512B", "#526338", "#2B3D20", "#656D43")
        val fieldPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0..8) {
            fieldPaint.color = Color.parseColor(fieldColors[i % fieldColors.size])
            val l = rect.left + ((i * 197) % 80) / 100f * rect.width()
            val t = rect.top + ((i * 251) % 85) / 100f * rect.height()
            canvas.drawRoundRect(
                RectF(l, t, l + rect.width() * 0.28f, t + rect.height() * 0.18f),
                12f * s, 12f * s, fieldPaint
            )
        }

        val road = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D674C")
            style = Paint.Style.STROKE
            strokeWidth = 10f * s
        }
        canvas.drawLine(rect.left, rect.top + rect.height() * 0.36f, rect.right, rect.top + rect.height() * 0.56f, road)
        canvas.drawLine(rect.left + rect.width() * 0.44f, rect.top, rect.left + rect.width() * 0.52f, rect.bottom, road)
    }

    private fun drawCrispMapRoutePath(
        canvas: Canvas,
        screenPts: List<Pair<Float, Float>>,
        isSatellite: Boolean,
        showPins: Boolean,
        s: Float
    ) {
        if (screenPts.size < 2) return
        val path = Path()
        screenPts.forEachIndexed { idx, (x, y) ->
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val casing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (if (isSatellite) 17f else 13f) * s
            color = if (isSatellite) Color.parseColor("#D814070B") else Color.parseColor("#F5FFFFFF")
        }
        canvas.drawPath(path, casing)

        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (if (isSatellite) 10f else 8f) * s
            color = BRAND_CRIMSON
        }
        canvas.drawPath(path, core)

        if (showPins) {
            val first = screenPts.first()
            val last = screenPts.last()
            canvas.drawCircle(first.first, first.second, 14f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawCircle(first.first, first.second, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_GREEN })
            val pinRadius = 15f * s
            val innerR = 11.5f * s
            canvas.drawCircle(last.first, last.second, pinRadius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.save()
            val pinClip = Path().apply { addCircle(last.first, last.second, innerR, Path.Direction.CW) }
            canvas.clipPath(pinClip)
            val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_BURGUNDY_DARK }
            val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_CHAMPAGNE }
            canvas.drawRect(last.first - innerR, last.second - innerR, last.first, last.second, darkPaint)
            canvas.drawRect(last.first, last.second - innerR, last.first + innerR, last.second, lightPaint)
            canvas.drawRect(last.first - innerR, last.second, last.first, last.second + innerR, lightPaint)
            canvas.drawRect(last.first, last.second, last.first + innerR, last.second + innerR, darkPaint)
            canvas.restore()
        }
    }

    private fun drawRouteVectorOnly(
        canvas: Canvas,
        rect: RectF,
        data: HighlightShareData,
        color: Int,
        strokeWidthPx: Float,
        shadow: Boolean
    ) {
        if (!data.hasGpsRoute) {
            drawOlympicTrackPath(canvas, rect, color, strokeWidthPx)
            return
        }
        val points = data.routePoints
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLon = points.minOf { it.longitude }
        val maxLon = points.maxOf { it.longitude }
        val latMidRad = ((minLat + maxLat) * 0.5) * PI / 180.0
        val lonScale = cos(latMidRad).coerceIn(0.2, 1.0)

        val dLat = (maxLat - minLat).coerceAtLeast(1e-5)
        val dLon = ((maxLon - minLon) * lonScale).coerceAtLeast(1e-5)
        val scale = min(rect.width() * 0.86f / dLon, rect.height() * 0.86f / dLat).toFloat()
        val drawW = (dLon * scale).toFloat()
        val drawH = (dLat * scale).toFloat()
        val offsetX = rect.left + (rect.width() - drawW) * 0.5f
        val offsetY = rect.top + (rect.height() - drawH) * 0.5f

        val path = Path()
        points.forEachIndexed { idx, pt ->
            val px = offsetX + ((pt.longitude - minLon) * lonScale * scale).toFloat()
            val py = offsetY + ((maxLat - pt.latitude) * scale).toFloat()
            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = strokeWidthPx
            this.color = color
            if (shadow) setShadowLayer(strokeWidthPx * 0.7f, 0f, 3f, SHADOW_DARK)
        }
        canvas.drawPath(path, paint)
    }

    private fun drawOlympicTrackPath(
        canvas: Canvas,
        rect: RectF,
        color: Int,
        strokeWidthPx: Float
    ) {
        val w = rect.width() * 0.62f
        val h = rect.height() * 0.72f
        val trackRect = RectF(
            rect.centerX() - w * 0.5f,
            rect.centerY() - h * 0.5f,
            rect.centerX() + w * 0.5f,
            rect.centerY() + h * 0.5f
        )
        val rad = min(trackRect.width(), trackRect.height()) * 0.48f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            this.color = color
        }
        canvas.drawRoundRect(trackRect, rad, rad, p)
    }

    private fun drawChronographReplayEmblem(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float
    ) {
        val radius = 38f * s
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_BURGUNDY_GLASS }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.2f * s
            color = BRAND_ROSE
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
                color = BRAND_CHAMPAGNE
                strokeCap = Paint.Cap.ROUND
            }
        )
        val tri = Path().apply {
            moveTo(cx - 9f * s, cy - 13f * s)
            lineTo(cx + 15f * s, cy)
            lineTo(cx - 9f * s, cy + 13f * s)
            close()
        }
        canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_CHAMPAGNE })
    }

    private fun drawLightningBoltIcon(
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

    private fun drawAthletimerWordmark(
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
            if (shadow) setShadowLayer(sizePx * 0.20f, 0f, 3f, SHADOW_DARK)
        }
        canvas.drawText(text, x, y, paint)
    }

    private fun drawMetricPair(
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
            if (shadow) setShadowLayer(8f, 0f, 2f, SHADOW_DARK)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = valueFont
            textSize = valueSize
            letterSpacing = 0.03f
            textAlign = align
            color = valueColor
            if (shadow) setShadowLayer(10f, 0f, 3f, SHADOW_DARK)
        }
        canvas.drawText(label, x, y - valueSize * 0.86f, lblPaint)
        canvas.drawText(value, x, y, valPaint)
    }

    private fun rememberDerivedSplits(data: HighlightShareData): List<Pair<String, Int>> {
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

    private fun formatFriendlyDuration(ms: Long): String {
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

    private fun fitTextSizeToWidth(paint: Paint, text: String, maxWidth: Float, minSizePx: Float) {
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

    private fun loadFontSafe(context: Context, fontRes: Int, fallback: Typeface): Typeface {
        return try {
            ResourcesCompat.getFont(context, fontRes) ?: fallback
        } catch (t: Throwable) {
            AthletimerLog.w("TemplateGalleryRenderer", "Failed loading fontRes=$fontRes; using fallback", t)
            fallback
        }
    }
}
