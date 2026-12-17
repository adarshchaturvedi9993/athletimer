package com.luckydev.deltarun.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.domain.model.UnifiedWorkoutItem
import com.luckydev.deltarun.engine.StopwatchSessionLogic
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.share.HighlightShareData
import com.luckydev.deltarun.ui.components.RunMapView
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatsWorkoutDetailSheet(
    workout: UnifiedWorkoutItem,
    session: StopwatchSession?,
    allSessions: List<StopwatchSession>,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    isHealthConnectSyncing: Boolean,
    onDownloadMap: () -> Unit,
    onSyncWorkoutNow: (StopwatchSession) -> Unit,
    onUpdateNotes: (Long, String?) -> Unit,
    onShareWorkout: (HighlightShareData) -> Unit,
    onExportGpx: (StopwatchSession) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val numberFmt = remember(currentLocale) { NumberFormat.getIntegerInstance(currentLocale) }
    val dash = stringResource(R.string.dash_placeholder)
    val notesSavedMsg = stringResource(R.string.notes_saved_msg)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteText by remember(workout.id, session?.id) {
        mutableStateOf(session?.notes ?: workout.notes.orEmpty())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        contentColor = colors.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .testTag("stats_workout_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top title + sync status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = workout.title.uppercase(currentLocale),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.secondaryAccent,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = stringResource(
                            R.string.two_part_dot_format,
                            TimeFormatter.formatDateUpper(workout.timestampMs),
                            TimeFormatter.formatTimeOfDay(workout.timestampMs)
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                    )
                }

                val syncBadgeTint = when {
                    workout.isSyncedToHealthConnect || workout.isFromHealthConnectExternal -> colors.success
                    else -> colors.accent
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = syncBadgeTint.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, syncBadgeTint.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (workout.isSyncedToHealthConnect || workout.isFromHealthConnectExternal) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.Schedule
                            },
                            contentDescription = null,
                            tint = syncBadgeTint,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when {
                                workout.isFromHealthConnectExternal -> stringResource(R.string.stats_detail_source_hc)
                                workout.isSyncedToHealthConnect -> stringResource(R.string.stats_detail_synced)
                                else -> stringResource(R.string.stats_detail_pending_sync)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = syncBadgeTint,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }

            // Hero stat display
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = if (workout.distanceMeters > 0) {
                            TimeFormatter.formatKilometers(workout.distanceMeters)
                        } else {
                            TimeFormatter.formatDurationCompact(workout.durationMs)
                        },
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 46.sp,
                            letterSpacing = 1.6.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.primaryText
                        )
                    )
                    Text(
                        text = if (session != null) {
                            stringResource(
                                R.string.two_part_dot_format,
                                workout.subtitle,
                                TimeFormatter.formatStopwatch(session.elapsedTimeMs, settings.showCentiseconds)
                            )
                        } else {
                            stringResource(
                                R.string.two_part_dot_format,
                                workout.subtitle,
                                TimeFormatter.formatDurationCompact(workout.durationMs)
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryAccent)
                    )
                }

                if (workout.avgPaceSecPerKm > 0) {
                    Text(
                        text = stringResource(
                            R.string.pace_per_km_spaced_format,
                            TimeFormatter.formatPace(workout.avgPaceSecPerKm)
                        ),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 28.sp,
                            letterSpacing = 1.1.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.accent
                        )
                    )
                }
            }

            // Telemetry grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.stats_metric_duration),
                    value = if (session != null) {
                        TimeFormatter.formatStopwatch(session.elapsedTimeMs, settings.showCentiseconds)
                    } else {
                        TimeFormatter.formatDurationCompact(workout.durationMs)
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Route,
                    label = stringResource(R.string.stats_metric_distance),
                    value = if (workout.distanceMeters > 0) {
                        TimeFormatter.formatKilometers(workout.distanceMeters)
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.LocalFireDepartment,
                    label = stringResource(R.string.stats_metric_calories),
                    value = if (workout.caloriesKcal > 0) {
                        stringResource(R.string.stats_calories_kcal_format, numberFmt.format(workout.caloriesKcal))
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.Filled.Speed,
                    label = stringResource(R.string.pro_avg_speed_label),
                    value = if (workout.avgSpeedKmh > 0.2f) {
                        stringResource(R.string.stats_kmh_format, workout.avgSpeedKmh)
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Bolt,
                    label = stringResource(R.string.stats_metric_top_speed),
                    value = if (workout.topSpeedKmh > 0.2f) {
                        stringResource(R.string.stats_kmh_format, workout.topSpeedKmh)
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Terrain,
                    label = stringResource(R.string.stats_metric_elevation),
                    value = if (workout.elevationGainMeters > 0) {
                        stringResource(R.string.stats_elev_meters_format, workout.elevationGainMeters)
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            val hasExtraBiomechanics = workout.stepsCount > 0 ||
                workout.cadenceSpm > 0 ||
                workout.avgHeartRateBpm > 0
            if (hasExtraBiomechanics) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCell(
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        label = stringResource(R.string.stats_metric_steps),
                        value = if (workout.stepsCount > 0) {
                            numberFmt.format(workout.stepsCount)
                        } else {
                            dash
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MetricCell(
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        label = stringResource(R.string.widget_preview_cadence),
                        value = if (workout.cadenceSpm > 0) {
                            stringResource(R.string.stats_spm_format, workout.cadenceSpm)
                        } else {
                            dash
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MetricCell(
                        icon = Icons.Filled.Favorite,
                        label = stringResource(R.string.widget_preview_avg_hr),
                        value = if (workout.avgHeartRateBpm > 0) {
                            stringResource(R.string.vitals_bpm_format, workout.avgHeartRateBpm)
                        } else {
                            dash
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // GPS Route Map for local sessions with route coordinates
            if (session != null && session.routePoints.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, colors.divider, RoundedCornerShape(14.dp))
                ) {
                    RunMapView(
                        points = session.routePoints,
                        currentLat = session.routePoints.lastOrNull()?.latitude,
                        currentLon = session.routePoints.lastOrNull()?.longitude,
                        currentBearingDeg = 0f,
                        isActive = false,
                        animationsEnabled = settings.animationsEnabled,
                        mapState = offlineMapState,
                        onDownloadMap = onDownloadMap,
                        interactiveGestures = true,
                        compactHud = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Immediate Sync Run CTA if unsynced local session
            if (session != null && !workout.isSyncedToHealthConnect) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.accent.copy(alpha = 0.08f),
                    border = BorderStroke(0.75.dp, colors.accent.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stats_detail_unsynced_title),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = stringResource(R.string.stats_detail_auto_sync_hint),
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                            )
                        }
                        Button(
                            onClick = { onSyncWorkoutNow(session) },
                            enabled = !isHealthConnectSyncing,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("stats_detail_sync_now_button")
                        ) {
                            if (isHealthConnectSyncing) {
                                CircularProgressIndicator(
                                    color = colors.onAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.stats_detail_sync_cta),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            if (session != null) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(stringResource(R.string.notes_label)) },
                    placeholder = { Text(stringResource(R.string.notes_placeholder)) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.divider,
                        focusedLabelColor = colors.accent,
                        unfocusedLabelColor = colors.secondaryText,
                        focusedTextColor = colors.primaryText,
                        unfocusedTextColor = colors.primaryText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (!workout.notes.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceSubtle,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.notes_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = workout.notes,
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.primaryText)
                        )
                    }
                }
            }

            // Share Highlight CTA
            Button(
                onClick = {
                    val shareData = if (session != null) {
                        val trimmed = noteText.trim().ifEmpty { null }
                        if (trimmed != session.notes) {
                            onUpdateNotes(session.id, trimmed)
                        }
                        val isPb = session.id == best100m?.id ||
                            session.id == best200m?.id ||
                            session.id == best400m?.id ||
                            session.id in StopwatchSessionLogic.findCustomPersonalBestIds(allSessions)
                        HighlightShareData.fromSession(session.copy(notes = trimmed), isPersonalBest = isPb)
                    } else {
                        HighlightShareData(
                            sessionId = 0L,
                            distance = SprintDistance.LONG_RUN,
                            elapsedTimeMs = workout.durationMs,
                            timestampMs = workout.timestampMs,
                            distanceMeters = workout.distanceMeters,
                            distanceCm = workout.distanceMeters.toLong() * 100L,
                            avgPaceSecPerKm = workout.avgPaceSecPerKm,
                            caloriesKcal = workout.caloriesKcal,
                            notes = workout.notes ?: workout.title
                        )
                    }
                    onShareWorkout(shareData)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = if (colors.isDark) colors.background else Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("stats_detail_share_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if ((session?.routePoints?.size ?: 0) >= 2) {
                        stringResource(R.string.share_highlight_cta)
                    } else {
                        stringResource(R.string.share_run_highlight_cta)
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            if (session != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExportGpx(session) },
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("stats_detail_export_gpx_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Route,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.history_detail_export_gpx),
                            color = colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val trimmed = noteText.trim().ifEmpty { null }
                            onUpdateNotes(session.id, trimmed)
                            Toast.makeText(context, notesSavedMsg, Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("stats_detail_save_notes_button")
                    ) {
                        Text(
                            text = stringResource(R.string.save_notes),
                            color = colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
