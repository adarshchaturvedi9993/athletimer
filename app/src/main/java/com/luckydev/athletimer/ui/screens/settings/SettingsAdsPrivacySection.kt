package com.luckydev.athletimer.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.ads.AdsUiState
import com.luckydev.athletimer.config.FeatureFlags
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

// TODO: Replace with your hosted Privacy Policy URL before publishing
const val PRIVACY_POLICY_URL = "https://example.com/athletimer/privacy-policy"

@Composable
internal fun SettingsAdsRewardsSection(
    isFocusModeActive: Boolean,
    remainingFocusMinutes: Int,
    proInsightsUnlocked: Boolean,
    adsUiState: AdsUiState,
    onActivateFocusMode: () -> Unit,
    onUnlockOrExportCsv: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    SettingsSection(title = stringResource(R.string.settings_section_rewards)) {
        if (!adsUiState.isNetworkConnected) {
            Surface(
                color = colors.background,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("ads_offline_banner")
            ) {
                Text(
                    text = stringResource(R.string.ads_offline_notice),
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        if (FeatureFlags.enableRewardedInterstitialAds) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize(),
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
                        text = stringResource(R.string.reward_focus_title),
                        style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                    )
                    Text(
                        text = if (isFocusModeActive) {
                            stringResource(R.string.reward_focus_active_desc, remainingFocusMinutes.coerceAtLeast(1))
                        } else {
                            stringResource(R.string.reward_focus_desc)
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                    )
                }

                if (isFocusModeActive) {
                    Surface(
                        color = colors.accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = stringResource(R.string.reward_focus_active_badge),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (colors.isDark) colors.accent else colors.primaryText,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    val focusCtaText = when {
                        !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
                        adsUiState.rewardedInterstitialStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                        adsUiState.rewardedInterstitialStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                        else -> stringResource(R.string.reward_focus_cta)
                    }
                    OutlinedButton(
                        onClick = onActivateFocusMode,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("activate_focus_mode_button")
                    ) {
                        Text(
                            text = focusCtaText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize(),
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
                    text = stringResource(R.string.reward_export_title),
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                )
                Text(
                    text = if (proInsightsUnlocked) {
                        stringResource(R.string.reward_export_unlocked_desc)
                    } else {
                        stringResource(R.string.reward_export_desc)
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )
            }

            val exportCtaText = when {
                proInsightsUnlocked -> stringResource(R.string.reward_export_share_cta)
                !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
                adsUiState.rewardedStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                adsUiState.rewardedStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                else -> stringResource(R.string.reward_export_cta)
            }
            OutlinedButton(
                onClick = onUnlockOrExportCsv,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                modifier = Modifier.testTag("settings_export_csv_button")
            ) {
                Text(
                    text = exportCtaText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
internal fun SettingsPrivacyControls(
    isPrivacyOptionsRequired: Boolean,
    onOpenPrivacyOptions: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val context = LocalContext.current
    val openErrorMessage = stringResource(R.string.connect_open_error)

    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                openExternalLink(
                    context = context,
                    url = PRIVACY_POLICY_URL,
                    fallbackError = openErrorMessage
                )
            }
            .padding(vertical = 6.dp)
            .testTag("privacy_policy_button"),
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
                text = stringResource(R.string.settings_privacy_policy),
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Text(
                text = stringResource(R.string.settings_privacy_policy_desc),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = stringResource(R.string.settings_privacy_policy),
            tint = colors.secondaryText,
            modifier = Modifier.size(18.dp)
        )
    }

    if (isPrivacyOptionsRequired) {
        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenPrivacyOptions)
                .padding(vertical = 6.dp)
                .testTag("privacy_options_button"),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_privacy_options),
                style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
            )
            Text(
                text = stringResource(R.string.settings_privacy_options_desc),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )
        }
    }
}
