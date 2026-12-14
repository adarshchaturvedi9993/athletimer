package com.luckydev.stopwatch.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.data.transfer.DataTransferActionType
import com.luckydev.stopwatch.data.transfer.DataTransferModalState
import com.luckydev.stopwatch.data.transfer.DataTransferOutcomeMessage
import com.luckydev.stopwatch.ui.theme.LocalAthletimerColors
import com.luckydev.stopwatch.util.TimeFormatter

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
    val colors = LocalAthletimerColors.current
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
            AlertDialog(
                onDismissRequest = {},
                containerColor = colors.cardBackground,
                titleContentColor = colors.primaryText,
                textContentColor = colors.secondaryText,
                title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.totalCount > 0) {
                            val fraction = (state.processedCount.toFloat() / state.totalCount.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = colors.accent,
                                trackColor = colors.divider,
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
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            LinearProgressIndicator(
                                color = colors.accent,
                                trackColor = colors.divider,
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
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = if (state.cancellable) {
                    {
                        TextButton(
                            onClick = onCancelTransfer,
                            modifier = Modifier.testTag("data_transfer_cancel_button")
                        ) {
                            Text(stringResource(R.string.action_cancel), color = colors.danger)
                        }
                    }
                } else {
                    null
                }
            )
        }

        is DataTransferModalState.RestorePreview -> {
            val exportedDate = if (state.preview.exportedAtMs > 0L) {
                TimeFormatter.formatDateUpper(state.preview.exportedAtMs)
            } else {
                "--"
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = colors.cardBackground,
                titleContentColor = colors.primaryText,
                textContentColor = colors.secondaryText,
                title = {
                    Text(
                        text = stringResource(R.string.restore_preview_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = colors.surfaceSubtle,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.restore_preview_session_count_format,
                                        state.preview.sessionCount
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = colors.primaryText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = stringResource(
                                        R.string.restore_preview_meta_format,
                                        state.preview.appVersion,
                                        exportedDate
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.restore_preview_merge_desc),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = stringResource(R.string.restore_preview_replace_desc),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onChooseMerge,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_merge_button")
                        ) {
                            Text(stringResource(R.string.restore_action_merge), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onRequestReplace,
                            border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_replace_button")
                        ) {
                            Text(
                                text = stringResource(R.string.restore_action_replace),
                                color = colors.danger,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                        }
                    }
                },
                dismissButton = null
            )
        }

        is DataTransferModalState.ConfirmReplace -> {
            AlertDialog(
                onDismissRequest = onBackToRestoreOptions,
                containerColor = colors.cardBackground,
                titleContentColor = colors.primaryText,
                textContentColor = colors.secondaryText,
                title = {
                    Text(
                        text = stringResource(R.string.restore_replace_confirm_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Text(
                        text = stringResource(
                            R.string.restore_replace_confirm_message,
                            state.preview.sessionCount
                        ),
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmReplace,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.danger,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("restore_confirm_replace_button")
                    ) {
                        Text(stringResource(R.string.restore_replace_confirm_cta), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onBackToRestoreOptions) {
                        Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                    }
                }
            )
        }

        is DataTransferModalState.Outcome -> {
            val title = if (state.isError) {
                stringResource(R.string.transfer_outcome_error_title)
            } else {
                stringResource(R.string.transfer_outcome_done_title)
            }
            val bodyText = resolveOutcomeMessageText(state.message)
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = colors.cardBackground,
                titleContentColor = if (state.isError) colors.danger else colors.primaryText,
                textContentColor = colors.secondaryText,
                title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                text = {
                    Column {
                        Text(bodyText, style = MaterialTheme.typography.bodyLarge)
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        modifier = Modifier.testTag("data_transfer_outcome_ok_button")
                    ) {
                        Text(stringResource(R.string.action_ok), fontWeight = FontWeight.Bold)
                    }
                }
            )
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
