package com.luckydev.deltarun.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.util.DeltaRunLog
import com.luckydev.deltarun.util.TimeFormatter

internal data class HighlightRenderPalette(
    val bgTop: Int,
    val bgBottom: Int,
    val surface: Int,
    val surfaceBorder: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accent: Int,
    val accentSecondary: Int,
    val routeGlow: Int,
    val routeStartColor: Int,
    val routeMidColor: Int,
    val routeEndColor: Int,
    val mapFallbackBg: Int,
    val mapGridLine: Int,
    val tileSaturation: Float,
    val tileContrast: Float,
    val tileBrightness: Float,
    val mapVignetteColor: Int,
    val badgeTextOnAccent: Int,
    val isLightMap: Boolean = false,
    val isTransparentSticker: Boolean = false
)

internal object ShareRendererDrawingHelpers {

    fun paletteFor(theme: HighlightCardTheme): HighlightRenderPalette = when (theme) {
        HighlightCardTheme.SATELLITE_CRIMSON -> HighlightRenderPalette(
            bgTop = ShareImagePalette.SatCrimsonBgTop,
            bgBottom = ShareImagePalette.SatCrimsonBgBottom,
            surface = ShareImagePalette.SatCrimsonSurface,
            surfaceBorder = ShareImagePalette.SatCrimsonSurfaceBorder,
            primaryText = ShareImagePalette.SatCrimsonPrimaryText,
            secondaryText = ShareImagePalette.SatCrimsonSecondaryText,
            accent = ShareImagePalette.SatCrimsonAccent,
            accentSecondary = ShareImagePalette.SatCrimsonAccentSecondary,
            routeGlow = ShareImagePalette.SatCrimsonRouteGlow,
            routeStartColor = ShareImagePalette.SatCrimsonRouteStart,
            routeMidColor = ShareImagePalette.SatCrimsonAccent,
            routeEndColor = ShareImagePalette.SatCrimsonRouteEnd,
            mapFallbackBg = ShareImagePalette.SatCrimsonMapBg,
            mapGridLine = ShareImagePalette.SatCrimsonMapGrid,
            tileSaturation = 0.65f,
            tileContrast = 1.20f,
            tileBrightness = -18f,
            mapVignetteColor = ShareImagePalette.SatCrimsonMapVignette,
            badgeTextOnAccent = ShareImagePalette.SatCrimsonBadgeText,
            isLightMap = false
        )
        HighlightCardTheme.DRONE_MONO -> HighlightRenderPalette(
            bgTop = ShareImagePalette.DroneBgTop,
            bgBottom = ShareImagePalette.DroneBgBottom,
            surface = ShareImagePalette.DroneSurface,
            surfaceBorder = ShareImagePalette.DroneSurfaceBorder,
            primaryText = ShareImagePalette.DronePrimaryText,
            secondaryText = ShareImagePalette.DroneSecondaryText,
            accent = ShareImagePalette.DroneAccent,
            accentSecondary = ShareImagePalette.DroneAccentSecondary,
            routeGlow = ShareImagePalette.DroneRouteGlow,
            routeStartColor = ShareImagePalette.DroneRouteStart,
            routeMidColor = ShareImagePalette.DroneAccent,
            routeEndColor = ShareImagePalette.SatCrimsonAccent,
            mapFallbackBg = ShareImagePalette.DroneMapBg,
            mapGridLine = ShareImagePalette.DroneMapGrid,
            tileSaturation = 0f,
            tileContrast = 1.32f,
            tileBrightness = -8f,
            mapVignetteColor = ShareImagePalette.DroneMapVignette,
            badgeTextOnAccent = ShareImagePalette.DroneBadgeText,
            isLightMap = false
        )
        HighlightCardTheme.EDITORIAL_CREAM -> HighlightRenderPalette(
            bgTop = ShareImagePalette.EditorialBgTop,
            bgBottom = ShareImagePalette.EditorialBgBottom,
            surface = ShareImagePalette.EditorialSurface,
            surfaceBorder = ShareImagePalette.EditorialSurfaceBorder,
            primaryText = ShareImagePalette.EditorialPrimaryText,
            secondaryText = ShareImagePalette.EditorialSecondaryText,
            accent = ShareImagePalette.EditorialAccent,
            accentSecondary = ShareImagePalette.EditorialAccentSecondary,
            routeGlow = ShareImagePalette.EditorialRouteGlow,
            routeStartColor = ShareImagePalette.EditorialRouteStart,
            routeMidColor = ShareImagePalette.EditorialAccent,
            routeEndColor = ShareImagePalette.EditorialRouteEnd,
            mapFallbackBg = ShareImagePalette.EditorialMapBg,
            mapGridLine = ShareImagePalette.EditorialMapGrid,
            tileSaturation = 0.35f,
            tileContrast = 1.08f,
            tileBrightness = 10f,
            mapVignetteColor = ShareImagePalette.EditorialMapVignette,
            badgeTextOnAccent = ShareImagePalette.EditorialBadgeText,
            isLightMap = true
        )
        HighlightCardTheme.TRANSPARENT_STICKER -> HighlightRenderPalette(
            bgTop = Color.TRANSPARENT,
            bgBottom = Color.TRANSPARENT,
            surface = ShareImagePalette.StickerSurface,
            surfaceBorder = ShareImagePalette.StickerSurfaceBorder,
            primaryText = ShareImagePalette.StickerPrimaryText,
            secondaryText = ShareImagePalette.StickerSecondaryText,
            accent = ShareImagePalette.StickerAccent,
            accentSecondary = ShareImagePalette.StickerAccentSecondary,
            routeGlow = ShareImagePalette.StickerRouteGlow,
            routeStartColor = ShareImagePalette.StickerRouteStart,
            routeMidColor = Color.WHITE,
            routeEndColor = ShareImagePalette.StickerAccent,
            mapFallbackBg = Color.TRANSPARENT,
            mapGridLine = Color.TRANSPARENT,
            tileSaturation = 0f,
            tileContrast = 1f,
            tileBrightness = 0f,
            mapVignetteColor = Color.TRANSPARENT,
            badgeTextOnAccent = ShareImagePalette.StickerBadgeText,
            isLightMap = false,
            isTransparentSticker = true
        )
    }

    fun drawTopHeader(
        context: Context,
        canvas: Canvas,
        data: HighlightShareData,
        palette: HighlightRenderPalette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        left: Float,
        right: Float,
        top: Float,
        s: Float
    ) {
        val pillH = 50f * s
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(palette.accent, if (palette.isTransparentSticker) 0.94f else 0.18f)
            style = Paint.Style.FILL
        }
        val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(palette.accent, 0.72f)
            style = Paint.Style.STROKE
            strokeWidth = 2f * s
        }
        val modeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 23f * s
            letterSpacing = 0.08f
            color = if (palette.isTransparentSticker) palette.badgeTextOnAccent else palette.accent
        }
        val modeLabel = data.modeBadgeLabel(context)
        val modeW = modeTextPaint.measureText(modeLabel) + 40f * s
        val pillRect = RectF(left, top, left + modeW, top + pillH)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillPaint)
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, pillStrokePaint)
        canvas.drawText(
            modeLabel,
            pillRect.left + 20f * s,
            pillRect.centerY() + 8f * s,
            modeTextPaint
        )

        val dateText = "${TimeFormatter.formatDateUpper(data.timestampMs)} · ${
            TimeFormatter.formatTimeOfDay(data.timestampMs)
        }"
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 22f * s
            color = palette.secondaryText
            if (palette.isTransparentSticker) {
                setShadowLayer(8f * s, 0f, 2f * s, ShareImagePalette.ShadowTextSticker)
            }
        }
        val isTargetMet = !data.isPersonalBest && data.distance == SprintDistance.CUSTOM && (
            (data.targetMeters > 0 && data.targetTimeSeconds > 0 &&
                data.effectiveDistanceCm >= data.targetMeters.toLong() * 100L &&
                data.elapsedTimeMs in 1L..(data.targetTimeSeconds.toLong() * 1000L)) ||
            (data.targetMeters > 0 && data.targetTimeSeconds <= 0 &&
                data.effectiveDistanceCm >= data.targetMeters.toLong() * 100L) ||
            (data.targetMeters <= 0 && data.targetTimeSeconds > 0 &&
                data.elapsedTimeMs >= data.targetTimeSeconds.toLong() * 1000L)
        )

        if (data.isPersonalBest) {
            val pbLabel = context.getString(R.string.personal_best_badge)
            val pbTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = 28f * s
                letterSpacing = 0.06f
                color = ShareImagePalette.PbBadgeText
            }
            val pbW = pbTextPaint.measureText(pbLabel) + 42f * s
            val pbRect = RectF(right - pbW, top, right, top + pillH)
            val pbBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    pbRect.left, pbRect.top, pbRect.right, pbRect.bottom,
                    ShareImagePalette.PbBadgeGradStart, ShareImagePalette.PbBadgeGradEnd,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(pbRect, pillH / 2f, pillH / 2f, pbBgPaint)
            canvas.drawText(
                pbLabel,
                pbRect.left + 21f * s,
                pbRect.centerY() + 10f * s,
                pbTextPaint
            )

            val availW = pbRect.left - pillRect.right - 24f * s
            if (availW > 180f * s) {
                val shortDate = TimeFormatter.formatDateUpper(data.timestampMs)
                val dw = datePaint.measureText(shortDate)
                if (dw <= availW) {
                    canvas.drawText(shortDate, pillRect.right + 16f * s, pillRect.centerY() + 8f * s, datePaint)
                }
            }
        } else if (isTargetMet) {
            val achievedLabel = context.getString(R.string.target_achieved_short)
            val achievedTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = displayFont
                textSize = 26f * s
                letterSpacing = 0.06f
                color = ShareImagePalette.HealthLiveText
            }
            val achievedW = achievedTextPaint.measureText(achievedLabel) + 38f * s
            val achievedRect = RectF(right - achievedW, top, right, top + pillH)
            val achievedBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ShareImagePalette.HealthLiveBg
            }
            val achievedBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * s
                color = ShareImagePalette.HealthLiveText
            }
            canvas.drawRoundRect(achievedRect, pillH / 2f, pillH / 2f, achievedBg)
            canvas.drawRoundRect(achievedRect, pillH / 2f, pillH / 2f, achievedBorder)
            canvas.drawText(
                achievedLabel,
                achievedRect.left + 19f * s,
                achievedRect.centerY() + 9f * s,
                achievedTextPaint
            )

            val availW = achievedRect.left - pillRect.right - 24f * s
            if (availW > 180f * s) {
                val shortDate = TimeFormatter.formatDateUpper(data.timestampMs)
                val dw = datePaint.measureText(shortDate)
                if (dw <= availW) {
                    canvas.drawText(shortDate, pillRect.right + 16f * s, pillRect.centerY() + 8f * s, datePaint)
                }
            }
        } else {
            datePaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(dateText, right, pillRect.centerY() + 8f * s, datePaint)
        }
    }

    fun drawPromoFooter(
        context: Context,
        canvas: Canvas,
        rect: RectF,
        palette: HighlightRenderPalette,
        displayFont: Typeface,
        bodyBoldFont: Typeface,
        s: Float
    ) {
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (palette.isTransparentSticker) ShareImagePalette.FooterStickerBg else palette.surface
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(palette.accent, 0.55f)
            style = Paint.Style.STROKE
            strokeWidth = 2f * s
        }
        canvas.drawRoundRect(rect, 26f * s, 26f * s, pillBg)
        canvas.drawRoundRect(rect, 26f * s, 26f * s, pillBorder)

        val markCx = rect.left + 48f * s
        val markCy = rect.centerY()
        drawDeltaRunChronographMark(
            context = context,
            canvas = canvas,
            cx = markCx,
            cy = markCy,
            sizePx = 56f * s,
            accentColor = palette.accent,
            secondaryColor = palette.accentSecondary,
            handColor = palette.primaryText
        )

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = 40f * s
            letterSpacing = 0.08f
            color = palette.primaryText
        }
        canvas.drawText("DELTARUN", rect.left + 88f * s, rect.centerY() + 14f * s, brandPaint)

        val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 20f * s
            letterSpacing = 0.04f
            textAlign = Paint.Align.RIGHT
            color = palette.accent
        }
        canvas.drawText(
            context.getString(R.string.share_img_promo_cta),
            rect.right - 26f * s,
            rect.centerY() + 7f * s,
            ctaPaint
        )
    }

    @Volatile
    private var cachedRoundBrandLogo: Bitmap? = null

    internal fun loadBrandLogoBitmap(context: Context): Bitmap? {
        cachedRoundBrandLogo?.takeIf { !it.isRecycled }?.let { return it }
        return synchronized(this) {
            cachedRoundBrandLogo?.takeIf { !it.isRecycled } ?: runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.deltarun_brand_logo_round)
            }.getOrNull()?.also { cachedRoundBrandLogo = it }
        }
    }

    fun drawDeltaRunChronographMark(
        context: Context,
        canvas: Canvas,
        cx: Float,
        cy: Float,
        sizePx: Float,
        accentColor: Int,
        secondaryColor: Int,
        handColor: Int = accentColor,
        sweepDegrees: Float = 265f,
        shadow: Boolean = false,
        shadowColor: Int = ShareImagePalette.ShadowDark
    ) {
        val brandBitmap = loadBrandLogoBitmap(context)
        if (brandBitmap != null) {
            val radius = sizePx * 0.5f
            if (shadow) {
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.TRANSPARENT
                    setShadowLayer(sizePx * 0.14f, 0f, sizePx * 0.04f, shadowColor)
                }
                canvas.drawCircle(cx, cy, radius * 0.94f, shadowPaint)
            }
            val dst = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(brandBitmap, null, dst, bmpPaint)
            return
        }
        val strokeW = (sizePx * 0.095f).coerceAtLeast(2.2f)
        val centerY = cy + sizePx * 0.04f
        val radius = sizePx * 0.36f
        val crownTop = centerY - radius - sizePx * 0.13f

        fun makeStrokePaint(colorInt: Int, width: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            if (shadow) setShadowLayer(sizePx * 0.12f, 0f, 2f, shadowColor)
        }

        val crownPaint = makeStrokePaint(accentColor, strokeW * 0.9f)
        canvas.drawLine(cx, centerY - radius, cx, crownTop, crownPaint)
        val tBarPaint = makeStrokePaint(accentColor, strokeW * 1.05f)
        canvas.drawLine(cx - sizePx * 0.09f, crownTop, cx + sizePx * 0.09f, crownTop, tBarPaint)

        val pusherRad = Math.toRadians(-45.0)
        val pCos = kotlin.math.cos(pusherRad).toFloat()
        val pSin = kotlin.math.sin(pusherRad).toFloat()
        val pusherPaint = makeStrokePaint(secondaryColor, strokeW * 0.8f)
        canvas.drawLine(
            cx + radius * pCos,
            centerY + radius * pSin,
            cx + (radius + sizePx * 0.095f) * pCos,
            centerY + (radius + sizePx * 0.095f) * pSin,
            pusherPaint
        )

        val baseRingPaint = makeStrokePaint(adjustAlpha(secondaryColor, 0.28f), strokeW)
        canvas.drawCircle(cx, centerY, radius, baseRingPaint)

        val arcRect = RectF(cx - radius, centerY - radius, cx + radius, centerY + radius)
        val arcPaint = makeStrokePaint(accentColor, strokeW)
        canvas.drawArc(arcRect, -90f, sweepDegrees, false, arcPaint)

        val handRad = Math.toRadians(-52.0)
        val handEndX = cx + (radius * 0.65f * kotlin.math.cos(handRad)).toFloat()
        val handEndY = centerY + (radius * 0.65f * kotlin.math.sin(handRad)).toFloat()
        val handPaint = makeStrokePaint(handColor, strokeW * 0.78f)
        canvas.drawLine(cx, centerY, handEndX, handEndY, handPaint)

        val pivotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, centerY, strokeW * 0.72f, pivotPaint)
    }

    fun loadFontSafe(context: Context, fontRes: Int, fallback: Typeface): Typeface {
        return try {
            ResourcesCompat.getFont(context, fontRes) ?: fallback
        } catch (t: Throwable) {
            DeltaRunLog.w("RunHighlightRenderer", "Failed loading fontRes=$fontRes; using fallback", t)
            fallback
        }
    }

    fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun fitTextSizeToWidth(paint: Paint, text: String, maxWidth: Float, minSizePx: Float) {
        if (text.isEmpty() || maxWidth <= 0f) return
        var currentSize = paint.textSize
        while (currentSize > minSizePx && paint.measureText(text) > maxWidth) {
            currentSize -= 2f
            paint.textSize = currentSize.coerceAtLeast(minSizePx)
        }
    }

    fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.length > 3 && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return "$trimmed…"
    }
}
