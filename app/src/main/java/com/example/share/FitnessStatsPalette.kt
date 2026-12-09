package com.example.share

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface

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

internal fun fitnessStatsPaletteFor(theme: HighlightCardTheme): FitnessStatsPalette = when (theme) {
    HighlightCardTheme.SATELLITE_CRIMSON -> FitnessStatsPalette(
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
    HighlightCardTheme.DRONE_MONO -> FitnessStatsPalette(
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
    HighlightCardTheme.EDITORIAL_CREAM -> FitnessStatsPalette(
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
    HighlightCardTheme.TRANSPARENT_STICKER -> FitnessStatsPalette(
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

internal fun drawFitnessPromoFooter(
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
    val markSize = 44f * s
    val markRect = RectF(left, cy - markSize / 2f, left + markSize, cy + markSize / 2f)
    val markBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
    canvas.drawRoundRect(markRect, 12f * s, 12f * s, markBg)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.5f * s
        color = palette.badgeTextOnAccent
    }
    canvas.drawCircle(markRect.centerX(), markRect.centerY() + 2f * s, markSize * 0.27f, ringPaint)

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
