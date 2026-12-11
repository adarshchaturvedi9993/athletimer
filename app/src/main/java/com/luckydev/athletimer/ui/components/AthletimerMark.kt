package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AthletimerMark(
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    sweepDegrees: Float = 265f
) {
    Canvas(modifier = modifier) {
        val minDim = size.minDimension
        val strokeWidth = minDim * 0.095f
        val center = Offset(size.width / 2f, size.height * 0.54f)
        val radius = minDim * 0.36f

        // Top crown stem
        val crownTop = center.y - radius - minDim * 0.13f
        drawLine(
            color = accentColor,
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, crownTop),
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentColor,
            start = Offset(center.x - minDim * 0.09f, crownTop),
            end = Offset(center.x + minDim * 0.09f, crownTop),
            strokeWidth = strokeWidth * 1.05f,
            cap = StrokeCap.Round
        )

        // Angled side pusher
        val pusherAngle = Math.toRadians(-45.0)
        val pusherStart = Offset(
            center.x + (radius * cos(pusherAngle)).toFloat(),
            center.y + (radius * sin(pusherAngle)).toFloat()
        )
        val pusherEnd = Offset(
            center.x + ((radius + minDim * 0.095f) * cos(pusherAngle)).toFloat(),
            center.y + ((radius + minDim * 0.095f) * sin(pusherAngle)).toFloat()
        )
        drawLine(
            color = secondaryColor,
            start = pusherStart,
            end = pusherEnd,
            strokeWidth = strokeWidth * 0.8f,
            cap = StrokeCap.Round
        )

        // Outer base ring
        drawCircle(
            color = secondaryColor.copy(alpha = 0.28f),
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Dynamic accent arc
        drawArc(
            color = accentColor,
            startAngle = -90f,
            sweepAngle = sweepDegrees,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Chronograph hand
        val handAngle = Math.toRadians(-52.0)
        val handEnd = Offset(
            center.x + (radius * 0.65f * cos(handAngle)).toFloat(),
            center.y + (radius * 0.65f * sin(handAngle)).toFloat()
        )
        drawLine(
            color = accentColor,
            start = center,
            end = handEnd,
            strokeWidth = strokeWidth * 0.78f,
            cap = StrokeCap.Round
        )

        // Center pivot
        drawCircle(
            color = secondaryColor,
            radius = strokeWidth * 0.72f,
            center = center
        )
    }
}
