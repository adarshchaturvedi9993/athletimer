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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.R
import com.luckydev.deltarun.diagnostics.CrashReportSummary
import com.luckydev.deltarun.diagnostics.LocalCrashReporter
import com.luckydev.deltarun.ui.legal.LegalConfig
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.RobotoCondensedFontFamily
import com.luckydev.deltarun.ui.theme.SoraFontFamily

@Composable
fun SendFeedbackDialog(
    lastCrashReport: CrashReportSummary?,
    onSendFeedback: (includeCrashReport: Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSendFeedbackWithMessage: ((includeCrashReport: Boolean, userMessage: String) -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val contactEmail = LegalConfig.LEGAL_CONTACT_EMAIL
    val emailCopiedToast = stringResource(R.string.legal_contact_copied_toast)
    val clipboardLabel = stringResource(R.string.feedback_clipboard_label)
    var includeCrash by remember(lastCrashReport != null) { mutableStateOf(false) }
    var issueText by remember { mutableStateOf("") }

    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val labelColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val badgeIconTint = if (colors.isDark) Color(0xFFF6ECE8) else colors.accent
    val reportLine = buildString {
        append("APP v${BuildConfig.VERSION_NAME}")
        append(" · ")
        append(LocalCrashReporter.currentAndroidVersionLabel())
        append(" · ")
        append(LocalCrashReporter.currentDeviceModelLabel())
    }.uppercase()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            ReferenceModalCard(
                modifier = Modifier.testTag("send_feedback_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ReferenceIconBadge(size = 40.dp) {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = stringResource(R.string.feedback_dialog_title_ref),
                                tint = badgeIconTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.feedback_dialog_title_ref).uppercase(),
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.feedback_report_section_label).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = labelColor,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 11.sp
                                )
                            )
                            Text(
                                text = reportLine,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = titleColor,
                                    fontFamily = SoraFontFamily,
                                    lineHeight = 18.sp,
                                    letterSpacing = 0.3.sp,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = insetBg,
                        border = BorderStroke(0.75.dp, insetBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.feedback_recipient_format, contactEmail),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = labelColor,
                                    fontWeight = FontWeight.Medium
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
                                    tint = labelColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.feedback_issue_section_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = labelColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 11.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = issueText,
                        onValueChange = { issueText = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.feedback_issue_placeholder),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = labelColor.copy(alpha = 0.7f)
                                )
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = insetBg,
                            unfocusedContainerColor = insetBg,
                            focusedBorderColor = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent,
                            unfocusedBorderColor = insetBorder,
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor,
                            cursorColor = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
                        ),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = titleColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp)
                            .testTag("feedback_message_input")
                    )

                    if (lastCrashReport != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { includeCrash = !includeCrash }
                                .padding(vertical = 2.dp)
                                .testTag("feedback_include_crash_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = includeCrash,
                                onCheckedChange = { includeCrash = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent,
                                    checkmarkColor = Color.White,
                                    uncheckedColor = labelColor
                                ),
                                modifier = Modifier.testTag("feedback_include_crash_checkbox")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = stringResource(R.string.feedback_include_crash_label),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = titleColor,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Text(
                                    text = lastCrashReport.formattedDate,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = labelColor
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReferenceSecondaryPillButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feedback_cancel_button")
                        )
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.feedback_send_cta_ref),
                            onClick = {
                                val attach = includeCrash && lastCrashReport != null
                                if (onSendFeedbackWithMessage != null) {
                                    onSendFeedbackWithMessage(attach, issueText)
                                } else {
                                    onSendFeedback(attach)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("feedback_send_confirm_button")
                        )
                    }
                }
            }
        }
    }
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
                                    fontFamily = RobotoCondensedFontFamily,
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
