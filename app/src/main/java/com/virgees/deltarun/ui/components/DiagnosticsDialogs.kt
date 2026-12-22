package com.virgees.deltarun.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.virgees.deltarun.BuildConfig
import com.virgees.deltarun.R
import com.virgees.deltarun.diagnostics.CrashReportSummary
import com.virgees.deltarun.ui.legal.LegalConfig
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily

@Composable
fun SendFeedbackDialog(
    lastCrashReport: CrashReportSummary?,
    onSendFeedback: (includeCrashReport: Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSendFeedbackWithMessage: ((includeCrashReport: Boolean, userMessage: String) -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val recipientEmail = LegalConfig.LEGAL_CONTACT_EMAIL
    val copiedToast = stringResource(R.string.legal_contact_copied_toast)
    var includeCrashReport by remember(lastCrashReport) { mutableStateOf(lastCrashReport != null) }
    var userMessage by remember { mutableStateOf("") }

    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val labelColor = if (colors.isDark) ReferenceRoseAccent else colors.accent

    val reportLine = remember {
        "DeltaRun v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ReferenceModalCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .testTag("send_feedback_dialog"),
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        ReferenceIconBadge(size = 38.dp) {
                            Icon(
                                imageVector = Icons.Filled.Email,
                                contentDescription = null,
                                tint = labelColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.feedback_dialog_title_ref).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = titleColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.crash_reports_close_cta),
                            tint = mutedColor
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.feedback_dialog_body),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = mutedColor,
                        lineHeight = 18.sp
                    )
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = insetBg,
                    border = BorderStroke(0.85.dp, insetBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.feedback_recipient_format, recipientEmail),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            ),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText(recipientEmail, recipientEmail))
                                Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("feedback_copy_email_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = stringResource(R.string.feedback_copy_email_desc),
                                tint = labelColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = insetBg,
                    border = BorderStroke(0.85.dp, insetBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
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
                                lineHeight = 18.sp,
                                letterSpacing = 0.2.sp,
                                fontSize = 11.5.sp
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = userMessage,
                    onValueChange = { userMessage = it },
                    label = {
                        Text(
                            text = stringResource(R.string.feedback_issue_section_label),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.feedback_issue_placeholder),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = labelColor,
                        unfocusedBorderColor = insetBorder,
                        focusedTextColor = titleColor,
                        unfocusedTextColor = titleColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = insetBg,
                    border = BorderStroke(0.85.dp, insetBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = lastCrashReport != null) {
                            includeCrashReport = !includeCrashReport
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeCrashReport && lastCrashReport != null,
                            onCheckedChange = { if (lastCrashReport != null) includeCrashReport = it },
                            enabled = lastCrashReport != null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = labelColor,
                                uncheckedColor = mutedColor
                            )
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.feedback_include_crash_label),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = if (lastCrashReport != null) titleColor else mutedColor
                                )
                            )
                            Text(
                                text = lastCrashReport?.formattedDate
                                    ?: stringResource(R.string.feedback_no_crash_saved),
                                style = MaterialTheme.typography.bodySmall.copy(color = mutedColor),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReferenceSecondaryPillButton(
                        text = stringResource(R.string.crash_reports_close_cta),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    ReferencePrimaryPillButton(
                        text = stringResource(R.string.feedback_send_cta_ref),
                        leadingIcon = Icons.Filled.Send,
                        onClick = {
                            val trimmed = userMessage.trim()
                            val sendFlag = includeCrashReport && lastCrashReport != null
                            if (onSendFeedbackWithMessage != null && trimmed.isNotEmpty()) {
                                onSendFeedbackWithMessage(sendFlag, trimmed)
                            } else {
                                onSendFeedback(sendFlag)
                            }
                        },
                        modifier = Modifier
                            .weight(1.35f)
                            .testTag("feedback_send_button")
                    )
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
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val labelColor = if (colors.isDark) ReferenceRoseAccent else colors.accent

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ReferenceModalCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .testTag("crash_reports_dialog"),
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        ReferenceIconBadge(size = 38.dp) {
                            Icon(
                                imageVector = Icons.Filled.BugReport,
                                contentDescription = null,
                                tint = labelColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.crash_reports_dialog_title).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = titleColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.crash_reports_close_cta),
                            tint = mutedColor
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.crash_reports_privacy_note),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = mutedColor,
                        lineHeight = 18.sp
                    )
                )

                if (reports.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = insetBg,
                        border = BorderStroke(0.85.dp, insetBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (colors.isDark) ReferenceEmeraldBright else colors.success,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.crash_reports_dialog_empty),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = titleColor,
                                    lineHeight = 18.sp
                                )
                            )
                        }
                    }
                } else {
                    reports.forEach { report ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = insetBg,
                            border = BorderStroke(0.85.dp, insetBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = report.formattedDate,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = labelColor
                                    )
                                )
                                Text(
                                    text = report.previewLine,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = titleColor,
                                        lineHeight = 17.sp
                                    ),
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    ReferencePrimaryPillButton(
                                        text = stringResource(R.string.crash_reports_send_cta),
                                        leadingIcon = Icons.Filled.Send,
                                        onClick = { onSendReport(report) }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (reports.isNotEmpty()) {
                        ReferenceSecondaryPillButton(
                            text = stringResource(R.string.crash_reports_clear_cta),
                            onClick = onClearReports,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    ReferenceSecondaryPillButton(
                        text = stringResource(R.string.crash_reports_close_cta),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
