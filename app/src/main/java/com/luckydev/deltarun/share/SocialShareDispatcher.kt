package com.luckydev.deltarun.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.util.DeltaRunLog
import com.luckydev.deltarun.util.TimeFormatter
import java.io.File
import java.io.FileOutputStream

enum class ShareDispatchResult {
    OPENED_DIRECT,
    OPENED_SYSTEM_CHOOSER_FALLBACK,
    SAVED_TO_GALLERY,
    NO_TARGET_APP
}

object SocialShareDispatcher {

    private const val CACHE_DIR_NAME = "shared_highlights"
    private const val EXPORTS_DIR_NAME = "shared_exports"
    private const val INSTAGRAM_PACKAGE = "com.instagram.android"
    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"
    private const val IG_STORY_ACTION = "com.instagram.android.share.ADD_TO_STORY"

    fun writeBitmapToShareUri(
        context: Context,
        bitmap: Bitmap,
        fileStem: String = "deltarun_highlight"
    ): Uri {
        val dir = File(context.cacheDir, CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
        pruneOldShareFiles(dir)
        val safeStem = fileStem.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
        val outFile = File(dir, "${safeStem}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.flush()
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }

    fun buildTrainingCsv(
        sessions: List<StopwatchSession>,
        showCentiseconds: Boolean
    ): String = buildString {
        appendLine("id,date,time,distance,target_meters,elapsed_ms,formatted_time,distance_meters,avg_pace_sec_per_km,top_speed_kmh,elevation_gain_m,calories_kcal,cadence_spm,steps_count,notes")
        sessions.forEach { s ->
            val date = TimeFormatter.formatDateUpper(s.sessionTimestamp)
            val time = TimeFormatter.formatTimeOfDay(s.sessionTimestamp)
            val formatted = TimeFormatter.formatStopwatch(s.elapsedTimeMs, showCentiseconds)
            val cleanNotes = (s.notes ?: "").replace("\"", "\"\"").replace("\n", " ")
            appendLine("${s.id},\"$date\",\"$time\",${s.distance.code},${s.targetMeters},${s.elapsedTimeMs},\"$formatted\",${s.distanceMeters},${s.avgPaceSecPerKm},${s.topSpeedKmh},${s.elevationGainMeters},${s.caloriesKcal},${s.cadenceSpm},${s.stepsCount},\"$cleanNotes\"")
        }
    }

    fun writeCsvToShareUri(
        context: Context,
        csvContent: String,
        fileStem: String = "deltarun_training_log"
    ): Uri {
        val dir = File(context.cacheDir, EXPORTS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
        pruneOldShareFiles(dir)
        val safeStem = fileStem.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
        val outFile = File(dir, "${safeStem}_${System.currentTimeMillis()}.csv")
        outFile.writeText(csvContent, Charsets.UTF_8)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }

    fun shareCsvFile(
        context: Context,
        sessions: List<StopwatchSession>,
        showCentiseconds: Boolean,
        chooserTitle: String
    ): ShareDispatchResult {
        val csvContent = buildTrainingCsv(sessions, showCentiseconds)
        val csvUri = writeCsvToShareUri(context, csvContent)
        val summaryText = "DeltaRun Training Log (${sessions.size} sessions exported)"

        val csvIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, csvUri)
            putExtra(Intent.EXTRA_SUBJECT, "DeltaRun Training Log (CSV)")
            putExtra(Intent.EXTRA_TEXT, summaryText)
            clipData = ClipData.newRawUri("DeltaRun Training Log CSV", csvUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            val chooser = Intent.createChooser(csvIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
            context.startActivity(chooser)
            return ShareDispatchResult.OPENED_DIRECT
        } catch (t: Throwable) {
            DeltaRunLog.w("SocialShareDispatcher", "CSV share intent failed; falling back to plain text share", t)
        }

        val fallbackTextIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "DeltaRun Training Log (CSV)")
            putExtra(Intent.EXTRA_TEXT, csvContent)
        }
        return try {
            com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
            context.startActivity(Intent.createChooser(fallbackTextIntent, chooserTitle))
            ShareDispatchResult.OPENED_SYSTEM_CHOOSER_FALLBACK
        } catch (e: ActivityNotFoundException) {
            DeltaRunLog.w("SocialShareDispatcher", "No target app found for plain-text CSV fallback", e)
            ShareDispatchResult.NO_TARGET_APP
        }
    }

    fun shareTrainingCsv(
        context: Context,
        sessions: List<StopwatchSession>,
        showCentiseconds: Boolean,
        noAppMessage: String
    ) {
        if (sessions.isEmpty()) {
            android.widget.Toast.makeText(
                context,
                context.getString(com.luckydev.deltarun.R.string.csv_export_empty_msg),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        val result = shareCsvFile(
            context = context,
            sessions = sessions,
            showCentiseconds = showCentiseconds,
            chooserTitle = context.getString(com.luckydev.deltarun.R.string.csv_export_chooser_title)
        )
        if (result == ShareDispatchResult.NO_TARGET_APP) {
            android.widget.Toast.makeText(context, noAppMessage, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun shareToInstagramStory(
        context: Context,
        imageUri: Uri,
        isTransparentSticker: Boolean,
        fallbackCaption: String,
        chooserTitle: String
    ): ShareDispatchResult {
        if (isPackageInstalled(context, INSTAGRAM_PACKAGE)) {
            try {
                context.grantUriPermission(
                    INSTAGRAM_PACKAGE,
                    imageUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                val storyIntent = Intent(IG_STORY_ACTION).apply {
                    `package` = INSTAGRAM_PACKAGE
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (isTransparentSticker) {
                        type = "image/png"
                        putExtra("interactive_asset_uri", imageUri)
                        putExtra("top_background_color", ShareImagePalette.IG_STORY_TOP_BG_HEX)
                        putExtra("bottom_background_color", ShareImagePalette.IG_STORY_BOTTOM_BG_HEX)
                    } else {
                        setDataAndType(imageUri, "image/png")
                    }
                    putExtra("source_application", context.packageName)
                    clipData = ClipData.newRawUri("DeltaRun Highlight", imageUri)
                }
                if (storyIntent.resolveActivity(context.packageManager) != null) {
                    com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
                    context.startActivity(storyIntent)
                    return ShareDispatchResult.OPENED_DIRECT
                }
            } catch (t: Throwable) {
                DeltaRunLog.w("SocialShareDispatcher", "Instagram Story direct share failed; using system chooser", t)
            }
        }
        val chooserOk = launchSystemChooser(context, imageUri, fallbackCaption, chooserTitle)
        return if (chooserOk) {
            ShareDispatchResult.OPENED_SYSTEM_CHOOSER_FALLBACK
        } else {
            ShareDispatchResult.NO_TARGET_APP
        }
    }

    fun shareToWhatsApp(
        context: Context,
        imageUri: Uri,
        caption: String,
        chooserTitle: String
    ): ShareDispatchResult {
        val targetPkg = when {
            isPackageInstalled(context, WHATSAPP_PACKAGE) -> WHATSAPP_PACKAGE
            isPackageInstalled(context, WHATSAPP_BUSINESS_PACKAGE) -> WHATSAPP_BUSINESS_PACKAGE
            else -> null
        }
        if (targetPkg != null) {
            try {
                context.grantUriPermission(
                    targetPkg,
                    imageUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                val waIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    `package` = targetPkg
                    putExtra(Intent.EXTRA_STREAM, imageUri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    clipData = ClipData.newRawUri("DeltaRun Highlight", imageUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
                context.startActivity(waIntent)
                return ShareDispatchResult.OPENED_DIRECT
            } catch (t: Throwable) {
                DeltaRunLog.w("SocialShareDispatcher", "WhatsApp direct share failed for pkg=$targetPkg; using system chooser", t)
            }
        }
        val chooserOk = launchSystemChooser(context, imageUri, caption, chooserTitle)
        return if (chooserOk) {
            ShareDispatchResult.OPENED_SYSTEM_CHOOSER_FALLBACK
        } else {
            ShareDispatchResult.NO_TARGET_APP
        }
    }

    fun launchSystemChooser(
        context: Context,
        imageUri: Uri,
        caption: String,
        chooserTitle: String,
        subject: String = "DeltaRun Highlight"
    ): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            clipData = ClipData.newRawUri(subject, imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            com.luckydev.deltarun.ads.suppressNextAppOpenFromContext(context)
            context.startActivity(chooser)
            true
        } catch (e: ActivityNotFoundException) {
            DeltaRunLog.w("SocialShareDispatcher", "No activity available for system share chooser", e)
            false
        } catch (t: Throwable) {
            DeltaRunLog.w("SocialShareDispatcher", "Unable to launch system share chooser", t)
            false
        }
    }

    /**
     * Zero-permission gallery export: uses MediaStore IS_PENDING on Android 10+ (API 29+)
     * and gracefully opens the system Save/Share chooser on Android 7–9 without requesting
     * legacy storage permissions.
     */
    fun saveToGalleryZeroPermission(
        context: Context,
        bitmap: Bitmap,
        fallbackCaption: String,
        chooserTitle: String,
        fileStem: String = "deltarun_highlight"
    ): ShareDispatchResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val fileName = "${fileStem}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DeltaRun")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        out.flush()
                    }
                    val updateValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, updateValues, null, null)
                    return ShareDispatchResult.SAVED_TO_GALLERY
                } catch (t: Throwable) {
                    DeltaRunLog.w("SocialShareDispatcher", "Failed saving highlight image to MediaStore; cleaning pending row", t)
                    resolver.delete(uri, null, null)
                }
            }
        }
        val shareUri = writeBitmapToShareUri(context, bitmap, fileStem)
        val ok = launchSystemChooser(context, shareUri, fallbackCaption, chooserTitle)
        return if (ok) ShareDispatchResult.OPENED_SYSTEM_CHOOSER_FALLBACK else ShareDispatchResult.NO_TARGET_APP
    }

    fun copyCaption(context: Context, caption: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("DeltaRun Highlight Caption", caption))
    }

    fun copyStickerUriToClipboard(
        context: Context,
        imageUri: Uri,
        label: String = "DeltaRun Sticker"
    ): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        return try {
            clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, label, imageUri))
            true
        } catch (t: Throwable) {
            DeltaRunLog.w("SocialShareDispatcher", "Failed copying sticker URI to clipboard", t)
            false
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (e: PackageManager.NameNotFoundException) {
            DeltaRunLog.w("SocialShareDispatcher", "Optional share target package not installed: $packageName", e)
            false
        }
    }

    fun clearSavedShareFiles(context: Context) {
        listOf(CACHE_DIR_NAME, EXPORTS_DIR_NAME).forEach { dirName ->
            try {
                val dir = File(context.cacheDir, dirName)
                if (dir.exists()) {
                    dir.deleteRecursively()
                }
            } catch (t: Throwable) {
                DeltaRunLog.w("SocialShareDispatcher", "Failed deleting cached share directory=$dirName", t)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val relPath = "${Environment.DIRECTORY_PICTURES}/DeltaRun%"
                context.contentResolver.delete(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                    arrayOf(relPath)
                )
            } catch (t: Throwable) {
                DeltaRunLog.w("SocialShareDispatcher", "Failed deleting MediaStore exported highlights", t)
            }
        }
    }

    private fun pruneOldShareFiles(dir: File) {
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() in 1 until cutoff) {
                file.delete()
            }
        }
    }
}
