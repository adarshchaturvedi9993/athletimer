package com.virgees.deltarun.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceCreamPillButton
import com.virgees.deltarun.ui.components.ReferenceDangerPillButton
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun StopwatchControls(
    status: StopwatchStatus,
    animationsEnabled: Boolean,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onNewRun: () -> Unit,
    onShareHighlight: () -> Unit
) {
    val colors = LocalDeltaRunColors.current

    AnimatedContent(
        targetState = status,
        transitionSpec = {
            if (animationsEnabled) {
                (fadeIn(tween(200)) + scaleIn(initialScale = 0.97f)) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.98f))
            } else {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            }
        },
        label = "controls_transition"
    ) { currentStatus ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (currentStatus) {
                StopwatchStatus.READY -> {
                    ReferencePrimaryPillButton(
                        text = stringResource(R.string.action_start),
                        onClick = onStartOrResume,
                        leadingIcon = Icons.Filled.PlayArrow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_button")
                    )
                }

                StopwatchStatus.RUNNING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onPause,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (colors.isDark) ReferenceSecondaryBtnDark else colors.surfaceSubtle,
                                contentColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (colors.isDark) ReferenceSecondaryBtnBorderDark else colors.hairline
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = null,
                                tint = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_pause).uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            )
                        }

                        ReferenceDangerPillButton(
                            text = stringResource(R.string.hud_finish_run_cta),
                            onClick = onStop,
                            leadingIcon = Icons.Filled.Stop,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("stop_button")
                        )
                    }
                }

                StopwatchStatus.PAUSED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.action_resume),
                            onClick = onStartOrResume,
                            leadingIcon = Icons.Filled.PlayArrow,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("resume_button")
                        )

                        ReferenceDangerPillButton(
                            text = stringResource(R.string.hud_finish_run_cta),
                            onClick = onStop,
                            leadingIcon = Icons.Filled.Stop,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("stop_button")
                        )
                    }
                }

                StopwatchStatus.COMPLETED -> {
                    ReferenceCreamPillButton(
                        text = stringResource(R.string.home_share_highlight_card_cta),
                        onClick = onShareHighlight,
                        leadingIcon = Icons.Filled.FileUpload,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("share_highlight_button")
                    )

                    ReferencePrimaryPillButton(
                        text = stringResource(R.string.action_new_run),
                        onClick = onNewRun,
                        leadingIcon = Icons.Filled.Refresh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("new_run_button")
                    )
                }
            }
        }
    }
}
