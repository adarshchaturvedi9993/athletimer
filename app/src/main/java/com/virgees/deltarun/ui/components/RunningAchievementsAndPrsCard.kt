package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.BestEffortEntry
import com.virgees.deltarun.domain.model.RunningAchievement
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.SilverMedal

@Composable
fun BestEffortsAndAchievementsCard(
    bestEfforts: List<BestEffortEntry>,
    achievements: List<RunningAchievement>,
    unlockedCount: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Best Efforts, 1 = Achievements

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_best_efforts_achievements_card"),
        shape = RoundedCornerShape(24.dp)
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
                Text(
                    text = (if (selectedTab == 0) {
                        stringResource(R.string.stats_best_efforts_title)
                    } else {
                        "${stringResource(R.string.stats_achievements_title)} ($unlockedCount/${achievements.size})"
                    }).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                        letterSpacing = 0.7.sp,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.weight(1f, fill = false)
                )

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle)
                        .border(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline, CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        stringResource(R.string.perf_tab_best_prs),
                        stringResource(R.string.perf_tab_badges)
                    ).forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable { selectedTab = idx }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                .testTag("best_efforts_tab_$idx")
                        ) {
                            Text(
                                text = label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                                    letterSpacing = 0.4.sp,
                                    color = if (active) Color.White else if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (bestEfforts.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                        border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.perf_best_efforts_empty),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                            ),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    bestEfforts.forEachIndexed { idx, entry ->
                        BestEffortRow(entry = entry)
                        if (idx < bestEfforts.lastIndex) {
                            HorizontalDivider(color = colors.hairline, thickness = 0.5.dp)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    achievements.forEach { badge ->
                        AchievementTile(badge = badge)
                    }
                }
            }
        }
    }
}

@Composable
private fun BestEffortRow(entry: BestEffortEntry) {
    val colors = LocalDeltaRunColors.current
    val ringColor = if (entry.isGoldPr) colors.goldMedal else SilverMedal
    val fillColor = if (entry.isGoldPr) colors.goldSurface else colors.surfaceSubtle

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(fillColor)
                    .border(1.dp, ringColor.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = entry.badgeCode,
                    style = TextStyle(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum",
                        color = if (entry.isGoldPr) colors.goldMedal else colors.primaryText
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.dateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText
                    )
                )
            }
        }

        Text(
            text = entry.formattedValue,
            style = TextStyle(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                fontFeatureSettings = "tnum",
                color = if (entry.isGoldPr) colors.primaryText else colors.secondaryText
            )
        )
    }
}

@Composable
private fun AchievementTile(badge: RunningAchievement) {
    val colors = LocalDeltaRunColors.current
    val accent = if (badge.isUnlocked) colors.goldMedal else colors.secondaryText

    val tileBorder = if (badge.isUnlocked) {
        BorderStroke(
            1.dp,
            if (colors.isDark) ReferenceAmber.copy(alpha = 0.72f) else colors.goldMedal.copy(alpha = 0.65f)
        )
    } else {
        BorderStroke(
            0.75.dp,
            if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
        )
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
        border = tileBorder,
        modifier = Modifier.width(138.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (badge.isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.MilitaryTech,
                        contentDescription = badge.title,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = badge.badgeShort,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                )
            }

            Text(
                text = badge.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = badge.subtitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = 10.sp
                )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.cardBackground)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(badge.progressFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (badge.isUnlocked) colors.goldMedal else colors.brandAccent)
                )
            }

            Text(
                text = if (badge.isUnlocked) stringResource(R.string.perf_badge_unlocked) else badge.currentText,
                style = TextStyle(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.Medium,
                    color = if (badge.isUnlocked) colors.goldMedal else colors.secondaryText,
                    fontSize = 9.5.sp,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
