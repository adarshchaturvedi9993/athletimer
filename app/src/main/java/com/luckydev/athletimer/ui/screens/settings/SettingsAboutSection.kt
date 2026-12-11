package com.luckydev.athletimer.ui.screens.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luckydev.athletimer.BuildConfig
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.theme.InstagramGrad1
import com.luckydev.athletimer.ui.theme.InstagramGrad2
import com.luckydev.athletimer.ui.theme.InstagramGrad3
import com.luckydev.athletimer.ui.theme.InstagramGrad4
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.WhatsAppGradEnd
import com.luckydev.athletimer.ui.theme.WhatsAppGradStart

@Composable
internal fun SettingsConnectSection() {
    val colors = LocalAthletimerColors.current
    val context = LocalContext.current
    val openErrorMessage = stringResource(R.string.connect_open_error)

    SettingsSection(title = stringResource(R.string.settings_section_connect)) {
        ConnectLinkRow(
            title = stringResource(R.string.connect_instagram_label),
            subtitle = stringResource(R.string.connect_instagram_handle),
            iconRes = R.drawable.ic_instagram_logo,
            badgeBrush = Brush.linearGradient(
                colors = listOf(
                    InstagramGrad1,
                    InstagramGrad2,
                    InstagramGrad3,
                    InstagramGrad4
                )
            ),
            onClick = {
                openExternalLink(
                    context = context,
                    url = "https://www.instagram.com/adarshchaturvedi9_/",
                    fallbackError = openErrorMessage
                )
            },
            testTag = "connect_instagram_button"
        )

        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

        ConnectLinkRow(
            title = stringResource(R.string.connect_whatsapp_label),
            subtitle = stringResource(R.string.connect_whatsapp_handle),
            iconRes = R.drawable.ic_whatsapp_logo,
            badgeBrush = Brush.linearGradient(
                colors = listOf(
                    WhatsAppGradStart,
                    WhatsAppGradEnd
                )
            ),
            onClick = {
                openExternalLink(
                    context = context,
                    url = "https://wa.me/919993510672",
                    fallbackError = openErrorMessage
                )
            },
            testTag = "connect_whatsapp_button"
        )
    }
}

@Composable
internal fun SettingsAboutSection(
    isPrivacyOptionsRequired: Boolean,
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
            onOpenPrivacyOptions = onOpenPrivacyOptions
        )
    }
}

@Composable
private fun ConnectLinkRow(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    badgeBrush: Brush,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalAthletimerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBrush),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryAccent),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = title,
            tint = colors.secondaryText,
            modifier = Modifier.size(18.dp)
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
