package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

/**
 * Full-screen atmospheric radial lighting canvas that gives translucent glass panels
 * rich depth without visual clutter, preserving DeltaRun's Burgundy & Cream palette.
 */
@Composable
fun DeltaRunAtmosphericCanvas(
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val baseBg = colors.background
    val glowPrimary = colors.ambientGlowPrimary
    val glowSecondary = colors.ambientGlowSecondary
    val subtleAccent = colors.secondaryAccent.copy(alpha = if (colors.isDark) 0.08f else 0.07f)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        val w = size.width
        val h = size.height
        val radiusTop = maxOf(w, h) * 0.62f
        val radiusBottom = maxOf(w, h) * 0.68f

        // Top-left kinetic crimson/rose bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowPrimary, glowPrimary.copy(alpha = 0f)),
                center = Offset(w * 0.16f, h * 0.08f),
                radius = radiusTop
            ),
            radius = radiusTop,
            center = Offset(w * 0.16f, h * 0.08f)
        )

        // Mid-right warm burgundy/champagne depth bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowSecondary, glowSecondary.copy(alpha = 0f)),
                center = Offset(w * 0.90f, h * 0.44f),
                radius = radiusBottom * 0.78f
            ),
            radius = radiusBottom * 0.78f,
            center = Offset(w * 0.90f, h * 0.44f)
        )

        // Lower-left subtle ambient counterweight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(subtleAccent, subtleAccent.copy(alpha = 0f)),
                center = Offset(w * 0.20f, h * 0.88f),
                radius = radiusBottom * 0.72f
            ),
            radius = radiusBottom * 0.72f,
            center = Offset(w * 0.20f, h * 0.88f)
        )
    }
}

@Composable
fun rememberGlassBorderBrush(
    highlighted: Boolean = false,
    accentColor: Color = LocalDeltaRunColors.current.accent
): Brush {
    val colors = LocalDeltaRunColors.current
    return remember(colors, highlighted, accentColor) {
        if (highlighted) {
            Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (colors.isDark) 0.72f else 0.68f),
                    colors.glassRimTop,
                    accentColor.copy(alpha = if (colors.isDark) 0.34f else 0.28f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    colors.glassRimTop,
                    colors.glassRimBottom
                )
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    elevated: Boolean = false,
    highlighted: Boolean = false,
    accentColor: Color = LocalDeltaRunColors.current.accent,
    borderWidth: Dp = if (highlighted) 1.15.dp else 0.85.dp,
    tintOverlay: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val baseFill = if (elevated) colors.glassFillElevated else colors.glassFill
    val borderBrush = rememberGlassBorderBrush(highlighted = highlighted, accentColor = accentColor)
    val sheenBrush = remember(colors, elevated, tintOverlay) {
        Brush.verticalGradient(
            colors = listOf(
                colors.glassSheen,
                Color.Transparent,
                tintOverlay
            )
        )
    }

    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = baseFill,
        shadowElevation = if (colors.isDark) 0.dp else if (elevated) 6.dp else 3.dp,
        border = BorderStroke(width = borderWidth, brush = borderBrush)
    ) {
        Box(
            modifier = Modifier.background(sheenBrush),
            content = content
        )
    }
}

@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    containerColor: Color? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 0.8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val bg = containerColor ?: colors.glassFillSubtle
    val borderBrush = if (borderColor != null) {
        Brush.linearGradient(listOf(borderColor.copy(alpha = 0.72f), borderColor.copy(alpha = 0.25f)))
    } else {
        rememberGlassBorderBrush()
    }
    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = bg,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
        border = BorderStroke(borderWidth, borderBrush)
    ) {
        Box(content = content)
    }
}
