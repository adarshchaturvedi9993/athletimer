package com.example.ui.components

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

// Studio natural human skin & athletic kit palette
private val SkinHighlight = Color(0xFFFAD8BE)
private val SkinLight = Color(0xFFF1C09C)
private val SkinMid = Color(0xFFD6936B)
private val SkinShadow = Color(0xFF9C5D3C)
private val SkinDeepShadow = Color(0xFF6E3D26)

private val HairBase = Color(0xFF211719)
private val HairSheen = Color(0xFF47363A)
private val EyeIris = Color(0xFF462C1E)
private val LipTone = Color(0xFFB56A5C)

private val SingletHighlight = Color(0xFFB3253E)
private val SingletMid = Color(0xFF7D1225)
private val SingletShadow = Color(0xFF430712)
private val ShortsHighlight = Color(0xFF3A2D36)
private val ShortsMid = Color(0xFF241B21)
private val ShortsShadow = Color(0xFF140E12)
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
    shoeAccent: Color
) {
    val u = unit * limbScale
    val depthLum = (0.87f + limbDepth * 0.14f).coerceIn(0.72f, 1.05f)
    val isNearLayer = limbDepth >= 0f
    val skinHi = SkinHighlight.scaleLum(depthLum)
    val skinLight = SkinLight.scaleLum(depthLum)
    val skinMid = SkinMid.scaleLum(depthLum)
    val skinShadow = SkinShadow.scaleLum(depthLum)

    if (isHighlighted) {
        drawOrganicMuscleSegment(
            path = path,
            start = hip,
            end = knee,
            startR = u * 0.245f,
            midR = u * 0.225f,
            endR = u * 0.175f,
            midRatio = 0.36f,
            lightColor = highlightColor.copy(alpha = 0.24f),
            midColor = highlightColor.copy(alpha = 0.18f),
            shadowColor = highlightColor.copy(alpha = 0.10f),
            rimHighlight = false
        )
        drawOrganicMuscleSegment(
            path = path,
            start = knee,
            end = ankle,
            startR = u * 0.172f,
            midR = u * 0.188f,
            endR = u * 0.122f,
            midRatio = 0.32f,
            lightColor = highlightColor.copy(alpha = 0.26f),
            midColor = highlightColor.copy(alpha = 0.18f),
            shadowColor = highlightColor.copy(alpha = 0.10f),
            rimHighlight = false
        )
    }

    val shortsEnd = Offset(
        hip.x + (knee.x - hip.x) * 0.56f,
        hip.y + (knee.y - hip.y) * 0.56f
    )

    // Lower thigh (quadriceps / hamstring contour)
    drawOrganicMuscleSegment(
        path = path,
        start = shortsEnd,
        end = knee,
        startR = u * 0.156f,
        midR = u * 0.146f,
        endR = u * 0.116f,
        midRatio = 0.42f,
        lightColor = skinLight,
        midColor = skinMid,
        shadowColor = skinShadow,
        rimHighlight = isNearLayer,
        rimColor = skinHi
    )

    // Compression shorts thigh sleeve
    drawOrganicMuscleSegment(
        path = path,
        start = hip,
        end = shortsEnd,
        startR = u * 0.200f,
        midR = u * 0.186f,
        endR = u * 0.164f,
        midRatio = 0.48f,
        lightColor = if (isHighlighted) highlightColor.copy(alpha = 0.85f) else ShortsHighlight.scaleLum(depthLum),
        midColor = ShortsMid.scaleLum(depthLum),
        shadowColor = ShortsShadow,
        rimHighlight = isNearLayer,
        rimColor = Color.White.copy(alpha = 0.22f)
    )

    // Curved calf tapering cleanly to Achilles & ankle
    val sockTop = Offset(
        knee.x + (ankle.x - knee.x) * 0.78f,
        knee.y + (ankle.y - knee.y) * 0.78f
    )
    drawOrganicMuscleSegment(
        path = path,
        start = knee,
        end = sockTop,
        startR = u * 0.114f,
        midR = u * 0.140f,
        endR = u * 0.084f,
        midRatio = 0.34f,
        lightColor = skinLight,
        midColor = skinMid,
        shadowColor = skinShadow,
        rimHighlight = isNearLayer,
        rimColor = skinHi
    )

    // Subtle knee cap highlight
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skinHi.copy(alpha = 0.44f), skinShadow.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(knee.x + u * 0.02f, knee.y - u * 0.02f),
            radius = u * 0.092f
        ),
        radius = u * 0.092f,
        center = knee
    )

    // Athletic ankle crew sock bridge
    drawOrganicMuscleSegment(
        path = path,
        start = sockTop,
        end = ankle,
        startR = u * 0.086f,
        midR = u * 0.082f,
        endR = u * 0.078f,
        midRatio = 0.5f,
        lightColor = SockWhite.scaleLum(depthLum),
        midColor = SockShadow.scaleLum(depthLum),
        shadowColor = SockShadow.scaleLum(depthLum * 0.82f),
        rimHighlight = false
    )

    if (isHighlighted) {
        drawCircle(
            color = highlightColor.copy(alpha = 0.85f),
            radius = u * 0.070f,
            center = knee,
            style = Stroke(width = 1.9.dp.toPx())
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
    highlightColor: Color
) {
    val u = unit * limbScale
    val depthLum = (0.87f + limbDepth * 0.14f).coerceIn(0.72f, 1.05f)
    val isNearLayer = limbDepth >= 0f
    val skinHi = SkinHighlight.scaleLum(depthLum)
    val skinLight = SkinLight.scaleLum(depthLum)
    val skinMid = SkinMid.scaleLum(depthLum)
    val skinShadow = SkinShadow.scaleLum(depthLum)

    if (isHighlighted) {
        drawOrganicMuscleSegment(
            path = path,
            start = shoulder,
            end = elbow,
            startR = u * 0.142f,
            midR = u * 0.132f,
            endR = u * 0.112f,
            midRatio = 0.42f,
            lightColor = highlightColor.copy(alpha = 0.26f),
            midColor = highlightColor.copy(alpha = 0.18f),
            shadowColor = highlightColor.copy(alpha = 0.10f),
            rimHighlight = false
        )
        drawOrganicMuscleSegment(
            path = path,
            start = elbow,
            end = hand,
            startR = u * 0.112f,
            midR = u * 0.105f,
            endR = u * 0.086f,
            midRatio = 0.34f,
            lightColor = highlightColor.copy(alpha = 0.26f),
            midColor = highlightColor.copy(alpha = 0.18f),
            shadowColor = highlightColor.copy(alpha = 0.10f),
            rimHighlight = false
        )
    }

    // Deltoid & Bicep sculpted upper arm
    drawOrganicMuscleSegment(
        path = path,
        start = shoulder,
        end = elbow,
        startR = u * 0.110f,
        midR = u * 0.102f,
        endR = u * 0.080f,
        midRatio = 0.40f,
        lightColor = skinLight,
        midColor = skinMid,
        shadowColor = skinShadow,
        rimHighlight = isNearLayer,
        rimColor = skinHi
    )

    // Forearm tapering smoothly to wrist
    drawOrganicMuscleSegment(
        path = path,
        start = elbow,
        end = hand,
        startR = u * 0.082f,
        midR = u * 0.086f,
        endR = u * 0.055f,
        midRatio = 0.30f,
        lightColor = skinLight,
        midColor = skinMid,
        shadowColor = skinShadow,
        rimHighlight = isNearLayer,
        rimColor = skinHi
    )

    drawCircle(
        color = skinShadow.copy(alpha = 0.28f),
        radius = u * 0.035f,
        center = elbow
    )

    drawPhotorealHand(
        path = path,
        wrist = hand,
        elbow = elbow,
        unit = u,
        skinLight = skinLight,
        skinMid = skinMid,
        skinShadow = skinShadow,
        isHighlighted = isHighlighted,
        highlightColor = highlightColor
    )
}

private fun DrawScope.drawPhotorealHand(
    path: Path,
    wrist: Offset,
    elbow: Offset,
    unit: Float,
    skinLight: Color,
    skinMid: Color,
    skinShadow: Color,
    isHighlighted: Boolean,
    highlightColor: Color
) {
    val dx = wrist.x - elbow.x
    val dy = wrist.y - elbow.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val fx = dx / len
    val fy = dy / len
    val rx = -fy
    val ry = fx

    val palmLen = unit * 0.112f
    val palmW = unit * 0.054f
    val tip = Offset(wrist.x + fx * palmLen, wrist.y + fy * palmLen)
    val thumbTip = Offset(wrist.x + fx * palmLen * 0.65f + rx * palmW * 1.45f, wrist.y + fy * palmLen * 0.65f + ry * palmW * 1.45f)

    path.reset()
    path.moveTo(wrist.x + rx * palmW * 0.82f, wrist.y + ry * palmW * 0.82f)
    path.quadraticTo(
        thumbTip.x, thumbTip.y,
        tip.x + rx * palmW * 0.55f, tip.y + ry * palmW * 0.55f
    )
    path.quadraticTo(
        tip.x + fx * palmLen * 0.28f, tip.y + fy * palmLen * 0.28f,
        tip.x - rx * palmW * 0.72f, tip.y - ry * palmW * 0.72f
    )
    path.lineTo(wrist.x - rx * palmW * 0.78f, wrist.y - ry * palmW * 0.78f)
    path.close()

    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(skinLight, skinMid, skinShadow),
            center = Offset(wrist.x + fx * palmLen * 0.35f, wrist.y + fy * palmLen * 0.35f),
            radius = palmLen * 1.35f
        )
    )

    if (isHighlighted) {
        drawCircle(
            color = highlightColor.copy(alpha = 0.88f),
            radius = unit * 0.092f,
            center = Offset(wrist.x + fx * palmLen * 0.42f, wrist.y + fy * palmLen * 0.42f),
            style = Stroke(width = 2.dp.toPx())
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
    val widthScale = (1f - turn * 0.36f).coerceIn(0.62f, 1f)
    val chestW = u * 0.242f * widthScale
    val waistW = u * 0.160f * widthScale
    val pelvisW = u * 0.190f * widthScale

    val frontShift = facing * u * 0.032f * turn
    val chest = Offset(pose.chestCenter.x + frontShift, pose.chestCenter.y)
    val mid = Offset(pose.spineMid.x + frontShift * 0.4f, pose.spineMid.y)

    // Projected shoulder span (ensures clean silhouette even at full 90° side profile)
    val leftDot = (pose.leftShoulder.x - pose.neckBase.x) * nx + (pose.leftShoulder.y - pose.neckBase.y) * ny
    val rawMinusN = if (leftDot <= 0f) pose.leftShoulder else pose.rightShoulder
    val rawPlusN = if (leftDot <= 0f) pose.rightShoulder else pose.leftShoulder
    val minSideChest = u * 0.135f
    val shoulderMinusN = Offset(
        if (abs(rawMinusN.x - pose.neckBase.x) < minSideChest) pose.neckBase.x - nx * minSideChest else rawMinusN.x,
        rawMinusN.y
    )
    val shoulderPlusN = Offset(
        if (abs(rawPlusN.x - pose.neckBase.x) < minSideChest) pose.neckBase.x + nx * minSideChest else rawPlusN.x,
        rawPlusN.y
    )

    path.reset()
    path.moveTo(shoulderMinusN.x, shoulderMinusN.y)
    path.cubicTo(
        chest.x - nx * chestW, chest.y - ny * chestW,
        mid.x - nx * waistW, mid.y - ny * waistW,
        pose.pelvisCenter.x - nx * pelvisW, pose.pelvisCenter.y - ny * pelvisW
    )
    path.lineTo(pose.pelvisCenter.x + nx * pelvisW, pose.pelvisCenter.y + ny * pelvisW)
    path.cubicTo(
        mid.x + nx * waistW, mid.y + ny * waistW,
        chest.x + nx * chestW, chest.y + ny * chestW,
        shoulderPlusN.x, shoulderPlusN.y
    )
    path.quadraticTo(
        pose.neckBase.x, pose.neckBase.y + u * 0.072f,
        shoulderMinusN.x, shoulderMinusN.y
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
        // Back View: Athlete racerback upper-back trapezius skin V-cutout + subtle spine seam
        path.reset()
        path.moveTo(pose.neckBase.x - nx * u * 0.10f, pose.neckBase.y - ny * u * 0.10f)
        path.lineTo(chest.x - nx * u * 0.055f, chest.y - ny * u * 0.055f)
        path.lineTo(chest.x + nx * u * 0.055f, chest.y + ny * u * 0.055f)
        path.lineTo(pose.neckBase.x + nx * u * 0.10f, pose.neckBase.y + ny * u * 0.10f)
        path.close()
        drawPath(path = path, color = SkinMid)

        drawLine(
            color = SkinShadow.copy(alpha = 0.52f),
            start = pose.neckBase,
            end = mid,
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    } else {
        // Front / 3/4 View: Collarbone skin V-scoop above singlet collar + athletic diagonal stripe
        path.reset()
        path.moveTo(pose.neckBase.x - nx * u * 0.102f, pose.neckBase.y - ny * u * 0.102f)
        path.quadraticTo(
            pose.neckBase.x, pose.neckBase.y + u * 0.082f,
            pose.neckBase.x + nx * u * 0.102f, pose.neckBase.y + ny * u * 0.102f
        )
        path.lineTo(pose.neckBase.x, pose.neckBase.y - u * 0.02f)
        path.close()
        drawPath(path = path, color = SkinMid)

        drawLine(
            color = trimColor.copy(alpha = 0.85f),
            start = Offset(pose.neckBase.x + nx * chestW * 0.35f, pose.neckBase.y + ny * chestW * 0.35f + u * 0.06f),
            end = Offset(pose.pelvisCenter.x - nx * waistW * 0.40f, pose.pelvisCenter.y - ny * waistW * 0.40f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Performance waistband
    drawLine(
        color = trimColor,
        start = Offset(pose.pelvisCenter.x - nx * pelvisW, pose.pelvisCenter.y - ny * pelvisW),
        end = Offset(pose.pelvisCenter.x + nx * pelvisW, pose.pelvisCenter.y + ny * pelvisW),
        strokeWidth = 3.0.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Subtle breathing ribcage expansion highlight
    pose.breathingProgress?.let { b ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.10f + b * 0.10f), Color.Transparent),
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

    // 1. Anatomical neck with sternocleidomastoid shading
    drawOrganicMuscleSegment(
        path = path,
        start = neckBase,
        end = head,
        startR = u * 0.086f,
        midR = u * 0.074f,
        endR = u * 0.066f,
        midRatio = 0.45f,
        lightColor = SkinLight,
        midColor = SkinMid,
        shadowColor = SkinShadow,
        rimHighlight = true,
        rimColor = SkinHighlight
    )

    val headR = u * 0.228f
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
        // BACK VIEW (camera behind athlete: 100°..260°): ears on both sides, full hair dome, nape, headband
        val leftEar = headPt(-0.96f, 0.12f)
        val rightEar = headPt(0.96f, 0.12f)
        listOf(leftEar, rightEar).forEach { ear ->
            drawOval(
                color = SkinMid,
                topLeft = Offset(ear.x - headR * 0.12f, ear.y - headR * 0.21f),
                size = Size(headR * 0.24f, headR * 0.42f)
            )
            drawOval(
                color = SkinDeepShadow.copy(alpha = 0.35f),
                topLeft = Offset(ear.x - headR * 0.06f, ear.y - headR * 0.11f),
                size = Size(headR * 0.12f, headR * 0.22f)
            )
        }

        // Back-of-head lower neck / cranium skin base
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(SkinMid, SkinShadow, SkinDeepShadow),
                center = headPt(0f, 0.45f),
                radius = headR * 1.15f
            ),
            topLeft = Offset(head.x - headR * 0.90f, head.y - headR * 0.96f),
            size = Size(headR * 1.80f, headR * 1.92f)
        )

        // Full sculpted back-of-head athletic hair tapering cleanly into the nape
        path.reset()
        path.moveTo(headPt(-0.88f, 0.28f).x, headPt(-0.88f, 0.28f).y)
        path.cubicTo(
            headPt(-1.02f, -0.58f).x, headPt(-1.02f, -0.58f).y,
            headPt(-0.52f, -1.12f).x, headPt(-0.52f, -1.12f).y,
            headPt(0f, -1.14f).x, headPt(0f, -1.14f).y
        )
        path.cubicTo(
            headPt(0.52f, -1.12f).x, headPt(0.52f, -1.12f).y,
            headPt(1.02f, -0.58f).x, headPt(1.02f, -0.58f).y,
            headPt(0.88f, 0.28f).x, headPt(0.88f, 0.28f).y
        )
        path.quadraticTo(
            headPt(0.52f, 0.72f).x, headPt(0.52f, 0.72f).y,
            headPt(0f, 0.78f).x, headPt(0f, 0.78f).y
        )
        path.quadraticTo(
            headPt(-0.52f, 0.72f).x, headPt(-0.52f, 0.72f).y,
            headPt(-0.88f, 0.28f).x, headPt(-0.88f, 0.28f).y
        )
        path.close()
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(HairSheen, HairBase, Color(0xFF150E10)),
                center = headPt(0f, -0.38f),
                radius = headR * 1.28f
            )
        )

        // Headband wrapping cleanly around the back of the head
        drawLine(
            color = headbandColor,
            start = headPt(-0.92f, -0.34f),
            end = headPt(0.92f, -0.34f),
            strokeWidth = 3.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = headPt(-0.58f, -0.38f),
            end = headPt(0.58f, -0.38f),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )
        return
    }

    // FRONT / 3/4 / SIDE VIEW
    val browL = headPt(-0.92f, -0.30f)
    val browR = headPt(0.92f, -0.30f)
    val topHead = headPt(0f, -1.04f)
    val cheekBack = headPt(-facing * 0.88f, 0.35f)
    val cheekFront = headPt(facing * 0.96f, 0.30f)
    val jawBack = headPt(-facing * 0.48f, 0.82f)
    val chin = headPt(forwardX * 0.22f, 1.06f)
    val jawFront = headPt(facing * 0.72f, 0.78f)

    path.reset()
    path.moveTo(browL.x, browL.y)
    path.cubicTo(
        headPt(-0.90f, -0.92f).x, headPt(-0.90f, -0.92f).y,
        headPt(-0.35f, -1.06f).x, headPt(-0.35f, -1.06f).y,
        topHead.x, topHead.y
    )
    path.cubicTo(
        headPt(0.35f, -1.06f).x, headPt(0.35f, -1.06f).y,
        headPt(0.90f, -0.92f).x, headPt(0.90f, -0.92f).y,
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
            center = headPt(forwardX * 0.34f, -0.22f),
            radius = headR * 1.48f
        )
    )

    // Ears (front shows both gently; 3/4 & side emphasizes rear cheek ear)
    if (turn > 0.20f) {
        val earCenter = headPt(-facing * 0.78f * turn.coerceAtLeast(0.45f), 0.14f)
        drawOval(
            color = SkinMid,
            topLeft = Offset(earCenter.x - headR * 0.12f, earCenter.y - headR * 0.20f),
            size = Size(headR * 0.24f, headR * 0.40f)
        )
        drawOval(
            color = SkinDeepShadow.copy(alpha = 0.45f),
            topLeft = Offset(earCenter.x - headR * 0.06f, earCenter.y - headR * 0.11f),
            size = Size(headR * 0.12f, headR * 0.22f)
        )
    } else {
        listOf(-0.92f, 0.92f).forEach { sideX ->
            val earCenter = headPt(sideX, 0.12f)
            drawOval(
                color = SkinMid,
                topLeft = Offset(earCenter.x - headR * 0.10f, earCenter.y - headR * 0.18f),
                size = Size(headR * 0.20f, headR * 0.36f)
            )
        }
    }

    // Sculpted Nose Bridge & Tip
    val noseBridge = headPt(forwardX * 0.56f, -0.02f)
    val noseTip = headPt(forwardX * 0.94f + facing * 0.10f * forwardZ.coerceAtLeast(0f), 0.20f)
    val noseBase = headPt(forwardX * 0.62f, 0.34f)
    path.reset()
    path.moveTo(noseBridge.x, noseBridge.y)
    path.quadraticTo(noseTip.x, noseTip.y, noseBase.x, noseBase.y)
    drawPath(
        path = path,
        color = SkinShadow.copy(alpha = 0.78f),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    )

    // Realistic Eyes (true 3D lateral projection: eyeX = ±0.35 * cos(yaw) + forwardX * 0.52)
    val eyeOpenScale = (1f - blinkFactor).coerceIn(0.08f, 1f)
    val cosYaw = forwardZ.coerceIn(0f, 1f)
    val leftEyeLocalX = 0.35f * cosYaw + forwardX * 0.42f
    val rightEyeLocalX = -0.35f * cosYaw + forwardX * 0.42f

    val visibleEyes = buildList {
        val nearIsLeft = forwardX < 0f
        if (cosYaw > 0.26f || nearIsLeft) add(leftEyeLocalX to (0.68f + 0.32f * cosYaw))
        if (cosYaw > 0.26f || !nearIsLeft) add(rightEyeLocalX to (0.68f + 0.32f * cosYaw))
    }

    visibleEyes.forEach { (ex, scaleX) ->
        val eyeC = headPt(ex, -0.06f)
        val eyeRx = headR * 0.145f * scaleX
        val eyeRy = headR * 0.084f * eyeOpenScale

        val browStart = headPt(ex - 0.17f * scaleX, -0.22f)
        val browEnd = headPt(ex + 0.17f * scaleX, -0.20f)
        drawLine(
            color = HairBase,
            start = browStart,
            end = browEnd,
            strokeWidth = 2.1.dp.toPx(),
            cap = StrokeCap.Round
        )

        if (eyeOpenScale > 0.2f) {
            drawOval(
                color = Color(0xFFFDF8F4),
                topLeft = Offset(eyeC.x - eyeRx, eyeC.y - eyeRy),
                size = Size(eyeRx * 2f, eyeRy * 2f)
            )
            val irisC = Offset(eyeC.x + forwardX * eyeRx * 0.18f, eyeC.y)
            val irisR = (eyeRx * 0.56f).coerceAtMost(eyeRy * 1.05f)
            drawCircle(color = EyeIris, radius = irisR, center = irisC)
            drawCircle(color = Color(0xFF120C0A), radius = irisR * 0.52f, center = irisC)
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = irisR * 0.24f,
                center = Offset(irisC.x - irisR * 0.28f, irisC.y - irisR * 0.28f)
            )
        } else {
            drawLine(
                color = SkinDeepShadow,
                start = Offset(eyeC.x - eyeRx, eyeC.y),
                end = Offset(eyeC.x + eyeRx, eyeC.y),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // Natural athletic mouth/lips
    val mouthCenter = headPt(forwardX * 0.44f, 0.58f)
    val mouthHalf = headR * (0.20f - turn * 0.05f)
    drawLine(
        color = LipTone,
        start = Offset(mouthCenter.x - ux * mouthHalf, mouthCenter.y - uy * mouthHalf),
        end = Offset(mouthCenter.x + ux * mouthHalf, mouthCenter.y + uy * mouthHalf),
        strokeWidth = 2.0.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Layered Sculpted Athletic Hair
    path.reset()
    val napeDrop = 0.05f + turn * 0.56f
    val backReach = 0.90f + turn * 0.06f
    val hairBack = headPt(-facing * backReach, -0.18f + turn * 0.44f)
    val hairNape = headPt(-facing * (0.88f - turn * 0.08f), napeDrop)
    val hairCrown = headPt(-facing * 0.14f * turn, -1.14f)
    val hairFront = headPt(facing * (0.86f - (1f - turn) * 0.04f), -0.44f)
    val hairTemple = headPt(-facing * (0.28f * turn), -0.34f)

    path.moveTo(hairNape.x, hairNape.y)
    path.cubicTo(
        hairBack.x, hairBack.y,
        headPt(-facing * 1.00f, -0.96f).x, headPt(-facing * 1.00f, -0.96f).y,
        hairCrown.x, hairCrown.y
    )
    path.cubicTo(
        headPt(facing * 0.52f, -1.12f).x, headPt(facing * 0.52f, -1.12f).y,
        hairFront.x, hairFront.y,
        headPt(facing * 0.84f, -0.34f).x, headPt(facing * 0.84f, -0.34f).y
    )
    path.quadraticTo(
        hairTemple.x, hairTemple.y,
        hairNape.x, hairNape.y
    )
    path.close()

    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(HairBase, HairSheen, HairBase),
            start = headPt(-0.6f, -1.1f),
            end = headPt(0.7f, 0.4f)
        )
    )

    // Athletic Sweatband across forehead
    drawLine(
        color = headbandColor,
        start = headPt(-0.92f, -0.40f),
        end = headPt(0.92f, -0.40f),
        strokeWidth = 3.8.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.28f),
        start = headPt(-0.55f, -0.44f),
        end = headPt(0.55f, -0.44f),
        strokeWidth = 1.2.dp.toPx(),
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

    drawOrganicMuscleSegment(
        path = path,
        start = Offset(ankle.x - fx * unit * 0.03f, ankle.y),
        end = toe,
        startR = unit * 0.088f,
        midR = unit * 0.084f,
        endR = unit * 0.056f,
        midRatio = 0.45f,
        lightColor = shoeUpper,
        midColor = shoeUpper.scaleLum(0.80f),
        shadowColor = shoeUpper.scaleLum(0.54f),
        rimHighlight = isNearLayer,
        rimColor = Color.White.copy(alpha = 0.35f)
    )

    val heelBase = Offset(ankle.x - fx * unit * 0.04f, ankle.y + unit * 0.058f)
    val toeBase = Offset(toe.x + fx * unit * 0.02f, toe.y + unit * 0.044f)
    drawLine(
        color = Color(0xFFFBF6EE),
        start = heelBase,
        end = toeBase,
        strokeWidth = 3.8.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF1C1618),
        start = Offset(heelBase.x, heelBase.y + unit * 0.022f),
        end = Offset(toeBase.x, toeBase.y + unit * 0.018f),
        strokeWidth = 1.4.dp.toPx(),
        cap = StrokeCap.Round
    )

    if (isHighlighted) {
        drawCircle(
            color = accentTrim.copy(alpha = 0.85f),
            radius = unit * 0.145f,
            center = Offset((ankle.x + toe.x) * 0.5f, (ankle.y + toe.y) * 0.5f),
            style = Stroke(width = 1.8.dp.toPx())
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
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len

    val midPt = Offset(start.x + dx * midRatio, start.y + dy * midRatio)
    val c1Ratio = midRatio * 0.5f
    val c2Ratio = midRatio + (1f - midRatio) * 0.5f
    val c1 = Offset(start.x + dx * c1Ratio, start.y + dy * c1Ratio)
    val c2 = Offset(start.x + dx * c2Ratio, start.y + dy * c2Ratio)

    path.reset()
    path.moveTo(start.x + nx * startR, start.y + ny * startR)
    path.cubicTo(
        c1.x + nx * midR, c1.y + ny * midR,
        c2.x + nx * midR, c2.y + ny * midR,
        end.x + nx * endR, end.y + ny * endR
    )
    path.lineTo(end.x - nx * endR, end.y - ny * endR)
    path.cubicTo(
        c2.x - nx * (midR * 0.94f), c2.y - ny * (midR * 0.94f),
        c1.x - nx * (midR * 0.94f), c1.y - ny * (midR * 0.94f),
        start.x - nx * startR, start.y - ny * startR
    )
    path.close()

    val maxR = maxOf(startR, midR, endR)
    val brush = Brush.linearGradient(
        colors = listOf(lightColor, midColor, shadowColor),
        start = Offset(midPt.x - nx * maxR, midPt.y - ny * maxR),
        end = Offset(midPt.x + nx * maxR, midPt.y + ny * maxR)
    )
    drawPath(path = path, brush = brush)
    drawCircle(brush = brush, radius = startR, center = start)
    drawCircle(brush = brush, radius = endR, center = end)

    if (rimHighlight && maxR > 2f) {
        drawLine(
            color = rimColor.copy(alpha = 0.42f),
            start = Offset(start.x - nx * startR * 0.72f, start.y - ny * startR * 0.72f),
            end = Offset(end.x - nx * endR * 0.72f, end.y - ny * endR * 0.72f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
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
