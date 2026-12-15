package com.luckydev.deltarun.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.R
import com.luckydev.deltarun.diagnostics.CrashReportSummary
import com.luckydev.deltarun.diagnostics.LocalCrashReporter
import com.luckydev.deltarun.ui.legal.LegalConfig
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
fun SendFeedbackDialog(
    lastCrashReport: CrashReportSummary?,
    onSendFeedback: (includeCrashReport: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val contactEmail = LegalConfig.LEGAL_CONTACT_EMAIL
    val emailCopiedToast = stringResource(R.string.legal_contact_copied_toast)
    val clipboardLabel = stringResource(R.string.feedback_clipboard_label)
    var includeCrash by remember(lastCrashReport != null) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.testTag("send_feedback_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Feedback,
                contentDescription = stringResource(R.string.feedback_dialog_title),
                tint = colors.accent,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.feedback_dialog_title),
                style = MaterialTheme.typography.titleLarge.copy(color = colors.primaryText)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.feedback_dialog_body),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.secondaryText,
                        lineHeight = 20.sp
                    )
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.feedback_recipient_format, contactEmail),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText(clipboardLabel, contactEmail))
                                Toast.makeText(context, emailCopiedToast, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("feedback_copy_email_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.feedback_copy_email_desc),
                                tint = colors.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.background,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${LocalCrashReporter.currentAndroidVersionLabel()}",
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                        )
                        Text(
                            text = LocalCrashReporter.currentDeviceModelLabel(),
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = lastCrashReport != null) {
                            includeCrash = !includeCrash
                        }
                        .padding(vertical = 2.dp)
                        .testTag("feedback_include_crash_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = includeCrash && lastCrashReport != null,
                        onCheckedChange = if (lastCrashReport != null) {
                            { includeCrash = it }
                        } else {
                            null
                        },
                        enabled = lastCrashReport != null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accent,
                            checkmarkColor = primaryContentColor,
                            uncheckedColor = colors.secondaryText
                        ),
                        modifier = Modifier.testTag("feedback_include_crash_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.feedback_include_crash_label),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = if (lastCrashReport != null) colors.primaryText else colors.secondaryText,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        if (lastCrashReport == null) {
                            Text(
                                text = stringResource(R.string.feedback_no_crash_saved),
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                            )
                        } else {
                            Text(
                                text = lastCrashReport.formattedDate,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryAccent)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendFeedback(includeCrash && lastCrashReport != null) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = primaryContentColor
                ),
                modifier = Modifier.testTag("feedback_send_confirm_button")
            ) {
                Text(
                    text = stringResource(R.string.feedback_send_cta),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("feedback_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = colors.secondaryText
                )
            }
        }
    )
}

@Composable
fun CrashReportsDialog(
    reports: List<CrashReportSummary>,
    onSendReport: (CrashReportSummary) -> Unit,
    onClearReports: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val latest = reports.firstOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.testTag("crash_reports_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.BugReport,
                contentDescription = stringResource(R.string.crash_reports_dialog_title),
                tint = if (latest != null) colors.danger else colors.accent,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.crash_reports_dialog_title),
                style = MaterialTheme.typography.titleLarge.copy(color = colors.primaryText)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.crash_reports_privacy_note),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colors.secondaryAccent,
                        lineHeight = 18.sp
                    )
                )
                if (latest == null) {
                    Text(
                        text = stringResource(R.string.crash_reports_dialog_empty),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.secondaryText,
                            lineHeight = 20.sp
                        )
                    )
                } else {
                    Text(
                        text = "${latest.fileName} · ${latest.formattedDate}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 80.dp, max = 220.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            Text(
                                text = latest.fullText.take(2_500),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.secondaryText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (latest != null) {
                Button(
                    onClick = { onSendReport(latest) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    modifier = Modifier.testTag("crash_reports_send_button")
                ) {
                    Text(
                        text = stringResource(R.string.crash_reports_send_cta),
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    modifier = Modifier.testTag("crash_reports_close_button")
                ) {
                    Text(
                        text = stringResource(R.string.crash_reports_close_cta),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            if (latest != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onClearReports,
                        modifier = Modifier.testTag("crash_reports_clear_button")
                    ) {
                        Text(
                            text = stringResource(R.string.crash_reports_clear_cta),
                            color = colors.danger
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.crash_reports_close_cta),
                            color = colors.secondaryText
                        )
                    }
                }
            }
        }
    )
}
