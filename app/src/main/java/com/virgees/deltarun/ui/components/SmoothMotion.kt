package com.virgees.deltarun.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import kotlinx.coroutines.delay

object DeltaRunMotion {
    val SmoothEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val SnappySpring = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMedium
    )
    val GentleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Applies GPU-only parallax translation, micro-scale, and subtle fade to a screen header
 * based on the current vertical scroll offset. Zero layout recomposition overhead.
 */
fun Modifier.scrollParallaxHeader(
    scrollState: ScrollState,
    enabled: Boolean = true,
    maxOffsetPx: Float = 260f
): Modifier {
    if (!enabled) return this
    return this.graphicsLayer {
        val raw = scrollState.value.toFloat().coerceIn(0f, maxOffsetPx)
        val fraction = raw / maxOffsetPx
        translationY = raw * 0.28f
        val scale = 1f - (fraction * 0.045f)
        scaleX = scale
        scaleY = scale
        alpha = 1f - (fraction * 0.28f)
    }
}

/**
 * Staggered entrance animation for cards and sections using GPU-only alpha & translation.
 */
@Composable
fun SmoothScrollRevealCard(
    index: Int,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var revealed by remember { mutableStateOf(!animationsEnabled) }
    LaunchedEffect(animationsEnabled) {
        if (!animationsEnabled) {
            revealed = true
        } else if (!revealed) {
            delay((index.coerceIn(0, 6) * 32L))
            revealed = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = if (animationsEnabled) tween(260, easing = DeltaRunMotion.SmoothEasing) else snap(),
        label = "reveal_alpha_$index"
    )
    val translateY by animateFloatAsState(
        targetValue = if (revealed) 0f else 22f,
        animationSpec = if (animationsEnabled) DeltaRunMotion.GentleSpring else snap(),
        label = "reveal_ty_$index"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.translationY = translateY
        }
    ) {
        content()
    }
}

/**
 * Frosted glass floating Scroll-to-Top button that springs in when the user scrolls down.
 */
@Composable
fun ScrollToTopFab(
    visible: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "scroll_to_top_button"
) {
    val colors = LocalDeltaRunColors.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (animationsEnabled) {
            fadeIn(tween(200, easing = DeltaRunMotion.SmoothEasing)) +
                scaleIn(initialScale = 0.78f, animationSpec = DeltaRunMotion.SnappySpring) +
                slideInVertically(initialOffsetY = { it / 2 })
        } else {
            fadeIn(snap())
        },
        exit = if (animationsEnabled) {
            fadeOut(tween(150)) +
                scaleOut(targetScale = 0.8f) +
                slideOutVertically(targetOffsetY = { it / 2 })
        } else {
            fadeOut(snap())
        }
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (colors.isDark) ReferenceBadgeBgDark else colors.glassFillElevated,
            border = BorderStroke(
                1.dp,
                if (colors.isDark) ReferenceBadgeBorderDark else colors.glassRimTop
            ),
            shadowElevation = 6.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (colors.isDark) {
                            Brush.verticalGradient(
                                colors = listOf(Color(0x22FFFFFF), Color.Transparent)
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(colors.glassSheen, Color.Transparent)
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.scroll_to_top_desc),
                    tint = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * Compact athletic workflow step strip for HomeScreen showing Mode -> Run -> Review
 * progression with optional post-run jump pills to Stats and History.
 */
@Composable
fun HomeWorkflowStrip(
    activeStep: Int,
    showReviewActions: Boolean,
    animationsEnabled: Boolean,
    onOpenStats: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val labels = listOf(
        stringResource(R.string.workflow_step_mode),
        stringResource(R.string.workflow_step_timer),
        stringResource(R.string.workflow_step_review)
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_workflow_strip"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground,
            border = BorderStroke(
                1.dp,
                if (colors.isDark) ReferenceModalBorderDark else colors.hairline
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labels.forEachIndexed { index, label ->
                    val isCompleted = index < activeStep
                    val isCurrent = index == activeStep
                    val dotColor by animateColorAsState(
                        targetValue = when {
                            isCurrent -> if (colors.isDark) ReferencePrimaryBtnBottomDark else colors.accent
                            isCompleted -> if (colors.isDark) ReferenceEmeraldBright else colors.success
                            else -> if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
                        },
                        animationSpec = if (animationsEnabled) tween(220) else snap(),
                        label = "wf_dot_$index"
                    )
                    val textColor by animateColorAsState(
                        targetValue = when {
                            isCurrent -> if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                            isCompleted -> if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                            else -> (if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText).copy(alpha = 0.65f)
                        },
                        animationSpec = if (animationsEnabled) tween(220) else snap(),
                        label = "wf_text_$index"
                    )
                    val dotWidth by animateDpAsState(
                        targetValue = if (isCurrent) 22.dp else 16.dp,
                        animationSpec = if (animationsEnabled) {
                            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                        } else {
                            snap()
                        },
                        label = "wf_width_$index"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(16.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCompleted) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = if (colors.isDark) ReferenceEmeraldInk else Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            } else if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (colors.isDark) Color.White else colors.onAccent)
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = textColor,
                                letterSpacing = 0.35.sp
                            )
                        )
                    }

                    if (index < labels.lastIndex) {
                        val lineColor by animateColorAsState(
                            targetValue = if (index < activeStep) {
                                (if (colors.isDark) ReferenceEmeraldBright else colors.success).copy(alpha = 0.65f)
                            } else {
                                if (colors.isDark) ReferenceModalBorderDark else colors.hairline
                            },
                            animationSpec = if (animationsEnabled) tween(220) else snap(),
                            label = "wf_line_$index"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .height(1.5.dp)
                                .clip(CircleShape)
                                .background(lineColor)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showReviewActions,
            enter = if (animationsEnabled) {
                fadeIn(tween(220)) + slideInVertically(initialOffsetY = { -it / 3 })
            } else {
                fadeIn(snap())
            },
            exit = if (animationsEnabled) fadeOut(tween(150)) else fadeOut(snap())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkflowJumpPill(
                    icon = Icons.Rounded.BarChart,
                    label = stringResource(R.string.workflow_jump_stats),
                    onClick = onOpenStats,
                    testTag = "workflow_jump_stats_chip"
                )
                WorkflowJumpPill(
                    icon = Icons.Rounded.EmojiEvents,
                    label = stringResource(R.string.workflow_jump_history),
                    onClick = onOpenHistory,
                    testTag = "workflow_jump_history_chip"
                )
            }
        }
    }
}

@Composable
private fun WorkflowJumpPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalDeltaRunColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (colors.isDark) ReferenceBadgeBgDark else colors.accent.copy(alpha = 0.10f),
        border = BorderStroke(
            1.dp,
            if (colors.isDark) ReferenceBadgeBorderDark else colors.accent.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                )
            )
        }
    }
}

/**
 * Horizontal quick-jump section strip for SettingsScreen so users can jump smoothly
 * between major sections with animated pill feedback.
 */
@Composable
fun SettingsQuickJumpRow(
    items: List<Pair<String, () -> Unit>>,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEachIndexed { idx, (label, onClick) ->
            Surface(
                shape = CircleShape,
                color = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground,
                border = BorderStroke(
                    1.dp,
                    if (colors.isDark) ReferenceModalBorderDark else colors.hairline
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onClick)
                    .testTag("settings_jump_chip_$idx")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
    }
}
