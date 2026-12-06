package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ExerciseAnimType {
    // Pre-run 5 Warm-Up exercises
    LEG_SWINGS,
    QUAD_STRETCH,
    CALF_RAISES,
    HAMSTRING_SWEEP,
    HIGH_KNEE_MARCH,

    // Post-run 7 Cool-Down exercises (~10 min)
    RECOVERY_WALK_BREATH,
    WALL_CALF_STRETCH,
    HIP_FLEXOR_LUNGE,
    HAMSTRING_HOLD,
    STANDING_QUAD_HOLD,
    FIGURE_FOUR_GLUTE,
    SPINE_ROLL_FOLD
}

enum class ActiveSide {
    RIGHT,
    LEFT,
    BOTH,
    ALTERNATING
}

internal data class LimbCallout(
    val anchor: Offset,
    val label: String,
    val isPrimary: Boolean
)

internal data class HumanAvatarPose(
    val pelvisCenter: Offset,
    val leftHip: Offset,
    val rightHip: Offset,
    val spineMid: Offset,
    val chestCenter: Offset,
    val leftShoulder: Offset,
    val rightShoulder: Offset,
    val neckBase: Offset,
    val headCenter: Offset,
    val headAngleRad: Float,
    /** -1f = facing Left, +1f = facing Right */
    val facingSign: Float,
    /** 0f = full front camera, 0.55f = 3/4 studio view, 0.92f = side profile */
    val profileTurn: Float,
    // Left side anatomy
    val leftKnee: Offset,
    val leftAnkle: Offset,
    val leftToe: Offset,
    val leftElbow: Offset,
    val leftHand: Offset,
    // Right side anatomy
    val rightKnee: Offset,
    val rightAnkle: Offset,
    val rightToe: Offset,
    val rightElbow: Offset,
    val rightHand: Offset,
    // Depth sorting: true if Left side is closer to viewer
    val leftArmInFront: Boolean,
    val leftLegInFront: Boolean,
    // Highlight & guidance overlays
    val highlightLeftLeg: Boolean = false,
    val highlightRightLeg: Boolean = false,
    val highlightLeftArm: Boolean = false,
    val highlightRightArm: Boolean = false,
    val focusPoint: Offset,
    val secondaryFocusPoint: Offset? = null,
    val leftRightCallouts: List<LimbCallout> = emptyList(),
    val shadowCenterX: Float,
    val shadowSpread: Float = 1f,
    val propLineStart: Offset? = null,
    val propLineEnd: Offset? = null,
    val hasFloorMat: Boolean = false,
    val arcCenter: Offset? = null,
    val arcRadius: Float = 0f,
    val arcStartAngle: Float = 0f,
    val arcSweepAngle: Float = 0f,
    val motionArrowStart: Offset? = null,
    val motionArrowEnd: Offset? = null,
    val breathingProgress: Float? = null,
    val showTrail: Boolean = false
)

internal fun computeHumanPose(
    type: ExerciseAnimType,
    phase: Float,
    activeSide: ActiveSide,
    cx: Float,
    groundY: Float,
    unit: Float
): HumanAvatarPose {
    val wrapped = ((phase % (2f * PI.toFloat())) + 2f * PI.toFloat()) % (2f * PI.toFloat())
    val osc = sin(phase) // -1..1
    val smoothPulse = (osc + 1f) * 0.5f // 0..1
    val breath = (sin(phase * 0.75f) + 1f) * 0.5f // 0..1

    val torsoLen = unit * 0.94f
    val neckHeadDist = unit * 0.39f
    val isLeftActive = activeSide == ActiveSide.LEFT
    val dir = if (isLeftActive) -1f else 1f

    // 3/4 camera perspective helper: computes front/back hip & shoulder separation
    fun shoulderOffset(center: Offset, turn: Float, facing: Float, slopeX: Float = 0f, slopeY: Float = 0f): Pair<Offset, Offset> {
        val halfW = unit * (0.23f * (1f - turn * 0.62f)).coerceAtLeast(0.06f)
        val depthY = unit * 0.025f * turn
        // If facing Right (+1), Left shoulder is further/slightly higher-back, Right is nearer; mirrored when facing Left
        val left = Offset(center.x - halfW + slopeX * 0.3f, center.y - depthY * facing + slopeY)
        val right = Offset(center.x + halfW + slopeX * 0.3f, center.y + depthY * facing + slopeY)
        return left to right
    }

    fun hipOffset(center: Offset, turn: Float, facing: Float): Pair<Offset, Offset> {
        val halfW = unit * (0.14f * (1f - turn * 0.52f)).coerceAtLeast(0.045f)
        val depthY = unit * 0.015f * turn
        val left = Offset(center.x - halfW, center.y - depthY * facing)
        val right = Offset(center.x + halfW, center.y + depthY * facing)
        return left to right
    }

    // Natural subtle idle torso breathing micro-motion
    val chestLift = breath * unit * 0.016f

    return when (type) {
        ExerciseAnimType.LEG_SWINGS -> {
            // Athlete in 3/4 side view holding wall/bar with support arm while active leg swings smoothly
            val turn = 0.72f
            val wallX = cx - dir * unit * 0.96f
            val pelvisShiftX = osc * dir * unit * 0.03f
            val hip = Offset(cx + pelvisShiftX, groundY - unit * 1.30f - chestLift * 0.3f)
            val spineLean = -osc * 0.055f * dir // Subtle natural athletic counterbalance
            val spineMid = Offset(hip.x + sin(spineLean) * torsoLen * 0.48f, hip.y - cos(spineLean) * torsoLen * 0.48f)
            val chest = Offset(hip.x + sin(spineLean) * torsoLen * 0.74f, hip.y - cos(spineLean) * torsoLen * 0.74f)
            val neckBase = Offset(hip.x + sin(spineLean) * torsoLen, hip.y - cos(spineLean) * torsoLen - chestLift)
            val head = Offset(neckBase.x + dir * unit * 0.035f, neckBase.y - neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, dir)
            val (lHip, rHip) = hipOffset(hip, turn, dir)
            val activeHip = if (isLeftActive) lHip else rHip
            val supportHip = if (isLeftActive) rHip else lHip
            val supportShoulder = if (isLeftActive) rShoulder else lShoulder
            val freeShoulder = if (isLeftActive) lShoulder else rShoulder

            val swing = osc * 0.74f * dir
            val thigh = unit * 0.65f
            val shin = unit * 0.61f
            val kneeLag = if (osc * dir < 0f) osc * 0.14f * dir else 0f // natural slight knee soften on backswing
            val activeKnee = Offset(activeHip.x + sin(swing) * thigh, activeHip.y + cos(swing) * thigh)
            val activeAnkle = Offset(activeKnee.x + sin(swing * 1.04f - kneeLag) * shin, activeKnee.y + cos(swing * 1.04f - kneeLag) * shin)
            val activeToe = Offset(activeAnkle.x + dir * cos(swing) * unit * 0.21f, activeAnkle.y - dir * sin(swing) * unit * 0.14f)

            val supportKnee = Offset(supportHip.x - dir * unit * 0.02f, groundY - unit * 0.64f)
            val supportAnkle = Offset(supportHip.x - dir * unit * 0.04f, groundY - unit * 0.06f)
            val supportToe = Offset(supportAnkle.x + dir * unit * 0.22f, groundY - unit * 0.03f)

            val supportElbow = Offset((supportShoulder.x + wallX) * 0.52f, supportShoulder.y + unit * 0.15f)
            val supportHand = Offset(wallX + dir * unit * 0.04f, supportShoulder.y + unit * 0.09f)
            val freeElbow = Offset(freeShoulder.x + dir * unit * 0.22f, freeShoulder.y + unit * 0.34f)
            val freeHand = Offset(freeShoulder.x + dir * unit * 0.18f, hip.y - unit * 0.05f)

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = spineLean * 0.4f,
                facingSign = dir,
                profileTurn = turn,
                leftKnee = if (isLeftActive) activeKnee else supportKnee,
                leftAnkle = if (isLeftActive) activeAnkle else supportAnkle,
                leftToe = if (isLeftActive) activeToe else supportToe,
                leftElbow = if (isLeftActive) freeElbow else supportElbow,
                leftHand = if (isLeftActive) freeHand else supportHand,
                rightKnee = if (isLeftActive) supportKnee else activeKnee,
                rightAnkle = if (isLeftActive) supportAnkle else activeAnkle,
                rightToe = if (isLeftActive) supportToe else activeToe,
                rightElbow = if (isLeftActive) supportElbow else freeElbow,
                rightHand = if (isLeftActive) supportHand else freeHand,
                leftArmInFront = isLeftActive,
                leftLegInFront = isLeftActive,
                highlightLeftLeg = isLeftActive,
                highlightRightLeg = !isLeftActive,
                highlightLeftArm = !isLeftActive,
                highlightRightArm = isLeftActive,
                focusPoint = Offset((activeHip.x + activeKnee.x) * 0.5f, (activeHip.y + activeKnee.y) * 0.5f),
                secondaryFocusPoint = supportHand,
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset(activeAnkle.x, activeAnkle.y - unit * 0.28f),
                        label = if (isLeftActive) "L LEG SWING" else "R LEG SWING",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset(supportHand.x + dir * unit * 0.30f, supportHand.y - unit * 0.22f),
                        label = if (isLeftActive) "R HAND HOLD" else "L HAND HOLD",
                        isPrimary = false
                    )
                ),
                shadowCenterX = cx + osc * unit * 0.12f,
                shadowSpread = 1.10f,
                propLineStart = Offset(wallX, groundY),
                propLineEnd = Offset(wallX, groundY - unit * 2.15f),
                arcCenter = activeHip,
                arcRadius = unit * 1.18f,
                arcStartAngle = 45f,
                arcSweepAngle = 90f,
                showTrail = true
            )
        }

        ExerciseAnimType.QUAD_STRETCH,
        ExerciseAnimType.STANDING_QUAD_HOLD -> {
            val turn = 0.68f
            val gentlePull = if (type == ExerciseAnimType.STANDING_QUAD_HOLD) breath * 0.45f else smoothPulse
            val balanceSway = sin(wrapped * 0.5f) * unit * 0.015f
            val hip = Offset(cx + balanceSway, groundY - unit * 1.30f - chestLift * 0.3f)
            val spineMid = Offset(hip.x + dir * unit * 0.01f, hip.y - torsoLen * 0.48f)
            val chest = Offset(hip.x + dir * unit * 0.015f, hip.y - torsoLen * 0.74f)
            val neckBase = Offset(hip.x + dir * unit * 0.01f, hip.y - torsoLen - chestLift)
            val head = Offset(neckBase.x + dir * unit * 0.03f, neckBase.y - neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, dir)
            val (lHip, rHip) = hipOffset(hip, turn, dir)
            val activeHip = if (isLeftActive) lHip else rHip
            val supportHip = if (isLeftActive) rHip else lHip
            val grabShoulder = if (isLeftActive) lShoulder else rShoulder
            val balanceShoulder = if (isLeftActive) rShoulder else lShoulder

            val activeKnee = Offset(activeHip.x + dir * unit * 0.04f, activeHip.y + unit * 0.66f)
            val activeAnkle = Offset(
                activeKnee.x - dir * unit * (0.48f + gentlePull * 0.16f),
                activeKnee.y - unit * (0.44f + gentlePull * 0.15f)
            )
            val activeToe = Offset(activeAnkle.x - dir * unit * 0.14f, activeAnkle.y + unit * 0.08f)

            val supportKnee = Offset(supportHip.x + dir * unit * 0.04f, groundY - unit * 0.64f)
            val supportAnkle = Offset(supportHip.x, groundY - unit * 0.06f)
            val supportToe = Offset(supportAnkle.x + dir * unit * 0.22f, groundY - unit * 0.03f)

            val grabElbow = Offset(grabShoulder.x - dir * unit * 0.22f, grabShoulder.y + unit * 0.42f)
            val grabHand = activeAnkle
            val balanceElbow = Offset(balanceShoulder.x + dir * unit * 0.25f, balanceShoulder.y + unit * 0.22f)
            val balanceHand = Offset(balanceShoulder.x + dir * unit * 0.44f, balanceShoulder.y + unit * 0.04f)

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = 0f,
                facingSign = dir,
                profileTurn = turn,
                leftKnee = if (isLeftActive) activeKnee else supportKnee,
                leftAnkle = if (isLeftActive) activeAnkle else supportAnkle,
                leftToe = if (isLeftActive) activeToe else supportToe,
                leftElbow = if (isLeftActive) grabElbow else balanceElbow,
                leftHand = if (isLeftActive) grabHand else balanceHand,
                rightKnee = if (isLeftActive) supportKnee else activeKnee,
                rightAnkle = if (isLeftActive) supportAnkle else activeAnkle,
                rightToe = if (isLeftActive) supportToe else activeToe,
                rightElbow = if (isLeftActive) balanceElbow else grabElbow,
                rightHand = if (isLeftActive) balanceHand else grabHand,
                leftArmInFront = isLeftActive,
                leftLegInFront = isLeftActive,
                highlightLeftLeg = isLeftActive,
                highlightRightLeg = !isLeftActive,
                highlightLeftArm = isLeftActive,
                highlightRightArm = !isLeftActive,
                focusPoint = Offset((activeHip.x + activeKnee.x) * 0.5f, (activeHip.y + activeKnee.y) * 0.5f),
                secondaryFocusPoint = activeAnkle,
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset(activeAnkle.x - dir * unit * 0.22f, activeAnkle.y - unit * 0.26f),
                        label = if (isLeftActive) "L FOOT · L HAND" else "R FOOT · R HAND",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset(supportAnkle.x + dir * unit * 0.30f, supportAnkle.y - unit * 0.16f),
                        label = if (isLeftActive) "R FOOT STAND" else "L FOOT STAND",
                        isPrimary = false
                    )
                ),
                shadowCenterX = cx - dir * unit * 0.06f,
                motionArrowStart = Offset(activeAnkle.x, activeAnkle.y + unit * 0.22f),
                motionArrowEnd = Offset(activeAnkle.x, activeAnkle.y - unit * 0.20f),
                breathingProgress = if (type == ExerciseAnimType.STANDING_QUAD_HOLD) breath else null
            )
        }

        ExerciseAnimType.CALF_RAISES -> {
            // Athletic 3/4 front view showing both calves contracting symmetrically
            val turn = 0.22f
            val rise = smoothPulse * smoothPulse * unit * 0.28f // crisp top contraction curve
            val ankleY = groundY - rise - unit * 0.06f
            val hip = Offset(cx, ankleY - unit * 1.24f)
            val spineMid = Offset(cx, hip.y - torsoLen * 0.48f)
            val chest = Offset(cx, hip.y - torsoLen * 0.74f)
            val neckBase = Offset(cx, hip.y - torsoLen - chestLift)
            val head = Offset(cx, neckBase.y - neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, 1f)
            val (lHip, rHip) = hipOffset(hip, turn, 1f)

            val lKnee = Offset(cx - unit * 0.16f, (lHip.y + ankleY) * 0.5f)
            val lAnkle = Offset(cx - unit * 0.17f, ankleY)
            val lToe = Offset(lAnkle.x - unit * 0.10f, groundY - unit * 0.03f)

            val rKnee = Offset(cx + unit * 0.16f, (rHip.y + ankleY) * 0.5f)
            val rAnkle = Offset(cx + unit * 0.17f, ankleY)
            val rToe = Offset(rAnkle.x + unit * 0.10f, groundY - unit * 0.03f)

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = 0f,
                facingSign = 1f,
                profileTurn = turn,
                leftKnee = lKnee,
                leftAnkle = lAnkle,
                leftToe = lToe,
                leftElbow = Offset(lShoulder.x - unit * 0.13f, lShoulder.y + unit * 0.36f),
                leftHand = Offset(lShoulder.x - unit * 0.12f, hip.y + unit * 0.06f),
                rightKnee = rKnee,
                rightAnkle = rAnkle,
                rightToe = rToe,
                rightElbow = Offset(rShoulder.x + unit * 0.13f, rShoulder.y + unit * 0.36f),
                rightHand = Offset(rShoulder.x + unit * 0.12f, hip.y + unit * 0.06f),
                leftArmInFront = false,
                leftLegInFront = false,
                highlightLeftLeg = true,
                highlightRightLeg = true,
                focusPoint = Offset((rKnee.x + rAnkle.x) * 0.5f, (rKnee.y + rAnkle.y) * 0.5f),
                secondaryFocusPoint = Offset((lKnee.x + lAnkle.x) * 0.5f, (lKnee.y + lAnkle.y) * 0.5f),
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset(lAnkle.x - unit * 0.44f, lAnkle.y - unit * 0.04f),
                        label = "L HEEL UP",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset(rAnkle.x + unit * 0.46f, rAnkle.y - unit * 0.04f),
                        label = "R HEEL UP",
                        isPrimary = true
                    )
                ),
                shadowCenterX = cx,
                shadowSpread = 1f - rise / (unit * 1.1f),
                motionArrowStart = Offset(cx + unit * 0.72f, groundY - unit * 0.08f),
                motionArrowEnd = Offset(cx + unit * 0.72f, groundY - unit * 0.55f),
                showTrail = true
            )
        }

        ExerciseAnimType.HAMSTRING_SWEEP,
        ExerciseAnimType.HAMSTRING_HOLD -> {
            val turn = 0.74f
            val hinge = if (type == ExerciseAnimType.HAMSTRING_SWEEP) smoothPulse else 0.78f + breath * 0.16f
            val hip = Offset(cx - dir * unit * (0.18f + hinge * 0.10f), groundY - unit * (1.16f - hinge * 0.04f))
            val leanAngle = hinge * 0.92f * dir
            val spineMid = Offset(hip.x + sin(leanAngle) * torsoLen * 0.48f, hip.y - cos(leanAngle) * torsoLen * 0.48f)
            val chest = Offset(hip.x + sin(leanAngle) * torsoLen * 0.74f, hip.y - cos(leanAngle) * torsoLen * 0.74f)
            val neckBase = Offset(hip.x + sin(leanAngle) * torsoLen, hip.y - cos(leanAngle) * torsoLen)
            val head = Offset(neckBase.x + sin(leanAngle * 0.78f) * neckHeadDist, neckBase.y - cos(leanAngle * 0.78f) * neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, dir)
            val (lHip, rHip) = hipOffset(hip, turn, dir)
            val activeHip = if (isLeftActive) lHip else rHip
            val supportHip = if (isLeftActive) rHip else lHip

            val supportKnee = Offset(supportHip.x - dir * unit * 0.10f, groundY - unit * 0.58f)
            val supportAnkle = Offset(supportHip.x - dir * unit * 0.05f, groundY - unit * 0.06f)
            val supportToe = Offset(supportAnkle.x + dir * unit * 0.21f, groundY - unit * 0.03f)

            val activeAnkle = Offset(cx + dir * unit * 0.70f, groundY - unit * 0.07f)
            val activeKnee = Offset((activeHip.x + activeAnkle.x) * 0.5f, (activeHip.y + activeAnkle.y) * 0.5f)
            val activeToe = Offset(activeAnkle.x + dir * unit * 0.14f, groundY - unit * 0.24f)

            val handBaseX = cx + dir * unit * (0.28f + hinge * 0.36f)
            val handBaseY = neckBase.y + unit * (0.48f + hinge * 0.44f)
            val lHand = Offset(handBaseX - unit * 0.055f, handBaseY - unit * 0.02f)
            val rHand = Offset(handBaseX + unit * 0.055f, handBaseY + unit * 0.02f)
            val lElbow = Offset((lShoulder.x + lHand.x) * 0.52f, (lShoulder.y + lHand.y) * 0.50f)
            val rElbow = Offset((rShoulder.x + rHand.x) * 0.52f, (rShoulder.y + rHand.y) * 0.50f)

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = leanAngle * 0.65f,
                facingSign = dir,
                profileTurn = turn,
                leftKnee = if (isLeftActive) activeKnee else supportKnee,
                leftAnkle = if (isLeftActive) activeAnkle else supportAnkle,
                leftToe = if (isLeftActive) activeToe else supportToe,
                leftElbow = lElbow,
                leftHand = lHand,
                rightKnee = if (isLeftActive) supportKnee else activeKnee,
                rightAnkle = if (isLeftActive) supportAnkle else activeAnkle,
                rightToe = if (isLeftActive) supportToe else activeToe,
                rightElbow = rElbow,
                rightHand = rHand,
                leftArmInFront = isLeftActive,
                leftLegInFront = isLeftActive,
                highlightLeftLeg = isLeftActive,
                highlightRightLeg = !isLeftActive,
                highlightLeftArm = true,
                highlightRightArm = true,
                focusPoint = activeKnee,
                secondaryFocusPoint = Offset(handBaseX, handBaseY),
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset(activeAnkle.x, activeAnkle.y - unit * 0.34f),
                        label = if (isLeftActive) "L HEEL FORWARD" else "R HEEL FORWARD",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset(handBaseX, handBaseY - unit * 0.24f),
                        label = "BOTH HANDS SWEEP",
                        isPrimary = false
                    )
                ),
                shadowCenterX = cx + dir * unit * 0.16f,
                shadowSpread = 1.28f,
                breathingProgress = if (type == ExerciseAnimType.HAMSTRING_HOLD) breath else null,
                showTrail = type == ExerciseAnimType.HAMSTRING_SWEEP
            )
        }

        ExerciseAnimType.HIGH_KNEE_MARCH -> {
            // Dynamic 3/4 athletic sprint march: Left Knee + Right Arm drive, then Right Knee + Left Arm drive
            val turn = 0.52f
            val lLift = osc.coerceAtLeast(0f)
            val rLift = (-osc).coerceAtLeast(0f)
            val leftDriving = lLift >= rLift
            val bounce = (lLift + rLift) * unit * 0.055f

            val hip = Offset(cx, groundY - unit * 1.28f - bounce)
            val spineMid = Offset(hip.x + unit * 0.025f, hip.y - torsoLen * 0.48f)
            val chest = Offset(hip.x + unit * 0.04f, hip.y - torsoLen * 0.74f)
            val neckBase = Offset(hip.x + unit * 0.045f, hip.y - torsoLen - chestLift)
            val head = Offset(neckBase.x + unit * 0.03f, neckBase.y - neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, 1f)
            val (lHip, rHip) = hipOffset(hip, turn, 1f)

            val lKnee = Offset(lHip.x + unit * (0.04f + lLift * 0.44f), lHip.y + unit * (0.62f - lLift * 0.64f))
            val lAnkle = Offset(
                if (lLift > 0.05f) lKnee.x - unit * 0.05f else lHip.x,
                if (lLift > 0.05f) lKnee.y + unit * 0.55f else groundY - unit * 0.06f
            )
            val lToe = Offset(lAnkle.x + unit * 0.20f, lAnkle.y + unit * 0.02f)

            val rKnee = Offset(rHip.x + unit * (0.04f + rLift * 0.44f), rHip.y + unit * (0.62f - rLift * 0.64f))
            val rAnkle = Offset(
                if (rLift > 0.05f) rKnee.x - unit * 0.05f else rHip.x,
                if (rLift > 0.05f) rKnee.y + unit * 0.55f else groundY - unit * 0.06f
            )
            val rToe = Offset(rAnkle.x + unit * 0.20f, rAnkle.y + unit * 0.02f)

            val armSwing = osc * unit * 0.34f
            val lElbow = Offset(lShoulder.x - armSwing * 0.52f, lShoulder.y + unit * 0.40f)
            val rElbow = Offset(rShoulder.x + armSwing * 0.52f, rShoulder.y + unit * 0.40f)
            val lHand = Offset(lShoulder.x + unit * 0.14f - armSwing, lShoulder.y + unit * 0.22f + lLift * 0.08f)
            val rHand = Offset(rShoulder.x + unit * 0.16f + armSwing, rShoulder.y + unit * 0.22f + rLift * 0.08f)

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = 0f,
                facingSign = 1f,
                profileTurn = turn,
                leftKnee = lKnee,
                leftAnkle = lAnkle,
                leftToe = lToe,
                leftElbow = lElbow,
                leftHand = lHand,
                rightKnee = rKnee,
                rightAnkle = rAnkle,
                rightToe = rToe,
                rightElbow = rElbow,
                rightHand = rHand,
                leftArmInFront = !leftDriving,
                leftLegInFront = leftDriving,
                highlightLeftLeg = leftDriving,
                highlightRightLeg = !leftDriving,
                highlightLeftArm = !leftDriving,
                highlightRightArm = leftDriving,
                focusPoint = if (leftDriving) lKnee else rKnee,
                secondaryFocusPoint = if (leftDriving) rHand else lHand,
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset((if (leftDriving) lKnee.x else rKnee.x) + unit * 0.45f, if (leftDriving) lKnee.y else rKnee.y),
                        label = if (leftDriving) "L KNEE UP" else "R KNEE UP",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset((if (leftDriving) rHand.x else lHand.x) + unit * 0.42f, (if (leftDriving) rHand.y else lHand.y) - unit * 0.16f),
                        label = if (leftDriving) "R ARM DRIVE" else "L ARM DRIVE",
                        isPrimary = false
                    )
                ),
                shadowCenterX = cx,
                shadowSpread = 1.10f,
                showTrail = true
            )
        }

        ExerciseAnimType.RECOVERY_WALK_BREATH -> {
            val turn = 0.28f
            val stride = osc * 0.34f
            val hip = Offset(cx, groundY - unit * 1.28f - breath * unit * 0.045f)
            val spineMid = Offset(hip.x + unit * 0.015f, hip.y - torsoLen * 0.48f)
            val chest = Offset(hip.x + unit * 0.02f, hip.y - torsoLen * 0.74f)
            val neckBase = Offset(hip.x + unit * 0.025f, hip.y - torsoLen - chestLift)
            val head = Offset(neckBase.x + unit * 0.02f, neckBase.y - neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, 1f)
            val (lHip, rHip) = hipOffset(hip, turn, 1f)

            val lKnee = Offset(lHip.x + stride * unit * 0.52f, lHip.y + unit * 0.62f)
            val lAnkle = Offset(lHip.x + stride * unit * 0.86f, groundY - unit * 0.06f - maxOf(0f, osc) * unit * 0.08f)
            val lToe = Offset(lAnkle.x + unit * 0.18f, lAnkle.y + unit * 0.02f)

            val rKnee = Offset(rHip.x - stride * unit * 0.52f, rHip.y + unit * 0.62f)
            val rAnkle = Offset(rHip.x - stride * unit * 0.86f, groundY - unit * 0.06f - maxOf(0f, -osc) * unit * 0.08f)
            val rToe = Offset(rAnkle.x + unit * 0.18f, rAnkle.y + unit * 0.02f)

            val armLift = breath * 1.15f
            val lHand = Offset(lShoulder.x - unit * (0.28f + sin(breath * PI.toFloat()) * 0.12f), lShoulder.y + unit * (0.58f - armLift * 0.85f))
            val rHand = Offset(rShoulder.x + unit * (0.28f + sin(breath * PI.toFloat()) * 0.12f), rShoulder.y + unit * (0.58f - armLift * 0.85f))

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = -breath * 0.09f,
                facingSign = 1f,
                profileTurn = turn,
                leftKnee = lKnee,
                leftAnkle = lAnkle,
                leftToe = lToe,
                leftElbow = Offset((lShoulder.x + lHand.x) * 0.54f - unit * 0.06f, lShoulder.y + unit * (0.34f - armLift * 0.45f)),
                leftHand = lHand,
                rightKnee = rKnee,
                rightAnkle = rAnkle,
                rightToe = rToe,
                rightElbow = Offset((rShoulder.x + rHand.x) * 0.54f + unit * 0.06f, rShoulder.y + unit * (0.34f - armLift * 0.45f)),
                rightHand = rHand,
                leftArmInFront = false,
                leftLegInFront = osc >= 0f,
                highlightLeftArm = true,
                highlightRightArm = true,
                focusPoint = chest,
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset(lHand.x - unit * 0.26f, lHand.y),
                        label = "L ARM LIFT",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset(rHand.x + unit * 0.26f, rHand.y),
                        label = "R ARM LIFT",
                        isPrimary = true
                    )
                ),
                shadowCenterX = cx,
                shadowSpread = 1.15f,
                breathingProgress = breath,
                showTrail = true
            )
        }

        ExerciseAnimType.WALL_CALF_STRETCH -> {
            val turn = 0.72f
            val leanPulse = breath * 0.08f
            val wallX = cx + dir * unit * 0.94f
            val hip = Offset(cx - dir * unit * (0.18f - leanPulse), groundY - unit * 1.16f)
            val torsoAngle = (0.44f + leanPulse) * dir
            val spineMid = Offset(hip.x + sin(torsoAngle) * torsoLen * 0.48f, hip.y - cos(torsoAngle) * torsoLen * 0.48f)
            val chest = Offset(hip.x + sin(torsoAngle) * torsoLen * 0.74f, hip.y - cos(torsoAngle) * torsoLen * 0.74f)
            val neckBase = Offset(hip.x + sin(torsoAngle) * torsoLen, hip.y - cos(torsoAngle) * torsoLen)
            val head = Offset(neckBase.x + sin(torsoAngle) * neckHeadDist, neckBase.y - cos(torsoAngle) * neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, dir)
            val (lHip, rHip) = hipOffset(hip, turn, dir)
            val stretchedHip = if (isLeftActive) lHip else rHip

            val bentFrontKnee = Offset(cx + dir * unit * 0.34f, groundY - unit * 0.56f)
            val bentFrontAnkle = Offset(cx + dir * unit * 0.28f, groundY - unit * 0.06f)
            val bentFrontToe = Offset(bentFrontAnkle.x + dir * unit * 0.22f, groundY - unit * 0.03f)

            val stretchedBackAnkle = Offset(cx - dir * unit * 0.74f, groundY - unit * 0.06f)
            val stretchedBackKnee = Offset((stretchedHip.x + stretchedBackAnkle.x) * 0.5f, (stretchedHip.y + stretchedBackAnkle.y) * 0.5f)
            val stretchedBackToe = Offset(stretchedBackAnkle.x + dir * unit * 0.20f, groundY - unit * 0.03f)

            val lWallHand = Offset(wallX - dir * unit * 0.03f, lShoulder.y + unit * 0.04f)
            val rWallHand = Offset(wallX - dir * unit * 0.03f, rShoulder.y + unit * 0.14f)

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = torsoAngle * 0.55f,
                facingSign = dir,
                profileTurn = turn,
                leftKnee = if (isLeftActive) stretchedBackKnee else bentFrontKnee,
                leftAnkle = if (isLeftActive) stretchedBackAnkle else bentFrontAnkle,
                leftToe = if (isLeftActive) stretchedBackToe else bentFrontToe,
                leftElbow = Offset((lShoulder.x + lWallHand.x) * 0.52f, lShoulder.y + unit * 0.09f),
                leftHand = lWallHand,
                rightKnee = if (isLeftActive) bentFrontKnee else stretchedBackKnee,
                rightAnkle = if (isLeftActive) bentFrontAnkle else stretchedBackAnkle,
                rightToe = if (isLeftActive) bentFrontToe else stretchedBackToe,
                rightElbow = Offset((rShoulder.x + rWallHand.x) * 0.52f, rShoulder.y + unit * 0.16f),
                rightHand = rWallHand,
                leftArmInFront = isLeftActive,
                leftLegInFront = isLeftActive,
                highlightLeftLeg = isLeftActive,
                highlightRightLeg = !isLeftActive,
                highlightLeftArm = true,
                highlightRightArm = true,
                focusPoint = Offset((stretchedBackKnee.x + stretchedBackAnkle.x) * 0.5f, (stretchedBackKnee.y + stretchedBackAnkle.y) * 0.5f),
                secondaryFocusPoint = stretchedBackAnkle,
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset(stretchedBackAnkle.x, stretchedBackAnkle.y - unit * 0.34f),
                        label = if (isLeftActive) "L HEEL FLAT" else "R HEEL FLAT",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset(bentFrontKnee.x + dir * unit * 0.20f, bentFrontKnee.y - unit * 0.16f),
                        label = if (isLeftActive) "R KNEE BENT" else "L KNEE BENT",
                        isPrimary = false
                    )
                ),
                shadowCenterX = cx - dir * unit * 0.12f,
                shadowSpread = 1.38f,
                propLineStart = Offset(wallX, groundY),
                propLineEnd = Offset(wallX, groundY - unit * 2.12f),
                breathingProgress = breath
            )
        }

        ExerciseAnimType.HIP_FLEXOR_LUNGE -> {
            val turn = 0.70f
            val sink = breath * unit * 0.09f
            val hip = Offset(cx - dir * unit * 0.06f, groundY - unit * 0.80f + sink)
            val spineMid = Offset(hip.x - dir * unit * 0.01f, hip.y - torsoLen * 0.45f)
            val chest = Offset(hip.x - dir * unit * 0.015f, hip.y - torsoLen * 0.70f)
            val neckBase = Offset(hip.x - dir * unit * 0.02f, hip.y - torsoLen * 0.94f - chestLift)
            val head = Offset(neckBase.x + dir * unit * 0.02f, neckBase.y - neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, dir)
            val (lHip, rHip) = hipOffset(hip, turn, dir)

            val frontKnee = Offset(cx + dir * unit * 0.54f, groundY - unit * 0.60f + sink * 0.5f)
            val frontAnkle = Offset(cx + dir * unit * 0.54f, groundY - unit * 0.06f)
            val frontToe = Offset(frontAnkle.x + dir * unit * 0.22f, groundY - unit * 0.03f)

            val kneelBackKnee = Offset(cx - dir * unit * 0.44f, groundY - unit * 0.12f)
            val kneelBackAnkle = Offset(cx - dir * unit * 0.88f, groundY - unit * 0.08f)
            val kneelBackToe = Offset(kneelBackAnkle.x - dir * unit * 0.12f, groundY - unit * 0.03f)

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = 0f,
                facingSign = dir,
                profileTurn = turn,
                leftKnee = if (isLeftActive) kneelBackKnee else frontKnee,
                leftAnkle = if (isLeftActive) kneelBackAnkle else frontAnkle,
                leftToe = if (isLeftActive) kneelBackToe else frontToe,
                leftElbow = Offset(lShoulder.x - unit * 0.14f, lShoulder.y - unit * 0.34f),
                leftHand = Offset(lShoulder.x - unit * 0.06f, lShoulder.y - unit * 0.70f),
                rightKnee = if (isLeftActive) frontKnee else kneelBackKnee,
                rightAnkle = if (isLeftActive) frontAnkle else kneelBackAnkle,
                rightToe = if (isLeftActive) frontToe else kneelBackToe,
                rightElbow = Offset(rShoulder.x + unit * 0.14f, rShoulder.y - unit * 0.34f),
                rightHand = Offset(rShoulder.x + unit * 0.06f, rShoulder.y - unit * 0.70f),
                leftArmInFront = isLeftActive,
                leftLegInFront = !isLeftActive,
                highlightLeftLeg = isLeftActive,
                highlightRightLeg = !isLeftActive,
                focusPoint = Offset(hip.x - dir * unit * 0.08f, hip.y + unit * 0.14f),
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset(kneelBackKnee.x, kneelBackKnee.y - unit * 0.28f),
                        label = if (isLeftActive) "L KNEE DOWN" else "R KNEE DOWN",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset(frontKnee.x, frontKnee.y - unit * 0.28f),
                        label = if (isLeftActive) "R FOOT FRONT" else "L FOOT FRONT",
                        isPrimary = false
                    )
                ),
                shadowCenterX = cx - dir * unit * 0.10f,
                shadowSpread = 1.48f,
                hasFloorMat = true,
                breathingProgress = breath
            )
        }

        ExerciseAnimType.FIGURE_FOUR_GLUTE -> {
            val turn = 0.56f
            val sit = 0.55f + breath * 0.28f
            val hip = Offset(cx - dir * unit * 0.14f * sit, groundY - unit * (1.24f - sit * 0.26f))
            val torsoLean = sit * 0.24f * dir
            val spineMid = Offset(hip.x + sin(torsoLean) * torsoLen * 0.48f, hip.y - cos(torsoLean) * torsoLen * 0.48f)
            val chest = Offset(hip.x + sin(torsoLean) * torsoLen * 0.74f, hip.y - cos(torsoLean) * torsoLen * 0.74f)
            val neckBase = Offset(hip.x + sin(torsoLean) * torsoLen, hip.y - cos(torsoLean) * torsoLen)
            val head = Offset(neckBase.x + sin(torsoLean) * neckHeadDist, neckBase.y - cos(torsoLean) * neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, dir)
            val (lHip, rHip) = hipOffset(hip, turn, dir)

            val standKnee = Offset(cx + dir * unit * 0.16f * sit, groundY - unit * (0.58f - sit * 0.10f))
            val standAnkle = Offset(cx, groundY - unit * 0.06f)
            val standToe = Offset(standAnkle.x + dir * unit * 0.22f, groundY - unit * 0.03f)

            val crossKnee = Offset(cx + dir * unit * 0.38f, hip.y + unit * 0.38f)
            val crossAnkle = Offset(standKnee.x - dir * unit * 0.02f, standKnee.y - unit * 0.04f)
            val crossToe = Offset(crossAnkle.x - dir * unit * 0.14f, crossAnkle.y + unit * 0.08f)

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = torsoLean * 0.5f,
                facingSign = dir,
                profileTurn = turn,
                leftKnee = if (isLeftActive) crossKnee else standKnee,
                leftAnkle = if (isLeftActive) crossAnkle else standAnkle,
                leftToe = if (isLeftActive) crossToe else standToe,
                leftElbow = Offset(lShoulder.x + dir * unit * 0.22f, lShoulder.y + unit * 0.32f),
                leftHand = crossAnkle,
                rightKnee = if (isLeftActive) standKnee else crossKnee,
                rightAnkle = if (isLeftActive) standAnkle else crossAnkle,
                rightToe = if (isLeftActive) standToe else crossToe,
                rightElbow = Offset(rShoulder.x + dir * unit * 0.30f, rShoulder.y + unit * 0.30f),
                rightHand = crossKnee,
                leftArmInFront = isLeftActive,
                leftLegInFront = isLeftActive,
                highlightLeftLeg = isLeftActive,
                highlightRightLeg = !isLeftActive,
                focusPoint = hip,
                secondaryFocusPoint = Offset((hip.x + crossKnee.x) * 0.5f, (hip.y + crossKnee.y) * 0.5f),
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset(crossKnee.x + dir * unit * 0.30f, crossKnee.y - unit * 0.18f),
                        label = if (isLeftActive) "L ANKLE CROSSED" else "R ANKLE CROSSED",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset(standAnkle.x - dir * unit * 0.28f, standAnkle.y - unit * 0.18f),
                        label = if (isLeftActive) "R FOOT BASE" else "L FOOT BASE",
                        isPrimary = false
                    )
                ),
                shadowCenterX = cx,
                shadowSpread = 1.12f,
                breathingProgress = breath
            )
        }

        ExerciseAnimType.SPINE_ROLL_FOLD -> {
            val turn = 0.68f
            val fold = smoothPulse
            val hip = Offset(cx - unit * 0.08f, groundY - unit * 1.26f)
            // Segmented spinal flexion curve (mid-spine arches softly before neck hangs)
            val lowerAngle = fold * 1.35f
            val upperAngle = fold * 1.88f
            val spineMid = Offset(hip.x + sin(lowerAngle * 0.72f) * torsoLen * 0.48f, hip.y - cos(lowerAngle * 0.72f) * torsoLen * 0.48f)
            val chest = Offset(spineMid.x + sin(upperAngle * 0.85f) * torsoLen * 0.28f, spineMid.y - cos(upperAngle * 0.85f) * torsoLen * 0.28f)
            val neckBase = Offset(chest.x + sin(upperAngle) * torsoLen * 0.26f, chest.y - cos(upperAngle) * torsoLen * 0.26f)
            val head = Offset(neckBase.x + sin(upperAngle * 1.08f) * neckHeadDist, neckBase.y - cos(upperAngle * 1.08f) * neckHeadDist)

            val (lShoulder, rShoulder) = shoulderOffset(neckBase, turn, 1f)
            val (lHip, rHip) = hipOffset(hip, turn, 1f)

            val lKnee = Offset(lHip.x + unit * 0.04f, groundY - unit * 0.62f)
            val lAnkle = Offset(lHip.x + unit * 0.02f, groundY - unit * 0.06f)
            val lToe = Offset(lAnkle.x + unit * 0.21f, groundY - unit * 0.03f)

            val rKnee = Offset(rHip.x + unit * 0.04f, groundY - unit * 0.62f)
            val rAnkle = Offset(rHip.x + unit * 0.02f, groundY - unit * 0.06f)
            val rToe = Offset(rAnkle.x + unit * 0.21f, groundY - unit * 0.03f)

            val hangDist = unit * (0.58f + fold * 0.24f)
            val lHand = Offset(lShoulder.x + unit * 0.06f, (lShoulder.y + hangDist).coerceAtMost(groundY - unit * 0.06f))
            val rHand = Offset(rShoulder.x + unit * 0.06f, (rShoulder.y + hangDist).coerceAtMost(groundY - unit * 0.06f))

            HumanAvatarPose(
                pelvisCenter = hip,
                leftHip = lHip,
                rightHip = rHip,
                spineMid = spineMid,
                chestCenter = chest,
                leftShoulder = lShoulder,
                rightShoulder = rShoulder,
                neckBase = neckBase,
                headCenter = head,
                headAngleRad = upperAngle * 0.85f,
                facingSign = 1f,
                profileTurn = turn,
                leftKnee = lKnee,
                leftAnkle = lAnkle,
                leftToe = lToe,
                leftElbow = Offset((lShoulder.x + lHand.x) * 0.5f, (lShoulder.y + lHand.y) * 0.5f),
                leftHand = lHand,
                rightKnee = rKnee,
                rightAnkle = rAnkle,
                rightToe = rToe,
                rightElbow = Offset((rShoulder.x + rHand.x) * 0.5f, (rShoulder.y + rHand.y) * 0.5f),
                rightHand = rHand,
                leftArmInFront = false,
                leftLegInFront = false,
                highlightLeftArm = true,
                highlightRightArm = true,
                focusPoint = spineMid,
                secondaryFocusPoint = neckBase,
                leftRightCallouts = listOf(
                    LimbCallout(
                        anchor = Offset(rHand.x + unit * 0.34f, rHand.y - unit * 0.12f),
                        label = "ARMS RELAX",
                        isPrimary = true
                    ),
                    LimbCallout(
                        anchor = Offset(rKnee.x - unit * 0.38f, rKnee.y),
                        label = "SOFT KNEES",
                        isPrimary = false
                    )
                ),
                shadowCenterX = cx + fold * unit * 0.22f,
                shadowSpread = 1.15f,
                breathingProgress = breath,
                showTrail = true
            )
        }
    }
}
