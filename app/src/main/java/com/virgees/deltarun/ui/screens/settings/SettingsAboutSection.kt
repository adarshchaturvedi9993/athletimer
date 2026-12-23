package com.virgees.deltarun.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.virgees.deltarun.BuildConfig
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.components.ReferenceAppIconBadge
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.legal.LegalConfig
import com.virgees.deltarun.ui.legal.LegalDocumentType
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.update.UpdateCheckResult

/**
 * Matches 22_settings.png ABOUT DELTARUN card:
 * App icon badge left, ABOUT DELTARUN title + VERSION X.Y.Z · APP_ID subtitle,
 * 2-button pill row (PRIVACY POLICY | PRIVACY OPTIONS),
 * with a clean expandable drawer for updates, feedback, crash logs, permissions, and legal docs.
 */
@Composable
internal fun SettingsAboutSection(
    isPrivacyOptionsRequired: Boolean,
    supportsSelfUpdateCheck: Boolean,
    autoCheckUpdates: Boolean,
    isCheckingUpdates: Boolean,
    crashReportCount: Int,
    @Suppress("UNUSED_PARAMETER") lastUpdateCheckEpochMs: Long = 0L,
    @Suppress("UNUSED_PARAMETER") lastUpdateStatus: UpdateCheckResult? = null,
    onCheckForUpdates: () -> Unit,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenCrashReports: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenPrivacyOptions: () -> Unit,
    onOpenPermissionsScreen: (() -> Unit)? = null,
    onOpenLegalDocument: ((LegalDocumentType) -> Unit)? = null
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val connectOpenError = stringResource(R.string.connect_open_error)
    var showMoreAbout by remember { mutableStateOf(false) }

    ReferenceModalCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMoreAbout = !showMoreAbout }
                    .testTag("settings_about_toggle")
            ) {
                ReferenceAppIconBadge(size = 44.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${stringResource(R.string.settings_section_about).uppercase()} ${stringResource(R.string.app_name).uppercase()}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 0.6.sp,
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "VERSION ${BuildConfig.VERSION_NAME} · ${BuildConfig.APPLICATION_ID.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp,
                            color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (showMoreAbout) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.settings_section_about),
                    tint = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }

            SettingsPrivacyControls(
                isPrivacyOptionsRequired = isPrivacyOptionsRequired,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenPrivacyOptions = onOpenPrivacyOptions
            )

            Text(
                text = stringResource(R.string.connect_section_heading),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                ),
                modifier = Modifier.padding(top = 2.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AboutConnectTile(
                        icon = Icons.Filled.Email,
                        label = stringResource(R.string.connect_email_label),
                        value = LegalConfig.LEGAL_CONTACT_EMAIL,
                        contentDescription = stringResource(R.string.legal_contact_email_cta),
                        onClick = { openSupportEmail(context, connectOpenError) },
                        testTag = "settings_email_button",
                        modifier = Modifier.weight(1f)
                    )
                    AboutConnectTile(
                        icon = Icons.Filled.Language,
                        label = stringResource(R.string.connect_website_label),
                        value = LegalConfig.OFFICIAL_WEBSITE_DISPLAY,
                        contentDescription = stringResource(R.string.website_profile_desc),
                        onClick = { openWebsite(context, connectOpenError) },
                        testTag = "settings_website_button",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AboutConnectTile(
                        icon = Icons.Filled.CameraAlt,
                        label = stringResource(R.string.connect_instagram_label),
                        value = LegalConfig.INSTAGRAM_HANDLE,
                        contentDescription = stringResource(R.string.instagram_profile_desc),
                        onClick = { openInstagramProfile(context, connectOpenError) },
                        testTag = "settings_instagram_button",
                        modifier = Modifier.weight(1f)
                    )
                    AboutConnectTile(
                        icon = Icons.Filled.AlternateEmail,
                        label = stringResource(R.string.connect_x_label),
                        value = LegalConfig.X_HANDLE,
                        contentDescription = stringResource(R.string.x_profile_desc),
                        onClick = { openXProfile(context, connectOpenError) },
                        testTag = "settings_x_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            AnimatedVisibility(
                visible = showMoreAbout,
                enter = fadeIn(tween(160)) + expandVertically(tween(200)),
                exit = fadeOut(tween(130)) + shrinkVertically(tween(160))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (supportsSelfUpdateCheck) {
                        AboutActionRow(
                            title = stringResource(R.string.update_check_row_title),
                            subtitle = if (isCheckingUpdates) {
                                stringResource(R.string.update_checking_status)
                            } else {
                                stringResource(R.string.update_check_row_desc)
                            },
                            isLoading = isCheckingUpdates,
                            onClick = { if (!isCheckingUpdates) onCheckForUpdates() },
                            testTag = "check_updates_row"
                        )
                        SettingsToggleRow(
                            title = stringResource(R.string.update_auto_check_title),
                            checked = autoCheckUpdates,
                            onCheckedChange = onToggleAutoCheckUpdates,
                            testTag = "auto_check_updates_switch"
                        )
                    }
                    AboutActionRow(
                        title = stringResource(R.string.whats_new_row_title),
                        subtitle = stringResource(R.string.whats_new_row_desc, BuildConfig.VERSION_NAME),
                        isLoading = false,
                        onClick = onOpenWhatsNew,
                        testTag = "whats_new_row"
                    )
                    AboutActionRow(
                        title = stringResource(R.string.feedback_row_title),
                        subtitle = stringResource(R.string.feedback_row_desc_email, LegalConfig.LEGAL_CONTACT_EMAIL),
                        isLoading = false,
                        onClick = onOpenFeedback,
                        testTag = "send_feedback_row"
                    )
                    AboutActionRow(
                        title = stringResource(R.string.crash_reports_row_title),
                        subtitle = if (crashReportCount == 0) {
                            stringResource(R.string.crash_reports_row_empty)
                        } else {
                            stringResource(R.string.crash_reports_row_count_format, crashReportCount)
                        },
                        isLoading = false,
                        onClick = onOpenCrashReports,
                        testTag = "crash_reports_row"
                    )
                    if (onOpenPermissionsScreen != null) {
                        AboutActionRow(
                            title = stringResource(R.string.settings_permissions_row_title),
                            subtitle = stringResource(R.string.permissions_screen_subtitle),
                            isLoading = false,
                            onClick = onOpenPermissionsScreen,
                            testTag = "settings_open_permissions_row"
                        )
                    }
                    if (onOpenLegalDocument != null) {
                        AboutActionRow(
                            title = stringResource(R.string.legal_terms_title),
                            subtitle = stringResource(R.string.legal_terms_row_desc),
                            isLoading = false,
                            onClick = { onOpenLegalDocument(LegalDocumentType.TERMS_OF_USE) },
                            testTag = "legal_terms_row"
                        )
                        AboutActionRow(
                            title = stringResource(R.string.legal_health_title),
                            subtitle = stringResource(R.string.legal_health_row_desc),
                            isLoading = false,
                            onClick = { onOpenLegalDocument(LegalDocumentType.HEALTH_DISCLAIMER) },
                            testTag = "legal_health_disclaimer_row"
                        )
                        AboutActionRow(
                            title = stringResource(R.string.legal_licenses_title),
                            subtitle = stringResource(R.string.legal_licenses_row_desc),
                            isLoading = false,
                            onClick = { onOpenLegalDocument(LegalDocumentType.OPEN_SOURCE_LICENSES) },
                            testTag = "legal_licenses_row"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutConnectTile(
    icon: ImageVector,
    label: String,
    value: String,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val fillColor = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceInsetFillDark else colors.surfaceSubtle
    val borderColor = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceInsetBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val iconTint = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceRoseAccent else colors.accent

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = fillColor,
        border = BorderStroke(0.85.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.6.sp,
                        color = mutedColor
                    ),
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 0.1.sp,
                        color = titleColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    title: String,
    subtitle: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = colors.primaryText
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isLoading) {
            CircularProgressIndicator(
                color = colors.accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = title,
                tint = colors.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
