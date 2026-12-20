package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sqrt

internal fun safeLinearBrush(colors: List<Color>, start: Offset, end: Offset): Brush {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val distSq = dx * dx + dy * dy
    return if (!start.x.isFinite() || !start.y.isFinite() || !end.x.isFinite() || !end.y.isFinite() || distSq < 1f) {
        SolidColor(colors[1.coerceAtMost(colors.lastIndex)])
    } else {
        Brush.linearGradient(colors = colors, start = start, end = end)
    }
}

internal fun safeColorStopLinearBrush(
    colorStops: Array<Pair<Float, Color>>,
    start: Offset,
    end: Offset
): Brush {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val distSq = dx * dx + dy * dy
    return if (!start.x.isFinite() || !start.y.isFinite() || !end.x.isFinite() || !end.y.isFinite() || distSq < 1f) {
        SolidColor(colorStops[1.coerceAtMost(colorStops.lastIndex)].second)
    } else {
        Brush.linearGradient(colorStops = colorStops, start = start, end = end)
    }
}

internal fun safeVerticalBrush(colors: List<Color>, startY: Float, endY: Float): Brush {
    return if (!startY.isFinite() || !endY.isFinite() || abs(endY - startY) < 1f) {
        SolidColor(colors[1.coerceAtMost(colors.lastIndex)])
    } else {
        Brush.verticalGradient(colors = colors, startY = startY, endY = endY)
    }
}

internal fun safeRadialBrush(colors: List<Color>, center: Offset, radius: Float): Brush {
    return if (!center.x.isFinite() || !center.y.isFinite() || !radius.isFinite() || radius < 1f) {
        SolidColor(colors.first())
    } else {
        Brush.radialGradient(colors = colors, center = center, radius = radius)
    }
}

internal fun blendColor(base: Color, tint: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    val inv = 1f - t
    return Color(
        red = (base.red * inv + tint.red * t).coerceIn(0f, 1f),
        green = (base.green * inv + tint.green * t).coerceIn(0f, 1f),
        blue = (base.blue * inv + tint.blue * t).coerceIn(0f, 1f),
        alpha = base.alpha
    )
}

/**
 * Draws an anatomically sculpted, photorealistic human hand with smooth dermal shading,
 * thenar volume pad, soft wrist tendon highlights, articulated thumb, and four individually
 * tapered fingers with interdigital ambient occlusion, subtle knuckles, and matte nail catchlights.
 */
internal fun DrawScope.drawPhotorealHand(
    path: Path,
    wrist: Offset,
    elbow: Offset,
    unit: Float,
    skinHi: Color,
    skinLight: Color,
    skinMid: Color,
    skinShadow: Color,
    subsurfaceWarm: Color = skinMid,
    thumbSideSign: Float,
    isHighlighted: Boolean,
    highlightColor: Color,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    if (unit <= 0.5f) return
    val dx = wrist.x - elbow.x
    val dy = wrist.y - elbow.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val fx = dx / len
    val fy = dy / len
    val rx = -fy * thumbSideSign
    val ry = fx * thumbSideSign

    val handLen = unit * 0.138f
    val palmW = unit * 0.046f

    fun hPt(along: Float, across: Float): Offset = Offset(
        wrist.x + fx * handLen * along + rx * palmW * across,
        wrist.y + fy * handLen * along + ry * palmW * across
    )

    val lightStart = Offset(
        hPt(0.30f, 0.0f).x + HumanAnatomyGeometry.STUDIO_LIGHT_X * handLen * 0.50f,
        hPt(0.30f, 0.0f).y + HumanAnatomyGeometry.STUDIO_LIGHT_Y * handLen * 0.50f
    )
    val lightEnd = Offset(
        hPt(0.30f, 0.0f).x - HumanAnatomyGeometry.STUDIO_LIGHT_X * handLen * 0.50f,
        hPt(0.30f, 0.0f).y - HumanAnatomyGeometry.STUDIO_LIGHT_Y * handLen * 0.50f
    )
    val deepShadow = skinShadow.scaleLum(0.76f)
    val keyHi = blendColor(skinHi, lightPreset.keyTint, 0.18f)

    // 1. Palm Silhouette (organic rounded metacarpal taper)
    val wristThumb = hPt(0.01f, 0.72f)
    val thumbWeb = hPt(0.46f, 0.86f)
    val indexBase = hPt(0.62f, 0.82f)
    val knuckleApex = hPt(0.67f, 0.08f)
    val pinkyBase = hPt(0.54f, -0.82f)
    val palmOuter = hPt(0.28f, -0.88f)
    val wristOuter = hPt(0.01f, -0.68f)

    path.reset()
    path.moveTo(wristThumb.x, wristThumb.y)
    path.quadraticTo(hPt(0.26f, 1.04f).x, hPt(0.26f, 1.04f).y, thumbWeb.x, thumbWeb.y)
    path.quadraticTo(hPt(0.54f, 0.88f).x, hPt(0.54f, 0.88f).y, indexBase.x, indexBase.y)
    path.quadraticTo(knuckleApex.x, knuckleApex.y, pinkyBase.x, pinkyBase.y)
    path.quadraticTo(palmOuter.x, palmOuter.y, wristOuter.x, wristOuter.y)
    path.quadraticTo(hPt(-0.04f, 0.0f).x, hPt(-0.04f, 0.0f).y, wristThumb.x, wristThumb.y)
    path.close()

    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to skinHi,
                0.28f to skinLight,
                0.56f to skinMid,
                0.76f to subsurfaceWarm,
                1.00f to skinShadow
            ),
            start = lightStart,
            end = lightEnd
        )
    )

    // Smooth radial volume pad on thenar eminence & dorsal center (zero polygon edges)
    val thenarCenter = hPt(0.28f, 0.50f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(skinHi.copy(alpha = 0.28f), skinLight.copy(alpha = 0.10f), Color.Transparent),
            center = thenarCenter,
            radius = palmW * 0.72f
        ),
        radius = palmW * 0.72f,
        center = thenarCenter
    )
    // Soft palmar/hypothenar crease AO shadow
    val creaseCenter = hPt(0.36f, -0.18f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(deepShadow.copy(alpha = 0.20f), Color.Transparent),
            center = creaseCenter,
            radius = palmW * 0.56f
        ),
        radius = palmW * 0.56f,
        center = creaseCenter
    )

    // 2. Articulated Thumb (drawn separately with smooth cylindrical shading & web AO)
    val thumbRoot = hPt(0.20f, 0.80f)
    val thumbTip = hPt(0.66f, 1.32f)
    val thumbDx = thumbTip.x - thumbRoot.x
    val thumbDy = thumbTip.y - thumbRoot.y
    val thumbLen = sqrt(thumbDx * thumbDx + thumbDy * thumbDy).coerceAtLeast(1f)
    val tnx = -thumbDy / thumbLen
    val tny = thumbDx / thumbLen
    val thumbLightSign = if (tnx * HumanAnatomyGeometry.STUDIO_LIGHT_X + tny * HumanAnatomyGeometry.STUDIO_LIGHT_Y >= 0f) 1f else -1f
    val thumbR0 = palmW * 0.29f
    val thumbR1 = palmW * 0.19f
    val thumbMidPt = Offset(thumbRoot.x + thumbDx * 0.52f, thumbRoot.y + thumbDy * 0.52f)

    // Soft thumb-web ambient occlusion
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(deepShadow.copy(alpha = 0.30f), Color.Transparent),
            center = thumbWeb,
            radius = palmW * 0.36f
        ),
        radius = palmW * 0.36f,
        center = thumbWeb
    )

    path.reset()
    path.moveTo(thumbRoot.x + tnx * thumbR0, thumbRoot.y + tny * thumbR0)
    path.quadraticTo(
        thumbMidPt.x + tnx * thumbR0 * 0.94f,
        thumbMidPt.y + tny * thumbR0 * 0.94f,
        thumbTip.x + tnx * thumbR1,
        thumbTip.y + tny * thumbR1
    )
    path.quadraticTo(
        thumbTip.x + (thumbDx / thumbLen) * thumbR1 * 1.25f,
        thumbTip.y + (thumbDy / thumbLen) * thumbR1 * 1.25f,
        thumbTip.x - tnx * thumbR1,
        thumbTip.y - tny * thumbR1
    )
    path.quadraticTo(
        thumbMidPt.x - tnx * thumbR0 * 0.88f,
        thumbMidPt.y - tny * thumbR0 * 0.88f,
        thumbRoot.x - tnx * thumbR0,
        thumbRoot.y - tny * thumbR0
    )
    path.close()
    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to skinHi,
                0.34f to skinLight,
                0.62f to skinMid,
                0.80f to subsurfaceWarm,
                1.00f to skinShadow
            ),
            start = Offset(thumbMidPt.x + tnx * thumbLightSign * thumbR0, thumbMidPt.y + tny * thumbLightSign * thumbR0),
            end = Offset(thumbMidPt.x - tnx * thumbLightSign * thumbR0, thumbMidPt.y - tny * thumbLightSign * thumbR0)
        )
    )

    // 3. Soft wrist tendon highlights & subtle translucent dorsal vein hints leading toward metacarpals
    listOf(-0.22f, 0.16f, 0.44f).forEach { across ->
        drawLine(
            color = keyHi.copy(alpha = 0.24f),
            start = hPt(0.06f, across * 0.8f),
            end = hPt(0.50f, across * 1.05f),
            strokeWidth = (palmW * 0.11f).coerceAtLeast(0.6f),
            cap = StrokeCap.Round
        )
    }
    drawLine(
        color = deepShadow.copy(alpha = 0.12f),
        start = hPt(0.14f, -0.05f),
        end = hPt(0.46f, 0.28f),
        strokeWidth = (palmW * 0.06f).coerceAtLeast(0.45f),
        cap = StrokeCap.Round
    )
    // Crisp Fresnel rim edge tracing outer thumb/palm silhouette
    drawLine(
        brush = safeLinearBrush(
            colors = listOf(Color.Transparent, lightPreset.rimTint.copy(alpha = 0.34f), Color.Transparent),
            start = wristOuter,
            end = pinkyBase
        ),
        start = wristOuter,
        end = pinkyBase,
        strokeWidth = (palmW * 0.09f).coerceAtLeast(0.6f),
        cap = StrokeCap.Round
    )

    // 4. Individually Sculpted 3D Tapered Fingers (Pinky -> Ring -> Middle -> Index)
    data class FingerSpec(
        val baseAlong: Float,
        val tipAlong: Float,
        val baseAcross: Float,
        val tipAcross: Float,
        val r: Float,
        val shade: Float
    )
    val fingers = listOf(
        FingerSpec(0.55f, 0.87f, -0.68f, -0.78f, palmW * 0.165f, 0.85f),
        FingerSpec(0.59f, 1.01f, -0.25f, -0.32f, palmW * 0.185f, 0.93f),
        FingerSpec(0.61f, 1.09f, 0.19f, 0.16f, palmW * 0.195f, 1.00f),
        FingerSpec(0.59f, 1.00f, 0.62f, 0.65f, palmW * 0.188f, 0.97f)
    )

    fingers.forEachIndexed { idx, f ->
        val fStart = hPt(f.baseAlong, f.baseAcross)
        val fEnd = hPt(f.tipAlong, f.tipAcross)
        val fDx = fEnd.x - fStart.x
        val fDy = fEnd.y - fStart.y
        val fLen = sqrt(fDx * fDx + fDy * fDy).coerceAtLeast(1f)
        val fnx = -fDy / fLen
        val fny = fDx / fLen
        val fLightSign = if (fnx * HumanAnatomyGeometry.STUDIO_LIGHT_X + fny * HumanAnatomyGeometry.STUDIO_LIGHT_Y >= 0f) 1f else -1f

        val r0 = f.r
        val r1 = f.r * 0.72f
        val midPt = Offset(fStart.x + fDx * 0.50f, fStart.y + fDy * 0.50f)

        // Interdigital ambient occlusion crease between neighboring fingers
        if (idx > 0) {
            drawCircle(
                brush = safeRadialBrush(
                    colors = listOf(deepShadow.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(fStart.x - fnx * r0 * 0.95f, fStart.y - fny * r0 * 0.95f),
                    radius = r0 * 1.15f
                ),
                radius = r0 * 1.15f,
                center = Offset(fStart.x - fnx * r0 * 0.95f, fStart.y - fny * r0 * 0.95f)
            )
        }

        path.reset()
        path.moveTo(fStart.x + fnx * r0, fStart.y + fny * r0)
        path.quadraticTo(midPt.x + fnx * r0 * 0.88f, midPt.y + fny * r0 * 0.88f, fEnd.x + fnx * r1, fEnd.y + fny * r1)
        path.quadraticTo(
            fEnd.x + (fDx / fLen) * r1 * 1.25f,
            fEnd.y + (fDy / fLen) * r1 * 1.25f,
            fEnd.x - fnx * r1,
            fEnd.y - fny * r1
        )
        path.quadraticTo(midPt.x - fnx * r0 * 0.88f, midPt.y - fny * r0 * 0.88f, fStart.x - fnx * r0, fStart.y - fny * r0)
        path.close()

        drawPath(
            path = path,
            brush = safeColorStopLinearBrush(
                colorStops = arrayOf(
                    0.00f to skinHi.scaleLum(f.shade),
                    0.30f to skinLight.scaleLum(f.shade),
                    0.58f to skinMid.scaleLum(f.shade),
                    0.76f to subsurfaceWarm.scaleLum(f.shade),
                    1.00f to skinShadow.scaleLum(f.shade)
                ),
                start = Offset(midPt.x + fnx * fLightSign * r0, midPt.y + fny * fLightSign * r0),
                end = Offset(midPt.x - fnx * fLightSign * r0, midPt.y - fny * fLightSign * r0)
            )
        )

        // Knuckle catchlight & soft joint shade
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(skinHi.copy(alpha = 0.28f * f.shade), Color.Transparent),
                center = fStart,
                radius = r0 * 1.05f
            ),
            radius = r0 * 1.05f,
            center = fStart
        )
        // Subtle matte fingernail tip glint
        val nailCenter = Offset(fEnd.x - (fDx / fLen) * r1 * 0.35f, fEnd.y - (fDy / fLen) * r1 * 0.35f)
        drawCircle(
            color = skinHi.copy(alpha = 0.34f * f.shade),
            radius = (r1 * 0.56f).coerceAtLeast(0.55f),
            center = nailCenter
        )
    }

    // Subtle metacarpal knuckle highlight band across back of hand
    drawLine(
        color = skinHi.copy(alpha = 0.18f),
        start = hPt(0.58f, 0.58f),
        end = hPt(0.52f, -0.60f),
        strokeWidth = (palmW * 0.18f).coerceAtLeast(0.7f),
        cap = StrokeCap.Round
    )

    if (isHighlighted) {
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(highlightColor.copy(alpha = 0.22f), Color.Transparent),
                center = hPt(0.46f, 0.08f),
                radius = unit * 0.11f
            ),
            radius = unit * 0.11f,
            center = hPt(0.46f, 0.08f)
        )
    }
}

/**
 * Draws a smooth, photorealistic PBR-style volumetric 3D limb segment with seamless rounded
 * anatomical joint blending, softbox studio key light, dermal subsurface scattering (SSS)
 * terminator band, cool-neutral core shadow, Fresnel back-rim bounce, and organic belly volume glow.
 * Zero hard flat polygon cutouts.
 */
internal fun DrawScope.drawAnatomicalLimbSegment(
    path: Path,
    start: Offset,
    end: Offset,
    frontStartR: Float,
    frontMidR: Float,
    frontEndR: Float,
    frontMidRatio: Float,
    backStartR: Float,
    backMidR: Float,
    backEndR: Float,
    backMidRatio: Float,
    frontSideSign: Float,
    lightColor: Color,
    midColor: Color,
    shadowColor: Color,
    rimHighlight: Boolean = false,
    rimColor: Color = Color.White.copy(alpha = 0.35f),
    deepShadowColor: Color = shadowColor.scaleLum(0.84f),
    subsurfaceColor: Color = Color(0xFFA8593D).copy(alpha = midColor.alpha),
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val fx = dx / len
    val fy = dy / len
    val rawNx = -dy / len
    val rawNy = dx / len
    val nx = rawNx * frontSideSign
    val ny = rawNy * frontSideSign

    val fC1 = Offset(start.x + dx * (frontMidRatio * 0.52f), start.y + dy * (frontMidRatio * 0.52f))
    val fC2 = Offset(start.x + dx * (frontMidRatio + (1f - frontMidRatio) * 0.48f), start.y + dy * (frontMidRatio + (1f - frontMidRatio) * 0.48f))
    val bC1 = Offset(start.x + dx * (backMidRatio * 0.50f), start.y + dy * (backMidRatio * 0.50f))
    val bC2 = Offset(start.x + dx * (backMidRatio + (1f - backMidRatio) * 0.50f), start.y + dy * (backMidRatio + (1f - backMidRatio) * 0.50f))

    val sFront = Offset(start.x + nx * frontStartR, start.y + ny * frontStartR)
    val sBack = Offset(start.x - nx * backStartR, start.y - ny * backStartR)
    val eFront = Offset(end.x + nx * frontEndR, end.y + ny * frontEndR)
    val eBack = Offset(end.x - nx * backEndR, end.y - ny * backEndR)

    val startCapBulge = ((frontStartR + backStartR) * 0.5f) * 0.56f
    val endCapBulge = ((frontEndR + backEndR) * 0.5f) * 0.56f
    val startShift = (frontStartR - backStartR) * 0.5f
    val endShift = (frontEndR - backEndR) * 0.5f

    // Single seamless closed organic anatomical muscle capsule
    path.reset()
    path.moveTo(sFront.x, sFront.y)
    path.cubicTo(
        fC1.x + nx * frontMidR, fC1.y + ny * frontMidR,
        fC2.x + nx * (frontMidR * 0.90f), fC2.y + ny * (frontMidR * 0.90f),
        eFront.x, eFront.y
    )
    path.quadraticTo(
        end.x + nx * endShift + fx * endCapBulge * 1.42f,
        end.y + ny * endShift + fy * endCapBulge * 1.42f,
        eBack.x, eBack.y
    )
    path.cubicTo(
        bC2.x - nx * (backMidR * 0.88f), bC2.y - ny * (backMidR * 0.88f),
        bC1.x - nx * backMidR, bC1.y - ny * backMidR,
        sBack.x, sBack.y
    )
    path.quadraticTo(
        start.x + nx * startShift - fx * startCapBulge * 1.42f,
        start.y + ny * startShift - fy * startCapBulge * 1.42f,
        sFront.x, sFront.y
    )
    path.close()

    // Align 3D studio key-light direction consistently across the entire figure
    val lightDot = rawNx * HumanAnatomyGeometry.STUDIO_LIGHT_X + rawNy * HumanAnatomyGeometry.STUDIO_LIGHT_Y
    val lightSign = if (lightDot >= 0f) 1f else -1f
    val lx = rawNx * lightSign
    val ly = rawNy * lightSign

    val midPt = Offset(start.x + dx * 0.45f, start.y + dy * 0.45f)
    val maxR = maxOf(frontStartR, frontMidR, backStartR, backMidR)
    val presetKeyColor = blendColor(lightColor, lightPreset.keyTint, 0.18f)
    val keyRim = if (rimHighlight) blendColor(rimColor, lightPreset.keyTint, 0.22f) else presetKeyColor
    val backRimEdge = blendColor(midColor, lightPreset.rimTint, 0.56f)
    val warmFloorBounce = blendColor(
        midColor.scaleLum(0.92f),
        lightPreset.floorTint,
        0.24f
    )

    // Smooth 8-stop PBR cylindrical shader:
    // soft key Fresnel edge -> broad softbox key light -> diffuse midtone -> warm SSS terminator -> core shadow -> deep shadow -> soft ambient rim bounce
    val crossBrush = safeColorStopLinearBrush(
        colorStops = arrayOf(
            0.00f to keyRim,
            0.14f to presetKeyColor,
            0.34f to midColor.scaleLum(1.07f),
            0.52f to midColor,
            0.66f to subsurfaceColor,
            0.78f to shadowColor,
            0.90f to deepShadowColor,
            0.96f to warmFloorBounce,
            1.00f to backRimEdge
        ),
        start = Offset(midPt.x + lx * maxR * 1.05f, midPt.y + ly * maxR * 1.05f),
        end = Offset(midPt.x - lx * maxR * 1.05f, midPt.y - ly * maxR * 1.05f)
    )
    drawPath(path = path, brush = crossBrush)

    // Subtle dark silhouette separator + crisp Fresnel backlight rim along shadow edge for true 3D pop
    if (maxR > 2.0f && len > 5f) {
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(Color.Transparent, deepShadowColor.copy(alpha = 0.28f), Color.Transparent),
                start = start,
                end = end
            ),
            start = Offset(start.x - lx * (frontStartR * 0.86f), start.y - ly * (frontStartR * 0.86f)),
            end = Offset(end.x - lx * (frontEndR * 0.86f), end.y - ly * (frontEndR * 0.86f)),
            strokeWidth = (maxR * 0.16f).coerceAtLeast(0.7f),
            cap = StrokeCap.Round
        )
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(Color.Transparent, lightPreset.rimTint.copy(alpha = if (rimHighlight) 0.44f else 0.26f), Color.Transparent),
                start = start,
                end = end
            ),
            start = Offset(start.x - lx * (frontStartR * 0.94f), start.y - ly * (frontStartR * 0.94f)),
            end = Offset(end.x - lx * (frontEndR * 0.94f), end.y - ly * (frontEndR * 0.94f)),
            strokeWidth = (maxR * 0.11f).coerceAtLeast(0.6f),
            cap = StrokeCap.Round
        )
    }

    // Smooth softbox volumetric muscle-belly sheen (feathered radial glow — zero hard polygon edges!)
    if (maxR > 2.0f && len > 5f) {
        val bellyOffset = (frontMidRatio * 0.55f + 0.16f).coerceIn(0.24f, 0.62f)
        val bellyCenter = Offset(
            start.x + dx * bellyOffset + lx * maxR * 0.34f,
            start.y + dy * bellyOffset + ly * maxR * 0.34f
        )
        val bellyRadius = (maxR * 1.35f).coerceAtLeast(1.5f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    keyRim.copy(alpha = if (rimHighlight) 0.24f else 0.16f),
                    lightColor.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = bellyCenter,
                radius = bellyRadius
            ),
            radius = bellyRadius,
            center = bellyCenter
        )

        // Subtle axial core-shadow depth gradient inside the capsule edge for true roundness
        val coreCenter = Offset(
            midPt.x - lx * maxR * 0.58f,
            midPt.y - ly * maxR * 0.58f
        )
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(
                    Color.Transparent,
                    deepShadowColor.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                start = start,
                end = end
            ),
            start = Offset(start.x - lx * (frontStartR * 0.45f), start.y - ly * (frontStartR * 0.45f)),
            end = Offset(end.x - lx * (frontEndR * 0.45f), end.y - ly * (frontEndR * 0.45f)),
            strokeWidth = (maxR * 0.38f).coerceAtLeast(0.8f),
            cap = StrokeCap.Round
        )

        // Feathered specular softbox ridge line along the lit cylinder curve
        drawLine(
            brush = safeLinearBrush(
                colors = listOf(
                    Color.Transparent,
                    keyRim.copy(alpha = if (rimHighlight) 0.26f else 0.16f),
                    Color.Transparent
                ),
                start = start,
                end = end
            ),
            start = Offset(start.x + lx * (frontStartR * 0.36f), start.y + ly * (frontStartR * 0.36f)),
            end = Offset(end.x + lx * (frontEndR * 0.36f), end.y + ly * (frontEndR * 0.36f)),
            strokeWidth = (maxR * 0.28f).coerceAtLeast(0.7f),
            cap = StrokeCap.Round
        )
        // Tiny reference to coreCenter avoided via clean usage above (subtle rounded crease anchor)
        if (rimHighlight && len > maxR * 3.5f) {
            drawCircle(
                brush = safeRadialBrush(
                    colors = listOf(deepShadowColor.copy(alpha = 0.10f), Color.Transparent),
                    center = coreCenter,
                    radius = maxR * 0.90f
                ),
                radius = maxR * 0.90f,
                center = coreCenter
            )
        }
    }
}

internal fun DrawScope.drawOrganicMuscleSegment(
    path: Path,
    start: Offset,
    end: Offset,
    startR: Float,
    midR: Float,
    endR: Float,
    midRatio: Float,
    lightColor: Color,
    midColor: Color,
    shadowColor: Color,
    rimHighlight: Boolean = false,
    rimColor: Color = Color.White.copy(alpha = 0.35f)
) {
    drawAnatomicalLimbSegment(
        path = path,
        start = start,
        end = end,
        frontStartR = startR,
        frontMidR = midR,
        frontEndR = endR,
        frontMidRatio = midRatio,
        backStartR = startR,
        backMidR = midR * 0.94f,
        backEndR = endR,
        backMidRatio = midRatio,
        frontSideSign = -1f,
        lightColor = lightColor,
        midColor = midColor,
        shadowColor = shadowColor,
        rimHighlight = rimHighlight,
        rimColor = rimColor,
        subsurfaceColor = midColor
    )
}
