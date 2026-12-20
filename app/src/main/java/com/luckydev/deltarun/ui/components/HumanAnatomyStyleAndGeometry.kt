package com.luckydev.deltarun.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.luckydev.deltarun.ui.theme.AnatomyBadgeDarkText
import com.luckydev.deltarun.ui.theme.AnatomyEyeIris
import com.luckydev.deltarun.ui.theme.AnatomyEyeIrisBright
import com.luckydev.deltarun.ui.theme.AnatomyHairBase
import com.luckydev.deltarun.ui.theme.AnatomyHairMid
import com.luckydev.deltarun.ui.theme.AnatomyHairShadow
import com.luckydev.deltarun.ui.theme.AnatomyHairSheen
import com.luckydev.deltarun.ui.theme.AnatomyLipLower
import com.luckydev.deltarun.ui.theme.AnatomyLipUpper
import com.luckydev.deltarun.ui.theme.AnatomyPupilBlack
import com.luckydev.deltarun.ui.theme.AnatomyScleraShade
import com.luckydev.deltarun.ui.theme.AnatomyScleraWhite
import com.luckydev.deltarun.ui.theme.AnatomyShoeAccentOrange
import com.luckydev.deltarun.ui.theme.AnatomyShoeMidsoleLight
import com.luckydev.deltarun.ui.theme.AnatomyShoeMidsoleShade
import com.luckydev.deltarun.ui.theme.AnatomyShoeOutsoleDark
import com.luckydev.deltarun.ui.theme.AnatomyShortsHighlight
import com.luckydev.deltarun.ui.theme.AnatomyShortsMid
import com.luckydev.deltarun.ui.theme.AnatomyShortsShadow
import com.luckydev.deltarun.ui.theme.AnatomySingletHighlight
import com.luckydev.deltarun.ui.theme.AnatomySingletMid
import com.luckydev.deltarun.ui.theme.AnatomySingletShadow
import com.luckydev.deltarun.ui.theme.AnatomySkinCrease
import com.luckydev.deltarun.ui.theme.AnatomySkinDeepShadow
import com.luckydev.deltarun.ui.theme.AnatomySkinHighlight
import com.luckydev.deltarun.ui.theme.AnatomySkinLight
import com.luckydev.deltarun.ui.theme.AnatomySkinMid
import com.luckydev.deltarun.ui.theme.AnatomySkinShadow
import com.luckydev.deltarun.ui.theme.AnatomySkinWarm
import com.luckydev.deltarun.ui.theme.AnatomySockShadow
import com.luckydev.deltarun.ui.theme.AnatomySockWhite
import com.luckydev.deltarun.ui.theme.AnatomyStubbleTone
import com.luckydev.deltarun.ui.theme.AnatomyWatchBandDark
import com.luckydev.deltarun.ui.theme.AnatomyWatchBezelDark
import com.luckydev.deltarun.ui.theme.AnatomyWatchFaceDark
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

enum class StudioLightPreset(
    val keyTint: Color,
    val rimTint: Color,
    val ambientTop: Color,
    val ambientBottom: Color,
    val floorTint: Color,
    val spotlightColor: Color
) {
    STUDIO(
        keyTint = Color(0xFFFFF8F0),
        rimTint = Color(0xFFB7D4F5),
        ambientTop = Color(0xFF1D2432),
        ambientBottom = Color(0xFF0F141D),
        floorTint = Color(0xFF283244),
        spotlightColor = Color(0xFFFFF4E6)
    ),
    SUNSET(
        keyTint = Color(0xFFFFD8B0),
        rimTint = Color(0xFFFF8F5A),
        ambientTop = Color(0xFF2E1A22),
        ambientBottom = Color(0xFF160D12),
        floorTint = Color(0xFF3A2326),
        spotlightColor = Color(0xFFFFCE9B)
    ),
    ARENA(
        keyTint = Color(0xFFE6F4FF),
        rimTint = Color(0xFF38BDF8),
        ambientTop = Color(0xFF11202E),
        ambientBottom = Color(0xFF080F17),
        floorTint = Color(0xFF172D42),
        spotlightColor = Color(0xFFD0ECFF)
    );

    fun next(): StudioLightPreset {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

internal data class LimbSkinPalette(
    val depthLum: Float,
    val isNearLayer: Boolean,
    val highlight: Color,
    val light: Color,
    val mid: Color,
    val shadow: Color,
    val deepShadow: Color,
    val rimBounce: Color,
    val subsurfaceWarm: Color,
    val crease: Color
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
    val SkinCrease = AnatomySkinCrease
    val StubbleTone = AnatomyStubbleTone

    val HairBase = AnatomyHairBase
    val HairMid = AnatomyHairMid
    val HairSheen = AnatomyHairSheen
    val HairShadow = AnatomyHairShadow
    val EyeIris = AnatomyEyeIris
    val EyeIrisBright = AnatomyEyeIrisBright
    val ScleraWhite = AnatomyScleraWhite
    val ScleraShade = AnatomyScleraShade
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
    val ShoeAccentOrange = AnatomyShoeAccentOrange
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
            shadow = HumanAnatomyPalette.SkinShadow.scaleLum(depthLum),
            deepShadow = HumanAnatomyPalette.SkinDeepShadow.scaleLum(depthLum),
            rimBounce = HumanAnatomyPalette.SkinWarm.scaleLum((depthLum * 0.96f).coerceIn(0.70f, 1.0f)),
            subsurfaceWarm = HumanAnatomyPalette.SkinWarm.scaleLum((depthLum * 0.98f).coerceIn(0.74f, 1.04f)),
            crease = HumanAnatomyPalette.SkinCrease.scaleLum((depthLum * 0.92f).coerceIn(0.68f, 1.0f))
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
        val hasProp = (pose.propLineStart != null && pose.propLineEnd != null) || pose.wallPanelCorners.size == 4
        if (includeProp && hasProp) {
            out.add(AvatarRenderLayer.PROP to pose.propDepth)
        }
        out.sortBy { it.second }
    }

    // Global 3D studio key light direction from upper-left-front (matching sculpted 3D studio look)
    const val STUDIO_LIGHT_X = -0.80f
    const val STUDIO_LIGHT_Y = -0.46f

    /**
     * Aligns a limb segment's shading axis with the global 3D studio key light so all body segments
     * share a unified directional light side and core shadow side.
     */
    fun computeStudioLightAxis(
        nx: Float,
        ny: Float,
        defaultSideSign: Float
    ): Float {
        val dot = nx * STUDIO_LIGHT_X + ny * STUDIO_LIGHT_Y
        return when {
            dot > 0.12f -> 1f
            dot < -0.12f -> -1f
            else -> defaultSideSign
        }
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
