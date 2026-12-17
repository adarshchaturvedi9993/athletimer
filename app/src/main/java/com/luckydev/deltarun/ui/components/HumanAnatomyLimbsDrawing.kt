package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

internal fun DrawScope.drawPhotorealLeg(
    path: Path,
    hip: Offset,
    knee: Offset,
    ankle: Offset,
    toe: Offset,
    unit: Float,
    limbScale: Float,
    limbDepth: Float,
    isHighlighted: Boolean,
    highlightColor: Color,
    shoeAccent: Color,
    facingSign: Float = 1f,
    profileTurn: Float = 0.6f,
    isLeftLeg: Boolean = false
) {
    val u = unit * limbScale
    val skin = HumanAnatomyGeometry.computeLimbSkinPalette(limbDepth)
    val lateralSide = if (isLeftLeg) 1f else -1f
    val thighFrontSign = HumanAnatomyGeometry.computeLimbSideSign(hip, knee, facingSign, profileTurn, lateralSide)
    val shinFrontSign = HumanAnatomyGeometry.computeLimbSideSign(knee, ankle, facingSign, profileTurn, lateralSide)

    val shortsEnd = Offset(
        hip.x + (knee.x - hip.x) * 0.48f,
        hip.y + (knee.y - hip.y) * 0.48f
    )

    // Subtle localized subsurface highlight along active leg muscles
    if (isHighlighted) {
        val midCalf = Offset(
            knee.x + (ankle.x - knee.x) * 0.34f,
            knee.y + (ankle.y - knee.y) * 0.34f
        )
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(highlightColor.copy(alpha = 0.14f), Color.Transparent),
                center = shortsEnd,
                radius = u * 0.24f
            ),
            radius = u * 0.24f,
            center = shortsEnd
        )
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(highlightColor.copy(alpha = 0.14f), Color.Transparent),
                center = midCalf,
                radius = u * 0.20f
            ),
            radius = u * 0.20f,
            center = midCalf
        )
    }

    // 1. Lower thigh: quadriceps rectus femoris & vastus medialis sweep tapering into knee
    drawAnatomicalLimbSegment(
        path = path,
        start = shortsEnd,
        end = knee,
        frontStartR = u * 0.146f,
        frontMidR = u * 0.136f,
        frontEndR = u * 0.095f,
        frontMidRatio = 0.38f,
        backStartR = u * 0.134f,
        backMidR = u * 0.118f,
        backEndR = u * 0.092f,
        backMidRatio = 0.46f,
        frontSideSign = thighFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight,
        deepShadowColor = skin.deepShadow,
        subsurfaceColor = skin.subsurfaceWarm
    )

    val thighDx = knee.x - hip.x
    val thighDy = knee.y - hip.y
    val thighLen = sqrt(thighDx * thighDx + thighDy * thighDy).coerceAtLeast(1f)
    val thighNx = -thighDy / thighLen
    val thighNy = thighDx / thighLen

    // Vastus medialis teardrop fullness & soft quad shadow (replaces flat line)
    val vastusCenter = Offset(
        knee.x - thighDx * 0.17f + thighNx * thighFrontSign * u * 0.044f,
        knee.y - thighDy * 0.17f + thighNy * thighFrontSign * u * 0.044f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.highlight.copy(alpha = 0.34f), skin.light.copy(alpha = 0.12f), Color.Transparent),
            center = vastusCenter,
            radius = u * 0.088f
        ),
        radius = u * 0.088f,
        center = vastusCenter
    )
    // Ambient cast shadow under compression shorts cuff onto thigh skin
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.deepShadow.copy(alpha = 0.32f), Color.Transparent),
            center = Offset(shortsEnd.x + thighDx * 0.04f, shortsEnd.y + thighDy * 0.04f),
            radius = u * 0.14f
        ),
        radius = u * 0.14f,
        center = Offset(shortsEnd.x + thighDx * 0.04f, shortsEnd.y + thighDy * 0.04f)
    )

    // 2. Compression shorts thigh sleeve with contoured cuff hem
    drawAnatomicalLimbSegment(
        path = path,
        start = hip,
        end = shortsEnd,
        frontStartR = u * 0.178f,
        frontMidR = u * 0.168f,
        frontEndR = u * 0.148f,
        frontMidRatio = 0.46f,
        backStartR = u * 0.172f,
        backMidR = u * 0.156f,
        backEndR = u * 0.138f,
        backMidRatio = 0.50f,
        frontSideSign = thighFrontSign,
        lightColor = HumanAnatomyPalette.ShortsHighlight.scaleLum(skin.depthLum),
        midColor = HumanAnatomyPalette.ShortsMid.scaleLum(skin.depthLum),
        shadowColor = HumanAnatomyPalette.ShortsShadow,
        rimHighlight = skin.isNearLayer,
        rimColor = if (isHighlighted) highlightColor.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.14f),
        subsurfaceColor = HumanAnatomyPalette.ShortsMid.scaleLum(skin.depthLum)
    )
    // Curved shorts cuff rim (subtle perspective curve instead of rigid straight bar)
    val cuffL = Offset(shortsEnd.x - thighNx * u * 0.138f, shortsEnd.y - thighNy * u * 0.138f)
    val cuffR = Offset(shortsEnd.x + thighNx * u * 0.144f, shortsEnd.y + thighNy * u * 0.144f)
    val cuffMid = Offset(shortsEnd.x + thighDx * 0.025f, shortsEnd.y + thighDy * 0.025f)
    path.reset()
    path.moveTo(cuffL.x, cuffL.y)
    path.quadraticTo(cuffMid.x, cuffMid.y, cuffR.x, cuffR.y)
    drawPath(
        path = path,
        color = if (isHighlighted) highlightColor.copy(alpha = 0.52f) else Color.Black.copy(alpha = 0.36f),
        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
    )

    // 3. Lower leg: anterior tibial shin vs sculpted gastrocnemius calf tapering into Achilles
    val sockTop = Offset(
        knee.x + (ankle.x - knee.x) * 0.78f,
        knee.y + (ankle.y - knee.y) * 0.78f
    )
    drawAnatomicalLimbSegment(
        path = path,
        start = knee,
        end = sockTop,
        frontStartR = u * 0.094f,
        frontMidR = u * 0.088f,
        frontEndR = u * 0.062f,
        frontMidRatio = 0.42f,
        backStartR = u * 0.098f,
        backMidR = u * 0.136f,
        backEndR = u * 0.064f,
        backMidRatio = 0.29f,
        frontSideSign = shinFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight,
        deepShadowColor = skin.deepShadow,
        subsurfaceColor = skin.subsurfaceWarm
    )

    val shinDx = ankle.x - knee.x
    val shinDy = ankle.y - knee.y
    val shinLen = sqrt(shinDx * shinDx + shinDy * shinDy).coerceAtLeast(1f)
    val shinNx = -shinDy / shinLen
    val shinNy = shinDx / shinLen

    // Gastrocnemius muscle shadow & popliteal crease behind bent knee
    val calfCenter = Offset(
        knee.x + shinDx * 0.28f - shinNx * shinFrontSign * u * 0.048f,
        knee.y + shinDy * 0.28f - shinNy * shinFrontSign * u * 0.048f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.shadow.copy(alpha = 0.26f), Color.Transparent),
            center = calfCenter,
            radius = u * 0.105f
        ),
        radius = u * 0.105f,
        center = calfCenter
    )
    // Posterior knee (popliteal crease) occlusion shadow
    val popliteal = Offset(
        knee.x - shinNx * shinFrontSign * u * 0.052f,
        knee.y - shinNy * shinFrontSign * u * 0.052f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.deepShadow.copy(alpha = 0.30f), Color.Transparent),
            center = popliteal,
            radius = u * 0.075f
        ),
        radius = u * 0.075f,
        center = popliteal
    )

    // Subtle patella facet light & infrapatellar tendon recess (blended softly, no floating circular knee)
    val patellaCenter = Offset(
        knee.x + shinNx * shinFrontSign * u * 0.022f * profileTurn,
        knee.y - u * 0.010f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.highlight.copy(alpha = 0.34f), skin.light.copy(alpha = 0.10f), Color.Transparent),
            center = patellaCenter,
            radius = u * 0.068f
        ),
        radius = u * 0.068f,
        center = patellaCenter
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.shadow.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(patellaCenter.x, patellaCenter.y + u * 0.042f),
            radius = u * 0.046f
        ),
        radius = u * 0.046f,
        center = Offset(patellaCenter.x, patellaCenter.y + u * 0.042f)
    )

    // 4. Athletic crew sock bridge with curved knit cuff & soft cuff shadow
    drawAnatomicalLimbSegment(
        path = path,
        start = sockTop,
        end = ankle,
        frontStartR = u * 0.066f,
        frontMidR = u * 0.063f,
        frontEndR = u * 0.060f,
        frontMidRatio = 0.5f,
        backStartR = u * 0.068f,
        backMidR = u * 0.065f,
        backEndR = u * 0.062f,
        backMidRatio = 0.5f,
        frontSideSign = shinFrontSign,
        lightColor = HumanAnatomyPalette.SockWhite.scaleLum(skin.depthLum),
        midColor = HumanAnatomyPalette.SockShadow.scaleLum(skin.depthLum),
        shadowColor = HumanAnatomyPalette.SockShadow.scaleLum(skin.depthLum * 0.84f),
        subsurfaceColor = HumanAnatomyPalette.SockShadow.scaleLum(skin.depthLum)
    )
    val sockL = Offset(sockTop.x - shinNx * u * 0.060f, sockTop.y - shinNy * u * 0.060f)
    val sockR = Offset(sockTop.x + shinNx * u * 0.060f, sockTop.y + shinNy * u * 0.060f)
    val sockMid = Offset(sockTop.x + shinDx * 0.018f, sockTop.y + shinDy * 0.018f)
    path.reset()
    path.moveTo(sockL.x, sockL.y)
    path.quadraticTo(sockMid.x, sockMid.y, sockR.x, sockR.y)
    drawPath(
        path = path,
        color = shoeAccent.copy(alpha = 0.64f),
        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    )

    // 5. Realistic 3D Running Shoe
    drawPhotorealSneaker(
        path = path,
        ankle = ankle,
        toe = toe,
        unit = u,
        isNearLayer = skin.isNearLayer,
        isHighlighted = isHighlighted,
        shoeUpper = HumanAnatomyPalette.SingletMid.scaleLum(skin.depthLum),
        accentTrim = if (isHighlighted) highlightColor else shoeAccent
    )
}

internal fun DrawScope.drawPhotorealArm(
    path: Path,
    shoulder: Offset,
    elbow: Offset,
    hand: Offset,
    unit: Float,
    limbScale: Float,
    limbDepth: Float,
    isHighlighted: Boolean,
    highlightColor: Color,
    facingSign: Float = 1f,
    profileTurn: Float = 0.6f,
    isLeftArm: Boolean = false
) {
    val u = unit * limbScale
    val skin = HumanAnatomyGeometry.computeLimbSkinPalette(limbDepth)
    val lateralSide = if (isLeftArm) 1f else -1f
    val upperFrontSign = HumanAnatomyGeometry.computeLimbSideSign(shoulder, elbow, facingSign, profileTurn, lateralSide)
    val foreFrontSign = HumanAnatomyGeometry.computeLimbSideSign(elbow, hand, facingSign, profileTurn, lateralSide)

    if (isHighlighted) {
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(highlightColor.copy(alpha = 0.14f), Color.Transparent),
                center = Offset((shoulder.x + elbow.x) * 0.5f, (shoulder.y + elbow.y) * 0.5f),
                radius = u * 0.16f
            ),
            radius = u * 0.16f,
            center = Offset((shoulder.x + elbow.x) * 0.5f, (shoulder.y + elbow.y) * 0.5f)
        )
    }

    // 1. Deltoid teardrop shoulder -> sculpted bicep / tricep -> elbow
    drawAnatomicalLimbSegment(
        path = path,
        start = shoulder,
        end = elbow,
        frontStartR = u * 0.104f,
        frontMidR = u * 0.090f,
        frontEndR = u * 0.067f,
        frontMidRatio = 0.36f,
        backStartR = u * 0.096f,
        backMidR = u * 0.084f,
        backEndR = u * 0.065f,
        backMidRatio = 0.45f,
        frontSideSign = upperFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight,
        deepShadowColor = skin.deepShadow,
        subsurfaceColor = skin.subsurfaceWarm
    )

    // Deltoid shoulder fullness highlight (blends smoothly without round sticker seam)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.highlight.copy(alpha = 0.36f), skin.light.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(shoulder.x + upperFrontSign * u * 0.016f, shoulder.y - u * 0.016f),
            radius = u * 0.095f
        ),
        radius = u * 0.095f,
        center = shoulder
    )

    // 2. Forearm: brachioradialis fullness tapering smoothly into slender wrist
    drawAnatomicalLimbSegment(
        path = path,
        start = elbow,
        end = hand,
        frontStartR = u * 0.067f,
        frontMidR = u * 0.077f,
        frontEndR = u * 0.043f,
        frontMidRatio = 0.26f,
        backStartR = u * 0.065f,
        backMidR = u * 0.069f,
        backEndR = u * 0.041f,
        backMidRatio = 0.32f,
        frontSideSign = foreFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight,
        deepShadowColor = skin.deepShadow,
        subsurfaceColor = skin.subsurfaceWarm
    )

    // Antecubital elbow crease shadow
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.shadow.copy(alpha = 0.26f), Color.Transparent),
            center = elbow,
            radius = u * 0.048f
        ),
        radius = u * 0.048f,
        center = elbow
    )

    // 3. Sculpted 3D Runner GPS Sports Watch on left wrist
    if (isLeftArm) {
        val fDx = hand.x - elbow.x
        val fDy = hand.y - elbow.y
        val fLen = sqrt(fDx * fDx + fDy * fDy).coerceAtLeast(1f)
        val fx = fDx / fLen
        val fy = fDy / fLen
        val fNx = -fy
        val fNy = fx
        val watchCenter = Offset(hand.x - fx * u * 0.052f, hand.y - fy * u * 0.052f)
        val strapHalfW = u * 0.046f
        val strapHalfLen = u * 0.022f

        // Contoured silicone band wrapping around wrist
        path.reset()
        path.moveTo(watchCenter.x - fNx * strapHalfW - fx * strapHalfLen, watchCenter.y - fNy * strapHalfW - fy * strapHalfLen)
        path.lineTo(watchCenter.x + fNx * strapHalfW - fx * strapHalfLen, watchCenter.y + fNy * strapHalfW - fy * strapHalfLen)
        path.lineTo(watchCenter.x + fNx * strapHalfW + fx * strapHalfLen, watchCenter.y + fNy * strapHalfW + fy * strapHalfLen)
        path.lineTo(watchCenter.x - fNx * strapHalfW + fx * strapHalfLen, watchCenter.y - fNy * strapHalfW + fy * strapHalfLen)
        path.close()
        drawPath(
            path = path,
            brush = safeLinearBrush(
                colors = listOf(
                    HumanAnatomyPalette.WatchBandDark.scaleLum(0.75f),
                    HumanAnatomyPalette.WatchBezelDark,
                    HumanAnatomyPalette.WatchBandDark
                ),
                start = Offset(watchCenter.x - fNx * strapHalfW, watchCenter.y - fNy * strapHalfW),
                end = Offset(watchCenter.x + fNx * strapHalfW, watchCenter.y + fNy * strapHalfW)
            )
        )

        // Chamfered alloy bezel + OLED screen face + active telemetry arc glint
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.WatchBezelDark.scaleLum(1.45f), HumanAnatomyPalette.WatchBezelDark),
                center = Offset(watchCenter.x - u * 0.008f, watchCenter.y - u * 0.008f),
                radius = u * 0.036f
            ),
            radius = u * 0.034f,
            center = watchCenter
        )
        drawCircle(
            color = HumanAnatomyPalette.WatchFaceDark,
            radius = u * 0.024f,
            center = watchCenter
        )
        drawCircle(
            color = highlightColor.copy(alpha = 0.72f),
            radius = u * 0.017f,
            center = watchCenter,
            style = Stroke(width = 0.8.dp.toPx())
        )
    }

    // 4. Articulated Sculpted Hand & Fingers
    drawPhotorealHand(
        path = path,
        wrist = hand,
        elbow = elbow,
        unit = u,
        skinHi = skin.highlight,
        skinLight = skin.light,
        skinMid = skin.mid,
        skinShadow = skin.shadow,
        subsurfaceWarm = skin.subsurfaceWarm,
        thumbSideSign = foreFrontSign,
        isHighlighted = isHighlighted,
        highlightColor = highlightColor
    )
}
