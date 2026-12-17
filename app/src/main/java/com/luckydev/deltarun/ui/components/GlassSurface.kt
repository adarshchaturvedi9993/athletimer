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
    val subtleAccent = colors.secondaryAccent.copy(alpha = if (colors.isDark) 0.11f else 0.16f)
    val coolHighlight = if (colors.isDark) {
        colors.waterAccent.copy(alpha = 0.05f)
    } else {
        colors.goldMedal.copy(alpha = 0.14f)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        baseBg,
                        colors.secondaryBackground.copy(alpha = if (colors.isDark) 0.92f else 0.78f),
                        baseBg
                    )
                )
            )
    ) {
        val w = size.width
        val h = size.height
        val radiusTop = maxOf(w, h) * 0.64f
        val radiusBottom = maxOf(w, h) * 0.70f

        // Top-left kinetic crimson/rose bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowPrimary, glowPrimary.copy(alpha = 0f)),
                center = Offset(w * 0.14f, h * 0.10f),
                radius = radiusTop
            ),
            radius = radiusTop,
            center = Offset(w * 0.14f, h * 0.10f)
        )

        // Mid-right warm burgundy/champagne depth bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowSecondary, glowSecondary.copy(alpha = 0f)),
                center = Offset(w * 0.92f, h * 0.42f),
                radius = radiusBottom * 0.80f
            ),
            radius = radiusBottom * 0.80f,
            center = Offset(w * 0.92f, h * 0.42f)
        )

        // Soft upper-right luminous specular mist for Light & Dark glass refraction
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(coolHighlight, Color.Transparent),
                center = Offset(w * 0.78f, h * 0.08f),
                radius = radiusTop * 0.56f
            ),
            radius = radiusTop * 0.56f,
            center = Offset(w * 0.78f, h * 0.08f)
        )

        // Lower-left ambient counterweight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(subtleAccent, subtleAccent.copy(alpha = 0f)),
                center = Offset(w * 0.18f, h * 0.86f),
                radius = radiusBottom * 0.74f
            ),
            radius = radiusBottom * 0.74f,
            center = Offset(w * 0.18f, h * 0.86f)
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
                    colors.glassRimTop,
                    accentColor.copy(alpha = if (colors.isDark) 0.72f else 0.54f),
                    accentColor.copy(alpha = if (colors.isDark) 0.28f else 0.24f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    colors.glassRimTop,
                    colors.glassRimTop.copy(alpha = if (colors.isDark) 0.18f else 0.52f),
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
    borderWidth: Dp = if (highlighted) 1.25.dp else 1.0.dp,
    tintOverlay: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val baseFill = if (elevated) colors.glassFillElevated else colors.glassFill
    val borderBrush = rememberGlassBorderBrush(highlighted = highlighted, accentColor = accentColor)
    val sheenBrush = remember(colors, elevated, tintOverlay) {
        Brush.linearGradient(
            colors = listOf(
                colors.glassSheen,
                colors.glassSheen.copy(alpha = colors.glassSheen.alpha * 0.25f),
                Color.Transparent,
                if (tintOverlay != Color.Transparent) {
                    tintOverlay
                } else if (colors.isDark) {
                    Color.Transparent
                } else {
                    colors.ambientGlowPrimary.copy(alpha = 0.08f)
                }
            )
        )
    }

    // Avoid opaque Material gray shadowElevation smudges beneath translucent Light glass surfaces
    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = baseFill,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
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
    borderWidth: Dp = 0.9.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val bg = containerColor ?: colors.glassFillSubtle
    val borderBrush = if (borderColor != null) {
        Brush.linearGradient(
            listOf(
                colors.glassRimTop.copy(alpha = if (colors.isDark) 0.45f else 0.92f),
                borderColor.copy(alpha = 0.55f),
                borderColor.copy(alpha = 0.24f)
            )
        )
    } else {
        rememberGlassBorderBrush()
    }
    val innerSheen = remember(colors) {
        Brush.verticalGradient(
            colors = listOf(
                colors.glassSheen.copy(alpha = colors.glassSheen.alpha * 0.72f),
                Color.Transparent
            )
        )
    }
    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = bg,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(borderWidth, borderBrush)
    ) {
        Box(
            modifier = Modifier.background(innerSheen),
            content = content
        )
    }
}
