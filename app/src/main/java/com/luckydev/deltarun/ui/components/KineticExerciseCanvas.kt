package com.luckydev.deltarun.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.luckydev.deltarun.R
import com.luckydev.deltarun.config.LocalFeatureFlagsProvider
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun KineticExerciseCanvas(
    type: ExerciseAnimType,
    phase: Float,
    activeSide: ActiveSide = ActiveSide.RIGHT,
    isCoolDown: Boolean,
    bodyColor: Color,
    accentColor: Color,
    secondaryColor: Color,
    guideColor: Color,
    showCalloutBadges: Boolean = false,
    cameraYawDeg: Float = 38f,
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO,
    modifier: Modifier = Modifier
) {
    // Reusable scratch Path & Paint objects to keep 60fps rendering lightweight on low-end devices
    val context = LocalContext.current
    val scratchPath = remember { Path() }
    val badgeTextPaint = remember(context) {
        val robotoCondensed = try {
            ResourcesCompat.getFont(context, R.font.roboto_condensed)
        } catch (_: Throwable) {
            null
        }
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(robotoCondensed ?: Typeface.DEFAULT, Typeface.NORMAL)
        }
    }
    val sortedLayers = remember { ArrayList<Pair<AvatarRenderLayer, Float>>(7) }
    val anatomyRendererEnabled = LocalFeatureFlagsProvider.current.enableHumanAnatomyRenderer

    Canvas(modifier = modifier) {
        if (size.width <= 2f || size.height <= 2f) return@Canvas
        val cx = size.width * 0.50f
        val groundY = size.height * 0.85f
        val unit = size.minDimension * 0.242f
        if (unit <= 0.5f) return@Canvas
        val activeGlow = if (isCoolDown) secondaryColor else accentColor
        val partnerGlow = if (isCoolDown) accentColor else secondaryColor

        if (!anatomyRendererEnabled) {
            val cy = size.height * 0.50f
            val pulseR = size.minDimension * (0.20f + 0.08f * ((sin(phase) + 1f) * 0.5f))
            drawCircle(
                color = activeGlow.copy(alpha = 0.14f),
                radius = pulseR * 1.45f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = partnerGlow.copy(alpha = 0.55f),
                radius = pulseR,
                center = Offset(cx, cy),
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = activeGlow,
                radius = size.minDimension * 0.085f,
                center = Offset(cx, cy)
            )
            return@Canvas
        }

        val blinkFactor = HumanAnatomyGeometry.computeBlinkFactor(phase)

        val pose = computeHumanPose(
            type = type,
            phase = phase,
            activeSide = activeSide,
            cx = cx,
            groundY = groundY,
            unit = unit,
            cameraYawDeg = cameraYawDeg
        )

        // 1. Studio spotlight cone, turntable floor ring, horizon, perspective track floor & mat
        drawStudioEnvironment(
            path = scratchPath,
            cx = cx,
            groundY = groundY,
            unit = unit,
            activeGlow = activeGlow,
            guideColor = guideColor,
            pose = pose,
            lightPreset = lightPreset
        )

        // 2. Grounded foot contact ambient occlusion shadows
        drawFootContactShadows(
            pose = pose,
            groundY = groundY,
            unit = unit
        )

        // 3. Dynamic soft ground contact shadow oval
        val shadowWidth = (unit * 1.16f * pose.shadowSpread).coerceAtLeast(2f)
        val shadowHeight = (unit * 0.21f).coerceAtLeast(1f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.34f),
                    Color.Black.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(pose.shadowCenter.x, pose.shadowCenter.y + shadowHeight * 0.22f),
                radius = (shadowWidth * 0.70f).coerceAtLeast(1f)
            ),
            topLeft = Offset(pose.shadowCenter.x - shadowWidth * 0.5f, pose.shadowCenter.y - shadowHeight * 0.25f),
            size = Size(shadowWidth, shadowHeight)
        )

        // 4. Trajectory arcs & linear motion guide arrows
        if (pose.arcCenter != null && pose.arcRadius > 0f) {
            drawArc(
                color = activeGlow.copy(alpha = 0.42f),
                startAngle = pose.arcStartAngle,
                sweepAngle = pose.arcSweepAngle,
                useCenter = false,
                topLeft = Offset(pose.arcCenter.x - pose.arcRadius, pose.arcCenter.y - pose.arcRadius),
                size = Size(pose.arcRadius * 2f, pose.arcRadius * 2f),
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(11f, 9f))
                )
            )
            drawArcArrowHead(
                center = pose.arcCenter,
                radius = pose.arcRadius,
                angleDeg = pose.arcStartAngle,
                directionSign = -1f,
                color = activeGlow,
                arrowSize = unit * 0.11f
            )
            drawArcArrowHead(
                center = pose.arcCenter,
                radius = pose.arcRadius,
                angleDeg = pose.arcStartAngle + pose.arcSweepAngle,
                directionSign = 1f,
                color = activeGlow,
                arrowSize = unit * 0.11f
            )
        }

        if (pose.motionArrowStart != null && pose.motionArrowEnd != null) {
            drawLinearGuideArrow(
                start = pose.motionArrowStart,
                end = pose.motionArrowEnd,
                color = activeGlow,
                arrowSize = unit * 0.105f
            )
        }

        // 5. Breathing chest halo (for cool-down recovery breath exercises)
        pose.breathingProgress?.let { breath ->
            val haloRadius = (unit * (0.34f + breath * 0.24f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        partnerGlow.copy(alpha = 0.18f + breath * 0.12f),
                        Color.Transparent
                    ),
                    center = pose.chestCenter,
                    radius = (haloRadius * 1.40f).coerceAtLeast(1f)
                ),
                radius = haloRadius * 1.40f,
                center = pose.chestCenter
            )
            drawCircle(
                color = partnerGlow.copy(alpha = 0.36f - breath * 0.14f),
                radius = haloRadius,
                center = pose.chestCenter,
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // 6. Subtle feathered motion trail for dynamic warm-ups
        if (pose.showTrail) {
            listOf(0.36f to 0.045f, 0.17f to 0.095f).forEach { (lag, alpha) ->
                val ghost = computeHumanPose(
                    type = type,
                    phase = phase - lag,
                    activeSide = activeSide,
                    cx = cx,
                    groundY = groundY,
                    unit = unit,
                    cameraYawDeg = cameraYawDeg
                )
                val ghostHip = if (ghost.highlightLeftLeg) ghost.leftHip else ghost.rightHip
                val ghostKnee = if (ghost.highlightLeftLeg) ghost.leftKnee else ghost.rightKnee
                val ghostAnkle = if (ghost.highlightLeftLeg) ghost.leftAnkle else ghost.rightAnkle
                drawOrganicMuscleSegment(
                    path = scratchPath,
                    start = ghostHip,
                    end = ghostKnee,
                    startR = unit * 0.14f,
                    midR = unit * 0.125f,
                    endR = unit * 0.095f,
                    midRatio = 0.42f,
                    lightColor = activeGlow.copy(alpha = alpha),
                    midColor = activeGlow.copy(alpha = alpha * 0.85f),
                    shadowColor = activeGlow.copy(alpha = alpha * 0.55f)
                )
                drawOrganicMuscleSegment(
                    path = scratchPath,
                    start = ghostKnee,
                    end = ghostAnkle,
                    startR = unit * 0.095f,
                    midR = unit * 0.11f,
                    endR = unit * 0.065f,
                    midRatio = 0.34f,
                    lightColor = activeGlow.copy(alpha = alpha),
                    midColor = activeGlow.copy(alpha = alpha * 0.85f),
                    shadowColor = activeGlow.copy(alpha = alpha * 0.55f)
                )
            }
        }

        // 7. True 3D Z-sorted anatomical rendering (painter's algorithm: farthest back -> nearest camera)
        HumanAnatomyGeometry.sortAvatarLayers(pose = pose, includeProp = true, out = sortedLayers)

        for (i in sortedLayers.indices) {
            when (sortedLayers[i].first) {
                AvatarRenderLayer.PROP -> {
                    val wall = pose.wallPanelCorners
                    if (wall.size == 4) {
                        scratchPath.reset()
                        scratchPath.moveTo(wall[0].x, wall[0].y)
                        scratchPath.lineTo(wall[1].x, wall[1].y)
                        scratchPath.lineTo(wall[2].x, wall[2].y)
                        scratchPath.lineTo(wall[3].x, wall[3].y)
                        scratchPath.close()

                        drawPath(
                            path = scratchPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    guideColor.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.18f)
                                )
                            )
                        )
                        drawPath(
                            path = scratchPath,
                            color = Color.White.copy(alpha = 0.42f),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        // Subtle architectural vertical seam on wall panel
                        val topMid = Offset((wall[0].x + wall[1].x) * 0.5f, (wall[0].y + wall[1].y) * 0.5f)
                        val botMid = Offset((wall[2].x + wall[3].x) * 0.5f, (wall[2].y + wall[3].y) * 0.5f)
                        drawLine(
                            color = guideColor.copy(alpha = 0.22f),
                            start = topMid,
                            end = botMid,
                            strokeWidth = 0.9.dp.toPx()
                        )
                    }

                    val pStart = pose.propLineStart
                    val pEnd = pose.propLineEnd
                    if (pStart != null && pEnd != null) {
                        if (wall.isEmpty()) {
                            // Weighted circular studio floor base under balance barre
                            val baseW = unit * 0.46f
                            val baseH = unit * 0.11f
                            drawOval(
                                color = Color.Black.copy(alpha = 0.28f),
                                topLeft = Offset(pStart.x - baseW * 0.5f, pStart.y - baseH * 0.35f),
                                size = Size(baseW, baseH)
                            )
                            drawOval(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        HumanAnatomyPalette.ShortsShadow,
                                        guideColor,
                                        HumanAnatomyPalette.ShortsShadow
                                    )
                                ),
                                topLeft = Offset(pStart.x - baseW * 0.45f, pStart.y - baseH * 0.45f),
                                size = Size(baseW * 0.90f, baseH * 0.85f)
                            )
                        }
                        // Brushed alloy rail / balance pole
                        drawLine(
                            color = Color.Black.copy(alpha = 0.26f),
                            start = Offset(pStart.x + 1.8.dp.toPx(), pStart.y + 1.8.dp.toPx()),
                            end = Offset(pEnd.x + 1.8.dp.toPx(), pEnd.y + 1.8.dp.toPx()),
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = guideColor.copy(alpha = 0.90f),
                            start = pStart,
                            end = pEnd,
                            strokeWidth = 5.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.55f),
                            start = Offset(pStart.x - 0.8.dp.toPx(), pStart.y - 0.8.dp.toPx()),
                            end = Offset(pEnd.x - 0.8.dp.toPx(), pEnd.y - 0.8.dp.toPx()),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    val p2Start = pose.propSecondaryStart
                    val p2End = pose.propSecondaryEnd
                    if (p2Start != null && p2End != null) {
                        drawLine(
                            color = guideColor.copy(alpha = 0.88f),
                            start = p2Start,
                            end = p2End,
                            strokeWidth = 5.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                AvatarRenderLayer.LEFT_LEG -> drawPhotorealLeg(
                    path = scratchPath,
                    hip = pose.leftHip,
                    knee = pose.leftKnee,
                    ankle = pose.leftAnkle,
                    toe = pose.leftToe,
                    unit = unit,
                    limbScale = pose.leftLegScale,
                    limbDepth = pose.leftLegDepth,
                    isHighlighted = pose.highlightLeftLeg,
                    highlightColor = activeGlow,
                    shoeAccent = accentColor,
                    facingSign = pose.facingSign,
                    profileTurn = pose.profileTurn,
                    isLeftLeg = true,
                    lightPreset = lightPreset
                )
                AvatarRenderLayer.RIGHT_LEG -> drawPhotorealLeg(
                    path = scratchPath,
                    hip = pose.rightHip,
                    knee = pose.rightKnee,
                    ankle = pose.rightAnkle,
                    toe = pose.rightToe,
                    unit = unit,
                    limbScale = pose.rightLegScale,
                    limbDepth = pose.rightLegDepth,
                    isHighlighted = pose.highlightRightLeg,
                    highlightColor = activeGlow,
                    shoeAccent = accentColor,
                    facingSign = pose.facingSign,
                    profileTurn = pose.profileTurn,
                    isLeftLeg = false,
                    lightPreset = lightPreset
                )
                AvatarRenderLayer.TORSO -> drawPhotorealTorso(
                    path = scratchPath,
                    pose = pose,
                    unit = unit,
                    trimColor = activeGlow,
                    lightPreset = lightPreset
                )
                AvatarRenderLayer.HEAD -> drawPhotorealHead(
                    path = scratchPath,
                    pose = pose,
                    unit = unit,
                    blinkFactor = blinkFactor,
                    headbandColor = activeGlow,
                    lightPreset = lightPreset
                )
                AvatarRenderLayer.LEFT_ARM -> drawPhotorealArm(
                    path = scratchPath,
                    shoulder = pose.leftShoulder,
                    elbow = pose.leftElbow,
                    hand = pose.leftHand,
                    unit = unit,
                    limbScale = pose.leftArmScale,
                    limbDepth = pose.leftArmDepth,
                    isHighlighted = pose.highlightLeftArm,
                    highlightColor = partnerGlow,
                    facingSign = pose.facingSign,
                    profileTurn = pose.profileTurn,
                    isLeftArm = true,
                    lightPreset = lightPreset
                )
                AvatarRenderLayer.RIGHT_ARM -> drawPhotorealArm(
                    path = scratchPath,
                    shoulder = pose.rightShoulder,
                    elbow = pose.rightElbow,
                    hand = pose.rightHand,
                    unit = unit,
                    limbScale = pose.rightArmScale,
                    limbDepth = pose.rightArmDepth,
                    isHighlighted = pose.highlightRightArm,
                    highlightColor = partnerGlow,
                    facingSign = pose.facingSign,
                    profileTurn = pose.profileTurn,
                    isLeftArm = false,
                    lightPreset = lightPreset
                )
            }
        }

        // 8. Target muscle pulse focus rings
        val pulse = (sin(phase * 2f) + 1f) * 0.5f
        drawMuscleFocus(
            center = pose.focusPoint,
            accentColor = activeGlow,
            secondaryColor = partnerGlow,
            unit = unit,
            pulse = pulse
        )
        pose.secondaryFocusPoint?.let { second ->
            drawMuscleFocus(
                center = second,
                accentColor = partnerGlow,
                secondaryColor = activeGlow,
                unit = unit * 0.72f,
                pulse = 1f - pulse
            )
        }

        // 9. Floating L / R callout badges
        if (showCalloutBadges) {
            pose.leftRightCallouts.forEach { callout ->
                drawLimbCalloutBadge(
                    anchor = callout.anchor,
                    label = callout.label,
                    isPrimary = callout.isPrimary,
                    accentColor = activeGlow,
                    partnerColor = partnerGlow,
                    surfaceColor = bodyColor,
                    paint = badgeTextPaint
                )
            }
        }
    }
}
