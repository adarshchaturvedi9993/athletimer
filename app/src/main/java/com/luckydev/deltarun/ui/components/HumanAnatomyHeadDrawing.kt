package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawPhotorealHead(
    path: Path,
    pose: HumanAvatarPose,
    unit: Float,
    blinkFactor: Float,
    headbandColor: Color
) {
    val u = unit * pose.headScale
    val neckBase = pose.neckBase
    val head = pose.headCenter
    val angle = pose.headAngleRad
    val facing = pose.facingSign
    val turn = pose.profileTurn
    val forwardX = pose.forwardCamX
    val forwardZ = pose.forwardCamZ

    // 1. Sculpted athletic neck with sternocleidomastoid shadow & collar blend
    drawAnatomicalLimbSegment(
        path = path,
        start = neckBase,
        end = Offset(head.x, head.y + u * 0.03f),
        frontStartR = u * 0.070f,
        frontMidR = u * 0.059f,
        frontEndR = u * 0.054f,
        frontMidRatio = 0.45f,
        backStartR = u * 0.074f,
        backMidR = u * 0.061f,
        backEndR = u * 0.056f,
        backMidRatio = 0.48f,
        frontSideSign = facing,
        lightColor = HumanAnatomyPalette.SkinLight,
        midColor = HumanAnatomyPalette.SkinMid,
        shadowColor = HumanAnatomyPalette.SkinShadow,
        rimHighlight = true,
        rimColor = HumanAnatomyPalette.SkinHighlight,
        deepShadowColor = HumanAnatomyPalette.SkinDeepShadow,
        subsurfaceColor = HumanAnatomyPalette.SkinWarm
    )

    // Submental jaw-cast shadow under chin onto neck
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.46f),
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.18f),
                Color.Transparent
            ),
            center = Offset(head.x + forwardX * u * 0.015f, head.y + u * 0.145f),
            radius = u * 0.092f
        ),
        radius = u * 0.092f,
        center = Offset(head.x + forwardX * u * 0.015f, head.y + u * 0.145f)
    )

    // Soft sternocleidomastoid muscle contour shadow (subtle gradient highlight, not a harsh stick line)
    if (!pose.isBackView) {
        val scmStart = Offset(head.x - facing * u * 0.036f, head.y + u * 0.115f)
        val scmEnd = Offset(neckBase.x + facing * u * 0.014f, neckBase.y + u * 0.02f)
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(
                    HumanAnatomyPalette.SkinShadow.copy(alpha = 0.28f),
                    HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.22f)
                ),
                start = scmStart,
                end = scmEnd
            ),
            start = scmStart,
            end = scmEnd,
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    val headR = u * 0.162f
    val cosA = cos(angle)
    val sinA = sin(angle)
    val ux = cosA
    val uy = sinA
    val vx = -sinA
    val vy = cosA

    fun headPt(localX: Float, localY: Float): Offset = Offset(
        head.x + ux * localX * headR + vx * (localY * 1.10f) * headR,
        head.y + uy * localX * headR + vy * (localY * 1.10f) * headR
    )

    if (pose.isBackView) {
        drawBackViewHead(path, head, headR, headbandColor, ::headPt)
        return
    }

    // 2. Anatomically Sculpted Cranium, Brow-Ridge, Cheekbone & Defined Jawline
    // Morphs organically toward natural profile features (brow -> nasion -> nasal ridge -> lip -> chin) as profileTurn rises
    val widthTrim = 1f - turn * 0.14f
    val profileEdgeFactor = ((turn - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val templeL = headPt(-0.84f * widthTrim, -0.32f)
    val templeR = headPt(0.84f * widthTrim, -0.32f)
    val topHead = headPt(-forwardX * 0.04f, -1.04f)
    val cheekBack = headPt(-facing * (0.76f * widthTrim), 0.30f)
    val cheekFront = headPt(facing * (0.84f * widthTrim + profileEdgeFactor * 0.09f), 0.18f)
    val jawBack = headPt(-facing * (0.50f * widthTrim), 0.72f)
    val chin = headPt(forwardX * 0.28f + facing * profileEdgeFactor * 0.06f, 0.99f)
    val jawFront = headPt(facing * (0.58f * widthTrim + profileEdgeFactor * 0.08f), 0.74f)

    path.reset()
    path.moveTo(templeL.x, templeL.y)
    path.cubicTo(
        headPt(-0.82f * widthTrim, -0.92f).x, headPt(-0.82f * widthTrim, -0.92f).y,
        headPt(-0.34f, -1.06f).x, headPt(-0.34f, -1.06f).y,
        topHead.x, topHead.y
    )
    path.cubicTo(
        headPt(0.34f, -1.06f).x, headPt(0.34f, -1.06f).y,
        headPt(0.82f * widthTrim, -0.92f).x, headPt(0.82f * widthTrim, -0.92f).y,
        templeR.x, templeR.y
    )
    if (facing >= 0f) {
        path.cubicTo(cheekFront.x, cheekFront.y, jawFront.x, jawFront.y, chin.x, chin.y)
        path.cubicTo(jawBack.x, jawBack.y, cheekBack.x, cheekBack.y, templeL.x, templeL.y)
    } else {
        path.cubicTo(cheekBack.x, cheekBack.y, jawBack.x, jawBack.y, chin.x, chin.y)
        path.cubicTo(jawFront.x, jawFront.y, cheekFront.x, cheekFront.y, templeL.x, templeL.y)
    }
    path.close()

    drawPath(
        path = path,
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinHighlight,
                HumanAnatomyPalette.SkinLight,
                HumanAnatomyPalette.SkinMid,
                HumanAnatomyPalette.SkinWarm,
                HumanAnatomyPalette.SkinShadow
            ),
            center = headPt(forwardX * 0.30f - facing * 0.06f, -0.22f),
            radius = headR * 1.44f
        )
    )

    // Facial plane sculpting: Forehead key sheen, Zygomatic cheekbone + warm blush, Hollow masseter jaw shadow
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.28f), Color.Transparent),
            center = headPt(forwardX * 0.32f, -0.28f),
            radius = headR * 0.34f
        ),
        radius = headR * 0.34f,
        center = headPt(forwardX * 0.32f, -0.28f)
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinWarm.copy(alpha = 0.24f), Color.Transparent),
            center = headPt(forwardX * 0.44f + facing * 0.08f, 0.22f),
            radius = headR * 0.32f
        ),
        radius = headR * 0.32f,
        center = headPt(forwardX * 0.44f + facing * 0.08f, 0.22f)
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.30f), Color.Transparent),
            center = headPt(-facing * 0.30f, 0.54f),
            radius = headR * 0.48f
        ),
        radius = headR * 0.48f,
        center = headPt(-facing * 0.30f, 0.54f)
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.24f), Color.Transparent),
            center = chin,
            radius = headR * 0.20f
        ),
        radius = headR * 0.20f,
        center = chin
    )

    // 3. Sculpted Anatomical Ears
    val cosYaw = forwardZ.coerceIn(0f, 1f)
    if (turn > 0.22f) {
        val earX = -facing * (0.64f * turn + 0.14f)
        drawRealisticEar(
            earCenter = headPt(earX, 0.08f),
            headR = headR,
            scaleW = 1.0f,
            scaleH = 1.0f,
            facing = facing
        )
    } else {
        listOf(-0.84f * widthTrim, 0.84f * widthTrim).forEach { sideX ->
            drawRealisticEar(
                earCenter = headPt(sideX, 0.08f),
                headR = headR,
                scaleW = 0.78f,
                scaleH = 0.85f,
                facing = if (sideX >= 0f) 1f else -1f
            )
        }
    }

    // 4. Recessed Eyes, Feathered Brows, 3D Nose, Natural Lips
    drawRealisticEyesAndBrows(
        path = path,
        headR = headR,
        forwardX = forwardX,
        cosYaw = cosYaw,
        blinkFactor = blinkFactor,
        headPt = ::headPt
    )
    drawRealisticNoseAndMouth(
        path = path,
        headR = headR,
        forwardX = forwardX,
        facing = facing,
        turn = turn,
        cosYaw = cosYaw,
        ux = ux,
        uy = uy,
        vx = vx,
        vy = vy,
        headPt = ::headPt
    )

    // 5. Layered 3D Hair Strands & Contoured Fabric Sweatband
    drawRealisticHairAndHeadband(
        path = path,
        headR = headR,
        forwardX = forwardX,
        facing = facing,
        turn = turn,
        widthTrim = widthTrim,
        headbandColor = headbandColor,
        headPt = ::headPt
    )
}

private fun DrawScope.drawBackViewHead(
    path: Path,
    head: Offset,
    headR: Float,
    headbandColor: Color,
    headPt: (Float, Float) -> Offset
) {
    listOf(-0.84f, 0.84f).forEach { sideX ->
        drawRealisticEar(
            earCenter = headPt(sideX, 0.08f),
            headR = headR,
            scaleW = 0.86f,
            scaleH = 0.94f,
            facing = if (sideX >= 0f) 1f else -1f
        )
    }

    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinMid,
                HumanAnatomyPalette.SkinWarm,
                HumanAnatomyPalette.SkinShadow,
                HumanAnatomyPalette.SkinDeepShadow
            ),
            center = headPt(0f, 0.44f),
            radius = headR * 1.12f
        ),
        topLeft = Offset(head.x - headR * 0.82f, head.y - headR * 0.94f),
        size = Size(headR * 1.64f, headR * 1.88f)
    )

    path.reset()
    path.moveTo(headPt(-0.80f, 0.22f).x, headPt(-0.80f, 0.22f).y)
    path.cubicTo(
        headPt(-0.92f, -0.58f).x, headPt(-0.92f, -0.58f).y,
        headPt(-0.48f, -1.06f).x, headPt(-0.48f, -1.06f).y,
        headPt(0f, -1.08f).x, headPt(0f, -1.08f).y
    )
    path.cubicTo(
        headPt(0.48f, -1.06f).x, headPt(0.48f, -1.06f).y,
        headPt(0.92f, -0.58f).x, headPt(0.92f, -0.58f).y,
        headPt(0.80f, 0.22f).x, headPt(0.80f, 0.22f).y
    )
    path.quadraticTo(
        headPt(0.44f, 0.62f).x, headPt(0.44f, 0.62f).y,
        headPt(0f, 0.68f).x, headPt(0f, 0.68f).y
    )
    path.quadraticTo(
        headPt(-0.44f, 0.62f).x, headPt(-0.44f, 0.62f).y,
        headPt(-0.80f, 0.22f).x, headPt(-0.80f, 0.22f).y
    )
    path.close()
    drawPath(
        path = path,
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.HairSheen,
                HumanAnatomyPalette.HairMid,
                HumanAnatomyPalette.HairBase,
                HumanAnatomyPalette.HairShadow
            ),
            center = headPt(0f, -0.34f),
            radius = headR * 1.22f
        )
    )

    // Back-of-head tapered hair locks & 3D headband quad
    listOf(-0.42f, 0f, 0.42f).forEach { sx ->
        path.reset()
        path.moveTo(headPt(sx, -0.56f).x, headPt(sx, -0.56f).y)
        path.quadraticTo(headPt(sx * 0.85f, 0.12f).x, headPt(sx * 0.85f, 0.12f).y, headPt(sx * 0.65f, 0.56f).x, headPt(sx * 0.65f, 0.56f).y)
        drawPath(
            path = path,
            color = HumanAnatomyPalette.HairSheen.copy(alpha = 0.36f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    val bLT = headPt(-0.83f, -0.40f)
    val bLB = headPt(-0.83f, -0.28f)
    val bMT = headPt(0f, -0.34f)
    val bMB = headPt(0f, -0.22f)
    val bRT = headPt(0.83f, -0.40f)
    val bRB = headPt(0.83f, -0.28f)
    path.reset()
    path.moveTo(bLT.x, bLT.y)
    path.quadraticTo(bMT.x, bMT.y, bRT.x, bRT.y)
    path.lineTo(bRB.x, bRB.y)
    path.quadraticTo(bMB.x, bMB.y, bLB.x, bLB.y)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(
                headbandColor.scaleLum(0.55f),
                headbandColor.scaleLum(0.92f),
                headbandColor.scaleLum(0.55f)
            ),
            start = bLT,
            end = bRT
        )
    )
}
