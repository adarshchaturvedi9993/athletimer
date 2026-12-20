package com.luckydev.deltarun.ui.components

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
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
fun AdPrivacyOptionsDialog(
    initialPersonalizedAds: Boolean,
    onSaveConsent: (personalizedAds: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    var personalizedAds by remember(initialPersonalizedAds) {
        mutableStateOf(initialPersonalizedAds)
    }
    val insetFill = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ReferenceModalCard(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .testTag("ad_privacy_options_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ReferenceIconBadge(size = 42.dp) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = stringResource(R.string.ad_privacy_dialog_title),
                            tint = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.ad_privacy_dialog_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = if (colors.isDark) Color.White else colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    )
                }

                Text(
                    text = stringResource(R.string.ad_privacy_dialog_body),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.secondaryText,
                        lineHeight = 21.sp
                    )
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = insetFill,
                    border = BorderStroke(1.dp, insetBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { personalizedAds = !personalizedAds }
                        .testTag("ad_privacy_personalized_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ad_privacy_personalized_label),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (colors.isDark) Color.White else colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = personalizedAds,
                            onCheckedChange = { personalizedAds = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent,
                                checkedBorderColor = Color.Transparent,
                                uncheckedThumbColor = if (colors.isDark) Color(0xFFE7DCE0) else colors.secondaryText,
                                uncheckedTrackColor = if (colors.isDark) Color(0xFF4B2D36) else colors.divider,
                                uncheckedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.testTag("ad_privacy_personalized_switch")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReferenceSecondaryPillButton(
                        text = stringResource(R.string.ad_privacy_non_personalized_cta),
                        onClick = { onSaveConsent(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ad_privacy_non_personalized_button")
                    )
                    ReferencePrimaryPillButton(
                        text = stringResource(R.string.ad_privacy_save_consent_cta),
                        onClick = { onSaveConsent(personalizedAds) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ad_privacy_save_consent_button")
                    )
                }
            }
        }
    }
}
