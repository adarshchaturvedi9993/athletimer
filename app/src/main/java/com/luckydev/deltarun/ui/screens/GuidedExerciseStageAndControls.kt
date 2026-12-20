package com.luckydev.deltarun.ui.screens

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
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.components.GlassCard
import com.luckydev.deltarun.ui.components.GlassPill
import com.luckydev.deltarun.ui.components.KineticExerciseCanvas
import com.luckydev.deltarun.ui.components.StudioLightPreset
import com.luckydev.deltarun.ui.components.rememberGlassBorderBrush
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import kotlin.math.abs

@Composable
internal fun ColumnScope.GuidedExerciseStageCard(
    state: GuidedExerciseCoachState,
    isCoolDown: Boolean,
    isCompactScreen: Boolean,
    ringAccent: Color,
    countdownRingColor: Color,
    primaryContentColor: Color,
    effectivePhase: Float,
    activeCameraYawDeg: Float,
    displayYawDeg: Int,
    isInhale: Boolean,
    tagPrefix: String,
    ringSize: Dp,
    ringFontSp: TextUnit,
    titleFontSp: TextUnit,
    guideFontSp: TextUnit,
    tipFontSp: TextUnit,
    onUiClick: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val exercise = state.exercise
    val isSwitchHalfway = state.isSwitchHalfway
    val isFinalCountdown = state.secondsLeft in 1..10
    val stageBorderBrush = rememberGlassBorderBrush(
        highlighted = isSwitchHalfway,
        accentColor = colors.secondaryAccent
    )

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        shape = RoundedCornerShape(22.dp),
        elevated = true,
        highlighted = isSwitchHalfway,
        accentColor = colors.secondaryAccent
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isCompactScreen) 9.dp else 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 5.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassPill(
                    shape = RoundedCornerShape(8.dp),
                    containerColor = ringAccent.copy(alpha = if (colors.isDark) 0.18f else 0.14f),
                    borderColor = ringAccent
                ) {
                    Text(
                        text = exercise.targetArea,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (colors.isDark) colors.accent else colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            fontSize = if (isCompactScreen) 9.5.sp else 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                if (isSwitchHalfway) {
                    GlassPill(
                        shape = RoundedCornerShape(8.dp),
                        containerColor = colors.secondaryAccent.copy(alpha = 0.22f),
                        borderColor = colors.secondaryAccent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = null,
                                tint = colors.secondaryAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.warmup_switch_sides),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactScreen) 9.5.sp else 10.5.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                } else if (exercise.hasBreathingCue) {
                    GlassPill(
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Air,
                                contentDescription = null,
                                tint = colors.secondaryAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isInhale) {
                                    stringResource(R.string.breathe_inhale)
                                } else {
                                    stringResource(R.string.breathe_exhale)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            val bannerModifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (exercise.switchSidesHalfway) {
                        Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Button) {
                                onUiClick()
                                state.toggleManualSide()
                            }
                    } else {
                        Modifier
                    }
                )
                .testTag("${tagPrefix}_active_limb_banner")

            GlassPill(
                shape = RoundedCornerShape(12.dp),
                containerColor = if (isSwitchHalfway) {
                    colors.secondaryAccent.copy(alpha = if (colors.isDark) 0.22f else 0.18f)
                } else {
                    colors.glassFillSubtle
                },
                borderColor = if (isSwitchHalfway) colors.secondaryAccent else null,
                modifier = bannerModifier
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isSwitchHalfway) colors.secondaryAccent else colors.accent)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = state.activeLimbBannerText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            fontSize = if (isCompactScreen) 10.sp else 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (exercise.switchSidesHalfway) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = stringResource(R.string.warmup_tap_switch_side_hint),
                            tint = colors.secondaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.glassFillSubtle)
                    .border(0.9.dp, stageBorderBrush, RoundedCornerShape(18.dp))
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
                        bodyColor = colors.primaryText,
                        accentColor = colors.accent,
                        secondaryColor = colors.secondaryAccent,
                        guideColor = colors.divider,
                        showCalloutBadges = state.showCalloutBadges,
                        cameraYawDeg = activeCameraYawDeg,
                        lightPreset = state.lightPreset,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }

                GlassPill(
                    shape = RoundedCornerShape(10.dp),
                    containerColor = colors.glassFillElevated,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (!state.isPlaying) colors.secondaryText else ringAccent)
                        )
                        Text(
                            text = stringResource(
                                R.string.warmup_live_form_yaw_format,
                                stringResource(R.string.studio_live_form_label),
                                displayYawDeg
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SoraFontFamily,
                                color = colors.primaryText.copy(alpha = 0.92f),
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                fontSize = 9.sp
                            ),
                            maxLines = 1
                        )
                        if (!isCompactScreen) {
                            Text(
                                text = "· ${stringResource(R.string.warmup_drag_orbit_hint)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontSize = 8.5.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp, start = 6.dp, end = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val lightLabel = when (state.lightPreset) {
                        StudioLightPreset.STUDIO -> stringResource(R.string.studio_light_studio)
                        StudioLightPreset.SUNSET -> stringResource(R.string.studio_light_sunset)
                        StudioLightPreset.ARENA -> stringResource(R.string.studio_light_arena)
                    }
                    val speedLabel = when {
                        state.playbackSpeed < 0.9f -> stringResource(R.string.studio_speed_format, state.playbackSpeed)
                        state.playbackSpeed > 1.25f -> stringResource(R.string.studio_speed_fast)
                        else -> stringResource(R.string.studio_speed_normal)
                    }

                    // Auto 360° toggle
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Button) {
                                onUiClick()
                                state.toggleAutoOrbit()
                            }
                            .testTag("${tagPrefix}_camera_auto_360"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = if (state.autoOrbit360) ringAccent else colors.glassFillElevated,
                            shape = RoundedCornerShape(10.dp),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                            border = BorderStroke(
                                0.8.dp,
                                if (state.autoOrbit360) ringAccent else colors.glassRimBottom
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.camera_orbit_auto),
                                    tint = if (state.autoOrbit360) primaryContentColor else ringAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.camera_orbit_auto),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (state.autoOrbit360) primaryContentColor else colors.primaryText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Camera Angle Presets
                    val cameraPresets = listOf(
                        stringResource(R.string.camera_orbit_front) to 0f,
                        stringResource(R.string.camera_orbit_quarter) to 40f,
                        stringResource(R.string.camera_orbit_side) to 90f,
                        stringResource(R.string.camera_orbit_back) to 180f
                    )
                    cameraPresets.forEach { (presetLabel, yawTarget) ->
                        val isSelected = !state.autoOrbit360 &&
                            abs((((state.manualCameraYawDeg - yawTarget) % 360f) + 540f) % 360f - 180f) < 12f
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(role = Role.Button) {
                                    onUiClick()
                                    state.setManualYaw(yawTarget)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = if (isSelected) ringAccent else colors.glassFillElevated,
                                shape = RoundedCornerShape(10.dp),
                                shadowElevation = 0.dp,
                                tonalElevation = 0.dp,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isSelected) ringAccent else colors.glassRimBottom
                                )
                            ) {
                                Text(
                                    text = presetLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isSelected) primaryContentColor else colors.primaryText,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.5.sp
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Studio Lighting Preset toggle
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Button) {
                                onUiClick()
                                state.cycleLightPreset()
                            }
                            .testTag("${tagPrefix}_light_preset_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = colors.glassFillElevated,
                            shape = RoundedCornerShape(10.dp),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                            border = BorderStroke(0.8.dp, state.lightPreset.rimTint.copy(alpha = 0.72f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WbSunny,
                                    contentDescription = lightLabel,
                                    tint = state.lightPreset.rimTint,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = lightLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.primaryText,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.5.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Playback Speed toggle (0.75x / 1.0x / 1.5x)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Button) {
                                onUiClick()
                                state.cyclePlaybackSpeed()
                            }
                            .testTag("${tagPrefix}_speed_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = if (state.playbackSpeed != 1.0f) ringAccent else colors.glassFillElevated,
                            shape = RoundedCornerShape(10.dp),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                            border = BorderStroke(
                                0.8.dp,
                                if (state.playbackSpeed != 1.0f) ringAccent else colors.glassRimBottom
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Speed,
                                    contentDescription = speedLabel,
                                    tint = if (state.playbackSpeed != 1.0f) primaryContentColor else ringAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = speedLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = SoraFontFamily,
                                        color = if (state.playbackSpeed != 1.0f) primaryContentColor else colors.primaryText,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        fontSize = 9.5.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Zoom Close-Up / Full toggle
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Button) {
                                onUiClick()
                                state.toggleZoom()
                            }
                            .testTag("${tagPrefix}_zoom_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = if (state.isZoomedCloseUp) ringAccent else colors.glassFillElevated,
                            shape = RoundedCornerShape(10.dp),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                            border = BorderStroke(
                                0.8.dp,
                                if (state.isZoomedCloseUp) ringAccent else colors.glassRimBottom
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.isZoomedCloseUp) Icons.Filled.ZoomOut else Icons.Filled.ZoomIn,
                                    contentDescription = stringResource(
                                        if (state.isZoomedCloseUp) R.string.studio_zoom_full else R.string.studio_zoom_closeup
                                    ),
                                    tint = if (state.isZoomedCloseUp) primaryContentColor else ringAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (state.isZoomedCloseUp) R.string.studio_zoom_full else R.string.studio_zoom_closeup
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (state.isZoomedCloseUp) primaryContentColor else colors.primaryText,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.5.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Muscle Callout Badges toggle (L/R)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Button) {
                                onUiClick()
                                state.toggleCalloutBadges()
                            }
                            .testTag("${tagPrefix}_callouts_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = if (state.showCalloutBadges) ringAccent else colors.glassFillElevated,
                            shape = RoundedCornerShape(10.dp),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                            border = BorderStroke(
                                0.8.dp,
                                if (state.showCalloutBadges) ringAccent else colors.glassRimBottom
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = stringResource(R.string.studio_callouts_toggle),
                                    tint = if (state.showCalloutBadges) primaryContentColor else ringAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.studio_callouts_toggle),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (state.showCalloutBadges) primaryContentColor else colors.primaryText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                val targetFraction = state.secondsLeft.toFloat() / exercise.durationSeconds.toFloat()
                val animatedFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = tween(durationMillis = 360),
                    label = "countdown_ring"
                )
                GlassPill(
                    shape = CircleShape,
                    containerColor = colors.glassFillElevated,
                    borderColor = if (isFinalCountdown) countdownRingColor else null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(ringSize)
                        .testTag("${tagPrefix}_countdown_ring")
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                            val strokeW = (if (isCompactScreen) 3.6 else 4.2).dp.toPx()
                            drawCircle(
                                color = colors.hairline.copy(alpha = 0.65f),
                                style = Stroke(width = strokeW)
                            )
                            drawArc(
                                color = countdownRingColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedFraction,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            if (exercise.switchSidesHalfway) {
                                // Subtle halfway mark at bottom (6 o'clock) showing when sides switch
                                val bottomTickY = size.height - strokeW * 0.6f
                                drawLine(
                                    color = colors.secondaryAccent.copy(alpha = 0.85f),
                                    start = Offset(size.width * 0.5f, bottomTickY - 3.dp.toPx()),
                                    end = Offset(size.width * 0.5f, bottomTickY + 1.5.dp.toPx()),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.unit_seconds_format, state.secondsLeft),
                                style = TextStyle(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ringFontSp,
                                    fontFeatureSettings = "tnum",
                                    color = if (isFinalCountdown) countdownRingColor else colors.primaryText
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = exercise,
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically { it / 6 }) togetherWith fadeOut(tween(150))
                },
                label = "stretch_text"
            ) { item ->
                val nextExercise = state.upNextExercise
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactScreen) 2.dp else 3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.warmup_step_title_format, item.number, item.title),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = titleFontSp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.simpleGuide,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.primaryText,
                            fontSize = guideFontSp,
                            lineHeight = (guideFontSp.value + 3.5f).sp
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.warmup_tip_format, item.tip),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.secondaryAccent,
                            fontSize = tipFontSp
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isCompactScreen) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colors.secondaryText,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (nextExercise != null) {
                                    stringResource(R.string.warmup_up_next_format, nextExercise.title)
                                } else if (isCoolDown) {
                                    stringResource(R.string.cooldown_finish_next_ready)
                                } else {
                                    stringResource(R.string.warmup_finish_next_ready)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
