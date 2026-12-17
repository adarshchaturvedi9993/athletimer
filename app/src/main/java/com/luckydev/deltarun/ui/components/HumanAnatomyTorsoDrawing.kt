package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

internal fun DrawScope.drawPhotorealTorso(
    path: Path,
    pose: HumanAvatarPose,
    unit: Float,
    trimColor: Color
) {
    val u = unit * pose.torsoScale
    val turn = pose.profileTurn
    val facing = pose.facingSign
    val dx = pose.neckBase.x - pose.pelvisCenter.x
    val dy = pose.neckBase.y - pose.pelvisCenter.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ax = dx / len
    val ay = dy / len
    val nx = -ay
    val ny = ax

    // Smooth continuous adult male V-taper athletic torso widths across 360° camera rotation
    val widthScale = (1f - turn * 0.34f).coerceIn(0.62f, 1f)
    val chestW = u * 0.236f * widthScale
    val waistW = u * 0.146f * widthScale
    val pelvisW = u * 0.168f * widthScale

    val frontShift = facing * u * 0.036f * turn
    val chest = Offset(pose.chestCenter.x + frontShift, pose.chestCenter.y)
    val mid = Offset(pose.spineMid.x + frontShift * 0.40f, pose.spineMid.y)

    // Smoothly orient shoulder sockets along torso perpendicular + projected camera shoulders
    val leftDot = (pose.leftShoulder.x - pose.neckBase.x) * nx + (pose.leftShoulder.y - pose.neckBase.y) * ny
    val rawMinusN = if (leftDot <= 0f) pose.leftShoulder else pose.rightShoulder
    val rawPlusN = if (leftDot <= 0f) pose.rightShoulder else pose.leftShoulder
    val blendSide = turn * 0.42f
    val minReach = u * 0.136f
    val shoulderMinusN = Offset(
        rawMinusN.x * (1f - blendSide) + (pose.neckBase.x - nx * minReach) * blendSide,
        rawMinusN.y
    )
    val shoulderPlusN = Offset(
        rawPlusN.x * (1f - blendSide) + (pose.neckBase.x + nx * minReach) * blendSide,
        rawPlusN.y
    )

    // 1. Trapezius, Clavicle Plane & Rounded Deltoid Shoulder Bridge (seamless anatomical flow into arms)
    path.reset()
    path.moveTo(shoulderMinusN.x, shoulderMinusN.y + u * 0.062f)
    path.quadraticTo(
        shoulderMinusN.x - nx * u * 0.018f, shoulderMinusN.y - u * 0.022f,
        pose.neckBase.x - nx * u * 0.106f, pose.neckBase.y - u * 0.026f
    )
    path.quadraticTo(
        pose.neckBase.x, pose.neckBase.y - u * 0.032f,
        pose.neckBase.x + nx * u * 0.106f, pose.neckBase.y - u * 0.026f
    )
    path.quadraticTo(
        shoulderPlusN.x + nx * u * 0.018f, shoulderPlusN.y - u * 0.022f,
        shoulderPlusN.x, shoulderPlusN.y + u * 0.062f
    )
    path.lineTo(chest.x + nx * chestW * 0.92f, chest.y + ny * chestW * 0.92f)
    path.lineTo(chest.x - nx * chestW * 0.92f, chest.y - ny * chestW * 0.92f)
    path.close()

    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.SkinShadow,
                0.20f to HumanAnatomyPalette.SkinWarm,
                0.46f to HumanAnatomyPalette.SkinLight,
                0.68f to HumanAnatomyPalette.SkinHighlight,
                0.88f to HumanAnatomyPalette.SkinMid,
                1.00f to HumanAnatomyPalette.SkinShadow
            ),
            start = shoulderMinusN,
            end = shoulderPlusN
        )
    )

    // Soft clavicle sculpting & suprasternal notch hollow (no rigid stick lines)
    if (!pose.isBackView) {
        val notchCenter = Offset(pose.neckBase.x + frontShift * 0.25f, pose.neckBase.y + u * 0.044f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    HumanAnatomyPalette.SkinShadow.copy(alpha = 0.36f),
                    HumanAnatomyPalette.SkinWarm.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = notchCenter,
                radius = u * 0.048f
            ),
            radius = u * 0.048f,
            center = notchCenter
        )
        listOf(-1f, 1f).forEach { dir ->
            val cStart = Offset(notchCenter.x + nx * dir * u * 0.022f, notchCenter.y - u * 0.005f)
            val cMid = Offset(notchCenter.x + nx * dir * u * 0.062f, notchCenter.y - u * 0.014f)
            val cEnd = Offset(notchCenter.x + nx * dir * u * 0.105f, notchCenter.y - u * 0.008f)
            // Subtle supra-clavicular shadow hollow above collarbone
            drawCircle(
                brush = safeRadialBrush(
                    colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(cMid.x, cMid.y - u * 0.014f),
                    radius = u * 0.036f
                ),
                radius = u * 0.036f,
                center = Offset(cMid.x, cMid.y - u * 0.014f)
            )
            // Soft S-curve clavicle catchlight
            path.reset()
            path.moveTo(cStart.x, cStart.y)
            path.quadraticTo(cMid.x, cMid.y, cEnd.x, cEnd.y)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.38f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    } else {
        // Posterior C7 / upper thoracic spine shadow
        val spineTop = Offset(pose.neckBase.x, pose.neckBase.y + u * 0.02f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(spineTop.x, spineTop.y + u * 0.045f),
                radius = u * 0.048f
            ),
            radius = u * 0.048f,
            center = Offset(spineTop.x, spineTop.y + u * 0.045f)
        )
    }

    // 2. Tailored Performance Compression Singlet with Drape Contours
    val strapInnerOffset = u * 0.094f * widthScale
    val strapOuterOffset = u * 0.156f * widthScale
    val armpitMinus = Offset(
        chest.x - nx * chestW * 0.96f,
        chest.y - ny * chestW * 0.96f - u * 0.028f
    )
    val armpitPlus = Offset(
        chest.x + nx * chestW * 0.96f,
        chest.y + ny * chestW * 0.96f - u * 0.028f
    )
    val strapMinusOuter = Offset(pose.neckBase.x - nx * strapOuterOffset, pose.neckBase.y + u * 0.012f)
    val strapMinusInner = Offset(pose.neckBase.x - nx * strapInnerOffset, pose.neckBase.y + u * 0.008f)
    val strapPlusInner = Offset(pose.neckBase.x + nx * strapInnerOffset, pose.neckBase.y + u * 0.008f)
    val strapPlusOuter = Offset(pose.neckBase.x + nx * strapOuterOffset, pose.neckBase.y + u * 0.012f)

    // Axillary / underarm ambient occlusion shadow where chest meets arms
    listOf(armpitMinus, armpitPlus).forEach { pit ->
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.42f), Color.Transparent),
                center = pit,
                radius = u * 0.068f
            ),
            radius = u * 0.068f,
            center = pit
        )
    }

    path.reset()
    path.moveTo(strapMinusInner.x, strapMinusInner.y)
    path.lineTo(strapMinusOuter.x, strapMinusOuter.y)
    path.quadraticTo(
        (strapMinusOuter.x + armpitMinus.x) * 0.5f - nx * u * 0.012f,
        (strapMinusOuter.y + armpitMinus.y) * 0.5f + u * 0.032f,
        armpitMinus.x, armpitMinus.y
    )
    path.cubicTo(
        chest.x - nx * chestW, chest.y - ny * chestW,
        mid.x - nx * waistW, mid.y - ny * waistW,
        pose.pelvisCenter.x - nx * pelvisW, pose.pelvisCenter.y - ny * pelvisW
    )
    path.lineTo(pose.pelvisCenter.x + nx * pelvisW, pose.pelvisCenter.y + ny * pelvisW)
    path.cubicTo(
        mid.x + nx * waistW, mid.y + ny * waistW,
        chest.x + nx * chestW, chest.y + ny * chestW,
        armpitPlus.x, armpitPlus.y
    )
    path.quadraticTo(
        (strapPlusOuter.x + armpitPlus.x) * 0.5f + nx * u * 0.012f,
        (strapPlusOuter.y + armpitPlus.y) * 0.5f + u * 0.032f,
        strapPlusOuter.x, strapPlusOuter.y
    )
    path.lineTo(strapPlusInner.x, strapPlusInner.y)
    path.quadraticTo(
        pose.neckBase.x + frontShift * 0.42f,
        pose.neckBase.y + if (pose.isBackView) u * 0.135f else u * 0.105f,
        strapMinusInner.x, strapMinusInner.y
    )
    path.close()

    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.SingletShadow,
                0.24f to HumanAnatomyPalette.SingletMid,
                0.50f to HumanAnatomyPalette.SingletHighlight,
                0.76f to HumanAnatomyPalette.SingletMid,
                1.00f to HumanAnatomyPalette.SingletShadow.scaleLum(1.08f)
            ),
            start = Offset(chest.x - nx * chestW, chest.y - ny * chestW),
            end = Offset(chest.x + nx * chestW, chest.y + ny * chestW)
        )
    )

    // Armhole & neckline soft stitched binding shadow
    drawPath(
        path = path,
        color = Color.Black.copy(alpha = 0.18f),
        style = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round)
    )

    // Subtle anatomical pectoral/ribcage/fabric-fold shading
    if (pose.isBackView) {
        // Scapular shoulder-blade shading & spinal seam
        listOf(-1f, 1f).forEach { side ->
            val scapCenter = Offset(chest.x + nx * side * chestW * 0.44f, chest.y - u * 0.02f)
            drawCircle(
                brush = safeRadialBrush(
                    colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                    center = scapCenter,
                    radius = chestW * 0.48f
                ),
                radius = chestW * 0.48f,
                center = scapCenter
            )
        }
        drawLine(
            color = Color.Black.copy(alpha = 0.22f),
            start = Offset(chest.x, chest.y - u * 0.05f),
            end = Offset(pose.pelvisCenter.x, pose.pelvisCenter.y - u * 0.04f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    } else {
        // Dual pectoral highlight fullness & soft sternum depression
        listOf(-1f, 1f).forEach { side ->
            val pecCenter = Offset(chest.x + nx * side * chestW * 0.40f + frontShift * 0.18f, chest.y - u * 0.015f)
            drawCircle(
                brush = safeRadialBrush(
                    colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
                    center = pecCenter,
                    radius = chestW * 0.56f
                ),
                radius = chestW * 0.56f,
                center = pecCenter
            )
        }
        // Subtle natural fabric fold shadows near waist taper
        listOf(-1f, 1f).forEach { side ->
            val fStart = Offset(mid.x + nx * side * waistW * 0.72f, mid.y - u * 0.03f)
            val fEnd = Offset(pose.pelvisCenter.x + nx * side * pelvisW * 0.25f, pose.pelvisCenter.y - u * 0.055f)
            drawLine(
                color = HumanAnatomyPalette.SingletShadow.copy(alpha = 0.36f),
                start = fStart,
                end = fEnd,
                strokeWidth = 1.1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Crisp tonal DeltaRun chest chevron mark
        val crestCenter = Offset(chest.x + frontShift * 0.25f, chest.y + u * 0.015f)
        val crestW = chestW * 0.22f
        val crestH = u * 0.040f
        path.reset()
        path.moveTo(crestCenter.x - nx * crestW, crestCenter.y + crestH * 0.35f)
        path.lineTo(crestCenter.x, crestCenter.y - crestH * 0.65f)
        path.lineTo(crestCenter.x + nx * crestW, crestCenter.y + crestH * 0.35f)
        drawPath(
            path = path,
            color = trimColor.copy(alpha = 0.74f),
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // 3. Sculpted Pelvis & Athletic Compression Shorts with Real 3D Waistband Quad
    val waistLeft = Offset(pose.pelvisCenter.x - nx * pelvisW, pose.pelvisCenter.y - ny * pelvisW - ay * u * 0.034f)
    val waistRight = Offset(pose.pelvisCenter.x + nx * pelvisW, pose.pelvisCenter.y + ny * pelvisW - ay * u * 0.034f)
    val pelvisDrop = u * 0.145f
    val crotchCenter = Offset(pose.pelvisCenter.x - ax * pelvisDrop * 0.86f, pose.pelvisCenter.y - ay * pelvisDrop * 0.86f)
    val hipOuterL = Offset(pose.leftHip.x + (pose.leftHip.x - pose.pelvisCenter.x) * 0.85f, pose.leftHip.y + u * 0.055f)
    val hipOuterR = Offset(pose.rightHip.x + (pose.rightHip.x - pose.pelvisCenter.x) * 0.85f, pose.rightHip.y + u * 0.055f)

    path.reset()
    path.moveTo(waistLeft.x, waistLeft.y)
    path.lineTo(waistRight.x, waistRight.y)
    path.quadraticTo(
        pose.pelvisCenter.x + nx * (pelvisW * 1.12f), pose.pelvisCenter.y + u * 0.058f,
        if (leftDot <= 0f) hipOuterR.x else hipOuterL.x,
        if (leftDot <= 0f) hipOuterR.y else hipOuterL.y
    )
    path.lineTo(crotchCenter.x, crotchCenter.y)
    path.lineTo(
        if (leftDot <= 0f) hipOuterL.x else hipOuterR.x,
        if (leftDot <= 0f) hipOuterL.y else hipOuterR.y
    )
    path.quadraticTo(
        pose.pelvisCenter.x - nx * (pelvisW * 1.12f), pose.pelvisCenter.y + u * 0.058f,
        waistLeft.x, waistLeft.y
    )
    path.close()
    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.ShortsShadow,
                0.25f to HumanAnatomyPalette.ShortsMid,
                0.50f to HumanAnatomyPalette.ShortsHighlight,
                0.75f to HumanAnatomyPalette.ShortsMid,
                1.00f to HumanAnatomyPalette.ShortsShadow
            ),
            start = waistLeft,
            end = waistRight
        )
    )

    // True 3D contoured compression waistband quad (replaces flat thick Stroke bar)
    val bandH = u * 0.036f
    val bandMidDip = if (pose.isBackView) -ay * u * 0.008f else ay * (-u * 0.014f)
    val wMidTop = Offset((waistLeft.x + waistRight.x) * 0.5f, (waistLeft.y + waistRight.y) * 0.5f + bandMidDip)
    val wLeftBot = Offset(waistLeft.x - ax * bandH, waistLeft.y - ay * bandH)
    val wRightBot = Offset(waistRight.x - ax * bandH, waistRight.y - ay * bandH)
    val wMidBot = Offset(wMidTop.x - ax * bandH, wMidTop.y - ay * bandH)

    path.reset()
    path.moveTo(waistLeft.x, waistLeft.y)
    path.quadraticTo(wMidTop.x, wMidTop.y, waistRight.x, waistRight.y)
    path.lineTo(wRightBot.x, wRightBot.y)
    path.quadraticTo(wMidBot.x, wMidBot.y, wLeftBot.x, wLeftBot.y)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(
                HumanAnatomyPalette.ShortsMid,
                HumanAnatomyPalette.ShortsHighlight,
                HumanAnatomyPalette.ShortsMid
            ),
            start = waistLeft,
            end = waistRight
        )
    )
    // Trim stitch accent along top edge of waistband
    path.reset()
    path.moveTo(waistLeft.x, waistLeft.y)
    path.quadraticTo(wMidTop.x, wMidTop.y, waistRight.x, waistRight.y)
    drawPath(
        path = path,
        color = trimColor.copy(alpha = 0.72f),
        style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
    )

    // Subtle breathing ribcage expansion sheen
    pose.breathingProgress?.let { b ->
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(Color.White.copy(alpha = 0.07f + b * 0.07f), Color.Transparent),
                center = chest,
                radius = chestW * 1.12f
            ),
            radius = chestW * 1.12f,
            center = chest
        )
    }
}
