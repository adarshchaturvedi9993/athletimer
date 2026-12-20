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
    isLeftLeg: Boolean = false,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    if (unit <= 0.5f) return
    val u = unit * limbScale
    val skin = HumanAnatomyGeometry.computeLimbSkinPalette(limbDepth)
    val lateralSide = if (isLeftLeg) 1f else -1f
    val thighFrontSign = HumanAnatomyGeometry.computeLimbSideSign(hip, knee, facingSign, profileTurn, lateralSide)
    val shinFrontSign = HumanAnatomyGeometry.computeLimbSideSign(knee, ankle, facingSign, profileTurn, lateralSide)

    val tightsLight = blendColor(HumanAnatomyPalette.ShortsHighlight.scaleLum(skin.depthLum), lightPreset.keyTint, 0.14f)
    val tightsMid = HumanAnatomyPalette.ShortsMid.scaleLum(skin.depthLum)
    val tightsShadow = HumanAnatomyPalette.ShortsShadow.scaleLum(skin.depthLum)
    val tightsDeep = HumanAnatomyPalette.ShortsShadow.scaleLum(skin.depthLum * 0.70f)
    val tightsRim = if (isHighlighted) {
        highlightColor.copy(alpha = 0.48f)
    } else {
        blendColor(
            HumanAnatomyPalette.ShortsHighlight.scaleLum((skin.depthLum * 1.16f).coerceIn(0.86f, 1.22f)),
            lightPreset.rimTint,
            0.34f
        )
    }

    // 1. Sculpted Male Thigh in Fitted 3D Slate-Grey Compression Tights (hip -> knee)
    drawAnatomicalLimbSegment(
        path = path,
        start = hip,
        end = knee,
        frontStartR = u * 0.172f,
        frontMidR = u * 0.156f,
        frontEndR = u * 0.098f,
        frontMidRatio = 0.44f,
        backStartR = u * 0.164f,
        backMidR = u * 0.138f,
        backEndR = u * 0.094f,
        backMidRatio = 0.48f,
        frontSideSign = thighFrontSign,
        lightColor = tightsLight,
        midColor = tightsMid,
        shadowColor = tightsShadow,
        rimHighlight = skin.isNearLayer,
        rimColor = tightsRim,
        deepShadowColor = tightsDeep,
        subsurfaceColor = tightsMid.scaleLum(0.95f),
        lightPreset = lightPreset
    )

    val thighDx = knee.x - hip.x
    val thighDy = knee.y - hip.y
    val thighLen = sqrt(thighDx * thighDx + thighDy * thighDy).coerceAtLeast(1f)
    val thighNx = -thighDy / thighLen
    val thighNy = thighDx / thighLen
    val thighLightSign = if (thighNx * HumanAnatomyGeometry.STUDIO_LIGHT_X + thighNy * HumanAnatomyGeometry.STUDIO_LIGHT_Y >= 0f) 1f else -1f

    // Smooth organic quadriceps musculature (rectus femoris sweep + vastus medialis teardrop + IT-band shadow)
    val rectusCenter = Offset(
        hip.x + thighDx * 0.46f + thighNx * thighLightSign * u * 0.038f,
        hip.y + thighDy * 0.46f + thighNy * thighLightSign * u * 0.038f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(tightsLight.scaleLum(1.16f).copy(alpha = 0.30f), Color.Transparent),
            center = rectusCenter,
            radius = u * 0.155f
        ),
        radius = u * 0.155f,
        center = rectusCenter
    )
    val vmoCenter = Offset(
        hip.x + thighDx * 0.78f - thighNx * lateralSide * u * 0.030f,
        hip.y + thighDy * 0.78f - thighNy * lateralSide * u * 0.030f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(tightsLight.copy(alpha = 0.22f), Color.Transparent),
            center = vmoCenter,
            radius = u * 0.088f
        ),
        radius = u * 0.088f,
        center = vmoCenter
    )
    // Continuous subtle athletic flatlock seam along lateral thigh
    drawLine(
        brush = safeLinearBrush(
            colors = listOf(
                Color.Transparent,
                tightsDeep.copy(alpha = 0.34f),
                tightsDeep.copy(alpha = 0.28f),
                Color.Transparent
            ),
            start = hip,
            end = knee
        ),
        start = Offset(hip.x + thighNx * lateralSide * u * 0.105f, hip.y + thighNy * lateralSide * u * 0.105f),
        end = Offset(knee.x + thighNx * lateralSide * u * 0.072f, knee.y + thighNy * lateralSide * u * 0.072f),
        strokeWidth = (u * 0.008f).coerceAtLeast(0.6f),
        cap = StrokeCap.Round
    )

    // 2. Sculpted Male Lower Leg in Compression Tights (knee -> ankle cuff)
    val sockTop = Offset(
        knee.x + (ankle.x - knee.x) * 0.86f,
        knee.y + (ankle.y - knee.y) * 0.86f
    )
    drawAnatomicalLimbSegment(
        path = path,
        start = knee,
        end = sockTop,
        frontStartR = u * 0.098f,
        frontMidR = u * 0.092f,
        frontEndR = u * 0.062f,
        frontMidRatio = 0.40f,
        backStartR = u * 0.102f,
        backMidR = u * 0.140f,
        backEndR = u * 0.064f,
        backMidRatio = 0.28f,
        frontSideSign = shinFrontSign,
        lightColor = tightsLight,
        midColor = tightsMid,
        shadowColor = tightsShadow,
        rimHighlight = skin.isNearLayer,
        rimColor = tightsRim,
        deepShadowColor = tightsDeep,
        subsurfaceColor = tightsMid.scaleLum(0.94f),
        lightPreset = lightPreset
    )

    val shinDx = ankle.x - knee.x
    val shinDy = ankle.y - knee.y
    val shinLen = sqrt(shinDx * shinDx + shinDy * shinDy).coerceAtLeast(1f)
    val shinNx = -shinDy / shinLen
    val shinNy = shinDx / shinLen
    val shinLightSign = if (shinNx * HumanAnatomyGeometry.STUDIO_LIGHT_X + shinNy * HumanAnatomyGeometry.STUDIO_LIGHT_Y >= 0f) 1f else -1f

    // Realistic patella bone highlight + soft horizontal knee flexion creases + deep popliteal crease behind knee
    val patellaCenter = Offset(
        knee.x + shinNx * shinFrontSign * u * 0.028f,
        knee.y + shinNy * shinFrontSign * u * 0.028f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(tightsLight.scaleLum(1.18f).copy(alpha = 0.30f), Color.Transparent),
            center = patellaCenter,
            radius = u * 0.068f
        ),
        radius = u * 0.068f,
        center = patellaCenter
    )
    // Soft knee shadow creases (front & popliteal back)
    val poplitealC = Offset(
        knee.x - shinNx * shinFrontSign * u * 0.056f,
        knee.y - shinNy * shinFrontSign * u * 0.056f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(tightsDeep.copy(alpha = 0.36f), Color.Transparent),
            center = poplitealC,
            radius = u * 0.064f
        ),
        radius = u * 0.064f,
        center = poplitealC
    )
    listOf(-0.026f, 0.024f).forEach { off ->
        val cy = knee.y + u * off
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(Color.Transparent, tightsDeep.copy(alpha = 0.24f), Color.Transparent),
                start = Offset(knee.x - shinNx * u * 0.068f, cy),
                end = Offset(knee.x + shinNx * u * 0.068f, cy)
            ),
            start = Offset(knee.x - shinNx * u * 0.062f, cy),
            end = Offset(knee.x + shinNx * u * 0.062f, cy),
            strokeWidth = (u * 0.008f).coerceAtLeast(0.6f),
            cap = StrokeCap.Round
        )
    }

    // Twin gastrocnemius medial/lateral calf belly split & ankle malleolus bone bump
    val calfCenter = Offset(
        knee.x + shinDx * 0.30f + shinNx * shinLightSign * u * 0.028f,
        knee.y + shinDy * 0.30f + shinNy * shinLightSign * u * 0.028f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(tightsLight.copy(alpha = 0.30f), Color.Transparent),
            center = calfCenter,
            radius = u * 0.115f
        ),
        radius = u * 0.115f,
        center = calfCenter
    )
    // Subtle groove splitting twin calf heads
    drawLine(
        brush = safeLinearBrush(
            colors = listOf(Color.Transparent, tightsDeep.copy(alpha = 0.24f), Color.Transparent),
            start = Offset(knee.x + shinDx * 0.18f, knee.y + shinDy * 0.18f),
            end = Offset(knee.x + shinDx * 0.56f, knee.y + shinDy * 0.56f)
        ),
        start = Offset(knee.x + shinDx * 0.20f - shinNx * shinFrontSign * u * 0.028f, knee.y + shinDy * 0.20f - shinNy * shinFrontSign * u * 0.028f),
        end = Offset(knee.x + shinDx * 0.52f - shinNx * shinFrontSign * u * 0.016f, knee.y + shinDy * 0.52f - shinNy * shinFrontSign * u * 0.016f),
        strokeWidth = (u * 0.008f).coerceAtLeast(0.6f),
        cap = StrokeCap.Round
    )
    // Ankle malleolus highlight bump
    drawCircle(
        color = tightsLight.copy(alpha = 0.34f),
        radius = (u * 0.014f).coerceAtLeast(0.9f),
        center = Offset(sockTop.x + shinNx * lateralSide * u * 0.044f, sockTop.y + shinNy * lateralSide * u * 0.044f)
    )
    // Continuous flatlock seam continuing down calf to ankle cuff + elastane micro-sheen
    drawLine(
        brush = safeLinearBrush(
            colors = listOf(
                Color.Transparent,
                tightsDeep.copy(alpha = 0.30f),
                Color.Transparent
            ),
            start = knee,
            end = sockTop
        ),
        start = Offset(knee.x + shinNx * lateralSide * u * 0.072f, knee.y + shinNy * lateralSide * u * 0.072f),
        end = Offset(sockTop.x + shinNx * lateralSide * u * 0.048f, sockTop.y + shinNy * lateralSide * u * 0.048f),
        strokeWidth = (u * 0.007f).coerceAtLeast(0.55f),
        cap = StrokeCap.Round
    )

    // Subtle localized target-muscle glow on quad / calf when active in warm-up or cool-down
    if (isHighlighted) {
        val midThigh = Offset(hip.x + thighDx * 0.52f, hip.y + thighDy * 0.52f)
        val midCalf = Offset(knee.x + shinDx * 0.34f, knee.y + shinDy * 0.34f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(highlightColor.copy(alpha = 0.20f), Color.Transparent),
                center = midThigh,
                radius = u * 0.22f
            ),
            radius = u * 0.22f,
            center = midThigh
        )
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(highlightColor.copy(alpha = 0.20f), Color.Transparent),
                center = midCalf,
                radius = u * 0.19f
            ),
            radius = u * 0.19f,
            center = midCalf
        )
    }

    // 3. Low-Cut Dark Athletic Ankle Sock Collar with soft cuff occlusion
    drawAnatomicalLimbSegment(
        path = path,
        start = sockTop,
        end = ankle,
        frontStartR = u * 0.064f,
        frontMidR = u * 0.062f,
        frontEndR = u * 0.058f,
        frontMidRatio = 0.5f,
        backStartR = u * 0.066f,
        backMidR = u * 0.064f,
        backEndR = u * 0.060f,
        backMidRatio = 0.5f,
        frontSideSign = shinFrontSign,
        lightColor = HumanAnatomyPalette.SingletMid.scaleLum(skin.depthLum),
        midColor = HumanAnatomyPalette.SingletShadow.scaleLum(skin.depthLum),
        shadowColor = HumanAnatomyPalette.ShoeOutsoleDark,
        subsurfaceColor = HumanAnatomyPalette.SingletShadow
    )
    // Soft ambient occlusion band where tights hem meets sock collar
    drawLine(
        color = tightsDeep.copy(alpha = 0.55f),
        start = Offset(sockTop.x - shinNx * u * 0.060f, sockTop.y - shinNy * u * 0.060f),
        end = Offset(sockTop.x + shinNx * u * 0.060f, sockTop.y + shinNy * u * 0.060f),
        strokeWidth = (u * 0.012f).coerceAtLeast(0.8f),
        cap = StrokeCap.Round
    )

    // 4. Sculpted 3D Navy & Vibrant Orange Running Sneaker
    val resolvedShoeAccent = if (isHighlighted) {
        highlightColor
    } else if (shoeAccent.luminanceApprox() > 0.25f) {
        HumanAnatomyPalette.ShoeAccentOrange
    } else {
        HumanAnatomyPalette.ShoeAccentOrange
    }
    drawPhotorealSneaker(
        path = path,
        ankle = ankle,
        toe = toe,
        unit = u,
        isNearLayer = skin.isNearLayer,
        isHighlighted = isHighlighted,
        shoeUpper = HumanAnatomyPalette.SingletMid.scaleLum(skin.depthLum),
        accentTrim = resolvedShoeAccent,
        lightPreset = lightPreset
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
    isLeftArm: Boolean = false,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    if (unit <= 0.5f) return
    val u = unit * limbScale
    val skin = HumanAnatomyGeometry.computeLimbSkinPalette(limbDepth)
    val lateralSide = if (isLeftArm) 1f else -1f
    val upperFrontSign = HumanAnatomyGeometry.computeLimbSideSign(shoulder, elbow, facingSign, profileTurn, lateralSide)
    val foreFrontSign = HumanAnatomyGeometry.computeLimbSideSign(elbow, hand, facingSign, profileTurn, lateralSide)

    if (isHighlighted) {
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(highlightColor.copy(alpha = 0.16f), Color.Transparent),
                center = Offset((shoulder.x + elbow.x) * 0.5f, (shoulder.y + elbow.y) * 0.5f),
                radius = u * 0.16f
            ),
            radius = u * 0.16f,
            center = Offset((shoulder.x + elbow.x) * 0.5f, (shoulder.y + elbow.y) * 0.5f)
        )
    }

    // 1. Sculpted Male Deltoid Shoulder Cap -> Defined Bicep / Tricep -> Elbow
    drawAnatomicalLimbSegment(
        path = path,
        start = shoulder,
        end = elbow,
        frontStartR = u * 0.118f,
        frontMidR = u * 0.100f,
        frontEndR = u * 0.072f,
        frontMidRatio = 0.36f,
        backStartR = u * 0.108f,
        backMidR = u * 0.094f,
        backEndR = u * 0.068f,
        backMidRatio = 0.45f,
        frontSideSign = upperFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight,
        deepShadowColor = skin.deepShadow,
        subsurfaceColor = skin.subsurfaceWarm,
        lightPreset = lightPreset
    )

    val uDx = elbow.x - shoulder.x
    val uDy = elbow.y - shoulder.y
    val uLen = sqrt(uDx * uDx + uDy * uDy).coerceAtLeast(1f)
    val uNx = -uDy / uLen
    val uNy = uDx / uLen
    val uLightSign = if (uNx * HumanAnatomyGeometry.STUDIO_LIGHT_X + uNy * HumanAnatomyGeometry.STUDIO_LIGHT_Y >= 0f) 1f else -1f

    // Smooth rounded anterior/lateral deltoid cap + soft deltoid groove AO
    val deltCenter = Offset(
        shoulder.x + uDx * 0.12f + uNx * uLightSign * u * 0.036f,
        shoulder.y + uDy * 0.12f + uNy * uLightSign * u * 0.036f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.highlight.copy(alpha = 0.32f), Color.Transparent),
            center = deltCenter,
            radius = u * 0.118f
        ),
        radius = u * 0.118f,
        center = deltCenter
    )
    // Soft deltoid insertion shadow groove separating shoulder cap from bicep/tricep
    val deltGroove = Offset(shoulder.x + uDx * 0.36f, shoulder.y + uDy * 0.36f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.deepShadow.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(deltGroove.x - uNx * uLightSign * u * 0.034f, deltGroove.y - uNy * uLightSign * u * 0.034f),
            radius = u * 0.072f
        ),
        radius = u * 0.072f,
        center = Offset(deltGroove.x - uNx * uLightSign * u * 0.034f, deltGroove.y - uNy * uLightSign * u * 0.034f)
    )

    // 2. Muscular Male Forearm tapering cleanly into wrist
    drawAnatomicalLimbSegment(
        path = path,
        start = elbow,
        end = hand,
        frontStartR = u * 0.072f,
        frontMidR = u * 0.084f,
        frontEndR = u * 0.046f,
        frontMidRatio = 0.26f,
        backStartR = u * 0.068f,
        backMidR = u * 0.074f,
        backEndR = u * 0.044f,
        backMidRatio = 0.32f,
        frontSideSign = foreFrontSign,
        lightColor = skin.light,
        midColor = skin.mid,
        shadowColor = skin.shadow,
        rimHighlight = skin.isNearLayer,
        rimColor = skin.highlight,
        deepShadowColor = skin.deepShadow,
        subsurfaceColor = skin.subsurfaceWarm,
        lightPreset = lightPreset
    )

    val fDx = hand.x - elbow.x
    val fDy = hand.y - elbow.y
    val fLen = sqrt(fDx * fDx + fDy * fDy).coerceAtLeast(1f)
    val fx = fDx / fLen
    val fy = fDy / fLen
    val fNx = -fy
    val fNy = fx
    val fLightSign = if (fNx * HumanAnatomyGeometry.STUDIO_LIGHT_X + fNy * HumanAnatomyGeometry.STUDIO_LIGHT_Y >= 0f) 1f else -1f

    // Antecubital crease AO inside elbow + subtle olecranon bone highlight
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.deepShadow.copy(alpha = 0.26f), Color.Transparent),
            center = Offset(elbow.x + fNx * foreFrontSign * u * 0.024f, elbow.y + fNy * foreFrontSign * u * 0.024f),
            radius = u * 0.056f
        ),
        radius = u * 0.056f,
        center = Offset(elbow.x + fNx * foreFrontSign * u * 0.024f, elbow.y + fNy * foreFrontSign * u * 0.024f)
    )
    // Brachioradialis forearm swell highlight
    val foreBelly = Offset(
        elbow.x + fDx * 0.26f + fNx * fLightSign * u * 0.030f,
        elbow.y + fDy * 0.26f + fNy * fLightSign * u * 0.030f
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.highlight.copy(alpha = 0.24f), Color.Transparent),
            center = foreBelly,
            radius = u * 0.088f
        ),
        radius = u * 0.088f,
        center = foreBelly
    )
    // Subtle translucent forearm flexor vein hint + radial wrist bone highlight
    drawLine(
        brush = safeLinearBrush(
            colors = listOf(Color.Transparent, skin.deepShadow.copy(alpha = 0.14f), Color.Transparent),
            start = Offset(elbow.x + fDx * 0.22f, elbow.y + fDy * 0.22f),
            end = Offset(elbow.x + fDx * 0.72f, elbow.y + fDy * 0.72f)
        ),
        start = Offset(elbow.x + fDx * 0.22f + fNx * foreFrontSign * u * 0.018f, elbow.y + fDy * 0.22f + fNy * foreFrontSign * u * 0.018f),
        end = Offset(elbow.x + fDx * 0.72f + fNx * foreFrontSign * u * 0.012f, elbow.y + fDy * 0.72f + fNy * foreFrontSign * u * 0.012f),
        strokeWidth = (u * 0.008f).coerceAtLeast(0.55f),
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skin.highlight.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(hand.x - fx * u * 0.028f + fNx * lateralSide * u * 0.026f, hand.y - fy * u * 0.028f + fNy * lateralSide * u * 0.026f),
            radius = u * 0.032f
        ),
        radius = u * 0.032f,
        center = Offset(hand.x - fx * u * 0.028f + fNx * lateralSide * u * 0.026f, hand.y - fy * u * 0.028f + fNy * lateralSide * u * 0.026f)
    )

    // 3. Detailed 3D GPS Sports Watch on left wrist (chamfered titanium bezel, strap AO, curved glass glint)
    if (isLeftArm) {
        val watchCenter = Offset(hand.x - fx * u * 0.052f, hand.y - fy * u * 0.052f)
        val strapHalfW = u * 0.046f
        val strapHalfLen = u * 0.021f

        // Soft cast shadow beneath watch strap on skin
        drawLine(
            color = skin.deepShadow.copy(alpha = 0.42f),
            start = Offset(watchCenter.x - fNx * strapHalfW + fx * strapHalfLen * 1.15f, watchCenter.y - fNy * strapHalfW + fy * strapHalfLen * 1.15f),
            end = Offset(watchCenter.x + fNx * strapHalfW + fx * strapHalfLen * 1.15f, watchCenter.y + fNy * strapHalfW + fy * strapHalfLen * 1.15f),
            strokeWidth = (u * 0.012f).coerceAtLeast(0.8f),
            cap = StrokeCap.Round
        )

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

        // Chamfered titanium bezel ring
        drawCircle(
            brush = safeLinearBrush(
                colors = listOf(
                    HumanAnatomyPalette.WatchBezelDark.scaleLum(1.45f),
                    HumanAnatomyPalette.WatchBezelDark,
                    HumanAnatomyPalette.WatchBandDark
                ),
                start = Offset(watchCenter.x - u * 0.028f, watchCenter.y - u * 0.028f),
                end = Offset(watchCenter.x + u * 0.028f, watchCenter.y + u * 0.028f)
            ),
            radius = u * 0.033f,
            center = watchCenter
        )
        // Titanium digital crown button on side of bezel
        drawCircle(
            color = HumanAnatomyPalette.WatchBezelDark.scaleLum(1.65f),
            radius = (u * 0.009f).coerceAtLeast(0.8f),
            center = Offset(watchCenter.x + fNx * u * 0.033f, watchCenter.y + fNy * u * 0.033f)
        )
        drawCircle(
            color = HumanAnatomyPalette.WatchFaceDark,
            radius = u * 0.024f,
            center = watchCenter
        )
        // Live OLED pace arc + subtle heart-rate dot inside display
        drawCircle(
            color = highlightColor.copy(alpha = 0.25f),
            radius = u * 0.017f,
            center = watchCenter,
            style = Stroke(width = 0.85.dp.toPx())
        )
        drawArc(
            color = highlightColor.copy(alpha = 0.92f),
            startAngle = -90f,
            sweepAngle = 240f,
            useCenter = false,
            topLeft = Offset(watchCenter.x - u * 0.017f, watchCenter.y - u * 0.017f),
            size = androidx.compose.ui.geometry.Size(u * 0.034f, u * 0.034f),
            style = Stroke(width = 1.05.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = Color(0xFFFF6B4A),
            radius = (u * 0.0045f).coerceAtLeast(0.55f),
            center = Offset(watchCenter.x, watchCenter.y + u * 0.006f)
        )
        // Curved sapphire glass specular reflection glint
        drawLine(
            color = Color.White.copy(alpha = 0.56f),
            start = Offset(watchCenter.x - u * 0.012f, watchCenter.y - u * 0.010f),
            end = Offset(watchCenter.x - u * 0.002f, watchCenter.y - u * 0.016f),
            strokeWidth = (u * 0.006f).coerceAtLeast(0.6f),
            cap = StrokeCap.Round
        )
    }

    // 4. Sculpted 3D Hand & Fingers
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
        highlightColor = highlightColor,
        lightPreset = lightPreset
    )
}
