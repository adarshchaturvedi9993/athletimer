package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawPhotorealHead(
    path: Path,
    pose: HumanAvatarPose,
    unit: Float,
    blinkFactor: Float,
    headbandColor: Color,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    if (unit <= 0.5f) return
    val u = unit * pose.headScale
    val keySkinHi = blendColor(HumanAnatomyPalette.SkinHighlight, lightPreset.keyTint, 0.22f)
    val rimSkinEdge = blendColor(HumanAnatomyPalette.SkinHighlight, lightPreset.rimTint, 0.52f)
    val neckBase = pose.neckBase
    val head = pose.headCenter
    val angle = pose.headAngleRad
    val facing = pose.facingSign
    val turn = pose.profileTurn
    val forwardX = pose.forwardCamX
    val forwardZ = pose.forwardCamZ

    // 1. Muscular adult male neck with smooth PBR studio lighting & SCM tendon definition
    val headR = u * 0.168f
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

    drawAnatomicalLimbSegment(
        path = path,
        start = neckBase,
        end = Offset(head.x, head.y + u * 0.03f),
        frontStartR = u * 0.084f,
        frontMidR = u * 0.070f,
        frontEndR = u * 0.064f,
        frontMidRatio = 0.44f,
        backStartR = u * 0.088f,
        backMidR = u * 0.074f,
        backEndR = u * 0.066f,
        backMidRatio = 0.48f,
        frontSideSign = facing,
        lightColor = HumanAnatomyPalette.SkinLight,
        midColor = HumanAnatomyPalette.SkinMid,
        shadowColor = HumanAnatomyPalette.SkinShadow,
        rimHighlight = true,
        rimColor = keySkinHi,
        deepShadowColor = HumanAnatomyPalette.SkinDeepShadow,
        subsurfaceColor = HumanAnatomyPalette.SkinWarm,
        lightPreset = lightPreset
    )

    // Soft sternocleidomastoid (SCM) bands & subtle Adam's apple on front/3-quarter view
    if (!pose.isBackView) {
        val notchCenter = Offset(neckBase.x + forwardX * u * 0.016f, neckBase.y + u * 0.012f)
        listOf(-1f, 1f).forEach { side ->
            val scmTop = Offset(head.x + ux * side * u * 0.056f, head.y + u * 0.10f)
            drawLine(
                brush = safeLinearBrush(
                    colors = listOf(
                        Color.Transparent,
                        HumanAnatomyPalette.SkinHighlight.copy(alpha = if (side < 0f) 0.24f else 0.10f),
                        Color.Transparent
                    ),
                    start = scmTop,
                    end = notchCenter
                ),
                start = scmTop,
                end = notchCenter,
                strokeWidth = (u * 0.015f).coerceAtLeast(0.8f),
                cap = StrokeCap.Round
            )
        }
        // Subtle Adam's apple highlight + hollow shadow directly beneath
        val adamsY = (head.y + neckBase.y) * 0.5f + u * 0.055f
        val adamsX = (head.x + neckBase.x) * 0.5f + forwardX * u * 0.018f
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(adamsX, adamsY),
                radius = u * 0.024f
            ),
            radius = u * 0.024f,
            center = Offset(adamsX, adamsY)
        )
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(adamsX, adamsY + u * 0.018f),
                radius = u * 0.022f
            ),
            radius = u * 0.022f,
            center = Offset(adamsX, adamsY + u * 0.018f)
        )
    }

    // Feathered soft mandible cast shadow onto upper neck (zero hard trapezoid edges!)
    val jawShadowCenter = Offset(head.x + u * 0.012f, head.y + u * 0.132f)
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinDeepShadow.copy(alpha = 0.52f),
                HumanAnatomyPalette.SkinShadow.copy(alpha = 0.26f),
                Color.Transparent
            ),
            center = jawShadowCenter,
            radius = u * 0.110f
        ),
        topLeft = Offset(jawShadowCenter.x - u * 0.105f, jawShadowCenter.y - u * 0.058f),
        size = Size(u * 0.210f, u * 0.116f)
    )

    if (pose.isBackView) {
        drawBackViewMaleHead(path, head, headR, ::headPt, lightPreset)
        return
    }

    // 2. Organic Adult Male Cranium, Cheekbones & Chiseled Mandible Silhouette
    val widthTrim = 1f - turn * 0.13f
    val profileEdgeFactor = ((turn - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val templeL = headPt(-0.85f * widthTrim, -0.34f)
    val templeR = headPt(0.85f * widthTrim, -0.34f)
    val topHead = headPt(-forwardX * 0.03f, -1.03f)
    val cheekBack = headPt(-facing * (0.81f * widthTrim), 0.22f)
    val cheekFront = headPt(facing * (0.85f * widthTrim + profileEdgeFactor * 0.09f), 0.14f)
    val gonialBack = headPt(-facing * (0.69f * widthTrim), 0.60f)
    val gonialFront = headPt(facing * (0.69f * widthTrim + profileEdgeFactor * 0.05f), 0.62f)
    val chinL = headPt(forwardX * 0.26f - facing * 0.16f, 0.99f)
    val chinR = headPt(forwardX * 0.32f + facing * (0.18f + profileEdgeFactor * 0.05f), 0.99f)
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

    // Base smooth multi-stop directional studio gradient across cranium
    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.SkinHighlight,
                0.24f to HumanAnatomyPalette.SkinLight,
                0.48f to HumanAnatomyPalette.SkinMid,
                0.66f to HumanAnatomyPalette.SkinWarm,
                0.85f to HumanAnatomyPalette.SkinShadow,
                1.00f to HumanAnatomyPalette.SkinDeepShadow
            ),
            start = headPt(-0.82f * widthTrim, -0.56f),
            end = headPt(0.86f * widthTrim, 0.72f)
        )
    )

    // Smooth spherical & facial-plane radial shading (ZERO hard polygonal cutouts!)
    // Forehead softbox highlight
    val foreheadLightC = headPt(-0.20f * widthTrim, -0.44f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.36f),
                HumanAnatomyPalette.SkinLight.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = foreheadLightC,
            radius = headR * 0.56f
        ),
        radius = headR * 0.56f,
        center = foreheadLightC
    )

    // Temple soft falloff shadows
    listOf(-0.68f * widthTrim, 0.68f * widthTrim).forEach { tx ->
        val tc = headPt(tx, -0.34f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(
                    HumanAnatomyPalette.SkinShadow.copy(alpha = if (tx < 0f) 0.16f else 0.34f),
                    Color.Transparent
                ),
                center = tc,
                radius = headR * 0.36f
            ),
            radius = headR * 0.36f,
            center = tc
        )
    }

    // Cheekbone warm bounce & soft sub-malar hollows for true adult male bone structure
    val leftCheekC = headPt(-0.36f * widthTrim + forwardX * 0.14f, 0.18f)
    val rightCheekC = headPt(0.36f * widthTrim + forwardX * 0.14f, 0.18f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinHighlight.copy(alpha = 0.24f), HumanAnatomyPalette.SkinWarm.copy(alpha = 0.10f), Color.Transparent),
            center = leftCheekC,
            radius = headR * 0.38f
        ),
        radius = headR * 0.38f,
        center = leftCheekC
    )
    // Rembrandt cheek triangle fill light on shadow cheek for classic portrait cinematography
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(keySkinHi.copy(alpha = 0.20f), HumanAnatomyPalette.SkinWarm.copy(alpha = 0.14f), Color.Transparent),
            center = headPt(0.32f * widthTrim + forwardX * 0.14f, 0.10f),
            radius = headR * 0.26f
        ),
        radius = headR * 0.26f,
        center = headPt(0.32f * widthTrim + forwardX * 0.14f, 0.10f)
    )
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinWarm.copy(alpha = 0.22f), Color.Transparent),
            center = rightCheekC,
            radius = headR * 0.34f
        ),
        radius = headR * 0.34f,
        center = rightCheekC
    )
    // Sub-malar cheek hollows (below cheekbones)
    listOf(-0.48f * widthTrim to 0.16f, 0.48f * widthTrim to 0.34f).forEach { (cx, alpha) ->
        val hollowC = headPt(cx + forwardX * 0.10f, 0.42f)
        drawCircle(
            brush = safeRadialBrush(
                colors = listOf(HumanAnatomyPalette.SkinShadow.copy(alpha = alpha), Color.Transparent),
                center = hollowC,
                radius = headR * 0.34f
            ),
            radius = headR * 0.34f,
            center = hollowC
        )
    }

    // Subtle softbox chin fullness catchlight
    val chinGlowC = headPt(forwardX * 0.28f - 0.04f, 0.80f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.SkinLight.copy(alpha = 0.24f), Color.Transparent),
            center = chinGlowC,
            radius = headR * 0.28f
        ),
        radius = headR * 0.28f,
        center = chinGlowC
    )

    // Smoothly feathered 5-o'clock jaw/chin/upper-lip stubble shadow wash (ZERO polka dots!)
    val stubbleCenter = headPt(forwardX * 0.30f, 0.68f)
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.StubbleTone.copy(alpha = 0.24f),
                HumanAnatomyPalette.StubbleTone.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = stubbleCenter,
            radius = headR * 0.56f
        ),
        topLeft = Offset(stubbleCenter.x - headR * 0.54f * widthTrim, stubbleCenter.y - headR * 0.34f),
        size = Size(headR * 1.08f * widthTrim, headR * 0.68f)
    )
    // Gentle upper-lip stubble band
    val lipStubbleC = headPt(forwardX * 0.42f, 0.41f)
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.StubbleTone.copy(alpha = 0.18f), Color.Transparent),
            center = lipStubbleC,
            radius = headR * 0.26f
        ),
        topLeft = Offset(lipStubbleC.x - headR * 0.24f * widthTrim, lipStubbleC.y - headR * 0.09f),
        size = Size(headR * 0.48f * widthTrim, headR * 0.18f)
    )

    // Vivid Fresnel studio rim backlight tracing back jaw/cheek/ear silhouette
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(
                rimSkinEdge.copy(alpha = 0.36f),
                headbandColor.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = gonialBack,
            radius = headR * 0.32f
        ),
        radius = headR * 0.32f,
        center = gonialBack
    )
    drawLine(
        brush = safeLinearBrush(
            colors = listOf(Color.Transparent, rimSkinEdge.copy(alpha = 0.54f), Color.Transparent),
            start = cheekBack,
            end = gonialBack
        ),
        start = cheekBack,
        end = gonialBack,
        strokeWidth = (headR * 0.036f).coerceAtLeast(0.8f),
        cap = StrokeCap.Round
    )

    // 3. Sculpted Anatomical Ears
    val cosYaw = forwardZ.coerceIn(0f, 1f)
    if (turn > 0.22f) {
        val earX = -facing * (0.64f * turn + 0.14f)
        drawRealisticEar(
            earCenter = headPt(earX, 0.07f),
            headR = headR,
            scaleW = 1.0f,
            scaleH = 1.0f,
            facing = facing,
            lightPreset = lightPreset
        )
    } else {
        listOf(-0.86f * widthTrim, 0.86f * widthTrim).forEach { sideX ->
            drawRealisticEar(
                earCenter = headPt(sideX, 0.07f),
                headR = headR,
                scaleW = 0.80f,
                scaleH = 0.88f,
                facing = if (sideX >= 0f) 1f else -1f,
                lightPreset = lightPreset
            )
        }
    }

    // 4. Deep-set Lifelike Male Eyes, Feathered Brows, Sculpted Smooth Nose, Natural Mouth
    drawRealisticEyesAndBrows(
        path = path,
        headR = headR,
        forwardX = forwardX,
        cosYaw = cosYaw,
        blinkFactor = blinkFactor,
        headPt = ::headPt,
        lightPreset = lightPreset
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

    // 5. Short Sculpted 3D Athletic Male Hair & Softly Feathered Fade
    drawMaleTexturedHairAndFade(
        path = path,
        headR = headR,
        forwardX = forwardX,
        facing = facing,
        turn = turn,
        widthTrim = widthTrim,
        headPt = ::headPt,
        lightPreset = lightPreset
    )
}

private fun DrawScope.drawBackViewMaleHead(
    path: Path,
    head: Offset,
    headR: Float,
    headPt: (Float, Float) -> Offset,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO
) {
    listOf(-0.85f, 0.85f).forEach { sideX ->
        drawRealisticEar(
            earCenter = headPt(sideX, 0.07f),
            headR = headR,
            scaleW = 0.86f,
            scaleH = 0.94f,
            facing = if (sideX >= 0f) 1f else -1f,
            lightPreset = lightPreset
        )
    }

    // Lower occipital skull & nape skin base with smooth left-to-right PBR shading
    drawOval(
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.SkinHighlight,
                0.26f to HumanAnatomyPalette.SkinLight,
                0.56f to HumanAnatomyPalette.SkinMid,
                0.76f to HumanAnatomyPalette.SkinWarm,
                1.00f to HumanAnatomyPalette.SkinDeepShadow
            ),
            start = headPt(-0.82f, 0.1f),
            end = headPt(0.82f, 0.4f)
        ),
        topLeft = Offset(head.x - headR * 0.84f, head.y - headR * 0.92f),
        size = Size(headR * 1.68f, headR * 1.88f)
    )

    // Soft nape fade shadow blending hairline seamlessly into neck skin
    val napeFadeC = headPt(0f, 0.36f)
    drawOval(
        brush = safeRadialBrush(
            colors = listOf(
                HumanAnatomyPalette.HairBase.copy(alpha = 0.42f),
                HumanAnatomyPalette.HairMid.copy(alpha = 0.18f),
                Color.Transparent
            ),
            center = napeFadeC,
            radius = headR * 0.72f
        ),
        topLeft = Offset(napeFadeC.x - headR * 0.72f, napeFadeC.y - headR * 0.32f),
        size = Size(headR * 1.44f, headR * 0.64f)
    )

    // Clean sculpted 3D male short athletic fade hair cap (back view)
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
        headPt(0.42f, 0.36f).x, headPt(0.42f, 0.36f).y,
        headPt(0f, 0.40f).x, headPt(0f, 0.40f).y
    )
    path.quadraticTo(
        headPt(-0.42f, 0.36f).x, headPt(-0.42f, 0.36f).y,
        headPt(-0.78f, 0.14f).x, headPt(-0.78f, 0.14f).y
    )
    path.close()
    drawPath(
        path = path,
        brush = safeColorStopLinearBrush(
            colorStops = arrayOf(
                0.00f to HumanAnatomyPalette.HairSheen,
                0.30f to HumanAnatomyPalette.HairMid,
                0.65f to HumanAnatomyPalette.HairBase,
                1.00f to HumanAnatomyPalette.HairShadow
            ),
            start = headPt(-0.70f, -0.92f),
            end = headPt(0.75f, 0.35f)
        )
    )
    // Soft upper crown sheen highlight following skull curve
    val backSheenC = headPt(-0.24f, -0.64f)
    drawCircle(
        brush = safeRadialBrush(
            colors = listOf(HumanAnatomyPalette.HairSheen.copy(alpha = 0.44f), Color.Transparent),
            center = backSheenC,
            radius = headR * 0.56f
        ),
        radius = headR * 0.56f,
        center = backSheenC
    )
}
