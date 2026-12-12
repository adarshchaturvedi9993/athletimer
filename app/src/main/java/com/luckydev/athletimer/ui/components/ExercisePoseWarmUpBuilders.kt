package com.luckydev.athletimer.ui.components

import kotlin.math.cos
import kotlin.math.sin

internal fun PoseSkeletonDraft.applyWarmUpPose(
    type: ExerciseAnimType,
    wrapped: Float,
    osc: Float,
    smoothPulse: Float,
    chestLift: Float,
    isLeftActive: Boolean
) {
    when (type) {
        ExerciseAnimType.LEG_SWINGS -> {
            // Athlete faces +z; support bar stands to the support-hand side
            val sideSign = if (isLeftActive) -1f else 1f // Right active -> bar on Left (+x)
            val barX = sideSign * 0.86f
            val barZ = 0.22f
            pelvis = Vec3(osc * 0.025f, 1.30f - chestLift * 0.3f, osc * 0.03f)
            val leanZ = -osc * 0.055f
            spineMid = Vec3(pelvis.x, pelvis.y + cos(leanZ) * TORSO_LEN * 0.48f, pelvis.z + sin(leanZ) * TORSO_LEN * 0.48f)
            chest = Vec3(pelvis.x, pelvis.y + cos(leanZ) * TORSO_LEN * 0.74f, pelvis.z + sin(leanZ) * TORSO_LEN * 0.74f)
            neckBase = Vec3(pelvis.x, pelvis.y + cos(leanZ) * TORSO_LEN + chestLift, pelvis.z + sin(leanZ) * TORSO_LEN)
            head = Vec3(neckBase.x, neckBase.y + NECK_HEAD_DIST, neckBase.z + 0.025f)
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
            val isHold = type == ExerciseAnimType.STANDING_QUAD_HOLD
            val gentlePull = if (isHold) breath * 0.45f else smoothPulse
            val swayX = sin(wrapped * 0.5f) * 0.015f
            pelvis = Vec3(swayX, 1.30f - chestLift * 0.3f, 0f)
            spineMid = Vec3(swayX, pelvis.y + TORSO_LEN * 0.48f, 0.01f)
            chest = Vec3(swayX, pelvis.y + TORSO_LEN * 0.74f, 0.015f)
            neckBase = Vec3(swayX, pelvis.y + TORSO_LEN + chestLift, 0.01f)
            head = Vec3(swayX, neckBase.y + NECK_HEAD_DIST, 0.03f)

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
            breathingProgress = if (isHold) breath else null
        }

        ExerciseAnimType.CALF_RAISES -> {
            val rise = smoothPulse * smoothPulse * 0.27f
            val ankleY = 0.06f + rise
            pelvis = Vec3(0f, ankleY + 1.24f, 0f)
            spineMid = Vec3(0f, pelvis.y + TORSO_LEN * 0.48f, 0f)
            chest = Vec3(0f, pelvis.y + TORSO_LEN * 0.74f, 0f)
            neckBase = Vec3(0f, pelvis.y + TORSO_LEN + chestLift, 0f)
            head = Vec3(0f, neckBase.y + NECK_HEAD_DIST, 0.01f)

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
            val isSweep = type == ExerciseAnimType.HAMSTRING_SWEEP
            val hinge = if (isSweep) smoothPulse else 0.78f + breath * 0.16f
            pelvis = Vec3(0f, 1.16f - hinge * 0.04f, -(0.16f + hinge * 0.10f))
            val lean = hinge * 0.92f
            spineMid = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN * 0.48f, pelvis.z + sin(lean) * TORSO_LEN * 0.48f)
            chest = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN * 0.74f, pelvis.z + sin(lean) * TORSO_LEN * 0.74f)
            neckBase = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN, pelvis.z + sin(lean) * TORSO_LEN)
            head = Vec3(0f, neckBase.y + cos(lean * 0.78f) * NECK_HEAD_DIST, neckBase.z + sin(lean * 0.78f) * NECK_HEAD_DIST)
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
            breathingProgress = if (!isSweep) breath else null
            showTrail = isSweep
            shadowSpread = 1.26f
        }

        ExerciseAnimType.HIGH_KNEE_MARCH -> {
            val lLift = osc.coerceAtLeast(0f)
            val rLift = (-osc).coerceAtLeast(0f)
            val leftDriving = lLift >= rLift
            val bounce = (lLift + rLift) * 0.055f

            pelvis = Vec3(0f, 1.28f + bounce, 0f)
            spineMid = Vec3(0f, pelvis.y + TORSO_LEN * 0.48f, 0.025f)
            chest = Vec3(0f, pelvis.y + TORSO_LEN * 0.74f, 0.04f)
            neckBase = Vec3(0f, pelvis.y + TORSO_LEN + chestLift, 0.045f)
            head = Vec3(0f, neckBase.y + NECK_HEAD_DIST, 0.07f)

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

        else -> Unit
    }
}
