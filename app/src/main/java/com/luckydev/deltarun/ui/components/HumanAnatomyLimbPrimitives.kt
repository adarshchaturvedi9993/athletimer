package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sqrt

internal fun safeLinearBrush(colors: List<Color>, start: Offset, end: Offset): Brush {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val distSq = dx * dx + dy * dy
    return if (!start.x.isFinite() || !start.y.isFinite() || !end.x.isFinite() || !end.y.isFinite() || distSq < 1f) {
        SolidColor(colors[1.coerceAtMost(colors.lastIndex)])
    } else {
        Brush.linearGradient(colors = colors, start = start, end = end)
    }
}

internal fun safeVerticalBrush(colors: List<Color>, startY: Float, endY: Float): Brush {
    return if (!startY.isFinite() || !endY.isFinite() || abs(endY - startY) < 1f) {
        SolidColor(colors[1.coerceAtMost(colors.lastIndex)])
    } else {
        Brush.verticalGradient(colors = colors, startY = startY, endY = endY)
    }
}

internal fun safeRadialBrush(colors: List<Color>, center: Offset, radius: Float): Brush {
    return if (!center.x.isFinite() || !center.y.isFinite() || !radius.isFinite() || radius < 1f) {
        SolidColor(colors.first())
    } else {
        Brush.radialGradient(colors = colors, center = center, radius = radius)
    }
}

internal fun DrawScope.drawPhotorealHand(
    path: Path,
    wrist: Offset,
    elbow: Offset,
    unit: Float,
    skinHi: Color,
    skinLight: Color,
    skinMid: Color,
    skinShadow: Color,
    thumbSideSign: Float,
    isHighlighted: Boolean,
    highlightColor: Color
) {
    val dx = wrist.x - elbow.x
    val dy = wrist.y - elbow.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val fx = dx / len
    val fy = dy / len
    val rx = -fy * thumbSideSign
    val ry = fx * thumbSideSign

    val handLen = unit * 0.132f
    val palmW = unit * 0.044f

    fun hPt(along: Float, across: Float): Offset = Offset(
        wrist.x + fx * handLen * along + rx * palmW * across,
        wrist.y + fy * handLen * along + ry * palmW * across
    )

    // Natural articulated palm + sculpted thumb + tapered four-finger silhouette
    val wristThumb = hPt(0.02f, 0.72f)
    val thumbKnuckle = hPt(0.32f, 1.32f)
    val thumbTip = hPt(0.56f, 1.48f)
    val thumbWeb = hPt(0.48f, 0.92f)
    val indexBase = hPt(0.64f, 0.88f)
    val indexTip = hPt(0.98f, 0.70f)
    val middleTip = hPt(1.06f, 0.14f)
    val pinkyTip = hPt(0.84f, -0.78f)
    val palmOuter = hPt(0.42f, -0.92f)
    val wristOuter = hPt(0.02f, -0.70f)

    path.reset()
    path.moveTo(wristThumb.x, wristThumb.y)
    path.quadraticTo(thumbKnuckle.x, thumbKnuckle.y, thumbTip.x, thumbTip.y)
    path.quadraticTo(thumbWeb.x, thumbWeb.y, indexBase.x, indexBase.y)
    path.cubicTo(
        indexTip.x, indexTip.y,
        middleTip.x, middleTip.y,
        pinkyTip.x, pinkyTip.y
    )
    path.quadraticTo(palmOuter.x, palmOuter.y, wristOuter.x, wristOuter.y)
    path.close()

    drawPath(
        path = path,
        brush = safeRadialBrush(
            colors = listOf(skinHi, skinLight, skinMid, skinShadow),
            center = hPt(0.42f, 0.15f),
            radius = (handLen * 1.15f).coerceAtLeast(1f)
        )
    )

    // Delicate finger crease & knuckle modeling so hand looks articulated, not a flat mitten
    drawLine(
        color = skinShadow.copy(alpha = 0.28f),
        start = hPt(0.60f, 0.56f),
        end = hPt(0.92f, 0.40f),
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = skinShadow.copy(alpha = 0.26f),
        start = hPt(0.62f, 0.04f),
        end = hPt(0.95f, -0.10f),
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = skinShadow.copy(alpha = 0.22f),
        start = hPt(0.58f, -0.42f),
        end = hPt(0.82f, -0.48f),
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )

    if (isHighlighted) {
        drawCircle(
            color = highlightColor.copy(alpha = 0.85f),
            radius = unit * 0.095f,
            center = hPt(0.46f, 0.08f),
            style = Stroke(width = 1.9.dp.toPx())
        )
    }
}

internal fun DrawScope.drawPhotorealSneaker(
    path: Path,
    ankle: Offset,
    toe: Offset,
    unit: Float,
    isNearLayer: Boolean,
    isHighlighted: Boolean,
    shoeUpper: Color,
    accentTrim: Color
) {
    val dx = toe.x - ankle.x
    val dy = toe.y - ankle.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val fx = dx / len
    val fy = dy / len
    // Smoothly keep shoe "up" vector pointing skyward even when foot is foreshortened toward camera
    var rawUx = -fy
    var rawUy = fx
    if (rawUy > 0f) {
        rawUx = -rawUx
        rawUy = -rawUy
    }
    val foreshorten = (1f - (abs(fx) / 0.45f).coerceIn(0f, 1f))
    val blendUx = rawUx * (1f - foreshorten)
    val blendUy = rawUy * (1f - foreshorten) - foreshorten
    val uLen = sqrt(blendUx * blendUx + blendUy * blendUy).coerceAtLeast(1f)
    val ux = blendUx / uLen
    val uy = blendUy / uLen

    // In front/back foreshortened views, draw a clean perspective sneaker toe-box & outsole
    if (foreshorten > 0.55f) {
        val halfW = unit * 0.068f
        val shoeTop = Offset(ankle.x, ankle.y - unit * 0.015f)
        val shoeBottom = Offset(toe.x, maxOf(toe.y, ankle.y + unit * 0.055f))
        drawRoundRect(
            brush = safeVerticalBrush(
                colors = listOf(shoeUpper.scaleLum(1.10f), shoeUpper, shoeUpper.scaleLum(0.62f)),
                startY = shoeTop.y,
                endY = shoeBottom.y
            ),
            topLeft = Offset(shoeBottom.x - halfW, shoeTop.y),
            size = Size(halfW * 2f, (shoeBottom.y - shoeTop.y).coerceAtLeast(unit * 0.075f)),
            cornerRadius = CornerRadius(halfW * 0.72f, halfW * 0.72f)
        )
        drawLine(
            color = HumanAnatomyPalette.ShoeMidsoleLight,
            start = Offset(shoeBottom.x - halfW * 0.92f, shoeBottom.y + unit * 0.008f),
            end = Offset(shoeBottom.x + halfW * 0.92f, shoeBottom.y + unit * 0.008f),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = HumanAnatomyPalette.ShoeOutsoleDark,
            start = Offset(shoeBottom.x - halfW * 0.92f, shoeBottom.y + unit * 0.024f),
            end = Offset(shoeBottom.x + halfW * 0.92f, shoeBottom.y + unit * 0.024f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(shoeBottom.x - halfW * 0.35f, shoeTop.y + unit * 0.028f),
            end = Offset(shoeBottom.x + halfW * 0.35f, shoeTop.y + unit * 0.028f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        if (isHighlighted) {
            drawCircle(
                color = accentTrim.copy(alpha = 0.82f),
                radius = unit * 0.14f,
                center = Offset((ankle.x + toe.x) * 0.5f, (shoeTop.y + shoeBottom.y) * 0.5f),
                style = Stroke(width = 1.7.dp.toPx())
            )
        }
        return
    }

    val heelAnchor = Offset(ankle.x - fx * unit * 0.055f, ankle.y + unit * 0.015f)
    val soleHeel = Offset(heelAnchor.x + ux * (-unit * 0.052f), heelAnchor.y + uy * (-unit * 0.052f))
    val soleMid = Offset(ankle.x + dx * 0.48f + ux * (-unit * 0.044f), ankle.y + dy * 0.48f + uy * (-unit * 0.044f))
    val soleToe = Offset(toe.x + fx * unit * 0.032f + ux * (-unit * 0.022f), toe.y + fy * unit * 0.032f + uy * (-unit * 0.022f))

    val collarBack = Offset(ankle.x - fx * unit * 0.068f + ux * unit * 0.064f, ankle.y - fy * unit * 0.068f + uy * unit * 0.064f)
    val tongueTop = Offset(ankle.x + fx * unit * 0.052f + ux * unit * 0.088f, ankle.y + fy * unit * 0.052f + uy * unit * 0.088f)
    val vampMid = Offset(ankle.x + dx * 0.56f + ux * unit * 0.066f, ankle.y + dy * 0.56f + uy * unit * 0.066f)
    val toeCap = Offset(toe.x + fx * unit * 0.048f + ux * unit * 0.022f, toe.y + fy * unit * 0.048f + uy * unit * 0.022f)

    // 1. Breathable Upper Silhouette (heel counter -> ankle collar -> tongue -> tapered toe box)
    path.reset()
    path.moveTo(soleHeel.x, soleHeel.y)
    path.quadraticTo(heelAnchor.x - fx * unit * 0.03f, heelAnchor.y, collarBack.x, collarBack.y)
    path.quadraticTo(ankle.x + ux * unit * 0.055f, ankle.y + uy * unit * 0.055f, tongueTop.x, tongueTop.y)
    path.cubicTo(
        vampMid.x, vampMid.y,
        toeCap.x - fx * unit * 0.02f, toeCap.y + uy * unit * 0.015f,
        soleToe.x, soleToe.y
    )
    path.lineTo(soleMid.x, soleMid.y)
    path.close()

    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(shoeUpper.scaleLum(1.12f), shoeUpper, shoeUpper.scaleLum(0.62f)),
            start = tongueTop,
            end = soleHeel
        )
    )

    // Subtle midfoot saddle trim & shoelace bridge lines
    val laceBase = Offset(tongueTop.x + dx * 0.14f, tongueTop.y + dy * 0.14f)
    drawLine(
        color = Color.White.copy(alpha = if (isNearLayer) 0.52f else 0.34f),
        start = tongueTop,
        end = Offset(laceBase.x + dx * 0.24f, laceBase.y + dy * 0.24f - uy * unit * 0.018f),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = accentTrim.copy(alpha = 0.78f),
        start = Offset(heelAnchor.x + dx * 0.22f, heelAnchor.y + dy * 0.22f),
        end = Offset(soleMid.x + ux * unit * 0.042f, soleMid.y + uy * unit * 0.042f),
        strokeWidth = 2.0.dp.toPx(),
        cap = StrokeCap.Round
    )

    // 2. Sculpted Dual-Density Foam Cushion Midsole Wedge
    path.reset()
    val midTopHeel = Offset(soleHeel.x + ux * unit * 0.036f, soleHeel.y + uy * unit * 0.036f)
    val midTopMid = Offset(soleMid.x + ux * unit * 0.028f, soleMid.y + uy * unit * 0.028f)
    val midTopToe = Offset(soleToe.x + ux * unit * 0.016f, soleToe.y + uy * unit * 0.016f)
    path.moveTo(midTopHeel.x, midTopHeel.y)
    path.quadraticTo(midTopMid.x, midTopMid.y, midTopToe.x, midTopToe.y)
    path.lineTo(soleToe.x, soleToe.y)
    path.quadraticTo(soleMid.x, soleMid.y, soleHeel.x, soleHeel.y)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(HumanAnatomyPalette.ShoeMidsoleLight, HumanAnatomyPalette.ShoeMidsoleShade),
            start = midTopHeel,
            end = soleToe
        )
    )

    // 3. Grippy Rubber Outsole Tread
    path.reset()
    path.moveTo(soleHeel.x, soleHeel.y)
    path.quadraticTo(soleMid.x, soleMid.y, soleToe.x, soleToe.y)
    drawPath(
        path = path,
        color = HumanAnatomyPalette.ShoeOutsoleDark,
        style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
    )

    if (isHighlighted) {
        drawCircle(
            color = accentTrim.copy(alpha = 0.82f),
            radius = unit * 0.145f,
            center = Offset((ankle.x + toe.x) * 0.5f, (ankle.y + toe.y) * 0.5f),
            style = Stroke(width = 1.7.dp.toPx())
        )
    }
}

/**
 * Draws an anatomically asymmetric muscle segment with independent anterior/outer and posterior/inner
 * Bezier contours, smooth spherical joint caps, and soft studio key-light skin sheen.
 */
internal fun DrawScope.drawAnatomicalLimbSegment(
    path: Path,
    start: Offset,
    end: Offset,
    frontStartR: Float,
    frontMidR: Float,
    frontEndR: Float,
    frontMidRatio: Float,
    backStartR: Float,
    backMidR: Float,
    backEndR: Float,
    backMidRatio: Float,
    frontSideSign: Float,
    lightColor: Color,
    midColor: Color,
    shadowColor: Color,
    rimHighlight: Boolean = false,
    rimColor: Color = Color.White.copy(alpha = 0.35f)
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val nx = (-dy / len) * frontSideSign
    val ny = (dx / len) * frontSideSign

    val fC1 = Offset(start.x + dx * (frontMidRatio * 0.52f), start.y + dy * (frontMidRatio * 0.52f))
    val fC2 = Offset(start.x + dx * (frontMidRatio + (1f - frontMidRatio) * 0.48f), start.y + dy * (frontMidRatio + (1f - frontMidRatio) * 0.48f))
    val bC1 = Offset(start.x + dx * (backMidRatio * 0.50f), start.y + dy * (backMidRatio * 0.50f))
    val bC2 = Offset(start.x + dx * (backMidRatio + (1f - backMidRatio) * 0.50f), start.y + dy * (backMidRatio + (1f - backMidRatio) * 0.50f))

    path.reset()
    path.moveTo(start.x + nx * frontStartR, start.y + ny * frontStartR)
    path.cubicTo(
        fC1.x + nx * frontMidR, fC1.y + ny * frontMidR,
        fC2.x + nx * (frontMidR * 0.90f), fC2.y + ny * (frontMidR * 0.90f),
        end.x + nx * frontEndR, end.y + ny * frontEndR
    )
    path.lineTo(end.x - nx * backEndR, end.y - ny * backEndR)
    path.cubicTo(
        bC2.x - nx * (backMidR * 0.88f), bC2.y - ny * (backMidR * 0.88f),
        bC1.x - nx * backMidR, bC1.y - ny * backMidR,
        start.x - nx * backStartR, start.y - ny * backStartR
    )
    path.close()

    val midPt = Offset(start.x + dx * 0.45f, start.y + dy * 0.45f)
    val maxR = maxOf(frontStartR, frontMidR, backStartR, backMidR)
    val brush = safeLinearBrush(
        colors = listOf(lightColor, midColor, shadowColor),
        start = Offset(midPt.x + nx * maxR, midPt.y + ny * maxR),
        end = Offset(midPt.x - nx * maxR, midPt.y - ny * maxR)
    )
    drawPath(path = path, brush = brush)

    val avgStartR = (frontStartR + backStartR) * 0.5f
    val avgEndR = (frontEndR + backEndR) * 0.5f
    val startShift = (frontStartR - backStartR) * 0.5f
    val endShift = (frontEndR - backEndR) * 0.5f
    drawCircle(
        brush = brush,
        radius = avgStartR,
        center = Offset(start.x + nx * startShift, start.y + ny * startShift)
    )
    drawCircle(
        brush = brush,
        radius = avgEndR,
        center = Offset(end.x + nx * endShift, end.y + ny * endShift)
    )

    if (rimHighlight && maxR > 2f) {
        drawLine(
            color = rimColor.copy(alpha = 0.28f),
            start = Offset(start.x + nx * frontStartR * 0.56f, start.y + ny * frontStartR * 0.56f),
            end = Offset(end.x + nx * frontEndR * 0.56f, end.y + ny * frontEndR * 0.56f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawOrganicMuscleSegment(
    path: Path,
    start: Offset,
    end: Offset,
    startR: Float,
    midR: Float,
    endR: Float,
    midRatio: Float,
    lightColor: Color,
    midColor: Color,
    shadowColor: Color,
    rimHighlight: Boolean = false,
    rimColor: Color = Color.White.copy(alpha = 0.35f)
) {
    drawAnatomicalLimbSegment(
        path = path,
        start = start,
        end = end,
        frontStartR = startR,
        frontMidR = midR,
        frontEndR = endR,
        frontMidRatio = midRatio,
        backStartR = startR,
        backMidR = midR * 0.94f,
        backEndR = endR,
        backMidRatio = midRatio,
        frontSideSign = -1f,
        lightColor = lightColor,
        midColor = midColor,
        shadowColor = shadowColor,
        rimHighlight = rimHighlight,
        rimColor = rimColor
    )
}
