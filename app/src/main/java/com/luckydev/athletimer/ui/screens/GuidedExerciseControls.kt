package com.luckydev.athletimer.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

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
    val colors = LocalAthletimerColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            border = BorderStroke(1.dp, colors.divider),
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier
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
                onUiClick()
                val nextPlaying = state.togglePlayPause()
                if (!nextPlaying) {
                    onStopVoiceCoach()
                }
            },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, ringAccent.copy(alpha = 0.7f)),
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
                fontSize = if (isCompactScreen) 12.sp else 14.sp,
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
                .weight(1.28f)
                .height(controlHeight)
                .testTag("${tagPrefix}_next_button")
        ) {
            Text(
                text = if (isLast) finishLabel else stringResource(R.string.warmup_next_action),
                fontWeight = FontWeight.Bold,
                fontSize = if (isCompactScreen) 12.sp else 14.sp,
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
