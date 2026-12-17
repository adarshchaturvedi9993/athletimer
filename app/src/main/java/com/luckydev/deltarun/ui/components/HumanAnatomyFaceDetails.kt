package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Renders realistic adult male facial anatomy: deeper-set eyes with stronger straight brows and brow-ridge occlusion,
 * broader sculpted nasal bridge & nostrils, natural muted male lips, sculpted ears, and a clean athletic short fade haircut.
 */
internal fun DrawScope.drawRealisticEar(
    earCenter: Offset,
    headR: Float,
    scaleW: Float,
    scaleH: Float,
    facing: Float
) {
    val w = headR * 0.20f * scaleW
    val h = headR * 0.38f * scaleH
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinLight,
                HumanAnatomyPalette.SkinMid,
                HumanAnatomyPalette.SkinWarm,
                HumanAnatomyPalette.SkinShadow
            ),
            center = Offset(earCenter.x + facing * w * 0.10f, earCenter.y),
            radius = (h * 0.65f).coerceAtLeast(1f)
        ),
        topLeft = Offset(earCenter.x - w * 0.5f, earCenter.y - h * 0.5f),
        size = Size(w, h)
    )
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.54f),
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.26f),
                Color.Transparent
            ),
            center = Offset(earCenter.x + facing * w * 0.06f, earCenter.y + h * 0.02f),
            radius = (h * 0.32f).coerceAtLeast(1f)
        ),
        topLeft = Offset(earCenter.x - w * 0.26f, earCenter.y - h * 0.25f),
        size = Size(w * 0.52f, h * 0.50f)
    )
    drawOval(
        color = HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.26f),
        topLeft = Offset(earCenter.x - w * 0.45f, earCenter.y - h * 0.44f),
        size = Size(w * 0.90f, h * 0.88f),
        style = Stroke(width = 0.85.dp.toPx())
    )
}

internal fun DrawScope.drawRealisticEyesAndBrows(
    path: Path,
    headR: Float,
    forwardX: Float,
    cosYaw: Float,
    blinkFactor: Float,
    headPt: (Float, Float) -> Offset
) {
    val eyeOpenScale = (1f - blinkFactor).coerceIn(0.08f, 1f)
    val leftEyeLocalX = 0.30f * cosYaw + forwardX * 0.40f
    val rightEyeLocalX = -0.30f * cosYaw + forwardX * 0.40f
    val visibleEyes = buildList {
        val nearIsLeft = forwardX < 0f
        if (cosYaw > 0.24f || nearIsLeft) add(leftEyeLocalX to (0.52f + 0.48f * cosYaw))
        if (cosYaw > 0.24f || !nearIsLeft) add(rightEyeLocalX to (0.52f + 0.48f * cosYaw))
    }

    visibleEyes.forEach { (ex, scaleX) ->
        val eyeC = headPt(ex, -0.055f)
        val eyeRx = headR * 0.096f * scaleX
        // Adult male aperture: realistic focused slightly narrower palpebral opening
        val eyeRy = headR * 0.037f * eyeOpenScale

        // 1. Deeper supraorbital brow-bone shadow across upper eye socket
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    HumanAnatomyPalette.SkinShadow.copy(alpha = 0.36f),
                    HumanAnatomyPalette.SkinMid.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = headPt(ex, -0.105f),
                radius = headR * 0.18f
            ),
            radius = headR * 0.18f,
            center = headPt(ex, -0.105f)
        )

        // 2. Broader, straighter adult male eyebrow set lower over the orbital rim
        val browInner = headPt(ex - 0.135f * scaleX, -0.158f)
        val browArch = headPt(ex + 0.025f * scaleX, -0.182f)
        val browTail = headPt(ex + 0.145f * scaleX, -0.156f)
        val browThick = headR * 0.048f
        path.reset()
        path.moveTo(browInner.x, browInner.y - browThick * 0.54f)
        path.quadraticTo(browArch.x, browArch.y - browThick * 0.52f, browTail.x, browTail.y)
        path.quadraticTo(browArch.x, browArch.y + browThick * 0.44f, browInner.x, browInner.y + browThick * 0.52f)
        path.close()
        drawPath(
            path = path,
            brush = safeLinearBrush(
                colors = listOf(
                    HumanAnatomyPalette.HairBase.copy(alpha = 0.86f),
                    HumanAnatomyPalette.HairBase.copy(alpha = 0.94f),
                    HumanAnatomyPalette.HairMid.copy(alpha = 0.72f)
                ),
                start = browInner,
                end = browTail
            )
        )

        if (eyeOpenScale > 0.24f) {
            // 3. Natural warm sclera with slight corner shading
            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y + eyeRy * 0.06f)
            path.cubicTo(
                eyeC.x - eyeRx * 0.42f, eyeC.y - eyeRy * 1.42f,
                eyeC.x + eyeRx * 0.42f, eyeC.y - eyeRy * 1.38f,
                eyeC.x + eyeRx, eyeC.y + eyeRy * 0.04f
            )
            path.cubicTo(
                eyeC.x + eyeRx * 0.42f, eyeC.y + eyeRy * 1.18f,
                eyeC.x - eyeRx * 0.42f, eyeC.y + eyeRy * 1.20f,
                eyeC.x - eyeRx, eyeC.y + eyeRy * 0.06f
            )
            path.close()
            drawPath(
                path = path,
                brush = safeRadialBrush(
                    colors = listOf(
                        HumanAnatomyPalette.ScleraWhite,
                        HumanAnatomyPalette.ScleraWhite.copy(alpha = 0.94f),
                        HumanAnatomyPalette.ScleraShade
                    ),
                    center = Offset(eyeC.x + forwardX * eyeRx * 0.12f, eyeC.y + eyeRy * 0.10f),
                    radius = (eyeRx * 1.08f).coerceAtLeast(1f)
                )
            )

            // 4. Layered realistic iris + limbal ring + upper-lid cast shadow + small natural catchlight
            val irisC = Offset(eyeC.x + forwardX * eyeRx * 0.12f, eyeC.y + eyeRy * 0.04f)
            val irisR = (eyeRx * 0.43f).coerceAtMost(eyeRy * 1.04f)
            drawCircle(
                color = HumanAnatomyPalette.PupilBlack.copy(alpha = 0.88f),
                radius = irisR,
                center = irisC
            )
            drawCircle(
                brush = safeRadialBrush(
                    colors = listOf(
                        HumanAnatomyPalette.EyeIrisBright,
                        HumanAnatomyPalette.EyeIris,
                        HumanAnatomyPalette.PupilBlack
                    ),
                    center = Offset(irisC.x, irisC.y + irisR * 0.18f),
                    radius = irisR.coerceAtLeast(1f)
                ),
                radius = irisR * 0.90f,
                center = irisC
            )
            drawCircle(
                color = HumanAnatomyPalette.PupilBlack,
                radius = irisR * 0.48f,
                center = irisC
            )

            // Upper-eyelid shadow veil
            path.reset()
            path.moveTo(eyeC.x - eyeRx * 0.96f, eyeC.y - eyeRy * 0.12f)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 1.42f, eyeC.x + eyeRx * 0.96f, eyeC.y - eyeRy * 0.12f)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 0.36f, eyeC.x - eyeRx * 0.96f, eyeC.y - eyeRy * 0.12f)
            path.close()
            drawPath(path = path, color = Color(0x581C0D0A))

            drawCircle(
                color = Color.White.copy(alpha = 0.80f),
                radius = (irisR * 0.16f).coerceAtLeast(0.75f),
                center = Offset(irisC.x - irisR * 0.24f, irisC.y - irisR * 0.18f)
            )

            // Natural eyelid rim (no cosmetic lash flare) + subtle under-eye orbital fold
            path.reset()
            path.moveTo(eyeC.x - eyeRx * 0.98f, eyeC.y + eyeRy * 0.06f)
            path.cubicTo(
                eyeC.x - eyeRx * 0.42f, eyeC.y - eyeRy * 1.42f,
                eyeC.x + eyeRx * 0.42f, eyeC.y - eyeRy * 1.38f,
                eyeC.x + eyeRx * 0.98f, eyeC.y + eyeRy * 0.04f
            )
            drawPath(
                path = path,
                color = HumanAnatomyPalette.HairShadow.copy(alpha = 0.72f),
                style = Stroke(width = 0.95.dp.toPx(), cap = StrokeCap.Round)
            )
            path.reset()
            path.moveTo(eyeC.x - eyeRx * 0.82f, eyeC.y + eyeRy * 1.45f)
            path.quadraticTo(eyeC.x, eyeC.y + eyeRy * 2.05f, eyeC.x + eyeRx * 0.82f, eyeC.y + eyeRy * 1.40f)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.24f),
                style = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round)
            )
        } else {
            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y)
            path.quadraticTo(eyeC.x, eyeC.y + eyeRy * 0.45f, eyeC.x + eyeRx, eyeC.y)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.HairBase.copy(alpha = 0.75f),
                style = Stroke(width = 1.05.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

internal fun DrawScope.drawRealisticNoseAndMouth(
    path: Path,
    headR: Float,
    forwardX: Float,
    facing: Float,
    turn: Float,
    cosYaw: Float,
    ux: Float,
    uy: Float,
    vx: Float,
    vy: Float,
    headPt: (Float, Float) -> Offset
) {
    // 1. Stronger Straight Adult Male Nasal Bridge & Alar Planes
    val bridgeTop = headPt(forwardX * 0.44f, -0.11f)
    val bridgeMid = headPt(forwardX * 0.64f, 0.05f)
    val noseTip = headPt(forwardX * 0.82f + facing * 0.055f * cosYaw, 0.22f)
    val noseBase = headPt(forwardX * 0.50f, 0.295f)
    val sideDir = if (turn > 0.25f) -facing else -1f

    val lateralEdge = headPt(forwardX * 0.45f + sideDir * (0.125f * (1f - turn * 0.42f)), 0.14f)
    val alarOuter = headPt(forwardX * 0.58f + sideDir * (0.16f * (1f - turn * 0.34f)), 0.25f)
    path.reset()
    path.moveTo(bridgeTop.x, bridgeTop.y)
    path.quadraticTo(bridgeMid.x, bridgeMid.y, noseTip.x, noseTip.y)
    path.lineTo(noseBase.x, noseBase.y)
    path.quadraticTo(alarOuter.x, alarOuter.y, lateralEdge.x, lateralEdge.y)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.38f),
                HumanAnatomyPalette.SkinMid.copy(alpha = 0.20f),
                Color.Transparent
            ),
            start = lateralEdge,
            end = bridgeMid
        )
    )

    // Subtle matte highlight along nasal dorsum & tip
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.38f), Color.Transparent),
            center = Offset((bridgeMid.x + noseTip.x) * 0.5f, (bridgeMid.y + noseTip.y) * 0.5f),
            radius = headR * 0.11f
        ),
        radius = headR * 0.11f,
        center = Offset((bridgeMid.x + noseTip.x) * 0.5f, (bridgeMid.y + noseTip.y) * 0.5f)
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.42f), Color.Transparent),
            center = noseTip,
            radius = headR * 0.068f
        ),
        radius = headR * 0.068f,
        center = noseTip
    )

    // Sub-nasal shadow + realistic nostrils
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.36f), Color.Transparent),
            center = Offset(noseBase.x + forwardX * headR * 0.03f, noseBase.y + headR * 0.01f),
            radius = headR * 0.11f
        ),
        radius = headR * 0.11f,
        center = Offset(noseBase.x + forwardX * headR * 0.03f, noseBase.y + headR * 0.01f)
    )
    val nostrilSpan = headR * (0.072f - turn * 0.024f)
    if (cosYaw > 0.28f) {
        drawCircle(
            color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.38f),
            radius = headR * 0.020f,
            center = Offset(noseBase.x - ux * nostrilSpan, noseBase.y - uy * nostrilSpan)
        )
        drawCircle(
            color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.38f),
            radius = headR * 0.020f,
            center = Offset(noseBase.x + ux * nostrilSpan, noseBase.y + uy * nostrilSpan)
        )
    } else {
        drawCircle(
            color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.42f),
            radius = headR * 0.024f,
            center = Offset(noseBase.x - facing * headR * 0.024f, noseBase.y - headR * 0.01f)
        )
    }

    // Subtle nasolabial facial structure lines on mature male face
    if (cosYaw > 0.30f) {
        listOf(-1f, 1f).forEach { dir ->
            val nlStart = Offset(noseBase.x + ux * nostrilSpan * 1.45f * dir, noseBase.y + uy * nostrilSpan * 1.45f * dir)
            val nlEnd = headPt(forwardX * 0.36f + dir * 0.22f * cosYaw, 0.50f)
            drawLine(
                color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.20f),
                start = nlStart,
                end = nlEnd,
                strokeWidth = 0.85.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // 2. Natural Philtrum + Muted Natural Adult Male Mouth (broader, thinner upper lip, no glossy lipstick look)
    val philtrum = headPt(forwardX * 0.46f, 0.39f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.22f), Color.Transparent),
            center = philtrum,
            radius = headR * 0.065f
        ),
        radius = headR * 0.065f,
        center = philtrum
    )

    val mouthCenter = headPt(forwardX * 0.45f, 0.52f)
    val mouthHalf = headR * (0.195f - turn * 0.058f)
    val mLeft = Offset(mouthCenter.x - ux * mouthHalf, mouthCenter.y - uy * mouthHalf)
    val mRight = Offset(mouthCenter.x + ux * mouthHalf, mouthCenter.y + uy * mouthHalf)

    val bowL = Offset(mouthCenter.x - ux * mouthHalf * 0.26f - vx * headR * 0.030f, mouthCenter.y - uy * mouthHalf * 0.26f - vy * headR * 0.030f)
    val bowDip = Offset(mouthCenter.x - vx * headR * 0.018f, mouthCenter.y - vy * headR * 0.018f)
    val bowR = Offset(mouthCenter.x + ux * mouthHalf * 0.26f - vx * headR * 0.030f, mouthCenter.y + uy * mouthHalf * 0.26f - vy * headR * 0.030f)
    path.reset()
    path.moveTo(mLeft.x, mLeft.y)
    path.quadraticTo((mLeft.x + bowL.x) * 0.5f, (mLeft.y + bowL.y) * 0.5f - vy * headR * 0.004f, bowL.x, bowL.y)
    path.lineTo(bowDip.x, bowDip.y)
    path.lineTo(bowR.x, bowR.y)
    path.quadraticTo((mRight.x + bowR.x) * 0.5f, (mRight.y + bowR.y) * 0.5f - vy * headR * 0.004f, mRight.x, mRight.y)
    path.quadraticTo(mouthCenter.x, mouthCenter.y + vy * headR * 0.010f, mLeft.x, mLeft.y)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(
                HumanAnatomyPalette.LipUpper.scaleLum(0.86f),
                HumanAnatomyPalette.LipUpper,
                HumanAnatomyPalette.LipUpper.scaleLum(0.88f)
            ),
            start = mLeft,
            end = mRight
        )
    )

    path.reset()
    path.moveTo(mLeft.x + ux * mouthHalf * 0.14f, mLeft.y + uy * mouthHalf * 0.14f)
    path.quadraticTo(
        mouthCenter.x, mouthCenter.y + vy * headR * 0.010f,
        mRight.x - ux * mouthHalf * 0.14f, mRight.y - uy * mouthHalf * 0.14f
    )
    path.quadraticTo(
        mouthCenter.x + vx * headR * 0.050f, mouthCenter.y + vy * headR * 0.050f,
        mLeft.x + ux * mouthHalf * 0.14f, mLeft.y + uy * mouthHalf * 0.14f
    )
    path.close()
    drawPath(
        path = path,
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.LipLower,
                HumanAnatomyPalette.LipLower.scaleLum(0.92f),
                HumanAnatomyPalette.LipUpper.copy(alpha = 0.85f)
            ),
            center = Offset(mouthCenter.x + vx * headR * 0.025f, mouthCenter.y + vy * headR * 0.025f),
            radius = (mouthHalf * 0.90f).coerceAtLeast(1f)
        )
    )

    drawLine(
        color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.56f),
        start = mLeft,
        end = mRight,
        strokeWidth = 0.95.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.34f), Color.Transparent),
            center = headPt(forwardX * 0.42f, 0.65f),
            radius = headR * 0.14f
        ),
        radius = headR * 0.14f,
        center = headPt(forwardX * 0.42f, 0.65f)
    )
}

internal fun DrawScope.drawMaleTexturedHairAndFade(
    path: Path,
    headR: Float,
    forwardX: Float,
    facing: Float,
    turn: Float,
    widthTrim: Float,
    headPt: (Float, Float) -> Offset
) {
    // 1. Short-cropped textured athletic male haircut with clean temple fade & sideburn taper (no headband/cartoon swoop)
    path.reset()
    val napeDrop = -0.10f + turn * 0.36f
    val backReach = (0.86f * widthTrim) + turn * 0.06f
    val hairBack = headPt(-facing * backReach, -0.34f + turn * 0.24f)
    val hairNape = headPt(-facing * (0.80f * widthTrim), napeDrop)
    val hairCrown = headPt(-facing * 0.05f * turn, -1.11f)
    val hairFrontTop = headPt(facing * (0.58f * widthTrim), -0.78f)
    val hairFrontCorner = headPt(facing * (0.76f * widthTrim), -0.50f)
    val templeCorner = headPt(-facing * (0.56f * turn + 0.18f * (1f - turn)), -0.44f)
    val sideburnTip = headPt(-facing * (0.72f * widthTrim), 0.16f * turn - 0.06f)

    path.moveTo(hairNape.x, hairNape.y)
    path.cubicTo(
        hairBack.x, hairBack.y,
        headPt(-facing * 0.92f * widthTrim, -0.94f).x, headPt(-facing * 0.92f * widthTrim, -0.94f).y,
        hairCrown.x, hairCrown.y
    )
    path.cubicTo(
        headPt(facing * 0.36f, -1.08f).x, headPt(facing * 0.36f, -1.08f).y,
        hairFrontTop.x, hairFrontTop.y,
        hairFrontCorner.x, hairFrontCorner.y
    )
    // Natural crisp male forehead hairline (slightly receded temporal corners)
    path.quadraticTo(
        headPt(forwardX * 0.22f, -0.54f).x, headPt(forwardX * 0.22f, -0.54f).y,
        templeCorner.x, templeCorner.y
    )
    path.lineTo(sideburnTip.x, sideburnTip.y)
    path.quadraticTo(
        headPt(-facing * 0.76f * widthTrim, 0.02f).x, headPt(-facing * 0.76f * widthTrim, 0.02f).y,
        hairNape.x, hairNape.y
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
            center = headPt(forwardX * 0.10f, -0.82f),
            radius = headR * 1.12f
        )
    )

    // Short textured crop strands across the crown
    listOf(-0.44f, -0.18f, 0.08f, 0.34f, 0.56f).forEachIndexed { idx, xOff ->
        val sStart = headPt(xOff * widthTrim - facing * 0.08f, -0.96f + (idx % 2) * 0.05f)
        val sMid = headPt(xOff * widthTrim + facing * 0.04f, -0.78f + (idx % 2) * 0.04f)
        val sEnd = headPt(xOff * widthTrim + facing * 0.12f, -0.60f + (idx % 2) * 0.03f)
        path.reset()
        path.moveTo(sStart.x, sStart.y)
        path.quadraticTo(sMid.x, sMid.y, sEnd.x, sEnd.y)
        drawPath(
            path = path,
            color = if (idx % 2 == 0) {
                HumanAnatomyPalette.HairSheen.copy(alpha = 0.46f)
            } else {
                HumanAnatomyPalette.HairShadow.copy(alpha = 0.40f)
            },
            style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Soft sideburn & temple fade blend shadow into skin
    if (turn > 0.18f) {
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.HairBase.copy(alpha = 0.24f), Color.Transparent),
                center = sideburnTip,
                radius = headR * 0.18f
            ),
            radius = headR * 0.18f,
            center = sideburnTip
        )
    }
}
