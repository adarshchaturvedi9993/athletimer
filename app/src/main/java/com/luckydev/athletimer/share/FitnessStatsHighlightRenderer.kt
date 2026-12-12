package com.luckydev.athletimer.share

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
import com.luckydev.athletimer.R
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.adjustAlpha
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.ellipsizeText
import com.luckydev.athletimer.share.ShareRendererDrawingHelpers.loadFontSafe
import java.util.Locale

object FitnessStatsHighlightRenderer {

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
        val palette = FitnessStatsStageRenderer.paletteFor(config.theme)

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
        FitnessStatsStageRenderer.drawTopHeader(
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
        val stageTop = headlineTop + 86f * s
        val stageBottom = (statsTop - 26f * s).coerceAtLeast(stageTop + 260f * s)
        val stageRect = RectF(pad, stageTop, width - pad, stageBottom)

        FitnessStatsStageRenderer.drawFitnessStage(
            context = context,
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

        val statsRect = RectF(pad, statsTop, width - pad, footerTop - 24f * s)
        FitnessStatsStageRenderer.drawStatsDeck(
            context = context,
            canvas = canvas,
            rect = statsRect,
            data = data,
            showSecondary = config.showSecondaryMetrics,
            palette = palette,
            displayFont = displayFont,
            bodyBoldFont = bodyBoldFont,
            s = s
        )

        if (config.showPromoFooter) {
            drawPromoFooter(
                context = context,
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

    private fun drawPromoFooter(
        context: Context,
        canvas: Canvas,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
        data: FitnessStatsShareData,
        palette: FitnessStatsPalette,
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
        val subText = if (data.isHealthConnectLive) {
            context.getString(R.string.share_img_hc_telemetry)
        } else {
            context.getString(R.string.share_img_complete_tracker)
        }
        canvas.drawText(subText, markRect.right + 16f * s, cy + 26f * s, subPaint)

        val ctaText = context.getString(R.string.share_img_android_app)
        val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyBoldFont
            textSize = 18f * s
            letterSpacing = 0.06f
            color = palette.accent
        }
        val ctaW = ctaPaint.measureText(ctaText)
        canvas.drawText(ctaText, right - ctaW, cy + 6f * s, ctaPaint)
    }
}
