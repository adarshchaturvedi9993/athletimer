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
    accentTrim: Color,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    if (unit <= 0.5f) return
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

    // Front / Back foreshortened 3D perspective running sneaker (navy engineered mesh + orange heel/wedge + flat laces)
    if (foreshorten > 0.55f) {
        val halfW = unit * 0.072f
        val shoeTopY = ankle.y - unit * 0.020f
        val shoeBotY = maxOf(toe.y + unit * 0.010f, ankle.y + unit * 0.068f)
        val cx = (ankle.x * 0.35f + toe.x * 0.65f)
        val soleBotY = shoeBotY + unit * 0.026f

        // 1. Sculpted Orange-to-White Cushion Midsole & Outsole Rim
        path.reset()
        path.moveTo(cx - halfW * 1.06f, shoeBotY - unit * 0.004f)
        path.quadraticTo(cx, shoeBotY - unit * 0.016f, cx + halfW * 1.06f, shoeBotY - unit * 0.004f)
        path.quadraticTo(cx + halfW * 1.12f, soleBotY - unit * 0.005f, cx + halfW * 0.94f, soleBotY)
        path.quadraticTo(cx, soleBotY + unit * 0.010f, cx - halfW * 0.94f, soleBotY)
        path.quadraticTo(cx - halfW * 1.12f, soleBotY - unit * 0.005f, cx - halfW * 1.06f, shoeBotY - unit * 0.004f)
        path.close()
        drawPath(
            path = path,
            brush = safeVerticalBrush(
                colors = listOf(
                    accentTrim.scaleLum(1.10f),
                    accentTrim.scaleLum(0.86f),
                    HumanAnatomyPalette.ShoeMidsoleLight,
                    HumanAnatomyPalette.ShoeOutsoleDark
                ),
                startY = shoeBotY - unit * 0.014f,
                endY = soleBotY + unit * 0.008f
            )
        )

        // 2. Sculpted Deep-Navy Engineered Mesh Toe Box & Collar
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
            brush = safeColorStopLinearBrush(
                colorStops = arrayOf(
                    0.00f to shoeUpper.scaleLum(1.34f),
                    0.34f to shoeUpper,
                    0.72f to shoeUpper.scaleLum(0.62f),
                    1.00f to shoeUpper.scaleLum(0.45f)
                ),
                start = Offset(cx - halfW, shoeTopY),
                end = Offset(cx + halfW, shoeBotY)
            )
        )

        // Subtle toe-cap softbox sheen highlight
        val toeGlowC = Offset(cx - halfW * 0.14f, shoeBotY - unit * 0.022f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                center = toeGlowC,
                radius = halfW * 0.56f
            ),
            radius = halfW * 0.56f,
            center = toeGlowC
        )

        // Orange molded TPU side flares + padded tongue AO shadow + criss-cross laces
        for (laceRow in 0..2) {
            val ly = shoeTopY + unit * (0.026f + laceRow * 0.016f)
            val lw = halfW * (0.34f + laceRow * 0.07f)
            // Soft cast shadow underneath each lace
            drawLine(
                color = HumanAnatomyPalette.ShoeOutsoleDark.copy(alpha = 0.42f),
                start = Offset(cx - lw, ly - unit * 0.002f),
                end = Offset(cx + lw, ly + unit * 0.006f),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = HumanAnatomyPalette.ShoeMidsoleLight.copy(alpha = if (isNearLayer) 0.84f else 0.52f),
                start = Offset(cx - lw, ly - unit * 0.004f),
                end = Offset(cx + lw, ly + unit * 0.004f),
                strokeWidth = 1.0.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = HumanAnatomyPalette.ShoeMidsoleLight.copy(alpha = if (isNearLayer) 0.84f else 0.52f),
                start = Offset(cx + lw, ly - unit * 0.004f),
                end = Offset(cx - lw, ly + unit * 0.004f),
                strokeWidth = 1.0.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        drawLine(
            color = accentTrim.copy(alpha = if (isHighlighted) 0.96f else 0.88f),
            start = Offset(cx - halfW * 0.94f, midBridgeY + unit * 0.012f),
            end = Offset(cx - halfW * 0.62f, shoeBotY - unit * 0.006f),
            strokeWidth = 1.9.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentTrim.copy(alpha = if (isHighlighted) 0.96f else 0.88f),
            start = Offset(cx + halfW * 0.94f, midBridgeY + unit * 0.012f),
            end = Offset(cx + halfW * 0.62f, shoeBotY - unit * 0.006f),
            strokeWidth = 1.9.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Dark rubber outsole contact line
        drawLine(
            color = HumanAnatomyPalette.ShoeOutsoleDark,
            start = Offset(cx - halfW * 0.92f, soleBotY),
            end = Offset(cx + halfW * 0.92f, soleBotY),
            strokeWidth = 1.7.dp.toPx(),
            cap = StrokeCap.Round
        )
        return
    }

    // Side / 3-Quarter Sculpted 3D Running Sneaker (Navy Mesh + Tonal Cage + Orange TPU Heel + Rocker Midsole)
    val heelAnchor = Offset(ankle.x - fx * unit * 0.064f, ankle.y + unit * 0.012f)
    val soleHeel = Offset(heelAnchor.x + ux * (-unit * 0.054f), heelAnchor.y + uy * (-unit * 0.054f))
    val soleMid = Offset(ankle.x + dx * 0.48f + ux * (-unit * 0.044f), ankle.y + dy * 0.48f + uy * (-unit * 0.044f))
    val soleToe = Offset(toe.x + fx * unit * 0.036f + ux * (-unit * 0.018f), toe.y + fy * unit * 0.036f + uy * (-unit * 0.018f))

    val collarBack = Offset(ankle.x - fx * unit * 0.072f + ux * unit * 0.064f, ankle.y - fy * unit * 0.072f + uy * unit * 0.064f)
    val tongueTop = Offset(ankle.x + fx * unit * 0.048f + ux * unit * 0.088f, ankle.y + fy * unit * 0.048f + uy * unit * 0.088f)
    val vampMid = Offset(ankle.x + dx * 0.58f + ux * unit * 0.064f, ankle.y + dy * 0.58f + uy * unit * 0.064f)
    val toeCap = Offset(toe.x + fx * unit * 0.052f + ux * unit * 0.022f, toe.y + fy * unit * 0.052f + uy * unit * 0.022f)

    // 1. Deep Navy Engineered Mesh Upper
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
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to shoeUpper.scaleLum(1.36f),
                0.35f to shoeUpper,
                0.72f to shoeUpper.scaleLum(0.68f),
                1.00f to shoeUpper.scaleLum(0.46f)
            ),
            start = tongueTop,
            end = soleHeel
        )
    )

    // Engineered mesh micro-perforations across forefoot vamp
    for (row in 0..1) {
        for (col in 0..2) {
            val px = ankle.x + dx * (0.48f + col * 0.11f) + ux * unit * (0.036f - row * 0.015f)
            val py = ankle.y + dy * (0.48f + col * 0.11f) + uy * unit * (0.036f - row * 0.015f)
            drawCircle(
                color = HumanAnatomyPalette.ShoeOutsoleDark.copy(alpha = 0.42f),
                radius = (unit * 0.0045f).coerceAtLeast(0.45f),
                center = Offset(px, py)
            )
        }
    }

    // Glossy midfoot stability cage + toe-cap softbox sheen
    drawLine(
        color = shoeUpper.scaleLum(1.48f).copy(alpha = 0.48f),
        start = Offset(ankle.x + dx * 0.34f + ux * unit * 0.046f, ankle.y + dy * 0.34f + uy * unit * 0.046f),
        end = Offset(soleMid.x + ux * unit * 0.032f, soleMid.y + uy * unit * 0.032f),
        strokeWidth = (unit * 0.018f).coerceAtLeast(1.0f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = blendColor(Color.White, lightPreset.rimTint, 0.45f).copy(alpha = 0.34f),
        start = Offset(ankle.x + dx * 0.36f + ux * unit * 0.048f, ankle.y + dy * 0.36f + uy * unit * 0.048f),
        end = Offset(soleMid.x + ux * unit * 0.038f, soleMid.y + uy * unit * 0.038f),
        strokeWidth = (unit * 0.006f).coerceAtLeast(0.55f),
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(vampMid.x + dx * 0.14f, vampMid.y - uy * unit * 0.022f),
            radius = unit * 0.068f
        ),
        radius = unit * 0.068f,
        center = Offset(vampMid.x + dx * 0.14f, vampMid.y - uy * unit * 0.022f)
    )

    // 2. Molded Vibrant Orange TPU Heel Counter Cup with rim-lit specular edge
    path.reset()
    path.moveTo(soleHeel.x + fx * unit * 0.008f, soleHeel.y + uy * unit * 0.018f)
    path.quadraticTo(heelAnchor.x - fx * unit * 0.022f, heelAnchor.y + uy * unit * 0.018f, collarBack.x + fx * unit * 0.014f, collarBack.y - uy * unit * 0.020f)
    path.lineTo(ankle.x + fx * unit * 0.022f + ux * unit * 0.022f, ankle.y + fy * unit * 0.022f + uy * unit * 0.022f)
    path.lineTo(soleHeel.x + fx * unit * 0.112f + ux * unit * 0.032f, soleHeel.y + fy * unit * 0.112f + uy * unit * 0.032f)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(accentTrim.scaleLum(1.22f), accentTrim, accentTrim.scaleLum(0.72f)),
            start = collarBack,
            end = soleHeel
        )
    )
    drawLine(
        color = blendColor(Color.White, lightPreset.rimTint, 0.35f).copy(alpha = 0.62f),
        start = Offset(heelAnchor.x - fx * unit * 0.014f, heelAnchor.y + uy * unit * 0.022f),
        end = Offset(collarBack.x + fx * unit * 0.012f, collarBack.y - uy * unit * 0.018f),
        strokeWidth = 0.85.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Criss-cross athletic shoelaces along eyestay + double-knot bow atop tongue with cast shadow
    val eyestayStart = Offset(tongueTop.x + dx * 0.05f - ux * unit * 0.008f, tongueTop.y + dy * 0.05f - uy * unit * 0.008f)
    val eyestayEnd = Offset(vampMid.x - dx * 0.04f, vampMid.y - dy * 0.04f)
    drawLine(
        color = HumanAnatomyPalette.ShoeOutsoleDark.copy(alpha = 0.38f),
        start = Offset(tongueTop.x + fx * unit * 0.012f, tongueTop.y + fy * unit * 0.012f + unit * 0.006f),
        end = Offset(tongueTop.x + fx * unit * 0.044f, tongueTop.y + fy * unit * 0.044f - unit * 0.002f),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = HumanAnatomyPalette.ShoeMidsoleLight.copy(alpha = if (isNearLayer) 0.90f else 0.56f),
        start = Offset(tongueTop.x + fx * unit * 0.008f + ux * unit * 0.006f, tongueTop.y + fy * unit * 0.008f + uy * unit * 0.006f),
        end = Offset(tongueTop.x + fx * unit * 0.036f + ux * unit * 0.016f, tongueTop.y + fy * unit * 0.036f + uy * unit * 0.016f),
        strokeWidth = 1.25.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = HumanAnatomyPalette.ShoeMidsoleLight.copy(alpha = if (isNearLayer) 0.86f else 0.50f),
        start = Offset(tongueTop.x + fx * unit * 0.006f + ux * unit * 0.006f, tongueTop.y + fy * unit * 0.006f + uy * unit * 0.006f),
        end = Offset(tongueTop.x - fx * unit * 0.018f + ux * unit * 0.014f, tongueTop.y - fy * unit * 0.018f + uy * unit * 0.014f),
        strokeWidth = 1.15.dp.toPx(),
        cap = StrokeCap.Round
    )
    for (step in 0..3) {
        val t = step / 3.4f
        val lx = eyestayStart.x + (eyestayEnd.x - eyestayStart.x) * t
        val ly = eyestayStart.y + (eyestayEnd.y - eyestayStart.y) * t
        drawLine(
            color = HumanAnatomyPalette.ShoeOutsoleDark.copy(alpha = 0.42f),
            start = Offset(lx - ux * unit * 0.009f, ly - uy * unit * 0.009f),
            end = Offset(lx + fx * unit * 0.016f + ux * unit * 0.008f, ly + fy * unit * 0.016f + uy * unit * 0.008f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = HumanAnatomyPalette.ShoeMidsoleLight.copy(alpha = if (isNearLayer) 0.84f else 0.48f),
            start = Offset(lx - ux * unit * 0.008f, ly - uy * unit * 0.008f),
            end = Offset(lx + fx * unit * 0.016f + ux * unit * 0.010f, ly + fy * unit * 0.016f + uy * unit * 0.010f),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 3. Sculpted Orange-Heel to Clean White/Slate Rocker Cushion Midsole Wedge
    path.reset()
    val midTopHeel = Offset(soleHeel.x + ux * unit * 0.044f, soleHeel.y + uy * unit * 0.044f)
    val midTopMid = Offset(soleMid.x + ux * unit * 0.032f, soleMid.y + uy * unit * 0.032f)
    val midTopToe = Offset(soleToe.x + ux * unit * 0.018f, soleToe.y + uy * unit * 0.018f)
    path.moveTo(midTopHeel.x, midTopHeel.y)
    path.quadraticTo(midTopMid.x, midTopMid.y, midTopToe.x, midTopToe.y)
    path.lineTo(soleToe.x, soleToe.y)
    path.quadraticTo(soleMid.x, soleMid.y, soleHeel.x, soleHeel.y)
    path.close()
    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to accentTrim.scaleLum(1.10f),
                0.38f to accentTrim.scaleLum(0.88f),
                0.46f to HumanAnatomyPalette.ShoeMidsoleLight,
                1.00f to HumanAnatomyPalette.ShoeMidsoleShade
            ),
            start = midTopHeel,
            end = soleToe
        )
    )
    // Subtle carbon-plate rocker midsole seam running full length
    drawLine(
        color = HumanAnatomyPalette.ShoeOutsoleDark.copy(alpha = 0.44f),
        start = Offset(midTopHeel.x - ux * unit * 0.016f, midTopHeel.y - uy * unit * 0.016f),
        end = Offset(midTopToe.x - ux * unit * 0.009f, midTopToe.y - uy * unit * 0.009f),
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )

    // 4. Dark Outsole Tread + Segmented Traction Lugs
    path.reset()
    path.moveTo(soleHeel.x, soleHeel.y)
    path.quadraticTo(soleMid.x, soleMid.y, soleToe.x, soleToe.y)
    drawPath(
        path = path,
        color = HumanAnatomyPalette.ShoeOutsoleDark,
        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
    )
    listOf(0.08f, 0.22f, 0.62f, 0.78f, 0.92f).forEach { frac ->
        val lx = soleHeel.x + (soleToe.x - soleHeel.x) * frac
        val ly = soleHeel.y + (soleToe.y - soleHeel.y) * frac
        drawLine(
            color = HumanAnatomyPalette.ShoeOutsoleDark,
            start = Offset(lx, ly),
            end = Offset(lx + fx * unit * 0.022f - ux * unit * 0.004f, ly + fy * unit * 0.022f - uy * unit * 0.004f),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
