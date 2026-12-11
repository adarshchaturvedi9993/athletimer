package com.luckydev.athletimer.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.abs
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
    val nx = -dy / len
    val ny = dx / len

    // Anatomical Bezier torso widths modulated smoothly by 360° camera angle
    val widthScale = (1f - turn * 0.35f).coerceIn(0.62f, 1f)
    val chestW = u * 0.238f * widthScale
    val waistW = u * 0.156f * widthScale
    val pelvisW = u * 0.186f * widthScale

    val frontShift = facing * u * 0.030f * turn
    val chest = Offset(pose.chestCenter.x + frontShift, pose.chestCenter.y)
    val mid = Offset(pose.spineMid.x + frontShift * 0.38f, pose.spineMid.y)

    // Projected shoulder span (ensures clean silhouette even at full 90° side profile)
    val leftDot = (pose.leftShoulder.x - pose.neckBase.x) * nx + (pose.leftShoulder.y - pose.neckBase.y) * ny
    val rawMinusN = if (leftDot <= 0f) pose.leftShoulder else pose.rightShoulder
    val rawPlusN = if (leftDot <= 0f) pose.rightShoulder else pose.leftShoulder
    val minSideChest = u * 0.132f
    val shoulderMinusN = Offset(
        if (abs(rawMinusN.x - pose.neckBase.x) < minSideChest) pose.neckBase.x - nx * minSideChest else rawMinusN.x,
        rawMinusN.y
    )
    val shoulderPlusN = Offset(
        if (abs(rawPlusN.x - pose.neckBase.x) < minSideChest) pose.neckBase.x + nx * minSideChest else rawPlusN.x,
        rawPlusN.y
    )

    // 1. Trapezius + upper-shoulder skin base so shoulders flow organically into neck & arms
    path.reset()
    path.moveTo(shoulderMinusN.x, shoulderMinusN.y + u * 0.04f)
    path.quadraticTo(
        pose.neckBase.x - nx * u * 0.115f, pose.neckBase.y - u * 0.03f,
        pose.neckBase.x, pose.neckBase.y - u * 0.035f
    )
    path.quadraticTo(
        pose.neckBase.x + nx * u * 0.115f, pose.neckBase.y - u * 0.03f,
        shoulderPlusN.x, shoulderPlusN.y + u * 0.04f
    )
    path.lineTo(chest.x + nx * chestW * 0.85f, chest.y + ny * chestW * 0.85f)
    path.lineTo(chest.x - nx * chestW * 0.85f, chest.y - ny * chestW * 0.85f)
    path.close()
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                HumanAnatomyPalette.SkinShadow,
                HumanAnatomyPalette.SkinMid,
                HumanAnatomyPalette.SkinLight,
                HumanAnatomyPalette.SkinMid
            ),
            start = shoulderMinusN,
            end = shoulderPlusN
        )
    )

    // 2. Sculpted Athletic Singlet / Tank Top over ribcage & waist
    val strapInnerOffset = u * 0.104f * widthScale
    val strapOuterOffset = u * 0.172f * widthScale
    val armpitMinus = Offset(
        chest.x - nx * chestW * 0.96f,
        chest.y - ny * chestW * 0.96f - u * 0.03f
    )
    val armpitPlus = Offset(
        chest.x + nx * chestW * 0.96f,
        chest.y + ny * chestW * 0.96f - u * 0.03f
    )
    val strapMinusOuter = Offset(pose.neckBase.x - nx * strapOuterOffset, pose.neckBase.y + u * 0.01f)
    val strapMinusInner = Offset(pose.neckBase.x - nx * strapInnerOffset, pose.neckBase.y + u * 0.005f)
    val strapPlusInner = Offset(pose.neckBase.x + nx * strapInnerOffset, pose.neckBase.y + u * 0.005f)
    val strapPlusOuter = Offset(pose.neckBase.x + nx * strapOuterOffset, pose.neckBase.y + u * 0.01f)

    path.reset()
    path.moveTo(strapMinusInner.x, strapMinusInner.y)
    path.lineTo(strapMinusOuter.x, strapMinusOuter.y)
    path.quadraticTo(
        (strapMinusOuter.x + armpitMinus.x) * 0.5f - nx * u * 0.01f,
        (strapMinusOuter.y + armpitMinus.y) * 0.5f + u * 0.03f,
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
        (strapPlusOuter.x + armpitPlus.x) * 0.5f + nx * u * 0.01f,
        (strapPlusOuter.y + armpitPlus.y) * 0.5f + u * 0.03f,
        strapPlusOuter.x, strapPlusOuter.y
    )
    path.lineTo(strapPlusInner.x, strapPlusInner.y)
    path.quadraticTo(
        pose.neckBase.x + frontShift * 0.4f,
        pose.neckBase.y + if (pose.isBackView) u * 0.145f else u * 0.110f,
        strapMinusInner.x, strapMinusInner.y
    )
    path.close()

    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                HumanAnatomyPalette.SingletShadow,
                HumanAnatomyPalette.SingletMid,
                HumanAnatomyPalette.SingletHighlight,
                HumanAnatomyPalette.SingletMid
            ),
            start = Offset(chest.x - nx * chestW, chest.y - ny * chestW),
            end = Offset(chest.x + nx * chestW, chest.y + ny * chestW)
        )
    )

    if (pose.isBackView) {
        drawLine(
            color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.44f),
            start = pose.neckBase,
            end = Offset(pose.neckBase.x, pose.neckBase.y + u * 0.12f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.Black.copy(alpha = 0.22f),
            start = Offset(chest.x, chest.y - u * 0.05f),
            end = Offset(pose.pelvisCenter.x, pose.pelvisCenter.y - u * 0.04f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    } else {
        val clavY = pose.neckBase.y + u * 0.038f
        drawLine(
            color = HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.48f),
            start = Offset(pose.neckBase.x - nx * u * 0.025f, clavY + u * 0.010f),
            end = Offset(pose.neckBase.x - nx * u * 0.10f, clavY - u * 0.008f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.48f),
            start = Offset(pose.neckBase.x + nx * u * 0.025f, clavY + u * 0.010f),
            end = Offset(pose.neckBase.x + nx * u * 0.10f, clavY - u * 0.008f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(pose.neckBase.x, pose.neckBase.y + u * 0.048f),
                radius = u * 0.042f
            ),
            radius = u * 0.042f,
            center = Offset(pose.neckBase.x, pose.neckBase.y + u * 0.048f)
        )
        drawLine(
            color = trimColor.copy(alpha = 0.78f),
            start = Offset(pose.neckBase.x + nx * chestW * 0.32f, pose.neckBase.y + u * 0.11f),
            end = Offset(pose.pelvisCenter.x - nx * waistW * 0.42f, pose.pelvisCenter.y - u * 0.04f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 3. Unified Pelvis / Compression Shorts Bridge
    val waistLeft = Offset(pose.pelvisCenter.x - nx * pelvisW, pose.pelvisCenter.y - ny * pelvisW - u * 0.035f)
    val waistRight = Offset(pose.pelvisCenter.x + nx * pelvisW, pose.pelvisCenter.y + ny * pelvisW - u * 0.035f)
    val pelvisDrop = u * 0.145f
    val crotchCenter = Offset(pose.pelvisCenter.x - dx / len * pelvisDrop * 0.85f, pose.pelvisCenter.y - dy / len * pelvisDrop * 0.85f)
    val hipOuterL = Offset(pose.leftHip.x + (pose.leftHip.x - pose.pelvisCenter.x) * 0.85f, pose.leftHip.y + u * 0.06f)
    val hipOuterR = Offset(pose.rightHip.x + (pose.rightHip.x - pose.pelvisCenter.x) * 0.85f, pose.rightHip.y + u * 0.06f)

    path.reset()
    path.moveTo(waistLeft.x, waistLeft.y)
    path.lineTo(waistRight.x, waistRight.y)
    path.quadraticTo(
        pose.pelvisCenter.x + nx * (pelvisW * 1.12f), pose.pelvisCenter.y + u * 0.06f,
        if (leftDot <= 0f) hipOuterR.x else hipOuterL.x,
        if (leftDot <= 0f) hipOuterR.y else hipOuterL.y
    )
    path.lineTo(crotchCenter.x, crotchCenter.y)
    path.lineTo(
        if (leftDot <= 0f) hipOuterL.x else hipOuterR.x,
        if (leftDot <= 0f) hipOuterL.y else hipOuterR.y
    )
    path.quadraticTo(
        pose.pelvisCenter.x - nx * (pelvisW * 1.12f), pose.pelvisCenter.y + u * 0.06f,
        waistLeft.x, waistLeft.y
    )
    path.close()
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                HumanAnatomyPalette.ShortsShadow,
                HumanAnatomyPalette.ShortsMid,
                HumanAnatomyPalette.ShortsHighlight,
                HumanAnatomyPalette.ShortsMid
            ),
            start = waistLeft,
            end = waistRight
        )
    )

    // Performance elastic waistband
    drawLine(
        color = HumanAnatomyPalette.ShortsHighlight,
        start = waistLeft,
        end = waistRight,
        strokeWidth = 4.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = trimColor.copy(alpha = 0.85f),
        start = Offset(waistLeft.x, waistLeft.y - u * 0.012f),
        end = Offset(waistRight.x, waistRight.y - u * 0.012f),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Subtle breathing ribcage expansion highlight
    pose.breathingProgress?.let { b ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.09f + b * 0.09f), Color.Transparent),
                center = chest,
                radius = chestW * 1.15f
            ),
            radius = chestW * 1.15f,
            center = chest
        )
    }
}
