package com.luckydev.athletimer.ui.components

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Natural human skin with warm subsurface undertones & studio athletic apparel palette
private val SkinHighlight = Color(0xFFFCE3CE)
private val SkinLight = Color(0xFFF0C1A0)
private val SkinMid = Color(0xFFD69570)
private val SkinWarm = Color(0xFFC47F60)
private val SkinShadow = Color(0xFF985B41)
private val SkinDeepShadow = Color(0xFF6B3C2B)

private val HairBase = Color(0xFF1E1515)
private val HairMid = Color(0xFF2D2120)
private val HairSheen = Color(0xFF4A3936)
private val EyeIris = Color(0xFF4B3022)
private val LipUpper = Color(0xFFA75D53)
private val LipLower = Color(0xFFC4796D)

private val SingletHighlight = Color(0xFFAF253E)
private val SingletMid = Color(0xFF7B1225)
private val SingletShadow = Color(0xFF410712)
private val ShortsHighlight = Color(0xFF392D36)
private val ShortsMid = Color(0xFF221A20)
private val ShortsShadow = Color(0xFF120D11)
private val SockWhite = Color(0xFFF3ECE2)
private val SockShadow = Color(0xFFC2B7AB)

internal fun DrawScope.drawStudioEnvironment(
    path: Path,
    cx: Float,
    groundY: Float,
    unit: Float,
    activeGlow: Color,
    guideColor: Color,
    pose: HumanAvatarPose
) {
    // 1. Deep studio wall & overhead softbox spotlight cone
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.14f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.24f)
            ),
            startY = 0f,
            endY = size.height
        )
    )

    // Top studio key-light beam shifting subtly with camera orbit
    val lightShiftX = -pose.forwardCamX * unit * 0.24f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.15f),
                activeGlow.copy(alpha = 0.17f),
                SingletMid.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = Offset(cx + lightShiftX + unit * 0.16f, groundY - unit * 1.55f),
            radius = unit * 2.55f
        ),
        radius = unit * 2.55f,
        center = Offset(cx + lightShiftX + unit * 0.16f, groundY - unit * 1.55f)
    )

    // Studio horizon baseboard line
    val horizonY = groundY - unit * 0.22f
    drawLine(
        color = guideColor.copy(alpha = 0.26f),
        start = Offset(0f, horizonY),
        end = Offset(size.width, horizonY),
        strokeWidth = 1.2.dp.toPx()
    )

    // Perspective rubberized track floor below horizon
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                guideColor.copy(alpha = 0.13f),
                Color.Black.copy(alpha = 0.20f)
            ),
            startY = horizonY,
            endY = size.height
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(size.width, (size.height - horizonY).coerceAtLeast(0f))
    )

    // 360° Turntable ring on the gym floor centered beneath athlete
    val ringW = unit * 2.08f
    val ringH = unit * 0.34f
    drawOval(
        color = guideColor.copy(alpha = 0.28f),
        topLeft = Offset(cx - ringW * 0.5f, groundY - ringH * 0.42f),
        size = Size(ringW, ringH),
        style = Stroke(width = 1.4.dp.toPx())
    )
    val yawRad = pose.cameraYawDeg * (PI / 180.0)
    val tickX = cx + (ringW * 0.5f * sin(-yawRad)).toFloat()
    val tickY = groundY + (ringH * 0.08f) + (ringH * 0.5f * cos(-yawRad)).toFloat() * 0.45f
    drawCircle(
        color = activeGlow.copy(alpha = 0.72f),
        radius = 3.dp.toPx(),
        center = Offset(tickX, tickY)
    )

    // 3D Projected Floor Mat (if floor/lunge exercise) or crisp horizon track stripe
    val mat = pose.floorMatCorners
    if (mat.size == 4) {
        path.reset()
        path.moveTo(mat[0].x, mat[0].y)
        path.lineTo(mat[1].x, mat[1].y)
        path.lineTo(mat[2].x, mat[2].y)
        path.lineTo(mat[3].x, mat[3].y)
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    SingletShadow.copy(alpha = 0.85f),
                    ShortsShadow.copy(alpha = 0.94f)
                )
            )
        )
        drawPath(
            path = path,
            color = activeGlow.copy(alpha = 0.45f),
            style = Stroke(width = 1.5.dp.toPx())
        )
    } else {
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    guideColor.copy(alpha = 0.82f),
                    guideColor.copy(alpha = 0.82f),
                    Color.Transparent
                ),
                startX = size.width * 0.06f,
                endX = size.width * 0.94f
            ),
            start = Offset(size.width * 0.06f, groundY),
            end = Offset(size.width * 0.94f, groundY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawFloorReflection(
    pose: HumanAvatarPose,
    groundY: Float,
    unit: Float
) {
    fun reflectY(y: Float): Float = groundY + (groundY - y) * 0.40f
    val refAlpha = 0.11f
    listOf(
        Triple(pose.leftKnee, pose.leftAnkle, pose.leftToe),
        Triple(pose.rightKnee, pose.rightAnkle, pose.rightToe)
    ).forEach { (knee, ankle, toe) ->
        if (ankle.y > groundY - unit * 0.45f) {
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(SkinShadow.copy(alpha = refAlpha), Color.Transparent),
                    startY = groundY,
                    endY = reflectY(knee.y).coerceAtLeast(groundY + 4f)
                ),
                start = Offset(ankle.x, reflectY(ankle.y)),
                end = Offset(knee.x, reflectY(knee.y)),
                strokeWidth = unit * 0.15f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SingletMid.copy(alpha = refAlpha * 1.15f),
                start = Offset(ankle.x, reflectY(ankle.y)),
                end = Offset(toe.x, reflectY(toe.y)),
                strokeWidth = unit * 0.10f,
                cap = StrokeCap.Round
            )
        }
    }
}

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
    val depthLum = (0.88f + limbDepth * 0.13f).coerceIn(0.74f, 1.04f)
    val isNearLayer = limbDepth >= 0f
    val skinHi = SkinHighlight.scaleLum(depthLum)
    val skinLight = SkinLight.scaleLum(depthLum)
    val skinMid = SkinMid.scaleLum(depthLum)
    val skinShadow = SkinShadow.scaleLum(depthLum)

    // Determine which side of the leg normal corresponds to the anatomical front (quad/shin)
    // vs anatomical back (hamstring/calf) given 360-degree camera orbit.
    val lateralSide = if (isLeftLeg) 1f else -1f
    val thighFrontSign = computeLimbSideSign(hip, knee, facingSign, profileTurn, lateralSide)
    val shinFrontSign = computeLimbSideSign(knee, ankle, facingSign, profileTurn, lateralSide)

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
        lightColor = skinLight,
        midColor = skinMid,
        shadowColor = skinShadow,
        rimHighlight = isNearLayer,
        rimColor = skinHi
    )

    // Subtle vastus medialis / quad separation shadow above knee
    val thighDx = knee.x - hip.x
    val thighDy = knee.y - hip.y
    val thighLen = sqrt(thighDx * thighDx + thighDy * thighDy).coerceAtLeast(1f)
    val thighNx = -thighDy / thighLen
    val thighNy = thighDx / thighLen
    drawLine(
        color = skinShadow.copy(alpha = 0.24f),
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
        lightColor = if (isHighlighted) highlightColor.copy(alpha = 0.86f) else ShortsHighlight.scaleLum(depthLum),
        midColor = ShortsMid.scaleLum(depthLum),
        shadowColor = ShortsShadow,
        rimHighlight = isNearLayer,
        rimColor = Color.White.copy(alpha = 0.18f)
    )
    // Shorts hem band
    drawLine(
        color = Color.Black.copy(alpha = 0.36f),
        start = Offset(shortsEnd.x - thighNx * u * 0.152f, shortsEnd.y - thighNy * u * 0.152f),
        end = Offset(shortsEnd.x + thighNx * u * 0.158f, shortsEnd.y + thighNy * u * 0.158f),
        strokeWidth = 2.0.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Anatomical lower leg: straight anterior tibial shin vs sculpted high gastrocnemius calf tapering to Achilles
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
        lightColor = skinLight,
        midColor = skinMid,
        shadowColor = skinShadow,
        rimHighlight = isNearLayer,
        rimColor = skinHi
    )

    // Subtle gastrocnemius muscle shadow on calf belly
    val shinDx = ankle.x - knee.x
    val shinDy = ankle.y - knee.y
    val shinLen = sqrt(shinDx * shinDx + shinDy * shinDy).coerceAtLeast(1f)
    val shinNx = -shinDy / shinLen
    val shinNy = shinDx / shinLen
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skinShadow.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(
                knee.x + shinDx * 0.28f - shinNx * shinFrontSign * u * 0.055f,
                knee.y + shinDy * 0.28f - shinNy * shinFrontSign * u * 0.055f
            ),
            radius = u * 0.11f
        ),
        radius = u * 0.11f,
        center = Offset(
            knee.x + shinDx * 0.28f - shinNx * shinFrontSign * u * 0.055f,
            knee.y + shinDy * 0.28f - shinNy * shinFrontSign * u * 0.055f
        )
    )

    // Realistic kneecap (patella light + infrapatellar tendon crescent shadow)
    val patellaCenter = Offset(
        knee.x + shinNx * shinFrontSign * u * 0.025f * profileTurn,
        knee.y - u * 0.015f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skinHi.copy(alpha = 0.42f), skinLight.copy(alpha = 0.15f), Color.Transparent),
            center = patellaCenter,
            radius = u * 0.078f
        ),
        radius = u * 0.078f,
        center = patellaCenter
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skinShadow.copy(alpha = 0.26f), Color.Transparent),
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
        lightColor = SockWhite.scaleLum(depthLum),
        midColor = SockShadow.scaleLum(depthLum),
        shadowColor = SockShadow.scaleLum(depthLum * 0.84f)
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
        isNearLayer = isNearLayer,
        isHighlighted = isHighlighted,
        shoeUpper = if (isHighlighted) highlightColor else SingletMid.scaleLum(depthLum),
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
    val depthLum = (0.88f + limbDepth * 0.13f).coerceIn(0.74f, 1.04f)
    val isNearLayer = limbDepth >= 0f
    val skinHi = SkinHighlight.scaleLum(depthLum)
    val skinLight = SkinLight.scaleLum(depthLum)
    val skinMid = SkinMid.scaleLum(depthLum)
    val skinShadow = SkinShadow.scaleLum(depthLum)

    val lateralSide = if (isLeftArm) 1f else -1f
    val upperFrontSign = computeLimbSideSign(shoulder, elbow, facingSign, profileTurn, lateralSide)
    val foreFrontSign = computeLimbSideSign(elbow, hand, facingSign, profileTurn, lateralSide)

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
        lightColor = skinLight,
        midColor = skinMid,
        shadowColor = skinShadow,
        rimHighlight = isNearLayer,
        rimColor = skinHi
    )

    // Rounded deltoid muscle cap highlight
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skinHi.copy(alpha = 0.48f), skinLight.copy(alpha = 0.18f), Color.Transparent),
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
        lightColor = skinLight,
        midColor = skinMid,
        shadowColor = skinShadow,
        rimHighlight = isNearLayer,
        rimColor = skinHi
    )

    // Subtle elbow joint shading
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skinShadow.copy(alpha = 0.30f), Color.Transparent),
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
            color = Color(0xFF1A181B),
            start = Offset(watchCenter.x - fNx * u * 0.056f, watchCenter.y - fNy * u * 0.056f),
            end = Offset(watchCenter.x + fNx * u * 0.056f, watchCenter.y + fNy * u * 0.056f),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFF2D2B30),
            radius = u * 0.036f,
            center = watchCenter
        )
        drawCircle(
            color = Color(0xFF14181D),
            radius = u * 0.025f,
            center = watchCenter
        )
    }

    drawPhotorealHand(
        path = path,
        wrist = hand,
        elbow = elbow,
        unit = u,
        skinHi = skinHi,
        skinLight = skinLight,
        skinMid = skinMid,
        skinShadow = skinShadow,
        thumbSideSign = foreFrontSign,
        isHighlighted = isHighlighted,
        highlightColor = highlightColor
    )
}

private fun DrawScope.drawPhotorealHand(
    path: Path,
    wrist: Offset,
    elbow: Offset,
    unit: Float,
    skinHi: Color,
    skinLight: Color,
    skinMid: Color,
    skinShadow: Color,
    thumbSideSign: Float,
    isHighlighted: Boolean,
    highlightColor: Color
) {
    val dx = wrist.x - elbow.x
    val dy = wrist.y - elbow.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val fx = dx / len
    val fy = dy / len
    val rx = -fy * thumbSideSign
    val ry = fx * thumbSideSign

    val handLen = unit * 0.132f
    val palmW = unit * 0.044f

    fun hPt(along: Float, across: Float): Offset = Offset(
        wrist.x + fx * handLen * along + rx * palmW * across,
        wrist.y + fy * handLen * along + ry * palmW * across
    )

    // Natural articulated palm + sculpted thumb + tapered four-finger silhouette
    val wristThumb = hPt(0.02f, 0.72f)
    val thumbKnuckle = hPt(0.32f, 1.32f)
    val thumbTip = hPt(0.56f, 1.48f)
    val thumbWeb = hPt(0.48f, 0.92f)
    val indexBase = hPt(0.64f, 0.88f)
    val indexTip = hPt(0.98f, 0.70f)
    val middleTip = hPt(1.06f, 0.14f)
    val pinkyTip = hPt(0.84f, -0.78f)
    val palmOuter = hPt(0.42f, -0.92f)
    val wristOuter = hPt(0.02f, -0.70f)

    path.reset()
    path.moveTo(wristThumb.x, wristThumb.y)
    path.quadraticTo(thumbKnuckle.x, thumbKnuckle.y, thumbTip.x, thumbTip.y)
    path.quadraticTo(thumbWeb.x, thumbWeb.y, indexBase.x, indexBase.y)
    path.cubicTo(
        indexTip.x, indexTip.y,
        middleTip.x, middleTip.y,
        pinkyTip.x, pinkyTip.y
    )
    path.quadraticTo(palmOuter.x, palmOuter.y, wristOuter.x, wristOuter.y)
    path.close()

    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(skinHi, skinLight, skinMid, skinShadow),
            center = hPt(0.42f, 0.15f),
            radius = handLen * 1.15f
        )
    )

    // Delicate finger crease & knuckle modeling so hand looks articulated, not a flat mitten
    drawLine(
        color = skinShadow.copy(alpha = 0.28f),
        start = hPt(0.60f, 0.56f),
        end = hPt(0.92f, 0.40f),
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = skinShadow.copy(alpha = 0.26f),
        start = hPt(0.62f, 0.04f),
        end = hPt(0.95f, -0.10f),
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = skinShadow.copy(alpha = 0.22f),
        start = hPt(0.58f, -0.42f),
        end = hPt(0.82f, -0.48f),
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )

    if (isHighlighted) {
        drawCircle(
            color = highlightColor.copy(alpha = 0.85f),
            radius = unit * 0.095f,
            center = hPt(0.46f, 0.08f),
            style = Stroke(width = 1.9.dp.toPx())
        )
    }
}

internal fun DrawScope.drawPhotorealTorso(
    path: Path,
    pose: HumanAvatarPose,
    unit: Float,
    trimColor: Color
) {
    val u = unit * pose.torsoScale
    val turn = pose.profileTurn
    val facing = pose.facingSign
    val dx = pose.neckBase.x - pose.pelvisCenter.x
    val dy = pose.neckBase.y - pose.pelvisCenter.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len

    // Anatomical Bezier torso widths modulated smoothly by 360° camera angle
    val widthScale = (1f - turn * 0.35f).coerceIn(0.62f, 1f)
    val chestW = u * 0.238f * widthScale
    val waistW = u * 0.156f * widthScale
    val pelvisW = u * 0.186f * widthScale

    val frontShift = facing * u * 0.030f * turn
    val chest = Offset(pose.chestCenter.x + frontShift, pose.chestCenter.y)
    val mid = Offset(pose.spineMid.x + frontShift * 0.38f, pose.spineMid.y)

    // Projected shoulder span (ensures clean silhouette even at full 90° side profile)
    val leftDot = (pose.leftShoulder.x - pose.neckBase.x) * nx + (pose.leftShoulder.y - pose.neckBase.y) * ny
    val rawMinusN = if (leftDot <= 0f) pose.leftShoulder else pose.rightShoulder
    val rawPlusN = if (leftDot <= 0f) pose.rightShoulder else pose.leftShoulder
    val minSideChest = u * 0.132f
    val shoulderMinusN = Offset(
        if (abs(rawMinusN.x - pose.neckBase.x) < minSideChest) pose.neckBase.x - nx * minSideChest else rawMinusN.x,
        rawMinusN.y
    )
    val shoulderPlusN = Offset(
        if (abs(rawPlusN.x - pose.neckBase.x) < minSideChest) pose.neckBase.x + nx * minSideChest else rawPlusN.x,
        rawPlusN.y
    )

    // 1. Trapezius + upper-shoulder skin base so shoulders flow organically into neck & arms
    path.reset()
    path.moveTo(shoulderMinusN.x, shoulderMinusN.y + u * 0.04f)
    path.quadraticTo(
        pose.neckBase.x - nx * u * 0.115f, pose.neckBase.y - u * 0.03f,
        pose.neckBase.x, pose.neckBase.y - u * 0.035f
    )
    path.quadraticTo(
        pose.neckBase.x + nx * u * 0.115f, pose.neckBase.y - u * 0.03f,
        shoulderPlusN.x, shoulderPlusN.y + u * 0.04f
    )
    path.lineTo(chest.x + nx * chestW * 0.85f, chest.y + ny * chestW * 0.85f)
    path.lineTo(chest.x - nx * chestW * 0.85f, chest.y - ny * chestW * 0.85f)
    path.close()
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(SkinShadow, SkinMid, SkinLight, SkinMid),
            start = shoulderMinusN,
            end = shoulderPlusN
        )
    )

    // 2. Sculpted Athletic Singlet / Tank Top over ribcage & waist (curved armholes & neckline)
    val strapInnerOffset = u * 0.104f * widthScale
    val strapOuterOffset = u * 0.172f * widthScale
    val armpitMinus = Offset(
        chest.x - nx * chestW * 0.96f,
        chest.y - ny * chestW * 0.96f - u * 0.03f
    )
    val armpitPlus = Offset(
        chest.x + nx * chestW * 0.96f,
        chest.y + ny * chestW * 0.96f - u * 0.03f
    )
    val strapMinusOuter = Offset(pose.neckBase.x - nx * strapOuterOffset, pose.neckBase.y + u * 0.01f)
    val strapMinusInner = Offset(pose.neckBase.x - nx * strapInnerOffset, pose.neckBase.y + u * 0.005f)
    val strapPlusInner = Offset(pose.neckBase.x + nx * strapInnerOffset, pose.neckBase.y + u * 0.005f)
    val strapPlusOuter = Offset(pose.neckBase.x + nx * strapOuterOffset, pose.neckBase.y + u * 0.01f)

    path.reset()
    path.moveTo(strapMinusInner.x, strapMinusInner.y)
    path.lineTo(strapMinusOuter.x, strapMinusOuter.y)
    path.quadraticTo(
        (strapMinusOuter.x + armpitMinus.x) * 0.5f - nx * u * 0.01f,
        (strapMinusOuter.y + armpitMinus.y) * 0.5f + u * 0.03f,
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
        (strapPlusOuter.x + armpitPlus.x) * 0.5f + nx * u * 0.01f,
        (strapPlusOuter.y + armpitPlus.y) * 0.5f + u * 0.03f,
        strapPlusOuter.x, strapPlusOuter.y
    )
    path.lineTo(strapPlusInner.x, strapPlusInner.y)
    path.quadraticTo(
        pose.neckBase.x + frontShift * 0.4f,
        pose.neckBase.y + if (pose.isBackView) u * 0.145f else u * 0.110f,
        strapMinusInner.x, strapMinusInner.y
    )
    path.close()

    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(SingletShadow, SingletMid, SingletHighlight, SingletMid),
            start = Offset(chest.x - nx * chestW, chest.y - ny * chestW),
            end = Offset(chest.x + nx * chestW, chest.y + ny * chestW)
        )
    )

    if (pose.isBackView) {
        // Back View: Racerback scapula shading & natural spine groove
        drawLine(
            color = SkinShadow.copy(alpha = 0.44f),
            start = pose.neckBase,
            end = Offset(pose.neckBase.x, pose.neckBase.y + u * 0.12f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.Black.copy(alpha = 0.22f),
            start = Offset(chest.x, chest.y - u * 0.05f),
            end = Offset(pose.pelvisCenter.x, pose.pelvisCenter.y - u * 0.04f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    } else {
        // Front / 3/4 View: Clavicle bone light & sternal notch shading + subtle pectoral contour
        val clavY = pose.neckBase.y + u * 0.038f
        drawLine(
            color = SkinHighlight.copy(alpha = 0.48f),
            start = Offset(pose.neckBase.x - nx * u * 0.025f, clavY + u * 0.010f),
            end = Offset(pose.neckBase.x - nx * u * 0.10f, clavY - u * 0.008f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = SkinHighlight.copy(alpha = 0.48f),
            start = Offset(pose.neckBase.x + nx * u * 0.025f, clavY + u * 0.010f),
            end = Offset(pose.neckBase.x + nx * u * 0.10f, clavY - u * 0.008f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SkinShadow.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(pose.neckBase.x, pose.neckBase.y + u * 0.048f),
                radius = u * 0.042f
            ),
            radius = u * 0.042f,
            center = Offset(pose.neckBase.x, pose.neckBase.y + u * 0.048f)
        )

        // Subtle athletic diagonal accent trim on singlet
        drawLine(
            color = trimColor.copy(alpha = 0.78f),
            start = Offset(pose.neckBase.x + nx * chestW * 0.32f, pose.neckBase.y + u * 0.11f),
            end = Offset(pose.pelvisCenter.x - nx * waistW * 0.42f, pose.pelvisCenter.y - u * 0.04f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 3. Unified Pelvis / Compression Shorts Bridge (eliminates mannequin gaps at hips)
    val waistLeft = Offset(pose.pelvisCenter.x - nx * pelvisW, pose.pelvisCenter.y - ny * pelvisW - u * 0.035f)
    val waistRight = Offset(pose.pelvisCenter.x + nx * pelvisW, pose.pelvisCenter.y + ny * pelvisW - u * 0.035f)
    val pelvisDrop = u * 0.145f
    val crotchCenter = Offset(pose.pelvisCenter.x - dx / len * pelvisDrop * 0.85f, pose.pelvisCenter.y - dy / len * pelvisDrop * 0.85f)
    val hipOuterL = Offset(pose.leftHip.x + (pose.leftHip.x - pose.pelvisCenter.x) * 0.85f, pose.leftHip.y + u * 0.06f)
    val hipOuterR = Offset(pose.rightHip.x + (pose.rightHip.x - pose.pelvisCenter.x) * 0.85f, pose.rightHip.y + u * 0.06f)

    path.reset()
    path.moveTo(waistLeft.x, waistLeft.y)
    path.lineTo(waistRight.x, waistRight.y)
    path.quadraticTo(
        pose.pelvisCenter.x + nx * (pelvisW * 1.12f), pose.pelvisCenter.y + u * 0.06f,
        if (leftDot <= 0f) hipOuterR.x else hipOuterL.x,
        if (leftDot <= 0f) hipOuterR.y else hipOuterL.y
    )
    path.lineTo(crotchCenter.x, crotchCenter.y)
    path.lineTo(
        if (leftDot <= 0f) hipOuterL.x else hipOuterR.x,
        if (leftDot <= 0f) hipOuterL.y else hipOuterR.y
    )
    path.quadraticTo(
        pose.pelvisCenter.x - nx * (pelvisW * 1.12f), pose.pelvisCenter.y + u * 0.06f,
        waistLeft.x, waistLeft.y
    )
    path.close()
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(ShortsShadow, ShortsMid, ShortsHighlight, ShortsMid),
            start = waistLeft,
            end = waistRight
        )
    )

    // Performance elastic waistband
    drawLine(
        color = ShortsHighlight,
        start = waistLeft,
        end = waistRight,
        strokeWidth = 4.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = trimColor.copy(alpha = 0.85f),
        start = Offset(waistLeft.x, waistLeft.y - u * 0.012f),
        end = Offset(waistRight.x, waistRight.y - u * 0.012f),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Subtle breathing ribcage expansion highlight
    pose.breathingProgress?.let { b ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.09f + b * 0.09f), Color.Transparent),
                center = chest,
                radius = chestW * 1.15f
            ),
            radius = chestW * 1.15f,
            center = chest
        )
    }
}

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
        lightColor = SkinLight,
        midColor = SkinMid,
        shadowColor = SkinShadow,
        rimHighlight = true,
        rimColor = SkinHighlight
    )

    // Subtle throat / SCM neck tendon shadow on front & 3/4 views
    if (!pose.isBackView) {
        drawLine(
            color = SkinShadow.copy(alpha = 0.34f),
            start = Offset(head.x - facing * u * 0.036f, head.y + u * 0.12f),
            end = Offset(neckBase.x, neckBase.y + u * 0.03f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Adult athletic head proportion (~1:7 body ratio)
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
        // BACK VIEW (100°..260°): ears with concha depth, sculpted cranium & textured nape hair
        val leftEar = headPt(-0.92f, 0.10f)
        val rightEar = headPt(0.92f, 0.10f)
        listOf(leftEar, rightEar).forEach { ear ->
            drawOval(
                color = SkinMid,
                topLeft = Offset(ear.x - headR * 0.11f, ear.y - headR * 0.21f),
                size = Size(headR * 0.22f, headR * 0.42f)
            )
            drawOval(
                color = SkinDeepShadow.copy(alpha = 0.36f),
                topLeft = Offset(ear.x - headR * 0.055f, ear.y - headR * 0.11f),
                size = Size(headR * 0.11f, headR * 0.22f)
            )
        }

        // Back-of-head cranium & nape base
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(SkinMid, SkinShadow, SkinDeepShadow),
                center = headPt(0f, 0.45f),
                radius = headR * 1.15f
            ),
            topLeft = Offset(head.x - headR * 0.88f, head.y - headR * 0.96f),
            size = Size(headR * 1.76f, headR * 1.90f)
        )

        // Textured athletic hair crown tapering cleanly into nape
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
                colors = listOf(HairSheen, HairMid, HairBase, Color(0xFF140D0E)),
                center = headPt(0f, -0.36f),
                radius = headR * 1.25f
            )
        )

        // Subtle hair sheen contour
        drawLine(
            color = HairSheen.copy(alpha = 0.50f),
            start = headPt(-0.45f, -0.68f),
            end = headPt(0.45f, -0.68f),
            strokeWidth = 2.0.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Sleek sweatband around back of head
        drawLine(
            color = headbandColor,
            start = headPt(-0.89f, -0.36f),
            end = headPt(0.89f, -0.36f),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round
        )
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
            colors = listOf(SkinHighlight, SkinLight, SkinMid, SkinShadow),
            center = headPt(forwardX * 0.32f, -0.22f),
            radius = headR * 1.45f
        )
    )

    // Subtle warm cheek flush + under-jaw sculpting shadow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(SkinWarm.copy(alpha = 0.28f), Color.Transparent),
            center = headPt(forwardX * 0.44f, 0.22f),
            radius = headR * 0.42f
        ),
        radius = headR * 0.42f,
        center = headPt(forwardX * 0.44f, 0.22f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(SkinShadow.copy(alpha = 0.36f), Color.Transparent),
            center = headPt(-facing * 0.22f, 0.88f),
            radius = headR * 0.56f
        ),
        radius = headR * 0.56f,
        center = headPt(-facing * 0.22f, 0.88f)
    )

    // Anatomical Ears (helix & concha detail)
    if (turn > 0.20f) {
        val earCenter = headPt(-facing * 0.74f * turn.coerceAtLeast(0.45f), 0.12f)
        drawOval(
            color = SkinMid,
            topLeft = Offset(earCenter.x - headR * 0.12f, earCenter.y - headR * 0.20f),
            size = Size(headR * 0.24f, headR * 0.40f)
        )
        drawOval(
            color = SkinDeepShadow.copy(alpha = 0.42f),
            topLeft = Offset(earCenter.x - headR * 0.06f, earCenter.y - headR * 0.11f),
            size = Size(headR * 0.12f, headR * 0.22f)
        )
    } else {
        listOf(-0.88f, 0.88f).forEach { sideX ->
            val earCenter = headPt(sideX, 0.10f)
            drawOval(
                color = SkinMid,
                topLeft = Offset(earCenter.x - headR * 0.095f, earCenter.y - headR * 0.17f),
                size = Size(headR * 0.19f, headR * 0.34f)
            )
            drawOval(
                color = SkinShadow.copy(alpha = 0.38f),
                topLeft = Offset(earCenter.x - headR * 0.045f, earCenter.y - headR * 0.09f),
                size = Size(headR * 0.09f, headR * 0.18f)
            )
        }
    }

    // Softly Sculpted Nose: subtle bridge highlight + delicate underside shadow + nostril hint (no wireframe hook)
    val noseBridgeTop = headPt(forwardX * 0.48f, -0.05f)
    val noseTip = headPt(forwardX * 0.86f + facing * 0.08f * forwardZ.coerceAtLeast(0f), 0.20f)
    val noseBase = headPt(forwardX * 0.58f, 0.29f)
    drawLine(
        color = SkinHighlight.copy(alpha = 0.55f),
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
        color = SkinShadow.copy(alpha = 0.62f),
        style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
    )
    // Nostril subtle shading dot
    drawCircle(
        color = SkinDeepShadow.copy(alpha = 0.32f),
        radius = headR * 0.036f,
        center = headPt(forwardX * 0.62f, 0.26f)
    )

    // Realistic Almond Eyes + Tapered Eyebrows + Upper Lid Crease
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

        // Soft eye socket shading
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SkinShadow.copy(alpha = 0.22f), Color.Transparent),
                center = headPt(ex, -0.09f),
                radius = headR * 0.19f
            ),
            radius = headR * 0.19f,
            center = headPt(ex, -0.09f)
        )

        // Arched natural eyebrow
        val browStart = headPt(ex - 0.16f * scaleX, -0.20f)
        val browPeak = headPt(ex + 0.02f * scaleX, -0.24f)
        val browEnd = headPt(ex + 0.16f * scaleX, -0.19f)
        path.reset()
        path.moveTo(browStart.x, browStart.y)
        path.quadraticTo(browPeak.x, browPeak.y, browEnd.x, browEnd.y)
        drawPath(
            path = path,
            color = HairBase.copy(alpha = 0.90f),
            style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
        )

        if (eyeOpenScale > 0.2f) {
            // Almond eye sclera
            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 1.45f, eyeC.x + eyeRx, eyeC.y)
            path.quadraticTo(eyeC.x, eyeC.y + eyeRy * 1.35f, eyeC.x - eyeRx, eyeC.y)
            path.close()
            drawPath(path = path, color = Color(0xFFF6EFEA))

            // Iris, pupil & subtle catchlight
            val irisC = Offset(eyeC.x + forwardX * eyeRx * 0.16f, eyeC.y)
            val irisR = (eyeRx * 0.50f).coerceAtMost(eyeRy * 1.08f)
            drawCircle(color = EyeIris, radius = irisR, center = irisC)
            drawCircle(color = Color(0xFF140D0B), radius = irisR * 0.50f, center = irisC)
            drawCircle(
                color = Color.White.copy(alpha = 0.88f),
                radius = irisR * 0.22f,
                center = Offset(irisC.x - irisR * 0.26f, irisC.y - irisR * 0.26f)
            )

            // Upper lash line / lid definition
            path.reset()
            path.moveTo(eyeC.x - eyeRx, eyeC.y + eyeRy * 0.1f)
            path.quadraticTo(eyeC.x, eyeC.y - eyeRy * 1.45f, eyeC.x + eyeRx, eyeC.y + eyeRy * 0.1f)
            drawPath(
                path = path,
                color = HairBase.copy(alpha = 0.72f),
                style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
            )
        } else {
            drawLine(
                color = SkinDeepShadow.copy(alpha = 0.85f),
                start = Offset(eyeC.x - eyeRx, eyeC.y),
                end = Offset(eyeC.x + eyeRx, eyeC.y),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // Natural Two-Tone Lips + Subtle Philtrum & Chin Cleft Shading
    val mouthCenter = headPt(forwardX * 0.44f, 0.54f)
    val mouthHalf = headR * (0.20f - turn * 0.05f)
    val mLeft = Offset(mouthCenter.x - ux * mouthHalf, mouthCenter.y - uy * mouthHalf)
    val mRight = Offset(mouthCenter.x + ux * mouthHalf, mouthCenter.y + uy * mouthHalf)

    // Upper lip Cupid's bow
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
    drawPath(path = path, color = LipUpper.copy(alpha = 0.90f))

    // Lower lip fullness
    path.reset()
    path.moveTo(mLeft.x + ux * mouthHalf * 0.12f, mLeft.y + uy * mouthHalf * 0.12f)
    path.quadraticTo(
        mouthCenter.x + vx * headR * 0.075f,
        mouthCenter.y + vy * headR * 0.075f,
        mRight.x - ux * mouthHalf * 0.12f,
        mRight.y - uy * mouthHalf * 0.12f
    )
    path.close()
    drawPath(path = path, color = LipLower.copy(alpha = 0.86f))

    // Delicate mouth separation shadow
    drawLine(
        color = SkinDeepShadow.copy(alpha = 0.46f),
        start = mLeft,
        end = mRight,
        strokeWidth = 0.9.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Soft chin shadow beneath lower lip
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(SkinShadow.copy(alpha = 0.25f), Color.Transparent),
            center = headPt(forwardX * 0.40f, 0.72f),
            radius = headR * 0.18f
        ),
        radius = headR * 0.18f,
        center = headPt(forwardX * 0.40f, 0.72f)
    )

    // Layered Textured Athletic Hair + Natural Sideburns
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
            colors = listOf(HairBase, HairSheen, HairMid, HairBase),
            start = headPt(-0.6f, -1.08f),
            end = headPt(0.7f, 0.35f)
        )
    )

    // Sleek athletic performance headband along hairline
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

private fun DrawScope.drawPhotorealSneaker(
    path: Path,
    ankle: Offset,
    toe: Offset,
    unit: Float,
    isNearLayer: Boolean,
    isHighlighted: Boolean,
    shoeUpper: Color,
    accentTrim: Color
) {
    val dx = toe.x - ankle.x
    val dy = toe.y - ankle.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val fx = dx / len
    val fy = dy / len
    // Smoothly keep shoe "up" vector pointing skyward even when foot is foreshortened toward camera
    var rawUx = -fy
    var rawUy = fx
    if (rawUy > 0f) {
        rawUx = -rawUx
        rawUy = -rawUy
    }
    val foreshorten = (1f - (abs(fx) / 0.45f).coerceIn(0f, 1f))
    val blendUx = rawUx * (1f - foreshorten)
    val blendUy = rawUy * (1f - foreshorten) - foreshorten
    val uLen = sqrt(blendUx * blendUx + blendUy * blendUy).coerceAtLeast(1f)
    val ux = blendUx / uLen
    val uy = blendUy / uLen

    // In front/back foreshortened views, draw a clean perspective sneaker toe-box & outsole
    if (foreshorten > 0.55f) {
        val halfW = unit * 0.068f
        val shoeTop = Offset(ankle.x, ankle.y - unit * 0.015f)
        val shoeBottom = Offset(toe.x, maxOf(toe.y, ankle.y + unit * 0.055f))
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(shoeUpper.scaleLum(1.10f), shoeUpper, shoeUpper.scaleLum(0.62f)),
                startY = shoeTop.y,
                endY = shoeBottom.y
            ),
            topLeft = Offset(shoeBottom.x - halfW, shoeTop.y),
            size = Size(halfW * 2f, (shoeBottom.y - shoeTop.y).coerceAtLeast(unit * 0.075f)),
            cornerRadius = CornerRadius(halfW * 0.72f, halfW * 0.72f)
        )
        drawLine(
            color = Color(0xFFFCF8F2),
            start = Offset(shoeBottom.x - halfW * 0.92f, shoeBottom.y + unit * 0.008f),
            end = Offset(shoeBottom.x + halfW * 0.92f, shoeBottom.y + unit * 0.008f),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF191517),
            start = Offset(shoeBottom.x - halfW * 0.92f, shoeBottom.y + unit * 0.024f),
            end = Offset(shoeBottom.x + halfW * 0.92f, shoeBottom.y + unit * 0.024f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(shoeBottom.x - halfW * 0.35f, shoeTop.y + unit * 0.028f),
            end = Offset(shoeBottom.x + halfW * 0.35f, shoeTop.y + unit * 0.028f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        if (isHighlighted) {
            drawCircle(
                color = accentTrim.copy(alpha = 0.82f),
                radius = unit * 0.14f,
                center = Offset((ankle.x + toe.x) * 0.5f, (shoeTop.y + shoeBottom.y) * 0.5f),
                style = Stroke(width = 1.7.dp.toPx())
            )
        }
        return
    }

    val heelAnchor = Offset(ankle.x - fx * unit * 0.055f, ankle.y + unit * 0.015f)
    val soleHeel = Offset(heelAnchor.x + ux * (-unit * 0.052f), heelAnchor.y + uy * (-unit * 0.052f))
    val soleMid = Offset(ankle.x + dx * 0.48f + ux * (-unit * 0.044f), ankle.y + dy * 0.48f + uy * (-unit * 0.044f))
    val soleToe = Offset(toe.x + fx * unit * 0.032f + ux * (-unit * 0.022f), toe.y + fy * unit * 0.032f + uy * (-unit * 0.022f))

    val collarBack = Offset(ankle.x - fx * unit * 0.068f + ux * unit * 0.064f, ankle.y - fy * unit * 0.068f + uy * unit * 0.064f)
    val tongueTop = Offset(ankle.x + fx * unit * 0.052f + ux * unit * 0.088f, ankle.y + fy * unit * 0.052f + uy * unit * 0.088f)
    val vampMid = Offset(ankle.x + dx * 0.56f + ux * unit * 0.066f, ankle.y + dy * 0.56f + uy * unit * 0.066f)
    val toeCap = Offset(toe.x + fx * unit * 0.048f + ux * unit * 0.022f, toe.y + fy * unit * 0.048f + uy * unit * 0.022f)

    // 1. Breathable Upper Silhouette (heel counter -> ankle collar -> tongue -> tapered toe box)
    path.reset()
    path.moveTo(soleHeel.x, soleHeel.y)
    path.quadraticTo(heelAnchor.x - fx * unit * 0.03f, heelAnchor.y, collarBack.x, collarBack.y)
    path.quadraticTo(ankle.x + ux * unit * 0.055f, ankle.y + uy * unit * 0.055f, tongueTop.x, tongueTop.y)
    path.cubicTo(
        vampMid.x, vampMid.y,
        toeCap.x - fx * unit * 0.02f, toeCap.y + uy * unit * 0.015f,
        soleToe.x, soleToe.y
    )
    path.lineTo(soleMid.x, soleMid.y)
    path.close()

    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(shoeUpper.scaleLum(1.12f), shoeUpper, shoeUpper.scaleLum(0.62f)),
            start = tongueTop,
            end = soleHeel
        )
    )

    // Subtle midfoot saddle trim & shoelace bridge lines
    val laceBase = Offset(tongueTop.x + dx * 0.14f, tongueTop.y + dy * 0.14f)
    drawLine(
        color = Color.White.copy(alpha = if (isNearLayer) 0.52f else 0.34f),
        start = tongueTop,
        end = Offset(laceBase.x + dx * 0.24f, laceBase.y + dy * 0.24f - uy * unit * 0.018f),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = accentTrim.copy(alpha = 0.78f),
        start = Offset(heelAnchor.x + dx * 0.22f, heelAnchor.y + dy * 0.22f),
        end = Offset(soleMid.x + ux * unit * 0.042f, soleMid.y + uy * unit * 0.042f),
        strokeWidth = 2.0.dp.toPx(),
        cap = StrokeCap.Round
    )

    // 2. Sculpted Dual-Density Foam Cushion Midsole Wedge (thicker heel cushion -> sleek toe spring)
    path.reset()
    val midTopHeel = Offset(soleHeel.x + ux * unit * 0.036f, soleHeel.y + uy * unit * 0.036f)
    val midTopMid = Offset(soleMid.x + ux * unit * 0.028f, soleMid.y + uy * unit * 0.028f)
    val midTopToe = Offset(soleToe.x + ux * unit * 0.016f, soleToe.y + uy * unit * 0.016f)
    path.moveTo(midTopHeel.x, midTopHeel.y)
    path.quadraticTo(midTopMid.x, midTopMid.y, midTopToe.x, midTopToe.y)
    path.lineTo(soleToe.x, soleToe.y)
    path.quadraticTo(soleMid.x, soleMid.y, soleHeel.x, soleHeel.y)
    path.close()
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFCF8F2), Color(0xFFE7DFD5)),
            start = midTopHeel,
            end = soleToe
        )
    )

    // 3. Grippy Rubber Outsole Tread
    path.reset()
    path.moveTo(soleHeel.x, soleHeel.y)
    path.quadraticTo(soleMid.x, soleMid.y, soleToe.x, soleToe.y)
    drawPath(
        path = path,
        color = Color(0xFF191517),
        style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
    )

    if (isHighlighted) {
        drawCircle(
            color = accentTrim.copy(alpha = 0.82f),
            radius = unit * 0.145f,
            center = Offset((ankle.x + toe.x) * 0.5f, (ankle.y + toe.y) * 0.5f),
            style = Stroke(width = 1.7.dp.toPx())
        )
    }
}

/**
 * Computes whether the limb's `+normal` side corresponds to the anatomical anterior/outer surface (`+1f` or `-1f`),
 * blending smoothly between lateral musculature (front/back view) and sagittal muscle silhouette (3/4 & side view).
 */
private fun computeLimbSideSign(
    start: Offset,
    end: Offset,
    facingSign: Float,
    profileTurn: Float,
    lateralSideSign: Float
): Float {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    // Target front vector in screen space: mostly horizontal facingSign when turned, lateral outward when front/back
    val tx = facingSign * profileTurn + lateralSideSign * (1f - profileTurn) * 0.65f
    val ty = -0.18f * profileTurn
    val dot = nx * tx + ny * ty
    return if (dot >= 0f) 1f else -1f
}

/**
 * Draws an anatomically asymmetric muscle segment with independent anterior/outer and posterior/inner
 * Bezier contours, smooth spherical joint caps, and soft studio key-light skin sheen.
 */
private fun DrawScope.drawAnatomicalLimbSegment(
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
    rimColor: Color = Color.White.copy(alpha = 0.35f)
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val nx = (-dy / len) * frontSideSign
    val ny = (dx / len) * frontSideSign

    val fC1 = Offset(start.x + dx * (frontMidRatio * 0.52f), start.y + dy * (frontMidRatio * 0.52f))
    val fC2 = Offset(start.x + dx * (frontMidRatio + (1f - frontMidRatio) * 0.48f), start.y + dy * (frontMidRatio + (1f - frontMidRatio) * 0.48f))
    val bC1 = Offset(start.x + dx * (backMidRatio * 0.50f), start.y + dy * (backMidRatio * 0.50f))
    val bC2 = Offset(start.x + dx * (backMidRatio + (1f - backMidRatio) * 0.50f), start.y + dy * (backMidRatio + (1f - backMidRatio) * 0.50f))

    path.reset()
    path.moveTo(start.x + nx * frontStartR, start.y + ny * frontStartR)
    path.cubicTo(
        fC1.x + nx * frontMidR, fC1.y + ny * frontMidR,
        fC2.x + nx * (frontMidR * 0.90f), fC2.y + ny * (frontMidR * 0.90f),
        end.x + nx * frontEndR, end.y + ny * frontEndR
    )
    path.lineTo(end.x - nx * backEndR, end.y - ny * backEndR)
    path.cubicTo(
        bC2.x - nx * (backMidR * 0.88f), bC2.y - ny * (backMidR * 0.88f),
        bC1.x - nx * backMidR, bC1.y - ny * backMidR,
        start.x - nx * backStartR, start.y - ny * backStartR
    )
    path.close()

    val midPt = Offset(start.x + dx * 0.45f, start.y + dy * 0.45f)
    val maxR = maxOf(frontStartR, frontMidR, backStartR, backMidR)
    val brush = Brush.linearGradient(
        colors = listOf(lightColor, midColor, shadowColor),
        start = Offset(midPt.x + nx * maxR, midPt.y + ny * maxR),
        end = Offset(midPt.x - nx * maxR, midPt.y - ny * maxR)
    )
    drawPath(path = path, brush = brush)

    val avgStartR = (frontStartR + backStartR) * 0.5f
    val avgEndR = (frontEndR + backEndR) * 0.5f
    val startShift = (frontStartR - backStartR) * 0.5f
    val endShift = (frontEndR - backEndR) * 0.5f
    drawCircle(
        brush = brush,
        radius = avgStartR,
        center = Offset(start.x + nx * startShift, start.y + ny * startShift)
    )
    drawCircle(
        brush = brush,
        radius = avgEndR,
        center = Offset(end.x + nx * endShift, end.y + ny * endShift)
    )

    if (rimHighlight && maxR > 2f) {
        // Soft diffused muscle sheen along the sunlit edge (rather than a cartoon outline)
        drawLine(
            color = rimColor.copy(alpha = 0.28f),
            start = Offset(start.x + nx * frontStartR * 0.56f, start.y + ny * frontStartR * 0.56f),
            end = Offset(end.x + nx * frontEndR * 0.56f, end.y + ny * frontEndR * 0.56f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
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
        rimColor = rimColor
    )
}

internal fun DrawScope.drawMuscleFocus(
    center: Offset,
    accentColor: Color,
    secondaryColor: Color,
    unit: Float,
    pulse: Float
) {
    val glowRadius = unit * (0.34f + pulse * 0.14f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.36f),
                secondaryColor.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = center
    )
    drawCircle(
        color = accentColor.copy(alpha = 0.72f - pulse * 0.22f),
        radius = unit * (0.14f + pulse * 0.08f),
        center = center,
        style = Stroke(width = 1.9.dp.toPx())
    )
}

internal fun DrawScope.drawArcArrowHead(
    center: Offset,
    radius: Float,
    angleDeg: Float,
    directionSign: Float,
    color: Color,
    arrowSize: Float
) {
    val rad = angleDeg * (PI / 180.0)
    val tip = Offset(
        center.x + (radius * cos(rad)).toFloat(),
        center.y + (radius * sin(rad)).toFloat()
    )
    val tx = (-sin(rad) * directionSign).toFloat()
    val ty = (cos(rad) * directionSign).toFloat()
    val rx = -ty
    val ry = tx

    drawLine(
        color = color,
        start = tip,
        end = Offset(tip.x - tx * arrowSize + rx * arrowSize * 0.65f, tip.y - ty * arrowSize + ry * arrowSize * 0.65f),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = tip,
        end = Offset(tip.x - tx * arrowSize - rx * arrowSize * 0.65f, tip.y - ty * arrowSize - ry * arrowSize * 0.65f),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawLinearGuideArrow(
    start: Offset,
    end: Offset,
    color: Color,
    arrowSize: Float
) {
    drawLine(
        color = color.copy(alpha = 0.75f),
        start = start,
        end = end,
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    )
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val rx = -uy
    val ry = ux
    drawLine(
        color = color,
        start = end,
        end = Offset(end.x - ux * arrowSize + rx * arrowSize * 0.6f, end.y - uy * arrowSize + ry * arrowSize * 0.6f),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = end,
        end = Offset(end.x - ux * arrowSize - rx * arrowSize * 0.6f, end.y - uy * arrowSize - ry * arrowSize * 0.6f),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawLimbCalloutBadge(
    anchor: Offset,
    label: String,
    isPrimary: Boolean,
    accentColor: Color,
    partnerColor: Color,
    surfaceColor: Color,
    paint: Paint
) {
    val badgeBg = if (isPrimary) accentColor else partnerColor
    val textSizePx = 10.sp.toPx()
    paint.textSize = textSizePx
    val textWidth = paint.measureText(label)
    val padH = 7.dp.toPx()
    val w = textWidth + padH * 2f
    val h = 20.dp.toPx()

    val clampedX = anchor.x.coerceIn(w * 0.5f + 4.dp.toPx(), size.width - w * 0.5f - 4.dp.toPx())
    val clampedY = anchor.y.coerceIn(h * 0.5f + 4.dp.toPx(), size.height - h * 0.5f - 4.dp.toPx())
    val topLeft = Offset(clampedX - w * 0.5f, clampedY - h * 0.5f)

    drawRoundRect(
        color = badgeBg.copy(alpha = 0.94f),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
        style = Stroke(width = 1.dp.toPx())
    )

    paint.color = if (surfaceColor == Color.White || badgeBg.luminanceApprox() > 0.62f) {
        Color(0xFF1A070C).toArgb()
    } else {
        Color.White.toArgb()
    }
    val baseline = clampedY - (paint.descent() + paint.ascent()) * 0.5f
    drawContext.canvas.nativeCanvas.drawText(label, clampedX, baseline, paint)
}

private fun Color.scaleLum(factor: Float): Color =
    Color(
        red = (red * factor).coerceIn(0f, 1f),
        green = (green * factor).coerceIn(0f, 1f),
        blue = (blue * factor).coerceIn(0f, 1f),
        alpha = alpha
    )

private fun Color.luminanceApprox(): Float = 0.299f * red + 0.587f * green + 0.114f * blue
