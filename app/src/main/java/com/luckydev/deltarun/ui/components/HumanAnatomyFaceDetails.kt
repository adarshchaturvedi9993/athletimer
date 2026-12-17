package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Renders photorealistic recessed eyes (orbital shadow, shaded sclera, multi-layer iris with upper-lid shadow,
 * feathered brows), 3D sculpted nose (bridge plane, alar wings, nostrils, septum shadow),
 * natural Cupid's-bow lips, sculpted ears, and layered 3D hair + fabric headband.
 */
internal fun DrawScope.drawRealisticEar(
    earCenter: Offset,
    headR: Float,
    scaleW: Float,
    scaleH: Float,
    facing: Float
) {
    val w = headR * 0.19f * scaleW
    val h = headR * 0.36f * scaleH
    // Outer auricle with subtle warm subsurface blush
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
    // Concha shadow hollow
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.52f),
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.25f),
                Color.Transparent
            ),
            center = Offset(earCenter.x + facing * w * 0.06f, earCenter.y + h * 0.02f),
            radius = (h * 0.32f).coerceAtLeast(1f)
        ),
        topLeft = Offset(earCenter.x - w * 0.26f, earCenter.y - h * 0.25f),
        size = Size(w * 0.52f, h * 0.50f)
    )
    // Helix rim specular edge
    drawOval(
        color = HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.30f),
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
    val leftEyeLocalX = 0.29f * cosYaw + forwardX * 0.40f
    val rightEyeLocalX = -0.29f * cosYaw + forwardX * 0.40f
    val visibleEyes = buildList {
        val nearIsLeft = forwardX < 0f
        if (cosYaw > 0.24f || nearIsLeft) add(leftEyeLocalX to (0.52f + 0.48f * cosYaw))
        if (cosYaw > 0.24f || !nearIsLeft) add(rightEyeLocalX to (0.52f + 0.48f * cosYaw))
    }

    visibleEyes.forEach { (ex, scaleX) ->
        val eyeC = headPt(ex, -0.055f)
        val eyeRx = headR * 0.098f * scaleX
        val eyeRy = headR * 0.044f * eyeOpenScale

        // 1. Deep orbital socket shadow & upper brow-bone occlusion
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    HumanAnatomyPalette.SkinShadow.copy(alpha = 0.30f),
                    HumanAnatomyPalette.SkinMid.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = headPt(ex, -0.095f),
                radius = headR * 0.17f
            ),
            radius = headR * 0.17f,
            center = headPt(ex, -0.095f)
        )

        // 2. Sculpted feathered brow (thick medial head tapering cleanly to lateral tail)
        val browInner = headPt(ex - 0.125f * scaleX, -0.178f)
        val browArch = headPt(ex + 0.025f * scaleX, -0.222f)
        val browTail = headPt(ex + 0.135f * scaleX, -0.180f)
        val browThick = headR * 0.036f
        path.reset()
        path.moveTo(browInner.x, browInner.y - browThick * 0.55f)
        path.quadraticTo(browArch.x, browArch.y - browThick * 0.45f, browTail.x, browTail.y)
        path.quadraticTo(browArch.x, browArch.y + browThick * 0.32f, browInner.x, browInner.y + browThick * 0.48f)
        path.close()
        drawPath(
            path = path,
            brush = safeLinearBrush(
                colors = listOf(
                    HumanAnatomyPalette.HairBase.copy(alpha = 0.78f),
                    HumanAnatomyPalette.HairBase.copy(alpha = 0.90f),
                    HumanAnatomyPalette.HairMid.copy(alpha = 0.65f)
                ),
                start = browInner,
                end = browTail
            )
        )

        if (eyeOpenScale > 0.24f) {
            // 3. Almond eye aperture with shaded realistic sclera (no flat bright white football)
            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y + eyeRy * 0.08f)
            path.cubicTo(
                eyeC.x - eyeRx * 0.42f, eyeC.y - eyeRy * 1.48f,
                eyeC.x + eyeRx * 0.42f, eyeC.y - eyeRy * 1.42f,
                eyeC.x + eyeRx, eyeC.y + eyeRy * 0.04f
            )
            path.cubicTo(
                eyeC.x + eyeRx * 0.42f, eyeC.y + eyeRy * 1.24f,
                eyeC.x - eyeRx * 0.42f, eyeC.y + eyeRy * 1.26f,
                eyeC.x - eyeRx, eyeC.y + eyeRy * 0.08f
            )
            path.close()
            drawPath(
                path = path,
                brush = safeRadialBrush(
                    colors = listOf(
                        HumanAnatomyPalette.ScleraWhite,
                        HumanAnatomyPalette.ScleraWhite.copy(alpha = 0.95f),
                        HumanAnatomyPalette.ScleraShade
                    ),
                    center = Offset(eyeC.x + forwardX * eyeRx * 0.12f, eyeC.y + eyeRy * 0.12f),
                    radius = (eyeRx * 1.08f).coerceAtLeast(1f)
                )
            )

            // 4. Layered realistic iris + limbal ring + upper-lid cast shadow + wet specular catchlight
            val irisC = Offset(eyeC.x + forwardX * eyeRx * 0.12f, eyeC.y + eyeRy * 0.04f)
            val irisR = (eyeRx * 0.46f).coerceAtMost(eyeRy * 1.02f)
            // Dark limbal outer ring
            drawCircle(
                color = HumanAnatomyPalette.PupilBlack.copy(alpha = 0.88f),
                radius = irisR,
                center = irisC
            )
            // Warm sunlit iris core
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
            // Deep pupil
            drawCircle(
                color = HumanAnatomyPalette.PupilBlack,
                radius = irisR * 0.46f,
                center = irisC
            )

            // Upper-eyelid cast shadow gently veiling top 25% of sclera & iris (key portrait realism cue!)
            path.reset()
            path.moveTo(eyeC.x - eyeRx * 0.96f, eyeC.y - eyeRy * 0.12f)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 1.48f, eyeC.x + eyeRx * 0.96f, eyeC.y - eyeRy * 0.12f)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 0.42f, eyeC.x - eyeRx * 0.96f, eyeC.y - eyeRy * 0.12f)
            path.close()
            drawPath(path = path, color = Color(0x521C0D0A))

            // Wet corneal catchlight dot
            drawCircle(
                color = Color.White.copy(alpha = 0.88f),
                radius = (irisR * 0.18f).coerceAtLeast(0.8f),
                center = Offset(irisC.x - irisR * 0.25f, irisC.y - irisR * 0.18f)
            )

            // Soft upper eyelash rim + supratarsal eyelid crease + subtle lower-lid shadow
            path.reset()
            path.moveTo(eyeC.x - eyeRx * 1.02f, eyeC.y + eyeRy * 0.06f)
            path.cubicTo(
                eyeC.x - eyeRx * 0.42f, eyeC.y - eyeRy * 1.50f,
                eyeC.x + eyeRx * 0.42f, eyeC.y - eyeRy * 1.44f,
                eyeC.x + eyeRx * 1.02f, eyeC.y + eyeRy * 0.04f
            )
            drawPath(
                path = path,
                color = HumanAnatomyPalette.HairShadow.copy(alpha = 0.82f),
                style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
            )
            path.reset()
            path.moveTo(eyeC.x - eyeRx * 0.84f, eyeC.y - eyeRy * 0.72f)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 2.05f, eyeC.x + eyeRx * 0.84f, eyeC.y - eyeRy * 0.70f)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.42f),
                style = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round)
            )
        } else {
            // Natural closed eyelid lash curve while blinking
            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y)
            path.quadraticTo(eyeC.x, eyeC.y + eyeRy * 0.45f, eyeC.x + eyeRx, eyeC.y)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.HairBase.copy(alpha = 0.75f),
                style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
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
    // 1. Sculpted 3D Nose (lateral shadow plane + warm nasal dorsum highlight + alar nostril wings + septum shadow)
    val bridgeTop = headPt(forwardX * 0.42f, -0.09f)
    val bridgeMid = headPt(forwardX * 0.60f, 0.05f)
    val noseTip = headPt(forwardX * 0.78f + facing * 0.05f * cosYaw, 0.21f)
    val noseBase = headPt(forwardX * 0.48f, 0.285f)
    val sideDir = if (turn > 0.25f) -facing else -1f

    // Lateral nasal shadow plane (creates 3D nose projection without stick lines!)
    val lateralEdge = headPt(forwardX * 0.44f + sideDir * (0.11f * (1f - turn * 0.45f)), 0.14f)
    val alarOuter = headPt(forwardX * 0.56f + sideDir * (0.14f * (1f - turn * 0.35f)), 0.24f)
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
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.36f),
                HumanAnatomyPalette.SkinMid.copy(alpha = 0.18f),
                Color.Transparent
            ),
            start = lateralEdge,
            end = bridgeMid
        )
    )

    // Soft nasal bridge & tip light highlight
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.46f), Color.Transparent),
            center = Offset((bridgeMid.x + noseTip.x) * 0.5f, (bridgeMid.y + noseTip.y) * 0.5f),
            radius = headR * 0.11f
        ),
        radius = headR * 0.11f,
        center = Offset((bridgeMid.x + noseTip.x) * 0.5f, (bridgeMid.y + noseTip.y) * 0.5f)
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.52f), Color.Transparent),
            center = noseTip,
            radius = headR * 0.068f
        ),
        radius = headR * 0.068f,
        center = noseTip
    )

    // Sub-nasal shadow + subtle alar nostril creases
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.34f), Color.Transparent),
            center = Offset(noseBase.x + forwardX * headR * 0.03f, noseBase.y + headR * 0.01f),
            radius = headR * 0.105f
        ),
        radius = headR * 0.105f,
        center = Offset(noseBase.x + forwardX * headR * 0.03f, noseBase.y + headR * 0.01f)
    )
    val nostrilSpan = headR * (0.064f - turn * 0.022f)
    if (cosYaw > 0.28f) {
        drawCircle(
            color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.36f),
            radius = headR * 0.019f,
            center = Offset(noseBase.x - ux * nostrilSpan, noseBase.y - uy * nostrilSpan)
        )
        drawCircle(
            color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.36f),
            radius = headR * 0.019f,
            center = Offset(noseBase.x + ux * nostrilSpan, noseBase.y + uy * nostrilSpan)
        )
    } else {
        drawCircle(
            color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.40f),
            radius = headR * 0.022f,
            center = Offset(noseBase.x - facing * headR * 0.022f, noseBase.y - headR * 0.01f)
        )
    }

    // 2. Sculpted Philtrum Dimple + Cupid's-Bow Upper & Hydrated Lower Lips
    val philtrum = headPt(forwardX * 0.45f, 0.38f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.22f), Color.Transparent),
            center = philtrum,
            radius = headR * 0.065f
        ),
        radius = headR * 0.065f,
        center = philtrum
    )

    val mouthCenter = headPt(forwardX * 0.44f, 0.50f)
    val mouthHalf = headR * (0.175f - turn * 0.055f)
    val mLeft = Offset(mouthCenter.x - ux * mouthHalf, mouthCenter.y - uy * mouthHalf)
    val mRight = Offset(mouthCenter.x + ux * mouthHalf, mouthCenter.y + uy * mouthHalf)

    // Upper lip with genuine M-shaped Cupid's bow
    val bowL = Offset(mouthCenter.x - ux * mouthHalf * 0.28f - vx * headR * 0.044f, mouthCenter.y - uy * mouthHalf * 0.28f - vy * headR * 0.044f)
    val bowDip = Offset(mouthCenter.x - vx * headR * 0.028f, mouthCenter.y - vy * headR * 0.028f)
    val bowR = Offset(mouthCenter.x + ux * mouthHalf * 0.28f - vx * headR * 0.044f, mouthCenter.y + uy * mouthHalf * 0.28f - vy * headR * 0.044f)
    path.reset()
    path.moveTo(mLeft.x, mLeft.y)
    path.quadraticTo((mLeft.x + bowL.x) * 0.5f, (mLeft.y + bowL.y) * 0.5f - vy * headR * 0.008f, bowL.x, bowL.y)
    path.lineTo(bowDip.x, bowDip.y)
    path.lineTo(bowR.x, bowR.y)
    path.quadraticTo((mRight.x + bowR.x) * 0.5f, (mRight.y + bowR.y) * 0.5f - vy * headR * 0.008f, mRight.x, mRight.y)
    path.quadraticTo(mouthCenter.x, mouthCenter.y + vy * headR * 0.012f, mLeft.x, mLeft.y)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(
                HumanAnatomyPalette.LipUpper.scaleLum(0.84f),
                HumanAnatomyPalette.LipUpper,
                HumanAnatomyPalette.LipUpper.scaleLum(0.86f)
            ),
            start = mLeft,
            end = mRight
        )
    )

    // Fuller lower lip catching overhead studio light + soft lip sheen
    path.reset()
    path.moveTo(mLeft.x + ux * mouthHalf * 0.14f, mLeft.y + uy * mouthHalf * 0.14f)
    path.quadraticTo(
        mouthCenter.x, mouthCenter.y + vy * headR * 0.012f,
        mRight.x - ux * mouthHalf * 0.14f, mRight.y - uy * mouthHalf * 0.14f
    )
    path.quadraticTo(
        mouthCenter.x + vx * headR * 0.068f, mouthCenter.y + vy * headR * 0.068f,
        mLeft.x + ux * mouthHalf * 0.14f, mLeft.y + uy * mouthHalf * 0.14f
    )
    path.close()
    drawPath(
        path = path,
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.LipLower.scaleLum(1.12f),
                HumanAnatomyPalette.LipLower,
                HumanAnatomyPalette.LipUpper.copy(alpha = 0.85f)
            ),
            center = Offset(mouthCenter.x + vx * headR * 0.032f, mouthCenter.y + vy * headR * 0.032f),
            radius = (mouthHalf * 0.92f).coerceAtLeast(1f)
        )
    )

    // Mouth parting shadow crease + corner dimples
    drawLine(
        color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.56f),
        start = mLeft,
        end = mRight,
        strokeWidth = 0.95.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Labiomental shadow tucked under lower lip above chin
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.34f), Color.Transparent),
            center = headPt(forwardX * 0.40f, 0.65f),
            radius = headR * 0.14f
        ),
        radius = headR * 0.14f,
        center = headPt(forwardX * 0.40f, 0.65f)
    )
}

internal fun DrawScope.drawRealisticHairAndHeadband(
    path: Path,
    headR: Float,
    forwardX: Float,
    facing: Float,
    turn: Float,
    widthTrim: Float,
    headbandColor: Color,
    headPt: (Float, Float) -> Offset
) {
    // 1. Layered 3D Swept Hair Volume + Temple Sideburn Taper
    path.reset()
    val napeDrop = -0.02f + turn * 0.56f
    val backReach = (0.87f * widthTrim) + turn * 0.10f
    val hairBack = headPt(-facing * backReach, -0.22f + turn * 0.44f)
    val hairNape = headPt(-facing * (0.82f * widthTrim), napeDrop)
    val hairCrown = headPt(-facing * 0.08f * turn, -1.12f)
    val hairFront = headPt(facing * (0.78f * widthTrim), -0.48f)
    val hairTemple = headPt(-facing * (0.34f * turn), -0.34f)
    val sideburnTip = headPt(-facing * (0.68f * widthTrim), 0.10f * turn - 0.12f)

    path.moveTo(hairNape.x, hairNape.y)
    path.cubicTo(
        hairBack.x, hairBack.y,
        headPt(-facing * 0.96f * widthTrim, -0.94f).x, headPt(-facing * 0.96f * widthTrim, -0.94f).y,
        hairCrown.x, hairCrown.y
    )
    path.cubicTo(
        headPt(facing * 0.48f, -1.10f).x, headPt(facing * 0.48f, -1.10f).y,
        hairFront.x, hairFront.y,
        headPt(facing * 0.78f * widthTrim, -0.34f).x, headPt(facing * 0.78f * widthTrim, -0.34f).y
    )
    path.quadraticTo(hairTemple.x, hairTemple.y, sideburnTip.x, sideburnTip.y)
    path.quadraticTo(
        headPt(-facing * 0.74f * widthTrim, 0.02f).x, headPt(-facing * 0.74f * widthTrim, 0.02f).y,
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
            center = headPt(forwardX * 0.12f, -0.76f),
            radius = headR * 1.18f
        )
    )

    // Directional layered hair-lock waves for organic strand texture (no flat plastic helmet)
    listOf(-0.42f, -0.10f, 0.24f, 0.50f).forEachIndexed { idx, xOff ->
        val lockStart = headPt(xOff * widthTrim - facing * 0.12f, -0.96f + idx * 0.05f)
        val lockMid = headPt(xOff * widthTrim + facing * 0.08f, -0.72f + idx * 0.04f)
        val lockEnd = headPt(xOff * widthTrim + facing * 0.20f, -0.44f + idx * 0.03f)
        path.reset()
        path.moveTo(lockStart.x, lockStart.y)
        path.quadraticTo(lockMid.x, lockMid.y, lockEnd.x, lockEnd.y)
        drawPath(
            path = path,
            color = if (idx % 2 == 0) {
                HumanAnatomyPalette.HairSheen.copy(alpha = 0.52f)
            } else {
                HumanAnatomyPalette.HairShadow.copy(alpha = 0.44f)
            },
            style = Stroke(width = (1.6f - idx * 0.18f).dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // 2. Real 3D Contoured Fabric Knit Sweatband (filled quad wrapping around brow & temples)
    val bandLTop = headPt(-0.85f * widthTrim, -0.42f)
    val bandLBot = headPt(-0.85f * widthTrim, -0.30f)
    val bandMidTop = headPt(forwardX * 0.26f, -0.49f)
    val bandMidBot = headPt(forwardX * 0.26f, -0.37f)
    val bandRTop = headPt(0.85f * widthTrim, -0.42f)
    val bandRBot = headPt(0.85f * widthTrim, -0.30f)

    // Cast shadow onto forehead directly below sweatband
    path.reset()
    path.moveTo(bandLBot.x, bandLBot.y)
    path.quadraticTo(bandMidBot.x, bandMidBot.y + headR * 0.04f, bandRBot.x, bandRBot.y)
    drawPath(
        path = path,
        color = HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.28f),
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
    )

    path.reset()
    path.moveTo(bandLTop.x, bandLTop.y)
    path.quadraticTo(bandMidTop.x, bandMidTop.y, bandRTop.x, bandRTop.y)
    path.lineTo(bandRBot.x, bandRBot.y)
    path.quadraticTo(bandMidBot.x, bandMidBot.y, bandLBot.x, bandLBot.y)
    path.close()
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(
                headbandColor.scaleLum(0.58f),
                headbandColor.scaleLum(0.96f),
                headbandColor.scaleLum(1.16f),
                headbandColor.scaleLum(0.82f),
                headbandColor.scaleLum(0.52f)
            ),
            start = bandLTop,
            end = bandRTop
        )
    )
    // Soft knit center highlight
    path.reset()
    path.moveTo(headPt(-0.46f * widthTrim, -0.42f).x, headPt(-0.46f * widthTrim, -0.42f).y)
    path.quadraticTo(bandMidTop.x, (bandMidTop.y + bandMidBot.y) * 0.5f, headPt(0.46f * widthTrim, -0.42f).x, headPt(0.46f * widthTrim, -0.42f).y)
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.26f),
        style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round)
    )
}
