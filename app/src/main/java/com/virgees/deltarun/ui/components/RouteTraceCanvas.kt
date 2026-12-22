package com.virgees.deltarun.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.RoutePoint
import com.virgees.deltarun.ui.theme.DeltaRunTrackAccent
import com.virgees.deltarun.ui.theme.DeltaRunTrackGlow
import com.virgees.deltarun.ui.theme.EmeraldSuccess
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.MapNoirWave
import com.virgees.deltarun.ui.theme.MapSlateDark
import com.virgees.deltarun.ui.theme.MapSlateLight
import com.virgees.deltarun.ui.theme.MapSlateMid
import com.virgees.deltarun.ui.theme.SkyHydration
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
    val colors = LocalDeltaRunColors.current
    val pulseState: Pair<Float, Float> = if (isActive && animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "route_pulse")
        val pulseScale by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 2.15f,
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
        pulseScale to pulseAlpha
    } else {
        1f to 0f
    }
    val pulseScale = pulseState.first
    val pulseAlpha = pulseState.second

    val backdropBrush = if (colors.isDark) {
        if (compact) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1A070D),
                    Color(0xFF120408)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    MapSlateDark,
                    MapSlateMid,
                    MapSlateLight
                )
            )
        }
    } else {
        Brush.linearGradient(
            colors = listOf(
                colors.secondaryBackground,
                colors.maroonSurface.copy(alpha = 0.08f)
            )
        )
    }

    Box(modifier = modifier.background(brush = backdropBrush)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (!w.isFinite() || !h.isFinite() || w <= 2f || h <= 2f) return@Canvas

            // Subtle architectural coordinate grid + crosshairs for full route views
            if (!compact) {
                val gridSteps = 6
                val gridColor = if (colors.isDark) MapNoirWave else colors.divider.copy(alpha = 0.45f)
                val tickColor = if (colors.isDark) SkyHydration.copy(alpha = 0.22f) else colors.accent.copy(alpha = 0.25f)
                val tickArm = 4.dp.toPx()

                for (i in 1 until gridSteps) {
                    val x = (w / gridSteps) * i
                    val y = (h / gridSteps) * i
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                for (ix in 1 until gridSteps) {
                    val x = (w / gridSteps) * ix
                    for (iy in 1 until gridSteps) {
                        val y = (h / gridSteps) * iy
                        drawLine(tickColor, Offset(x - tickArm, y), Offset(x + tickArm, y), strokeWidth = 1.2.dp.toPx())
                        drawLine(tickColor, Offset(x, y - tickArm), Offset(x, y + tickArm), strokeWidth = 1.2.dp.toPx())
                    }
                }
            }

            val finitePoints = points.filter { it.latitude.isFinite() && it.longitude.isFinite() }
            if (finitePoints.isEmpty()) return@Canvas

            val pad = if (compact) 10.dp.toPx() else 18.dp.toPx()
            val usableW = (w - pad * 2f).coerceAtLeast(1f)
            val usableH = (h - pad * 2f).coerceAtLeast(1f)

            val centerLat = finitePoints.map { it.latitude }.average()
            val lonScale = cos(Math.toRadians(centerLat)).coerceIn(0.2, 1.0)

            val xs = finitePoints.map { it.longitude * lonScale }
            val ys = finitePoints.map { it.latitude }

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

            val mapped = finitePoints.indices.map { i ->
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
                // DeltaRun crimson track glow + crisp white halo + vibrant rose core
                drawPath(
                    path = path,
                    color = DeltaRunTrackAccent.copy(alpha = 0.28f),
                    style = Stroke(
                        width = if (compact) 6.dp.toPx() else 10.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = if (colors.isDark) 0.85f else 0.92f),
                    style = Stroke(
                        width = if (compact) 3.8.dp.toPx() else 5.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(colors = listOf(DeltaRunTrackAccent, DeltaRunTrackGlow)),
                    style = Stroke(
                        width = if (compact) 2.4.dp.toPx() else 3.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            val start = mapped.first()
            val end = mapped.last()

            // Emerald start anchor with white collar
            drawCircle(
                color = Color.White,
                radius = if (compact) 4.2.dp.toPx() else 5.8.dp.toPx(),
                center = start
            )
            drawCircle(
                color = EmeraldSuccess,
                radius = if (compact) 2.8.dp.toPx() else 3.8.dp.toPx(),
                center = start
            )

            // Current / End dot with live pulse when active
            if (isActive && animationsEnabled) {
                drawCircle(
                    color = DeltaRunTrackAccent.copy(alpha = pulseAlpha),
                    radius = (if (compact) 5.dp.toPx() else 7.dp.toPx()) * pulseScale,
                    center = end
                )
            }
            drawCircle(
                color = if (compact) Color(0xFFFFF1E6) else Color.White,
                radius = if (compact) 4.0.dp.toPx() else 6.dp.toPx(),
                center = end
            )
            if (!compact) {
                drawCircle(
                    color = DeltaRunTrackAccent,
                    radius = 4.dp.toPx(),
                    center = end
                )
            }
        }
        val hasFinitePoints = points.any { it.latitude.isFinite() && it.longitude.isFinite() }
        if (!hasFinitePoints && !compact) {
            Text(
                text = stringResource(
                    if (isActive) R.string.route_waiting_gps_fix else R.string.route_no_gps_trail
                ),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colors.secondaryText.copy(alpha = 0.85f)
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp)
            )
        }
    }
}
