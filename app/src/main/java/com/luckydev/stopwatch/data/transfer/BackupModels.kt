package com.luckydev.stopwatch.data.transfer

import com.luckydev.stopwatch.domain.model.AppSettings

object BackupConstants {
    const val CURRENT_FORMAT_VERSION: Int = 1
    const val MAX_BACKUP_FILE_BYTES: Long = 50L * 1024L * 1024L
    const val EXPORT_PAGE_SIZE: Int = 100
    const val IMPORT_BATCH_SIZE: Int = 100
}

sealed class BackupValidationError(val technicalMessage: String) {
    data class FileTooLarge(val actualBytes: Long, val maxBytes: Long) :
        BackupValidationError("Backup exceeds maximum allowed size ($actualBytes > $maxBytes bytes)")

    data class NewerFormatVersion(val foundVersion: Int, val supportedVersion: Int) :
        BackupValidationError("Unsupported backup format version $foundVersion (max supported: $supportedVersion)")

    data class InvalidFormat(val reason: String) :
        BackupValidationError(reason)

    data class EmptyOrTruncated(val reason: String) :
        BackupValidationError(reason)

    data class IoReadError(val reason: String) :
        BackupValidationError(reason)
}

class BackupValidationException(val error: BackupValidationError) : Exception(error.technicalMessage)

data class BackupPreview(
    val formatVersion: Int,
    val appVersion: String,
    val appVersionCode: Int,
    val exportedAtMs: Long,
    val sessionCount: Int,
    val settings: AppSettings
)

sealed class BackupValidationResult {
    data class Valid(val preview: BackupPreview) : BackupValidationResult()
    data class Invalid(val error: BackupValidationError) : BackupValidationResult()
}

data class GpxExportSummary(
    val exportedCount: Int,
    val skippedWithoutRouteCount: Int
)

data class CsvExportSummary(
    val exportedCount: Int
)

data class BackupExportSummary(
    val exportedCount: Int
)

data class BackupRestoreSummary(
    val importedCount: Int,
    val skippedDuplicateCount: Int,
    val replacedPrevious: Boolean,
    val settingsRestored: Boolean
)
