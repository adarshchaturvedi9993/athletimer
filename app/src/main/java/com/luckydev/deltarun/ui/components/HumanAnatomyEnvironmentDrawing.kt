package com.luckydev.deltarun.ui.components

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal fun DrawScope.drawStudioEnvironment(
    path: Path,
    cx: Float,
    groundY: Float,
    unit: Float,
    activeGlow: Color,
    guideColor: Color,
    pose: HumanAvatarPose
) {
    if (size.width <= 2f || size.height <= 2f || unit <= 0.5f) return

    // 1. Studio atmospheric gradient with soft overhead key-light from upper-left
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.08f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.16f)
            ),
            startY = 0f,
            endY = size.height.coerceAtLeast(1f)
        )
    )

    val lightShiftX = -pose.forwardCamX * unit * 0.22f
    val keyCenter = Offset(cx + lightShiftX - unit * 0.35f, groundY - unit * 1.75f)
    val keyLightRadius = (unit * 2.85f).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.14f),
                activeGlow.copy(alpha = 0.11f),
                HumanAnatomyPalette.SingletMid.copy(alpha = 0.04f),
                Color.Transparent
            ),
            center = keyCenter,
            radius = keyLightRadius
        ),
        radius = keyLightRadius,
        center = keyCenter
    )

    // Studio horizon baseboard line
    val horizonY = groundY - unit * 0.22f
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                guideColor.copy(alpha = 0.22f),
                guideColor.copy(alpha = 0.22f),
                Color.Transparent
            )
        ),
        start = Offset(0f, horizonY),
        end = Offset(size.width, horizonY),
        strokeWidth = 1.dp.toPx()
    )

    // Perspective rubberized track floor below horizon
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                guideColor.copy(alpha = 0.09f),
                Color.Black.copy(alpha = 0.18f)
            ),
            startY = horizonY,
            endY = maxOf(size.height, horizonY + 1f)
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(size.width, (size.height - horizonY).coerceAtLeast(0f))
    )

    // 2. 3D Shaded Turntable Disc beneath athlete
    val ringW = unit * 2.20f
    val ringH = unit * 0.36f
    val discTopLeft = Offset(cx - ringW * 0.5f, groundY - ringH * 0.42f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                guideColor.copy(alpha = 0.14f),
                guideColor.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = Offset(cx, groundY + ringH * 0.06f),
            radius = (ringW * 0.55f).coerceAtLeast(1f)
        ),
        topLeft = discTopLeft,
        size = Size(ringW, ringH)
    )
    // Inner reference ring + outer turntable rim
    drawOval(
        color = guideColor.copy(alpha = 0.16f),
        topLeft = Offset(cx - ringW * 0.34f, groundY - ringH * 0.26f),
        size = Size(ringW * 0.68f, ringH * 0.64f),
        style = Stroke(width = 0.9.dp.toPx())
    )
    drawOval(
        color = guideColor.copy(alpha = 0.26f),
        topLeft = discTopLeft,
        size = Size(ringW, ringH),
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Subtle degree ticks around turntable edge
    val yawRad = pose.cameraYawDeg * (PI / 180.0)
    for (degStep in 0 until 360 step 45) {
        val tickAngle = degStep * (PI / 180.0) - yawRad
        val cosA = cos(tickAngle).toFloat()
        val sinA = sin(tickAngle).toFloat()
        val tx = cx + ringW * 0.5f * sinA
        val ty = groundY + ringH * 0.08f + ringH * 0.5f * cosA * 0.92f
        val isFront = degStep == 0
        drawCircle(
            color = if (isFront) activeGlow.copy(alpha = 0.85f) else guideColor.copy(alpha = 0.35f),
            radius = if (isFront) 3.dp.toPx() else 1.5.dp.toPx(),
            center = Offset(tx, ty)
        )
    }

    // 3. 3D Projected Floor Mat (if floor/lunge exercise) with beveled edge & subtle shadow
    val mat = pose.floorMatCorners
    if (mat.size == 4) {
        val dropOffset = 3.5.dp.toPx()
        path.reset()
        path.moveTo(mat[0].x, mat[0].y + dropOffset)
        path.lineTo(mat[1].x, mat[1].y + dropOffset)
        path.lineTo(mat[2].x, mat[2].y + dropOffset)
        path.lineTo(mat[3].x, mat[3].y + dropOffset)
        path.close()
        drawPath(
            path = path,
            color = Color.Black.copy(alpha = 0.28f)
        )

        path.reset()
        path.moveTo(mat[0].x, mat[0].y)
        path.lineTo(mat[1].x, mat[1].y)
        path.lineTo(mat[2].x, mat[2].y)
        path.lineTo(mat[3].x, mat[3].y)
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    HumanAnatomyPalette.SingletShadow.copy(alpha = 0.78f),
                    HumanAnatomyPalette.ShortsShadow.copy(alpha = 0.92f)
                )
            )
        )
        // Mat center alignment line
        drawLine(
            color = activeGlow.copy(alpha = 0.26f),
            start = Offset((mat[0].x + mat[1].x) * 0.5f, (mat[0].y + mat[1].y) * 0.5f),
            end = Offset((mat[2].x + mat[3].x) * 0.5f, (mat[2].y + mat[3].y) * 0.5f),
            strokeWidth = 1.dp.toPx()
        )
        drawPath(
            path = path,
            color = activeGlow.copy(alpha = 0.36f),
            style = Stroke(width = 1.2.dp.toPx())
        )
    } else {
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    guideColor.copy(alpha = 0.48f),
                    guideColor.copy(alpha = 0.48f),
                    Color.Transparent
                ),
                startX = size.width * 0.12f,
                endX = size.width * 0.88f
            ),
            start = Offset(size.width * 0.12f, groundY),
            end = Offset(size.width * 0.88f, groundY),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawFootContactShadows(
    pose: HumanAvatarPose,
    groundY: Float,
    unit: Float
) {
    if (unit <= 0.5f) return
    val lightCastShiftX = unit * 0.075f
    listOf(
        pose.leftAnkle to pose.leftToe,
        pose.rightAnkle to pose.rightToe
    ).forEach { (ankle, toe) ->
        val footHeight = (groundY - maxOf(ankle.y, toe.y)).coerceAtLeast(0f)
        val heightFactor = (1f - footHeight / (unit * 0.60f)).coerceIn(0f, 1f)
        if (heightFactor > 0.05f) {
            val midX = (ankle.x + toe.x) * 0.5f + lightCastShiftX * (1f - heightFactor * 0.65f)
            val footSpan = abs(toe.x - ankle.x).coerceAtLeast(unit * 0.14f)
            val shadowW = (footSpan + unit * 0.20f) * (0.78f + 0.22f * heightFactor)
            val shadowH = unit * 0.088f
            val shadowY = groundY + (maxOf(ankle.y, toe.y) - groundY) * 0.25f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.42f * heightFactor),
                        Color.Black.copy(alpha = 0.16f * heightFactor),
                        Color.Transparent
                    ),
                    center = Offset(midX, shadowY),
                    radius = (shadowW * 0.60f).coerceAtLeast(1f)
                ),
                topLeft = Offset(midX - shadowW * 0.5f, shadowY - shadowH * 0.5f),
                size = Size(shadowW, shadowH)
            )
        }
    }
}

internal fun DrawScope.drawMuscleFocus(
    center: Offset,
    accentColor: Color,
    secondaryColor: Color,
    unit: Float,
    pulse: Float
) {
    if (unit <= 0.5f) return
    val glowRadius = (unit * (0.22f + pulse * 0.07f)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.18f),
                secondaryColor.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = center
    )
    drawCircle(
        color = accentColor.copy(alpha = 0.34f - pulse * 0.12f),
        radius = (unit * (0.085f + pulse * 0.045f)).coerceAtLeast(0.5f),
        center = center,
        style = Stroke(width = 1.1.dp.toPx())
    )
}

internal fun DrawScope.drawArcArrowHead(
    center: Offset,
    radius: Float,
    angleDeg: Float,
    directionSign: Float,
    color: Color,
    arrowSize: Float
) {
    val rad = angleDeg * (PI / 180.0)
    val tip = Offset(
        center.x + (radius * cos(rad)).toFloat(),
        center.y + (radius * sin(rad)).toFloat()
    )
    val tx = (-sin(rad) * directionSign).toFloat()
    val ty = (cos(rad) * directionSign).toFloat()
    val rx = -ty
    val ry = tx

    drawLine(
        color = color.copy(alpha = 0.85f),
        start = tip,
        end = Offset(tip.x - tx * arrowSize + rx * arrowSize * 0.65f, tip.y - ty * arrowSize + ry * arrowSize * 0.65f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color.copy(alpha = 0.85f),
        start = tip,
        end = Offset(tip.x - tx * arrowSize - rx * arrowSize * 0.65f, tip.y - ty * arrowSize - ry * arrowSize * 0.65f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawLinearGuideArrow(
    start: Offset,
    end: Offset,
    color: Color,
    arrowSize: Float
) {
    drawLine(
        color = color.copy(alpha = 0.68f),
        start = start,
        end = end,
        strokeWidth = 1.8.dp.toPx(),
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f))
    )
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val rx = -uy
    val ry = ux
    drawLine(
        color = color.copy(alpha = 0.85f),
        start = end,
        end = Offset(end.x - ux * arrowSize + rx * arrowSize * 0.6f, end.y - uy * arrowSize + ry * arrowSize * 0.6f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color.copy(alpha = 0.85f),
        start = end,
        end = Offset(end.x - ux * arrowSize - rx * arrowSize * 0.6f, end.y - uy * arrowSize - ry * arrowSize * 0.6f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawLimbCalloutBadge(
    anchor: Offset,
    label: String,
    isPrimary: Boolean,
    accentColor: Color,
    partnerColor: Color,
    surfaceColor: Color,
    paint: Paint
) {
    if (size.width <= 2f || size.height <= 2f) return
    val badgeColor = if (isPrimary) accentColor else partnerColor
    val isLightUi = surfaceColor.luminanceApprox() < 0.45f // bodyColor is primaryText (dark on light UI)
    val pillBg = if (isLightUi) Color.White.copy(alpha = 0.82f) else Color(0xCC1E1619)
    val dotR = 2.6.dp.toPx()
    val textSizePx = 8.8.sp.toPx()
    paint.textSize = textSizePx
    val textWidth = paint.measureText(label)
    val padH = 6.dp.toPx()
    val w = textWidth + padH * 2f + dotR * 2.6f
    val h = 17.5.dp.toPx()

    val minX = w * 0.5f + 4.dp.toPx()
    val maxX = size.width - minX
    val minY = h * 0.5f + 4.dp.toPx()
    val maxY = size.height - minY
    val clampedX = if (maxX >= minX) anchor.x.coerceIn(minX, maxX) else size.width * 0.5f
    val clampedY = if (maxY >= minY) anchor.y.coerceIn(minY, maxY) else size.height * 0.5f
    val topLeft = Offset(clampedX - w * 0.5f, clampedY - h * 0.5f)

    drawRoundRect(
        color = pillBg,
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f)
    )
    drawRoundRect(
        color = badgeColor.copy(alpha = 0.72f),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
        style = Stroke(width = 0.9.dp.toPx())
    )
    drawCircle(
        color = badgeColor,
        radius = dotR,
        center = Offset(topLeft.x + padH + dotR * 0.6f, clampedY)
    )

    paint.color = if (isLightUi) {
        HumanAnatomyPalette.BadgeDarkText.toArgb()
    } else {
        Color.White.toArgb()
    }
    val textCenterX = topLeft.x + padH + dotR * 2.4f + textWidth * 0.5f
    val baseline = clampedY - (paint.descent() + paint.ascent()) * 0.5f
    drawContext.canvas.nativeCanvas.drawText(label, textCenterX, baseline, paint)
}
