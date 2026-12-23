package com.virgees.deltarun.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.components.KineticExerciseCanvas
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnTopDark
import com.virgees.deltarun.ui.components.StudioLightPreset
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun ColumnScope.GuidedExerciseStageCard(
    state: GuidedExerciseCoachState,
    isCoolDown: Boolean,
    isCompactScreen: Boolean,
    @Suppress("UNUSED_PARAMETER") ringAccent: Color,
    countdownRingColor: Color,
    @Suppress("UNUSED_PARAMETER") primaryContentColor: Color,
    effectivePhase: Float,
    activeCameraYawDeg: Float,
    displayYawDeg: Int,
    isInhale: Boolean,
    tagPrefix: String,
    @Suppress("UNUSED_PARAMETER") ringSize: Dp,
    @Suppress("UNUSED_PARAMETER") ringFontSp: TextUnit,
    titleFontSp: TextUnit,
    guideFontSp: TextUnit,
    tipFontSp: TextUnit,
    onUiClick: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val exercise = state.exercise
    val isSwitchHalfway = state.isSwitchHalfway
    val isFinalCountdown = state.secondsLeft in 1..10

    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val activePillBg = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent
    val activePillBorder = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
    val amberText = if (colors.isDark) ReferenceAmberSolid else colors.warning

    val speedLabel = when {
        state.playbackSpeed < 0.9f -> stringResource(R.string.studio_speed_format, state.playbackSpeed)
        state.playbackSpeed > 1.25f -> stringResource(R.string.studio_speed_fast)
        else -> stringResource(R.string.studio_speed_normal)
    }
    val lightLabel = when (state.lightPreset) {
        StudioLightPreset.STUDIO -> stringResource(R.string.studio_light_studio)
        StudioLightPreset.SUNSET -> stringResource(R.string.studio_light_sunset)
        StudioLightPreset.ARENA -> stringResource(R.string.studio_light_arena)
    }

    // Hero stage card matching 28_warmup_coach.png
    ReferenceModalCard(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        shape = RoundedCornerShape(26.dp),
        borderColor = when {
            isSwitchHalfway -> amberText
            colors.isDark -> ReferenceModalBorderDark
            else -> colors.hairline
        },
        borderWidth = if (isSwitchHalfway) 1.5.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isCompactScreen) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 6.dp else 8.dp)
        ) {
            // Top bar inside hero card: FULL | CLOSE-UP (left), 1.0X / L-R / Breathing (right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StageControlPill(
                        label = stringResource(
                            if (state.isZoomedCloseUp) R.string.studio_zoom_full else R.string.studio_zoom_closeup
                        ),
                        icon = if (state.isZoomedCloseUp) Icons.Filled.ZoomOut else Icons.Filled.ZoomIn,
                        selected = state.isZoomedCloseUp,
                        activeBg = activePillBg,
                        activeBorder = activePillBorder,
                        onClick = {
                            onUiClick()
                            state.toggleZoom()
                        },
                        testTag = "${tagPrefix}_zoom_toggle_button"
                    )

                    StageControlPill(
                        label = speedLabel,
                        icon = Icons.Filled.Speed,
                        selected = state.playbackSpeed != 1.0f,
                        activeBg = activePillBg,
                        activeBorder = activePillBorder,
                        onClick = {
                            onUiClick()
                            state.cyclePlaybackSpeed()
                        },
                        testTag = "${tagPrefix}_speed_toggle_button"
                    )

                    if (exercise.switchSidesHalfway) {
                        StageControlPill(
                            label = "L/R",
                            icon = Icons.Filled.SwapHoriz,
                            selected = isSwitchHalfway,
                            activeBg = ReferenceAmberSolid,
                            activeBorder = ReferenceAmberSolid,
                            selectedInkOverride = ReferenceAmberInk,
                            onClick = {
                                onUiClick()
                                state.toggleManualSide()
                            },
                            testTag = "${tagPrefix}_lr_toggle_button"
                        )
                    }

                    StageControlPill(
                        label = stringResource(R.string.studio_callouts_toggle),
                        icon = Icons.Filled.Visibility,
                        selected = state.showCalloutBadges,
                        activeBg = activePillBg,
                        activeBorder = activePillBorder,
                        onClick = {
                            onUiClick()
                            state.toggleCalloutBadges()
                        },
                        testTag = "${tagPrefix}_callouts_toggle_button"
                    )
                }

                if (exercise.hasBreathingCue) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = insetBg,
                        border = BorderStroke(1.dp, insetBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Air,
                                contentDescription = null,
                                tint = amberText,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isInhale) {
                                    stringResource(R.string.breathe_inhale).uppercase(Locale.US)
                                } else {
                                    stringResource(R.string.breathe_exhale).uppercase(Locale.US)
                                },
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.5.sp,
                                    color = titleColor
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 3D Figure Stage Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(insetBg)
                    .border(
                        1.dp,
                        if (isSwitchHalfway) amberText.copy(alpha = 0.7f) else insetBorder,
                        RoundedCornerShape(20.dp)
                    )
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            state.orbitByDrag(dragAmount)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val zoomScale by animateFloatAsState(
                    targetValue = if (state.isZoomedCloseUp) 1.38f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "stage_zoom_scale"
                )
                val zoomShiftFrac by animateFloatAsState(
                    targetValue = if (state.isZoomedCloseUp) 0.14f else 0.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "stage_zoom_shift"
                )

                AnimatedContent(
                    targetState = Pair(exercise.animType, state.currentActiveSide),
                    transitionSpec = {
                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f)) togetherWith
                            (fadeOut(tween(150)) + scaleOut(targetScale = 0.94f))
                    },
                    label = "avatar_3d_stage",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationY = size.height * zoomShiftFrac
                        }
                ) { (animType, side) ->
                    KineticExerciseCanvas(
                        type = animType,
                        phase = effectivePhase,
                        activeSide = side,
                        isCoolDown = isCoolDown,
                        bodyColor = titleColor,
                        accentColor = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent,
                        secondaryColor = ReferenceAmberSolid,
                        guideColor = insetBorder,
                        showCalloutBadges = state.showCalloutBadges,
                        cameraYawDeg = activeCameraYawDeg,
                        lightPreset = state.lightPreset,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }

                // Compact live yaw pill top-left
                Surface(
                    shape = CircleShape,
                    color = (if (colors.isDark) ReferenceModalBorderDark else colors.cardBackground).copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, insetBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (!state.isPlaying) mutedColor else ReferenceAmberSolid)
                        )
                        Text(
                            text = stringResource(
                                R.string.warmup_live_form_yaw_format,
                                stringResource(R.string.studio_live_form_label),
                                displayYawDeg
                            ),
                            style = TextStyle(
                                fontFamily = SoraFontFamily,
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                fontSize = 9.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                // Solid Amber SWITCH SIDES NOW pill right above bottom edge inside stage card
                if (isSwitchHalfway) {
                    Surface(
                        shape = CircleShape,
                        color = ReferenceAmberSolid,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(ReferenceAmberInk)
                            )
                            Text(
                                text = stringResource(R.string.warmup_switch_sides).uppercase(Locale.US),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.7.sp,
                                    color = ReferenceAmberInk
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Active limb cue banner (supports tap-to-flip L/R on unilateral exercises)
            Surface(
                shape = CircleShape,
                color = if (isSwitchHalfway) {
                    ReferenceAmberSolid.copy(alpha = 0.22f)
                } else {
                    insetBg
                },
                border = BorderStroke(
                    1.dp,
                    if (isSwitchHalfway) amberText else insetBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .then(
                        if (exercise.switchSidesHalfway) {
                            Modifier.clickable(role = Role.Button) {
                                onUiClick()
                                state.toggleManualSide()
                            }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("${tagPrefix}_active_limb_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = if (isSwitchHalfway) amberText else mutedColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = state.activeLimbBannerText,
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            color = if (isSwitchHalfway) amberText else titleColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom row inside hero card: Exercise title/subtitle (left) + large tabular 00:30 (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = exercise,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically { it / 6 }) togetherWith fadeOut(tween(150))
                    },
                    label = "stretch_text",
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title.uppercase(Locale.US),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontSize = titleFontSp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = titleColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.simpleGuide,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = mutedColor,
                                fontSize = guideFontSp,
                                lineHeight = (guideFontSp.value + 3f).sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.tip,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = amberText,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = tipFontSp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = "%02d:%02d".format(state.secondsLeft / 60, state.secondsLeft % 60),
                    style = TextStyle(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactScreen) 28.sp else 34.sp,
                        letterSpacing = (-0.6).sp,
                        fontFeatureSettings = "tnum",
                        color = if (isFinalCountdown) countdownRingColor else titleColor
                    ),
                    maxLines = 1,
                    modifier = Modifier.testTag("${tagPrefix}_countdown_ring")
                )
            }
        }
    }

    // Angle & Lighting pill strip right below the hero stage card matching 28_warmup_coach.png
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StageControlPill(
            label = stringResource(R.string.camera_orbit_auto),
            icon = Icons.Filled.Refresh,
            selected = state.autoOrbit360,
            activeBg = activePillBg,
            activeBorder = activePillBorder,
            onClick = {
                onUiClick()
                state.toggleAutoOrbit()
            },
            testTag = "${tagPrefix}_camera_auto_360"
        )

        listOf(
            stringResource(R.string.camera_orbit_front) to 0f,
            stringResource(R.string.camera_orbit_quarter) to 40f,
            stringResource(R.string.camera_orbit_side) to 90f,
            stringResource(R.string.camera_orbit_back) to 180f
        ).forEach { (presetLabel, yawTarget) ->
            val isSelected = !state.autoOrbit360 &&
                abs((((state.manualCameraYawDeg - yawTarget) % 360f) + 540f) % 360f - 180f) < 12f
            StageControlPill(
                label = presetLabel,
                selected = isSelected,
                activeBg = activePillBg,
                activeBorder = activePillBorder,
                onClick = {
                    onUiClick()
                    state.setManualYaw(yawTarget)
                }
            )
        }

        StageControlPill(
            label = lightLabel,
            icon = Icons.Filled.WbSunny,
            selected = false,
            iconTintOverride = state.lightPreset.rimTint,
            activeBg = activePillBg,
            activeBorder = activePillBorder,
            onClick = {
                onUiClick()
                state.cycleLightPreset()
            },
            testTag = "${tagPrefix}_light_preset_button"
        )
    }
}

@Composable
private fun StageControlPill(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeBorder: Color,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    iconTintOverride: Color? = null,
    selectedInkOverride: Color? = null,
    testTag: String? = null
) {
    val colors = LocalDeltaRunColors.current
    val idleBg = if (colors.isDark) ReferenceModalBorderDark.copy(alpha = 0.92f) else colors.cardBackground.copy(alpha = 0.96f)
    val idleBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val amberTint = if (colors.isDark) ReferenceAmberSolid else colors.warning
    val fg = if (selected) (selectedInkOverride ?: Color.White) else titleColor

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = if (selected) activeBg else idleBg,
            shape = CircleShape,
            border = BorderStroke(1.dp, if (selected) activeBorder else idleBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTintOverride ?: if (selected) fg else amberTint,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = label.uppercase(Locale.US),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.45.sp,
                        color = fg
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
