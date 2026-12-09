package com.example.share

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
    private const val INSTAGRAM_PACKAGE = "com.instagram.android"
    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"
    private const val IG_STORY_ACTION = "com.instagram.android.share.ADD_TO_STORY"

    fun writeBitmapToShareUri(
        context: Context,
        bitmap: Bitmap,
        fileStem: String = "athletimer_highlight"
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
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (isTransparentSticker) {
                        type = "image/png"
                        putExtra("interactive_asset_uri", imageUri)
                        putExtra("top_background_color", "#15070B")
                        putExtra("bottom_background_color", "#2C0B16")
                    } else {
                        setDataAndType(imageUri, "image/png")
                    }
                    putExtra("source_application", context.packageName)
                    clipData = ClipData.newRawUri("Athletimer Highlight", imageUri)
                }
                if (storyIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(storyIntent)
                    return ShareDispatchResult.OPENED_DIRECT
                }
            } catch (_: Throwable) {
                // Fall back to system chooser cleanly below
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
                    clipData = ClipData.newRawUri("Athletimer Highlight", imageUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(waIntent)
                return ShareDispatchResult.OPENED_DIRECT
            } catch (_: Throwable) {
                // Fall back to system chooser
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
        chooserTitle: String
    ): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            putExtra(Intent.EXTRA_SUBJECT, "Athletimer Run Highlight")
            clipData = ClipData.newRawUri("Athletimer Highlight", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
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
        fileStem: String = "athletimer_highlight"
    ): ShareDispatchResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val fileName = "${fileStem}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Athletimer")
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
                } catch (_: Throwable) {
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
        clipboard.setPrimaryClip(ClipData.newPlainText("Athletimer Run Caption", caption))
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
        } catch (_: PackageManager.NameNotFoundException) {
            false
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
