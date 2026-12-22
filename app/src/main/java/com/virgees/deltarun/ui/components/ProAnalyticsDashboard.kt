package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.TimeFormatter

@Composable
fun ProAnalyticsCard(
    proInsightsUnlocked: Boolean,
    sessions: List<StopwatchSession>,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    hasSessions: Boolean,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onUnlockClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val summary = remember(sessions, best100m, best200m, best400m) {
        AthleteAnalyticsCalculator.compute(sessions, best100m, best200m, best400m)
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_split_insights_card"),
        shape = RoundedCornerShape(24.dp),
        borderColor = if (proInsightsUnlocked) {
            if (colors.isDark) ReferencePrimaryBtnBorderDark.copy(alpha = 0.5f) else colors.accent.copy(alpha = 0.5f)
        } else {
            (if (colors.isDark) ReferenceAmber else colors.warning).copy(alpha = 0.55f)
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ReferenceIconBadge(size = 36.dp) {
                        Icon(
                            imageVector = if (proInsightsUnlocked) Icons.Filled.Verified else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (proInsightsUnlocked) {
                                if (colors.isDark) ReferenceEmeraldBright else colors.success
                            } else {
                                if (colors.isDark) ReferenceAmber else colors.warning
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.analytics_studio_title).uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                                color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (proInsightsUnlocked) {
                                stringResource(
                                    R.string.pro_subtitle_analyzed_format,
                                    summary.fitnessTier,
                                    summary.totalSessions
                                )
                            } else {
                                stringResource(R.string.pro_subtitle_locked)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                                fontSize = 10.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (proInsightsUnlocked && hasSessions) {
                    Surface(
                        onClick = onExportCsvClick,
                        shape = CircleShape,
                        color = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle,
                        border = BorderStroke(1.dp, if (colors.isDark) ReferenceBadgeBorderDark else colors.accent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("export_csv_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.reward_export_share_cta).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                                    letterSpacing = 0.5.sp,
                                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                } else if (!proInsightsUnlocked) {
                    val statusLabel = when {
                        !isNetworkConnected -> stringResource(R.string.ad_status_offline)
                        rewardedAdStatus == AdLoadStatus.READY -> stringResource(R.string.ad_status_ready)
                        rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                        rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                        else -> stringResource(R.string.ad_status_loading)
                    }
                    val adReady = rewardedAdStatus == AdLoadStatus.READY && isNetworkConnected
                    Surface(
                        shape = CircleShape,
                        color = if (adReady) {
                            if (colors.isDark) ReferenceAmberBgDark else ReferenceAmber.copy(alpha = 0.16f)
                        } else {
                            if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
                        },
                        border = BorderStroke(
                            0.8.dp,
                            if (adReady) ReferenceAmber.copy(alpha = 0.55f) else if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                        )
                    ) {
                        Text(
                            text = statusLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                                letterSpacing = 0.5.sp,
                                color = if (adReady) {
                                    if (colors.isDark) ReferenceAmber else colors.primaryText
                                } else {
                                    if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (!proInsightsUnlocked) {
                // High-value Teaser Preview so users want to watch the rewarded ad to unlock it
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LockedTeaserTile(
                        icon = Icons.Filled.Speed,
                        label = stringResource(R.string.pro_label_consistency),
                        maskedValue = if (hasSessions) {
                            stringResource(R.string.percent_format, summary.consistencyScore)
                        } else {
                            stringResource(R.string.pro_empty_percent)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    LockedTeaserTile(
                        icon = Icons.AutoMirrored.Filled.ShowChart,
                        label = stringResource(R.string.pro_label_5k_predict),
                        maskedValue = summary.racePredictions.lastOrNull()?.let {
                            TimeFormatter.formatDurationCompact(it.predictedMs)
                        } ?: stringResource(R.string.empty_pace_placeholder),
                        modifier = Modifier.weight(1f)
                    )
                    LockedTeaserTile(
                        icon = Icons.Filled.Bolt,
                        label = stringResource(R.string.pro_label_peak_speed),
                        maskedValue = if (summary.peakSpeedKmh > 0f) {
                            TimeFormatter.formatSpeedKmh(summary.peakSpeedKmh)
                        } else {
                            stringResource(R.string.pro_empty_speed_kmh)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = stringResource(R.string.analytics_studio_locked_desc),
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                )

                val ctaLabel = when {
                    !isNetworkConnected -> stringResource(R.string.ad_status_offline)
                    rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                    rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                    else -> stringResource(R.string.analytics_studio_unlock_cta)
                }
                ReferenceAmberPillButton(
                    text = ctaLabel,
                    leadingIcon = if (rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected) null else Icons.Filled.PlayCircleFilled,
                    onClick = onUnlockClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlock_pro_insights_button")
                )
            } else {
                val tabs = listOf(
                    stringResource(R.string.pro_tab_overview),
                    stringResource(R.string.pro_tab_predictor),
                    stringResource(R.string.pro_tab_splits)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, title ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable { selectedTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                                    color = if (active) Color.White else if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                )
                            )
                        }
                    }
                }

                if (!hasSessions) {
                    Text(
                        text = stringResource(R.string.pro_overview_empty),
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                    )
                } else {
                    when (selectedTab) {
                        0 -> AnalyticsOverviewTab(summary = summary)
                        1 -> AnalyticsPredictorTab(summary = summary)
                        else -> AnalyticsSplitsTab(summary = summary)
                    }
                }
            }
        }
    }
}
