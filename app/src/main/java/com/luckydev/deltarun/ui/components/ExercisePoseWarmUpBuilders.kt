package com.luckydev.deltarun.ui.components

import kotlin.math.cos
import kotlin.math.sin

internal fun PoseSkeletonDraft.applyWarmUpPose(
    type: ExerciseAnimType,
    wrapped: Float,
    osc: Float,
    repEnv: Float,
    altEnv: Float,
    chestLift: Float,
    isLeftActive: Boolean
) {
    when (type) {
        ExerciseAnimType.LEG_SWINGS -> {
            val sideSign = if (isLeftActive) -1f else 1f
            val barX = sideSign * 0.88f
            val barZ = 0.22f
            val swingDrive = altEnv
            pelvis = Vec3(swingDrive * 0.02f, 1.30f - chestLift * 0.25f, swingDrive * 0.025f)
            val leanZ = -swingDrive * 0.045f
            spineMid = Vec3(pelvis.x, pelvis.y + cos(leanZ) * TORSO_LEN * 0.48f, pelvis.z + sin(leanZ) * TORSO_LEN * 0.48f)
            chest = Vec3(pelvis.x, pelvis.y + cos(leanZ) * TORSO_LEN * 0.75f, pelvis.z + sin(leanZ) * TORSO_LEN * 0.75f)
            neckBase = Vec3(pelvis.x, pelvis.y + cos(leanZ) * TORSO_LEN + chestLift, pelvis.z + sin(leanZ) * TORSO_LEN)
            head = Vec3(neckBase.x, neckBase.y + NECK_HEAD_DIST, neckBase.z + 0.02f)
            headPitchRad = leanZ * 0.30f

            lShoulder = Vec3(neckBase.x + MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(neckBase.x - MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(pelvis.x + MALE_HIP_HALF_W, pelvis.y, pelvis.z)
            rHip = Vec3(pelvis.x - MALE_HIP_HALF_W, pelvis.y, pelvis.z)

            val swing = swingDrive * 0.76f
            val kneeLag = if (swingDrive < 0f) swingDrive * 0.14f else 0f
            val activeHip = if (isLeftActive) lHip else rHip
            val actKnee = Vec3(activeHip.x, activeHip.y - cos(swing) * THIGH_LEN, activeHip.z + sin(swing) * THIGH_LEN)
            val actAnkle = Vec3(
                actKnee.x,
                actKnee.y - cos(swing * 1.03f - kneeLag) * SHIN_LEN,
                actKnee.z + sin(swing * 1.03f - kneeLag) * SHIN_LEN
            )
            val actToe = Vec3(
                actAnkle.x,
                actAnkle.y - 0.03f + sin(swing) * 0.09f,
                actAnkle.z + cos(swing) * 0.21f
            )

            val supportHip = if (isLeftActive) rHip else lHip
            val supAnkle = Vec3(supportHip.x, 0.06f, -0.02f)
            val supKnee = solveSagittalKnee(supportHip, supAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            val supToe = Vec3(supportHip.x, 0.03f, 0.20f)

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
            propStart3D = Vec3(barX, 0f, barZ)
            propEnd3D = Vec3(barX, 2.20f, barZ)
            arcCenter3D = activeHip
            arcRadiusUnits = 1.15f
            arcStartDeg = 42f
            arcSweepDeg = 96f
            showTrail = true
            shadowSpread = 1.12f
        }

        ExerciseAnimType.QUAD_STRETCH,
        ExerciseAnimType.STANDING_QUAD_HOLD -> {
            val isHold = type == ExerciseAnimType.STANDING_QUAD_HOLD
            // Start (slight knee bend lifting ankle) -> Execution -> Peak Hold (thighs vertical together) -> Finish
            val pull = if (isHold) 0.65f + repEnv * 0.35f else 0.15f + repEnv * 0.85f
            val swayX = sin(wrapped * 0.5f) * 0.012f
            pelvis = Vec3(swayX, 1.30f - chestLift * 0.25f, 0f)
            spineMid = Vec3(swayX, pelvis.y + TORSO_LEN * 0.48f, 0.01f)
            chest = Vec3(swayX, pelvis.y + TORSO_LEN * 0.75f, 0.015f)
            neckBase = Vec3(swayX, pelvis.y + TORSO_LEN + chestLift, 0.01f)
            head = Vec3(swayX, neckBase.y + NECK_HEAD_DIST, 0.03f)

            lShoulder = Vec3(neckBase.x + MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(neckBase.x - MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(pelvis.x + MALE_HIP_HALF_W, pelvis.y, pelvis.z)
            rHip = Vec3(pelvis.x - MALE_HIP_HALF_W, pelvis.y, pelvis.z)

            val activeHip = if (isLeftActive) lHip else rHip
            val supportHip = if (isLeftActive) rHip else lHip
            val grabShoulder = if (isLeftActive) lShoulder else rShoulder
            val balShoulder = if (isLeftActive) rShoulder else lShoulder

            // Keep active knee vertically aligned beside standing knee! Shin sweeps cleanly from lower to heel-to-glute
            val flexAngle = 0.25f + pull * 1.98f // ~14° Start -> ~128° Peak quad stretch
            val actKnee = Vec3(activeHip.x, activeHip.y - THIGH_LEN, 0.03f)
            val actAnkle = Vec3(
                activeHip.x,
                actKnee.y - cos(flexAngle) * SHIN_LEN,
                actKnee.z - sin(flexAngle) * SHIN_LEN
            )
            val actToe = Vec3(
                activeHip.x,
                actAnkle.y - cos(flexAngle) * 0.14f - 0.02f,
                actAnkle.z - sin(flexAngle) * 0.16f
            )

            val supAnkle = Vec3(supportHip.x, 0.06f, 0f)
            val supKnee = solveSagittalKnee(supportHip, supAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            val supToe = Vec3(supportHip.x, 0.03f, 0.22f)

            val grabSign = if (isLeftActive) 1f else -1f
            val grabHand = Vec3(
                actAnkle.x * pull + (grabShoulder.x + grabSign * 0.04f) * (1f - pull),
                actAnkle.y * pull + (pelvis.y - 0.06f) * (1f - pull),
                actAnkle.z * pull + (-0.08f) * (1f - pull)
            )
            val grabElbow = Vec3(grabShoulder.x + grabSign * 0.06f, grabShoulder.y - 0.40f, -0.18f - pull * 0.06f)
            val balElbow = Vec3(balShoulder.x - grabSign * 0.15f, balShoulder.y - 0.22f, 0.20f)
            val balHand = Vec3(balShoulder.x - grabSign * 0.22f, balShoulder.y - 0.04f, 0.42f)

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
            arrowStart3D = Vec3(actAnkle.x, actAnkle.y - 0.18f, actAnkle.z)
            arrowEnd3D = Vec3(actAnkle.x, actAnkle.y + 0.18f, actAnkle.z)
            breathingProgress = if (isHold) breath else null
        }

        ExerciseAnimType.CALF_RAISES -> {
            // Start flat-footed -> Smooth rise onto balls of feet -> 1-second isometric top hold -> Smooth lower finish
            val rise = repEnv * 0.25f
            val ankleY = 0.06f + rise
            pelvis = Vec3(0f, ankleY + 1.24f, 0f)
            spineMid = Vec3(0f, pelvis.y + TORSO_LEN * 0.48f, 0f)
            chest = Vec3(0f, pelvis.y + TORSO_LEN * 0.75f, 0f)
            neckBase = Vec3(0f, pelvis.y + TORSO_LEN + chestLift, 0f)
            head = Vec3(0f, neckBase.y + NECK_HEAD_DIST, 0.01f)

            lShoulder = Vec3(MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, 0f)
            rShoulder = Vec3(-MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, 0f)
            lHip = Vec3(0.145f, pelvis.y, 0f)
            rHip = Vec3(-0.145f, pelvis.y, 0f)

            lAnkle = Vec3(0.16f, ankleY, 0f)
            lKnee = solveSagittalKnee(lHip, lAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            lToe = Vec3(0.16f, 0.03f, 0.21f)

            rAnkle = Vec3(-0.16f, ankleY, 0f)
            rKnee = solveSagittalKnee(rHip, rAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            rToe = Vec3(-0.16f, 0.03f, 0.21f)

            lElbow = Vec3(lShoulder.x + 0.10f, lShoulder.y - 0.36f, 0f)
            lHand = Vec3(lShoulder.x + 0.09f, pelvis.y - 0.05f, 0.08f)
            rElbow = Vec3(rShoulder.x - 0.10f, rShoulder.y - 0.36f, 0f)
            rHand = Vec3(rShoulder.x - 0.09f, pelvis.y - 0.05f, 0.08f)

            hlLeftLeg = true
            hlRightLeg = true
            focus3D = Vec3(-0.16f, (rKnee.y + rAnkle.y) * 0.5f, 0f)
            secondaryFocus3D = Vec3(0.16f, (lKnee.y + lAnkle.y) * 0.5f, 0f)
            arrowStart3D = Vec3(-0.56f, 0.08f, 0f)
            arrowEnd3D = Vec3(-0.56f, 0.52f, 0f)
            shadowSpread = 1f - rise * 0.85f
            showTrail = true
        }

        ExerciseAnimType.HAMSTRING_SWEEP,
        ExerciseAnimType.HAMSTRING_HOLD -> {
            val isSweep = type == ExerciseAnimType.HAMSTRING_SWEEP
            val hinge = if (isSweep) repEnv else 0.58f + repEnv * 0.42f
            // Hips sit back slightly as torso hinges with flat spine
            pelvis = Vec3(0f, 1.24f - hinge * 0.11f, -(0.08f + hinge * 0.20f))
            val lean = hinge * 0.88f
            spineMid = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN * 0.48f, pelvis.z + sin(lean) * TORSO_LEN * 0.48f)
            chest = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN * 0.75f, pelvis.z + sin(lean) * TORSO_LEN * 0.75f)
            neckBase = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN, pelvis.z + sin(lean) * TORSO_LEN)
            head = Vec3(0f, neckBase.y + cos(lean * 0.76f) * NECK_HEAD_DIST, neckBase.z + sin(lean * 0.76f) * NECK_HEAD_DIST)
            headPitchRad = lean * 0.60f

            lShoulder = Vec3(MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(MALE_HIP_HALF_W, pelvis.y, pelvis.z)
            rHip = Vec3(-MALE_HIP_HALF_W, pelvis.y, pelvis.z)

            val activeHip = if (isLeftActive) lHip else rHip
            val supportHip = if (isLeftActive) rHip else lHip

            val supAnkle = Vec3(supportHip.x, 0.06f, -0.08f)
            val supKnee = solveSagittalKnee(supportHip, supAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            val supToe = Vec3(supportHip.x, 0.03f, supAnkle.z + 0.21f)

            val actAnkle = Vec3(activeHip.x, 0.07f, 0.64f)
            val actKnee = solveSagittalKnee(activeHip, actAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            val actToe = Vec3(activeHip.x, 0.24f, actAnkle.z + 0.14f)

            val handZ = 0.22f + hinge * 0.42f
            val handY = (neckBase.y - (0.50f + hinge * 0.42f)).coerceAtLeast(0.20f)
            lHand = Vec3(0.16f, handY, handZ)
            rHand = Vec3(-0.16f, handY, handZ)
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
            breathingProgress = if (!isSweep) breath else null
            showTrail = isSweep
            shadowSpread = 1.24f
        }

        ExerciseAnimType.HIGH_KNEE_MARCH -> {
            // Smooth alternating march using osc/altEnv blend so high knee pause is clear while keeping phase responsiveness
            val marchDrive = (altEnv * 0.55f + osc * 0.45f)
            val lLift = marchDrive.coerceAtLeast(0f)
            val rLift = (-marchDrive).coerceAtLeast(0f)
            val leftDriving = lLift >= rLift
            val bounce = (lLift + rLift) * 0.045f

            pelvis = Vec3(0f, 1.28f + bounce, 0f)
            spineMid = Vec3(0f, pelvis.y + TORSO_LEN * 0.48f, 0.02f)
            chest = Vec3(0f, pelvis.y + TORSO_LEN * 0.75f, 0.035f)
            neckBase = Vec3(0f, pelvis.y + TORSO_LEN + chestLift, 0.04f)
            head = Vec3(0f, neckBase.y + NECK_HEAD_DIST, 0.065f)

            lShoulder = Vec3(MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(MALE_HIP_HALF_W, pelvis.y, pelvis.z)
            rHip = Vec3(-MALE_HIP_HALF_W, pelvis.y, pelvis.z)

            // Constant thigh/shin bone length during high-knee drive
            val lThighAngle = lLift * 1.48f // 0 -> ~85 deg high knee
            val lKneeDriven = Vec3(lHip.x, lHip.y - cos(lThighAngle) * THIGH_LEN, lHip.z + sin(lThighAngle) * THIGH_LEN)
            lKnee = if (lLift > 0.02f) lKneeDriven else solveSagittalKnee(lHip, Vec3(lHip.x, 0.06f, 0f))
            lAnkle = if (lLift > 0.02f) Vec3(lHip.x, (lKnee.y - SHIN_LEN * (0.94f - lLift * 0.04f)).coerceAtLeast(0.06f), lKnee.z - lLift * 0.06f) else Vec3(lHip.x, 0.06f, 0f)
            lToe = Vec3(lHip.x, lAnkle.y - 0.02f, lAnkle.z + 0.21f)

            val rThighAngle = rLift * 1.48f
            val rKneeDriven = Vec3(rHip.x, rHip.y - cos(rThighAngle) * THIGH_LEN, rHip.z + sin(rThighAngle) * THIGH_LEN)
            rKnee = if (rLift > 0.02f) rKneeDriven else solveSagittalKnee(rHip, Vec3(rHip.x, 0.06f, 0f))
            rAnkle = if (rLift > 0.02f) Vec3(rHip.x, (rKnee.y - SHIN_LEN * (0.94f - rLift * 0.04f)).coerceAtLeast(0.06f), rKnee.z - rLift * 0.06f) else Vec3(rHip.x, 0.06f, 0f)
            rToe = Vec3(rHip.x, rAnkle.y - 0.02f, rAnkle.z + 0.21f)

            val armSwing = marchDrive * 0.36f
            lElbow = Vec3(lShoulder.x + 0.05f, lShoulder.y - 0.35f, -armSwing * 0.52f)
            rElbow = Vec3(rShoulder.x - 0.05f, rShoulder.y - 0.35f, armSwing * 0.52f)
            lHand = Vec3(lShoulder.x + 0.02f, lShoulder.y - (0.18f + lLift * 0.10f), 0.16f - armSwing)
            rHand = Vec3(rShoulder.x - 0.02f, rShoulder.y - (0.18f + rLift * 0.10f), 0.16f + armSwing)

            hlLeftLeg = leftDriving
            hlRightLeg = !leftDriving
            hlLeftArm = !leftDriving
            hlRightArm = leftDriving
            focus3D = if (leftDriving) lKnee else rKnee
            secondaryFocus3D = if (leftDriving) rHand else lHand
            showTrail = true
            shadowSpread = 1.10f
        }

        else -> Unit
    }
}
