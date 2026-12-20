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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ads.AdsUiState
import com.luckydev.deltarun.config.LocalFeatureFlagsProvider
import com.luckydev.deltarun.ui.theme.EmeraldBadge
import com.luckydev.deltarun.ui.theme.EmeraldBadgeDarkText
import com.luckydev.deltarun.ui.theme.EmeraldMintText
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.widget.DeltaRunWidgetCatalog
import com.luckydev.deltarun.widget.DeltaRunWidgetSpec
import com.luckydev.deltarun.widget.WidgetTelemetrySnapshot
import kotlin.math.roundToInt

@Composable
fun StudioGroupHeader(
    title: String,
    trailingBadge: String? = null
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                color = colors.secondaryAccent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
        )
        if (trailingBadge != null) {
            Surface(
                color = colors.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.32f))
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (colors.isDark) colors.accent else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.4.sp
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun WeeklyGoalFreeWidgetItem(
    snapshot: WidgetTelemetrySnapshot? = null,
    onPinClick: () -> Unit
) {
    val spec = DeltaRunWidgetCatalog.findById(DeltaRunWidgetCatalog.ID_WEEKLY_GOAL) ?: return
    val colors = LocalDeltaRunColors.current
    val progress = snapshot?.dashboard?.runningProgress
    val runsDone = progress?.weeklyRunsCompleted ?: 0
    val runsGoal = progress?.weeklyRunsGoal ?: snapshot?.settings?.weeklyRunsGoal ?: 4
    val kmDone = (progress?.weeklyDistanceMeters ?: 0) / 1000.0
    val kmGoal = (progress?.weeklyDistanceGoalMeters ?: snapshot?.settings?.weeklyDistanceGoalMeters ?: 20_000) / 1000.0
    val pctFloat = (progress?.weeklyDistanceProgress ?: 0f).coerceIn(0f, 1f)
    val pctInt = (pctFloat * 100f).roundToInt().coerceIn(0, 100)
    val days = progress?.currentWeek?.dailyEntries.orEmpty()
    val activeDays = BooleanArray(7) { i ->
        val entry = days.getOrNull(i)
        (entry?.runsCount ?: 0) > 0 || (entry?.distanceMeters ?: 0) >= 500
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPinClick)
            .testTag(spec.testTag),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WideCreamWidgetMiniPreview(
            title = stringResource(R.string.widget_preview_weekly_goal),
            subtitle = stringResource(R.string.widget_preview_runs_week_format, runsDone, runsGoal),
            heroValue = stringResource(R.string.widget_preview_km_format, kmDone),
            heroTarget = stringResource(R.string.widget_preview_km_target_format, kmGoal),
            badge = stringResource(R.string.percent_format, pctInt),
            progressFraction = pctFloat,
            actionText = stringResource(R.string.widget_preview_action_run),
            showDays = true,
            activeDays = activeDays
        )

        WidgetCatalogFooterRow(
            title = stringResource(spec.titleRes),
            subtitle = stringResource(spec.descriptionRes),
            sizeLabel = stringResource(R.string.widget_size_4x2),
            tierBadge = stringResource(R.string.widget_free_badge),
            isTierUnlocked = true,
            isFree = true,
            ctaLabel = stringResource(R.string.widget_pin_cta),
            onActionClick = onPinClick,
            buttonTestTag = "${spec.testTag}_pin",
            accentColor = colors.accent
        )
    }
}

@Composable
fun ProWidgetsCatalogList(
    snapshot: WidgetTelemetrySnapshot? = null,
    unlockedProWidgetIds: Set<String>,
    adsUiState: AdsUiState,
    onWatchAdToUnlock: (DeltaRunWidgetSpec) -> Unit,
    onPinWidget: (DeltaRunWidgetSpec) -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val featureFlags = LocalFeatureFlagsProvider.current
    val proWidgets = DeltaRunWidgetCatalog.enabledProWidgets(featureFlags)
    if (proWidgets.isEmpty()) return
    val unlockedCount = proWidgets.count { unlockedProWidgetIds.contains(it.id) }

    StudioGroupHeader(
        title = stringResource(R.string.widget_studio_pro_group),
        trailingBadge = "$unlockedCount/${proWidgets.size}"
    )

    proWidgets.forEachIndexed { index, spec ->
        val isUnlocked = unlockedProWidgetIds.contains(spec.id)
        val ctaLabel = when {
            isUnlocked -> stringResource(R.string.widget_pin_cta)
            !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
            adsUiState.rewardedStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
            adsUiState.rewardedStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
            else -> stringResource(R.string.widget_unlock_cta)
        }
        val onClickAction: () -> Unit = {
            if (isUnlocked) onPinWidget(spec) else onWatchAdToUnlock(spec)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClickAction)
                .testTag(spec.testTag),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProWidgetMiniPreview(specId = spec.id, snapshot = snapshot)

            WidgetCatalogFooterRow(
                title = stringResource(spec.titleRes),
                subtitle = stringResource(spec.descriptionRes),
                sizeLabel = stringResource(
                    if (spec.isCompact2x2) R.string.widget_size_2x2 else R.string.widget_size_4x2
                ),
                tierBadge = stringResource(
                    if (isUnlocked) R.string.widget_unlocked_badge else R.string.widget_locked_badge
                ),
                isTierUnlocked = isUnlocked,
                isFree = false,
                ctaLabel = ctaLabel,
                onActionClick = onClickAction,
                buttonTestTag = "${spec.testTag}_cta",
                accentColor = colors.accent,
                isAdLoading = !isUnlocked && adsUiState.isNetworkConnected && adsUiState.rewardedStatus == AdLoadStatus.LOADING
            )
        }

        if (index < proWidgets.lastIndex) {
            HorizontalDivider(
                color = colors.divider,
                modifier = Modifier.padding(vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun WidgetCatalogFooterRow(
    title: String,
    subtitle: String,
    sizeLabel: String,
    tierBadge: String,
    isTierUnlocked: Boolean,
    isFree: Boolean,
    ctaLabel: String,
    onActionClick: () -> Unit,
    buttonTestTag: String,
    accentColor: Color,
    isAdLoading: Boolean = false
) {
    val colors = LocalDeltaRunColors.current
    val badgeBg = when {
        isFree -> EmeraldBadge.copy(alpha = 0.14f)
        isTierUnlocked -> EmeraldBadge.copy(alpha = 0.16f)
        else -> accentColor.copy(alpha = 0.14f)
    }
    val badgeStroke = when {
        isFree || isTierUnlocked -> EmeraldBadge.copy(alpha = 0.42f)
        else -> accentColor.copy(alpha = 0.38f)
    }
    val badgeTextColor = when {
        isFree || isTierUnlocked -> if (colors.isDark) EmeraldMintText else EmeraldBadgeDarkText
        else -> if (colors.isDark) accentColor else colors.primaryText
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    color = colors.background,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.5.dp, colors.divider)
                ) {
                    Text(
                        text = sizeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.4.sp
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.5.dp, badgeStroke)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (!isFree) {
                            Icon(
                                imageVector = if (isTierUnlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = badgeTextColor,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = tierBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = badgeTextColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.4.sp
                            )
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (isTierUnlocked) {
            OutlinedButton(
                onClick = onActionClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                modifier = Modifier.testTag(buttonTestTag)
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircleOutline,
                    contentDescription = "$ctaLabel $title",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        } else {
            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = if (colors.isDark) colors.background else Color.White
                ),
                modifier = Modifier.testTag(buttonTestTag)
            ) {
                if (isAdLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = if (colors.isDark) colors.background else Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "$ctaLabel $title",
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}
