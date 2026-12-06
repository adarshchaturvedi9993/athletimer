package com.example.ui.components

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
import androidx.compose.ui.unit.dp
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
    showCalloutBadges: Boolean = true,
    modifier: Modifier = Modifier
) {
    // Reusable scratch Path & Paint objects to keep 60fps rendering lightweight on low-end devices
    val scratchPath = remember { Path() }
    val badgeTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width * 0.48f
        val groundY = size.height * 0.85f
        val unit = size.minDimension * 0.242f
        val activeGlow = if (isCoolDown) secondaryColor else accentColor
        val partnerGlow = if (isCoolDown) accentColor else secondaryColor

        val wrappedPhase = ((phase % (2f * PI.toFloat())) + 2f * PI.toFloat()) % (2f * PI.toFloat())
        val blinkFactor = if (wrappedPhase in 5.75f..6.12f) {
            sin(((wrappedPhase - 5.75f) / 0.37f) * PI.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val pose = computeHumanPose(type, phase, activeSide, cx, groundY, unit)

        // 1. Studio spotlight cone, horizon, perspective track floor & mat
        drawStudioEnvironment(
            cx = cx,
            groundY = groundY,
            unit = unit,
            activeGlow = activeGlow,
            guideColor = guideColor,
            hasFloorMat = pose.hasFloorMat
        )

        // 2. Subtle mirror floor reflection of feet/ankles
        drawFloorReflection(
            pose = pose,
            groundY = groundY,
            unit = unit
        )

        // 3. Optional wall/support bar prop with 3D studio bevel highlight
        if (pose.propLineStart != null && pose.propLineEnd != null) {
            drawLine(
                color = guideColor.copy(alpha = 0.92f),
                start = pose.propLineStart,
                end = pose.propLineEnd,
                strokeWidth = 6.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(pose.propLineStart.x + 1.5.dp.toPx(), pose.propLineStart.y),
                end = Offset(pose.propLineEnd.x + 1.5.dp.toPx(), pose.propLineEnd.y),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 4. Dynamic soft ground contact shadow oval
        val shadowWidth = unit * 1.12f * pose.shadowSpread
        val shadowHeight = unit * 0.20f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.38f),
                    Color.Black.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(pose.shadowCenterX, groundY + shadowHeight * 0.25f),
                radius = shadowWidth * 0.72f
            ),
            topLeft = Offset(pose.shadowCenterX - shadowWidth * 0.5f, groundY - shadowHeight * 0.25f),
            size = Size(shadowWidth, shadowHeight)
        )

        // 5. Trajectory arcs & linear motion guide arrows
        if (pose.arcCenter != null && pose.arcRadius > 0f) {
            drawArc(
                color = activeGlow.copy(alpha = 0.50f),
                startAngle = pose.arcStartAngle,
                sweepAngle = pose.arcSweepAngle,
                useCenter = false,
                topLeft = Offset(pose.arcCenter.x - pose.arcRadius, pose.arcCenter.y - pose.arcRadius),
                size = Size(pose.arcRadius * 2f, pose.arcRadius * 2f),
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f))
                )
            )
            drawArcArrowHead(
                center = pose.arcCenter,
                radius = pose.arcRadius,
                angleDeg = pose.arcStartAngle,
                directionSign = -1f,
                color = activeGlow,
                arrowSize = unit * 0.12f
            )
            drawArcArrowHead(
                center = pose.arcCenter,
                radius = pose.arcRadius,
                angleDeg = pose.arcStartAngle + pose.arcSweepAngle,
                directionSign = 1f,
                color = activeGlow,
                arrowSize = unit * 0.12f
            )
        }

        if (pose.motionArrowStart != null && pose.motionArrowEnd != null) {
            drawLinearGuideArrow(
                start = pose.motionArrowStart,
                end = pose.motionArrowEnd,
                color = activeGlow,
                arrowSize = unit * 0.11f
            )
        }

        // 6. Breathing chest halo (for cool-down recovery breath exercises)
        pose.breathingProgress?.let { breath ->
            val haloRadius = unit * (0.36f + breath * 0.28f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        partnerGlow.copy(alpha = 0.24f + breath * 0.16f),
                        Color.Transparent
                    ),
                    center = pose.chestCenter,
                    radius = haloRadius * 1.45f
                ),
                radius = haloRadius * 1.45f,
                center = pose.chestCenter
            )
            drawCircle(
                color = partnerGlow.copy(alpha = 0.46f - breath * 0.16f),
                radius = haloRadius,
                center = pose.chestCenter,
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        // 7. Subtle fluid motion trail for dynamic warm-ups
        if (pose.showTrail) {
            listOf(0.40f to 0.07f, 0.19f to 0.14f).forEach { (lag, alpha) ->
                val ghost = computeHumanPose(type, phase - lag, activeSide, cx, groundY, unit)
                val ghostHip = if (ghost.highlightLeftLeg) ghost.leftHip else ghost.rightHip
                val ghostKnee = if (ghost.highlightLeftLeg) ghost.leftKnee else ghost.rightKnee
                val ghostAnkle = if (ghost.highlightLeftLeg) ghost.leftAnkle else ghost.rightAnkle
                drawOrganicMuscleSegment(
                    path = scratchPath,
                    start = ghostHip,
                    end = ghostKnee,
                    startR = unit * 0.17f,
                    midR = unit * 0.15f,
                    endR = unit * 0.115f,
                    midRatio = 0.40f,
                    lightColor = activeGlow.copy(alpha = alpha),
                    midColor = activeGlow.copy(alpha = alpha),
                    shadowColor = activeGlow.copy(alpha = alpha * 0.7f)
                )
                drawOrganicMuscleSegment(
                    path = scratchPath,
                    start = ghostKnee,
                    end = ghostAnkle,
                    startR = unit * 0.115f,
                    midR = unit * 0.13f,
                    endR = unit * 0.08f,
                    midRatio = 0.34f,
                    lightColor = activeGlow.copy(alpha = alpha),
                    midColor = activeGlow.copy(alpha = alpha),
                    shadowColor = activeGlow.copy(alpha = alpha * 0.7f)
                )
            }
        }

        // 8. Depth-ordered photorealistic 3D athlete anatomy
        // Back arm
        if (pose.leftArmInFront) {
            drawPhotorealArm(
                path = scratchPath,
                shoulder = pose.rightShoulder,
                elbow = pose.rightElbow,
                hand = pose.rightHand,
                unit = unit,
                isNearLayer = false,
                isHighlighted = pose.highlightRightArm,
                highlightColor = partnerGlow
            )
        } else {
            drawPhotorealArm(
                path = scratchPath,
                shoulder = pose.leftShoulder,
                elbow = pose.leftElbow,
                hand = pose.leftHand,
                unit = unit,
                isNearLayer = false,
                isHighlighted = pose.highlightLeftArm,
                highlightColor = partnerGlow
            )
        }

        // Back leg
        if (pose.leftLegInFront) {
            drawPhotorealLeg(
                path = scratchPath,
                hip = pose.rightHip,
                knee = pose.rightKnee,
                ankle = pose.rightAnkle,
                toe = pose.rightToe,
                unit = unit,
                isNearLayer = false,
                isHighlighted = pose.highlightRightLeg,
                highlightColor = activeGlow,
                shoeAccent = accentColor
            )
        } else {
            drawPhotorealLeg(
                path = scratchPath,
                hip = pose.leftHip,
                knee = pose.leftKnee,
                ankle = pose.leftAnkle,
                toe = pose.leftToe,
                unit = unit,
                isNearLayer = false,
                isHighlighted = pose.highlightLeftLeg,
                highlightColor = activeGlow,
                shoeAccent = accentColor
            )
        }

        // Fitted performance torso
        drawPhotorealTorso(
            path = scratchPath,
            pose = pose,
            unit = unit,
            trimColor = activeGlow
        )

        // Front leg
        if (pose.leftLegInFront) {
            drawPhotorealLeg(
                path = scratchPath,
                hip = pose.leftHip,
                knee = pose.leftKnee,
                ankle = pose.leftAnkle,
                toe = pose.leftToe,
                unit = unit,
                isNearLayer = true,
                isHighlighted = pose.highlightLeftLeg,
                highlightColor = activeGlow,
                shoeAccent = accentColor
            )
        } else {
            drawPhotorealLeg(
                path = scratchPath,
                hip = pose.rightHip,
                knee = pose.rightKnee,
                ankle = pose.rightAnkle,
                toe = pose.rightToe,
                unit = unit,
                isNearLayer = true,
                isHighlighted = pose.highlightRightLeg,
                highlightColor = activeGlow,
                shoeAccent = accentColor
            )
        }

        // Sculpted head & expressive face with natural eye blink
        drawPhotorealHead(
            path = scratchPath,
            pose = pose,
            unit = unit,
            blinkFactor = blinkFactor,
            headbandColor = activeGlow
        )

        // Front arm
        if (pose.leftArmInFront) {
            drawPhotorealArm(
                path = scratchPath,
                shoulder = pose.leftShoulder,
                elbow = pose.leftElbow,
                hand = pose.leftHand,
                unit = unit,
                isNearLayer = true,
                isHighlighted = pose.highlightLeftArm,
                highlightColor = partnerGlow
            )
        } else {
            drawPhotorealArm(
                path = scratchPath,
                shoulder = pose.rightShoulder,
                elbow = pose.rightElbow,
                hand = pose.rightHand,
                unit = unit,
                isNearLayer = true,
                isHighlighted = pose.highlightRightArm,
                highlightColor = partnerGlow
            )
        }

        // 9. Target muscle pulse focus rings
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

        // 10. Floating L / R callout badges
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
