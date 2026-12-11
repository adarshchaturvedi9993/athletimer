package com.luckydev.athletimer.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
    val SkinHighlight = Color(0xFFFCE3CE)
    val SkinLight = Color(0xFFF0C1A0)
    val SkinMid = Color(0xFFD69570)
    val SkinWarm = Color(0xFFC47F60)
    val SkinShadow = Color(0xFF985B41)
    val SkinDeepShadow = Color(0xFF6B3C2B)

    val HairBase = Color(0xFF1E1515)
    val HairMid = Color(0xFF2D2120)
    val HairSheen = Color(0xFF4A3936)
    val EyeIris = Color(0xFF4B3022)
    val LipUpper = Color(0xFFA75D53)
    val LipLower = Color(0xFFC4796D)

    val SingletHighlight = Color(0xFFAF253E)
    val SingletMid = Color(0xFF7B1225)
    val SingletShadow = Color(0xFF410712)
    val ShortsHighlight = Color(0xFF392D36)
    val ShortsMid = Color(0xFF221A20)
    val ShortsShadow = Color(0xFF120D11)
    val SockWhite = Color(0xFFF3ECE2)
    val SockShadow = Color(0xFFC2B7AB)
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
