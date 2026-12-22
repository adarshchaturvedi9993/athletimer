package com.virgees.deltarun.ui.screens.runtracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceModalFillDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnTopDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnDark
import com.virgees.deltarun.ui.theme.DeltaRunAmberGold
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RunHudGpsOffBg
import com.virgees.deltarun.ui.theme.RunHudGpsOffText
import com.virgees.deltarun.ui.theme.RunHudWarmTintBg

@Composable
internal fun RunTrackingSheetControls(
    tagPrefix: String,
    status: StopwatchStatus,
    metricsExpanded: Boolean,
    onToggleMetrics: () -> Unit,
    onOpenWarmUp: () -> Unit,
    onEditTargetClick: (() -> Unit)?,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onNewRun: () -> Unit,
    onShareClick: () -> Unit,
    onOpenCoolDown: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val sheetBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val sheetBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val btnBg = if (colors.isDark) ReferenceSecondaryBtnDark else colors.surfaceSubtle
    val btnBorder = if (colors.isDark) ReferenceSecondaryBtnBorderDark else colors.hairline
    val btnInk = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val primaryBg = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = sheetBg,
        border = BorderStroke(1.dp, sheetBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(btnBorder)
                    .clickable(onClick = onToggleMetrics)
            )

            when (status) {
                StopwatchStatus.READY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SheetActionCircle(
                            icon = Icons.Filled.SelfImprovement,
                            label = stringResource(R.string.run_hud_warmup_label),
                            containerColor = RunHudWarmTintBg,
                            iconTint = DeltaRunAmberGold,
                            size = 54.dp,
                            testTag = "${tagPrefix}_warmup_button",
                            onClick = onOpenWarmUp
                        )
                        SheetPrimaryActionCircle(
                            icon = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.action_start),
                            containerColor = primaryBg,
                            testTag = "${tagPrefix}_start_button",
                            onClick = onStartOrResume
                        )
                        if (onEditTargetClick != null) {
                            SheetActionCircle(
                                icon = Icons.Filled.Tune,
                                label = stringResource(R.string.run_hud_target_label),
                                containerColor = btnBg,
                                iconTint = btnInk,
                                borderColor = btnBorder,
                                labelColor = btnInk,
                                size = 54.dp,
                                testTag = "${tagPrefix}_edit_button",
                                onClick = onEditTargetClick
                            )
                        } else {
                            SheetActionCircle(
                                icon = Icons.Filled.History,
                                label = stringResource(R.string.run_hud_history_label),
                                containerColor = btnBg,
                                iconTint = btnInk,
                                borderColor = btnBorder,
                                labelColor = btnInk,
                                size = 54.dp,
                                testTag = "${tagPrefix}_history_button",
                                onClick = onOpenHistory
                            )
                        }
                    }
                }

                StopwatchStatus.RUNNING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SheetActionCircle(
                            icon = Icons.Filled.Pause,
                            label = stringResource(R.string.action_pause),
                            containerColor = btnBg,
                            iconTint = btnInk,
                            borderColor = btnBorder,
                            labelColor = btnInk,
                            size = 56.dp,
                            testTag = "${tagPrefix}_pause_button",
                            onClick = onPause
                        )
                        SheetPrimaryActionCircle(
                            icon = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.action_stop),
                            containerColor = primaryBg,
                            testTag = "${tagPrefix}_stop_button",
                            onClick = onStop
                        )
                        SheetActionCircle(
                            icon = if (metricsExpanded) Icons.Filled.UnfoldLess else Icons.Filled.UnfoldMore,
                            label = stringResource(R.string.pro_tab_splits),
                            containerColor = btnBg,
                            iconTint = btnInk,
                            borderColor = btnBorder,
                            labelColor = btnInk,
                            size = 56.dp,
                            testTag = "${tagPrefix}_metrics_toggle_button",
                            onClick = onToggleMetrics
                        )
                    }
                }

                StopwatchStatus.PAUSED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SheetActionCircle(
                            icon = Icons.Filled.Refresh,
                            label = stringResource(R.string.action_new_run),
                            containerColor = btnBg,
                            iconTint = btnInk,
                            borderColor = btnBorder,
                            labelColor = btnInk,
                            size = 54.dp,
                            testTag = "${tagPrefix}_reset_button",
                            onClick = onNewRun
                        )
                        SheetPrimaryActionCircle(
                            icon = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.action_resume),
                            containerColor = primaryBg,
                            testTag = "${tagPrefix}_resume_button",
                            onClick = onStartOrResume
                        )
                        SheetActionCircle(
                            icon = Icons.Filled.Stop,
                            label = stringResource(R.string.action_stop),
                            containerColor = RunHudGpsOffBg,
                            iconTint = RunHudGpsOffText,
                            borderColor = RunHudGpsOffText.copy(alpha = 0.4f),
                            labelColor = btnInk,
                            size = 54.dp,
                            testTag = "${tagPrefix}_stop_button",
                            onClick = onStop
                        )
                    }
                }

                StopwatchStatus.COMPLETED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SheetActionCircle(
                            icon = Icons.Filled.Spa,
                            label = stringResource(R.string.run_hud_cooldown_label),
                            containerColor = btnBg,
                            iconTint = DeltaRunAmberGold,
                            borderColor = btnBorder,
                            labelColor = btnInk,
                            size = 50.dp,
                            testTag = "${tagPrefix}_cooldown_button",
                            onClick = onOpenCoolDown
                        )
                        SheetActionCircle(
                            icon = Icons.Filled.Share,
                            label = stringResource(R.string.action_share_card),
                            containerColor = primaryBg,
                            iconTint = Color.White,
                            borderColor = primaryBg,
                            labelColor = btnInk,
                            size = 58.dp,
                            testTag = "${tagPrefix}_share_button",
                            onClick = onShareClick
                        )
                        SheetActionCircle(
                            icon = Icons.Filled.Refresh,
                            label = stringResource(R.string.action_new_run),
                            containerColor = btnBg,
                            iconTint = btnInk,
                            borderColor = btnBorder,
                            labelColor = btnInk,
                            size = 50.dp,
                            testTag = "${tagPrefix}_new_run_button",
                            onClick = onNewRun
                        )
                        SheetActionCircle(
                            icon = Icons.Filled.History,
                            label = stringResource(R.string.run_hud_history_label),
                            containerColor = btnBg,
                            iconTint = btnInk,
                            borderColor = btnBorder,
                            labelColor = btnInk,
                            size = 50.dp,
                            testTag = "${tagPrefix}_history_button",
                            onClick = onOpenHistory
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetPrimaryActionCircle(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        shadowElevation = 8.dp,
        modifier = Modifier
            .size(68.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun SheetActionCircle(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    iconTint: Color,
    size: Dp,
    testTag: String,
    borderColor: Color = ReferenceSecondaryBtnBorderDark,
    labelColor: Color = Color.White,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(0.75.dp, borderColor),
            modifier = Modifier
                .size(size)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(
                color = labelColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            )
        )
    }
}
