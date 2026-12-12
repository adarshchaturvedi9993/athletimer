package com.luckydev.athletimer.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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

    // 1. Anatomical neck (strong athletic base + subtle sternocleidomastoid contour)
    drawAnatomicalLimbSegment(
        path = path,
        start = neckBase,
        end = Offset(head.x, head.y + u * 0.03f),
        frontStartR = u * 0.082f,
        frontMidR = u * 0.071f,
        frontEndR = u * 0.065f,
        frontMidRatio = 0.45f,
        backStartR = u * 0.084f,
        backMidR = u * 0.072f,
        backEndR = u * 0.066f,
        backMidRatio = 0.48f,
        frontSideSign = facing,
        lightColor = HumanAnatomyPalette.SkinLight,
        midColor = HumanAnatomyPalette.SkinMid,
        shadowColor = HumanAnatomyPalette.SkinShadow,
        rimHighlight = true,
        rimColor = HumanAnatomyPalette.SkinHighlight
    )

    if (!pose.isBackView) {
        drawLine(
            color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.34f),
            start = Offset(head.x - facing * u * 0.036f, head.y + u * 0.12f),
            end = Offset(neckBase.x, neckBase.y + u * 0.03f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    val headR = u * 0.194f
    val cosA = cos(angle)
    val sinA = sin(angle)
    val ux = cosA
    val uy = sinA
    val vx = -sinA
    val vy = cosA

    fun headPt(localX: Float, localY: Float): Offset = Offset(
        head.x + ux * localX * headR + vx * localY * headR,
        head.y + uy * localX * headR + vy * localY * headR
    )

    if (pose.isBackView) {
        drawBackViewHead(path, head, headR, headbandColor, ::headPt)
        return
    }

    // FRONT / 3/4 / SIDE VIEW: Sculpted cranial + cheekbone + jaw + chin anatomy
    val browL = headPt(-0.88f, -0.30f)
    val browR = headPt(0.88f, -0.30f)
    val topHead = headPt(0f, -1.02f)
    val cheekBack = headPt(-facing * 0.84f, 0.30f)
    val cheekFront = headPt(facing * (0.90f - turn * 0.04f), 0.24f)
    val jawBack = headPt(-facing * 0.50f, 0.78f)
    val chin = headPt(forwardX * 0.20f, 1.04f)
    val jawFront = headPt(facing * 0.68f, 0.74f)

    path.reset()
    path.moveTo(browL.x, browL.y)
    path.cubicTo(
        headPt(-0.86f, -0.90f).x, headPt(-0.86f, -0.90f).y,
        headPt(-0.34f, -1.04f).x, headPt(-0.34f, -1.04f).y,
        topHead.x, topHead.y
    )
    path.cubicTo(
        headPt(0.34f, -1.04f).x, headPt(0.34f, -1.04f).y,
        headPt(0.86f, -0.90f).x, headPt(0.86f, -0.90f).y,
        browR.x, browR.y
    )
    if (facing >= 0f) {
        path.cubicTo(cheekFront.x, cheekFront.y, jawFront.x, jawFront.y, chin.x, chin.y)
        path.cubicTo(jawBack.x, jawBack.y, cheekBack.x, cheekBack.y, browL.x, browL.y)
    } else {
        path.cubicTo(cheekBack.x, cheekBack.y, jawBack.x, jawBack.y, chin.x, chin.y)
        path.cubicTo(jawFront.x, jawFront.y, cheekFront.x, cheekFront.y, browL.x, browL.y)
    }
    path.close()

    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(
                HumanAnatomyPalette.SkinHighlight,
                HumanAnatomyPalette.SkinLight,
                HumanAnatomyPalette.SkinMid,
                HumanAnatomyPalette.SkinShadow
            ),
            center = headPt(forwardX * 0.32f, -0.22f),
            radius = headR * 1.45f
        )
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(HumanAnatomyPalette.SkinWarm.copy(alpha = 0.28f), Color.Transparent),
            center = headPt(forwardX * 0.44f, 0.22f),
            radius = headR * 0.42f
        ),
        radius = headR * 0.42f,
        center = headPt(forwardX * 0.44f, 0.22f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.36f), Color.Transparent),
            center = headPt(-facing * 0.22f, 0.88f),
            radius = headR * 0.56f
        ),
        radius = headR * 0.56f,
        center = headPt(-facing * 0.22f, 0.88f)
    )

    // Anatomical Ears
    if (turn > 0.20f) {
        val earCenter = headPt(-facing * 0.74f * turn.coerceAtLeast(0.45f), 0.12f)
        drawOval(
            color = HumanAnatomyPalette.SkinMid,
            topLeft = Offset(earCenter.x - headR * 0.12f, earCenter.y - headR * 0.20f),
            size = Size(headR * 0.24f, headR * 0.40f)
        )
        drawOval(
            color = HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.42f),
            topLeft = Offset(earCenter.x - headR * 0.06f, earCenter.y - headR * 0.11f),
            size = Size(headR * 0.12f, headR * 0.22f)
        )
    } else {
        listOf(-0.88f, 0.88f).forEach { sideX ->
            val earCenter = headPt(sideX, 0.10f)
            drawOval(
                color = HumanAnatomyPalette.SkinMid,
                topLeft = Offset(earCenter.x - headR * 0.095f, earCenter.y - headR * 0.17f),
                size = Size(headR * 0.19f, headR * 0.34f)
            )
            drawOval(
                color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.38f),
                topLeft = Offset(earCenter.x - headR * 0.045f, earCenter.y - headR * 0.09f),
                size = Size(headR * 0.09f, headR * 0.18f)
            )
        }
    }

    // Softly Sculpted Nose
    val noseBridgeTop = headPt(forwardX * 0.48f, -0.05f)
    val noseTip = headPt(forwardX * 0.86f + facing * 0.08f * forwardZ.coerceAtLeast(0f), 0.20f)
    val noseBase = headPt(forwardX * 0.58f, 0.29f)
    drawLine(
        color = HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.55f),
        start = noseBridgeTop,
        end = noseTip,
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )
    path.reset()
    path.moveTo(noseTip.x, noseTip.y)
    path.quadraticTo(
        headPt(forwardX * 0.84f, 0.30f).x,
        headPt(forwardX * 0.84f, 0.30f).y,
        noseBase.x,
        noseBase.y
    )
    drawPath(
        path = path,
        color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.62f),
        style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
    )
    drawCircle(
        color = HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.32f),
        radius = headR * 0.036f,
        center = headPt(forwardX * 0.62f, 0.26f)
    )

    // Almond Eyes + Eyebrows
    val eyeOpenScale = (1f - blinkFactor).coerceIn(0.08f, 1f)
    val cosYaw = forwardZ.coerceIn(0f, 1f)
    val leftEyeLocalX = 0.34f * cosYaw + forwardX * 0.40f
    val rightEyeLocalX = -0.34f * cosYaw + forwardX * 0.40f
    val visibleEyes = buildList {
        val nearIsLeft = forwardX < 0f
        if (cosYaw > 0.26f || nearIsLeft) add(leftEyeLocalX to (0.66f + 0.34f * cosYaw))
        if (cosYaw > 0.26f || !nearIsLeft) add(rightEyeLocalX to (0.66f + 0.34f * cosYaw))
    }

    visibleEyes.forEach { (ex, scaleX) ->
        val eyeC = headPt(ex, -0.05f)
        val eyeRx = headR * 0.132f * scaleX
        val eyeRy = headR * 0.068f * eyeOpenScale

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.22f), Color.Transparent),
                center = headPt(ex, -0.09f),
                radius = headR * 0.19f
            ),
            radius = headR * 0.19f,
            center = headPt(ex, -0.09f)
        )

        val browStart = headPt(ex - 0.16f * scaleX, -0.20f)
        val browPeak = headPt(ex + 0.02f * scaleX, -0.24f)
        val browEnd = headPt(ex + 0.16f * scaleX, -0.19f)
        path.reset()
        path.moveTo(browStart.x, browStart.y)
        path.quadraticTo(browPeak.x, browPeak.y, browEnd.x, browEnd.y)
        drawPath(
            path = path,
            color = HumanAnatomyPalette.HairBase.copy(alpha = 0.90f),
            style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
        )

        if (eyeOpenScale > 0.2f) {
            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 1.45f, eyeC.x + eyeRx, eyeC.y)
            path.quadraticTo(eyeC.x, eyeC.y + eyeRy * 1.35f, eyeC.x - eyeRx, eyeC.y)
            path.close()
            drawPath(path = path, color = HumanAnatomyPalette.ScleraWhite)

            val irisC = Offset(eyeC.x + forwardX * eyeRx * 0.16f, eyeC.y)
            val irisR = (eyeRx * 0.50f).coerceAtMost(eyeRy * 1.08f)
            drawCircle(color = HumanAnatomyPalette.EyeIris, radius = irisR, center = irisC)
            drawCircle(color = HumanAnatomyPalette.PupilBlack, radius = irisR * 0.50f, center = irisC)
            drawCircle(
                color = Color.White.copy(alpha = 0.88f),
                radius = irisR * 0.22f,
                center = Offset(irisC.x - irisR * 0.26f, irisC.y - irisR * 0.26f)
            )

            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y + eyeRy * 0.1f)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 1.45f, eyeC.x + eyeRx, eyeC.y + eyeRy * 0.1f)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.HairBase.copy(alpha = 0.72f),
                style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
            )
        } else {
            drawLine(
                color = HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.85f),
                start = Offset(eyeC.x - eyeRx, eyeC.y),
                end = Offset(eyeC.x + eyeRx, eyeC.y),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // Two-Tone Lips & Chin Shading
    val mouthCenter = headPt(forwardX * 0.44f, 0.54f)
    val mouthHalf = headR * (0.20f - turn * 0.05f)
    val mLeft = Offset(mouthCenter.x - ux * mouthHalf, mouthCenter.y - uy * mouthHalf)
    val mRight = Offset(mouthCenter.x + ux * mouthHalf, mouthCenter.y + uy * mouthHalf)

    path.reset()
    path.moveTo(mLeft.x, mLeft.y)
    path.quadraticTo(
        mouthCenter.x - vx * headR * 0.055f,
        mouthCenter.y - vy * headR * 0.055f,
        mRight.x,
        mRight.y
    )
    path.quadraticTo(mouthCenter.x, mouthCenter.y + vy * headR * 0.01f, mLeft.x, mLeft.y)
    path.close()
    drawPath(path = path, color = HumanAnatomyPalette.LipUpper.copy(alpha = 0.90f))

    path.reset()
    path.moveTo(mLeft.x + ux * mouthHalf * 0.12f, mLeft.y + uy * mouthHalf * 0.12f)
    path.quadraticTo(
        mouthCenter.x + vx * headR * 0.075f,
        mouthCenter.y + vy * headR * 0.075f,
        mRight.x - ux * mouthHalf * 0.12f,
        mRight.y - uy * mouthHalf * 0.12f
    )
    path.close()
    drawPath(path = path, color = HumanAnatomyPalette.LipLower.copy(alpha = 0.86f))

    drawLine(
        color = HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.46f),
        start = mLeft,
        end = mRight,
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.25f), Color.Transparent),
            center = headPt(forwardX * 0.40f, 0.72f),
            radius = headR * 0.18f
        ),
        radius = headR * 0.18f,
        center = headPt(forwardX * 0.40f, 0.72f)
    )

    // Layered Athletic Hair & Sweatband
    path.reset()
    val napeDrop = 0.04f + turn * 0.54f
    val backReach = 0.88f + turn * 0.06f
    val hairBack = headPt(-facing * backReach, -0.18f + turn * 0.42f)
    val hairNape = headPt(-facing * (0.85f - turn * 0.08f), napeDrop)
    val hairCrown = headPt(-facing * 0.14f * turn, -1.12f)
    val hairFront = headPt(facing * (0.84f - (1f - turn) * 0.04f), -0.44f)
    val hairTemple = headPt(-facing * (0.26f * turn), -0.34f)

    path.moveTo(hairNape.x, hairNape.y)
    path.cubicTo(
        hairBack.x, hairBack.y,
        headPt(-facing * 0.96f, -0.94f).x, headPt(-facing * 0.96f, -0.94f).y,
        hairCrown.x, hairCrown.y
    )
    path.cubicTo(
        headPt(facing * 0.50f, -1.10f).x, headPt(facing * 0.50f, -1.10f).y,
        hairFront.x, hairFront.y,
        headPt(facing * 0.82f, -0.34f).x, headPt(facing * 0.82f, -0.34f).y
    )
    path.quadraticTo(
        hairTemple.x, hairTemple.y,
        hairNape.x, hairNape.y
    )
    path.close()

    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                HumanAnatomyPalette.HairBase,
                HumanAnatomyPalette.HairSheen,
                HumanAnatomyPalette.HairMid,
                HumanAnatomyPalette.HairBase
            ),
            start = headPt(-0.6f, -1.08f),
            end = headPt(0.7f, 0.35f)
        )
    )

    drawLine(
        color = headbandColor,
        start = headPt(-0.88f, -0.40f),
        end = headPt(0.88f, -0.40f),
        strokeWidth = 2.6.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.25f),
        start = headPt(-0.48f, -0.43f),
        end = headPt(0.48f, -0.43f),
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawBackViewHead(
    path: Path,
    head: Offset,
    headR: Float,
    headbandColor: Color,
    headPt: (Float, Float) -> Offset
) {
    val leftEar = headPt(-0.92f, 0.10f)
    val rightEar = headPt(0.92f, 0.10f)
    listOf(leftEar, rightEar).forEach { ear ->
        drawOval(
            color = HumanAnatomyPalette.SkinMid,
            topLeft = Offset(ear.x - headR * 0.11f, ear.y - headR * 0.21f),
            size = Size(headR * 0.22f, headR * 0.42f)
        )
        drawOval(
            color = HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.36f),
            topLeft = Offset(ear.x - headR * 0.055f, ear.y - headR * 0.11f),
            size = Size(headR * 0.11f, headR * 0.22f)
        )
    }

    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                HumanAnatomyPalette.SkinMid,
                HumanAnatomyPalette.SkinShadow,
                HumanAnatomyPalette.SkinDeepShadow
            ),
            center = headPt(0f, 0.45f),
            radius = headR * 1.15f
        ),
        topLeft = Offset(head.x - headR * 0.88f, head.y - headR * 0.96f),
        size = Size(headR * 1.76f, headR * 1.90f)
    )

    path.reset()
    path.moveTo(headPt(-0.85f, 0.24f).x, headPt(-0.85f, 0.24f).y)
    path.cubicTo(
        headPt(-0.98f, -0.58f).x, headPt(-0.98f, -0.58f).y,
        headPt(-0.50f, -1.10f).x, headPt(-0.50f, -1.10f).y,
        headPt(0f, -1.12f).x, headPt(0f, -1.12f).y
    )
    path.cubicTo(
        headPt(0.50f, -1.10f).x, headPt(0.50f, -1.10f).y,
        headPt(0.98f, -0.58f).x, headPt(0.98f, -0.58f).y,
        headPt(0.85f, 0.24f).x, headPt(0.85f, 0.24f).y
    )
    path.quadraticTo(
        headPt(0.46f, 0.68f).x, headPt(0.46f, 0.68f).y,
        headPt(0f, 0.74f).x, headPt(0f, 0.74f).y
    )
    path.quadraticTo(
        headPt(-0.46f, 0.68f).x, headPt(-0.46f, 0.68f).y,
        headPt(-0.85f, 0.24f).x, headPt(-0.85f, 0.24f).y
    )
    path.close()
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(
                HumanAnatomyPalette.HairSheen,
                HumanAnatomyPalette.HairMid,
                HumanAnatomyPalette.HairBase,
                HumanAnatomyPalette.HairShadow
            ),
            center = headPt(0f, -0.36f),
            radius = headR * 1.25f
        )
    )

    drawLine(
        color = HumanAnatomyPalette.HairSheen.copy(alpha = 0.50f),
        start = headPt(-0.45f, -0.68f),
        end = headPt(0.45f, -0.68f),
        strokeWidth = 2.0.dp.toPx(),
        cap = StrokeCap.Round
    )

    drawLine(
        color = headbandColor,
        start = headPt(-0.89f, -0.36f),
        end = headPt(0.89f, -0.36f),
        strokeWidth = 2.8.dp.toPx(),
        cap = StrokeCap.Round
    )
}
