package com.luckydev.deltarun.ui.components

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

internal const val TORSO_LEN = 0.88f
internal const val NECK_HEAD_DIST = 0.34f

internal class PoseSkeletonDraft(val breath: Float) {
    var pelvis = Vec3(0f, 1.32f, 0f)
    var spineMid = Vec3(0f, 1.32f + TORSO_LEN * 0.46f, 0.01f)
    var chest = Vec3(0f, 1.32f + TORSO_LEN * 0.75f, 0.02f)
    var neckBase = Vec3(0f, 1.32f + TORSO_LEN, 0f)
    var head = Vec3(0f, 1.32f + TORSO_LEN + NECK_HEAD_DIST, 0.01f)
    var headPitchRad = 0f

    var lShoulder = Vec3(0.205f, neckBase.y - 0.025f, 0f)
    var rShoulder = Vec3(-0.205f, neckBase.y - 0.025f, 0f)
    var lHip = Vec3(0.118f, pelvis.y, 0f)
    var rHip = Vec3(-0.118f, pelvis.y, 0f)

    var lKnee = Vec3(0.135f, 0.68f, 0.02f)
    var lAnkle = Vec3(0.14f, 0.06f, 0f)
    var lToe = Vec3(0.14f, 0.03f, 0.21f)
    var lElbow = Vec3(0.26f, neckBase.y - 0.33f, 0.01f)
    var lHand = Vec3(0.24f, pelvis.y + 0.03f, 0.08f)

    var rKnee = Vec3(-0.135f, 0.68f, 0.02f)
    var rAnkle = Vec3(-0.14f, 0.06f, 0f)
    var rToe = Vec3(-0.14f, 0.03f, 0.21f)
    var rElbow = Vec3(-0.26f, neckBase.y - 0.33f, 0.01f)
    var rHand = Vec3(-0.24f, pelvis.y + 0.03f, 0.08f)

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
    var wallPanelCorners3D: List<Vec3> = emptyList()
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
}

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
    val wallPanelCorners: List<Offset> = emptyList(),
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

    val isLeftActive = activeSide == ActiveSide.LEFT
    val chestLift = breath * 0.016f
    val draft = PoseSkeletonDraft(breath = breath)

    when (type) {
        ExerciseAnimType.LEG_SWINGS,
        ExerciseAnimType.QUAD_STRETCH,
        ExerciseAnimType.STANDING_QUAD_HOLD,
        ExerciseAnimType.CALF_RAISES,
        ExerciseAnimType.HAMSTRING_SWEEP,
        ExerciseAnimType.HAMSTRING_HOLD,
        ExerciseAnimType.HIGH_KNEE_MARCH ->
            draft.applyWarmUpPose(type, wrapped, osc, smoothPulse, chestLift, isLeftActive)

        ExerciseAnimType.RECOVERY_WALK_BREATH,
        ExerciseAnimType.WALL_CALF_STRETCH,
        ExerciseAnimType.HIP_FLEXOR_LUNGE,
        ExerciseAnimType.FIGURE_FOUR_GLUTE,
        ExerciseAnimType.SPINE_ROLL_FOLD ->
            draft.applyCoolDownPose(type, osc, smoothPulse, chestLift, isLeftActive)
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

    val (pelvis2D, pelvisZ) = projectPoint(draft.pelvis)
    val (lHip2D, lHipZ) = projectPoint(draft.lHip)
    val (rHip2D, rHipZ) = projectPoint(draft.rHip)
    val (spine2D, spineZ) = projectPoint(draft.spineMid)
    val (chest2D, chestZ) = projectPoint(draft.chest)
    val (lShoulder2D, lShZ) = projectPoint(draft.lShoulder)
    val (rShoulder2D, rShZ) = projectPoint(draft.rShoulder)
    val (neck2D, neckZ) = projectPoint(draft.neckBase)
    val (head2D, headZ) = projectPoint(draft.head)

    val (lKnee2D, lKneeZ) = projectPoint(draft.lKnee)
    val (lAnkle2D, lAnkleZ) = projectPoint(draft.lAnkle)
    val (lToe2D, lToeZ) = projectPoint(draft.lToe)
    val (lElbow2D, lElbowZ) = projectPoint(draft.lElbow)
    val (lHand2D, lHandZ) = projectPoint(draft.lHand)

    val (rKnee2D, rKneeZ) = projectPoint(draft.rKnee)
    val (rAnkle2D, rAnkleZ) = projectPoint(draft.rAnkle)
    val (rToe2D, rToeZ) = projectPoint(draft.rToe)
    val (rElbow2D, rElbowZ) = projectPoint(draft.rElbow)
    val (rHand2D, rHandZ) = projectPoint(draft.rHand)

    val torsoDepth = (pelvisZ + spineZ + chestZ + neckZ) * 0.25f
    val headDepth = (neckZ * 0.25f + headZ * 0.75f)
    val leftArmDepth = (lShZ + lElbowZ + lHandZ) / 3f
    val rightArmDepth = (rShZ + rElbowZ + rHandZ) / 3f
    val leftLegDepth = (lHipZ + lKneeZ + lAnkleZ + lToeZ) * 0.25f
    val rightLegDepth = (rHipZ + rKneeZ + rAnkleZ + rToeZ) * 0.25f

    val shadowCenter2D = projectPoint(Vec3(draft.pelvis.x, 0f, draft.pelvis.z)).first
    val propStart2D = draft.propStart3D?.let { projectPoint(it) }
    val propEnd2D = draft.propEnd3D?.let { projectPoint(it) }
    val prop2Start2D = draft.prop2Start3D?.let { projectPoint(it).first }
    val prop2End2D = draft.prop2End3D?.let { projectPoint(it).first }

    val floorMat2D = if (draft.hasFloorMat) {
        listOf(
            projectPoint(Vec3(-0.62f, 0f, 1.12f)).first,
            projectPoint(Vec3(0.62f, 0f, 1.12f)).first,
            projectPoint(Vec3(0.62f, 0f, -1.24f)).first,
            projectPoint(Vec3(-0.62f, 0f, -1.24f)).first
        )
    } else {
        emptyList()
    }
    val wallPanel2D = draft.wallPanelCorners3D.map { projectPoint(it).first }
    val wallPanelDepth = if (draft.wallPanelCorners3D.isNotEmpty()) {
        draft.wallPanelCorners3D.map { projectPoint(it).second }.average().toFloat()
    } else {
        0f
    }

    val projectedCallouts = draft.callouts3D.map { (pos3D, label, primary) ->
        LimbCallout(
            anchor = projectPoint(pos3D).first,
            label = label,
            isPrimary = primary
        )
    }

    // Arc only displays cleanly when camera sees side swing component
    val arcCenter2D = draft.arcCenter3D
        ?.takeIf { profileTurn > 0.22f }
        ?.let { projectPoint(it).first }
    val adjustedArcStart = if (facingSign < 0f) 180f - draft.arcStartDeg - draft.arcSweepDeg else draft.arcStartDeg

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
        headAngleRad = draft.headPitchRad * forwardCamX,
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
        highlightLeftLeg = draft.hlLeftLeg,
        highlightRightLeg = draft.hlRightLeg,
        highlightLeftArm = draft.hlLeftArm,
        highlightRightArm = draft.hlRightArm,
        focusPoint = projectPoint(draft.focus3D).first,
        secondaryFocusPoint = draft.secondaryFocus3D?.let { projectPoint(it).first },
        leftRightCallouts = projectedCallouts,
        shadowCenter = shadowCenter2D,
        shadowSpread = draft.shadowSpread,
        propLineStart = propStart2D?.first,
        propLineEnd = propEnd2D?.first,
        propSecondaryStart = prop2Start2D,
        propSecondaryEnd = prop2End2D,
        propDepth = if (draft.wallPanelCorners3D.isNotEmpty()) wallPanelDepth else ((propStart2D?.second ?: 0f) + (propEnd2D?.second ?: 0f)) * 0.5f,
        wallPanelCorners = wallPanel2D,
        floorMatCorners = floorMat2D,
        arcCenter = arcCenter2D,
        arcRadius = unit * draft.arcRadiusUnits * (0.55f + 0.45f * profileTurn),
        arcStartAngle = adjustedArcStart,
        arcSweepAngle = draft.arcSweepDeg,
        motionArrowStart = draft.arrowStart3D?.let { projectPoint(it).first },
        motionArrowEnd = draft.arrowEnd3D?.let { projectPoint(it).first },
        breathingProgress = draft.breathingProgress,
        showTrail = draft.showTrail
    )
}
