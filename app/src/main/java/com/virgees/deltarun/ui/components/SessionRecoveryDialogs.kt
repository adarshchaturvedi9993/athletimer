package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.SoraFontFamily

@Composable
internal fun SessionInterruptedDialog(
    modeLabel: String,
    formattedTime: String,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    onSaveRecord: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val badgeBg = if (colors.isDark) ReferenceDangerBgDark else colors.accent.copy(alpha = 0.12f)
    val badgeBorder = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
    val borderColor = if (colors.isDark) ReferencePrimaryBtnBorderDark.copy(alpha = 0.85f) else colors.accent.copy(alpha = 0.7f)
    val iconTint = if (colors.isDark) Color(0xFFF6ECE8) else colors.accent

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            ReferenceModalCard(
                borderColor = borderColor,
                borderWidth = 1.dp,
                modifier = Modifier.testTag("session_interrupted_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ReferenceIconBadge(
                            size = 42.dp,
                            tintBackground = badgeBg,
                            tintBorder = badgeBorder
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = stringResource(R.string.dialog_recovered_title),
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.dialog_recovered_title).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 0.6.sp
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = insetBg,
                        border = BorderStroke(1.dp, insetBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.dialog_recovered_elapsed_label).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = bodyColor,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 11.sp
                                )
                            )
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = titleColor,
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    letterSpacing = 0.4.sp
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.dialog_recovered_message_ref, modeLabel),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = bodyColor,
                            lineHeight = 21.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReferenceSecondaryPillButton(
                            text = stringResource(R.string.action_discard),
                            onClick = onDiscard,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("session_interrupted_discard_button")
                        )
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.action_resume),
                            onClick = onResume,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("session_interrupted_resume_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = onSaveRecord,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("session_interrupted_save_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_save_record),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = bodyColor,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.4.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun UnfinishedSessionActiveDialog(
    onConfirmDiscard: () -> Unit,
    onDismissKeep: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val badgeBg = if (colors.isDark) ReferenceAmberBgDark else ReferenceAmber.copy(alpha = 0.14f)

    Dialog(
        onDismissRequest = onDismissKeep,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val amberAccent = if (colors.isDark) ReferenceAmber else colors.warning
            ReferenceModalCard(
                borderColor = amberAccent.copy(alpha = 0.85f),
                borderWidth = 1.dp,
                modifier = Modifier.testTag("unfinished_session_active_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ReferenceIconBadge(
                            size = 42.dp,
                            tintBackground = badgeBg,
                            tintBorder = amberAccent
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = stringResource(R.string.dialog_discard_title),
                                tint = amberAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.dialog_discard_title).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 0.6.sp
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.dialog_discard_message_ref),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = bodyColor,
                            lineHeight = 21.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReferenceDangerPillButton(
                            text = stringResource(R.string.action_discard),
                            onClick = onConfirmDiscard,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("unfinished_session_discard_button")
                        )
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.action_keep_short),
                            onClick = onDismissKeep,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("unfinished_session_keep_button")
                        )
                    }
                }
            }
        }
    }
}
