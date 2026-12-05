package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.model.RoutePoint
import com.example.ui.theme.LocalAthletimerColors
import kotlin.math.cos
import kotlin.math.max

@Composable
fun RouteTraceCanvas(
    points: List<RoutePoint>,
    isActive: Boolean,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalAthletimerColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "route_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier.background(
            brush = Brush.linearGradient(
                colors = listOf(
                    colors.secondaryBackground,
                    colors.maroonSurface.copy(alpha = if (colors.isDark) 0.42f else 0.10f)
                )
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // Subtle coordinate grid
            val gridSteps = if (compact) 3 else 5
            val gridColor = colors.divider.copy(alpha = 0.45f)
            for (i in 1 until gridSteps) {
                val x = (w / gridSteps) * i
                val y = (h / gridSteps) * i
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }

            if (points.isEmpty()) return@Canvas

            val pad = if (compact) 10.dp.toPx() else 18.dp.toPx()
            val usableW = (w - pad * 2f).coerceAtLeast(1f)
            val usableH = (h - pad * 2f).coerceAtLeast(1f)

            val centerLat = points.map { it.latitude }.average()
            val lonScale = cos(Math.toRadians(centerLat)).coerceIn(0.2, 1.0)

            val xs = points.map { it.longitude * lonScale }
            val ys = points.map { it.latitude }

            val minX = xs.minOrNull() ?: 0.0
            val maxX = xs.maxOrNull() ?: 0.0
            val minY = ys.minOrNull() ?: 0.0
            val maxY = ys.maxOrNull() ?: 0.0

            val spanX = max(maxX - minX, 1e-5)
            val spanY = max(maxY - minY, 1e-5)
            val scale = minOf(usableW / spanX.toFloat(), usableH / spanY.toFloat())
            val drawnW = spanX.toFloat() * scale
            val drawnH = spanY.toFloat() * scale
            val offsetX = pad + (usableW - drawnW) / 2f
            val offsetY = pad + (usableH - drawnH) / 2f

            val mapped = points.indices.map { i ->
                val px = offsetX + ((xs[i] - minX).toFloat() * scale)
                val py = offsetY + drawnH - ((ys[i] - minY).toFloat() * scale)
                Offset(px, py)
            }

            if (mapped.size >= 2) {
                val path = Path().apply {
                    moveTo(mapped.first().x, mapped.first().y)
                    for (i in 1 until mapped.size) {
                        lineTo(mapped[i].x, mapped[i].y)
                    }
                }
                // Soft glow under polyline
                drawPath(
                    path = path,
                    color = colors.secondaryAccent.copy(alpha = 0.34f),
                    style = Stroke(
                        width = if (compact) 5.dp.toPx() else 8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                // Crisp foreground route trace
                drawPath(
                    path = path,
                    color = colors.accent,
                    style = Stroke(
                        width = if (compact) 2.5.dp.toPx() else 3.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            val start = mapped.first()
            val end = mapped.last()

            // Start anchor dot
            drawCircle(
                color = colors.secondaryAccent,
                radius = if (compact) 3.5.dp.toPx() else 5.dp.toPx(),
                center = start
            )

            // Current / End dot with live pulse when active
            if (isActive && animationsEnabled) {
                drawCircle(
                    color = colors.accent.copy(alpha = pulseAlpha),
                    radius = (if (compact) 5.dp.toPx() else 7.dp.toPx()) * pulseScale,
                    center = end
                )
            }
            drawCircle(
                color = Color.White,
                radius = if (compact) 4.dp.toPx() else 6.dp.toPx(),
                center = end
            )
            drawCircle(
                color = if (isActive) colors.danger else colors.accent,
                radius = if (compact) 2.5.dp.toPx() else 4.dp.toPx(),
                center = end
            )
        }
    }
}
