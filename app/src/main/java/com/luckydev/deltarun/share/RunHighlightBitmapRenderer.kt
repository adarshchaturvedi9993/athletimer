package com.luckydev.deltarun.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.luckydev.deltarun.R
import com.luckydev.deltarun.share.ShareRendererDrawingHelpers.adjustAlpha
import com.luckydev.deltarun.share.ShareRendererDrawingHelpers.ellipsizeText
import com.luckydev.deltarun.share.ShareRendererDrawingHelpers.loadFontSafe
import java.util.Locale

object RunHighlightBitmapRenderer {

    fun render(
        context: Context,
        data: HighlightShareData,
        config: HighlightShareConfig,
        mapSnapshots: RouteMapSnapshots = RouteMapSnapshots(),
        scaleFactor: Float = 1f
    ): Bitmap {
        config.templateStyle?.let { templateStyle ->
            return TemplateGalleryRenderer.renderTemplate(
                context = context,
                data = data,
                config = config,
                style = templateStyle,
                mapSnapshots = mapSnapshots,
                scaleFactor = scaleFactor
            )
        }
        val ratio = config.aspectRatio
        val width = (ratio.widthPx * scaleFactor).toInt().coerceAtLeast(360)
        val height = (ratio.heightPx * scaleFactor).toInt().coerceAtLeast(360)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val displayFont = Typeface.create(
            loadFontSafe(context, R.font.sora, Typeface.DEFAULT_BOLD),
            Typeface.BOLD
        )
        val bodyFont = loadFontSafe(context, R.font.roboto_condensed, Typeface.DEFAULT)
        val bodyBoldFont = Typeface.create(bodyFont, Typeface.BOLD)
        val palette = ShareRendererDrawingHelpers.paletteFor(config.theme)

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

        val headerY = when (ratio) {
            HighlightAspectRatio.STORY_9_16 -> 84f * s
            HighlightAspectRatio.FEED_4_5 -> 62f * s
            HighlightAspectRatio.SQUARE_1_1 -> 52f * s
        }
        ShareRendererDrawingHelpers.drawTopHeader(
            context = context,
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

        val headlineTop = headerY + 76f * s
        val headlineText = config.headline.trim().ifEmpty { data.defaultHeadline(context) }.uppercase(Locale.getDefault())
        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = displayFont
            textSize = (if (ratio == HighlightAspectRatio.SQUARE_1_1) 64f else 74f) * s
            letterSpacing = 0.04f
            color = palette.primaryText
            if (palette.isTransparentSticker) {
                setShadowLayer(10f * s, 0f, 3f * s, ShareImagePalette.ShadowTextSticker)
            }
        }
        val clippedHeadline = ellipsizeText(headlineText, headlinePaint, width - pad * 2f)
        canvas.drawText(clippedHeadline, pad, headlineTop + 56f * s, headlinePaint)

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
        val mapTop = headlineTop + 86f * s
        val mapBottom = (statsTop - 26f * s).coerceAtLeast(mapTop + 260f * s)
        val mapRect = RectF(pad, mapTop, width - pad, mapBottom)

        RunHighlightMapStage.drawMapHighlightStage(
            context = context,
            canvas = canvas,
            rect = mapRect,
            data = data,
            palette = palette,
            config = config,
            mapSnapshots = mapSnapshots,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )

        val statsRect = RectF(pad, statsTop, width - pad, footerTop - 24f * s)
        RunHighlightTrackAndDeckLayout.drawTelemetryDeck(
            context = context,
            canvas = canvas,
            rect = statsRect,
            data = data,
            config = config,
            palette = palette,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )

        if (config.showPromoFooter) {
            val footerRect = RectF(pad, footerTop, width - pad, footerTop + footerHeight)
            ShareRendererDrawingHelpers.drawPromoFooter(
                context = context,
                canvas = canvas,
                rect = footerRect,
                palette = palette,
                displayFont = displayFont,
                bodyBoldFont = bodyBoldFont,
                s = s
            )
        }

        return bitmap
    }

    internal fun drawDeltaRunChronographMark(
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
    ) = ShareRendererDrawingHelpers.drawDeltaRunChronographMark(
        context = context,
        canvas = canvas,
        cx = cx,
        cy = cy,
        sizePx = sizePx,
        accentColor = accentColor,
        secondaryColor = secondaryColor,
        handColor = handColor,
        sweepDegrees = sweepDegrees,
        shadow = shadow,
        shadowColor = shadowColor
    )
}
