package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sqrt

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

    // Front / Back foreshortened 3D perspective running shoe (replaces simple rounded rect)
    if (foreshorten > 0.55f) {
        val halfW = unit * 0.070f
        val shoeTopY = ankle.y - unit * 0.020f
        val shoeBotY = maxOf(toe.y + unit * 0.010f, ankle.y + unit * 0.068f)
        val cx = (ankle.x * 0.35f + toe.x * 0.65f)
        val soleBotY = shoeBotY + unit * 0.024f

        // 1. Wide forefoot sole flare & rubber outsole lip
        path.reset()
        path.moveTo(cx - halfW * 1.06f, shoeBotY - unit * 0.004f)
        path.quadraticTo(cx, shoeBotY - unit * 0.016f, cx + halfW * 1.06f, shoeBotY - unit * 0.004f)
        path.quadraticTo(cx + halfW * 1.10f, soleBotY - unit * 0.005f, cx + halfW * 0.94f, soleBotY)
        path.quadraticTo(cx, soleBotY + unit * 0.010f, cx - halfW * 0.94f, soleBotY)
        path.quadraticTo(cx - halfW * 1.10f, soleBotY - unit * 0.005f, cx - halfW * 1.06f, shoeBotY - unit * 0.004f)
        path.close()
        drawPath(
            path = path,
            brush = safeVerticalBrush(
                colors = listOf(
                    HumanAnatomyPalette.ShoeMidsoleLight,
                    HumanAnatomyPalette.ShoeMidsoleShade,
                    HumanAnatomyPalette.ShoeOutsoleDark
                ),
                startY = shoeBotY - unit * 0.014f,
                endY = soleBotY + unit * 0.008f
            )
        )

        // 2. Sculpted knit toe-box rising into padded ankle tongue
        val collarHalfW = halfW * 0.72f
        val midBridgeY = shoeTopY + (shoeBotY - shoeTopY) * 0.44f
        path.reset()
        path.moveTo(cx - collarHalfW, shoeTopY + unit * 0.018f)
        path.quadraticTo(cx, shoeTopY - unit * 0.012f, cx + collarHalfW, shoeTopY + unit * 0.018f)
        path.cubicTo(
            cx + halfW * 0.94f, midBridgeY,
            cx + halfW * 1.04f, shoeBotY - unit * 0.018f,
            cx + halfW * 0.96f, shoeBotY - unit * 0.004f
        )
        path.quadraticTo(cx, shoeBotY + unit * 0.008f, cx - halfW * 0.96f, shoeBotY - unit * 0.004f)
        path.cubicTo(
            cx - halfW * 1.04f, shoeBotY - unit * 0.018f,
            cx - halfW * 0.94f, midBridgeY,
            cx - collarHalfW, shoeTopY + unit * 0.018f
        )
        path.close()
        drawPath(
            path = path,
            brush = safeRadialBrush(
                colors = listOf(
                    shoeUpper.scaleLum(1.24f),
                    shoeUpper,
                    shoeUpper.scaleLum(0.62f),
                    shoeUpper.scaleLum(0.42f)
                ),
                center = Offset(cx - halfW * 0.16f, midBridgeY + unit * 0.012f),
                radius = (halfW * 1.55f).coerceAtLeast(1f)
            )
        )

        // 3. Toe-cap specular sheen & criss-cross laces over instep
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(cx - halfW * 0.15f, shoeBotY - unit * 0.022f),
                radius = halfW * 0.65f
            ),
            radius = halfW * 0.65f,
            center = Offset(cx - halfW * 0.15f, shoeBotY - unit * 0.022f)
        )
        for (laceRow in 0..2) {
            val ly = shoeTopY + unit * (0.026f + laceRow * 0.016f)
            val lw = halfW * (0.34f + laceRow * 0.07f)
            drawLine(
                color = Color.White.copy(alpha = if (isNearLayer) 0.72f else 0.45f),
                start = Offset(cx - lw, ly - unit * 0.005f),
                end = Offset(cx + lw, ly + unit * 0.005f),
                strokeWidth = 1.05.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = if (isNearLayer) 0.72f else 0.45f),
                start = Offset(cx + lw, ly - unit * 0.005f),
                end = Offset(cx - lw, ly + unit * 0.005f),
                strokeWidth = 1.05.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Subtle midfoot brand saddle trim
        drawLine(
            color = accentTrim.copy(alpha = if (isHighlighted) 0.88f else 0.65f),
            start = Offset(cx - halfW * 0.90f, midBridgeY + unit * 0.012f),
            end = Offset(cx - halfW * 0.56f, shoeBotY - unit * 0.006f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentTrim.copy(alpha = if (isHighlighted) 0.88f else 0.65f),
            start = Offset(cx + halfW * 0.90f, midBridgeY + unit * 0.012f),
            end = Offset(cx + halfW * 0.56f, shoeBotY - unit * 0.006f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        return
    }

    // Side / 3-Quarter Sculpted Running Shoe
    val heelAnchor = Offset(ankle.x - fx * unit * 0.062f, ankle.y + unit * 0.012f)
    val soleHeel = Offset(heelAnchor.x + ux * (-unit * 0.052f), heelAnchor.y + uy * (-unit * 0.052f))
    val soleMid = Offset(ankle.x + dx * 0.48f + ux * (-unit * 0.044f), ankle.y + dy * 0.48f + uy * (-unit * 0.044f))
    val soleToe = Offset(toe.x + fx * unit * 0.036f + ux * (-unit * 0.018f), toe.y + fy * unit * 0.036f + uy * (-unit * 0.018f))

    val collarBack = Offset(ankle.x - fx * unit * 0.072f + ux * unit * 0.064f, ankle.y - fy * unit * 0.072f + uy * unit * 0.064f)
    val tongueTop = Offset(ankle.x + fx * unit * 0.048f + ux * unit * 0.088f, ankle.y + fy * unit * 0.048f + uy * unit * 0.088f)
    val vampMid = Offset(ankle.x + dx * 0.58f + ux * unit * 0.064f, ankle.y + dy * 0.58f + uy * unit * 0.064f)
    val toeCap = Offset(toe.x + fx * unit * 0.050f + ux * unit * 0.022f, toe.y + fy * unit * 0.050f + uy * unit * 0.022f)

    // 1. Breathable Engineered Knit Upper
    path.reset()
    path.moveTo(soleHeel.x, soleHeel.y)
    path.quadraticTo(heelAnchor.x - fx * unit * 0.045f, heelAnchor.y, collarBack.x, collarBack.y)
    path.quadraticTo(ankle.x + ux * unit * 0.044f, ankle.y + uy * unit * 0.044f, tongueTop.x, tongueTop.y)
    path.cubicTo(
        vampMid.x, vampMid.y,
        toeCap.x - fx * unit * 0.018f, toeCap.y + uy * unit * 0.016f,
        soleToe.x, soleToe.y
    )
    path.lineTo(soleMid.x, soleMid.y)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(
                shoeUpper.scaleLum(1.24f),
                shoeUpper,
                shoeUpper.scaleLum(0.68f),
                shoeUpper.scaleLum(0.46f)
            ),
            start = tongueTop,
            end = soleHeel
        )
    )

    // Heel counter TPU cup
    path.reset()
    path.moveTo(soleHeel.x + fx * unit * 0.01f, soleHeel.y + uy * unit * 0.022f)
    path.quadraticTo(heelAnchor.x - fx * unit * 0.02f, heelAnchor.y + uy * unit * 0.02f, collarBack.x + fx * unit * 0.02f, collarBack.y - uy * unit * 0.022f)
    path.quadraticTo(ankle.x + fx * unit * 0.01f + ux * unit * 0.018f, ankle.y + uy * unit * 0.018f, soleHeel.x + fx * unit * 0.095f + ux * unit * 0.028f, soleHeel.y + uy * unit * 0.028f)
    path.close()
    drawPath(path = path, color = shoeUpper.scaleLum(0.66f).copy(alpha = 0.72f))

    // Criss-cross athletic shoelaces along eyestay
    val eyestayStart = Offset(tongueTop.x + dx * 0.05f - ux * unit * 0.008f, tongueTop.y + dy * 0.05f - uy * unit * 0.008f)
    val eyestayEnd = Offset(vampMid.x - dx * 0.04f, vampMid.y - dy * 0.04f)
    for (step in 0..3) {
        val t = step / 3.4f
        val lx = eyestayStart.x + (eyestayEnd.x - eyestayStart.x) * t
        val ly = eyestayStart.y + (eyestayEnd.y - eyestayStart.y) * t
        drawLine(
            color = Color.White.copy(alpha = if (isNearLayer) 0.78f else 0.45f),
            start = Offset(lx - ux * unit * 0.008f, ly - uy * unit * 0.008f),
            end = Offset(lx + fx * unit * 0.016f + ux * unit * 0.010f, ly + fy * unit * 0.016f + uy * unit * 0.010f),
            strokeWidth = 1.15.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Dynamic midfoot stability overlay & specular toe-mesh rim
    drawLine(
        color = accentTrim.copy(alpha = if (isHighlighted) 0.90f else 0.68f),
        start = Offset(heelAnchor.x + dx * 0.20f, heelAnchor.y + dy * 0.20f),
        end = Offset(soleMid.x + ux * unit * 0.042f, soleMid.y + uy * unit * 0.042f),
        strokeWidth = 1.8.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(vampMid.x + dx * 0.14f, vampMid.y + dy * 0.14f - uy * unit * 0.015f),
            radius = unit * 0.055f
        ),
        radius = unit * 0.055f,
        center = Offset(vampMid.x + dx * 0.14f, vampMid.y + dy * 0.14f - uy * unit * 0.015f)
    )

    // 2. Sculpted Dual-Density Cushion Midsole Wedge
    path.reset()
    val midTopHeel = Offset(soleHeel.x + ux * unit * 0.042f, soleHeel.y + uy * unit * 0.042f)
    val midTopMid = Offset(soleMid.x + ux * unit * 0.032f, soleMid.y + uy * unit * 0.032f)
    val midTopToe = Offset(soleToe.x + ux * unit * 0.018f, soleToe.y + uy * unit * 0.018f)
    path.moveTo(midTopHeel.x, midTopHeel.y)
    path.quadraticTo(midTopMid.x, midTopMid.y, midTopToe.x, midTopToe.y)
    path.lineTo(soleToe.x, soleToe.y)
    path.quadraticTo(soleMid.x, soleMid.y, soleHeel.x, soleHeel.y)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(
                HumanAnatomyPalette.ShoeMidsoleLight,
                HumanAnatomyPalette.ShoeMidsoleLight,
                HumanAnatomyPalette.ShoeMidsoleShade
            ),
            start = midTopHeel,
            end = soleToe
        )
    )
    // Midsole rocker groove shadow
    drawLine(
        color = Color.Black.copy(alpha = 0.12f),
        start = Offset(soleHeel.x + ux * unit * 0.018f + dx * 0.06f, soleHeel.y + uy * unit * 0.018f + dy * 0.06f),
        end = Offset(soleMid.x + ux * unit * 0.015f, soleMid.y + uy * unit * 0.015f),
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )

    // 3. Grippy Outsole Tread
    path.reset()
    path.moveTo(soleHeel.x, soleHeel.y)
    path.quadraticTo(soleMid.x, soleMid.y, soleToe.x, soleToe.y)
    drawPath(
        path = path,
        color = HumanAnatomyPalette.ShoeOutsoleDark,
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
    )
}
