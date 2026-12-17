package com.luckydev.deltarun.ui.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun PoseSkeletonDraft.applyCoolDownPose(
    type: ExerciseAnimType,
    wrapped: Float,
    osc: Float,
    repEnv: Float,
    altEnv: Float,
    chestLift: Float,
    isLeftActive: Boolean
) {
    when (type) {
        ExerciseAnimType.RECOVERY_WALK_BREATH -> {
            val stride = (altEnv * 0.45f + osc * 0.55f) * 0.32f
            val armSweep = repEnv // Inhale lift -> overhead pause -> gentle exhale lower
            pelvis = Vec3(0f, 1.28f + armSweep * 0.035f, 0f)
            spineMid = Vec3(0f, pelvis.y + TORSO_LEN * 0.48f, 0.015f)
            chest = Vec3(0f, pelvis.y + TORSO_LEN * 0.75f, 0.02f)
            neckBase = Vec3(0f, pelvis.y + TORSO_LEN + chestLift, 0.025f)
            head = Vec3(0f, neckBase.y + NECK_HEAD_DIST, 0.04f)
            headPitchRad = -armSweep * 0.08f

            lShoulder = Vec3(MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(MALE_HIP_HALF_W, pelvis.y, pelvis.z)
            rHip = Vec3(-MALE_HIP_HALF_W, pelvis.y, pelvis.z)

            lAnkle = Vec3(lHip.x, 0.06f + maxOf(0f, osc) * 0.07f, stride * 0.78f)
            lKnee = solveSagittalKnee(lHip, lAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            lToe = Vec3(lHip.x, lAnkle.y - 0.02f, lAnkle.z + 0.20f)

            rAnkle = Vec3(rHip.x, 0.06f + maxOf(0f, -osc) * 0.07f, -stride * 0.78f)
            rKnee = solveSagittalKnee(rHip, rAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            rToe = Vec3(rHip.x, rAnkle.y - 0.02f, rAnkle.z + 0.20f)

            val armLift = armSweep * 1.16f
            val wideArc = sin(armSweep * PI.toFloat()) * 0.24f
            lHand = Vec3(lShoulder.x + 0.18f + wideArc, lShoulder.y - 0.56f + armLift * 0.85f, 0.08f)
            rHand = Vec3(rShoulder.x - 0.18f - wideArc, rShoulder.y - 0.56f + armLift * 0.85f, 0.08f)
            lElbow = Vec3((lShoulder.x + lHand.x) * 0.54f + 0.08f, lShoulder.y - 0.34f + armLift * 0.45f, 0.05f)
            rElbow = Vec3((rShoulder.x + rHand.x) * 0.54f - 0.08f, rShoulder.y - 0.34f + armLift * 0.45f, 0.05f)

            hlLeftArm = true
            hlRightArm = true
            focus3D = chest
            breathingProgress = armSweep
            showTrail = true
            shadowSpread = 1.15f
        }

        ExerciseAnimType.WALL_CALF_STRETCH -> {
            val press = 0.35f + repEnv * 0.65f
            val wallZ = 0.90f
            pelvis = Vec3(0f, 1.18f - press * 0.03f, -(0.24f - press * 0.12f))
            val torsoAngle = 0.32f + press * 0.20f
            spineMid = Vec3(0f, pelvis.y + cos(torsoAngle) * TORSO_LEN * 0.48f, pelvis.z + sin(torsoAngle) * TORSO_LEN * 0.48f)
            chest = Vec3(0f, pelvis.y + cos(torsoAngle) * TORSO_LEN * 0.75f, pelvis.z + sin(torsoAngle) * TORSO_LEN * 0.75f)
            neckBase = Vec3(0f, pelvis.y + cos(torsoAngle) * TORSO_LEN, pelvis.z + sin(torsoAngle) * TORSO_LEN)
            head = Vec3(0f, neckBase.y + cos(torsoAngle) * NECK_HEAD_DIST, neckBase.z + sin(torsoAngle) * NECK_HEAD_DIST)
            headPitchRad = torsoAngle * 0.50f

            lShoulder = Vec3(MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(MALE_HIP_HALF_W, pelvis.y, pelvis.z)
            rHip = Vec3(-MALE_HIP_HALF_W, pelvis.y, pelvis.z)

            val stretchedHip = if (isLeftActive) lHip else rHip
            val frontHip = if (isLeftActive) rHip else lHip

            val frontAnkle = Vec3(frontHip.x, 0.06f, 0.28f)
            val frontKnee = solveSagittalKnee(frontHip, frontAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            val frontToe = Vec3(frontHip.x, 0.03f, 0.50f)

            // Rear calf stretched straight with heel anchored flat to the floor
            val backAnkle = Vec3(stretchedHip.x, 0.06f, -0.70f)
            val backKnee = solveSagittalKnee(stretchedHip, backAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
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
            lElbow = Vec3(0.25f, lShoulder.y - 0.10f - press * 0.04f, (lShoulder.z + wallZ) * 0.50f)
            rElbow = Vec3(-0.25f, rShoulder.y - 0.10f - press * 0.04f, (rShoulder.z + wallZ) * 0.50f)

            hlLeftLeg = isLeftActive
            hlRightLeg = !isLeftActive
            hlLeftArm = true
            hlRightArm = true
            focus3D = Vec3((backKnee.x + backAnkle.x) * 0.5f, (backKnee.y + backAnkle.y) * 0.5f, (backKnee.z + backAnkle.z) * 0.5f)
            secondaryFocus3D = backAnkle
            wallPanelCorners3D = listOf(
                Vec3(-0.62f, 0f, wallZ),
                Vec3(0.62f, 0f, wallZ),
                Vec3(0.62f, 2.24f, wallZ),
                Vec3(-0.62f, 2.24f, wallZ)
            )
            propStart3D = Vec3(-0.46f, lHand.y - 0.04f, wallZ - 0.02f)
            propEnd3D = Vec3(0.46f, rHand.y - 0.04f, wallZ - 0.02f)
            breathingProgress = breath
            shadowSpread = 1.38f
        }

        ExerciseAnimType.HIP_FLEXOR_LUNGE -> {
            val sink = 0.25f + repEnv * 0.75f
            pelvis = Vec3(0f, 0.84f - sink * 0.12f, -0.14f + sink * 0.14f)
            spineMid = Vec3(0f, pelvis.y + TORSO_LEN * 0.46f, pelvis.z - 0.01f)
            chest = Vec3(0f, pelvis.y + TORSO_LEN * 0.72f, pelvis.z - 0.015f)
            neckBase = Vec3(0f, pelvis.y + TORSO_LEN * 0.96f + chestLift, pelvis.z - 0.02f)
            head = Vec3(0f, neckBase.y + NECK_HEAD_DIST, pelvis.z + 0.01f)

            lShoulder = Vec3(MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(MALE_HIP_HALF_W, pelvis.y, pelvis.z)
            rHip = Vec3(-MALE_HIP_HALF_W, pelvis.y, pelvis.z)

            val frontHip = if (isLeftActive) rHip else lHip
            val backHip = if (isLeftActive) lHip else rHip

            val frontAnkle = Vec3(frontHip.x, 0.06f, 0.54f)
            val frontKnee = solveSagittalKnee(frontHip, frontAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            val frontToe = Vec3(frontHip.x, 0.03f, 0.76f)

            val backKnee = Vec3(backHip.x, 0.11f, -0.44f)
            val backAnkle = Vec3(backHip.x, 0.07f, -0.90f)
            val backToe = Vec3(backHip.x, 0.03f, -1.04f)

            if (isLeftActive) {
                lKnee = backKnee; lAnkle = backAnkle; lToe = backToe
                rKnee = frontKnee; rAnkle = frontAnkle; rToe = frontToe
            } else {
                rKnee = backKnee; rAnkle = backAnkle; rToe = backToe
                lKnee = frontKnee; lAnkle = frontAnkle; lToe = frontToe
            }

            // Arms sweep smoothly overhead as hip flexor opens
            val armRise = sink * 0.72f
            lElbow = Vec3(lShoulder.x + 0.06f, lShoulder.y - 0.08f + armRise * 0.52f, neckBase.z - 0.04f)
            lHand = Vec3(lShoulder.x + 0.02f, lShoulder.y + armRise * 0.96f, neckBase.z - 0.02f)
            rElbow = Vec3(rShoulder.x - 0.06f, rShoulder.y - 0.08f + armRise * 0.52f, neckBase.z - 0.04f)
            rHand = Vec3(rShoulder.x - 0.02f, rShoulder.y + armRise * 0.96f, neckBase.z - 0.02f)

            hlLeftLeg = isLeftActive
            hlRightLeg = !isLeftActive
            focus3D = Vec3(pelvis.x, pelvis.y - 0.10f, pelvis.z + 0.04f)
            hasFloorMat = true
            breathingProgress = breath
            shadowSpread = 1.48f
        }

        ExerciseAnimType.FIGURE_FOUR_GLUTE -> {
            // Start tall with ankle crossed -> Sit hips back into single-leg chair -> Hold -> Rise to Finish
            val sit = 0.18f + repEnv * 0.82f
            pelvis = Vec3(0f, 1.28f - sit * 0.30f, -0.18f * sit)
            val lean = sit * 0.28f
            spineMid = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN * 0.48f, pelvis.z + sin(lean) * TORSO_LEN * 0.48f)
            chest = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN * 0.75f, pelvis.z + sin(lean) * TORSO_LEN * 0.75f)
            neckBase = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN, pelvis.z + sin(lean) * TORSO_LEN)
            head = Vec3(0f, neckBase.y + cos(lean) * NECK_HEAD_DIST, neckBase.z + sin(lean) * NECK_HEAD_DIST)
            headPitchRad = lean * 0.48f

            lShoulder = Vec3(MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(MALE_HIP_HALF_W, pelvis.y, pelvis.z)
            rHip = Vec3(-MALE_HIP_HALF_W, pelvis.y, pelvis.z)

            val standHip = if (isLeftActive) rHip else lHip
            val crossSign = if (isLeftActive) 1f else -1f

            val standAnkle = Vec3(standHip.x, 0.06f, 0f)
            val standKnee = solveSagittalKnee(standHip, standAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            val standToe = Vec3(standHip.x, 0.03f, 0.22f)

            val crossKnee = Vec3(crossSign * 0.38f, pelvis.y - 0.32f, 0.24f)
            val crossAnkle = Vec3(standKnee.x, standKnee.y + 0.05f, standKnee.z + 0.03f)
            val crossToe = Vec3(standKnee.x - crossSign * 0.14f, crossAnkle.y - 0.06f, crossAnkle.z + 0.12f)

            if (isLeftActive) {
                lKnee = crossKnee; lAnkle = crossAnkle; lToe = crossToe
                rKnee = standKnee; rAnkle = standAnkle; rToe = standToe
                lHand = crossKnee
                rHand = crossAnkle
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
            breathingProgress = breath
            shadowSpread = 1.12f
        }

        ExerciseAnimType.SPINE_ROLL_FOLD -> {
            // Sequential vertebral roll-down with softly bent knees -> Hold bottom decompression -> Roll back upright
            val fold = repEnv
            pelvis = Vec3(0f, 1.24f - fold * 0.04f, -0.06f - fold * 0.04f)
            val lowerAngle = fold * 1.30f
            val upperAngle = fold * 1.84f
            spineMid = Vec3(0f, pelvis.y + cos(lowerAngle * 0.72f) * TORSO_LEN * 0.48f, pelvis.z + sin(lowerAngle * 0.72f) * TORSO_LEN * 0.48f)
            chest = Vec3(0f, spineMid.y + cos(upperAngle * 0.85f) * TORSO_LEN * 0.28f, spineMid.z + sin(upperAngle * 0.85f) * TORSO_LEN * 0.28f)
            neckBase = Vec3(0f, chest.y + cos(upperAngle) * TORSO_LEN * 0.26f, chest.z + sin(upperAngle) * TORSO_LEN * 0.26f)
            head = Vec3(0f, neckBase.y + cos(upperAngle * 1.08f) * NECK_HEAD_DIST, neckBase.z + sin(upperAngle * 1.08f) * NECK_HEAD_DIST)
            headPitchRad = upperAngle * 0.84f

            lShoulder = Vec3(MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(MALE_HIP_HALF_W, pelvis.y, pelvis.z)
            rHip = Vec3(-MALE_HIP_HALF_W, pelvis.y, pelvis.z)

            lAnkle = Vec3(lHip.x, 0.06f, 0.02f)
            lKnee = solveSagittalKnee(lHip, lAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            lToe = Vec3(lHip.x, 0.03f, lAnkle.z + 0.21f)

            rAnkle = Vec3(rHip.x, 0.06f, 0.02f)
            rKnee = solveSagittalKnee(rHip, rAnkle, THIGH_LEN, SHIN_LEN, kneeForwardSign = 1f)
            rToe = Vec3(rHip.x, 0.03f, rAnkle.z + 0.21f)

            val hangDist = 0.58f + fold * 0.24f
            lHand = Vec3(lShoulder.x, (lShoulder.y - hangDist).coerceAtLeast(0.08f), lShoulder.z + 0.07f)
            rHand = Vec3(rShoulder.x, (rShoulder.y - hangDist).coerceAtLeast(0.08f), rShoulder.z + 0.07f)
            lElbow = Vec3(lShoulder.x + 0.045f, (lShoulder.y + lHand.y) * 0.5f, (lShoulder.z + lHand.z) * 0.5f + 0.035f)
            rElbow = Vec3(rShoulder.x - 0.045f, (rShoulder.y + rHand.y) * 0.5f, (rShoulder.z + rHand.z) * 0.5f + 0.035f)

            hlLeftArm = true
            hlRightArm = true
            focus3D = spineMid
            secondaryFocus3D = neckBase
            breathingProgress = breath
            showTrail = true
            shadowSpread = 1.15f
        }

        else -> Unit
    }
}
