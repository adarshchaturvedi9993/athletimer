package com.luckydev.athletimer.ui.components

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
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

internal data class Vec3(
    val x: Float,
    val y: Float,
    val z: Float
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
    /** -1f = facing Left on screen, +1f = facing Right on screen */
    val facingSign: Float,
    /** 0f = straight front/back, 1f = full side profile */
    val profileTurn: Float,
    /** Camera-space orientation of the athlete's forward (+Z) vector */
    val forwardCamX: Float,
    val forwardCamZ: Float,
    val isBackView: Boolean,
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
    // Depth sorting & perspective sizing (higher depth = nearer camera)
    val leftArmInFront: Boolean,
    val leftLegInFront: Boolean,
    val torsoDepth: Float,
    val headDepth: Float,
    val leftArmDepth: Float,
    val rightArmDepth: Float,
    val leftLegDepth: Float,
    val rightLegDepth: Float,
    val torsoScale: Float,
    val headScale: Float,
    val leftArmScale: Float,
    val rightArmScale: Float,
    val leftLegScale: Float,
    val rightLegScale: Float,
    val cameraYawDeg: Float,
    // Highlight & guidance overlays
    val highlightLeftLeg: Boolean = false,
    val highlightRightLeg: Boolean = false,
    val highlightLeftArm: Boolean = false,
    val highlightRightArm: Boolean = false,
    val focusPoint: Offset,
    val secondaryFocusPoint: Offset? = null,
    val leftRightCallouts: List<LimbCallout> = emptyList(),
    val shadowCenter: Offset,
    val shadowSpread: Float = 1f,
    val propLineStart: Offset? = null,
    val propLineEnd: Offset? = null,
    val propSecondaryStart: Offset? = null,
    val propSecondaryEnd: Offset? = null,
    val propDepth: Float = 0f,
    val floorMatCorners: List<Offset> = emptyList(),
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
    unit: Float,
    cameraYawDeg: Float = 38f
): HumanAvatarPose {
    val wrapped = ((phase % (2f * PI.toFloat())) + 2f * PI.toFloat()) % (2f * PI.toFloat())
    val osc = sin(phase) // -1..1
    val smoothPulse = (osc + 1f) * 0.5f // 0..1
    val breath = (sin(phase * 0.75f) + 1f) * 0.5f // 0..1
    val normYaw = ((cameraYawDeg % 360f) + 360f) % 360f

    val torsoLen = 0.94f
    val neckHeadDist = 0.39f
    val isLeftActive = activeSide == ActiveSide.LEFT
    val chestLift = breath * 0.016f

    // 3D World Space Pose (+x = Athlete Left, +y = Up, +z = Athlete Forward)
    var pelvis = Vec3(0f, 1.30f, 0f)
    var spineMid = Vec3(0f, 1.30f + torsoLen * 0.48f, 0f)
    var chest = Vec3(0f, 1.30f + torsoLen * 0.74f, 0f)
    var neckBase = Vec3(0f, 1.30f + torsoLen, 0f)
    var head = Vec3(0f, 1.30f + torsoLen + neckHeadDist, 0f)
    var headPitchRad = 0f

    var lShoulder = Vec3(0.22f, neckBase.y - 0.02f, 0f)
    var rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, 0f)
    var lHip = Vec3(0.135f, pelvis.y, 0f)
    var rHip = Vec3(-0.135f, pelvis.y, 0f)

    var lKnee = Vec3(0.15f, 0.65f, 0f)
    var lAnkle = Vec3(0.15f, 0.06f, 0f)
    var lToe = Vec3(0.15f, 0.03f, 0.21f)
    var lElbow = Vec3(0.28f, neckBase.y - 0.34f, 0.02f)
    var lHand = Vec3(0.26f, pelvis.y + 0.04f, 0.08f)

    var rKnee = Vec3(-0.15f, 0.65f, 0f)
    var rAnkle = Vec3(-0.15f, 0.06f, 0f)
    var rToe = Vec3(-0.15f, 0.03f, 0.21f)
    var rElbow = Vec3(-0.28f, neckBase.y - 0.34f, 0.02f)
    var rHand = Vec3(-0.26f, pelvis.y + 0.04f, 0.08f)

    var hlLeftLeg = false
    var hlRightLeg = false
    var hlLeftArm = false
    var hlRightArm = false
    var focus3D = Vec3(0f, 1f, 0f)
    var secondaryFocus3D: Vec3? = null
    val callouts3D = mutableListOf<Triple<Vec3, String, Boolean>>()

    var propStart3D: Vec3? = null
    var propEnd3D: Vec3? = null
    var prop2Start3D: Vec3? = null
    var prop2End3D: Vec3? = null
    var hasFloorMat = false
    var arcCenter3D: Vec3? = null
    var arcRadiusUnits = 0f
    var arcStartDeg = 0f
    var arcSweepDeg = 0f
    var arrowStart3D: Vec3? = null
    var arrowEnd3D: Vec3? = null
    var breathingProgress: Float? = null
    var showTrail = false
    var shadowSpread = 1f

    when (type) {
        ExerciseAnimType.LEG_SWINGS -> {
            // Athlete faces +z; support bar stands to the support-hand side
            val sideSign = if (isLeftActive) -1f else 1f // Right active -> bar on Left (+x)
            val barX = sideSign * 0.86f
            val barZ = 0.22f
            pelvis = Vec3(osc * 0.025f, 1.30f - chestLift * 0.3f, osc * 0.03f)
            val leanZ = -osc * 0.055f
            spineMid = Vec3(pelvis.x, pelvis.y + cos(leanZ) * torsoLen * 0.48f, pelvis.z + sin(leanZ) * torsoLen * 0.48f)
            chest = Vec3(pelvis.x, pelvis.y + cos(leanZ) * torsoLen * 0.74f, pelvis.z + sin(leanZ) * torsoLen * 0.74f)
            neckBase = Vec3(pelvis.x, pelvis.y + cos(leanZ) * torsoLen + chestLift, pelvis.z + sin(leanZ) * torsoLen)
            head = Vec3(neckBase.x, neckBase.y + neckHeadDist, neckBase.z + 0.025f)
            headPitchRad = leanZ * 0.35f

            lShoulder = Vec3(neckBase.x + 0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(neckBase.x - 0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(pelvis.x + 0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(pelvis.x - 0.135f, pelvis.y, pelvis.z)

            val swing = osc * 0.74f
            val thigh = 0.65f
            val shin = 0.61f
            val kneeLag = if (osc < 0f) osc * 0.14f else 0f
            val activeHip = if (isLeftActive) lHip else rHip
            val actKnee = Vec3(activeHip.x, activeHip.y - cos(swing) * thigh, activeHip.z + sin(swing) * thigh)
            val actAnkle = Vec3(
                actKnee.x,
                actKnee.y - cos(swing * 1.04f - kneeLag) * shin,
                actKnee.z + sin(swing * 1.04f - kneeLag) * shin
            )
            val actToe = Vec3(
                actAnkle.x,
                actAnkle.y - 0.04f + sin(swing) * 0.10f,
                actAnkle.z + cos(swing) * 0.20f
            )

            val supportHip = if (isLeftActive) rHip else lHip
            val supKnee = Vec3(supportHip.x, 0.64f, -0.02f)
            val supAnkle = Vec3(supportHip.x, 0.06f, -0.03f)
            val supToe = Vec3(supportHip.x, 0.03f, 0.19f)

            val supShoulder = if (isLeftActive) rShoulder else lShoulder
            val freeShoulder = if (isLeftActive) lShoulder else rShoulder
            val supElbow = Vec3((supShoulder.x + barX) * 0.54f, supShoulder.y - 0.16f, (supShoulder.z + barZ) * 0.55f)
            val supHand = Vec3(barX - sideSign * 0.04f, supShoulder.y - 0.09f, barZ)
            val freeElbow = Vec3(freeShoulder.x + (if (isLeftActive) 0.12f else -0.12f), freeShoulder.y - 0.34f, -0.04f)
            val freeHand = Vec3(freeShoulder.x + (if (isLeftActive) 0.10f else -0.10f), pelvis.y + 0.05f, 0.16f)

            if (isLeftActive) {
                lKnee = actKnee; lAnkle = actAnkle; lToe = actToe; lElbow = freeElbow; lHand = freeHand
                rKnee = supKnee; rAnkle = supAnkle; rToe = supToe; rElbow = supElbow; rHand = supHand
            } else {
                rKnee = actKnee; rAnkle = actAnkle; rToe = actToe; rElbow = freeElbow; rHand = freeHand
                lKnee = supKnee; lAnkle = supAnkle; lToe = supToe; lElbow = supElbow; lHand = supHand
            }

            hlLeftLeg = isLeftActive
            hlRightLeg = !isLeftActive
            hlLeftArm = !isLeftActive
            hlRightArm = isLeftActive
            focus3D = Vec3((activeHip.x + actKnee.x) * 0.5f, (activeHip.y + actKnee.y) * 0.5f, (activeHip.z + actKnee.z) * 0.5f)
            secondaryFocus3D = supHand
            callouts3D += Triple(Vec3(actAnkle.x, actAnkle.y + 0.28f, actAnkle.z), if (isLeftActive) "L LEG SWING" else "R LEG SWING", true)
            callouts3D += Triple(Vec3(supHand.x, supHand.y + 0.22f, supHand.z), if (isLeftActive) "R HAND HOLD" else "L HAND HOLD", false)
            propStart3D = Vec3(barX, 0f, barZ)
            propEnd3D = Vec3(barX, 2.18f, barZ)
            arcCenter3D = activeHip
            arcRadiusUnits = 1.15f
            arcStartDeg = 42f
            arcSweepDeg = 96f
            showTrail = true
            shadowSpread = 1.12f
        }

        ExerciseAnimType.QUAD_STRETCH,
        ExerciseAnimType.STANDING_QUAD_HOLD -> {
            val gentlePull = if (type == ExerciseAnimType.STANDING_QUAD_HOLD) breath * 0.45f else smoothPulse
            val swayX = sin(wrapped * 0.5f) * 0.015f
            pelvis = Vec3(swayX, 1.30f - chestLift * 0.3f, 0f)
            spineMid = Vec3(swayX, pelvis.y + torsoLen * 0.48f, 0.01f)
            chest = Vec3(swayX, pelvis.y + torsoLen * 0.74f, 0.015f)
            neckBase = Vec3(swayX, pelvis.y + torsoLen + chestLift, 0.01f)
            head = Vec3(swayX, neckBase.y + neckHeadDist, 0.03f)

            lShoulder = Vec3(neckBase.x + 0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(neckBase.x - 0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(pelvis.x + 0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(pelvis.x - 0.135f, pelvis.y, pelvis.z)

            val activeHip = if (isLeftActive) lHip else rHip
            val supportHip = if (isLeftActive) rHip else lHip
            val grabShoulder = if (isLeftActive) lShoulder else rShoulder
            val balShoulder = if (isLeftActive) rShoulder else lShoulder

            val actKnee = Vec3(activeHip.x, activeHip.y - 0.66f, 0.04f)
            val actAnkle = Vec3(activeHip.x, actKnee.y + (0.44f + gentlePull * 0.15f), -(0.48f + gentlePull * 0.16f))
            val actToe = Vec3(activeHip.x, actAnkle.y - 0.08f, actAnkle.z - 0.14f)

            val supKnee = Vec3(supportHip.x, 0.64f, 0.04f)
            val supAnkle = Vec3(supportHip.x, 0.06f, 0f)
            val supToe = Vec3(supportHip.x, 0.03f, 0.22f)

            val grabSign = if (isLeftActive) 1f else -1f
            val grabElbow = Vec3(grabShoulder.x + grabSign * 0.06f, grabShoulder.y - 0.42f, -0.22f)
            val grabHand = actAnkle
            val balElbow = Vec3(balShoulder.x - grabSign * 0.14f, balShoulder.y - 0.22f, 0.22f)
            val balHand = Vec3(balShoulder.x - grabSign * 0.20f, balShoulder.y - 0.04f, 0.42f)

            if (isLeftActive) {
                lKnee = actKnee; lAnkle = actAnkle; lToe = actToe; lElbow = grabElbow; lHand = grabHand
                rKnee = supKnee; rAnkle = supAnkle; rToe = supToe; rElbow = balElbow; rHand = balHand
            } else {
                rKnee = actKnee; rAnkle = actAnkle; rToe = actToe; rElbow = grabElbow; rHand = grabHand
                lKnee = supKnee; lAnkle = supAnkle; lToe = supToe; lElbow = balElbow; lHand = balHand
            }

            hlLeftLeg = isLeftActive
            hlRightLeg = !isLeftActive
            hlLeftArm = isLeftActive
            hlRightArm = !isLeftActive
            focus3D = Vec3((activeHip.x + actKnee.x) * 0.5f, (activeHip.y + actKnee.y) * 0.5f, (activeHip.z + actKnee.z) * 0.5f)
            secondaryFocus3D = actAnkle
            callouts3D += Triple(Vec3(actAnkle.x, actAnkle.y + 0.26f, actAnkle.z - 0.12f), if (isLeftActive) "L FOOT · L HAND" else "R FOOT · R HAND", true)
            callouts3D += Triple(Vec3(supAnkle.x, supAnkle.y + 0.18f, supAnkle.z + 0.22f), if (isLeftActive) "R FOOT STAND" else "L FOOT STAND", false)
            arrowStart3D = Vec3(actAnkle.x, actAnkle.y - 0.22f, actAnkle.z)
            arrowEnd3D = Vec3(actAnkle.x, actAnkle.y + 0.20f, actAnkle.z)
            breathingProgress = if (type == ExerciseAnimType.STANDING_QUAD_HOLD) breath else null
        }

        ExerciseAnimType.CALF_RAISES -> {
            val rise = smoothPulse * smoothPulse * 0.27f
            val ankleY = 0.06f + rise
            pelvis = Vec3(0f, ankleY + 1.24f, 0f)
            spineMid = Vec3(0f, pelvis.y + torsoLen * 0.48f, 0f)
            chest = Vec3(0f, pelvis.y + torsoLen * 0.74f, 0f)
            neckBase = Vec3(0f, pelvis.y + torsoLen + chestLift, 0f)
            head = Vec3(0f, neckBase.y + neckHeadDist, 0.01f)

            lShoulder = Vec3(0.22f, neckBase.y - 0.02f, 0f)
            rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, 0f)
            lHip = Vec3(0.145f, pelvis.y, 0f)
            rHip = Vec3(-0.145f, pelvis.y, 0f)

            lKnee = Vec3(0.16f, (lHip.y + ankleY) * 0.5f, 0.02f)
            lAnkle = Vec3(0.165f, ankleY, 0f)
            lToe = Vec3(0.165f, 0.03f, 0.21f)

            rKnee = Vec3(-0.16f, (rHip.y + ankleY) * 0.5f, 0.02f)
            rAnkle = Vec3(-0.165f, ankleY, 0f)
            rToe = Vec3(-0.165f, 0.03f, 0.21f)

            lElbow = Vec3(lShoulder.x + 0.11f, lShoulder.y - 0.36f, 0f)
            lHand = Vec3(lShoulder.x + 0.10f, pelvis.y - 0.06f, 0.08f)
            rElbow = Vec3(rShoulder.x - 0.11f, rShoulder.y - 0.36f, 0f)
            rHand = Vec3(rShoulder.x - 0.10f, pelvis.y - 0.06f, 0.08f)

            hlLeftLeg = true
            hlRightLeg = true
            focus3D = Vec3(-0.165f, (rKnee.y + rAnkle.y) * 0.5f, 0f)
            secondaryFocus3D = Vec3(0.165f, (lKnee.y + lAnkle.y) * 0.5f, 0f)
            callouts3D += Triple(Vec3(lAnkle.x + 0.30f, lAnkle.y + 0.08f, 0f), "L HEEL UP", true)
            callouts3D += Triple(Vec3(rAnkle.x - 0.30f, rAnkle.y + 0.08f, 0f), "R HEEL UP", true)
            arrowStart3D = Vec3(-0.56f, 0.08f, 0f)
            arrowEnd3D = Vec3(-0.56f, 0.55f, 0f)
            shadowSpread = 1f - rise * 0.9f
            showTrail = true
        }

        ExerciseAnimType.HAMSTRING_SWEEP,
        ExerciseAnimType.HAMSTRING_HOLD -> {
            val hinge = if (type == ExerciseAnimType.HAMSTRING_SWEEP) smoothPulse else 0.78f + breath * 0.16f
            pelvis = Vec3(0f, 1.16f - hinge * 0.04f, -(0.16f + hinge * 0.10f))
            val lean = hinge * 0.92f
            spineMid = Vec3(0f, pelvis.y + cos(lean) * torsoLen * 0.48f, pelvis.z + sin(lean) * torsoLen * 0.48f)
            chest = Vec3(0f, pelvis.y + cos(lean) * torsoLen * 0.74f, pelvis.z + sin(lean) * torsoLen * 0.74f)
            neckBase = Vec3(0f, pelvis.y + cos(lean) * torsoLen, pelvis.z + sin(lean) * torsoLen)
            head = Vec3(0f, neckBase.y + cos(lean * 0.78f) * neckHeadDist, neckBase.z + sin(lean * 0.78f) * neckHeadDist)
            headPitchRad = lean * 0.65f

            lShoulder = Vec3(0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(-0.135f, pelvis.y, pelvis.z)

            val activeHip = if (isLeftActive) lHip else rHip
            val supportHip = if (isLeftActive) rHip else lHip

            val supKnee = Vec3(supportHip.x, 0.58f, supportHip.z - 0.08f)
            val supAnkle = Vec3(supportHip.x, 0.06f, supportHip.z - 0.04f)
            val supToe = Vec3(supportHip.x, 0.03f, supAnkle.z + 0.21f)

            val actAnkle = Vec3(activeHip.x, 0.07f, 0.66f)
            val actKnee = Vec3(activeHip.x, (activeHip.y + actAnkle.y) * 0.5f, (activeHip.z + actAnkle.z) * 0.5f)
            val actToe = Vec3(activeHip.x, 0.24f, actAnkle.z + 0.14f)

            val handZ = 0.28f + hinge * 0.34f
            val handY = (neckBase.y - (0.48f + hinge * 0.42f)).coerceAtLeast(0.18f)
            lHand = Vec3(0.14f, handY, handZ)
            rHand = Vec3(-0.14f, handY, handZ)
            lElbow = Vec3((lShoulder.x + lHand.x) * 0.52f, (lShoulder.y + lHand.y) * 0.50f, (lShoulder.z + lHand.z) * 0.50f)
            rElbow = Vec3((rShoulder.x + rHand.x) * 0.52f, (rShoulder.y + rHand.y) * 0.50f, (rShoulder.z + rHand.z) * 0.50f)

            if (isLeftActive) {
                lKnee = actKnee; lAnkle = actAnkle; lToe = actToe
                rKnee = supKnee; rAnkle = supAnkle; rToe = supToe
            } else {
                rKnee = actKnee; rAnkle = actAnkle; rToe = actToe
                lKnee = supKnee; lAnkle = supAnkle; lToe = supToe
            }

            hlLeftLeg = isLeftActive
            hlRightLeg = !isLeftActive
            hlLeftArm = true
            hlRightArm = true
            focus3D = actKnee
            secondaryFocus3D = Vec3(0f, handY, handZ)
            callouts3D += Triple(Vec3(actAnkle.x, actAnkle.y + 0.34f, actAnkle.z), if (isLeftActive) "L HEEL FORWARD" else "R HEEL FORWARD", true)
            callouts3D += Triple(Vec3(0f, handY + 0.24f, handZ), "BOTH HANDS SWEEP", false)
            breathingProgress = if (type == ExerciseAnimType.HAMSTRING_HOLD) breath else null
            showTrail = type == ExerciseAnimType.HAMSTRING_SWEEP
            shadowSpread = 1.26f
        }

        ExerciseAnimType.HIGH_KNEE_MARCH -> {
            val lLift = osc.coerceAtLeast(0f)
            val rLift = (-osc).coerceAtLeast(0f)
            val leftDriving = lLift >= rLift
            val bounce = (lLift + rLift) * 0.055f

            pelvis = Vec3(0f, 1.28f + bounce, 0f)
            spineMid = Vec3(0f, pelvis.y + torsoLen * 0.48f, 0.025f)
            chest = Vec3(0f, pelvis.y + torsoLen * 0.74f, 0.04f)
            neckBase = Vec3(0f, pelvis.y + torsoLen + chestLift, 0.045f)
            head = Vec3(0f, neckBase.y + neckHeadDist, 0.07f)

            lShoulder = Vec3(0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(-0.135f, pelvis.y, pelvis.z)

            lKnee = Vec3(lHip.x, lHip.y - (0.62f - lLift * 0.64f), 0.04f + lLift * 0.44f)
            lAnkle = Vec3(
                lHip.x,
                if (lLift > 0.05f) lKnee.y - 0.55f else 0.06f,
                if (lLift > 0.05f) lKnee.z - 0.05f else 0f
            )
            lToe = Vec3(lHip.x, lAnkle.y - 0.02f, lAnkle.z + 0.20f)

            rKnee = Vec3(rHip.x, rHip.y - (0.62f - rLift * 0.64f), 0.04f + rLift * 0.44f)
            rAnkle = Vec3(
                rHip.x,
                if (rLift > 0.05f) rKnee.y - 0.55f else 0.06f,
                if (rLift > 0.05f) rKnee.z - 0.05f else 0f
            )
            rToe = Vec3(rHip.x, rAnkle.y - 0.02f, rAnkle.z + 0.20f)

            val armSwing = osc * 0.34f
            lElbow = Vec3(lShoulder.x + 0.05f, lShoulder.y - 0.36f, -armSwing * 0.55f)
            rElbow = Vec3(rShoulder.x - 0.05f, rShoulder.y - 0.36f, armSwing * 0.55f)
            lHand = Vec3(lShoulder.x + 0.03f, lShoulder.y - (0.20f + lLift * 0.08f), 0.14f - armSwing)
            rHand = Vec3(rShoulder.x - 0.03f, rShoulder.y - (0.20f + rLift * 0.08f), 0.16f + armSwing)

            hlLeftLeg = leftDriving
            hlRightLeg = !leftDriving
            hlLeftArm = !leftDriving
            hlRightArm = leftDriving
            focus3D = if (leftDriving) lKnee else rKnee
            secondaryFocus3D = if (leftDriving) rHand else lHand
            callouts3D += Triple(if (leftDriving) lKnee else rKnee, if (leftDriving) "L KNEE UP" else "R KNEE UP", true)
            callouts3D += Triple(if (leftDriving) rHand else lHand, if (leftDriving) "R ARM DRIVE" else "L ARM DRIVE", false)
            showTrail = true
            shadowSpread = 1.10f
        }

        ExerciseAnimType.RECOVERY_WALK_BREATH -> {
            val stride = osc * 0.34f
            pelvis = Vec3(0f, 1.28f + breath * 0.045f, 0f)
            spineMid = Vec3(0f, pelvis.y + torsoLen * 0.48f, 0.015f)
            chest = Vec3(0f, pelvis.y + torsoLen * 0.74f, 0.02f)
            neckBase = Vec3(0f, pelvis.y + torsoLen + chestLift, 0.025f)
            head = Vec3(0f, neckBase.y + neckHeadDist, 0.04f)
            headPitchRad = -breath * 0.09f

            lShoulder = Vec3(0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(-0.135f, pelvis.y, pelvis.z)

            lKnee = Vec3(lHip.x, pelvis.y - 0.62f, stride * 0.45f)
            lAnkle = Vec3(lHip.x, 0.06f + maxOf(0f, osc) * 0.08f, stride * 0.78f)
            lToe = Vec3(lHip.x, lAnkle.y - 0.02f, lAnkle.z + 0.18f)

            rKnee = Vec3(rHip.x, pelvis.y - 0.62f, -stride * 0.45f)
            rAnkle = Vec3(rHip.x, 0.06f + maxOf(0f, -osc) * 0.08f, -stride * 0.78f)
            rToe = Vec3(rHip.x, rAnkle.y - 0.02f, rAnkle.z + 0.18f)

            val armLift = breath * 1.15f
            val wideArc = sin(breath * PI.toFloat()) * 0.24f
            lHand = Vec3(lShoulder.x + 0.20f + wideArc, lShoulder.y - 0.56f + armLift * 0.85f, 0.08f)
            rHand = Vec3(rShoulder.x - 0.20f - wideArc, rShoulder.y - 0.56f + armLift * 0.85f, 0.08f)
            lElbow = Vec3((lShoulder.x + lHand.x) * 0.54f + 0.08f, lShoulder.y - 0.34f + armLift * 0.45f, 0.05f)
            rElbow = Vec3((rShoulder.x + rHand.x) * 0.54f - 0.08f, rShoulder.y - 0.34f + armLift * 0.45f, 0.05f)

            hlLeftArm = true
            hlRightArm = true
            focus3D = chest
            callouts3D += Triple(lHand, "L ARM LIFT", true)
            callouts3D += Triple(rHand, "R ARM LIFT", true)
            breathingProgress = breath
            showTrail = true
            shadowSpread = 1.15f
        }

        ExerciseAnimType.WALL_CALF_STRETCH -> {
            val leanPulse = breath * 0.08f
            val wallZ = 0.90f
            pelvis = Vec3(0f, 1.16f, -(0.18f - leanPulse))
            val torsoAngle = 0.44f + leanPulse
            spineMid = Vec3(0f, pelvis.y + cos(torsoAngle) * torsoLen * 0.48f, pelvis.z + sin(torsoAngle) * torsoLen * 0.48f)
            chest = Vec3(0f, pelvis.y + cos(torsoAngle) * torsoLen * 0.74f, pelvis.z + sin(torsoAngle) * torsoLen * 0.74f)
            neckBase = Vec3(0f, pelvis.y + cos(torsoAngle) * torsoLen, pelvis.z + sin(torsoAngle) * torsoLen)
            head = Vec3(0f, neckBase.y + cos(torsoAngle) * neckHeadDist, neckBase.z + sin(torsoAngle) * neckHeadDist)
            headPitchRad = torsoAngle * 0.55f

            lShoulder = Vec3(0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(-0.135f, pelvis.y, pelvis.z)

            val stretchedHip = if (isLeftActive) lHip else rHip
            val frontHip = if (isLeftActive) rHip else lHip

            val frontKnee = Vec3(frontHip.x, 0.56f, 0.34f)
            val frontAnkle = Vec3(frontHip.x, 0.06f, 0.28f)
            val frontToe = Vec3(frontHip.x, 0.03f, 0.50f)

            val backAnkle = Vec3(stretchedHip.x, 0.06f, -0.70f)
            val backKnee = Vec3(stretchedHip.x, (stretchedHip.y + backAnkle.y) * 0.5f, (stretchedHip.z + backAnkle.z) * 0.5f)
            val backToe = Vec3(stretchedHip.x, 0.03f, -0.50f)

            if (isLeftActive) {
                lKnee = backKnee; lAnkle = backAnkle; lToe = backToe
                rKnee = frontKnee; rAnkle = frontAnkle; rToe = frontToe
            } else {
                rKnee = backKnee; rAnkle = backAnkle; rToe = backToe
                lKnee = frontKnee; lAnkle = frontAnkle; lToe = frontToe
            }

            lHand = Vec3(0.22f, lShoulder.y - 0.06f, wallZ - 0.03f)
            rHand = Vec3(-0.22f, rShoulder.y - 0.06f, wallZ - 0.03f)
            lElbow = Vec3(0.24f, lShoulder.y - 0.09f, (lShoulder.z + wallZ) * 0.52f)
            rElbow = Vec3(-0.24f, rShoulder.y - 0.09f, (rShoulder.z + wallZ) * 0.52f)

            hlLeftLeg = isLeftActive
            hlRightLeg = !isLeftActive
            hlLeftArm = true
            hlRightArm = true
            focus3D = Vec3((backKnee.x + backAnkle.x) * 0.5f, (backKnee.y + backAnkle.y) * 0.5f, (backKnee.z + backAnkle.z) * 0.5f)
            secondaryFocus3D = backAnkle
            callouts3D += Triple(Vec3(backAnkle.x, backAnkle.y + 0.34f, backAnkle.z), if (isLeftActive) "L HEEL FLAT" else "R HEEL FLAT", true)
            callouts3D += Triple(Vec3(frontKnee.x, frontKnee.y + 0.20f, frontKnee.z), if (isLeftActive) "R KNEE BENT" else "L KNEE BENT", false)
            // Wall uprights on left & right of hands
            propStart3D = Vec3(0.45f, 0f, wallZ)
            propEnd3D = Vec3(0.45f, 2.15f, wallZ)
            prop2Start3D = Vec3(-0.45f, 0f, wallZ)
            prop2End3D = Vec3(-0.45f, 2.15f, wallZ)
            breathingProgress = breath
            shadowSpread = 1.38f
        }

        ExerciseAnimType.HIP_FLEXOR_LUNGE -> {
            val sink = breath * 0.09f
            pelvis = Vec3(0f, 0.80f - sink, -0.06f)
            spineMid = Vec3(0f, pelvis.y + torsoLen * 0.45f, -0.07f)
            chest = Vec3(0f, pelvis.y + torsoLen * 0.70f, -0.075f)
            neckBase = Vec3(0f, pelvis.y + torsoLen * 0.94f + chestLift, -0.08f)
            head = Vec3(0f, neckBase.y + neckHeadDist, -0.05f)

            lShoulder = Vec3(0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(-0.135f, pelvis.y, pelvis.z)

            val frontHip = if (isLeftActive) rHip else lHip
            val backHip = if (isLeftActive) lHip else rHip

            val frontKnee = Vec3(frontHip.x, 0.60f - sink * 0.5f, 0.52f)
            val frontAnkle = Vec3(frontHip.x, 0.06f, 0.52f)
            val frontToe = Vec3(frontHip.x, 0.03f, 0.74f)

            val backKnee = Vec3(backHip.x, 0.12f, -0.44f)
            val backAnkle = Vec3(backHip.x, 0.08f, -0.88f)
            val backToe = Vec3(backHip.x, 0.03f, -1.00f)

            if (isLeftActive) {
                lKnee = backKnee; lAnkle = backAnkle; lToe = backToe
                rKnee = frontKnee; rAnkle = frontAnkle; rToe = frontToe
            } else {
                rKnee = backKnee; rAnkle = backAnkle; rToe = backToe
                lKnee = frontKnee; lAnkle = frontAnkle; lToe = frontToe
            }

            lElbow = Vec3(lShoulder.x + 0.06f, lShoulder.y + 0.34f, -0.10f)
            lHand = Vec3(lShoulder.x + 0.02f, lShoulder.y + 0.70f, -0.08f)
            rElbow = Vec3(rShoulder.x - 0.06f, rShoulder.y + 0.34f, -0.10f)
            rHand = Vec3(rShoulder.x - 0.02f, rShoulder.y + 0.70f, -0.08f)

            hlLeftLeg = isLeftActive
            hlRightLeg = !isLeftActive
            focus3D = Vec3(pelvis.x, pelvis.y - 0.10f, pelvis.z + 0.04f)
            callouts3D += Triple(Vec3(backKnee.x, backKnee.y + 0.28f, backKnee.z), if (isLeftActive) "L KNEE DOWN" else "R KNEE DOWN", true)
            callouts3D += Triple(Vec3(frontKnee.x, frontKnee.y + 0.28f, frontKnee.z), if (isLeftActive) "R FOOT FRONT" else "L FOOT FRONT", false)
            hasFloorMat = true
            breathingProgress = breath
            shadowSpread = 1.48f
        }

        ExerciseAnimType.FIGURE_FOUR_GLUTE -> {
            val sit = 0.55f + breath * 0.28f
            pelvis = Vec3(0f, 1.24f - sit * 0.26f, -0.14f * sit)
            val lean = sit * 0.24f
            spineMid = Vec3(0f, pelvis.y + cos(lean) * torsoLen * 0.48f, pelvis.z + sin(lean) * torsoLen * 0.48f)
            chest = Vec3(0f, pelvis.y + cos(lean) * torsoLen * 0.74f, pelvis.z + sin(lean) * torsoLen * 0.74f)
            neckBase = Vec3(0f, pelvis.y + cos(lean) * torsoLen, pelvis.z + sin(lean) * torsoLen)
            head = Vec3(0f, neckBase.y + cos(lean) * neckHeadDist, neckBase.z + sin(lean) * neckHeadDist)
            headPitchRad = lean * 0.5f

            lShoulder = Vec3(0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(-0.135f, pelvis.y, pelvis.z)

            val standHip = if (isLeftActive) rHip else lHip
            val crossSign = if (isLeftActive) 1f else -1f

            val standKnee = Vec3(standHip.x, 0.58f - sit * 0.10f, 0.16f * sit)
            val standAnkle = Vec3(standHip.x, 0.06f, 0f)
            val standToe = Vec3(standHip.x, 0.03f, 0.22f)

            val crossKnee = Vec3(crossSign * 0.36f, pelvis.y - 0.34f, 0.24f)
            val crossAnkle = Vec3(standKnee.x, standKnee.y + 0.06f, standKnee.z + 0.04f)
            val crossToe = Vec3(standKnee.x - crossSign * 0.14f, crossAnkle.y - 0.06f, crossAnkle.z + 0.12f)

            if (isLeftActive) {
                lKnee = crossKnee; lAnkle = crossAnkle; lToe = crossToe
                rKnee = standKnee; rAnkle = standAnkle; rToe = standToe
                lHand = crossAnkle
                rHand = crossKnee
            } else {
                rKnee = crossKnee; rAnkle = crossAnkle; rToe = crossToe
                lKnee = standKnee; lAnkle = standAnkle; lToe = standToe
                lHand = crossAnkle
                rHand = crossKnee
            }
            lElbow = Vec3((lShoulder.x + lHand.x) * 0.55f + 0.06f, lShoulder.y - 0.32f, (lShoulder.z + lHand.z) * 0.55f)
            rElbow = Vec3((rShoulder.x + rHand.x) * 0.55f - 0.06f, rShoulder.y - 0.32f, (rShoulder.z + rHand.z) * 0.55f)

            hlLeftLeg = isLeftActive
            hlRightLeg = !isLeftActive
            focus3D = pelvis
            secondaryFocus3D = Vec3((pelvis.x + crossKnee.x) * 0.5f, (pelvis.y + crossKnee.y) * 0.5f, (pelvis.z + crossKnee.z) * 0.5f)
            callouts3D += Triple(Vec3(crossKnee.x, crossKnee.y + 0.22f, crossKnee.z + 0.14f), if (isLeftActive) "L ANKLE CROSSED" else "R ANKLE CROSSED", true)
            callouts3D += Triple(Vec3(standAnkle.x, standAnkle.y + 0.18f, standAnkle.z - 0.14f), if (isLeftActive) "R FOOT BASE" else "L FOOT BASE", false)
            breathingProgress = breath
            shadowSpread = 1.12f
        }

        ExerciseAnimType.SPINE_ROLL_FOLD -> {
            val fold = smoothPulse
            pelvis = Vec3(0f, 1.26f, -0.08f)
            val lowerAngle = fold * 1.35f
            val upperAngle = fold * 1.88f
            spineMid = Vec3(0f, pelvis.y + cos(lowerAngle * 0.72f) * torsoLen * 0.48f, pelvis.z + sin(lowerAngle * 0.72f) * torsoLen * 0.48f)
            chest = Vec3(0f, spineMid.y + cos(upperAngle * 0.85f) * torsoLen * 0.28f, spineMid.z + sin(upperAngle * 0.85f) * torsoLen * 0.28f)
            neckBase = Vec3(0f, chest.y + cos(upperAngle) * torsoLen * 0.26f, chest.z + sin(upperAngle) * torsoLen * 0.26f)
            head = Vec3(0f, neckBase.y + cos(upperAngle * 1.08f) * neckHeadDist, neckBase.z + sin(upperAngle * 1.08f) * neckHeadDist)
            headPitchRad = upperAngle * 0.85f

            lShoulder = Vec3(0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(-0.135f, pelvis.y, pelvis.z)

            lKnee = Vec3(lHip.x, 0.62f, lHip.z + 0.04f)
            lAnkle = Vec3(lHip.x, 0.06f, lHip.z + 0.02f)
            lToe = Vec3(lHip.x, 0.03f, lAnkle.z + 0.21f)

            rKnee = Vec3(rHip.x, 0.62f, rHip.z + 0.04f)
            rAnkle = Vec3(rHip.x, 0.06f, rHip.z + 0.02f)
            rToe = Vec3(rHip.x, 0.03f, rAnkle.z + 0.21f)

            val hangDist = 0.58f + fold * 0.24f
            lHand = Vec3(lShoulder.x, (lShoulder.y - hangDist).coerceAtLeast(0.06f), lShoulder.z + 0.06f)
            rHand = Vec3(rShoulder.x, (rShoulder.y - hangDist).coerceAtLeast(0.06f), rShoulder.z + 0.06f)
            lElbow = Vec3(lShoulder.x, (lShoulder.y + lHand.y) * 0.5f, (lShoulder.z + lHand.z) * 0.5f)
            rElbow = Vec3(rShoulder.x, (rShoulder.y + rHand.y) * 0.5f, (rShoulder.z + rHand.z) * 0.5f)

            hlLeftArm = true
            hlRightArm = true
            focus3D = spineMid
            secondaryFocus3D = neckBase
            callouts3D += Triple(Vec3(rHand.x, rHand.y + 0.18f, rHand.z + 0.16f), "ARMS RELAX", true)
            callouts3D += Triple(Vec3(rKnee.x, rKnee.y, rKnee.z - 0.24f), "SOFT KNEES", false)
            breathingProgress = breath
            showTrail = true
            shadowSpread = 1.15f
        }
    }

    // 360° Camera Orbit Projection
    val theta = (normYaw * PI / 180.0).toFloat()
    val cosT = cos(theta)
    val sinT = sin(theta)
    val focal = 6.2f

    fun rotateCam(p: Vec3): Vec3 {
        val xCam = p.x * cosT - p.z * sinT
        val zCam = p.x * sinT + p.z * cosT
        return Vec3(xCam, p.y, zCam)
    }

    fun projectPoint(p: Vec3): Pair<Offset, Float> {
        val cam = rotateCam(p)
        val persp = focal / (focal - cam.z).coerceAtLeast(2.0f)
        val sx = cx + cam.x * unit * persp
        val sy = groundY - (cam.y * unit * persp) + cam.z * unit * 0.085f
        return Offset(sx, sy) to cam.z
    }

    fun depthScale(avgZ: Float): Float = (focal / (focal - avgZ).coerceAtLeast(2.2f)).coerceIn(0.84f, 1.16f)

    // Forward vector of athlete (+Z in world) rotated into camera space
    val forwardCamX = -sinT
    val forwardCamZ = cosT
    val isBackView = forwardCamZ < -0.10f
    val facingSign = if (forwardCamX >= 0f) 1f else -1f
    val profileTurn = abs(forwardCamX).coerceIn(0f, 1f)

    val (pelvis2D, pelvisZ) = projectPoint(pelvis)
    val (lHip2D, lHipZ) = projectPoint(lHip)
    val (rHip2D, rHipZ) = projectPoint(rHip)
    val (spine2D, spineZ) = projectPoint(spineMid)
    val (chest2D, chestZ) = projectPoint(chest)
    val (lShoulder2D, lShZ) = projectPoint(lShoulder)
    val (rShoulder2D, rShZ) = projectPoint(rShoulder)
    val (neck2D, neckZ) = projectPoint(neckBase)
    val (head2D, headZ) = projectPoint(head)

    val (lKnee2D, lKneeZ) = projectPoint(lKnee)
    val (lAnkle2D, lAnkleZ) = projectPoint(lAnkle)
    val (lToe2D, lToeZ) = projectPoint(lToe)
    val (lElbow2D, lElbowZ) = projectPoint(lElbow)
    val (lHand2D, lHandZ) = projectPoint(lHand)

    val (rKnee2D, rKneeZ) = projectPoint(rKnee)
    val (rAnkle2D, rAnkleZ) = projectPoint(rAnkle)
    val (rToe2D, rToeZ) = projectPoint(rToe)
    val (rElbow2D, rElbowZ) = projectPoint(rElbow)
    val (rHand2D, rHandZ) = projectPoint(rHand)

    val torsoDepth = (pelvisZ + spineZ + chestZ + neckZ) * 0.25f
    val headDepth = (neckZ * 0.25f + headZ * 0.75f)
    val leftArmDepth = (lShZ + lElbowZ + lHandZ) / 3f
    val rightArmDepth = (rShZ + rElbowZ + rHandZ) / 3f
    val leftLegDepth = (lHipZ + lKneeZ + lAnkleZ + lToeZ) * 0.25f
    val rightLegDepth = (rHipZ + rKneeZ + rAnkleZ + rToeZ) * 0.25f

    val shadowCenter2D = projectPoint(Vec3(pelvis.x, 0f, pelvis.z)).first
    val propStart2D = propStart3D?.let { projectPoint(it) }
    val propEnd2D = propEnd3D?.let { projectPoint(it) }
    val prop2Start2D = prop2Start3D?.let { projectPoint(it).first }
    val prop2End2D = prop2End3D?.let { projectPoint(it).first }

    val floorMat2D = if (hasFloorMat) {
        listOf(
            projectPoint(Vec3(-0.62f, 0f, 1.10f)).first,
            projectPoint(Vec3(0.62f, 0f, 1.10f)).first,
            projectPoint(Vec3(0.62f, 0f, -1.22f)).first,
            projectPoint(Vec3(-0.62f, 0f, -1.22f)).first
        )
    } else {
        emptyList()
    }

    val projectedCallouts = callouts3D.map { (pos3D, label, primary) ->
        LimbCallout(
            anchor = projectPoint(pos3D).first,
            label = label,
            isPrimary = primary
        )
    }

    // Arc only displays cleanly when camera sees side swing component
    val arcCenter2D = if (arcCenter3D != null && profileTurn > 0.22f) {
        projectPoint(arcCenter3D).first
    } else {
        null
    }
    val adjustedArcStart = if (facingSign < 0f) 180f - arcStartDeg - arcSweepDeg else arcStartDeg

    return HumanAvatarPose(
        pelvisCenter = pelvis2D,
        leftHip = lHip2D,
        rightHip = rHip2D,
        spineMid = spine2D,
        chestCenter = chest2D,
        leftShoulder = lShoulder2D,
        rightShoulder = rShoulder2D,
        neckBase = neck2D,
        headCenter = head2D,
        headAngleRad = headPitchRad * forwardCamX,
        facingSign = facingSign,
        profileTurn = profileTurn,
        forwardCamX = forwardCamX,
        forwardCamZ = forwardCamZ,
        isBackView = isBackView,
        leftKnee = lKnee2D,
        leftAnkle = lAnkle2D,
        leftToe = lToe2D,
        leftElbow = lElbow2D,
        leftHand = lHand2D,
        rightKnee = rKnee2D,
        rightAnkle = rAnkle2D,
        rightToe = rToe2D,
        rightElbow = rElbow2D,
        rightHand = rHand2D,
        leftArmInFront = leftArmDepth >= rightArmDepth,
        leftLegInFront = leftLegDepth >= rightLegDepth,
        torsoDepth = torsoDepth,
        headDepth = headDepth,
        leftArmDepth = leftArmDepth,
        rightArmDepth = rightArmDepth,
        leftLegDepth = leftLegDepth,
        rightLegDepth = rightLegDepth,
        torsoScale = depthScale(torsoDepth),
        headScale = depthScale(headDepth),
        leftArmScale = depthScale(leftArmDepth),
        rightArmScale = depthScale(rightArmDepth),
        leftLegScale = depthScale(leftLegDepth),
        rightLegScale = depthScale(rightLegDepth),
        cameraYawDeg = normYaw,
        highlightLeftLeg = hlLeftLeg,
        highlightRightLeg = hlRightLeg,
        highlightLeftArm = hlLeftArm,
        highlightRightArm = hlRightArm,
        focusPoint = projectPoint(focus3D).first,
        secondaryFocusPoint = secondaryFocus3D?.let { projectPoint(it).first },
        leftRightCallouts = projectedCallouts,
        shadowCenter = shadowCenter2D,
        shadowSpread = shadowSpread,
        propLineStart = propStart2D?.first,
        propLineEnd = propEnd2D?.first,
        propSecondaryStart = prop2Start2D,
        propSecondaryEnd = prop2End2D,
        propDepth = ((propStart2D?.second ?: 0f) + (propEnd2D?.second ?: 0f)) * 0.5f,
        floorMatCorners = floorMat2D,
        arcCenter = arcCenter2D,
        arcRadius = unit * arcRadiusUnits * (0.55f + 0.45f * profileTurn),
        arcStartAngle = adjustedArcStart,
        arcSweepAngle = arcSweepDeg,
        motionArrowStart = arrowStart3D?.let { projectPoint(it).first },
        motionArrowEnd = arrowEnd3D?.let { projectPoint(it).first },
        breathingProgress = breathingProgress,
        showTrail = showTrail
    )
}
