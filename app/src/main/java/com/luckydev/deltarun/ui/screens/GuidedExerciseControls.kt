package com.luckydev.deltarun.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.components.rememberGlassBorderBrush
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun GuidedExercisePlayerControls(
    state: GuidedExerciseCoachState,
    finishLabel: String,
    completionVoiceCue: String,
    ringAccent: Color,
    primaryContentColor: Color,
    isCompactScreen: Boolean,
    controlHeight: Dp,
    tagPrefix: String,
    onStopVoiceCoach: () -> Unit,
    onUiClick: () -> Unit,
    onCoachCompleteFanfare: (String) -> Unit,
    onFinish: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val glassBorder = rememberGlassBorderBrush()
    val highlightBorder = rememberGlassBorderBrush(highlighted = true, accentColor = ringAccent)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = {
                if (state.currentIndex > 0) {
                    onStopVoiceCoach()
                    onUiClick()
                    state.movePrevious()
                }
            },
            enabled = state.currentIndex > 0,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colors.glassFillElevated
            ),
            border = BorderStroke(0.9.dp, glassBorder),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(controlHeight)
                .testTag("${tagPrefix}_prev_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.warmup_prev_action),
                tint = if (state.currentIndex > 0) colors.primaryText else colors.secondaryText.copy(alpha = 0.4f)
            )
        }

        OutlinedButton(
            onClick = {
                onStopVoiceCoach()
                onUiClick()
                state.resetCurrentExercise()
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colors.glassFillElevated
            ),
            border = BorderStroke(0.9.dp, glassBorder),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(controlHeight)
                .testTag("${tagPrefix}_reset_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Replay,
                contentDescription = stringResource(R.string.warmup_reset_action),
                tint = colors.secondaryText,
                modifier = Modifier.size(19.dp)
            )
        }

        OutlinedButton(
            onClick = {
                onUiClick()
                val nextPlaying = state.togglePlayPause()
                if (!nextPlaying) {
                    onStopVoiceCoach()
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colors.glassFillElevated
            ),
            border = BorderStroke(1.dp, highlightBorder),
            contentPadding = PaddingValues(horizontal = 10.dp),
            modifier = Modifier
                .weight(1f)
                .height(controlHeight)
                .testTag("${tagPrefix}_play_pause_button")
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = ringAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (state.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_resume),
                color = colors.primaryText,
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompactScreen) 12.sp else 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val isLast = state.isLast
        Button(
            onClick = {
                onStopVoiceCoach()
                if (!state.moveNextOrComplete()) {
                    onCoachCompleteFanfare(completionVoiceCue)
                    onFinish()
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = primaryContentColor
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
                .weight(1.26f)
                .height(controlHeight)
                .testTag("${tagPrefix}_next_button")
        ) {
            Text(
                text = if (isLast) finishLabel else stringResource(R.string.warmup_next_action),
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompactScreen) 12.sp else 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(5.dp))
            Icon(
                imageVector = if (isLast) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
