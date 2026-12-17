package com.luckydev.deltarun.ui.screens.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.BuildConfig
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.components.DeltaRunMark
import com.luckydev.deltarun.ui.legal.LegalConfig
import com.luckydev.deltarun.ui.legal.LegalDocumentType
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun SettingsAboutSection(
    isPrivacyOptionsRequired: Boolean,
    supportsSelfUpdateCheck: Boolean,
    autoCheckUpdates: Boolean,
    isCheckingUpdates: Boolean,
    crashReportCount: Int,
    onCheckForUpdates: () -> Unit,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenCrashReports: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenPrivacyOptions: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val connectOpenError = stringResource(R.string.connect_open_error)
    SettingsSection(title = stringResource(R.string.settings_section_about)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                DeltaRunMark(
                    accentColor = colors.accent,
                    secondaryColor = colors.secondaryAccent,
                    modifier = Modifier.size(44.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 22.sp,
                            letterSpacing = 1.8.sp,
                            color = colors.primaryText
                        )
                    )
                    Text(
                        text = stringResource(R.string.about_designed_by),
                        style = MaterialTheme.typography.labelLarge.copy(color = colors.secondaryAccent)
                    )
                }
            }
            Surface(
                color = colors.surfaceSubtle,
                shape = CircleShape,
                border = BorderStroke(0.5.dp, colors.hairline)
            ) {
                IconButton(
                    onClick = { openInstagramProfile(context, connectOpenError) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_instagram_button")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_instagram_logo),
                        contentDescription = stringResource(R.string.instagram_profile_desc),
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        AboutInfoRow(
            label = stringResource(R.string.about_version_label),
            value = stringResource(
                R.string.about_version_format,
                BuildConfig.VERSION_NAME
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        AboutInfoRow(label = stringResource(R.string.about_package_label), value = BuildConfig.APPLICATION_ID)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.about_privacy_statement),
            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
        )

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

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

            HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 8.dp))

            SettingsToggleRow(
                title = stringResource(R.string.update_auto_check_title),
                subtitle = stringResource(R.string.update_auto_check_desc),
                checked = autoCheckUpdates,
                onCheckedChange = onToggleAutoCheckUpdates,
                testTag = "auto_check_updates_switch"
            )

            HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 8.dp))
        }

        AboutActionRow(
            title = stringResource(R.string.whats_new_row_title),
            subtitle = stringResource(R.string.whats_new_row_desc, BuildConfig.VERSION_NAME),
            isLoading = false,
            onClick = onOpenWhatsNew,
            testTag = "whats_new_row"
        )

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 8.dp))

        AboutActionRow(
            title = stringResource(R.string.feedback_row_title),
            subtitle = stringResource(R.string.feedback_row_desc_email, LegalConfig.LEGAL_CONTACT_EMAIL),
            isLoading = false,
            onClick = onOpenFeedback,
            testTag = "send_feedback_row"
        )

        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 8.dp))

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

        SettingsPrivacyControls(
            isPrivacyOptionsRequired = isPrivacyOptionsRequired,
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onOpenPrivacyOptions = onOpenPrivacyOptions
        )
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
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )
        }
        if (isLoading) {
            CircularProgressIndicator(
                color = colors.accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = title,
                tint = colors.secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun SettingsLegalSection(
    onOpenDocument: (LegalDocumentType) -> Unit
) {
    val colors = LocalDeltaRunColors.current
    SettingsSection(title = stringResource(R.string.legal_section_title)) {
        LegalRowItem(
            title = stringResource(R.string.legal_privacy_title),
            subtitle = stringResource(R.string.legal_privacy_row_desc),
            onClick = { onOpenDocument(LegalDocumentType.PRIVACY_POLICY) },
            testTag = "legal_privacy_policy_row"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 8.dp))
        LegalRowItem(
            title = stringResource(R.string.legal_terms_title),
            subtitle = stringResource(R.string.legal_terms_row_desc),
            onClick = { onOpenDocument(LegalDocumentType.TERMS_OF_USE) },
            testTag = "legal_terms_row"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 8.dp))
        LegalRowItem(
            title = stringResource(R.string.legal_health_title),
            subtitle = stringResource(R.string.legal_health_row_desc),
            onClick = { onOpenDocument(LegalDocumentType.HEALTH_DISCLAIMER) },
            testTag = "legal_health_disclaimer_row"
        )
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 8.dp))
        LegalRowItem(
            title = stringResource(R.string.legal_licenses_title),
            subtitle = stringResource(R.string.legal_licenses_row_desc),
            onClick = { onOpenDocument(LegalDocumentType.OPEN_SOURCE_LICENSES) },
            testTag = "legal_licenses_row"
        )
    }
}

@Composable
private fun LegalRowItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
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
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = title,
            tint = colors.secondaryText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(color = colors.primaryText)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = colors.secondaryText,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
