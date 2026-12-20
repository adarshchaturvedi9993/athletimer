package com.luckydev.deltarun.diagnostics

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.ads.suppressNextAppOpenFromContext
import com.luckydev.deltarun.ui.legal.LegalConfig

enum class FeedbackLaunchOutcome {
    EMAIL_APP_OPENED,
    COPIED_TO_CLIPBOARD
}

object FeedbackComposer {

    const val MAX_INCLUDED_CRASH_CHARS = 4_000

    fun buildFeedbackSubject(
        versionName: String = BuildConfig.VERSION_NAME
    ): String = "DeltaRun v$versionName Feedback"

    fun buildFeedbackBody(
        appVersion: String = "v${BuildConfig.VERSION_NAME}",
        androidVersion: String = LocalCrashReporter.currentAndroidVersionLabel(),
        deviceModel: String = LocalCrashReporter.currentDeviceModelLabel(),
        includeCrashReport: Boolean,
        crashText: String? = null,
        maxCrashChars: Int = MAX_INCLUDED_CRASH_CHARS,
        userMessage: String = ""
    ): String = buildString {
        appendLine("Feedback / Issue description:")
        val trimmedMessage = userMessage.trim()
        if (trimmedMessage.isNotEmpty()) {
            appendLine(trimmedMessage)
            appendLine()
        } else {
            appendLine()
            appendLine()
        }
        appendLine("--- Device & App Info ---")
        appendLine("App Version: $appVersion")
        appendLine("Android Version: $androidVersion")
        appendLine("Device Model: $deviceModel")
        if (includeCrashReport && !crashText.isNullOrBlank()) {
            val trimmedCrash = trimCrashForFeedback(crashText, maxCrashChars)
            appendLine()
            appendLine("--- Last Crash Report ---")
            append(trimmedCrash)
        }
    }.trimEnd()

    internal fun trimCrashForFeedback(crashText: String, maxChars: Int = MAX_INCLUDED_CRASH_CHARS): String {
        val clean = crashText.trim()
        if (clean.length <= maxChars) return clean
        val limit = (maxChars - 16).coerceAtLeast(1)
        return clean.substring(0, limit).trimEnd() + "\n... [trimmed]"
    }

    fun buildMailtoIntent(
        recipientEmail: String = LegalConfig.LEGAL_CONTACT_EMAIL,
        subject: String,
        body: String
    ): Intent {
        return Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.fromParts("mailto", recipientEmail, null)
            putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }

    fun sendFeedbackEmailOrCopy(
        context: Context,
        recipientEmail: String = LegalConfig.LEGAL_CONTACT_EMAIL,
        subject: String,
        body: String,
        clipboardLabel: String,
        copiedFallbackMessage: String,
        activityStarter: (Intent) -> Unit = { intent ->
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            suppressNextAppOpenFromContext(context)
            context.startActivity(intent)
        }
    ): FeedbackLaunchOutcome {
        val intent = buildMailtoIntent(
            recipientEmail = recipientEmail,
            subject = subject,
            body = body
        )
        return try {
            activityStarter(intent)
            FeedbackLaunchOutcome.EMAIL_APP_OPENED
        } catch (_: ActivityNotFoundException) {
            copyFeedbackToClipboard(
                context = context,
                label = clipboardLabel,
                recipientEmail = recipientEmail,
                subject = subject,
                body = body
            )
            Toast.makeText(context, copiedFallbackMessage, Toast.LENGTH_LONG).show()
            FeedbackLaunchOutcome.COPIED_TO_CLIPBOARD
        }
    }

    internal fun copyFeedbackToClipboard(
        context: Context,
        label: String,
        recipientEmail: String,
        subject: String,
        body: String
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val fullText = "To: $recipientEmail\nSubject: $subject\n\n$body"
        clipboard.setPrimaryClip(ClipData.newPlainText(label, fullText))
    }
}
