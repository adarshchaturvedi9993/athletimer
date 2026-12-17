package com.luckydev.deltarun.ui.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun PoseSkeletonDraft.applyCoolDownPose(
    type: ExerciseAnimType,
    osc: Float,
    smoothPulse: Float,
    chestLift: Float,
    isLeftActive: Boolean
) {
    when (type) {
        ExerciseAnimType.RECOVERY_WALK_BREATH -> {
            val stride = osc * 0.34f
            pelvis = Vec3(0f, 1.28f + breath * 0.045f, 0f)
            spineMid = Vec3(0f, pelvis.y + TORSO_LEN * 0.48f, 0.015f)
            chest = Vec3(0f, pelvis.y + TORSO_LEN * 0.74f, 0.02f)
            neckBase = Vec3(0f, pelvis.y + TORSO_LEN + chestLift, 0.025f)
            head = Vec3(0f, neckBase.y + NECK_HEAD_DIST, 0.04f)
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
            spineMid = Vec3(0f, pelvis.y + cos(torsoAngle) * TORSO_LEN * 0.48f, pelvis.z + sin(torsoAngle) * TORSO_LEN * 0.48f)
            chest = Vec3(0f, pelvis.y + cos(torsoAngle) * TORSO_LEN * 0.74f, pelvis.z + sin(torsoAngle) * TORSO_LEN * 0.74f)
            neckBase = Vec3(0f, pelvis.y + cos(torsoAngle) * TORSO_LEN, pelvis.z + sin(torsoAngle) * TORSO_LEN)
            head = Vec3(0f, neckBase.y + cos(torsoAngle) * NECK_HEAD_DIST, neckBase.z + sin(torsoAngle) * NECK_HEAD_DIST)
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
            // Sculpted architectural studio wall panel with grab-rail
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
            val sink = breath * 0.09f
            pelvis = Vec3(0f, 0.80f - sink, -0.06f)
            spineMid = Vec3(0f, pelvis.y + TORSO_LEN * 0.45f, -0.07f)
            chest = Vec3(0f, pelvis.y + TORSO_LEN * 0.70f, -0.075f)
            neckBase = Vec3(0f, pelvis.y + TORSO_LEN * 0.94f + chestLift, -0.08f)
            head = Vec3(0f, neckBase.y + NECK_HEAD_DIST, -0.05f)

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
            spineMid = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN * 0.48f, pelvis.z + sin(lean) * TORSO_LEN * 0.48f)
            chest = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN * 0.74f, pelvis.z + sin(lean) * TORSO_LEN * 0.74f)
            neckBase = Vec3(0f, pelvis.y + cos(lean) * TORSO_LEN, pelvis.z + sin(lean) * TORSO_LEN)
            head = Vec3(0f, neckBase.y + cos(lean) * NECK_HEAD_DIST, neckBase.z + sin(lean) * NECK_HEAD_DIST)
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
            spineMid = Vec3(0f, pelvis.y + cos(lowerAngle * 0.72f) * TORSO_LEN * 0.48f, pelvis.z + sin(lowerAngle * 0.72f) * TORSO_LEN * 0.48f)
            chest = Vec3(0f, spineMid.y + cos(upperAngle * 0.85f) * TORSO_LEN * 0.28f, spineMid.z + sin(upperAngle * 0.85f) * TORSO_LEN * 0.28f)
            neckBase = Vec3(0f, chest.y + cos(upperAngle) * TORSO_LEN * 0.26f, chest.z + sin(upperAngle) * TORSO_LEN * 0.26f)
            head = Vec3(0f, neckBase.y + cos(upperAngle * 1.08f) * NECK_HEAD_DIST, neckBase.z + sin(upperAngle * 1.08f) * NECK_HEAD_DIST)
            headPitchRad = upperAngle * 0.85f

            lShoulder = Vec3(0.22f, neckBase.y - 0.02f, neckBase.z)
            rShoulder = Vec3(-0.22f, neckBase.y - 0.02f, neckBase.z)
            lHip = Vec3(0.135f, pelvis.y, pelvis.z)
            rHip = Vec3(-0.135f, pelvis.y, pelvis.z)

            lKnee = Vec3(lHip.x, 0.62f, lHip.z + 0.08f)
            lAnkle = Vec3(lHip.x, 0.06f, lHip.z + 0.02f)
            lToe = Vec3(lHip.x, 0.03f, lAnkle.z + 0.21f)

            rKnee = Vec3(rHip.x, 0.62f, rHip.z + 0.08f)
            rAnkle = Vec3(rHip.x, 0.06f, rHip.z + 0.02f)
            rToe = Vec3(rHip.x, 0.03f, rAnkle.z + 0.21f)

            val hangDist = 0.58f + fold * 0.24f
            lHand = Vec3(lShoulder.x, (lShoulder.y - hangDist).coerceAtLeast(0.06f), lShoulder.z + 0.07f)
            rHand = Vec3(rShoulder.x, (rShoulder.y - hangDist).coerceAtLeast(0.06f), rShoulder.z + 0.07f)
            lElbow = Vec3(lShoulder.x + 0.045f, (lShoulder.y + lHand.y) * 0.5f, (lShoulder.z + lHand.z) * 0.5f + 0.035f)
            rElbow = Vec3(rShoulder.x - 0.045f, (rShoulder.y + rHand.y) * 0.5f, (rShoulder.z + rHand.z) * 0.5f + 0.035f)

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

        else -> Unit
    }
}
