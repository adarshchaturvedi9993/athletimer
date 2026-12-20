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
    pose: HumanAvatarPose,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    if (size.width <= 2f || size.height <= 2f || unit <= 0.5f) return

    val horizonY = groundY - unit * 0.24f
    val isDarkStage = guideColor.luminanceApprox() < 0.45f

    // 1. Rich 3D Photography Studio Cyclorama Backdrop (curved infinity wall sweep)
    val wallAlpha = if (isDarkStage) 0.52f else 0.16f
    drawRect(
        brush = safeVerticalBrush(
            colors = listOf(
                lightPreset.ambientTop.copy(alpha = wallAlpha * 0.90f),
                lightPreset.ambientTop.copy(alpha = wallAlpha * 0.35f),
                Color.Transparent,
                lightPreset.ambientBottom.copy(alpha = wallAlpha * 0.65f)
            ),
            startY = 0f,
            endY = horizonY.coerceAtLeast(1f)
        )
    )

    // Back-rim atmospheric halo centered behind athlete shoulders/head for 3D figure separation
    val lightShiftX = -pose.forwardCamX * unit * 0.22f
    val rimHaloCenter = Offset(cx + lightShiftX * 0.5f, groundY - unit * 1.48f)
    val rimHaloR = (unit * 2.15f).coerceAtLeast(1f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(
                lightPreset.rimTint.copy(alpha = if (isDarkStage) 0.22f else 0.16f),
                activeGlow.copy(alpha = if (isDarkStage) 0.09f else 0.06f),
                Color.Transparent
            ),
            center = rimHaloCenter,
            radius = rimHaloR
        ),
        radius = rimHaloR,
        center = rimHaloCenter
    )

    // Volumetric descending softbox key-light shaft from upper-left
    val beamTopX = cx - unit * 1.15f + lightShiftX * 0.5f
    val beamBotLeftX = cx - unit * 1.48f
    val beamBotRightX = cx + unit * 0.92f
    path.reset()
    path.moveTo(beamTopX - unit * 0.40f, 0f)
    path.lineTo(beamTopX + unit * 0.55f, 0f)
    path.lineTo(beamBotRightX, groundY + unit * 0.16f)
    path.lineTo(beamBotLeftX, groundY + unit * 0.16f)
    path.close()
    drawPath(
        path = path,
        brush = safeVerticalBrush(
            colors = listOf(
                lightPreset.spotlightColor.copy(alpha = if (isDarkStage) 0.14f else 0.12f),
                lightPreset.spotlightColor.copy(alpha = if (isDarkStage) 0.055f else 0.05f),
                Color.Transparent
            ),
            startY = 0f,
            endY = (groundY + unit * 0.16f).coerceAtLeast(1f)
        )
    )

    // Upper-left key light lens bloom
    val keyCenter = Offset(cx + lightShiftX - unit * 0.52f, groundY - unit * 1.98f)
    val keyLightRadius = (unit * 2.60f).coerceAtLeast(1f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(
                lightPreset.keyTint.copy(alpha = if (isDarkStage) 0.18f else 0.15f),
                activeGlow.copy(alpha = 0.07f),
                Color.Transparent
            ),
            center = keyCenter,
            radius = keyLightRadius
        ),
        radius = keyLightRadius,
        center = keyCenter
    )

    // Subtle floating studio dust motes inside the volumetric light shaft
    val motePositions = listOf(
        Triple(-0.62f, 1.85f, 1.6f),
        Triple(-0.28f, 1.42f, 1.2f),
        Triple(0.18f, 1.78f, 1.4f),
        Triple(-0.82f, 1.12f, 1.1f),
        Triple(0.46f, 1.22f, 1.3f),
        Triple(-0.08f, 0.92f, 1.0f)
    )
    motePositions.forEachIndexed { idx, (dxU, dyU, rPx) ->
        val drift = sin(pose.cameraYawDeg * 0.04f + idx * 1.7f) * unit * 0.04f
        drawCircle(
            color = lightPreset.spotlightColor.copy(alpha = if (isDarkStage) 0.22f else 0.18f),
            radius = rPx.dp.toPx() * 0.65f,
            center = Offset(cx + dxU * unit + drift, groundY - dyU * unit)
        )
    }

    // Studio horizon baseboard glow seam
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                lightPreset.rimTint.copy(alpha = if (isDarkStage) 0.26f else 0.20f),
                guideColor.copy(alpha = 0.26f),
                lightPreset.rimTint.copy(alpha = if (isDarkStage) 0.26f else 0.20f),
                Color.Transparent
            )
        ),
        start = Offset(0f, horizonY),
        end = Offset(size.width, horizonY),
        strokeWidth = 1.1.dp.toPx()
    )

    // Perspective glossy athletic studio floor below horizon
    drawRect(
        brush = safeVerticalBrush(
            colors = listOf(
                lightPreset.floorTint.copy(alpha = if (isDarkStage) 0.34f else 0.14f),
                Color.Black.copy(alpha = if (isDarkStage) 0.30f else 0.10f)
            ),
            startY = horizonY,
            endY = maxOf(size.height, horizonY + 1f)
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(size.width, (size.height - horizonY).coerceAtLeast(0f))
    )

    // Subtle perspective track lane convergence lines fading into horizon
    listOf(-1.65f, -0.92f, 0.92f, 1.65f).forEach { lane ->
        val botX = cx + lane * unit * 1.18f
        val topX = cx + lane * unit * 0.42f
        drawLine(
            brush = safeVerticalBrush(
                colors = listOf(Color.Transparent, guideColor.copy(alpha = 0.14f)),
                startY = horizonY,
                endY = size.height.coerceAtLeast(horizonY + 1f)
            ),
            start = Offset(topX, horizonY),
            end = Offset(botX, size.height),
            strokeWidth = 0.9.dp.toPx()
        )
    }

    // 2. 3D Beveled Brushed-Alloy Turntable Disc beneath athlete
    val ringW = unit * 2.26f
    val ringH = unit * 0.38f
    val rimThickness = (unit * 0.068f).coerceAtLeast(4.dp.toPx())
    val discTopLeft = Offset(cx - ringW * 0.5f, groundY - ringH * 0.44f)

    // Turntable ambient drop shadow
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(Color.Black.copy(alpha = 0.46f), Color.Transparent),
            center = Offset(cx, groundY + ringH * 0.14f + rimThickness),
            radius = (ringW * 0.56f).coerceAtLeast(1f)
        ),
        topLeft = Offset(discTopLeft.x - unit * 0.05f, discTopLeft.y + rimThickness + unit * 0.02f),
        size = Size(ringW + unit * 0.10f, ringH)
    )

    // 3D beveled side skirt edge of turntable platform
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.45f),
                lightPreset.floorTint.copy(alpha = 0.85f),
                lightPreset.rimTint.copy(alpha = 0.52f),
                lightPreset.floorTint.copy(alpha = 0.82f),
                Color.Black.copy(alpha = 0.48f)
            ),
            startX = discTopLeft.x,
            endX = discTopLeft.x + ringW
        ),
        topLeft = Offset(discTopLeft.x, discTopLeft.y + rimThickness),
        size = Size(ringW, ringH)
    )

    // Glossy top deck surface with specular sweep following camera yaw
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                lightPreset.spotlightColor.copy(alpha = if (isDarkStage) 0.18f else 0.14f),
                lightPreset.floorTint.copy(alpha = if (isDarkStage) 0.55f else 0.16f),
                Color.Black.copy(alpha = if (isDarkStage) 0.28f else 0.08f)
            ),
            center = Offset(cx - unit * 0.22f, groundY + ringH * 0.02f),
            radius = (ringW * 0.54f).coerceAtLeast(1f)
        ),
        topLeft = discTopLeft,
        size = Size(ringW, ringH)
    )
    // Specular inner track ring & outer luminous rim
    drawOval(
        color = lightPreset.rimTint.copy(alpha = if (isDarkStage) 0.22f else 0.16f),
        topLeft = Offset(cx - ringW * 0.36f, groundY - ringH * 0.27f),
        size = Size(ringW * 0.72f, ringH * 0.66f),
        style = Stroke(width = 1.0.dp.toPx())
    )
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(
                lightPreset.rimTint.copy(alpha = 0.18f),
                lightPreset.keyTint.copy(alpha = 0.56f),
                activeGlow.copy(alpha = 0.45f),
                lightPreset.rimTint.copy(alpha = 0.56f),
                lightPreset.rimTint.copy(alpha = 0.18f)
            ),
            startX = discTopLeft.x,
            endX = discTopLeft.x + ringW
        ),
        topLeft = discTopLeft,
        size = Size(ringW, ringH),
        style = Stroke(width = 1.4.dp.toPx())
    )

    // Crisp degree ticks around turntable edge
    val yawRad = pose.cameraYawDeg * (PI / 180.0)
    for (degStep in 0 until 360 step 30) {
        val tickAngle = degStep * (PI / 180.0) - yawRad
        val cosA = cos(tickAngle).toFloat()
        val sinA = sin(tickAngle).toFloat()
        val tx = cx + ringW * 0.5f * sinA
        val ty = groundY + ringH * 0.06f + ringH * 0.5f * cosA * 0.92f
        val isFront = degStep == 0
        val isCardinal = degStep % 90 == 0
        drawCircle(
            color = when {
                isFront -> activeGlow.copy(alpha = 0.95f)
                isCardinal -> lightPreset.rimTint.copy(alpha = 0.68f)
                else -> guideColor.copy(alpha = 0.32f)
            },
            radius = when {
                isFront -> 3.4.dp.toPx()
                isCardinal -> 2.1.dp.toPx()
                else -> 1.3.dp.toPx()
            },
            center = Offset(tx, ty)
        )
    }

    // 3. Subtle Soft Glossy Floor Reflection Silhouette beneath sneakers
    listOf(pose.leftAnkle to pose.leftToe, pose.rightAnkle to pose.rightToe).forEach { (ankle, toe) ->
        val reflX = (ankle.x + toe.x) * 0.5f
        val footH = (groundY - maxOf(ankle.y, toe.y)).coerceAtLeast(0f)
        val vis = (1f - footH / (unit * 0.55f)).coerceIn(0f, 1f)
        if (vis > 0.1f) {
            val refW = (abs(toe.x - ankle.x) + unit * 0.16f).coerceAtLeast(unit * 0.16f)
            val refH = unit * 0.24f * vis
            drawOval(
                brush = safeVerticalBrush(
                    colors = listOf(
                        HumanAnatomyPalette.ShoeAccentOrange.copy(alpha = 0.18f * vis),
                        HumanAnatomyPalette.ShortsMid.copy(alpha = 0.10f * vis),
                        Color.Transparent
                    ),
                    startY = groundY + unit * 0.01f,
                    endY = groundY + refH + unit * 0.02f
                ),
                topLeft = Offset(reflX - refW * 0.5f, groundY + unit * 0.01f),
                size = Size(refW, refH)
            )
        }
    }

    // 4. 3D Projected Floor Mat (if floor/lunge exercise) with beveled edge & subtle shadow
    val mat = pose.floorMatCorners
    if (mat.size == 4) {
        val dropOffset = 3.8.dp.toPx()
        path.reset()
        path.moveTo(mat[0].x, mat[0].y + dropOffset)
        path.lineTo(mat[1].x, mat[1].y + dropOffset)
        path.lineTo(mat[2].x, mat[2].y + dropOffset)
        path.lineTo(mat[3].x, mat[3].y + dropOffset)
        path.close()
        drawPath(
            path = path,
            color = Color.Black.copy(alpha = 0.34f)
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
                    HumanAnatomyPalette.SingletShadow.copy(alpha = 0.84f),
                    HumanAnatomyPalette.ShortsShadow.copy(alpha = 0.94f)
                )
            )
        )
        drawLine(
            color = activeGlow.copy(alpha = 0.34f),
            start = Offset((mat[0].x + mat[1].x) * 0.5f, (mat[0].y + mat[1].y) * 0.5f),
            end = Offset((mat[2].x + mat[3].x) * 0.5f, (mat[2].y + mat[3].y) * 0.5f),
            strokeWidth = 1.1.dp.toPx()
        )
        drawPath(
            path = path,
            color = activeGlow.copy(alpha = 0.42f),
            style = Stroke(width = 1.3.dp.toPx())
        )
    }
}

internal fun DrawScope.drawFootContactShadows(
    pose: HumanAvatarPose,
    groundY: Float,
    unit: Float
) {
    if (unit <= 0.5f) return
    val lightCastShiftX = unit * 0.088f
    listOf(
        pose.leftAnkle to pose.leftToe,
        pose.rightAnkle to pose.rightToe
    ).forEach { (ankle, toe) ->
        val footHeight = (groundY - maxOf(ankle.y, toe.y)).coerceAtLeast(0f)
        val heightFactor = (1f - footHeight / (unit * 0.60f)).coerceIn(0f, 1f)
        if (heightFactor > 0.05f) {
            val midX = (ankle.x + toe.x) * 0.5f + lightCastShiftX * (1f - heightFactor * 0.62f)
            val footSpan = abs(toe.x - ankle.x).coerceAtLeast(unit * 0.14f)
            val shadowW = (footSpan + unit * 0.24f) * (0.78f + 0.22f * heightFactor)
            val shadowH = unit * 0.098f
            val shadowY = groundY + (maxOf(ankle.y, toe.y) - groundY) * 0.25f
            // Soft outer ambient penumbra
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.36f * heightFactor),
                        Color.Black.copy(alpha = 0.14f * heightFactor),
                        Color.Transparent
                    ),
                    center = Offset(midX, shadowY),
                    radius = (shadowW * 0.64f).coerceAtLeast(1f)
                ),
                topLeft = Offset(midX - shadowW * 0.5f, shadowY - shadowH * 0.5f),
                size = Size(shadowW, shadowH)
            )
            // Tight crisp contact umbra directly under sneaker sole
            val umbraW = (footSpan + unit * 0.10f) * (0.85f + 0.15f * heightFactor)
            val umbraH = unit * 0.044f
            val umbraX = (ankle.x + toe.x) * 0.5f + lightCastShiftX * 0.14f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.62f * heightFactor * heightFactor),
                        Color.Black.copy(alpha = 0.24f * heightFactor * heightFactor),
                        Color.Transparent
                    ),
                    center = Offset(umbraX, shadowY),
                    radius = (umbraW * 0.55f).coerceAtLeast(1f)
                ),
                topLeft = Offset(umbraX - umbraW * 0.5f, shadowY - umbraH * 0.5f),
                size = Size(umbraW, umbraH)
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
    val isLightUi = surfaceColor.luminanceApprox() < 0.45f
    val pillBg = if (isLightUi) Color.White.copy(alpha = 0.86f) else Color(0xCC1E1619)
    val dotR = 2.6.dp.toPx()
    val textSizePx = 8.8.sp.toPx()
    paint.textSize = textSizePx
    val textWidth = paint.measureText(label)
    val padH = 6.dp.toPx()
    val w = textWidth + padH * 2f + dotR * 2.6f
    val h = 18.dp.toPx()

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
        color = badgeColor.copy(alpha = 0.78f),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
        style = Stroke(width = 1.0.dp.toPx())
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
