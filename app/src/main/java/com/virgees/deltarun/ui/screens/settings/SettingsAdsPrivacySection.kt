package com.virgees.deltarun.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.ads.AdsUiState
import com.virgees.deltarun.config.LocalFeatureFlagsProvider
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberPillButton
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceEmeraldInk
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferenceSecondaryBtnDark
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily

/**
 * Matches 22_settings.png PRO TOOLS & FOCUS MODE card:
 * Amber-bordered card, solid amber eyebrow pill, subtitle left, solid amber ACTIVATE CTA right,
 * and a read-only live rewarded-ad status strip (READY / LOADING / UNAVAIL / OFFLINE) driven by real adsUiState.
 */
@Composable
internal fun SettingsAdsRewardsSection(
    isFocusModeActive: Boolean,
    remainingFocusMinutes: Int,
    @Suppress("UNUSED_PARAMETER") proInsightsUnlocked: Boolean,
    adsUiState: AdsUiState,
    onActivateFocusMode: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onUnlockOrExportCsv: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val effectiveRewardedStatus = adsUiState.effectiveRewardedStatus()
    val isRewardedLoading = adsUiState.isNetworkConnected && effectiveRewardedStatus == AdLoadStatus.LOADING
    val featureFlags = LocalFeatureFlagsProvider.current
    val amberBorder = if (colors.isDark) ReferenceAmber.copy(alpha = 0.8f) else colors.warning

    if (!featureFlags.enableRewardedAds && !featureFlags.enableRewardedInterstitialAds) return

    ReferenceModalCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        borderColor = amberBorder,
        borderWidth = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = ReferenceAmberSolid,
                        shape = CircleShape
                    ) {
                        Text(
                            text = stringResource(R.string.settings_section_rewards).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = ReferenceAmberInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.7.sp
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = if (isFocusModeActive) {
                            stringResource(
                                R.string.reward_focus_active_desc,
                                remainingFocusMinutes.coerceAtLeast(1)
                            ).uppercase()
                        } else {
                            stringResource(R.string.reward_focus_desc).uppercase()
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.5.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isFocusModeActive) {
                    Surface(
                        color = ReferenceEmeraldBright,
                        shape = CircleShape
                    ) {
                        Text(
                            text = stringResource(R.string.reward_focus_active_badge).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = ReferenceEmeraldInk,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    val focusCtaText = when {
                        !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
                        effectiveRewardedStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                        effectiveRewardedStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                        else -> stringResource(R.string.reward_focus_cta)
                    }
                    ReferenceAmberPillButton(
                        text = focusCtaText,
                        isLoading = isRewardedLoading,
                        onClick = onActivateFocusMode,
                        modifier = Modifier.testTag("activate_focus_mode_button")
                    )
                }
            }

            // Read-only live rewarded-ad status strip matching 22_settings.png
            val activeStatusKey = when {
                !adsUiState.isNetworkConnected -> "OFFLINE"
                effectiveRewardedStatus == AdLoadStatus.READY ||
                    effectiveRewardedStatus == AdLoadStatus.SHOWING -> "READY"
                effectiveRewardedStatus == AdLoadStatus.LOADING -> "LOADING"
                else -> "UNAVAIL"
            }
            val activeStatusSemanticText = when {
                !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
                effectiveRewardedStatus == AdLoadStatus.READY ||
                    effectiveRewardedStatus == AdLoadStatus.SHOWING -> stringResource(R.string.ad_status_ready)
                effectiveRewardedStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                else -> stringResource(R.string.ad_status_unavailable)
            }
            Surface(
                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                shape = CircleShape,
                border = BorderStroke(
                    1.dp,
                    if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {
                        testTag = "focus_mode_ad_status"
                        contentDescription = activeStatusSemanticText
                        text = AnnotatedString(activeStatusSemanticText)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("READY", "LOADING", "UNAVAIL", "OFFLINE").forEach { statusLabel ->
                        val isActive = statusLabel == activeStatusKey
                        Surface(
                            color = when {
                                isActive && statusLabel == "READY" -> ReferenceEmeraldBright
                                isActive && statusLabel == "LOADING" -> ReferenceAmberSolid
                                isActive -> if (colors.isDark) ReferenceSecondaryBtnDark else colors.accent.copy(alpha = 0.16f)
                                else -> Color.Transparent
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp,
                                        color = when {
                                            isActive && statusLabel == "READY" -> ReferenceEmeraldInk
                                            isActive && statusLabel == "LOADING" -> ReferenceAmberInk
                                            isActive && colors.isDark -> Color(0xFFF6ECE8)
                                            isActive -> colors.primaryText
                                            colors.isDark -> ReferenceBodyMutedDark
                                            else -> colors.secondaryText
                                        }
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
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

    Spacer(modifier = Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onOpenPrivacyPolicy,
            shape = CircleShape,
            color = if (colors.isDark) ReferenceSecondaryBtnDark else colors.surfaceSubtle,
            border = BorderStroke(
                1.dp,
                if (colors.isDark) ReferenceSecondaryBtnBorderDark else colors.hairline
            ),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("privacy_policy_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_privacy_policy).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    maxLines = 1
                )
            }
        }

        Surface(
            onClick = if (isPrivacyOptionsRequired) onOpenPrivacyOptions else onOpenPrivacyPolicy,
            shape = CircleShape,
            color = if (colors.isDark) ReferenceSecondaryBtnDark else colors.surfaceSubtle,
            border = BorderStroke(
                1.dp,
                if (colors.isDark) ReferenceSecondaryBtnBorderDark else colors.hairline
            ),
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("privacy_options_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_privacy_options).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
