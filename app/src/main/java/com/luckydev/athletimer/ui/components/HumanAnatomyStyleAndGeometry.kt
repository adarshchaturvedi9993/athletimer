package com.luckydev.athletimer.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.luckydev.athletimer.ui.theme.AnatomyBadgeDarkText
import com.luckydev.athletimer.ui.theme.AnatomyEyeIris
import com.luckydev.athletimer.ui.theme.AnatomyHairBase
import com.luckydev.athletimer.ui.theme.AnatomyHairMid
import com.luckydev.athletimer.ui.theme.AnatomyHairShadow
import com.luckydev.athletimer.ui.theme.AnatomyHairSheen
import com.luckydev.athletimer.ui.theme.AnatomyLipLower
import com.luckydev.athletimer.ui.theme.AnatomyLipUpper
import com.luckydev.athletimer.ui.theme.AnatomyPupilBlack
import com.luckydev.athletimer.ui.theme.AnatomyScleraWhite
import com.luckydev.athletimer.ui.theme.AnatomyShoeMidsoleLight
import com.luckydev.athletimer.ui.theme.AnatomyShoeMidsoleShade
import com.luckydev.athletimer.ui.theme.AnatomyShoeOutsoleDark
import com.luckydev.athletimer.ui.theme.AnatomyShortsHighlight
import com.luckydev.athletimer.ui.theme.AnatomyShortsMid
import com.luckydev.athletimer.ui.theme.AnatomyShortsShadow
import com.luckydev.athletimer.ui.theme.AnatomySingletHighlight
import com.luckydev.athletimer.ui.theme.AnatomySingletMid
import com.luckydev.athletimer.ui.theme.AnatomySingletShadow
import com.luckydev.athletimer.ui.theme.AnatomySkinDeepShadow
import com.luckydev.athletimer.ui.theme.AnatomySkinHighlight
import com.luckydev.athletimer.ui.theme.AnatomySkinLight
import com.luckydev.athletimer.ui.theme.AnatomySkinMid
import com.luckydev.athletimer.ui.theme.AnatomySkinShadow
import com.luckydev.athletimer.ui.theme.AnatomySkinWarm
import com.luckydev.athletimer.ui.theme.AnatomySockShadow
import com.luckydev.athletimer.ui.theme.AnatomySockWhite
import com.luckydev.athletimer.ui.theme.AnatomyWatchBandDark
import com.luckydev.athletimer.ui.theme.AnatomyWatchBezelDark
import com.luckydev.athletimer.ui.theme.AnatomyWatchFaceDark
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

internal enum class AvatarRenderLayer {
    LEFT_LEG,
    RIGHT_LEG,
    TORSO,
    HEAD,
    LEFT_ARM,
    RIGHT_ARM,
    PROP
}

internal data class LimbSkinPalette(
    val depthLum: Float,
    val isNearLayer: Boolean,
    val highlight: Color,
    val light: Color,
    val mid: Color,
    val shadow: Color
)

/**
 * Pure color palette, luminance shading, Z-depth sorting, and anatomical projection geometry
 * for the 3D human figure, kept strictly free of Canvas / DrawScope drawing calls.
 */
internal object HumanAnatomyPalette {
    val SkinHighlight = AnatomySkinHighlight
    val SkinLight = AnatomySkinLight
    val SkinMid = AnatomySkinMid
    val SkinWarm = AnatomySkinWarm
    val SkinShadow = AnatomySkinShadow
    val SkinDeepShadow = AnatomySkinDeepShadow

    val HairBase = AnatomyHairBase
    val HairMid = AnatomyHairMid
    val HairSheen = AnatomyHairSheen
    val HairShadow = AnatomyHairShadow
    val EyeIris = AnatomyEyeIris
    val ScleraWhite = AnatomyScleraWhite
    val PupilBlack = AnatomyPupilBlack
    val LipUpper = AnatomyLipUpper
    val LipLower = AnatomyLipLower

    val SingletHighlight = AnatomySingletHighlight
    val SingletMid = AnatomySingletMid
    val SingletShadow = AnatomySingletShadow
    val ShortsHighlight = AnatomyShortsHighlight
    val ShortsMid = AnatomyShortsMid
    val ShortsShadow = AnatomyShortsShadow
    val SockWhite = AnatomySockWhite
    val SockShadow = AnatomySockShadow
    val BadgeDarkText = AnatomyBadgeDarkText
    val WatchBandDark = AnatomyWatchBandDark
    val WatchBezelDark = AnatomyWatchBezelDark
    val WatchFaceDark = AnatomyWatchFaceDark
    val ShoeMidsoleLight = AnatomyShoeMidsoleLight
    val ShoeMidsoleShade = AnatomyShoeMidsoleShade
    val ShoeOutsoleDark = AnatomyShoeOutsoleDark
}

internal object HumanAnatomyGeometry {
    fun computeLimbSkinPalette(limbDepth: Float): LimbSkinPalette {
        val depthLum = (0.88f + limbDepth * 0.13f).coerceIn(0.74f, 1.04f)
        return LimbSkinPalette(
            depthLum = depthLum,
            isNearLayer = limbDepth >= 0f,
            highlight = HumanAnatomyPalette.SkinHighlight.scaleLum(depthLum),
            light = HumanAnatomyPalette.SkinLight.scaleLum(depthLum),
            mid = HumanAnatomyPalette.SkinMid.scaleLum(depthLum),
            shadow = HumanAnatomyPalette.SkinShadow.scaleLum(depthLum)
        )
    }

    /**
     * Computes whether the limb's `+normal` side corresponds to the anatomical anterior/outer surface (`+1f` or `-1f`),
     * blending smoothly between lateral musculature (front/back view) and sagittal muscle silhouette (3/4 & side view).
     */
    fun computeLimbSideSign(
        start: Offset,
        end: Offset,
        facingSign: Float,
        profileTurn: Float,
        lateralSideSign: Float
    ): Float {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val tx = facingSign * profileTurn + lateralSideSign * (1f - profileTurn) * 0.65f
        val ty = -0.18f * profileTurn
        val dot = nx * tx + ny * ty
        return if (dot >= 0f) 1f else -1f
    }

    fun sortAvatarLayers(
        pose: HumanAvatarPose,
        includeProp: Boolean,
        out: MutableList<Pair<AvatarRenderLayer, Float>>
    ) {
        out.clear()
        out.add(AvatarRenderLayer.TORSO to pose.torsoDepth)
        out.add(AvatarRenderLayer.HEAD to pose.headDepth)
        out.add(AvatarRenderLayer.LEFT_LEG to pose.leftLegDepth)
        out.add(AvatarRenderLayer.RIGHT_LEG to pose.rightLegDepth)
        out.add(AvatarRenderLayer.LEFT_ARM to pose.leftArmDepth)
        out.add(AvatarRenderLayer.RIGHT_ARM to pose.rightArmDepth)
        if (includeProp && pose.propLineStart != null && pose.propLineEnd != null) {
            out.add(AvatarRenderLayer.PROP to pose.propDepth)
        }
        out.sortBy { it.second }
    }

    fun computeBlinkFactor(phase: Float): Float {
        val twoPi = 2f * PI.toFloat()
        val wrappedPhase = ((phase % twoPi) + twoPi) % twoPi
        return if (wrappedPhase in 5.75f..6.12f) {
            sin(((wrappedPhase - 5.75f) / 0.37f) * PI.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    }
}

internal fun Color.scaleLum(factor: Float): Color =
    Color(
        red = (red * factor).coerceIn(0f, 1f),
        green = (green * factor).coerceIn(0f, 1f),
        blue = (blue * factor).coerceIn(0f, 1f),
        alpha = alpha
    )

internal fun Color.luminanceApprox(): Float = 0.299f * red + 0.587f * green + 0.114f * blue
