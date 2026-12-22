package com.virgees.deltarun.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.components.ReferenceBadgeBgDark
import com.virgees.deltarun.ui.components.ReferenceBadgeBorderDark
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import java.util.Locale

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
    val secBg = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
    val secBorder = if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (state.currentIndex > 0) {
                        onStopVoiceCoach()
                        onUiClick()
                        state.movePrevious()
                    }
                },
                enabled = state.currentIndex > 0,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = secBg,
                    contentColor = titleColor,
                    disabledContainerColor = secBg.copy(alpha = 0.45f),
                    disabledContentColor = mutedColor.copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.dp, secBorder),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(controlHeight)
                    .testTag("${tagPrefix}_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.warmup_prev_action),
                    modifier = Modifier.size(16.dp)
                )
            }

            Surface(
                onClick = {
                    onStopVoiceCoach()
                    onUiClick()
                    state.resetCurrentExercise()
                },
                shape = CircleShape,
                color = secBg,
                border = BorderStroke(1.dp, secBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(controlHeight)
                    .testTag("${tagPrefix}_reset_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = stringResource(R.string.warmup_reset_action),
                        tint = mutedColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Button(
                onClick = {
                    onUiClick()
                    val nextPlaying = state.togglePlayPause()
                    if (!nextPlaying) {
                        onStopVoiceCoach()
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = secBg,
                    contentColor = titleColor
                ),
                border = BorderStroke(1.dp, ringAccent.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 12.dp),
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
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (state.isPlaying) {
                        stringResource(R.string.action_pause).uppercase(Locale.US)
                    } else {
                        stringResource(R.string.action_resume).uppercase(Locale.US)
                    },
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactScreen) 12.sp else 13.sp,
                        letterSpacing = 0.7.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!state.isLast) {
                Button(
                    onClick = {
                        onStopVoiceCoach()
                        if (!state.moveNextOrComplete()) {
                            onCoachCompleteFanfare(completionVoiceCue)
                            onFinish()
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = secBg,
                        contentColor = titleColor
                    ),
                    border = BorderStroke(1.dp, secBorder),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(controlHeight)
                        .testTag("${tagPrefix}_next_button")
                ) {
                    Text(
                        text = stringResource(R.string.warmup_next_action).uppercase(Locale.US),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompactScreen) 12.sp else 13.sp,
                            letterSpacing = 0.6.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Full-width Crimson Primary CTA matching 28_warmup_coach.png
        ReferencePrimaryPillButton(
            text = finishLabel,
            leadingIcon = Icons.Filled.CheckCircle,
            onClick = {
                onStopVoiceCoach()
                onCoachCompleteFanfare(completionVoiceCue)
                onFinish()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(controlHeight)
                .testTag(if (state.isLast) "${tagPrefix}_next_button" else "${tagPrefix}_start_run_cta")
        )
    }
}
