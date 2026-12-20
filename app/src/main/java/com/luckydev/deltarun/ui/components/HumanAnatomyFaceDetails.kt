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
 * Renders lifelike adult male facial anatomy: sculpted ears with helix/concha/tragus,
 * feathered individual-hair brows over soft orbital sockets, fibrous radial iris with limbal ring
 * and softbox catchlight, smooth continuous nasal bridge & alar wings with recessed nostrils,
 * natural hydrated lips, and feathered short athletic male fade hair with curved sheen.
 */
internal fun DrawScope.drawRealisticEar(
    earCenter: Offset,
    headR: Float,
    scaleW: Float,
    scaleH: Float,
    facing: Float,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    val w = headR * 0.21f * scaleW
    val h = headR * 0.39f * scaleH
    val rimHi = blendColor(HumanAnatomyPalette.SkinHighlight, lightPreset.rimTint, 0.42f)
    // Outer helix sculpted oval
    drawOval(
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.SkinHighlight,
                0.35f to HumanAnatomyPalette.SkinLight,
                0.70f to HumanAnatomyPalette.SkinMid,
                1.00f to HumanAnatomyPalette.SkinShadow
            ),
            start = Offset(earCenter.x - w * 0.45f, earCenter.y - h * 0.35f),
            end = Offset(earCenter.x + w * 0.45f, earCenter.y + h * 0.35f)
        ),
        topLeft = Offset(earCenter.x - w * 0.5f, earCenter.y - h * 0.5f),
        size = Size(w, h)
    )
    // Helix outer rim catchlight + subtle studio backlight rim
    drawOval(
        color = rimHi.copy(alpha = 0.54f),
        topLeft = Offset(earCenter.x - w * 0.44f, earCenter.y - h * 0.44f),
        size = Size(w * 0.88f, h * 0.84f),
        style = Stroke(width = (w * 0.16f).coerceAtLeast(0.65f))
    )
    // Recessed concha shadow cavity
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.58f),
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.30f),
                Color.Transparent
            ),
            center = Offset(earCenter.x + facing * w * 0.04f, earCenter.y + h * 0.02f),
            radius = (h * 0.28f).coerceAtLeast(1f)
        ),
        topLeft = Offset(earCenter.x - w * 0.26f + facing * w * 0.04f, earCenter.y - h * 0.24f),
        size = Size(w * 0.52f, h * 0.48f)
    )
    // Subtle antihelix ridge & tragus catchlight
    drawLine(
        color = HumanAnatomyPalette.SkinLight.copy(alpha = 0.64f),
        start = Offset(earCenter.x - facing * w * 0.14f, earCenter.y - h * 0.20f),
        end = Offset(earCenter.x - facing * w * 0.08f, earCenter.y + h * 0.18f),
        strokeWidth = (w * 0.16f).coerceAtLeast(0.6f),
        cap = StrokeCap.Round
    )
    drawCircle(
        color = HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.40f),
        radius = (w * 0.11f).coerceAtLeast(0.55f),
        center = Offset(earCenter.x + facing * w * 0.22f, earCenter.y + h * 0.06f)
    )
    // Soft earlobe subsurface warm bounce
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinWarm.copy(alpha = 0.34f), Color.Transparent),
            center = Offset(earCenter.x, earCenter.y + h * 0.38f),
            radius = (w * 0.32f).coerceAtLeast(0.8f)
        ),
        radius = (w * 0.32f).coerceAtLeast(0.8f),
        center = Offset(earCenter.x, earCenter.y + h * 0.38f)
    )
}

internal fun DrawScope.drawRealisticEyesAndBrows(
    path: Path,
    headR: Float,
    forwardX: Float,
    cosYaw: Float,
    blinkFactor: Float,
    headPt: (Float, Float) -> Offset,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    val eyeOpenScale = (1f - blinkFactor).coerceIn(0.08f, 1f)
    val leftEyeLocalX = 0.30f * cosYaw + forwardX * 0.40f
    val rightEyeLocalX = -0.30f * cosYaw + forwardX * 0.40f
    val visibleEyes = buildList {
        val nearIsLeft = forwardX < 0f
        if (cosYaw > 0.24f || nearIsLeft) add(Triple(leftEyeLocalX, 0.52f + 0.48f * cosYaw, 1f))
        if (cosYaw > 0.24f || !nearIsLeft) add(Triple(rightEyeLocalX, 0.52f + 0.48f * cosYaw, -1f))
    }

    visibleEyes.forEach { (ex, scaleX, sideSign) ->
        val eyeC = headPt(ex, -0.055f)
        val eyeRx = headR * 0.094f * scaleX
        val eyeRy = headR * 0.036f * eyeOpenScale

        // 1. Soft feathered orbital socket occlusion + brow-ridge catchlight above
        val sockC = headPt(ex, -0.090f)
        drawOval(
            brush = safeRadialBrush(
                colors = listOf(
                    HumanAnatomyPalette.SkinShadow.copy(alpha = 0.34f),
                    HumanAnatomyPalette.SkinWarm.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = sockC,
                radius = (eyeRx * 1.98f).coerceAtLeast(1f)
            ),
            topLeft = Offset(sockC.x - eyeRx * 1.88f, sockC.y - headR * 0.118f),
            size = Size(eyeRx * 3.76f, headR * 0.215f)
        )
        val browBoneC = headPt(ex + 0.015f * scaleX * sideSign, -0.195f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    blendColor(HumanAnatomyPalette.SkinHighlight, lightPreset.keyTint, 0.25f).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = browBoneC,
                radius = (eyeRx * 1.15f).coerceAtLeast(1f)
            ),
            radius = (eyeRx * 1.15f).coerceAtLeast(1f),
            center = browBoneC
        )

        // 2. Feathered 14-stroke masculine eyebrow (natural arch, directional taper, soft inner fade)
        val browInner = headPt(ex - 0.138f * scaleX * sideSign, -0.155f)
        val browArch = headPt(ex + 0.034f * scaleX * sideSign, -0.184f)
        val browTail = headPt(ex + 0.152f * scaleX * sideSign, -0.152f)
        val hairCount = 14
        val strokeBase = (headR * 0.014f).coerceAtLeast(0.6f)
        for (i in 0 until hairCount) {
            val t = i / (hairCount - 1f)
            val oneMinusT = 1f - t
            val bx = oneMinusT * oneMinusT * browInner.x + 2f * oneMinusT * t * browArch.x + t * t * browTail.x
            val by = oneMinusT * oneMinusT * browInner.y + 2f * oneMinusT * t * browArch.y + t * t * browTail.y
            val taper = (1f - (t - 0.34f) * (t - 0.34f) * 1.55f).coerceIn(0.38f, 1.0f)
            val lean = (t - 0.08f) * headR * 0.028f * sideSign
            val height = headR * 0.046f * taper
            val alpha = (0.44f + 0.48f * taper).coerceIn(0.34f, 0.92f)
            drawLine(
                color = if (i % 3 == 0) HumanAnatomyPalette.HairMid.copy(alpha = alpha) else HumanAnatomyPalette.HairBase.copy(alpha = alpha),
                start = Offset(bx - lean * 0.22f, by + height * 0.44f),
                end = Offset(bx + lean, by - height * 0.56f),
                strokeWidth = strokeBase * (0.72f + 0.36f * taper),
                cap = StrokeCap.Round
            )
        }

        if (eyeOpenScale > 0.24f) {
            // 3. Natural warm sclera with soft upper-lid shadow & inner tear-duct caruncle
            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y + eyeRy * 0.06f)
            path.cubicTo(
                eyeC.x - eyeRx * 0.44f, eyeC.y - eyeRy * 1.40f,
                eyeC.x + eyeRx * 0.44f, eyeC.y - eyeRy * 1.36f,
                eyeC.x + eyeRx, eyeC.y + eyeRy * 0.05f
            )
            path.cubicTo(
                eyeC.x + eyeRx * 0.44f, eyeC.y + eyeRy * 1.12f,
                eyeC.x - eyeRx * 0.44f, eyeC.y + eyeRy * 1.14f,
                eyeC.x - eyeRx, eyeC.y + eyeRy * 0.06f
            )
            path.close()
            drawPath(
                path = path,
                brush = safeVerticalBrush(
                    colors = listOf(
                        HumanAnatomyPalette.ScleraShade.scaleLum(0.92f),
                        HumanAnatomyPalette.ScleraWhite,
                        HumanAnatomyPalette.ScleraShade.scaleLum(1.06f)
                    ),
                    startY = eyeC.y - eyeRy * 1.3f,
                    endY = eyeC.y + eyeRy * 1.1f
                )
            )
            // Subtle inner pink tear-duct caruncle
            val innerCornerX = eyeC.x - eyeRx * 0.80f * sideSign
            drawCircle(
                color = HumanAnatomyPalette.LipLower.copy(alpha = 0.62f),
                radius = (eyeRy * 0.42f).coerceAtLeast(0.55f),
                center = Offset(innerCornerX, eyeC.y + eyeRy * 0.08f)
            )

            // Fibrous radial amber-brown iris + spokes + dark limbal ring + deep pupil + dual softbox catchlights
            val irisC = Offset(eyeC.x + forwardX * eyeRx * 0.12f, eyeC.y + eyeRy * 0.02f)
            val irisR = (eyeRx * 0.44f).coerceAtMost(eyeRy * 1.04f)
            drawCircle(
                brush = safeRadialBrush(
                    colors = listOf(
                        HumanAnatomyPalette.EyeIrisBright,
                        HumanAnatomyPalette.EyeIris,
                        HumanAnatomyPalette.PupilBlack
                    ),
                    center = Offset(irisC.x + irisR * 0.10f, irisC.y + irisR * 0.14f),
                    radius = irisR.coerceAtLeast(0.8f)
                ),
                radius = irisR,
                center = irisC
            )
            // Tiny radial iris fiber spokes around pupil for lifelike eye depth
            if (irisR > 1.4f) {
                val spokeLen = irisR * 0.82f
                val spokeStart = irisR * 0.42f
                for (s in 0 until 8) {
                    val ang = (s * 45.0) * kotlin.math.PI / 180.0
                    val cs = kotlin.math.cos(ang).toFloat()
                    val sn = kotlin.math.sin(ang).toFloat()
                    drawLine(
                        color = HumanAnatomyPalette.EyeIrisBright.copy(alpha = if (s % 2 == 0) 0.48f else 0.28f),
                        start = Offset(irisC.x + cs * spokeStart, irisC.y + sn * spokeStart),
                        end = Offset(irisC.x + cs * spokeLen, irisC.y + sn * spokeLen),
                        strokeWidth = (irisR * 0.08f).coerceAtLeast(0.35f),
                        cap = StrokeCap.Round
                    )
                }
            }
            // Limbal outer iris ring
            drawCircle(
                color = HumanAnatomyPalette.PupilBlack.copy(alpha = 0.72f),
                radius = irisR,
                center = irisC,
                style = Stroke(width = (irisR * 0.18f).coerceAtLeast(0.5f))
            )
            drawCircle(
                color = HumanAnatomyPalette.PupilBlack,
                radius = irisR * 0.46f,
                center = irisC
            )
            // Primary upper-left studio softbox catchlight
            drawCircle(
                color = Color.White.copy(alpha = 0.90f),
                radius = (irisR * 0.19f).coerceAtLeast(0.6f),
                center = Offset(irisC.x - irisR * 0.24f, irisC.y - irisR * 0.22f)
            )
            // Secondary subtle rim-light bounce catchlight inside lower-right iris
            drawCircle(
                color = blendColor(HumanAnatomyPalette.EyeIrisBright, lightPreset.rimTint, 0.35f).copy(alpha = 0.72f),
                radius = (irisR * 0.12f).coerceAtLeast(0.45f),
                center = Offset(irisC.x + irisR * 0.24f, irisC.y + irisR * 0.26f)
            )

            // Crisp natural upper eyelid fold crease + lash rim + soft lower-lid highlight
            path.reset()
            path.moveTo(eyeC.x - eyeRx * 0.88f, eyeC.y - eyeRy * 0.56f)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 1.98f, eyeC.x + eyeRx * 0.88f, eyeC.y - eyeRy * 0.56f)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.44f),
                style = Stroke(width = 0.65.dp.toPx(), cap = StrokeCap.Round)
            )
            path.reset()
            path.moveTo(eyeC.x - eyeRx * 0.96f, eyeC.y + eyeRy * 0.08f)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 1.44f, eyeC.x + eyeRx * 0.98f, eyeC.y + eyeRy * 0.05f)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.HairShadow.copy(alpha = 0.84f),
                style = Stroke(width = 1.05.dp.toPx(), cap = StrokeCap.Round)
            )
            path.reset()
            path.moveTo(eyeC.x - eyeRx * 0.78f, eyeC.y + eyeRy * 1.08f)
            path.quadraticTo(eyeC.x, eyeC.y + eyeRy * 1.38f, eyeC.x + eyeRx * 0.78f, eyeC.y + eyeRy * 1.04f)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.34f),
                style = Stroke(width = 0.65.dp.toPx(), cap = StrokeCap.Round)
            )
        } else {
            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y)
            path.quadraticTo(eyeC.x, eyeC.y + eyeRy * 0.45f, eyeC.x + eyeRx, eyeC.y)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.HairBase.copy(alpha = 0.76f),
                style = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round)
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
    // 1. Smoothly Modeled Adult Male Nose (zero hard triangular polygon facets!)
    val bridgeTop = headPt(forwardX * 0.44f, -0.10f)
    val noseTip = headPt(forwardX * 0.82f + facing * 0.052f * cosYaw, 0.21f)
    val noseBase = headPt(forwardX * 0.50f, 0.295f)
    val shadowDir = if (turn > 0.25f) -facing else 1f
    val alarSpan = 0.140f * (1f - turn * 0.30f)

    // Soft diffused shadow slope on side of nose away from key light
    val noseShadowC = headPt(forwardX * 0.58f + shadowDir * alarSpan * 0.52f, 0.12f)
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.38f),
                HumanAnatomyPalette.SkinWarm.copy(alpha = 0.18f),
                Color.Transparent
            ),
            center = noseShadowC,
            radius = headR * 0.22f
        ),
        topLeft = Offset(noseShadowC.x - headR * 0.14f, noseShadowC.y - headR * 0.24f),
        size = Size(headR * 0.28f, headR * 0.48f)
    )

    // Soft continuous nasal bridge highlight ridge fading naturally toward tip
    drawLine(
        brush = safeLinearBrush(
            colors = listOf(
                Color.Transparent,
                HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.52f),
                HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.62f)
            ),
            start = bridgeTop,
            end = noseTip
        ),
        start = bridgeTop,
        end = noseTip,
        strokeWidth = (headR * 0.088f).coerceAtLeast(1.0f),
        cap = StrokeCap.Round
    )

    // Rounded nasal tip softbox catchlight
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.54f),
                HumanAnatomyPalette.SkinLight.copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = Offset(noseTip.x - ux * shadowDir * headR * 0.02f, noseTip.y - vy * headR * 0.015f),
            radius = headR * 0.105f
        ),
        radius = headR * 0.105f,
        center = Offset(noseTip.x - ux * shadowDir * headR * 0.02f, noseTip.y - vy * headR * 0.015f)
    )

    // Soft sub-nasal drop shadow cast onto philtrum / upper lip
    val subNasalC = headPt(forwardX * 0.54f, 0.305f)
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.42f),
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.20f),
                Color.Transparent
            ),
            center = subNasalC,
            radius = headR * 0.175f
        ),
        topLeft = Offset(subNasalC.x - headR * alarSpan * 1.15f, subNasalC.y - headR * 0.05f),
        size = Size(headR * alarSpan * 2.30f, headR * 0.11f)
    )

    // Sculpted alar wings & dark recessed elliptical nostrils
    listOf(-1f, 1f).forEach { side ->
        if (turn > 0.55f && side * facing < 0f) return@forEach
        val nostrilC = headPt(forwardX * 0.58f + side * alarSpan * 0.54f, 0.268f)
        drawOval(
            color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.66f),
            topLeft = Offset(nostrilC.x - headR * 0.040f, nostrilC.y - headR * 0.018f),
            size = Size(headR * 0.080f, headR * 0.036f)
        )
        // Soft alar outer contour rim + nasolabial fold shadow fading down from wing
        val wingC = headPt(forwardX * 0.56f + side * alarSpan * 0.92f, 0.246f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    (if (side * shadowDir < 0f) HumanAnatomyPalette.SkinHighlight else HumanAnatomyPalette.SkinWarm).copy(alpha = 0.30f),
                    Color.Transparent
                ),
                center = wingC,
                radius = headR * 0.068f
            ),
            radius = headR * 0.068f,
            center = wingC
        )
        val foldEnd = headPt(forwardX * 0.48f + side * alarSpan * 1.34f, 0.44f)
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(
                    HumanAnatomyPalette.SkinShadow.copy(alpha = 0.24f),
                    Color.Transparent
                ),
                start = wingC,
                end = foldEnd
            ),
            start = Offset(wingC.x, wingC.y + headR * 0.02f),
            end = foldEnd,
            strokeWidth = (headR * 0.026f).coerceAtLeast(0.6f),
            cap = StrokeCap.Round
        )
    }
    // Crisp nasal columella micro-highlight & subtle philtrum groove between nose base and Cupid's bow
    val mouthCenter = headPt(forwardX * 0.45f, 0.52f)
    drawCircle(
        color = HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.34f),
        radius = (headR * 0.024f).coerceAtLeast(0.6f),
        center = Offset(noseBase.x, noseBase.y - headR * 0.012f)
    )
    drawLine(
        color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.26f),
        start = Offset(noseBase.x, noseBase.y + headR * 0.012f),
        end = Offset(mouthCenter.x, mouthCenter.y - vy * headR * 0.035f),
        strokeWidth = (headR * 0.032f).coerceAtLeast(0.65f),
        cap = StrokeCap.Round
    )

    // 2. Lifelike Adult Male Mouth (Cupid's bow, hydrated lower lip sheen, soft corners, mental crease)
    val mouthHalf = headR * (0.192f - turn * 0.056f)
    val mLeft = Offset(mouthCenter.x - ux * mouthHalf, mouthCenter.y - uy * mouthHalf)
    val mRight = Offset(mouthCenter.x + ux * mouthHalf, mouthCenter.y + uy * mouthHalf)

    val bowL = Offset(mouthCenter.x - ux * mouthHalf * 0.25f - vx * headR * 0.030f, mouthCenter.y - uy * mouthHalf * 0.25f - vy * headR * 0.030f)
    val bowDip = Offset(mouthCenter.x - vx * headR * 0.015f, mouthCenter.y - vy * headR * 0.015f)
    val bowR = Offset(mouthCenter.x + ux * mouthHalf * 0.25f - vx * headR * 0.030f, mouthCenter.y + uy * mouthHalf * 0.25f - vy * headR * 0.030f)
    path.reset()
    path.moveTo(mLeft.x, mLeft.y)
    path.quadraticTo(bowL.x, bowL.y, bowDip.x, bowDip.y)
    path.quadraticTo(bowR.x, bowR.y, mRight.x, mRight.y)
    path.quadraticTo(mouthCenter.x, mouthCenter.y + vy * headR * 0.012f, mLeft.x, mLeft.y)
    path.close()
    drawPath(
        path = path,
        brush = safeVerticalBrush(
            colors = listOf(
                HumanAnatomyPalette.LipUpper.scaleLum(1.06f),
                HumanAnatomyPalette.LipUpper.scaleLum(0.84f)
            ),
            startY = bowL.y,
            endY = mouthCenter.y + vy * headR * 0.014f
        )
    )

    path.reset()
    path.moveTo(mLeft.x + ux * mouthHalf * 0.12f, mLeft.y + uy * mouthHalf * 0.12f)
    path.lineTo(mRight.x - ux * mouthHalf * 0.12f, mRight.y - uy * mouthHalf * 0.12f)
    path.quadraticTo(
        mouthCenter.x + vx * headR * 0.056f, mouthCenter.y + vy * headR * 0.056f,
        mLeft.x + ux * mouthHalf * 0.12f, mLeft.y + uy * mouthHalf * 0.12f
    )
    path.close()
    drawPath(
        path = path,
        brush = safeVerticalBrush(
            colors = listOf(
                HumanAnatomyPalette.LipLower,
                HumanAnatomyPalette.LipLower.scaleLum(0.82f)
            ),
            startY = mouthCenter.y,
            endY = mouthCenter.y + vy * headR * 0.056f
        )
    )
    // Soft hydrated lower lip specular highlight + tiny vertical lip sheen ticks
    drawOval(
        color = Color.White.copy(alpha = 0.28f),
        topLeft = Offset(mouthCenter.x - ux * mouthHalf * 0.34f - headR * 0.01f, mouthCenter.y + vy * headR * 0.010f),
        size = Size(mouthHalf * 0.62f, (headR * 0.022f).coerceAtLeast(0.7f))
    )
    listOf(-0.18f, 0.02f, 0.20f).forEach { frac ->
        val lx = mouthCenter.x + ux * mouthHalf * frac
        val ly = mouthCenter.y + uy * mouthHalf * frac
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(lx, ly + vy * headR * 0.008f),
            end = Offset(lx + vx * headR * 0.004f, ly + vy * headR * 0.032f),
            strokeWidth = (headR * 0.010f).coerceAtLeast(0.45f),
            cap = StrokeCap.Round
        )
    }
    // Parted center shadow line + soft corner AO dimples
    drawLine(
        color = HumanAnatomyPalette.SkinCrease.copy(alpha = 0.56f),
        start = mLeft,
        end = mRight,
        strokeWidth = 0.85.dp.toPx(),
        cap = StrokeCap.Round
    )
    listOf(mLeft, mRight).forEach { corner ->
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.28f), Color.Transparent),
                center = corner,
                radius = headR * 0.048f
            ),
            radius = headR * 0.048f,
            center = corner
        )
    }
    // Gentle mental crease shadow beneath lower lip separating lip from chin
    drawLine(
        brush = safeLinearBrush(
            colors = listOf(Color.Transparent, HumanAnatomyPalette.SkinShadow.copy(alpha = 0.36f), Color.Transparent),
            start = Offset(mouthCenter.x - ux * mouthHalf * 0.65f, mouthCenter.y + vy * headR * 0.11f),
            end = Offset(mouthCenter.x + ux * mouthHalf * 0.65f, mouthCenter.y + vy * headR * 0.11f)
        ),
        start = Offset(mouthCenter.x - ux * mouthHalf * 0.62f, mouthCenter.y + vy * headR * 0.11f),
        end = Offset(mouthCenter.x + ux * mouthHalf * 0.62f, mouthCenter.y + vy * headR * 0.11f),
        strokeWidth = (headR * 0.040f).coerceAtLeast(0.8f),
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawMaleTexturedHairAndFade(
    path: Path,
    headR: Float,
    forwardX: Float,
    facing: Float,
    turn: Float,
    widthTrim: Float,
    headPt: (Float, Float) -> Offset,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    val napeDrop = -0.10f + turn * 0.36f
    val backReach = (0.86f * widthTrim) + turn * 0.06f
    val hairBack = headPt(-facing * backReach, -0.34f + turn * 0.24f)
    val hairNape = headPt(-facing * (0.80f * widthTrim), napeDrop)
    val hairCrown = headPt(-facing * 0.05f * turn, -1.11f)
    val hairFrontTop = headPt(facing * (0.58f * widthTrim), -0.78f)
    val hairFrontCorner = headPt(facing * (0.76f * widthTrim), -0.50f)
    val templeCorner = headPt(-facing * (0.56f * turn + 0.18f * (1f - turn)), -0.44f)
    val sideburnTip = headPt(-facing * (0.72f * widthTrim), 0.16f * turn - 0.06f)

    // Tier 1: Soft skin-to-hair temple/sideburn fade shadow
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.HairBase.copy(alpha = 0.36f),
                HumanAnatomyPalette.HairMid.copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = Offset(templeCorner.x, templeCorner.y + headR * 0.14f),
            radius = headR * 0.36f
        ),
        radius = headR * 0.36f,
        center = Offset(templeCorner.x, templeCorner.y + headR * 0.14f)
    )

    // Tier 2: Sculpted mid-taper athletic fade hair mass
    path.reset()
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

    val sheenTint = blendColor(HumanAnatomyPalette.HairSheen, lightPreset.keyTint, 0.24f)
    val rimHair = blendColor(HumanAnatomyPalette.HairSheen, lightPreset.rimTint, 0.45f)
    // Multi-tone directional volume gradient across hair mass
    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to sheenTint,
                0.26f to HumanAnatomyPalette.HairMid,
                0.62f to HumanAnatomyPalette.HairBase,
                1.00f to HumanAnatomyPalette.HairShadow
            ),
            start = headPt(-0.65f * widthTrim, -1.02f),
            end = headPt(0.70f * widthTrim, -0.35f)
        )
    )

    // Tier 3: Curved anisotropic glossy crown hair band + textured directional strands
    val anisoStart = headPt(-0.56f * widthTrim, -0.68f)
    val anisoCtrl = headPt(-0.08f * widthTrim, -1.02f)
    val anisoEnd = headPt(0.46f * widthTrim, -0.82f)
    path.reset()
    path.moveTo(anisoStart.x, anisoStart.y)
    path.quadraticTo(anisoCtrl.x, anisoCtrl.y, anisoEnd.x, anisoEnd.y)
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(Color.Transparent, sheenTint.copy(alpha = 0.62f), Color.Transparent),
            start = anisoStart,
            end = anisoEnd
        ),
        style = Stroke(width = (headR * 0.11f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
    )

    val sheenBaseW = (headR * 0.044f).coerceAtLeast(0.85f)
    listOf(-0.38f, -0.20f, -0.02f, 0.16f).forEachIndexed { idx, xOff ->
        val sStart = headPt((xOff - 0.18f) * widthTrim, -0.64f - idx * 0.05f)
        val sCtrl = headPt(xOff * widthTrim, -0.96f)
        val sEnd = headPt((xOff + 0.28f) * widthTrim, -0.78f + idx * 0.03f)
        path.reset()
        path.moveTo(sStart.x, sStart.y)
        path.quadraticTo(sCtrl.x, sCtrl.y, sEnd.x, sEnd.y)
        drawPath(
            path = path,
            brush = safeLinearBrush(
                colors = listOf(
                    Color.Transparent,
                    sheenTint.copy(alpha = 0.56f - idx * 0.08f),
                    Color.Transparent
                ),
                start = sStart,
                end = sEnd
            ),
            style = Stroke(width = sheenBaseW * (1f - idx * 0.12f), cap = StrokeCap.Round)
        )
    }

    // Crisp rim backlight tracing the back edge of the hair silhouette
    path.reset()
    path.moveTo(hairBack.x, hairBack.y)
    path.quadraticTo(
        headPt(-facing * 0.86f * widthTrim, -0.90f).x,
        headPt(-facing * 0.86f * widthTrim, -0.90f).y,
        hairCrown.x, hairCrown.y
    )
    drawPath(
        path = path,
        brush = safeLinearBrush(
            colors = listOf(Color.Transparent, rimHair.copy(alpha = 0.65f), Color.Transparent),
            start = hairBack,
            end = hairCrown
        ),
        style = Stroke(width = (headR * 0.042f).coerceAtLeast(0.8f), cap = StrokeCap.Round)
    )

    // Soft ambient shadow right beneath front hairline onto forehead
    path.reset()
    path.moveTo(hairFrontCorner.x, hairFrontCorner.y + headR * 0.02f)
    path.quadraticTo(
        headPt(forwardX * 0.22f, -0.52f).x, headPt(forwardX * 0.22f, -0.52f).y,
        templeCorner.x, templeCorner.y + headR * 0.02f
    )
    drawPath(
        path = path,
        color = HumanAnatomyPalette.SkinShadow.copy(alpha = 0.24f),
        style = Stroke(width = (headR * 0.046f).coerceAtLeast(0.9f), cap = StrokeCap.Round)
    )
}
