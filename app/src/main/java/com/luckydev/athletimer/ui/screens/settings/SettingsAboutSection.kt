package com.luckydev.athletimer.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luckydev.athletimer.BuildConfig
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.legal.LegalDocumentType
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

@Composable
internal fun SettingsAboutSection(
    isPrivacyOptionsRequired: Boolean,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenPrivacyOptions: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    SettingsSection(title = stringResource(R.string.settings_section_about)) {
        AboutInfoRow(
            label = stringResource(R.string.about_version_label),
            value = stringResource(
                R.string.about_version_format,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        AboutInfoRow(label = stringResource(R.string.about_package_label), value = BuildConfig.APPLICATION_ID)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.about_designed_by),
            style = MaterialTheme.typography.titleMedium.copy(color = colors.secondaryAccent)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.about_privacy_statement),
            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
        )

        SettingsPrivacyControls(
            isPrivacyOptionsRequired = isPrivacyOptionsRequired,
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onOpenPrivacyOptions = onOpenPrivacyOptions
        )
    }
}

@Composable
internal fun SettingsLegalSection(
    onOpenDocument: (LegalDocumentType) -> Unit
) {
    val colors = LocalAthletimerColors.current
    SettingsSection(title = stringResource(R.string.legal_section_title)) {
        LegalRowItem(
            title = stringResource(R.string.legal_privacy_title),
            subtitle = stringResource(R.string.legal_privacy_row_desc),
            onClick = { onOpenDocument(LegalDocumentType.PRIVACY_POLICY) },
            testTag = "legal_privacy_policy_row"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))
        LegalRowItem(
            title = stringResource(R.string.legal_terms_title),
            subtitle = stringResource(R.string.legal_terms_row_desc),
            onClick = { onOpenDocument(LegalDocumentType.TERMS_OF_USE) },
            testTag = "legal_terms_row"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))
        LegalRowItem(
            title = stringResource(R.string.legal_health_title),
            subtitle = stringResource(R.string.legal_health_row_desc),
            onClick = { onOpenDocument(LegalDocumentType.HEALTH_DISCLAIMER) },
            testTag = "legal_health_disclaimer_row"
        )
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 8.dp))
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
    val colors = LocalAthletimerColors.current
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
    val colors = LocalAthletimerColors.current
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
