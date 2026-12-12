package com.luckydev.athletimer.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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

    if (isHighlighted) {
        drawAnatomicalLimbSegment(
            path = path,
            start = hip,
            end = knee,
            frontStartR = u * 0.24f,
            frontMidR = u * 0.22f,
            frontEndR = u * 0.165f,
            frontMidRatio = 0.36f,
            backStartR = u * 0.22f,
            backMidR = u * 0.195f,
            backEndR = u * 0.155f,
            backMidRatio = 0.44f,
            frontSideSign = thighFrontSign,
            lightColor = highlightColor.copy(alpha = 0.22f),
            midColor = highlightColor.copy(alpha = 0.16f),
            shadowColor = highlightColor.copy(alpha = 0.08f)
        )
        drawAnatomicalLimbSegment(
            path = path,
            start = knee,
            end = ankle,
            frontStartR = u * 0.155f,
            frontMidR = u * 0.145f,
            frontEndR = u * 0.112f,
            frontMidRatio = 0.42f,
            backStartR = u * 0.165f,
            backMidR = u * 0.192f,
            backEndR = u * 0.114f,
            backMidRatio = 0.30f,
            frontSideSign = shinFrontSign,
            lightColor = highlightColor.copy(alpha = 0.24f),
            midColor = highlightColor.copy(alpha = 0.16f),
            shadowColor = highlightColor.copy(alpha = 0.08f)
        )
    }

    val shortsEnd = Offset(
        hip.x + (knee.x - hip.x) * 0.50f,
        hip.y + (knee.y - hip.y) * 0.50f
    )

    // Lower thigh with genuine quadriceps sweep in front and gentle hamstring taper behind
    drawAnatomicalLimbSegment(
        path = path,
        start = shortsEnd,
        end = knee,
        frontStartR = u * 0.158f,
        frontMidR = u * 0.148f,
        frontEndR = u * 0.108f,
        frontMidRatio = 0.38f,
        backStartR = u * 0.146f,
        backMidR = u * 0.132f,
        backEndR = u * 0.102f,
        backMidRatio = 0.46f,
        frontSideSign = thighFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight
    )

    // Subtle vastus medialis / quad separation shadow above knee
    val thighDx = knee.x - hip.x
    val thighDy = knee.y - hip.y
    val thighLen = sqrt(thighDx * thighDx + thighDy * thighDy).coerceAtLeast(1f)
    val thighNx = -thighDy / thighLen
    val thighNy = thighDx / thighLen
    drawLine(
        color = skin.shadow.copy(alpha = 0.24f),
        start = Offset(
            shortsEnd.x + thighDx * 0.12f + thighNx * thighFrontSign * u * 0.02f,
            shortsEnd.y + thighDy * 0.12f + thighNy * thighFrontSign * u * 0.02f
        ),
        end = Offset(
            knee.x - thighDx * 0.14f + thighNx * thighFrontSign * u * 0.03f,
            knee.y - thighDy * 0.14f + thighNy * thighFrontSign * u * 0.03f
        ),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Compression shorts thigh sleeve with subtle silicone leg-gripper trim
    drawAnatomicalLimbSegment(
        path = path,
        start = hip,
        end = shortsEnd,
        frontStartR = u * 0.194f,
        frontMidR = u * 0.184f,
        frontEndR = u * 0.162f,
        frontMidRatio = 0.46f,
        backStartR = u * 0.188f,
        backMidR = u * 0.172f,
        backEndR = u * 0.152f,
        backMidRatio = 0.50f,
        frontSideSign = thighFrontSign,
        lightColor = if (isHighlighted) highlightColor.copy(alpha = 0.86f) else HumanAnatomyPalette.ShortsHighlight.scaleLum(skin.depthLum),
        midColor = HumanAnatomyPalette.ShortsMid.scaleLum(skin.depthLum),
        shadowColor = HumanAnatomyPalette.ShortsShadow,
        rimHighlight = skin.isNearLayer,
        rimColor = Color.White.copy(alpha = 0.18f)
    )
    drawLine(
        color = Color.Black.copy(alpha = 0.36f),
        start = Offset(shortsEnd.x - thighNx * u * 0.152f, shortsEnd.y - thighNy * u * 0.152f),
        end = Offset(shortsEnd.x + thighNx * u * 0.158f, shortsEnd.y + thighNy * u * 0.158f),
        strokeWidth = 2.0.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Anatomical lower leg: anterior tibial shin vs gastrocnemius calf tapering to Achilles
    val sockTop = Offset(
        knee.x + (ankle.x - knee.x) * 0.77f,
        knee.y + (ankle.y - knee.y) * 0.77f
    )
    drawAnatomicalLimbSegment(
        path = path,
        start = knee,
        end = sockTop,
        frontStartR = u * 0.104f,
        frontMidR = u * 0.098f,
        frontEndR = u * 0.070f,
        frontMidRatio = 0.42f,
        backStartR = u * 0.108f,
        backMidR = u * 0.146f,
        backEndR = u * 0.072f,
        backMidRatio = 0.30f,
        frontSideSign = shinFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight
    )

    // Subtle gastrocnemius muscle shadow on calf belly
    val shinDx = ankle.x - knee.x
    val shinDy = ankle.y - knee.y
    val shinLen = sqrt(shinDx * shinDx + shinDy * shinDy).coerceAtLeast(1f)
    val shinNx = -shinDy / shinLen
    val shinNy = shinDx / shinLen
    val calfCenter = Offset(
        knee.x + shinDx * 0.28f - shinNx * shinFrontSign * u * 0.055f,
        knee.y + shinDy * 0.28f - shinNy * shinFrontSign * u * 0.055f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.shadow.copy(alpha = 0.24f), Color.Transparent),
            center = calfCenter,
            radius = u * 0.11f
        ),
        radius = u * 0.11f,
        center = calfCenter
    )

    // Realistic kneecap
    val patellaCenter = Offset(
        knee.x + shinNx * shinFrontSign * u * 0.025f * profileTurn,
        knee.y - u * 0.015f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.highlight.copy(alpha = 0.42f), skin.light.copy(alpha = 0.15f), Color.Transparent),
            center = patellaCenter,
            radius = u * 0.078f
        ),
        radius = u * 0.078f,
        center = patellaCenter
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.shadow.copy(alpha = 0.26f), Color.Transparent),
            center = Offset(patellaCenter.x, patellaCenter.y + u * 0.048f),
            radius = u * 0.052f
        ),
        radius = u * 0.052f,
        center = Offset(patellaCenter.x, patellaCenter.y + u * 0.048f)
    )

    // Athletic crew sock bridge with subtle top stripe
    drawAnatomicalLimbSegment(
        path = path,
        start = sockTop,
        end = ankle,
        frontStartR = u * 0.074f,
        frontMidR = u * 0.071f,
        frontEndR = u * 0.068f,
        frontMidRatio = 0.5f,
        backStartR = u * 0.076f,
        backMidR = u * 0.073f,
        backEndR = u * 0.070f,
        backMidRatio = 0.5f,
        frontSideSign = shinFrontSign,
        lightColor = HumanAnatomyPalette.SockWhite.scaleLum(skin.depthLum),
        midColor = HumanAnatomyPalette.SockShadow.scaleLum(skin.depthLum),
        shadowColor = HumanAnatomyPalette.SockShadow.scaleLum(skin.depthLum * 0.84f)
    )
    drawLine(
        color = shoeAccent.copy(alpha = 0.55f),
        start = Offset(sockTop.x - shinNx * u * 0.068f, sockTop.y - shinNy * u * 0.068f),
        end = Offset(sockTop.x + shinNx * u * 0.068f, sockTop.y + shinNy * u * 0.068f),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )

    if (isHighlighted) {
        drawCircle(
            color = highlightColor.copy(alpha = 0.82f),
            radius = u * 0.072f,
            center = knee,
            style = Stroke(width = 1.8.dp.toPx())
        )
    }

    drawPhotorealSneaker(
        path = path,
        ankle = ankle,
        toe = toe,
        unit = u,
        isNearLayer = skin.isNearLayer,
        isHighlighted = isHighlighted,
        shoeUpper = if (isHighlighted) highlightColor else HumanAnatomyPalette.SingletMid.scaleLum(skin.depthLum),
        accentTrim = shoeAccent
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
        drawAnatomicalLimbSegment(
            path = path,
            start = shoulder,
            end = elbow,
            frontStartR = u * 0.138f,
            frontMidR = u * 0.128f,
            frontEndR = u * 0.102f,
            frontMidRatio = 0.36f,
            backStartR = u * 0.130f,
            backMidR = u * 0.118f,
            backEndR = u * 0.098f,
            backMidRatio = 0.44f,
            frontSideSign = upperFrontSign,
            lightColor = highlightColor.copy(alpha = 0.24f),
            midColor = highlightColor.copy(alpha = 0.16f),
            shadowColor = highlightColor.copy(alpha = 0.08f)
        )
        drawAnatomicalLimbSegment(
            path = path,
            start = elbow,
            end = hand,
            frontStartR = u * 0.102f,
            frontMidR = u * 0.106f,
            frontEndR = u * 0.078f,
            frontMidRatio = 0.28f,
            backStartR = u * 0.098f,
            backMidR = u * 0.096f,
            backEndR = u * 0.074f,
            backMidRatio = 0.34f,
            frontSideSign = foreFrontSign,
            lightColor = highlightColor.copy(alpha = 0.24f),
            midColor = highlightColor.copy(alpha = 0.16f),
            shadowColor = highlightColor.copy(alpha = 0.08f)
        )
    }

    // Deltoid shoulder cap -> sculpted bicep / tricep -> elbow
    drawAnatomicalLimbSegment(
        path = path,
        start = shoulder,
        end = elbow,
        frontStartR = u * 0.116f,
        frontMidR = u * 0.102f,
        frontEndR = u * 0.076f,
        frontMidRatio = 0.36f,
        backStartR = u * 0.108f,
        backMidR = u * 0.094f,
        backEndR = u * 0.072f,
        backMidRatio = 0.45f,
        frontSideSign = upperFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.highlight.copy(alpha = 0.48f), skin.light.copy(alpha = 0.18f), Color.Transparent),
            center = Offset(shoulder.x + upperFrontSign * u * 0.02f, shoulder.y - u * 0.02f),
            radius = u * 0.11f
        ),
        radius = u * 0.11f,
        center = shoulder
    )

    // Forearm: proximal brachioradialis fullness tapering smoothly to slender anatomical wrist
    drawAnatomicalLimbSegment(
        path = path,
        start = elbow,
        end = hand,
        frontStartR = u * 0.076f,
        frontMidR = u * 0.086f,
        frontEndR = u * 0.049f,
        frontMidRatio = 0.26f,
        backStartR = u * 0.074f,
        backMidR = u * 0.078f,
        backEndR = u * 0.047f,
        backMidRatio = 0.32f,
        frontSideSign = foreFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.shadow.copy(alpha = 0.30f), Color.Transparent),
            center = elbow,
            radius = u * 0.055f
        ),
        radius = u * 0.055f,
        center = elbow
    )

    // Runner GPS sports watch on left wrist
    if (isLeftArm) {
        val fDx = hand.x - elbow.x
        val fDy = hand.y - elbow.y
        val fLen = sqrt(fDx * fDx + fDy * fDy).coerceAtLeast(1f)
        val fNx = -fDy / fLen
        val fNy = fDx / fLen
        val watchCenter = Offset(hand.x - (fDx / fLen) * u * 0.055f, hand.y - (fDy / fLen) * u * 0.055f)
        drawLine(
            color = HumanAnatomyPalette.WatchBandDark,
            start = Offset(watchCenter.x - fNx * u * 0.056f, watchCenter.y - fNy * u * 0.056f),
            end = Offset(watchCenter.x + fNx * u * 0.056f, watchCenter.y + fNy * u * 0.056f),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = HumanAnatomyPalette.WatchBezelDark,
            radius = u * 0.036f,
            center = watchCenter
        )
        drawCircle(
            color = HumanAnatomyPalette.WatchFaceDark,
            radius = u * 0.025f,
            center = watchCenter
        )
    }

    drawPhotorealHand(
        path = path,
        wrist = hand,
        elbow = elbow,
        unit = u,
        skinHi = skin.highlight,
        skinLight = skin.light,
        skinMid = skin.mid,
        skinShadow = skin.shadow,
        thumbSideSign = foreFrontSign,
        isHighlighted = isHighlighted,
        highlightColor = highlightColor
    )
}
