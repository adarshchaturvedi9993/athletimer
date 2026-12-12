package com.luckydev.athletimer.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.ShowChart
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
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter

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
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val summary = remember(sessions, best100m, best200m, best400m) {
        AthleteAnalyticsCalculator.compute(sessions, best100m, best200m, best400m)
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_split_insights_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = if (proInsightsUnlocked) 1.5.dp else 1.dp,
            color = if (proInsightsUnlocked) colors.accent.copy(alpha = 0.6f) else colors.divider
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = if (proInsightsUnlocked) 0.11f else 0.06f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (proInsightsUnlocked) Icons.Filled.Verified else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.analytics_studio_title),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.secondaryAccent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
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
                                color = colors.secondaryText,
                                fontSize = 10.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (proInsightsUnlocked && hasSessions) {
                    OutlinedButton(
                        onClick = onExportCsvClick,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.reward_export_share_cta),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else if (!proInsightsUnlocked) {
                    val statusLabel = when {
                        !isNetworkConnected -> stringResource(R.string.ad_status_offline)
                        rewardedAdStatus == AdLoadStatus.READY -> stringResource(R.string.ad_status_ready)
                        rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                        rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                        else -> stringResource(R.string.ad_status_loading)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (rewardedAdStatus == AdLoadStatus.READY && isNetworkConnected) {
                            colors.accent.copy(alpha = 0.16f)
                        } else {
                            colors.background
                        },
                        border = BorderStroke(1.dp, colors.divider)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (rewardedAdStatus == AdLoadStatus.READY && isNetworkConnected) {
                                    if (colors.isDark) colors.accent else colors.primaryText
                                } else {
                                    colors.secondaryText
                                },
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                        icon = Icons.Filled.ShowChart,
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
                Button(
                    onClick = onUnlockClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_pro_insights_button")
                ) {
                    if (rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected) {
                        CircularProgressIndicator(
                            color = primaryContentColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayCircleFilled,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = ctaLabel,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                // Unlocked 3-Tab Pro Analytics Studio
                val tabs = listOf(
                    stringResource(R.string.pro_tab_overview),
                    stringResource(R.string.pro_tab_predictor),
                    stringResource(R.string.pro_tab_splits)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.background)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, title ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) colors.accent else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = when {
                                        active && colors.isDark -> colors.background
                                        active -> Color.White
                                        else -> colors.secondaryText
                                    },
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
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
