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

    // 1. Muscular adult male neck with sternocleidomastoid definition & Adam's apple facet
    drawAnatomicalLimbSegment(
        path = path,
        start = neckBase,
        end = Offset(head.x, head.y + u * 0.03f),
        frontStartR = u * 0.082f,
        frontMidR = u * 0.068f,
        frontEndR = u * 0.062f,
        frontMidRatio = 0.44f,
        backStartR = u * 0.086f,
        backMidR = u * 0.072f,
        backEndR = u * 0.064f,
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

    // Submental jaw-cast shadow under mandible onto neck
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.50f),
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.22f),
                Color.Transparent
            ),
            center = Offset(head.x + forwardX * u * 0.018f, head.y + u * 0.148f),
            radius = u * 0.100f
        ),
        radius = u * 0.100f,
        center = Offset(head.x + forwardX * u * 0.018f, head.y + u * 0.148f)
    )

    if (!pose.isBackView) {
        // Subtle laryngeal prominence (Adam's apple) catchlight + shadow hollow beneath
        val adamsApple = Offset(
            (head.x + neckBase.x) * 0.5f + forwardX * u * 0.022f,
            (head.y + neckBase.y) * 0.5f + u * 0.035f
        )
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.24f), Color.Transparent),
                center = adamsApple,
                radius = u * 0.026f
            ),
            radius = u * 0.026f,
            center = adamsApple
        )
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(adamsApple.x, adamsApple.y + u * 0.018f),
                radius = u * 0.026f
            ),
            radius = u * 0.026f,
            center = Offset(adamsApple.x, adamsApple.y + u * 0.018f)
        )

        // Sternocleidomastoid muscle contour shadow
        val scmStart = Offset(head.x - facing * u * 0.042f, head.y + u * 0.118f)
        val scmEnd = Offset(neckBase.x + facing * u * 0.016f, neckBase.y + u * 0.02f)
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(
                    HumanAnatomyPalette.SkinShadow.copy(alpha = 0.30f),
                    HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.18f)
                ),
                start = scmStart,
                end = scmEnd
            ),
            start = scmStart,
            end = scmEnd,
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    val headR = u * 0.166f
    val cosA = cos(angle)
    val sinA = sin(angle)
    val ux = cosA
    val uy = sinA
    val vx = -sinA
    val vy = cosA

    fun headPt(localX: Float, localY: Float): Offset = Offset(
        head.x + ux * localX * headR + vx * (localY * 1.12f) * headR,
        head.y + uy * localX * headR + vy * (localY * 1.12f) * headR
    )

    if (pose.isBackView) {
        drawBackViewMaleHead(path, head, headR, ::headPt)
        return
    }

    // 2. Chiseled Adult Male Cranium, Supraorbital Brow, Zygomatic Cheekbone & Squared Mandible
    val widthTrim = 1f - turn * 0.13f
    val profileEdgeFactor = ((turn - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val templeL = headPt(-0.86f * widthTrim, -0.34f)
    val templeR = headPt(0.86f * widthTrim, -0.34f)
    val topHead = headPt(-forwardX * 0.03f, -1.03f)
    val cheekBack = headPt(-facing * (0.80f * widthTrim), 0.24f)
    val cheekFront = headPt(facing * (0.85f * widthTrim + profileEdgeFactor * 0.09f), 0.14f)
    val gonialBack = headPt(-facing * (0.68f * widthTrim), 0.62f)
    val gonialFront = headPt(facing * (0.68f * widthTrim + profileEdgeFactor * 0.05f), 0.64f)
    val chinL = headPt(forwardX * 0.26f - facing * 0.14f, 0.99f)
    val chinR = headPt(forwardX * 0.32f + facing * (0.16f + profileEdgeFactor * 0.05f), 0.99f)
    val chinMid = Offset((chinL.x + chinR.x) * 0.5f, (chinL.y + chinR.y) * 0.5f)

    path.reset()
    path.moveTo(templeL.x, templeL.y)
    path.cubicTo(
        headPt(-0.84f * widthTrim, -0.92f).x, headPt(-0.84f * widthTrim, -0.92f).y,
        headPt(-0.36f, -1.05f).x, headPt(-0.36f, -1.05f).y,
        topHead.x, topHead.y
    )
    path.cubicTo(
        headPt(0.36f, -1.05f).x, headPt(0.36f, -1.05f).y,
        headPt(0.84f * widthTrim, -0.92f).x, headPt(0.84f * widthTrim, -0.92f).y,
        templeR.x, templeR.y
    )
    if (facing >= 0f) {
        path.cubicTo(cheekFront.x, cheekFront.y, gonialFront.x, gonialFront.y, chinR.x, chinR.y)
        path.quadraticTo(chinMid.x, chinMid.y + headR * 0.03f, chinL.x, chinL.y)
        path.cubicTo(gonialBack.x, gonialBack.y, cheekBack.x, cheekBack.y, templeL.x, templeL.y)
    } else {
        path.cubicTo(cheekBack.x, cheekBack.y, gonialBack.x, gonialBack.y, chinL.x, chinL.y)
        path.quadraticTo(chinMid.x, chinMid.y + headR * 0.03f, chinR.x, chinR.y)
        path.cubicTo(gonialFront.x, gonialFront.y, cheekFront.x, cheekFront.y, templeL.x, templeL.y)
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
            center = headPt(forwardX * 0.28f - facing * 0.05f, -0.24f),
            radius = headR * 1.46f
        )
    )

    // Brow ridge & forehead planes (natural adult male bone structure, never plastic sphere)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.24f), Color.Transparent),
            center = headPt(forwardX * 0.30f, -0.34f),
            radius = headR * 0.32f
        ),
        radius = headR * 0.32f,
        center = headPt(forwardX * 0.30f, -0.34f)
    )
    // Zygomatic cheek warmth + subtle sub-malar hollow beneath cheekbone
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinWarm.copy(alpha = 0.20f), Color.Transparent),
            center = headPt(forwardX * 0.42f + facing * 0.12f, 0.18f),
            radius = headR * 0.28f
        ),
        radius = headR * 0.28f,
        center = headPt(forwardX * 0.42f + facing * 0.12f, 0.18f)
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.26f), Color.Transparent),
            center = headPt(-facing * 0.36f, 0.44f),
            radius = headR * 0.36f
        ),
        radius = headR * 0.36f,
        center = headPt(-facing * 0.36f, 0.44f)
    )

    // 3. Natural Adult Male 5-o'Clock Stubble Shadow & Mandible Jaw Contour + Subtle Skin Grain
    drawMaleJawStubbleAndTexture(
        path = path,
        headR = headR,
        forwardX = forwardX,
        facing = facing,
        widthTrim = widthTrim,
        chinMid = chinMid,
        gonialBack = gonialBack,
        gonialFront = gonialFront,
        headPt = ::headPt
    )

    // Subtle rim studio light bounce on jaw edge (uses accent parameter gently without headband)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(headbandColor.copy(alpha = 0.08f), Color.Transparent),
            center = gonialBack,
            radius = headR * 0.30f
        ),
        radius = headR * 0.30f,
        center = gonialBack
    )

    // 4. Sculpted Anatomical Ears
    val cosYaw = forwardZ.coerceIn(0f, 1f)
    if (turn > 0.22f) {
        val earX = -facing * (0.64f * turn + 0.14f)
        drawRealisticEar(
            earCenter = headPt(earX, 0.07f),
            headR = headR,
            scaleW = 1.0f,
            scaleH = 1.0f,
            facing = facing
        )
    } else {
        listOf(-0.86f * widthTrim, 0.86f * widthTrim).forEach { sideX ->
            drawRealisticEar(
                earCenter = headPt(sideX, 0.07f),
                headR = headR,
                scaleW = 0.80f,
                scaleH = 0.88f,
                facing = if (sideX >= 0f) 1f else -1f
            )
        }
    }

    // 5. Deep-set Male Eyes, Thick Feathered Brows, Sculpted Nose, Natural Lips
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

    // 6. Short Textured Athletic Male Fade Haircut & Sideburns
    drawMaleTexturedHairAndFade(
        path = path,
        headR = headR,
        forwardX = forwardX,
        facing = facing,
        turn = turn,
        widthTrim = widthTrim,
        headPt = ::headPt
    )
}

private fun DrawScope.drawMaleJawStubbleAndTexture(
    path: Path,
    headR: Float,
    forwardX: Float,
    facing: Float,
    widthTrim: Float,
    chinMid: Offset,
    gonialBack: Offset,
    gonialFront: Offset,
    headPt: (Float, Float) -> Offset
) {
    // Soft shadow beard-line following mandible from cheek-sideburn around chin
    val cheekZoneBack = headPt(-facing * 0.66f * widthTrim, 0.34f)
    val cheekZoneFront = headPt(facing * 0.66f * widthTrim, 0.34f)
    val mouthCornerBack = headPt(forwardX * 0.34f - facing * 0.24f, 0.44f)
    val mouthCornerFront = headPt(forwardX * 0.44f + facing * 0.24f, 0.44f)

    path.reset()
    path.moveTo(cheekZoneBack.x, cheekZoneBack.y)
    path.quadraticTo(mouthCornerBack.x, mouthCornerBack.y, headPt(forwardX * 0.44f, 0.42f).x, headPt(forwardX * 0.44f, 0.42f).y)
    path.quadraticTo(mouthCornerFront.x, mouthCornerFront.y, cheekZoneFront.x, cheekZoneFront.y)
    path.lineTo(gonialFront.x, gonialFront.y)
    path.quadraticTo(chinMid.x, chinMid.y + headR * 0.04f, gonialBack.x, gonialBack.y)
    path.close()

    drawPath(
        path = path,
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.StubbleTone.copy(alpha = 0.22f),
                HumanAnatomyPalette.StubbleTone.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = headPt(forwardX * 0.26f, 0.72f),
            radius = headR * 0.82f
        )
    )

    // Subtle facial pore / stubble micro-grain dots along jaw & upper lip (natural skin texture)
    val grainOffsets = listOf(
        -0.44f to 0.64f, -0.28f to 0.74f, -0.10f to 0.80f, 0.08f to 0.82f,
        0.26f to 0.76f, 0.42f to 0.66f, -0.16f to 0.40f, 0.16f to 0.40f
    )
    grainOffsets.forEach { (gx, gy) ->
        val pt = headPt(forwardX * 0.24f + gx * widthTrim * 0.78f, gy)
        drawCircle(
            color = HumanAnatomyPalette.StubbleTone.copy(alpha = 0.20f),
            radius = (headR * 0.015f).coerceAtLeast(0.6f),
            center = pt
        )
    }

    // Crisp chin cleft / squared chin highlight
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(chinMid.x, chinMid.y - headR * 0.06f),
            radius = headR * 0.16f
        ),
        radius = headR * 0.16f,
        center = Offset(chinMid.x, chinMid.y - headR * 0.06f)
    )
}

private fun DrawScope.drawBackViewMaleHead(
    path: Path,
    head: Offset,
    headR: Float,
    headPt: (Float, Float) -> Offset
) {
    listOf(-0.85f, 0.85f).forEach { sideX ->
        drawRealisticEar(
            earCenter = headPt(sideX, 0.07f),
            headR = headR,
            scaleW = 0.86f,
            scaleH = 0.94f,
            facing = if (sideX >= 0f) 1f else -1f
        )
    }

    // Lower occipital skull & nape skin base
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
        topLeft = Offset(head.x - headR * 0.84f, head.y - headR * 0.92f),
        size = Size(headR * 1.68f, headR * 1.88f)
    )

    // Clean tapered athletic fade (shaved/short tapered nape rising smoothly into textured crown)
    path.reset()
    path.moveTo(headPt(-0.78f, 0.14f).x, headPt(-0.78f, 0.14f).y)
    path.cubicTo(
        headPt(-0.90f, -0.58f).x, headPt(-0.90f, -0.58f).y,
        headPt(-0.46f, -1.04f).x, headPt(-0.46f, -1.04f).y,
        headPt(0f, -1.06f).x, headPt(0f, -1.06f).y
    )
    path.cubicTo(
        headPt(0.46f, -1.04f).x, headPt(0.46f, -1.04f).y,
        headPt(0.90f, -0.58f).x, headPt(0.90f, -0.58f).y,
        headPt(0.78f, 0.14f).x, headPt(0.78f, 0.14f).y
    )
    path.quadraticTo(
        headPt(0.42f, 0.42f).x, headPt(0.42f, 0.42f).y,
        headPt(0f, 0.46f).x, headPt(0f, 0.46f).y
    )
    path.quadraticTo(
        headPt(-0.42f, 0.42f).x, headPt(-0.42f, 0.42f).y,
        headPt(-0.78f, 0.14f).x, headPt(-0.78f, 0.14f).y
    )
    path.close()
    drawPath(
        path = path,
        brush = safeVerticalBrush(
            colors = listOf(
                HumanAnatomyPalette.HairSheen,
                HumanAnatomyPalette.HairMid,
                HumanAnatomyPalette.HairBase,
                HumanAnatomyPalette.HairBase.copy(alpha = 0.72f)
            ),
            startY = headPt(0f, -1.04f).y,
            endY = headPt(0f, 0.48f).y
        )
    )

    // Short tapered occipital hair grain strokes
    listOf(-0.40f, -0.14f, 0.14f, 0.40f).forEach { sx ->
        path.reset()
        path.moveTo(headPt(sx, -0.68f).x, headPt(sx, -0.68f).y)
        path.quadraticTo(
            headPt(sx * 0.90f, -0.16f).x, headPt(sx * 0.90f, -0.16f).y,
            headPt(sx * 0.78f, 0.28f).x, headPt(sx * 0.78f, 0.28f).y
        )
        drawPath(
            path = path,
            color = HumanAnatomyPalette.HairSheen.copy(alpha = 0.34f),
            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
