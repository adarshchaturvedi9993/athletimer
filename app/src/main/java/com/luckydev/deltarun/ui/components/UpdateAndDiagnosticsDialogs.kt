package com.luckydev.deltarun.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.update.ApkDownloadState
import com.luckydev.deltarun.update.GitHubReleaseInfo
import com.luckydev.deltarun.update.InAppUpdateDownloader
import com.luckydev.deltarun.update.UpdateCheckError
import com.luckydev.deltarun.update.WhatsNewTracker
import java.io.File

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
    apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    onDownloadApk: (() -> Unit)? = null,
    onCancelDownload: (() -> Unit)? = null,
    onInstallApk: ((File) -> Unit)? = null,
    onOpenDownloadPage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val hasDirectApk = !release.apkDownloadUrl.isNullOrBlank() && onDownloadApk != null

    AlertDialog(
        onDismissRequest = {
            if (apkDownloadState !is ApkDownloadState.Downloading) onDismiss()
        },
        containerColor = colors.cardBackground,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .animateContentSize(animationSpec = spring())
            .testTag("update_available_dialog"),
        icon = {
            Surface(
                shape = CircleShape,
                color = colors.accent.copy(alpha = 0.14f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = stringResource(R.string.update_dialog_available_title),
                        tint = colors.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_dialog_available_title),
                    style = MaterialTheme.typography.titleLarge.copy(color = colors.primaryText)
                )
                // Side-by-side version pill comparison
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surfaceSubtle,
                        border = BorderStroke(0.5.dp, colors.hairline)
                    ) {
                        Text(
                            text = "v$currentVersion",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = SoraFontFamily,
                                color = colors.secondaryText
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.accent.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, colors.accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "v${release.displayVersion}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = SoraFontFamily,
                                color = colors.accent
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (release.isPreRelease) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = stringResource(R.string.update_dialog_prerelease_badge),
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.accent),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (release.apkSizeBytes > 0L) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.surfaceSubtle
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.update_hub_apk_size_format,
                                    InAppUpdateDownloader.formatBytes(release.apkSizeBytes)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.background,
                    border = BorderStroke(0.8.dp, colors.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp, max = 220.dp)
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

                when (apkDownloadState) {
                    is ApkDownloadState.Downloading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_download_progress"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val totalLabel = if (apkDownloadState.totalBytes > 0L) {
                                InAppUpdateDownloader.formatBytes(apkDownloadState.totalBytes)
                            } else {
                                "—"
                            }
                            Text(
                                text = stringResource(
                                    R.string.update_hub_downloading_progress,
                                    InAppUpdateDownloader.formatBytes(apkDownloadState.bytesDownloaded),
                                    totalLabel
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = SoraFontFamily,
                                    color = colors.primaryText
                                )
                            )
                            if (apkDownloadState.progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { apkDownloadState.progress },
                                    color = colors.accent,
                                    trackColor = colors.surfaceSubtle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = colors.accent,
                                    trackColor = colors.surfaceSubtle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                    is ApkDownloadState.Failed -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.danger.copy(alpha = 0.12f),
                            border = BorderStroke(0.5.dp, colors.danger.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = apkDownloadState.reason,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.danger),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is ApkDownloadState.ReadyToInstall -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.success.copy(alpha = 0.12f),
                            border = BorderStroke(0.5.dp, colors.success.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${apkDownloadState.fileName} (${InAppUpdateDownloader.formatBytes(apkDownloadState.sizeBytes)})",
                                style = MaterialTheme.typography.labelMedium.copy(color = colors.success),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    ApkDownloadState.Idle -> Unit
                }

                if (hasDirectApk && apkDownloadState !is ApkDownloadState.Downloading) {
                    OutlinedButton(
                        onClick = { onOpenDownloadPage(release.htmlUrl) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, colors.hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_open_download_button")
                    ) {
                        Text(
                            text = stringResource(R.string.update_hub_release_page_cta),
                            color = colors.secondaryText
                        )
                    }
                }
            }
        },
        confirmButton = {
            when {
                apkDownloadState is ApkDownloadState.Downloading -> {
                    Button(
                        onClick = { onCancelDownload?.invoke() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.surfaceSubtle,
                            contentColor = colors.primaryText
                        ),
                        modifier = Modifier.testTag("update_cancel_download_button")
                    ) {
                        Text(text = stringResource(R.string.update_hub_cancel_download))
                    }
                }
                apkDownloadState is ApkDownloadState.ReadyToInstall && onInstallApk != null -> {
                    Button(
                        onClick = { onInstallApk(apkDownloadState.apkFile) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.success,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("update_install_apk_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.update_hub_install_cta))
                    }
                }
                hasDirectApk -> {
                    Button(
                        onClick = { onDownloadApk?.invoke() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = primaryContentColor
                        ),
                        modifier = Modifier.testTag("update_download_apk_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.update_hub_download_cta))
                    }
                }
                else -> {
                    Button(
                        onClick = { onOpenDownloadPage(release.htmlUrl) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = primaryContentColor
                        ),
                        modifier = Modifier.testTag("update_open_download_button")
                    ) {
                        Text(text = stringResource(R.string.update_dialog_open_download))
                    }
                }
            }
        },
        dismissButton = {
            if (apkDownloadState !is ApkDownloadState.Downloading) {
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
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag(
            if (isError) "update_error_dialog" else "update_uptodate_dialog"
        ),
        icon = {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = title,
                tint = if (isError) colors.danger else colors.accent,
                modifier = Modifier.size(32.dp)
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
                Text(text = stringResource(R.string.update_dialog_ok))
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
        shape = RoundedCornerShape(24.dp),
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
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "v${entry.versionName}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SoraFontFamily,
                                    color = colors.accent
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        entry.highlights.forEach { bullet ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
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
                Text(text = stringResource(R.string.whats_new_dialog_cta))
            }
        }
    )
}
