package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.virgees.deltarun.R
import com.virgees.deltarun.data.transfer.DataTransferActionType
import com.virgees.deltarun.data.transfer.DataTransferModalState
import com.virgees.deltarun.data.transfer.DataTransferOutcomeMessage
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun DataTransferDialogs(
    state: DataTransferModalState,
    onCancelTransfer: () -> Unit,
    onChooseMerge: () -> Unit,
    onRequestReplace: () -> Unit,
    onBackToRestoreOptions: () -> Unit,
    onConfirmReplace: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    when (state) {
        DataTransferModalState.Idle -> Unit

        is DataTransferModalState.InProgress -> {
            val title = when (state.action) {
                DataTransferActionType.EXPORT_GPX_ALL,
                DataTransferActionType.EXPORT_GPX_SINGLE -> stringResource(R.string.transfer_progress_gpx_title)
                DataTransferActionType.EXPORT_CSV -> stringResource(R.string.transfer_progress_csv_title)
                DataTransferActionType.BACKUP -> stringResource(R.string.transfer_progress_backup_title)
                DataTransferActionType.VALIDATE_BACKUP -> stringResource(R.string.transfer_progress_validate_title)
                DataTransferActionType.RESTORE_BACKUP -> stringResource(R.string.transfer_progress_restore_title)
            }
            val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
            val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
            val barAccent = if (colors.isDark) ReferenceRoseAccent else colors.accent
            val barTrack = if (colors.isDark) ReferenceInsetFillDark else colors.divider
            androidx.compose.ui.window.Dialog(
                onDismissRequest = {},
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
            ) {
                ReferenceModalCard(
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = title.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        )
                        if (state.totalCount > 0) {
                            val fraction = (state.processedCount.toFloat() / state.totalCount.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = barAccent,
                                trackColor = barTrack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Text(
                                text = stringResource(
                                    R.string.transfer_progress_count_format,
                                    state.processedCount,
                                    state.totalCount
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(color = bodyColor)
                            )
                        } else {
                            LinearProgressIndicator(
                                color = barAccent,
                                trackColor = barTrack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Text(
                                text = if (state.processedCount > 0) {
                                    stringResource(R.string.transfer_progress_scanned_format, state.processedCount)
                                } else {
                                    stringResource(R.string.transfer_progress_working)
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(color = bodyColor)
                            )
                        }
                        if (state.cancellable) {
                            ReferenceSecondaryPillButton(
                                text = stringResource(R.string.action_cancel),
                                onClick = onCancelTransfer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("data_transfer_cancel_button")
                            )
                        }
                    }
                }
            }
        }

        is DataTransferModalState.RestorePreview -> {
            val titleColor = if (colors.isDark) Color.White else colors.primaryText
            androidx.compose.ui.window.Dialog(
                onDismissRequest = onDismiss,
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
            ) {
                ReferenceModalCard(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .testTag("restore_preview_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ReferenceIconBadge(size = 42.dp) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Rounded.History,
                                    contentDescription = stringResource(R.string.restore_dialog_title),
                                    tint = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.restore_dialog_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = titleColor,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            )
                        }

                        Text(
                            text = stringResource(
                                R.string.restore_dialog_body_format,
                                state.preview.sessionCount
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.secondaryText,
                                lineHeight = 21.sp
                            )
                        )

                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ReferenceSecondaryPillButton(
                                text = stringResource(R.string.action_cancel),
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f)
                            )
                            ReferencePrimaryPillButton(
                                text = stringResource(R.string.restore_dialog_data_cta),
                                onClick = onChooseMerge,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("restore_merge_button")
                            )
                        }
                    }
                }
            }
        }

        is DataTransferModalState.ConfirmReplace -> {
            val titleColor = if (colors.isDark) Color.White else colors.primaryText
            androidx.compose.ui.window.Dialog(
                onDismissRequest = onBackToRestoreOptions,
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
            ) {
                ReferenceModalCard(
                    borderColor = colors.danger.copy(alpha = 0.65f),
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.restore_replace_confirm_title).uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Text(
                            text = stringResource(
                                R.string.restore_replace_confirm_message,
                                state.preview.sessionCount
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.secondaryText,
                                lineHeight = 21.sp
                            )
                        )
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ReferenceSecondaryPillButton(
                                text = stringResource(R.string.action_cancel),
                                onClick = onBackToRestoreOptions,
                                modifier = Modifier.weight(1f)
                            )
                            ReferencePrimaryPillButton(
                                text = stringResource(R.string.restore_replace_confirm_cta),
                                onClick = onConfirmReplace,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("restore_confirm_replace_button")
                            )
                        }
                    }
                }
            }
        }

        is DataTransferModalState.Outcome -> {
            val isBackupSuccess = state.message is DataTransferOutcomeMessage.BackupCreated && !state.isError
            val emeraldTint = if (colors.isDark) ReferenceEmeraldBright else colors.success
            val titleColor = if (colors.isDark) Color.White else colors.primaryText
            val title = when {
                state.isError -> stringResource(R.string.transfer_outcome_error_title).uppercase()
                isBackupSuccess -> stringResource(R.string.backup_complete_title)
                else -> stringResource(R.string.transfer_outcome_done_title).uppercase()
            }
            val bodyText = when (val msg = state.message) {
                is DataTransferOutcomeMessage.BackupCreated -> stringResource(
                    R.string.backup_complete_body_format,
                    msg.sessionCount
                )
                else -> resolveOutcomeMessageText(msg)
            }
            val cardBorder = when {
                state.isError -> colors.danger.copy(alpha = 0.65f)
                !state.isError -> emeraldTint.copy(alpha = if (colors.isDark) 0.55f else 0.45f)
                else -> null
            }

            androidx.compose.ui.window.Dialog(
                onDismissRequest = onDismiss,
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
            ) {
                ReferenceModalCard(
                    borderColor = cardBorder,
                    borderWidth = 1.dp,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .testTag("data_transfer_outcome_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ReferenceIconBadge(
                                size = 42.dp,
                                tintBackground = if (state.isError) {
                                    colors.danger.copy(alpha = 0.16f)
                                } else {
                                    if (colors.isDark) ReferenceEmeraldBgDark else colors.success.copy(alpha = 0.14f)
                                },
                                tintBorder = if (state.isError) {
                                    colors.danger.copy(alpha = 0.55f)
                                } else {
                                    emeraldTint.copy(alpha = 0.72f)
                                }
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = if (state.isError) {
                                        androidx.compose.material.icons.Icons.Rounded.ErrorOutline
                                    } else {
                                        androidx.compose.material.icons.Icons.Outlined.CloudDone
                                    },
                                    contentDescription = title,
                                    tint = if (state.isError) colors.danger else emeraldTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = titleColor,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            )
                        }

                        Text(
                            text = bodyText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.secondaryText,
                                lineHeight = 21.sp
                            )
                        )

                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.backup_complete_done_cta),
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("data_transfer_outcome_ok_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun resolveOutcomeMessageText(message: DataTransferOutcomeMessage): String {
    return when (message) {
        is DataTransferOutcomeMessage.GpxAllExported -> {
            if (message.skippedCount > 0) {
                stringResource(
                    R.string.transfer_gpx_all_exported_with_skipped,
                    message.exportedCount,
                    message.skippedCount
                )
            } else {
                stringResource(R.string.transfer_gpx_all_exported, message.exportedCount)
            }
        }
        DataTransferOutcomeMessage.GpxSingleExported ->
            stringResource(R.string.transfer_gpx_single_exported)
        is DataTransferOutcomeMessage.GpxNoneWithRoutes -> {
            if (message.skippedCount > 0) {
                stringResource(R.string.transfer_gpx_none_with_routes_skipped, message.skippedCount)
            } else {
                stringResource(R.string.transfer_gpx_empty_db)
            }
        }
        DataTransferOutcomeMessage.GpxSingleNoRoute ->
            stringResource(R.string.transfer_gpx_single_no_route)
        is DataTransferOutcomeMessage.CsvExported ->
            stringResource(R.string.transfer_csv_exported, message.count)
        DataTransferOutcomeMessage.CsvEmpty ->
            stringResource(R.string.transfer_csv_empty)
        is DataTransferOutcomeMessage.BackupCreated ->
            stringResource(R.string.transfer_backup_created, message.sessionCount)
        is DataTransferOutcomeMessage.RestoreSuccess -> {
            if (message.replacedPrevious) {
                stringResource(R.string.transfer_restore_replaced, message.importedCount)
            } else {
                stringResource(
                    R.string.transfer_restore_merged,
                    message.importedCount,
                    message.skippedCount
                )
            }
        }
        DataTransferOutcomeMessage.Cancelled ->
            stringResource(R.string.transfer_cancelled)
        is DataTransferOutcomeMessage.BackupTooLarge ->
            stringResource(R.string.transfer_error_file_too_large, message.maxMb)
        is DataTransferOutcomeMessage.BackupNewerVersion ->
            stringResource(
                R.string.transfer_error_newer_version,
                message.foundVersion,
                message.supportedVersion
            )
        DataTransferOutcomeMessage.BackupCorrupted ->
            stringResource(R.string.transfer_error_corrupted)
        DataTransferOutcomeMessage.FileOpenError ->
            stringResource(R.string.transfer_error_open_file)
        DataTransferOutcomeMessage.OperationFailed ->
            stringResource(R.string.transfer_error_failed)
    }
}
