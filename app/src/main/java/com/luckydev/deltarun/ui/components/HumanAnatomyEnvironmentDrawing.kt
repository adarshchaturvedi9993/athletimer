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

    // 1. Deep studio wall & overhead softbox spotlight cone
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.14f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.24f)
            ),
            startY = 0f,
            endY = size.height.coerceAtLeast(1f)
        )
    )

    // Top studio key-light beam shifting subtly with camera orbit
    val lightShiftX = -pose.forwardCamX * unit * 0.24f
    val keyLightRadius = (unit * 2.55f).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.15f),
                activeGlow.copy(alpha = 0.17f),
                HumanAnatomyPalette.SingletMid.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = Offset(cx + lightShiftX + unit * 0.16f, groundY - unit * 1.55f),
            radius = keyLightRadius
        ),
        radius = keyLightRadius,
        center = Offset(cx + lightShiftX + unit * 0.16f, groundY - unit * 1.55f)
    )

    // Studio horizon baseboard line
    val horizonY = groundY - unit * 0.22f
    drawLine(
        color = guideColor.copy(alpha = 0.26f),
        start = Offset(0f, horizonY),
        end = Offset(size.width, horizonY),
        strokeWidth = 1.2.dp.toPx()
    )

    // Perspective rubberized track floor below horizon
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                guideColor.copy(alpha = 0.13f),
                Color.Black.copy(alpha = 0.20f)
            ),
            startY = horizonY,
            endY = maxOf(size.height, horizonY + 1f)
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(size.width, (size.height - horizonY).coerceAtLeast(0f))
    )

    // 360° Turntable ring on the gym floor centered beneath athlete
    val ringW = unit * 2.08f
    val ringH = unit * 0.34f
    drawOval(
        color = guideColor.copy(alpha = 0.28f),
        topLeft = Offset(cx - ringW * 0.5f, groundY - ringH * 0.42f),
        size = Size(ringW, ringH),
        style = Stroke(width = 1.4.dp.toPx())
    )
    val yawRad = pose.cameraYawDeg * (PI / 180.0)
    val tickX = cx + (ringW * 0.5f * sin(-yawRad)).toFloat()
    val tickY = groundY + (ringH * 0.08f) + (ringH * 0.5f * cos(-yawRad)).toFloat() * 0.45f
    drawCircle(
        color = activeGlow.copy(alpha = 0.72f),
        radius = 3.dp.toPx(),
        center = Offset(tickX, tickY)
    )

    // 3D Projected Floor Mat (if floor/lunge exercise) or crisp horizon track stripe
    val mat = pose.floorMatCorners
    if (mat.size == 4) {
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
                    HumanAnatomyPalette.SingletShadow.copy(alpha = 0.85f),
                    HumanAnatomyPalette.ShortsShadow.copy(alpha = 0.94f)
                )
            )
        )
        drawPath(
            path = path,
            color = activeGlow.copy(alpha = 0.45f),
            style = Stroke(width = 1.5.dp.toPx())
        )
    } else {
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    guideColor.copy(alpha = 0.82f),
                    guideColor.copy(alpha = 0.82f),
                    Color.Transparent
                ),
                startX = size.width * 0.06f,
                endX = size.width * 0.94f
            ),
            start = Offset(size.width * 0.06f, groundY),
            end = Offset(size.width * 0.94f, groundY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawFloorReflection(
    pose: HumanAvatarPose,
    groundY: Float,
    unit: Float
) {
    fun reflectY(y: Float): Float = groundY + (groundY - y) * 0.40f
    val refAlpha = 0.11f
    listOf(
        Triple(pose.leftKnee, pose.leftAnkle, pose.leftToe),
        Triple(pose.rightKnee, pose.rightAnkle, pose.rightToe)
    ).forEach { (knee, ankle, toe) ->
        if (ankle.y > groundY - unit * 0.45f) {
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = refAlpha), Color.Transparent),
                    startY = groundY,
                    endY = reflectY(knee.y).coerceAtLeast(groundY + 4f)
                ),
                start = Offset(ankle.x, reflectY(ankle.y)),
                end = Offset(knee.x, reflectY(knee.y)),
                strokeWidth = unit * 0.15f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = HumanAnatomyPalette.SingletMid.copy(alpha = refAlpha * 1.15f),
                start = Offset(ankle.x, reflectY(ankle.y)),
                end = Offset(toe.x, reflectY(toe.y)),
                strokeWidth = unit * 0.10f,
                cap = StrokeCap.Round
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
    val glowRadius = (unit * (0.34f + pulse * 0.14f)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.36f),
                secondaryColor.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = center
    )
    drawCircle(
        color = accentColor.copy(alpha = 0.72f - pulse * 0.22f),
        radius = (unit * (0.14f + pulse * 0.08f)).coerceAtLeast(0.5f),
        center = center,
        style = Stroke(width = 1.9.dp.toPx())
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
        color = color,
        start = tip,
        end = Offset(tip.x - tx * arrowSize + rx * arrowSize * 0.65f, tip.y - ty * arrowSize + ry * arrowSize * 0.65f),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = tip,
        end = Offset(tip.x - tx * arrowSize - rx * arrowSize * 0.65f, tip.y - ty * arrowSize - ry * arrowSize * 0.65f),
        strokeWidth = 2.4.dp.toPx(),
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
        color = color.copy(alpha = 0.75f),
        start = start,
        end = end,
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    )
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val rx = -uy
    val ry = ux
    drawLine(
        color = color,
        start = end,
        end = Offset(end.x - ux * arrowSize + rx * arrowSize * 0.6f, end.y - uy * arrowSize + ry * arrowSize * 0.6f),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = end,
        end = Offset(end.x - ux * arrowSize - rx * arrowSize * 0.6f, end.y - uy * arrowSize - ry * arrowSize * 0.6f),
        strokeWidth = 2.4.dp.toPx(),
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
    val badgeBg = if (isPrimary) accentColor else partnerColor
    val textSizePx = 10.sp.toPx()
    paint.textSize = textSizePx
    val textWidth = paint.measureText(label)
    val padH = 7.dp.toPx()
    val w = textWidth + padH * 2f
    val h = 20.dp.toPx()

    val minX = w * 0.5f + 4.dp.toPx()
    val maxX = size.width - minX
    val minY = h * 0.5f + 4.dp.toPx()
    val maxY = size.height - minY
    val clampedX = if (maxX >= minX) anchor.x.coerceIn(minX, maxX) else size.width * 0.5f
    val clampedY = if (maxY >= minY) anchor.y.coerceIn(minY, maxY) else size.height * 0.5f
    val topLeft = Offset(clampedX - w * 0.5f, clampedY - h * 0.5f)

    drawRoundRect(
        color = badgeBg.copy(alpha = 0.94f),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
        style = Stroke(width = 1.dp.toPx())
    )

    paint.color = if (surfaceColor == Color.White || badgeBg.luminanceApprox() > 0.62f) {
        HumanAnatomyPalette.BadgeDarkText.toArgb()
    } else {
        Color.White.toArgb()
    }
    val baseline = clampedY - (paint.descent() + paint.ascent()) * 0.5f
    drawContext.canvas.nativeCanvas.drawText(label, clampedX, baseline, paint)
}
