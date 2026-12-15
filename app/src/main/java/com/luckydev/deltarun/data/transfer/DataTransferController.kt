package com.luckydev.deltarun.data.transfer

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.data.local.UserPreferencesRepository
import com.luckydev.deltarun.data.repository.RestoreMode
import com.luckydev.deltarun.data.repository.SessionHistoryRepository
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.util.DeltaRunLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

enum class DataTransferActionType {
    EXPORT_GPX_ALL,
    EXPORT_GPX_SINGLE,
    EXPORT_CSV,
    BACKUP,
    VALIDATE_BACKUP,
    RESTORE_BACKUP
}

sealed class DataTransferOutcomeMessage {
    data class GpxAllExported(val exportedCount: Int, val skippedCount: Int) : DataTransferOutcomeMessage()
    data object GpxSingleExported : DataTransferOutcomeMessage()
    data class GpxNoneWithRoutes(val skippedCount: Int) : DataTransferOutcomeMessage()
    data object GpxSingleNoRoute : DataTransferOutcomeMessage()
    data class CsvExported(val count: Int) : DataTransferOutcomeMessage()
    data object CsvEmpty : DataTransferOutcomeMessage()
    data class BackupCreated(val sessionCount: Int) : DataTransferOutcomeMessage()
    data class RestoreSuccess(
        val importedCount: Int,
        val skippedCount: Int,
        val replacedPrevious: Boolean,
        val settingsRestored: Boolean
    ) : DataTransferOutcomeMessage()
    data object Cancelled : DataTransferOutcomeMessage()
    data class BackupTooLarge(val maxMb: Int) : DataTransferOutcomeMessage()
    data class BackupNewerVersion(val foundVersion: Int, val supportedVersion: Int) : DataTransferOutcomeMessage()
    data object BackupCorrupted : DataTransferOutcomeMessage()
    data object FileOpenError : DataTransferOutcomeMessage()
    data object OperationFailed : DataTransferOutcomeMessage()
}

sealed interface DataTransferModalState {
    data object Idle : DataTransferModalState

    data class InProgress(
        val action: DataTransferActionType,
        val processedCount: Int = 0,
        val totalCount: Int = 0,
        val cancellable: Boolean = true
    ) : DataTransferModalState

    data class RestorePreview(
        val uri: Uri,
        val preview: BackupPreview
    ) : DataTransferModalState

    data class ConfirmReplace(
        val uri: Uri,
        val preview: BackupPreview
    ) : DataTransferModalState

    data class Outcome(
        val isError: Boolean,
        val message: DataTransferOutcomeMessage
    ) : DataTransferModalState
}

class DataTransferController(
    private val scope: CoroutineScope,
    private val historyRepository: SessionHistoryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onSettingsRestored: (AppSettings) -> Unit = {},
    private val onRefreshAfterRestore: (Context) -> Unit = {}
) {
    private val _state = MutableStateFlow<DataTransferModalState>(DataTransferModalState.Idle)
    val state: StateFlow<DataTransferModalState> = _state.asStateFlow()

    private var activeJob: Job? = null

    fun prepareAllGpxExport(onReadyToPickFile: () -> Unit) {
        if (activeJob?.isActive == true) return
        scope.launch {
            val (total, withRoutes) = withContext(ioDispatcher) {
                historyRepository.getSessionCountOnce() to historyRepository.getRouteSessionCountOnce()
            }
            if (withRoutes <= 0) {
                _state.value = DataTransferModalState.Outcome(
                    isError = false,
                    message = DataTransferOutcomeMessage.GpxNoneWithRoutes(skippedCount = total)
                )
            } else {
                onReadyToPickFile()
            }
        }
    }

    fun prepareSingleGpxExport(session: StopwatchSession, onReadyToPickFile: () -> Unit) {
        if (activeJob?.isActive == true) return
        if (GpxExporter.filterValidRoutePoints(session.routePoints).isEmpty()) {
            _state.value = DataTransferModalState.Outcome(
                isError = false,
                message = DataTransferOutcomeMessage.GpxSingleNoRoute
            )
        } else {
            onReadyToPickFile()
        }
    }

    fun prepareCsvExport(onReadyToPickFile: () -> Unit) {
        if (activeJob?.isActive == true) return
        scope.launch {
            val total = withContext(ioDispatcher) { historyRepository.getSessionCountOnce() }
            if (total <= 0) {
                _state.value = DataTransferModalState.Outcome(
                    isError = false,
                    message = DataTransferOutcomeMessage.CsvEmpty
                )
            } else {
                onReadyToPickFile()
            }
        }
    }

    fun exportAllGpxToUri(context: Context, uri: Uri) {
        launchSafWrite(DataTransferActionType.EXPORT_GPX_ALL, context, uri, "GPX all-export failed") { out ->
            val summary = GpxExporter.exportAllWithRoutes(
                historyRepository = historyRepository,
                outputStream = out,
                onProgress = { processed, total ->
                    updateProgress(DataTransferActionType.EXPORT_GPX_ALL, processed, total)
                }
            )
            if (summary.exportedCount == 0) {
                Result.failure(EmptyExportSignal(summary.skippedWithoutRouteCount))
            } else {
                Result.success(
                    DataTransferOutcomeMessage.GpxAllExported(
                        exportedCount = summary.exportedCount,
                        skippedCount = summary.skippedWithoutRouteCount
                    )
                )
            }
        }
    }

    fun exportSingleGpxToUri(context: Context, session: StopwatchSession, uri: Uri) {
        launchSafWrite(DataTransferActionType.EXPORT_GPX_SINGLE, context, uri, "GPX single-export failed") { out ->
            val summary = GpxExporter.exportSingleSession(session = session, outputStream = out)
            if (summary.exportedCount == 0) {
                Result.failure(EmptyExportSignal(-1))
            } else {
                Result.success(DataTransferOutcomeMessage.GpxSingleExported)
            }
        }
    }

    fun exportCsvToUri(context: Context, uri: Uri) {
        launchSafWrite(DataTransferActionType.EXPORT_CSV, context, uri, "CSV export failed") { out ->
            val summary = CsvExporter.exportSessions(
                historyRepository = historyRepository,
                outputStream = out,
                onProgress = { processed, total ->
                    updateProgress(DataTransferActionType.EXPORT_CSV, processed, total)
                }
            )
            Result.success(DataTransferOutcomeMessage.CsvExported(summary.exportedCount))
        }
    }

    fun backupToUri(
        context: Context,
        uri: Uri,
        appVersion: String = BuildConfig.VERSION_NAME,
        appVersionCode: Int = BuildConfig.VERSION_CODE
    ) {
        launchSafWrite(DataTransferActionType.BACKUP, context, uri, "Backup failed") { out ->
            val currentSettings = preferencesRepository.getInitialSettings()
            val summary = BackupJsonCodec.writeBackup(
                outputStream = out,
                historyRepository = historyRepository,
                settings = currentSettings,
                appVersion = appVersion,
                appVersionCode = appVersionCode,
                onProgress = { processed, total ->
                    updateProgress(DataTransferActionType.BACKUP, processed, total)
                }
            )
            Result.success(DataTransferOutcomeMessage.BackupCreated(summary.exportedCount))
        }
    }

    private class EmptyExportSignal(val skippedCount: Int) : RuntimeException()

    private fun launchSafWrite(
        action: DataTransferActionType,
        context: Context,
        uri: Uri,
        errorLogMessage: String,
        block: suspend (OutputStream) -> Result<DataTransferOutcomeMessage>
    ) {
        val appContext = context.applicationContext
        launchTransfer(action) {
            try {
                val result = withContext(ioDispatcher) {
                    val out = openSafOutputStream(appContext, uri) ?: return@withContext null
                    out.use { stream -> block(stream) }
                }
                if (result == null) {
                    _state.value = DataTransferModalState.Outcome(true, DataTransferOutcomeMessage.FileOpenError)
                } else {
                    result.fold(
                        onSuccess = { msg ->
                            _state.value = DataTransferModalState.Outcome(false, msg)
                        },
                        onFailure = { err ->
                            deleteDocumentQuietly(appContext, uri)
                            val msg = if (err is EmptyExportSignal) {
                                if (err.skippedCount < 0) {
                                    DataTransferOutcomeMessage.GpxSingleNoRoute
                                } else {
                                    DataTransferOutcomeMessage.GpxNoneWithRoutes(err.skippedCount)
                                }
                            } else {
                                DataTransferOutcomeMessage.OperationFailed
                            }
                            _state.value = DataTransferModalState.Outcome(err !is EmptyExportSignal, msg)
                        }
                    )
                }
            } catch (ce: CancellationException) {
                deleteDocumentQuietly(appContext, uri)
                _state.value = DataTransferModalState.Outcome(false, DataTransferOutcomeMessage.Cancelled)
                throw ce
            } catch (t: Throwable) {
                DeltaRunLog.w("DataTransfer", errorLogMessage, t)
                deleteDocumentQuietly(appContext, uri)
                _state.value = DataTransferModalState.Outcome(true, DataTransferOutcomeMessage.OperationFailed)
            }
        }
    }

    fun inspectBackupUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        launchTransfer(DataTransferActionType.VALIDATE_BACKUP) {
            try {
                val validation = withContext(ioDispatcher) {
                    val knownSize = queryUriByteSize(appContext, uri)
                    val input = appContext.contentResolver.openInputStream(uri)
                        ?: return@withContext null
                    input.use { stream ->
                        BackupJsonCodec.validateBackup(
                            inputStream = stream,
                            knownByteSize = knownSize,
                            onProgress = { scanned ->
                                updateProgress(DataTransferActionType.VALIDATE_BACKUP, scanned, 0)
                            }
                        )
                    }
                }
                when (validation) {
                    null -> _state.value = DataTransferModalState.Outcome(true, DataTransferOutcomeMessage.FileOpenError)
                    is BackupValidationResult.Valid -> {
                        _state.value = DataTransferModalState.RestorePreview(
                            uri = uri,
                            preview = validation.preview
                        )
                    }
                    is BackupValidationResult.Invalid -> {
                        _state.value = DataTransferModalState.Outcome(
                            isError = true,
                            message = mapValidationError(validation.error)
                        )
                    }
                }
            } catch (ce: CancellationException) {
                _state.value = DataTransferModalState.Outcome(false, DataTransferOutcomeMessage.Cancelled)
                throw ce
            } catch (t: Throwable) {
                DeltaRunLog.w("DataTransfer", "Backup inspection failed", t)
                _state.value = DataTransferModalState.Outcome(true, DataTransferOutcomeMessage.BackupCorrupted)
            }
        }
    }

    fun chooseMergeRestore(context: Context) {
        val previewState = _state.value as? DataTransferModalState.RestorePreview ?: return
        performRestore(context, previewState.uri, previewState.preview, RestoreMode.MERGE)
    }

    fun requestReplaceConfirmation() {
        val previewState = _state.value as? DataTransferModalState.RestorePreview ?: return
        _state.value = DataTransferModalState.ConfirmReplace(
            uri = previewState.uri,
            preview = previewState.preview
        )
    }

    fun backToRestoreOptions() {
        val confirmState = _state.value as? DataTransferModalState.ConfirmReplace ?: return
        _state.value = DataTransferModalState.RestorePreview(
            uri = confirmState.uri,
            preview = confirmState.preview
        )
    }

    fun confirmReplaceRestore(context: Context) {
        val confirmState = _state.value as? DataTransferModalState.ConfirmReplace ?: return
        performRestore(context, confirmState.uri, confirmState.preview, RestoreMode.REPLACE)
    }

    fun cancelActiveTransfer() {
        activeJob?.cancel()
    }

    fun dismissModal() {
        if (activeJob?.isActive == true) return
        _state.value = DataTransferModalState.Idle
    }

    private fun performRestore(
        context: Context,
        uri: Uri,
        preview: BackupPreview,
        mode: RestoreMode
    ) {
        val appContext = context.applicationContext
        launchTransfer(DataTransferActionType.RESTORE_BACKUP, cancellable = false) {
            try {
                var parsedSettings: AppSettings? = null
                var processed = 0
                val counts = withContext(ioDispatcher) {
                    val knownSize = queryUriByteSize(appContext, uri)
                    val input = appContext.contentResolver.openInputStream(uri)
                        ?: return@withContext null
                    input.use { stream ->
                        historyRepository.importSessionsTransactionally(mode) { onBatch ->
                            BackupJsonCodec.streamReadBackupForImport(
                                inputStream = stream,
                                knownByteSize = knownSize,
                                onSettingsParsed = { parsedSettings = it },
                                onBatch = { batch ->
                                    onBatch(batch)
                                    processed += batch.size
                                    updateProgress(
                                        DataTransferActionType.RESTORE_BACKUP,
                                        processed,
                                        preview.sessionCount,
                                        cancellable = false
                                    )
                                }
                            )
                        }
                    }
                }
                if (counts == null) {
                    _state.value = DataTransferModalState.Outcome(true, DataTransferOutcomeMessage.FileOpenError)
                    return@launchTransfer
                }

                val restoredSettings = if (mode == RestoreMode.REPLACE) {
                    val s = parsedSettings ?: preview.settings
                    preferencesRepository.restoreSettings(s)
                    onSettingsRestored(s)
                    true
                } else {
                    false
                }

                withContext(ioDispatcher) {
                    onRefreshAfterRestore(appContext)
                }

                _state.value = DataTransferModalState.Outcome(
                    isError = false,
                    message = DataTransferOutcomeMessage.RestoreSuccess(
                        importedCount = counts.importedCount,
                        skippedCount = counts.skippedDuplicateCount,
                        replacedPrevious = mode == RestoreMode.REPLACE,
                        settingsRestored = restoredSettings
                    )
                )
            } catch (ce: CancellationException) {
                _state.value = DataTransferModalState.Outcome(false, DataTransferOutcomeMessage.Cancelled)
                throw ce
            } catch (bve: BackupValidationException) {
                _state.value = DataTransferModalState.Outcome(true, mapValidationError(bve.error))
            } catch (t: Throwable) {
                DeltaRunLog.w("DataTransfer", "Backup restore failed; transaction rolled back", t)
                _state.value = DataTransferModalState.Outcome(true, DataTransferOutcomeMessage.BackupCorrupted)
            }
        }
    }

    private fun launchTransfer(
        action: DataTransferActionType,
        cancellable: Boolean = true,
        block: suspend () -> Unit
    ) {
        if (activeJob?.isActive == true) return
        _state.value = DataTransferModalState.InProgress(
            action = action,
            processedCount = 0,
            totalCount = 0,
            cancellable = cancellable
        )
        activeJob = scope.launch {
            block()
        }.also { job ->
            job.invokeOnCompletion { cause ->
                if (cause is CancellationException && _state.value is DataTransferModalState.InProgress) {
                    _state.value = DataTransferModalState.Outcome(
                        isError = false,
                        message = DataTransferOutcomeMessage.Cancelled
                    )
                }
            }
        }
    }

    private fun updateProgress(
        action: DataTransferActionType,
        processed: Int,
        total: Int,
        cancellable: Boolean = true
    ) {
        val current = _state.value
        if (current is DataTransferModalState.InProgress && current.action == action) {
            _state.value = current.copy(
                processedCount = processed,
                totalCount = total,
                cancellable = cancellable
            )
        }
    }

    private fun mapValidationError(error: BackupValidationError): DataTransferOutcomeMessage {
        return when (error) {
            is BackupValidationError.FileTooLarge -> {
                val maxMb = (error.maxBytes / (1024L * 1024L)).toInt().coerceAtLeast(1)
                DataTransferOutcomeMessage.BackupTooLarge(maxMb)
            }
            is BackupValidationError.NewerFormatVersion -> {
                DataTransferOutcomeMessage.BackupNewerVersion(
                    foundVersion = error.foundVersion,
                    supportedVersion = error.supportedVersion
                )
            }
            is BackupValidationError.IoReadError -> DataTransferOutcomeMessage.FileOpenError
            is BackupValidationError.EmptyOrTruncated,
            is BackupValidationError.InvalidFormat -> DataTransferOutcomeMessage.BackupCorrupted
        }
    }

    private fun openSafOutputStream(context: Context, uri: Uri): OutputStream? {
        return try {
            context.contentResolver.openOutputStream(uri, "wt")
        } catch (_: Throwable) {
            try {
                context.contentResolver.openOutputStream(uri)
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun deleteDocumentQuietly(context: Context, uri: Uri) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } catch (_: Throwable) {
        }
    }

    private fun queryUriByteSize(context: Context, uri: Uri): Long? {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        val size = cursor.getLong(idx)
                        if (size >= 0L) return size
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                val len = afd.length
                if (len >= 0L) len else null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
