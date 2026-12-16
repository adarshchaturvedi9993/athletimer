package com.luckydev.deltarun.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ads.AdsUiState
import com.luckydev.deltarun.config.LocalFeatureFlagsProvider
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun SettingsAdsRewardsSection(
    isFocusModeActive: Boolean,
    remainingFocusMinutes: Int,
    proInsightsUnlocked: Boolean,
    adsUiState: AdsUiState,
    onActivateFocusMode: () -> Unit,
    onUnlockOrExportCsv: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val effectiveRewardedStatus = adsUiState.effectiveRewardedStatus()
    val isRewardedLoading = adsUiState.isNetworkConnected && effectiveRewardedStatus == AdLoadStatus.LOADING
    val featureFlags = LocalFeatureFlagsProvider.current
    SettingsSection(title = stringResource(R.string.settings_section_rewards)) {
        if (!adsUiState.isNetworkConnected) {
            Surface(
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("ads_offline_banner")
            ) {
                Text(
                    text = stringResource(R.string.ads_offline_notice),
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }

        if (featureFlags.enableRewardedAds || featureFlags.enableRewardedInterstitialAds) {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reward_focus_title),
                            style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isFocusModeActive) {
                            val statusText = when {
                                !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
                                effectiveRewardedStatus == AdLoadStatus.READY ||
                                    effectiveRewardedStatus == AdLoadStatus.SHOWING -> stringResource(R.string.ad_status_ready)
                                effectiveRewardedStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                                else -> stringResource(R.string.ad_status_unavailable)
                            }
                            Surface(
                                color = colors.surfaceSubtle,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (adsUiState.isNetworkConnected && effectiveRewardedStatus == AdLoadStatus.READY) {
                                            colors.accent
                                        } else {
                                            colors.secondaryText
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .testTag("focus_mode_ad_status")
                                )
                            }
                        }
                    }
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
                        color = colors.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reward_focus_active_badge),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (colors.isDark) colors.accent else colors.primaryText,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    val focusCtaText = when {
                        !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
                        effectiveRewardedStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                        effectiveRewardedStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                        else -> stringResource(R.string.reward_focus_cta)
                    }
                    OutlinedButton(
                        onClick = onActivateFocusMode,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.5.dp, colors.accent.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("activate_focus_mode_button")
                    ) {
                        if (isRewardedLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = colors.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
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

            HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))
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
                effectiveRewardedStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                effectiveRewardedStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                else -> stringResource(R.string.reward_export_cta)
            }
            OutlinedButton(
                onClick = onUnlockOrExportCsv,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, colors.accent.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("settings_export_csv_button")
            ) {
                if (!proInsightsUnlocked && isRewardedLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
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
    onOpenPrivacyPolicy: () -> Unit,
    onOpenPrivacyOptions: () -> Unit
) {
    val colors = LocalDeltaRunColors.current

    HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenPrivacyPolicy)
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
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(R.string.settings_privacy_policy),
            tint = colors.secondaryText,
            modifier = Modifier.size(20.dp)
        )
    }

    if (isPrivacyOptionsRequired) {
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline, modifier = Modifier.padding(vertical = 10.dp))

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
