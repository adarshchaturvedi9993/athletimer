package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.config.LocalFeatureFlagsProvider
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Biomechanical 3D human running gait solver driving the realistic HumanAnatomyRenderer.
 * - Syncs stride frequency to real-time cadenceSpm / speedMps
 * - Models authentic flight bounce, sprint torso lean, knee drive, rear kick-back, and 90-deg arm swing
 * - Smoothly rests in an athletic recovery breathing stance when paused / auto-paused / ready
 */
internal fun computeRunningHumanPose(
    stridePhase: Float,
    speedMps: Float,
    cadenceSpm: Int,
    isRunning: Boolean,
    cx: Float,
    groundY: Float,
    unit: Float,
    cameraYawDeg: Float = 66f
): HumanAvatarPose {
    val normYaw = ((cameraYawDeg % 360f) + 360f) % 360f
    val activeMotion = isRunning && (speedMps > 0.25f || cadenceSpm > 30 || stridePhase != 0f)
    val speedNorm = when {
        !isRunning -> 0f
        speedMps > 0.35f -> ((speedMps - 0.5f) / 4.5f).coerceIn(0.32f, 1.0f)
        cadenceSpm > 40 -> (cadenceSpm / 185f).coerceIn(0.38f, 1.0f)
        else -> 0.52f // Gentle active jog rhythm once timer starts running
    }

    val breath = (sin(stridePhase * 0.45f) + 1f) * 0.5f
    val torsoLen = 0.94f
    val neckHeadDist = 0.39f

    // Sprint forward lean increases smoothly with pace (0 rad stationary -> 0.24 rad fast tempo)
    val leanRad = if (isRunning) 0.08f + speedNorm * 0.16f else 0.02f
    val bounceY = if (activeMotion && isRunning) {
        abs(sin(stridePhase)) * (0.045f + speedNorm * 0.055f)
    } else {
        breath * 0.012f
    }

    val hipY = 1.25f + bounceY
    val sinLean = sin(leanRad)
    val cosLean = cos(leanRad)

    val pelvis = Vec3(0f, hipY, 0f)
    val spineMid = Vec3(0f, hipY + torsoLen * 0.48f * cosLean, torsoLen * 0.48f * sinLean)
    val chest = Vec3(0f, hipY + torsoLen * 0.74f * cosLean, torsoLen * 0.74f * sinLean)
    val neckBase = Vec3(0f, hipY + torsoLen * cosLean, torsoLen * sinLean)
    val head = Vec3(
        0f,
        neckBase.y + neckHeadDist * cos(leanRad * 0.45f),
        neckBase.z + neckHeadDist * sin(leanRad * 0.45f)
    )

    // Subtle shoulder counter-twist opposite to pelvic stride
    val twist = if (isRunning) sin(stridePhase) * (0.045f + speedNorm * 0.035f) else 0f
    val lShoulder = Vec3(MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z - twist)
    val rShoulder = Vec3(-MALE_SHOULDER_HALF_W, neckBase.y - 0.02f, neckBase.z + twist)
    val lHip = Vec3(MALE_HIP_HALF_W, hipY, twist * 0.45f)
    val rHip = Vec3(-MALE_HIP_HALF_W, hipY, -twist * 0.45f)

    fun solveLeg(legPhase: Float, sideX: Float, hipPos: Vec3): Triple<Vec3, Vec3, Vec3> {
        if (!isRunning) {
            val knee = Vec3(sideX * 1.1f, 0.65f, 0.04f)
            val ankle = Vec3(sideX * 1.1f, 0.06f, -0.02f)
            val toe = Vec3(sideX * 1.1f, 0.03f, 0.21f)
            return Triple(knee, ankle, toe)
        }
        val swing = sin(legPhase) // +1 forward drive, -1 rear push-off
        val lift = ((swing + 0.15f).coerceAtLeast(0f))
        val strideSpan = 0.36f + speedNorm * 0.22f

        val kneeZ = hipPos.z + swing * strideSpan * 0.92f + 0.08f
        val kneeY = 0.63f + lift * (0.20f + speedNorm * 0.14f)
        val knee = Vec3(sideX * 1.08f, kneeY, kneeZ)

        // Backswing folds heel toward glute; frontswing extends toward midfoot landing
        val heelFold = ((-swing).coerceAtLeast(0f)) * (0.26f + speedNorm * 0.18f)
        val ankleZ = kneeZ - 0.18f - heelFold * 0.42f + (if (swing > 0f) swing * 0.24f else swing * 0.30f)
        val ankleY = (0.07f + lift * 0.16f + heelFold * 0.36f).coerceIn(0.06f, 0.72f)
        val ankle = Vec3(sideX * 1.06f, ankleY, ankleZ)

        val toeLift = if (swing < 0f) -0.04f else 0.02f
        val toe = Vec3(sideX * 1.06f, (ankleY + toeLift - 0.02f).coerceAtLeast(0.03f), ankleZ + 0.20f)
        return Triple(knee, ankle, toe)
    }

    fun solveArm(armPhase: Float, sideX: Float, shoulderPos: Vec3): Pair<Vec3, Vec3> {
        if (!isRunning) {
            val elbow = Vec3(sideX * 1.24f, shoulderPos.y - 0.32f, shoulderPos.z - 0.02f)
            val hand = Vec3(sideX * 1.15f, shoulderPos.y - 0.56f, shoulderPos.z + 0.10f)
            return elbow to hand
        }
        val armSwing = sin(armPhase) // +1 elbow forward, -1 elbow back
        val amp = 0.22f + speedNorm * 0.14f
        val elbowZ = shoulderPos.z + armSwing * amp - 0.04f
        val elbowY = shoulderPos.y - 0.30f + abs(armSwing) * 0.06f
        val elbow = Vec3(sideX * 1.24f, elbowY, elbowZ)

        val handZ = elbowZ + 0.24f + armSwing * 0.12f
        val handY = elbowY + 0.14f + (armSwing.coerceAtLeast(0f)) * 0.14f
        val hand = Vec3(sideX * 0.96f, handY, handZ)
        return elbow to hand
    }

    val (lKnee, lAnkle, lToe) = solveLeg(stridePhase, 0.135f, lHip)
    val (rKnee, rAnkle, rToe) = solveLeg(stridePhase + PI.toFloat(), -0.135f, rHip)
    // Arms pump opposite to same-side leg
    val (lElbow, lHand) = solveArm(stridePhase + PI.toFloat(), 0.22f, lShoulder)
    val (rElbow, rHand) = solveArm(stridePhase, -0.22f, rShoulder)

    // 3D Camera Orbit Projection (default 66° dynamic 3/4 athletic profile)
    val theta = (normYaw * PI / 180.0).toFloat()
    val cosT = cos(theta)
    val sinT = sin(theta)
    val focal = 6.4f

    fun rotateCam(p: Vec3): Vec3 {
        val xCam = p.x * cosT - p.z * sinT
        val zCam = p.x * sinT + p.z * cosT
        return Vec3(xCam, p.y, zCam)
    }

    fun projectPoint(p: Vec3): Pair<Offset, Float> {
        val cam = rotateCam(p)
        val persp = focal / (focal - cam.z).coerceAtLeast(2.0f)
        val sx = cx + cam.x * unit * persp
        val sy = groundY - (cam.y * unit * persp) + cam.z * unit * 0.07f
        return Offset(sx, sy) to cam.z
    }

    fun depthScale(avgZ: Float): Float = (focal / (focal - avgZ).coerceAtLeast(2.2f)).coerceIn(0.84f, 1.16f)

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
        headAngleRad = leanRad * 0.35f * forwardCamX,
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
        focusPoint = chest2D,
        shadowCenter = projectPoint(Vec3(0f, 0f, 0.04f)).first,
        shadowSpread = if (isRunning) 1.08f else 0.92f
    )
}

/**
 * Lightweight Realistic Human Running Companion Widget.
 * Renders Z-sorted anatomical runner figure synced to live GPS speed & step cadence.
 */
@Composable
fun RealisticRunnerCanvas(
    isRunning: Boolean,
    isAutoPaused: Boolean,
    speedMps: Float,
    cadenceSpm: Int,
    animationsEnabled: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    guideColor: Color,
    cameraYawDeg: Float = 294f, // 3/4 view running left-to-right cleanly!
    lightPreset: StudioLightPreset = StudioLightPreset.STUDIO,
    modifier: Modifier = Modifier
) {
    val scratchPath = remember { Path() }
    val sortedLayers = remember { ArrayList<Pair<AvatarRenderLayer, Float>>(6) }
    var stridePhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isRunning, isAutoPaused, speedMps, cadenceSpm, animationsEnabled) {
        if (!animationsEnabled) {
            stridePhase = 0.6f
            return@LaunchedEffect
        }
        val activeRun = isRunning && !isAutoPaused
        if (!activeRun) {
            // Smooth gentle idle breathing loop (low-frequency)
            var lastNanos = 0L
            while (true) {
                withFrameNanos { nanos ->
                    val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.06f)
                    lastNanos = nanos
                    stridePhase = (stridePhase + dt * 1.4f) % (2f * PI.toFloat())
                }
            }
        } else {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { nanos ->
                    val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.06f)
                    lastNanos = nanos
                    // Realistic cadence: spm/60 cycles per sec * 0.5 (1 cycle = L + R step) * 2*PI
                    val effectiveSpm = when {
                        cadenceSpm > 40 -> cadenceSpm.toFloat().coerceIn(90f, 220f)
                        speedMps > 0.4f -> (138f + speedMps * 12f).coerceIn(138f, 205f)
                        else -> 154f
                    }
                    val radPerSec = (effectiveSpm / 120f) * (2f * PI.toFloat())
                    stridePhase = (stridePhase + dt * radPerSec) % (2f * PI.toFloat())
                }
            }
        }
    }

    val anatomyRendererEnabled = LocalFeatureFlagsProvider.current.enableHumanAnatomyRenderer

    Canvas(modifier = modifier) {
        if (size.width <= 2f || size.height <= 2f) return@Canvas
        val cx = size.width * 0.50f
        val groundY = size.height * 0.89f
        val unit = size.minDimension * 0.34f
        if (unit <= 0.5f) return@Canvas
        val activeRun = isRunning && !isAutoPaused

        if (!anatomyRendererEnabled) {
            val cy = size.height * 0.50f
            val pulse = (sin(stridePhase) + 1f) * 0.5f
            val outerR = size.minDimension * (0.24f + if (activeRun) pulse * 0.12f else 0.03f)
            drawCircle(
                color = accentColor.copy(alpha = if (activeRun) 0.22f else 0.10f),
                radius = outerR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = if (activeRun) accentColor else guideColor,
                radius = size.minDimension * 0.13f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = secondaryColor,
                radius = size.minDimension * 0.055f,
                center = Offset(cx, cy)
            )
            return@Canvas
        }

        val pose = computeRunningHumanPose(
            stridePhase = stridePhase,
            speedMps = speedMps,
            cadenceSpm = cadenceSpm,
            isRunning = activeRun,
            cx = cx,
            groundY = groundY,
            unit = unit,
            cameraYawDeg = cameraYawDeg
        )

        // Subtle track rim glow & ground horizon line
        drawOval(
            brush = safeRadialBrush(
                colors = listOf(lightPreset.rimTint.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(cx, groundY),
                radius = (unit * 1.4f).coerceAtLeast(1f)
            ),
            topLeft = Offset(cx - unit * 1.2f, groundY - unit * 0.22f),
            size = Size(unit * 2.4f, unit * 0.44f)
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, guideColor.copy(alpha = 0.55f), Color.Transparent)
            ),
            start = Offset(size.width * 0.08f, groundY),
            end = Offset(size.width * 0.92f, groundY),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        val shadowW = unit * 1.18f * pose.shadowSpread
        val shadowH = unit * 0.21f
        drawFootContactShadows(pose = pose, groundY = groundY, unit = unit)
        drawOval(
            brush = safeRadialBrush(
                colors = listOf(
                    Color.Black.copy(alpha = 0.34f),
                    Color.Black.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(pose.shadowCenter.x, pose.shadowCenter.y + shadowH * 0.20f),
                radius = (shadowW * 0.65f).coerceAtLeast(1f)
            ),
            topLeft = Offset(pose.shadowCenter.x - shadowW * 0.5f, pose.shadowCenter.y - shadowH * 0.3f),
            size = Size(shadowW, shadowH)
        )

        // Crisp subtle air-flow streaks behind runner when active
        if (activeRun) {
            val dir = -pose.facingSign
            val streakAlpha = 0.34f
            listOf(0.28f to 0.38f, 0.48f to 0.52f, 0.68f to 0.30f).forEachIndexed { idx, (yFrac, lenFrac) ->
                val y = size.height * yFrac
                val xStart = cx + dir * unit * (0.45f + idx * 0.08f)
                val xEnd = xStart + dir * size.width * lenFrac * 0.55f
                if (abs(xEnd - xStart) >= 1f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accentColor.copy(alpha = streakAlpha), Color.Transparent),
                            startX = xStart,
                            endX = xEnd
                        ),
                        start = Offset(xStart, y),
                        end = Offset(xEnd, y),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Z-sorted photorealistic anatomical athlete layers
        HumanAnatomyGeometry.sortAvatarLayers(pose = pose, includeProp = false, out = sortedLayers)

        for (i in sortedLayers.indices) {
            when (sortedLayers[i].first) {
                AvatarRenderLayer.LEFT_LEG -> drawPhotorealLeg(
                    path = scratchPath,
                    hip = pose.leftHip,
                    knee = pose.leftKnee,
                    ankle = pose.leftAnkle,
                    toe = pose.leftToe,
                    unit = unit,
                    limbScale = pose.leftLegScale,
                    limbDepth = pose.leftLegDepth,
                    isHighlighted = false,
                    highlightColor = accentColor,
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
                    isHighlighted = false,
                    highlightColor = accentColor,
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
                    trimColor = accentColor,
                    lightPreset = lightPreset
                )
                AvatarRenderLayer.HEAD -> drawPhotorealHead(
                    path = scratchPath,
                    pose = pose,
                    unit = unit,
                    blinkFactor = HumanAnatomyGeometry.computeBlinkFactor(stridePhase),
                    headbandColor = secondaryColor,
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
                    isHighlighted = false,
                    highlightColor = secondaryColor,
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
                    isHighlighted = false,
                    highlightColor = secondaryColor,
                    facingSign = pose.facingSign,
                    profileTurn = pose.profileTurn,
                    isLeftArm = false,
                    lightPreset = lightPreset
                )
                AvatarRenderLayer.PROP -> Unit
            }
        }
    }
}
