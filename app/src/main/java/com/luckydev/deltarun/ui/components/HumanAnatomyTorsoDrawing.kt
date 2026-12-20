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
    trimColor: Color,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    if (unit <= 0.5f) return
    val u = unit * pose.torsoScale
    val keySkinHi = blendColor(HumanAnatomyPalette.SkinHighlight, lightPreset.keyTint, 0.20f)
    val rimSkinEdge = blendColor(HumanAnatomyPalette.SkinHighlight, lightPreset.rimTint, 0.45f)
    val rimFabricEdge = blendColor(HumanAnatomyPalette.SingletHighlight, lightPreset.rimTint, 0.42f)
    val turn = pose.profileTurn
    val facing = pose.facingSign
    val dx = pose.neckBase.x - pose.pelvisCenter.x
    val dy = pose.neckBase.y - pose.pelvisCenter.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ax = dx / len
    val ay = dy / len
    val nx = -ay
    val ny = ax

    // Align torso studio lighting with global upper-left 3D key light
    val lightDot = nx * HumanAnatomyGeometry.STUDIO_LIGHT_X + ny * HumanAnatomyGeometry.STUDIO_LIGHT_Y
    val lightSide = if (lightDot >= 0f) 1f else -1f
    val litNx = nx * lightSide
    val litNy = ny * lightSide

    // Crisp adult male V-taper athletic torso widths across 360° camera rotation
    val widthScale = (1f - turn * 0.34f).coerceIn(0.62f, 1f)
    val chestW = u * 0.240f * widthScale
    val waistW = u * 0.145f * widthScale
    val pelvisW = u * 0.164f * widthScale

    val frontShift = facing * u * 0.036f * turn
    val chest = Offset(pose.chestCenter.x + frontShift, pose.chestCenter.y)
    val mid = Offset(pose.spineMid.x + frontShift * 0.40f, pose.spineMid.y)

    // Smoothly orient shoulder sockets along torso perpendicular + projected camera shoulders
    val leftDot = (pose.leftShoulder.x - pose.neckBase.x) * nx + (pose.leftShoulder.y - pose.neckBase.y) * ny
    val rawMinusN = if (leftDot <= 0f) pose.leftShoulder else pose.rightShoulder
    val rawPlusN = if (leftDot <= 0f) pose.rightShoulder else pose.leftShoulder
    val blendSide = turn * 0.42f
    val minReach = u * 0.138f
    val shoulderMinusN = Offset(
        rawMinusN.x * (1f - blendSide) + (pose.neckBase.x - nx * minReach) * blendSide,
        rawMinusN.y
    )
    val shoulderPlusN = Offset(
        rawPlusN.x * (1f - blendSide) + (pose.neckBase.x + nx * minReach) * blendSide,
        rawPlusN.y
    )
    val shoulderLit = if (lightSide >= 0f) shoulderPlusN else shoulderMinusN
    val shoulderShadow = if (lightSide >= 0f) shoulderMinusN else shoulderPlusN

    // 1. Sculpted Male Trapezius, Clavicle Slope & Upper Shoulder Bridge (smooth skin PBR gradient)
    path.reset()
    path.moveTo(shoulderMinusN.x, shoulderMinusN.y + u * 0.064f)
    path.quadraticTo(
        shoulderMinusN.x - nx * u * 0.016f, shoulderMinusN.y - u * 0.022f,
        pose.neckBase.x - nx * u * 0.108f, pose.neckBase.y - u * 0.026f
    )
    path.quadraticTo(
        pose.neckBase.x, pose.neckBase.y - u * 0.032f,
        pose.neckBase.x + nx * u * 0.108f, pose.neckBase.y - u * 0.026f
    )
    path.quadraticTo(
        shoulderPlusN.x + nx * u * 0.016f, shoulderPlusN.y - u * 0.022f,
        shoulderPlusN.x, shoulderPlusN.y + u * 0.064f
    )
    path.lineTo(chest.x + nx * chestW * 0.94f, chest.y + ny * chestW * 0.94f)
    path.lineTo(chest.x - nx * chestW * 0.94f, chest.y - ny * chestW * 0.94f)
    path.close()

    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.SkinHighlight,
                0.24f to HumanAnatomyPalette.SkinLight,
                0.50f to HumanAnatomyPalette.SkinMid,
                0.68f to HumanAnatomyPalette.SkinWarm,
                0.86f to HumanAnatomyPalette.SkinShadow,
                1.00f to HumanAnatomyPalette.SkinDeepShadow
            ),
            start = shoulderLit,
            end = shoulderShadow
        )
    )

    // Smoothly modeled collarbones (S-curve catchlights + soft supraclavicular hollows + sternal notch AO)
    if (!pose.isBackView) {
        val notchCenter = Offset(pose.neckBase.x + frontShift * 0.25f, pose.neckBase.y + u * 0.044f)
        // Soft suprasternal notch ambient occlusion hollow
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.40f), Color.Transparent),
                center = Offset(notchCenter.x, notchCenter.y + u * 0.006f),
                radius = u * 0.032f
            ),
            radius = u * 0.032f,
            center = Offset(notchCenter.x, notchCenter.y + u * 0.006f)
        )

        // Left & right organic clavicle ridges with soft shadow under each bone
        listOf(-1f, 1f).forEach { side ->
            val isLitSide = side == lightSide
            val innerPt = Offset(notchCenter.x + nx * side * u * 0.022f, notchCenter.y + u * 0.006f)
            val midPt = Offset(notchCenter.x + nx * side * u * 0.068f * widthScale, notchCenter.y - u * 0.010f)
            val outerPt = Offset(notchCenter.x + nx * side * u * 0.118f * widthScale, notchCenter.y - u * 0.020f)

            // Soft supraclavicular fossa hollow above collarbone
            drawCircle(
                brush = safeRadialBrush(
                    colors = listOf(
                        HumanAnatomyPalette.SkinShadow.copy(alpha = if (isLitSide) 0.18f else 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(midPt.x, midPt.y - u * 0.014f),
                    radius = u * 0.034f
                ),
                radius = u * 0.034f,
                center = Offset(midPt.x, midPt.y - u * 0.014f)
            )
            // Soft shadow immediately below collarbone
            path.reset()
            path.moveTo(innerPt.x, innerPt.y + u * 0.006f)
            path.quadraticTo(midPt.x, midPt.y + u * 0.008f, outerPt.x, outerPt.y + u * 0.005f)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.SkinShadow.copy(alpha = if (isLitSide) 0.20f else 0.34f),
                style = Stroke(width = (u * 0.014f).coerceAtLeast(1.0f), cap = StrokeCap.Round)
            )
            // Soft collarbone bone catchlight
            path.reset()
            path.moveTo(innerPt.x, innerPt.y)
            path.quadraticTo(midPt.x, midPt.y, outerPt.x, outerPt.y)
            drawPath(
                path = path,
                color = HumanAnatomyPalette.SkinHighlight.copy(alpha = if (isLitSide) 0.38f else 0.18f),
                style = Stroke(width = (u * 0.012f).coerceAtLeast(0.8f), cap = StrokeCap.Round)
            )
        }
    } else {
        // Posterior upper-back spine groove & trapezius fullness
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(
                    Color.Transparent,
                    HumanAnatomyPalette.SkinShadow.copy(alpha = 0.28f),
                    Color.Transparent
                ),
                start = pose.neckBase,
                end = chest
            ),
            start = Offset(pose.neckBase.x, pose.neckBase.y + u * 0.01f),
            end = Offset(chest.x, chest.y + u * 0.04f),
            strokeWidth = (u * 0.022f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
        listOf(-1f, 1f).forEach { side ->
            val trapC = Offset(pose.neckBase.x + nx * side * u * 0.075f, pose.neckBase.y + u * 0.022f)
            drawCircle(
                brush = safeRadialBrush(
                    colors = listOf(
                        (if (side == lightSide) HumanAnatomyPalette.SkinHighlight else HumanAnatomyPalette.SkinMid).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = trapC,
                    radius = u * 0.056f
                ),
                radius = u * 0.056f,
                center = trapC
            )
        }
    }

    // 2. Fitted Deep Navy Engineered Knit Sleeveless Tank Top
    val strapInnerOffset = u * 0.092f * widthScale
    val strapOuterOffset = u * 0.162f * widthScale
    val armpitMinus = Offset(
        chest.x - nx * chestW * 0.96f,
        chest.y - ny * chestW * 0.96f - u * 0.026f
    )
    val armpitPlus = Offset(
        chest.x + nx * chestW * 0.96f,
        chest.y + ny * chestW * 0.96f - u * 0.026f
    )
    val strapMinusOuter = Offset(pose.neckBase.x - nx * strapOuterOffset, pose.neckBase.y + u * 0.012f)
    val strapMinusInner = Offset(pose.neckBase.x - nx * strapInnerOffset, pose.neckBase.y + u * 0.008f)
    val strapPlusInner = Offset(pose.neckBase.x + nx * strapInnerOffset, pose.neckBase.y + u * 0.008f)
    val strapPlusOuter = Offset(pose.neckBase.x + nx * strapOuterOffset, pose.neckBase.y + u * 0.012f)

    // Soft underarm ambient occlusion shadow on both sides (deeper on shadow side)
    listOf(armpitMinus to (lightSide < 0f), armpitPlus to (lightSide >= 0f)).forEach { (pit, isLit) ->
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    HumanAnatomyPalette.SkinDeepShadow.copy(alpha = if (isLit) 0.22f else 0.46f),
                    Color.Transparent
                ),
                center = pit,
                radius = u * 0.068f
            ),
            radius = u * 0.068f,
            center = pit
        )
    }

    // Subtle soft cast shadow beneath neckline & shoulder straps onto chest/shoulder skin
    val necklineDrop = if (pose.isBackView) u * 0.130f else u * 0.098f
    path.reset()
    path.moveTo(strapMinusInner.x, strapMinusInner.y + u * 0.006f)
    path.quadraticTo(
        pose.neckBase.x + frontShift * 0.42f,
        pose.neckBase.y + necklineDrop + u * 0.012f,
        strapPlusInner.x, strapPlusInner.y + u * 0.006f
    )
    drawPath(
        path = path,
        color = HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.24f),
        style = Stroke(width = (u * 0.016f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
    )

    // Main sculpted tank silhouette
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
        pose.neckBase.y + necklineDrop,
        strapMinusInner.x, strapMinusInner.y
    )
    path.close()

    val chestLitEdge = Offset(chest.x + litNx * chestW * 1.04f, chest.y + litNy * chestW * 1.04f)
    val chestShadowEdge = Offset(chest.x - litNx * chestW * 1.04f, chest.y - litNy * chestW * 1.04f)
    val navyBounce = blendColor(HumanAnatomyPalette.SingletHighlight.scaleLum(0.76f), lightPreset.rimTint, 0.36f)
    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to blendColor(HumanAnatomyPalette.SingletHighlight.scaleLum(1.22f), lightPreset.keyTint, 0.16f),
                0.22f to HumanAnatomyPalette.SingletHighlight,
                0.48f to HumanAnatomyPalette.SingletMid,
                0.72f to HumanAnatomyPalette.SingletShadow.scaleLum(1.18f),
                0.90f to HumanAnatomyPalette.SingletShadow,
                1.00f to navyBounce
            ),
            start = chestLitEdge,
            end = chestShadowEdge
        )
    )
    // Subtle diagonal engineered-knit pique micro-texture sheen sweeping across singlet front/back
    for (k in -1..2) {
        val tFrac = k * 0.18f
        val xMid = mid.x + nx * chestW * tFrac
        val yMid = chest.y + (mid.y - chest.y) * (0.45f + k * 0.12f)
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.045f), Color.Transparent),
                start = Offset(xMid - nx * chestW * 0.42f, yMid - u * 0.08f),
                end = Offset(xMid + nx * chestW * 0.42f, yMid + u * 0.08f)
            ),
            start = Offset(xMid - nx * chestW * 0.38f, yMid - u * 0.07f),
            end = Offset(xMid + nx * chestW * 0.38f, yMid + u * 0.07f),
            strokeWidth = (u * 0.012f).coerceAtLeast(0.8f),
            cap = StrokeCap.Round
        )
    }

    // Smooth organic muscle volume underneath the engineered knit tank (zero hard flat polygons!)
    if (!pose.isBackView) {
        val sternum = Offset(chest.x + frontShift * 0.18f, chest.y + u * 0.012f)
        // Lit pectoral curved dome glow + softer shadow pectoral dome
        val pecLitCenter = Offset(sternum.x + litNx * chestW * 0.40f, sternum.y - u * 0.016f)
        val pecShadowCenter = Offset(sternum.x - litNx * chestW * 0.36f, sternum.y - u * 0.016f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    HumanAnatomyPalette.SingletHighlight.scaleLum(1.26f).copy(alpha = 0.34f),
                    HumanAnatomyPalette.SingletHighlight.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = pecLitCenter,
                radius = chestW * 0.56f
            ),
            radius = chestW * 0.56f,
            center = pecLitCenter
        )
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    HumanAnatomyPalette.SingletHighlight.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = pecShadowCenter,
                radius = chestW * 0.48f
            ),
            radius = chestW * 0.48f,
            center = pecShadowCenter
        )
        // Soft sternum valley AO + lower pectoral curve shadow
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(
                    Color.Transparent,
                    HumanAnatomyPalette.SingletShadow.copy(alpha = 0.42f),
                    Color.Transparent
                ),
                start = Offset(sternum.x, sternum.y - u * 0.072f),
                end = Offset(sternum.x, mid.y + u * 0.055f)
            ),
            start = Offset(sternum.x, sternum.y - u * 0.068f),
            end = Offset(sternum.x, mid.y + u * 0.045f),
            strokeWidth = (chestW * 0.14f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
        // Curved under-pec subtle fabric tension shadows
        listOf(-1f, 1f).forEach { side ->
            val pecStart = Offset(sternum.x + nx * side * u * 0.025f, sternum.y + u * 0.046f)
            val pecEnd = Offset(sternum.x + nx * side * chestW * 0.72f, sternum.y + u * 0.032f)
            path.reset()
            path.moveTo(pecStart.x, pecStart.y)
            path.quadraticTo(
                (pecStart.x + pecEnd.x) * 0.5f,
                sternum.y + u * 0.062f,
                pecEnd.x, pecEnd.y
            )
            drawPath(
                path = path,
                color = HumanAnatomyPalette.SingletShadow.copy(alpha = if (side == lightSide) 0.24f else 0.40f),
                style = Stroke(width = (u * 0.014f).coerceAtLeast(0.9f), cap = StrokeCap.Round)
            )
        }
        // Soft abdominal core volume & subtle oblique drape creases near waist
        val coreLitC = Offset(mid.x + litNx * waistW * 0.24f, mid.y + u * 0.016f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(Color.White.copy(alpha = 0.06f), Color.Transparent),
                center = coreLitC,
                radius = waistW * 0.65f
            ),
            radius = waistW * 0.65f,
            center = coreLitC
        )
        listOf(-0.028f, 0.028f).forEach { dyOff ->
            drawLine(
                brush = safeLinearBrush(
                    colors = listOf(
                        Color.Transparent,
                        HumanAnatomyPalette.SingletShadow.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    start = Offset(mid.x - nx * waistW * 0.72f, pose.pelvisCenter.y - u * 0.075f + u * dyOff),
                    end = Offset(mid.x + nx * waistW * 0.72f, pose.pelvisCenter.y - u * 0.065f + u * dyOff)
                ),
                start = Offset(mid.x - nx * waistW * 0.68f, pose.pelvisCenter.y - u * 0.075f + u * dyOff),
                end = Offset(mid.x + nx * waistW * 0.68f, pose.pelvisCenter.y - u * 0.065f + u * dyOff),
                strokeWidth = (u * 0.009f).coerceAtLeast(0.7f),
                cap = StrokeCap.Round
            )
        }

        // Soft serratus / oblique ribcage athletic contours
        listOf(-1f, 1f).forEach { side ->
            for (rib in 0..1) {
                val rStart = Offset(mid.x + nx * side * waistW * 0.72f, chest.y + u * (0.095f + rib * 0.055f))
                val rEnd = Offset(mid.x + nx * side * waistW * 0.36f, chest.y + u * (0.125f + rib * 0.055f))
                drawLine(
                    brush = safeLinearBrush(
                        colors = listOf(Color.Transparent, HumanAnatomyPalette.SingletShadow.copy(alpha = 0.28f), Color.Transparent),
                        start = rStart,
                        end = rEnd
                    ),
                    start = rStart,
                    end = rEnd,
                    strokeWidth = (u * 0.010f).coerceAtLeast(0.7f),
                    cap = StrokeCap.Round
                )
            }
        }

        // Reflective tonal DeltaRun mark on chest with soft cast drop shadow
        val crestCenter = Offset(chest.x + frontShift * 0.25f, chest.y + u * 0.015f)
        val crestW = chestW * 0.19f
        val crestH = u * 0.035f
        path.reset()
        path.moveTo(crestCenter.x - nx * crestW + 0.9.dp.toPx(), crestCenter.y + crestH * 0.35f + 1.0.dp.toPx())
        path.lineTo(crestCenter.x + 0.9.dp.toPx(), crestCenter.y - crestH * 0.65f + 1.0.dp.toPx())
        path.lineTo(crestCenter.x + nx * crestW + 0.9.dp.toPx(), crestCenter.y + crestH * 0.35f + 1.0.dp.toPx())
        drawPath(
            path = path,
            color = Color.Black.copy(alpha = 0.42f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        path.reset()
        path.moveTo(crestCenter.x - nx * crestW, crestCenter.y + crestH * 0.35f)
        path.lineTo(crestCenter.x, crestCenter.y - crestH * 0.65f)
        path.lineTo(crestCenter.x + nx * crestW, crestCenter.y + crestH * 0.35f)
        drawPath(
            path = path,
            color = trimColor.copy(alpha = 0.88f),
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawLine(
            color = keySkinHi.copy(alpha = 0.38f),
            start = Offset(crestCenter.x - nx * crestW * 0.72f, crestCenter.y + crestH * 0.08f),
            end = Offset(crestCenter.x, crestCenter.y - crestH * 0.64f),
            strokeWidth = 0.7.dp.toPx(),
            cap = StrokeCap.Round
        )
    } else {
        // Posterior shoulder-blade volume domes + soft latissimus spine channel
        val scapLitC = Offset(chest.x + litNx * chestW * 0.38f, chest.y - u * 0.015f)
        val scapShadowC = Offset(chest.x - litNx * chestW * 0.38f, chest.y - u * 0.015f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SingletHighlight.copy(alpha = 0.22f), Color.Transparent),
                center = scapLitC,
                radius = chestW * 0.50f
            ),
            radius = chestW * 0.50f,
            center = scapLitC
        )
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SingletHighlight.copy(alpha = 0.10f), Color.Transparent),
                center = scapShadowC,
                radius = chestW * 0.44f
            ),
            radius = chestW * 0.44f,
            center = scapShadowC
        )
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(
                    Color.Transparent,
                    HumanAnatomyPalette.SingletShadow.copy(alpha = 0.42f),
                    Color.Transparent
                ),
                start = Offset(chest.x, chest.y - u * 0.06f),
                end = Offset(pose.pelvisCenter.x, pose.pelvisCenter.y - u * 0.04f)
            ),
            start = Offset(chest.x, chest.y - u * 0.06f),
            end = Offset(pose.pelvisCenter.x, pose.pelvisCenter.y - u * 0.04f),
            strokeWidth = (chestW * 0.14f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
    }

    // Subtle ribbed binding stitch along neckline & armholes
    val trimW = (u * 0.012f).coerceAtLeast(0.85f)
    path.reset()
    path.moveTo(strapMinusInner.x, strapMinusInner.y)
    path.quadraticTo(
        pose.neckBase.x + frontShift * 0.42f,
        pose.neckBase.y + necklineDrop,
        strapPlusInner.x, strapPlusInner.y
    )
    drawPath(
        path = path,
        color = HumanAnatomyPalette.SingletHighlight.scaleLum(1.10f).copy(alpha = 0.48f),
        style = Stroke(width = trimW, cap = StrokeCap.Round)
    )
    path.reset()
    path.moveTo(strapMinusOuter.x, strapMinusOuter.y)
    path.quadraticTo(
        (strapMinusOuter.x + armpitMinus.x) * 0.5f - nx * u * 0.012f,
        (strapMinusOuter.y + armpitMinus.y) * 0.5f + u * 0.032f,
        armpitMinus.x, armpitMinus.y
    )
    drawPath(
        path = path,
        color = HumanAnatomyPalette.SingletShadow.copy(alpha = 0.52f),
        style = Stroke(width = trimW, cap = StrokeCap.Round)
    )
    path.reset()
    path.moveTo(strapPlusOuter.x, strapPlusOuter.y)
    path.quadraticTo(
        (strapPlusOuter.x + armpitPlus.x) * 0.5f + nx * u * 0.012f,
        (strapPlusOuter.y + armpitPlus.y) * 0.5f + u * 0.032f,
        armpitPlus.x, armpitPlus.y
    )
    drawPath(
        path = path,
        color = rimFabricEdge.copy(alpha = 0.56f),
        style = Stroke(width = trimW, cap = StrokeCap.Round)
    )
    // Subtle rim-lit edge highlight along shoulder/trap bridge
    drawLine(
        brush = safeLinearBrush(
            colors = listOf(Color.Transparent, rimSkinEdge.copy(alpha = 0.42f), Color.Transparent),
            start = shoulderShadow,
            end = pose.neckBase
        ),
        start = shoulderShadow,
        end = Offset(pose.neckBase.x - litNx * u * 0.08f, pose.neckBase.y - u * 0.02f),
        strokeWidth = (u * 0.014f).coerceAtLeast(0.8f),
        cap = StrokeCap.Round
    )

    // 3. Sculpted Pelvis & Slate Blue-Grey Compression Tights Waistband
    val waistLeft = Offset(pose.pelvisCenter.x - nx * pelvisW, pose.pelvisCenter.y - ny * pelvisW - ay * u * 0.034f)
    val waistRight = Offset(pose.pelvisCenter.x + nx * pelvisW, pose.pelvisCenter.y + ny * pelvisW - ay * u * 0.034f)
    val pelvisDrop = u * 0.148f
    val crotchCenter = Offset(pose.pelvisCenter.x - ax * pelvisDrop * 0.86f, pose.pelvisCenter.y - ay * pelvisDrop * 0.86f)
    val hipOuterL = Offset(pose.leftHip.x + (pose.leftHip.x - pose.pelvisCenter.x) * 0.86f, pose.leftHip.y + u * 0.055f)
    val hipOuterR = Offset(pose.rightHip.x + (pose.rightHip.x - pose.pelvisCenter.x) * 0.86f, pose.rightHip.y + u * 0.055f)
    val waistLit = if (lightSide >= 0f) waistRight else waistLeft
    val waistShadow = if (lightSide >= 0f) waistLeft else waistRight
    val tightsBounce = HumanAnatomyPalette.ShortsHighlight.scaleLum(0.70f)

    path.reset()
    path.moveTo(waistLeft.x, waistLeft.y)
    path.lineTo(waistRight.x, waistRight.y)
    path.quadraticTo(
        pose.pelvisCenter.x + nx * (pelvisW * 1.08f), pose.pelvisCenter.y + u * 0.058f,
        if (leftDot <= 0f) hipOuterR.x else hipOuterL.x,
        if (leftDot <= 0f) hipOuterR.y else hipOuterL.y
    )
    path.lineTo(crotchCenter.x, crotchCenter.y)
    path.lineTo(
        if (leftDot <= 0f) hipOuterL.x else hipOuterR.x,
        if (leftDot <= 0f) hipOuterL.y else hipOuterR.y
    )
    path.quadraticTo(
        pose.pelvisCenter.x - nx * (pelvisW * 1.08f), pose.pelvisCenter.y + u * 0.058f,
        waistLeft.x, waistLeft.y
    )
    path.close()
    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.ShortsHighlight.scaleLum(1.12f),
                0.24f to HumanAnatomyPalette.ShortsHighlight,
                0.50f to HumanAnatomyPalette.ShortsMid,
                0.76f to HumanAnatomyPalette.ShortsShadow,
                0.92f to HumanAnatomyPalette.ShortsShadow.scaleLum(0.76f),
                1.00f to tightsBounce
            ),
            start = waistLit,
            end = waistShadow
        )
    )

    // Smooth hip/pelvic glute or inguinal contour shadow
    if (pose.isBackView) {
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(
                    HumanAnatomyPalette.ShortsShadow.copy(alpha = 0.55f),
                    HumanAnatomyPalette.ShortsShadow.copy(alpha = 0.25f),
                    Color.Transparent
                ),
                start = Offset(pose.pelvisCenter.x, pose.pelvisCenter.y + u * 0.02f),
                end = crotchCenter
            ),
            start = Offset(pose.pelvisCenter.x, pose.pelvisCenter.y + u * 0.02f),
            end = crotchCenter,
            strokeWidth = (u * 0.015f).coerceAtLeast(1.0f),
            cap = StrokeCap.Round
        )
    } else {
        // Subtle athletic groin shadow seam blending smoothly into upper thighs
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.ShortsShadow.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(crotchCenter.x, crotchCenter.y - u * 0.026f),
                radius = pelvisW * 0.42f
            ),
            radius = pelvisW * 0.42f,
            center = Offset(crotchCenter.x, crotchCenter.y - u * 0.026f)
        )
    }

    // 3D contoured compression waistband + tank hem cast shadow + subtle topstitching
    val bandH = u * 0.036f
    val bandMidDip = if (pose.isBackView) -ay * u * 0.008f else ay * (-u * 0.014f)
    val wMidTop = Offset((waistLeft.x + waistRight.x) * 0.5f, (waistLeft.y + waistRight.y) * 0.5f + bandMidDip)
    val wLeftBot = Offset(waistLeft.x - ax * bandH, waistLeft.y - ay * bandH)
    val wRightBot = Offset(waistRight.x - ax * bandH, waistRight.y - ay * bandH)
    val wMidBot = Offset(wMidTop.x - ax * bandH, wMidTop.y - ay * bandH)

    // Cast shadow right below waistband onto tights
    path.reset()
    path.moveTo(wLeftBot.x, wLeftBot.y + u * 0.006f)
    path.quadraticTo(wMidBot.x, wMidBot.y + u * 0.012f, wRightBot.x, wRightBot.y + u * 0.006f)
    drawPath(
        path = path,
        color = HumanAnatomyPalette.ShortsShadow.copy(alpha = 0.34f),
        style = Stroke(width = (u * 0.016f).coerceAtLeast(1.0f), cap = StrokeCap.Round)
    )

    path.reset()
    path.moveTo(waistLeft.x, waistLeft.y)
    path.quadraticTo(wMidTop.x, wMidTop.y, waistRight.x, waistRight.y)
    path.lineTo(wRightBot.x, wRightBot.y)
    path.quadraticTo(wMidBot.x, wMidBot.y, wLeftBot.x, wLeftBot.y)
    path.close()
    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.SingletHighlight.scaleLum(1.06f),
                0.35f to HumanAnatomyPalette.SingletMid,
                0.76f to HumanAnatomyPalette.SingletShadow,
                1.00f to HumanAnatomyPalette.ShortsShadow
            ),
            start = waistLit,
            end = waistShadow
        )
    )
    // Soft double-needle hem topstitch highlight line + subtle athletic drawstring tab
    path.reset()
    path.moveTo(wLeftBot.x, wLeftBot.y)
    path.quadraticTo(wMidBot.x, wMidBot.y, wRightBot.x, wRightBot.y)
    drawPath(
        path = path,
        color = HumanAnatomyPalette.SingletHighlight.copy(alpha = 0.38f),
        style = Stroke(width = (u * 0.0065f).coerceAtLeast(0.6f), cap = StrokeCap.Round)
    )
    if (!pose.isBackView) {
        drawCircle(
            color = trimColor.copy(alpha = 0.72f),
            radius = (u * 0.008f).coerceAtLeast(0.9f),
            center = Offset(wMidBot.x - nx * u * 0.022f, wMidBot.y + u * 0.010f)
        )
        drawCircle(
            color = trimColor.copy(alpha = 0.72f),
            radius = (u * 0.008f).coerceAtLeast(0.9f),
            center = Offset(wMidBot.x + nx * u * 0.022f, wMidBot.y + u * 0.010f)
        )
    }

    // Subtle breathing chest expansion sheen
    pose.breathingProgress?.let { b ->
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(Color.White.copy(alpha = 0.06f + b * 0.06f), Color.Transparent),
                center = chest,
                radius = chestW * 1.05f
            ),
            radius = chestW * 1.05f,
            center = chest
        )
    }
}
