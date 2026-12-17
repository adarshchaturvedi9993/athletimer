package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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

internal fun safeColorStopLinearBrush(
    colorStops: Array<Pair<Float, Color>>,
    start: Offset,
    end: Offset
): Brush {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val distSq = dx * dx + dy * dy
    return if (!start.x.isFinite() || !start.y.isFinite() || !end.x.isFinite() || !end.y.isFinite() || distSq < 1f) {
        SolidColor(colorStops[1.coerceAtMost(colorStops.lastIndex)].second)
    } else {
        Brush.linearGradient(colorStops = colorStops, start = start, end = end)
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

/**
 * Draws an anatomically articulated human hand with thenar eminence, sculpted thumb,
 * metacarpal palm plane, and four individually tapered fingers with soft inter-digital shadow crevices.
 */
internal fun DrawScope.drawPhotorealHand(
    path: Path,
    wrist: Offset,
    elbow: Offset,
    unit: Float,
    skinHi: Color,
    skinLight: Color,
    skinMid: Color,
    skinShadow: Color,
    subsurfaceWarm: Color = skinMid,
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

    val handLen = unit * 0.136f
    val palmW = unit * 0.045f

    fun hPt(along: Float, across: Float): Offset = Offset(
        wrist.x + fx * handLen * along + rx * palmW * across,
        wrist.y + fy * handLen * along + ry * palmW * across
    )

    // 1. Palm + Articulated Thumb Silhouette
    val wristThumb = hPt(0.02f, 0.72f)
    val thumbBase = hPt(0.28f, 1.15f)
    val thumbMid = hPt(0.46f, 1.38f)
    val thumbTip = hPt(0.64f, 1.36f)
    val thumbWeb = hPt(0.48f, 0.84f)
    val indexBase = hPt(0.62f, 0.84f)
    val pinkyBase = hPt(0.54f, -0.82f)
    val palmOuter = hPt(0.32f, -0.88f)
    val wristOuter = hPt(0.02f, -0.68f)

    path.reset()
    path.moveTo(wristThumb.x, wristThumb.y)
    path.cubicTo(thumbBase.x, thumbBase.y, thumbMid.x, thumbMid.y, thumbTip.x, thumbTip.y)
    path.quadraticTo(thumbWeb.x, thumbWeb.y, indexBase.x, indexBase.y)
    path.quadraticTo(hPt(0.66f, 0.0f).x, hPt(0.66f, 0.0f).y, pinkyBase.x, pinkyBase.y)
    path.quadraticTo(palmOuter.x, palmOuter.y, wristOuter.x, wristOuter.y)
    path.close()

    drawPath(
        path = path,
        brush = safeRadialBrush(
            colors = listOf(skinHi, skinLight, skinMid, subsurfaceWarm, skinShadow),
            center = hPt(0.34f, 0.22f),
            radius = (handLen * 0.95f).coerceAtLeast(1f)
        )
    )

    // Soft thenar pad warmth & palm fold shadow
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(subsurfaceWarm.copy(alpha = 0.28f), Color.Transparent),
            center = hPt(0.26f, 0.56f),
            radius = palmW * 0.95f
        ),
        radius = palmW * 0.95f,
        center = hPt(0.26f, 0.56f)
    )

    // 2. Individually Sculpted Tapered Fingers (Pinky -> Ring -> Middle -> Index for natural depth)
    data class FingerSpec(val baseAlong: Float, val tipAlong: Float, val baseAcross: Float, val tipAcross: Float, val r: Float, val shade: Float)
    val fingers = listOf(
        FingerSpec(0.56f, 0.86f, -0.68f, -0.78f, palmW * 0.165f, 0.86f),
        FingerSpec(0.60f, 0.99f, -0.26f, -0.34f, palmW * 0.185f, 0.92f),
        FingerSpec(0.62f, 1.07f, 0.18f, 0.16f, palmW * 0.195f, 1.0f),
        FingerSpec(0.60f, 0.98f, 0.62f, 0.66f, palmW * 0.188f, 0.98f)
    )

    fingers.forEach { f ->
        val fStart = hPt(f.baseAlong, f.baseAcross)
        val fEnd = hPt(f.tipAlong, f.tipAcross)
        val fDx = fEnd.x - fStart.x
        val fDy = fEnd.y - fStart.y
        val fLen = sqrt(fDx * fDx + fDy * fDy).coerceAtLeast(1f)
        val fnx = -fDy / fLen
        val fny = fDx / fLen

        val r0 = f.r
        val r1 = f.r * 0.72f
        val midPt = Offset(fStart.x + fDx * 0.52f, fStart.y + fDy * 0.52f)

        path.reset()
        path.moveTo(fStart.x + fnx * r0, fStart.y + fny * r0)
        path.quadraticTo(midPt.x + fnx * r0 * 0.88f, midPt.y + fny * r0 * 0.88f, fEnd.x + fnx * r1, fEnd.y + fny * r1)
        path.quadraticTo(
            fEnd.x + (fDx / fLen) * r1 * 1.15f,
            fEnd.y + (fDy / fLen) * r1 * 1.15f,
            fEnd.x - fnx * r1,
            fEnd.y - fny * r1
        )
        path.quadraticTo(midPt.x - fnx * r0 * 0.88f, midPt.y - fny * r0 * 0.88f, fStart.x - fnx * r0, fStart.y - fny * r0)
        path.close()

        drawPath(
            path = path,
            brush = safeLinearBrush(
                colors = listOf(
                    skinHi.scaleLum(f.shade),
                    skinLight.scaleLum(f.shade),
                    skinMid.scaleLum(f.shade),
                    skinShadow.scaleLum(f.shade)
                ),
                start = Offset(midPt.x + rx * r0, midPt.y + ry * r0),
                end = Offset(midPt.x - rx * r0, midPt.y - ry * r0)
            )
        )

        // Inter-digital crease & knuckle catchlight
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(skinHi.copy(alpha = 0.24f), Color.Transparent),
                center = hPt(f.baseAlong + 0.02f, f.baseAcross),
                radius = r0 * 0.95f
            ),
            radius = r0 * 0.95f,
            center = hPt(f.baseAlong + 0.02f, f.baseAcross)
        )
    }

    if (isHighlighted) {
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(highlightColor.copy(alpha = 0.22f), Color.Transparent),
                center = hPt(0.46f, 0.08f),
                radius = unit * 0.11f
            ),
            radius = unit * 0.11f,
            center = hPt(0.46f, 0.08f)
        )
    }
}

/**
 * Draws an organic volumetric 3D anatomical muscle segment with seamless Bezier rounded joint caps,
 * warm studio key light, dermal subsurface scatter along the shadow terminator, core shadow,
 * and subtle cool-warm ambient rim bounce (eliminating ball-joint circle seams).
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
    rimColor: Color = Color.White.copy(alpha = 0.35f),
    deepShadowColor: Color = shadowColor.scaleLum(0.84f),
    subsurfaceColor: Color = Color(0xFFC46E52).copy(alpha = midColor.alpha)
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val fx = dx / len
    val fy = dy / len
    val nx = (-dy / len) * frontSideSign
    val ny = (dx / len) * frontSideSign

    val fC1 = Offset(start.x + dx * (frontMidRatio * 0.52f), start.y + dy * (frontMidRatio * 0.52f))
    val fC2 = Offset(start.x + dx * (frontMidRatio + (1f - frontMidRatio) * 0.48f), start.y + dy * (frontMidRatio + (1f - frontMidRatio) * 0.48f))
    val bC1 = Offset(start.x + dx * (backMidRatio * 0.50f), start.y + dy * (backMidRatio * 0.50f))
    val bC2 = Offset(start.x + dx * (backMidRatio + (1f - backMidRatio) * 0.50f), start.y + dy * (backMidRatio + (1f - backMidRatio) * 0.50f))

    val sFront = Offset(start.x + nx * frontStartR, start.y + ny * frontStartR)
    val sBack = Offset(start.x - nx * backStartR, start.y - ny * backStartR)
    val eFront = Offset(end.x + nx * frontEndR, end.y + ny * frontEndR)
    val eBack = Offset(end.x - nx * backEndR, end.y - ny * backEndR)

    val startCapBulge = ((frontStartR + backStartR) * 0.5f) * 0.58f
    val endCapBulge = ((frontEndR + backEndR) * 0.5f) * 0.58f
    val startShift = (frontStartR - backStartR) * 0.5f
    val endShift = (frontEndR - backEndR) * 0.5f

    // Single seamless closed anatomical capsule + sculpted Bezier muscle contour (no circular end-cap seams)
    path.reset()
    path.moveTo(sFront.x, sFront.y)
    path.cubicTo(
        fC1.x + nx * frontMidR, fC1.y + ny * frontMidR,
        fC2.x + nx * (frontMidR * 0.90f), fC2.y + ny * (frontMidR * 0.90f),
        eFront.x, eFront.y
    )
    path.quadraticTo(
        end.x + nx * endShift + fx * endCapBulge * 1.45f,
        end.y + ny * endShift + fy * endCapBulge * 1.45f,
        eBack.x, eBack.y
    )
    path.cubicTo(
        bC2.x - nx * (backMidR * 0.88f), bC2.y - ny * (backMidR * 0.88f),
        bC1.x - nx * backMidR, bC1.y - ny * backMidR,
        sBack.x, sBack.y
    )
    path.quadraticTo(
        start.x + nx * startShift - fx * startCapBulge * 1.45f,
        start.y + ny * startShift - fy * startCapBulge * 1.45f,
        sFront.x, sFront.y
    )
    path.close()

    val midPt = Offset(start.x + dx * 0.44f, start.y + dy * 0.44f)
    val maxR = maxOf(frontStartR, frontMidR, backStartR, backMidR)
    val specularLight = if (rimHighlight) rimColor else lightColor

    // 7-stop studio volumetric skin shader with warm dermal subsurface band at shadow terminator
    val crossBrush = safeColorStopLinearBrush(
        colorStops = arrayOf(
            0.00f to specularLight,
            0.16f to lightColor,
            0.44f to midColor,
            0.66f to subsurfaceColor,
            0.84f to shadowColor,
            0.96f to deepShadowColor,
            1.00f to shadowColor
        ),
        start = Offset(midPt.x + nx * maxR, midPt.y + ny * maxR),
        end = Offset(midPt.x - nx * maxR, midPt.y - ny * maxR)
    )
    drawPath(path = path, brush = crossBrush)

    // Soft matte dermal studio sheen along the muscle belly (natural skin reflection, zero plastic glare)
    if (rimHighlight && maxR > 2.5f) {
        val belly = Offset(start.x + dx * 0.38f + nx * maxR * 0.24f, start.y + dy * 0.38f + ny * maxR * 0.24f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(rimColor.copy(alpha = 0.12f), Color.Transparent),
                center = belly,
                radius = (len * 0.42f).coerceAtLeast(maxR * 1.35f)
            ),
            radius = (len * 0.42f).coerceAtLeast(maxR * 1.35f),
            center = belly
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
        rimColor = rimColor,
        subsurfaceColor = midColor
    )
}
