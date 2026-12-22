package com.virgees.deltarun.ui.components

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.BuildConfig
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.update.ApkDownloadState
import com.virgees.deltarun.update.GitHubReleaseInfo
import com.virgees.deltarun.update.InAppUpdateDownloader
import com.virgees.deltarun.update.UpdateCheckError
import com.virgees.deltarun.update.WhatsNewTracker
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
    val hasDirectApk = !release.apkDownloadUrl.isNullOrBlank() && onDownloadApk != null
    val titleColor = if (colors.isDark) Color.White else colors.primaryText
    val emeraldTint = if (colors.isDark) ReferenceEmeraldBright else colors.success
    val notes = release.releaseNotesPlainText.ifBlank {
        stringResource(R.string.update_dialog_notes_empty)
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = {
            if (apkDownloadState !is ApkDownloadState.Downloading) onDismiss()
        },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ReferenceModalCard(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .animateContentSize(animationSpec = spring())
                .testTag("update_available_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ReferenceIconBadge(size = 44.dp) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(R.drawable.deltarun_brand_logo_round),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.update_dialog_ref_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = titleColor,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.update_dialog_version_ready_format,
                                    release.displayVersion
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = SoraFontFamily,
                                    color = emeraldTint,
                                    letterSpacing = 0.6.sp
                                )
                            )
                            if (release.isPreRelease) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.accent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.update_dialog_prerelease_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(color = colors.accent),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.secondaryText,
                            lineHeight = 21.sp
                        )
                    )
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
                                    color = titleColor
                                )
                            )
                            if (apkDownloadState.progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { apkDownloadState.progress },
                                    color = emeraldTint,
                                    trackColor = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = emeraldTint,
                                    trackColor = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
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
                            shape = RoundedCornerShape(12.dp),
                            color = colors.danger.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, colors.danger.copy(alpha = 0.4f)),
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
                            shape = RoundedCornerShape(12.dp),
                            color = emeraldTint.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, emeraldTint.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${apkDownloadState.fileName} (${InAppUpdateDownloader.formatBytes(apkDownloadState.sizeBytes)})",
                                style = MaterialTheme.typography.labelMedium.copy(color = emeraldTint),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    ApkDownloadState.Idle -> Unit
                }

                when {
                    apkDownloadState is ApkDownloadState.Downloading -> {
                        ReferenceSecondaryPillButton(
                            text = stringResource(R.string.update_hub_cancel_download),
                            onClick = { onCancelDownload?.invoke() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_cancel_download_button")
                        )
                    }
                    apkDownloadState is ApkDownloadState.ReadyToInstall && onInstallApk != null -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ReferenceSecondaryPillButton(
                                text = stringResource(R.string.update_dialog_later),
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("update_later_button")
                            )
                            ReferencePrimaryPillButton(
                                text = stringResource(R.string.update_hub_install_cta),
                                onClick = { onInstallApk(apkDownloadState.apkFile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("update_install_apk_button")
                            )
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ReferenceSecondaryPillButton(
                                text = stringResource(R.string.update_dialog_later),
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("update_later_button")
                            )
                            ReferencePrimaryPillButton(
                                text = stringResource(R.string.update_dialog_update_now_cta),
                                onClick = {
                                    if (hasDirectApk) {
                                        onDownloadApk?.invoke()
                                    } else {
                                        onOpenDownloadPage(release.htmlUrl)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(
                                        if (hasDirectApk) "update_download_apk_button" else "update_open_download_button"
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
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

    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val statusTint = if (isError) {
        if (colors.isDark) ReferenceDangerRed else colors.danger
    } else {
        if (colors.isDark) ReferenceEmeraldBright else colors.success
    }
    val statusBg = if (isError) {
        if (colors.isDark) ReferenceDangerBgDark else colors.danger.copy(alpha = 0.14f)
    } else {
        if (colors.isDark) ReferenceEmeraldBgDark else colors.success.copy(alpha = 0.14f)
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ReferenceModalCard(
            borderColor = statusTint.copy(alpha = 0.6f),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .testTag(if (isError) "update_error_dialog" else "update_uptodate_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ReferenceIconBadge(
                        size = 42.dp,
                        tintBackground = statusBg,
                        tintBorder = statusTint.copy(alpha = 0.6f)
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = title,
                            tint = statusTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = bodyColor,
                        lineHeight = 21.sp
                    )
                )
                ReferencePrimaryPillButton(
                    text = stringResource(R.string.update_dialog_ok),
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_status_ok_button")
                )
            }
        }
    }
}

@Composable
fun WhatsNewDialog(
    minVersionCodeExclusive: Int? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val badgeAccent = if (colors.isDark) ReferenceRoseAccent else colors.accent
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

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ReferenceModalCard(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .testTag("whats_new_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ReferenceIconBadge(
                        size = 42.dp,
                        tintBackground = if (colors.isDark) ReferenceBadgeBgDark else colors.accent.copy(alpha = 0.14f),
                        tintBorder = if (colors.isDark) ReferenceBadgeBorderDark else colors.accent.copy(alpha = 0.4f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = dialogTitle,
                            tint = badgeAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = dialogTitle.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    entries.forEach { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = if (colors.isDark) ReferenceAmberBgDark else colors.accent.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    0.75.dp,
                                    (if (colors.isDark) ReferenceAmber else colors.accent).copy(alpha = 0.5f)
                                )
                            ) {
                                Text(
                                    text = "v${entry.versionName}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SoraFontFamily,
                                        color = if (colors.isDark) ReferenceAmber else colors.accent,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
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
                                            .background(badgeAccent)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = bodyColor,
                                            lineHeight = 20.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                ReferencePrimaryPillButton(
                    text = stringResource(R.string.whats_new_dialog_cta),
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("whats_new_dismiss_button")
                )
            }
        }
    }
}
