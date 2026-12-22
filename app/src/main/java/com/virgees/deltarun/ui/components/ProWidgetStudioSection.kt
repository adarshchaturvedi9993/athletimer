package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.ads.AdsUiState
import com.virgees.deltarun.config.LocalFeatureFlagsProvider
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter
import com.virgees.deltarun.widget.DeltaRunWidgetCatalog
import com.virgees.deltarun.widget.DeltaRunWidgetSpec
import com.virgees.deltarun.widget.WidgetTelemetrySnapshot
import java.text.NumberFormat
import java.util.Locale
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
            text = title.uppercase(Locale.US),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = RobotoCondensedFontFamily,
                color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.0.sp
            )
        )
        if (trailingBadge != null) {
            Surface(
                color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                shape = RoundedCornerShape(50),
                border = BorderStroke(0.75.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline)
            ) {
                Text(
                    text = trailingBadge.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    ),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun WeeklyGoalFreeWidgetItem(
    snapshot: WidgetTelemetrySnapshot? = null,
    onPinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = DeltaRunWidgetCatalog.findById(DeltaRunWidgetCatalog.ID_WEEKLY_GOAL) ?: return
    val progress = snapshot?.dashboard?.runningProgress
    val kmDone = (progress?.weeklyDistanceMeters ?: 0) / 1000.0
    val kmGoal = (progress?.weeklyDistanceGoalMeters ?: snapshot?.settings?.weeklyDistanceGoalMeters ?: 20_000) / 1000.0
    val heroText = String.format(Locale.US, "%.1f / %.0f KM", kmDone, kmGoal)
    WidgetStudioGridCard(
        title = stringResource(spec.titleRes),
        metricValue = heroText,
        badgeLabel = stringResource(R.string.widget_free_badge),
        isLocked = false,
        isFree = true,
        ctaLabel = stringResource(R.string.widget_pin_cta),
        buttonTestTag = "${spec.testTag}_pin",
        onClick = onPinClick,
        modifier = modifier.testTag(spec.testTag)
    )
}

@Composable
fun ProWidgetsCatalogList(
    snapshot: WidgetTelemetrySnapshot? = null,
    unlockedProWidgetIds: Set<String>,
    adsUiState: AdsUiState,
    onWatchAdToUnlock: (DeltaRunWidgetSpec) -> Unit,
    onPinWidget: (DeltaRunWidgetSpec) -> Unit
) {
    val featureFlags = LocalFeatureFlagsProvider.current
    val proWidgets = DeltaRunWidgetCatalog.enabledProWidgets(featureFlags)
    if (proWidgets.isEmpty()) return

    Spacer(modifier = Modifier.height(14.dp))

    // Solid Amber Banner Pill Header matching 29_widget_studio.png
    Surface(
        color = ReferenceAmberSolid,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        Text(
            text = stringResource(R.string.widget_studio_pro_group).uppercase(Locale.US),
            style = TextStyle(
                fontFamily = RobotoCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp,
                color = ReferenceAmberInk
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }

    val rows = proWidgets.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { spec ->
                    val isUnlocked = unlockedProWidgetIds.contains(spec.id)
                    val isAdLoading = !isUnlocked &&
                        adsUiState.isNetworkConnected &&
                        adsUiState.rewardedStatus == AdLoadStatus.LOADING
                    val badgeLabel = if (isUnlocked) {
                        stringResource(R.string.widget_unlocked_badge)
                    } else {
                        stringResource(R.string.share_template_watch_ad_badge)
                    }
                    val ctaLabel = when {
                        isUnlocked -> stringResource(R.string.widget_pin_cta)
                        !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
                        isAdLoading -> stringResource(R.string.ad_status_loading)
                        adsUiState.rewardedStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                        else -> stringResource(R.string.widget_pin_cta)
                    }
                    val metricValue = proWidgetMetricPreviewText(spec.id, snapshot)
                    val showHydrationChips = spec.id == DeltaRunWidgetCatalog.ID_HYDRATION
                    val onClickAction: () -> Unit = {
                        if (isUnlocked) onPinWidget(spec) else onWatchAdToUnlock(spec)
                    }

                    WidgetStudioGridCard(
                        title = stringResource(spec.titleRes),
                        metricValue = metricValue,
                        badgeLabel = badgeLabel,
                        isLocked = !isUnlocked,
                        isFree = false,
                        isAdLoading = isAdLoading,
                        isHydrationChips = showHydrationChips,
                        ctaLabel = ctaLabel,
                        buttonTestTag = "${spec.testTag}_cta",
                        onClick = onClickAction,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(spec.testTag)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun WidgetStudioGridCard(
    title: String,
    metricValue: String,
    badgeLabel: String,
    isLocked: Boolean,
    isFree: Boolean,
    ctaLabel: String,
    buttonTestTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAdLoading: Boolean = false,
    isHydrationChips: Boolean = false
) {
    val colors = LocalDeltaRunColors.current
    val cardBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val cardBorder = when {
        isLocked -> if (colors.isDark) ReferenceAmber else colors.warning
        colors.isDark -> ReferenceModalBorderDark
        else -> colors.hairline
    }
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val metricColor = when {
        isLocked && title.contains("effort", ignoreCase = true) -> {
            if (colors.isDark) ReferenceRoseAccent else colors.accent
        }
        else -> titleColor
    }
    val badgeBg = if (isLocked) ReferenceAmberSolid else ReferenceEmeraldBright
    val badgeInk = if (isLocked) ReferenceAmberInk else ReferenceEmeraldInk
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val amberText = if (colors.isDark) ReferenceAmberSolid else colors.warning

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top row: Title (left) + Solid emerald FREE / UNLOCKED or amber WATCH AD badge (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title.uppercase(Locale.US),
                    style = TextStyle(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        lineHeight = 13.5.sp,
                        letterSpacing = 0.5.sp,
                        color = titleColor
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )
                Surface(
                    color = badgeBg,
                    shape = CircleShape
                ) {
                    Text(
                        text = badgeLabel.uppercase(Locale.US),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.4.sp,
                            color = badgeInk
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Middle: Real live metric preview (or +250 / +500 chips for Hydration)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 28.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isHydrationChips) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("+250", "+500").forEach { chip ->
                            Surface(
                                color = insetBg,
                                shape = CircleShape,
                                border = BorderStroke(0.75.dp, insetBorder)
                            ) {
                                Text(
                                    text = chip,
                                    style = TextStyle(
                                        fontFamily = SoraFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        fontFeatureSettings = "tnum",
                                        color = titleColor
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = metricValue,
                        style = TextStyle(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            lineHeight = 20.sp,
                            letterSpacing = (-0.3).sp,
                            fontFeatureSettings = "tnum",
                            color = metricColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom: Full-width Crimson PIN (free/unlocked) or Amber-outlined PIN (locked)
            if (isFree || !isLocked) {
                ReferencePrimaryPillButton(
                    text = ctaLabel,
                    onClick = onClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(buttonTestTag)
                )
            } else {
                Surface(
                    onClick = onClick,
                    shape = CircleShape,
                    color = if (colors.isDark) ReferenceAmberBgDark.copy(alpha = 0.45f) else colors.warning.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, amberText.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(buttonTestTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isAdLoading) {
                            CircularProgressIndicator(
                                color = amberText,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = ctaLabel.uppercase(Locale.US),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    letterSpacing = 0.8.sp,
                                    color = amberText
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun proWidgetMetricPreviewText(
    specId: String,
    snapshot: WidgetTelemetrySnapshot?
): String {
    val dashboard = snapshot?.dashboard
    val rp = dashboard?.runningProgress
    val nf = NumberFormat.getIntegerInstance(Locale.US)
    return when (specId) {
        DeltaRunWidgetCatalog.ID_TODAY_SUMMARY -> {
            val distM = dashboard?.todayDistanceMeters ?: 0
            if (distM >= 1000) String.format(Locale.US, "%.1f KM", distM / 1000.0) else "$distM M"
        }
        DeltaRunWidgetCatalog.ID_TODAY_DISTANCE_RUNS -> {
            val kmDone = (dashboard?.todayDistanceMeters ?: 0) / 1000.0
            val kmGoal = (snapshot?.settings?.dailyDistanceGoalMeters ?: 5000) / 1000.0
            String.format(Locale.US, "%.1f / %.0f KM", kmDone, kmGoal)
        }
        DeltaRunWidgetCatalog.ID_TODAY_STEPS_BURN,
        DeltaRunWidgetCatalog.ID_DAILY_STEPS -> nf.format(dashboard?.todaySteps ?: 0L)
        DeltaRunWidgetCatalog.ID_CALORIES_BURN -> "${nf.format(dashboard?.todayCaloriesKcal ?: 0)} KCAL"
        DeltaRunWidgetCatalog.ID_RELATIVE_EFFORT -> "${rp?.currentWeekEffort ?: 0}"
        DeltaRunWidgetCatalog.ID_ELEVATION_CLIMB -> "+${dashboard?.periodElevationGainMeters ?: 0} M"
        DeltaRunWidgetCatalog.ID_ACHIEVEMENTS -> {
            val unlocked = rp?.unlockedAchievementsCount ?: 0
            val total = rp?.achievements?.size ?: 8
            "$unlocked / $total"
        }
        DeltaRunWidgetCatalog.ID_RACE_PREDICTOR -> {
            val p5 = rp?.racePredictions5k10k?.firstOrNull { it.distanceLabel == "5K" }
            val p10 = rp?.racePredictions5k10k?.firstOrNull { it.distanceLabel == "10K" }
            val s5 = p5?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: "--:--"
            val s10 = p10?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: "--:--"
            "$s5 / $s10"
        }
        DeltaRunWidgetCatalog.ID_WEEKLY_STREAK -> "${rp?.weeklyStreakCount ?: 0} WKS"
        DeltaRunWidgetCatalog.ID_ROAD_PRS -> snapshot?.best5kText ?: "--:--"
        DeltaRunWidgetCatalog.ID_CADENCE_SPEED -> {
            val cad = dashboard?.avgCadenceSpm ?: 0
            if (cad > 0) "$cad SPM" else "-- SPM"
        }
        DeltaRunWidgetCatalog.ID_RECOVERY_VITALS -> {
            val rhr = snapshot?.healthState?.latestRestingHeartRateBpm ?: 0
            if (rhr > 0) "$rhr BPM" else "-- BPM"
        }
        DeltaRunWidgetCatalog.ID_LAST_RUN -> {
            val s = snapshot?.lastSession
            if (s != null) TimeFormatter.formatDurationCompact(s.elapsedTimeMs) else "--:--"
        }
        else -> "--"
    }
}
