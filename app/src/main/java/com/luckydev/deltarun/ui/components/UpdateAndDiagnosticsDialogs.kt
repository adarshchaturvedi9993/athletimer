package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.update.GitHubReleaseInfo
import com.luckydev.deltarun.update.UpdateCheckError
import com.luckydev.deltarun.update.WhatsNewTracker

@Composable
internal fun localizedUpdateErrorMessage(error: UpdateCheckError): String = when (error) {
    UpdateCheckError.NotConfigured -> stringResource(R.string.update_error_not_configured)
    UpdateCheckError.Offline -> stringResource(R.string.update_error_offline)
    UpdateCheckError.Timeout -> stringResource(R.string.update_error_timeout)
    UpdateCheckError.RateLimited -> stringResource(R.string.update_error_rate_limited)
    is UpdateCheckError.HttpError -> stringResource(R.string.update_error_http_format, error.statusCode)
    UpdateCheckError.BadResponse -> stringResource(R.string.update_error_bad_response)
    UpdateCheckError.DisabledForDistribution -> stringResource(R.string.update_error_disabled_for_channel)
}

@Composable
fun UpdateAvailableDialog(
    release: GitHubReleaseInfo,
    currentVersion: String = BuildConfig.VERSION_NAME,
    onOpenDownloadPage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.testTag("update_available_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = stringResource(R.string.update_dialog_available_title),
                tint = colors.accent,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_dialog_available_title),
                    style = MaterialTheme.typography.titleLarge.copy(color = colors.primaryText)
                )
                Text(
                    text = stringResource(
                        R.string.update_dialog_available_subtitle,
                        release.displayVersion,
                        currentVersion
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.secondaryAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                if (release.isPreRelease) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = stringResource(R.string.update_dialog_prerelease_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.background,
                border = BorderStroke(1.dp, colors.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp, max = 240.dp)
            ) {
                val notes = release.releaseNotesPlainText.ifBlank {
                    stringResource(R.string.update_dialog_notes_empty)
                }
                Box(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.secondaryText,
                            lineHeight = 20.sp
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onOpenDownloadPage(release.htmlUrl) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = primaryContentColor
                ),
                modifier = Modifier.testTag("update_open_download_button")
            ) {
                Text(
                    text = stringResource(R.string.update_dialog_open_download),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("update_later_button")
            ) {
                Text(
                    text = stringResource(R.string.update_dialog_later),
                    color = colors.secondaryText
                )
            }
        }
    )
}

@Composable
fun UpdateStatusMessageDialog(
    title: String,
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.testTag(
            if (isError) "update_error_dialog" else "update_uptodate_dialog"
        ),
        icon = {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = title,
                tint = if (isError) colors.danger else colors.accent,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(color = colors.primaryText)
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = colors.secondaryText,
                    lineHeight = 20.sp
                )
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = primaryContentColor
                ),
                modifier = Modifier.testTag("update_status_ok_button")
            ) {
                Text(
                    text = stringResource(R.string.update_dialog_ok),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun WhatsNewDialog(
    minVersionCodeExclusive: Int? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val entries = remember(context, minVersionCodeExclusive) {
        val all = WhatsNewTracker.loadChangelog(context)
        if (minVersionCodeExclusive != null) {
            WhatsNewTracker.entriesNewerThan(
                entries = all,
                lastSeenVersionCode = minVersionCodeExclusive,
                currentVersionCode = BuildConfig.VERSION_CODE
            )
        } else {
            all
        }
    }
    val dialogTitle = if (minVersionCodeExclusive != null) {
        stringResource(R.string.whats_new_dialog_title, BuildConfig.VERSION_NAME)
    } else {
        stringResource(R.string.whats_new_full_title)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.testTag("whats_new_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.NewReleases,
                contentDescription = dialogTitle,
                tint = colors.accent,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge.copy(color = colors.primaryText)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                entries.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "v${entry.versionName}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = colors.secondaryAccent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        entry.highlights.forEach { bullet ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = colors.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.secondaryText,
                                        lineHeight = 20.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = primaryContentColor
                ),
                modifier = Modifier.testTag("whats_new_dismiss_button")
            ) {
                Text(
                    text = stringResource(R.string.whats_new_dialog_cta),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
