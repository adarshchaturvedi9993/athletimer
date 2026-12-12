package com.luckydev.athletimer.ui.components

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.BestEffortEntry
import com.luckydev.athletimer.domain.model.RunningAchievement
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.SilverMedal

@Composable
fun BestEffortsAndAchievementsCard(
    bestEfforts: List<BestEffortEntry>,
    achievements: List<RunningAchievement>,
    unlockedCount: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Best Efforts, 1 = Achievements

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_best_efforts_achievements_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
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
                    text = if (selectedTab == 0) {
                        stringResource(R.string.stats_best_efforts_title)
                    } else {
                        "${stringResource(R.string.stats_achievements_title)} ($unlockedCount/${achievements.size})"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.secondaryBackground)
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
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.brandAccent else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("best_efforts_tab_$idx")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (active) Color.White else colors.secondaryText,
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
                        shape = RoundedCornerShape(14.dp),
                        color = colors.secondaryBackground,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.perf_best_efforts_empty),
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    bestEfforts.forEachIndexed { idx, entry ->
                        BestEffortRow(entry = entry)
                        if (idx < bestEfforts.lastIndex) {
                            HorizontalDivider(color = colors.divider.copy(alpha = 0.55f))
                        }
                    }
                }
            } else {
                // Horizontal scrollable achievement cards + summary progress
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
    val colors = LocalAthletimerColors.current
    val ringColor = if (entry.isGoldPr) colors.goldMedal else SilverMedal
    val fillColor = if (entry.isGoldPr) colors.goldSurface else colors.secondaryBackground

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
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
                    .clip(CircleShape)
                    .background(fillColor)
                    .border(2.dp, ringColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = entry.badgeCode,
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 15.sp,
                        color = if (entry.isGoldPr) colors.goldMedal else colors.primaryText
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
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
                fontFamily = BebasNeueFontFamily,
                fontSize = 20.sp,
                fontFeatureSettings = "tnum",
                color = if (entry.isGoldPr) colors.primaryText else colors.secondaryText
            )
        )
    }
}

@Composable
private fun AchievementTile(badge: RunningAchievement) {
    val colors = LocalAthletimerColors.current
    val accent = if (badge.isUnlocked) colors.goldMedal else colors.secondaryText

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(
            1.dp,
            if (badge.isUnlocked) colors.goldMedal.copy(alpha = 0.65f) else colors.divider
        ),
        modifier = Modifier.width(136.dp)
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
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.5.dp, accent, CircleShape),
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
                        fontWeight = FontWeight.ExtraBold,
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
                    fontWeight = FontWeight.Bold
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
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (badge.isUnlocked) colors.goldMedal else colors.secondaryText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}
