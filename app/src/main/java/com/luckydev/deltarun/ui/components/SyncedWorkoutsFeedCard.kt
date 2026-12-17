package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.UnifiedWorkoutItem
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter

@Composable
fun SyncedWorkoutsFeedCard(
    workouts: List<UnifiedWorkoutItem>,
    healthState: HealthConnectUiState,
    hasLocalSessions: Boolean,
    onSyncAll: () -> Unit,
    onOpenHistory: () -> Unit,
    unsyncedCount: Int = 0,
    onWorkoutClick: ((UnifiedWorkoutItem) -> Unit)? = null,
    onShareWorkout: ((UnifiedWorkoutItem) -> Unit)? = null,
    onRetrySync: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    var showAllWorkouts by rememberSaveable { mutableStateOf(false) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_workouts_feed_card"),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stats_synced_workouts_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = if (hasLocalSessions) {
                            if (unsyncedCount > 0) {
                                stringResource(R.string.stats_unsynced_auto_11pm_format, unsyncedCount)
                            } else {
                                stringResource(R.string.stats_all_synced_auto_11pm)
                            }
                        } else {
                            stringResource(R.string.stats_synced_workouts_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (unsyncedCount > 0) colors.accent else colors.secondaryText
                        )
                    )
                }

                Button(
                    onClick = onSyncAll,
                    enabled = hasLocalSessions && !healthState.isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("stats_sync_all_button")
                ) {
                    if (healthState.isSyncing) {
                        CircularProgressIndicator(
                            color = primaryContentColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.hc_syncing_cta), fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (unsyncedCount > 0) {
                                stringResource(R.string.stats_sync_count_btn_format, unsyncedCount)
                            } else {
                                stringResource(R.string.stats_sync_btn)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            healthState.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.danger.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, colors.danger.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_workouts_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.stats_workouts_error_title),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.danger,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (onRetrySync != null || hasLocalSessions) {
                            TextButton(
                                onClick = { (onRetrySync ?: onSyncAll).invoke() },
                                modifier = Modifier.testTag("stats_workouts_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = colors.danger,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.stats_workouts_retry_cta),
                                    color = colors.danger,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (workouts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.glassFillSubtle,
                    border = BorderStroke(0.75.dp, rememberGlassBorderBrush()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stats_no_workouts_title),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = stringResource(R.string.stats_no_workouts_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                            )
                        }
                    }
                }
            } else {
                val visibleWorkouts = if (showAllWorkouts) workouts else workouts.take(6)
                visibleWorkouts.forEachIndexed { idx, item ->
                    val rowAction = onWorkoutClick ?: onShareWorkout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (rowAction != null) {
                                    Modifier.clickable { rowAction(item) }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("stats_workout_row_${item.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (item.isFromHealthConnectExternal) {
                                    Icons.Filled.Bolt
                                } else {
                                    Icons.AutoMirrored.Filled.DirectionsRun
                                },
                                contentDescription = null,
                                tint = if (item.isFromHealthConnectExternal) colors.success else colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = colors.primaryText,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (!item.isFromHealthConnectExternal) {
                                        Icon(
                                            imageVector = if (item.isSyncedToHealthConnect) {
                                                Icons.Filled.CheckCircle
                                            } else {
                                                Icons.Filled.Schedule
                                            },
                                            contentDescription = if (item.isSyncedToHealthConnect) {
                                                stringResource(R.string.stats_detail_synced)
                                            } else {
                                                stringResource(R.string.stats_detail_pending_sync)
                                            },
                                            tint = if (item.isSyncedToHealthConnect) colors.success else colors.secondaryText,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(
                                        R.string.two_part_dot_format,
                                        item.subtitle,
                                        TimeFormatter.formatDateUpper(item.timestampMs)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryText,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = TimeFormatter.formatDurationCompact(item.durationMs),
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum",
                                        color = colors.primaryText
                                    )
                                )
                                val secondaryStat = when {
                                    item.distanceMeters > 0 && item.avgPaceSecPerKm > 0 ->
                                        "${TimeFormatter.formatKilometers(item.distanceMeters)} · ${TimeFormatter.formatPace(item.avgPaceSecPerKm)}/km"
                                    item.distanceMeters > 0 ->
                                        TimeFormatter.formatKilometers(item.distanceMeters)
                                    item.caloriesKcal > 0 ->
                                        stringResource(R.string.history_calories_format, item.caloriesKcal)
                                    else -> ""
                                }
                                if (secondaryStat.isNotEmpty()) {
                                    Text(
                                        text = secondaryStat,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.secondaryText,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                            if (onShareWorkout != null) {
                                IconButton(
                                    onClick = { onShareWorkout(item) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("stats_workout_share_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = stringResource(R.string.action_share_card),
                                        tint = colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (idx < visibleWorkouts.lastIndex) {
                        HorizontalDivider(color = colors.hairline, thickness = 0.5.dp)
                    }
                }

                if (workouts.size > 6) {
                    TextButton(
                        onClick = { showAllWorkouts = !showAllWorkouts },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("stats_workouts_expand_toggle")
                    ) {
                        Icon(
                            imageVector = if (showAllWorkouts) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showAllWorkouts) {
                                stringResource(R.string.stats_workouts_show_less)
                            } else {
                                stringResource(R.string.stats_workouts_show_all_format, workouts.size)
                            },
                            color = colors.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenHistory,
                border = BorderStroke(0.75.dp, colors.hairline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("stats_open_history_button")
            ) {
                Text(
                    text = stringResource(R.string.stats_view_full_history_cta),
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
