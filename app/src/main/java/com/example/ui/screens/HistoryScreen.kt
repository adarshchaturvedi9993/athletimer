package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.AdLoadStatus
import com.example.ads.AthletimerNativeAdCard
import com.example.domain.model.AppSettings
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.ui.HistoryFilter
import com.example.ui.HistoryUiState
import com.example.ui.components.AthletimerMark
import com.example.ui.components.RouteTraceCanvas
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors
import com.example.util.TimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    sessions: List<StopwatchSession>,
    allSessionsCount: Int,
    activeFilter: HistoryFilter,
    settings: AppSettings,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    longestRunSession: StopwatchSession?,
    totalLongRunMeters: Int,
    isFocusModeActive: Boolean,
    proInsightsUnlocked: Boolean,
    historyUiState: HistoryUiState = if (sessions.isEmpty()) {
        HistoryUiState.Empty(hasAnySessions = allSessionsCount > 0)
    } else {
        HistoryUiState.Content(sessions)
    },
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onUnlockProInsights: () -> Unit,
    onExportCsv: () -> Unit,
    onSelectFilter: (HistoryFilter) -> Unit,
    onUpdateNotes: (Long, String?) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onStartRunning: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    var selectedSession by remember { mutableStateOf<StopwatchSession?>(null) }
    var pendingDeleteSession by remember { mutableStateOf<StopwatchSession?>(null) }

    val bestIds = remember(best100m, best200m, best400m, longestRunSession) {
        setOfNotNull(best100m?.id, best200m?.id, best400m?.id, longestRunSession?.id)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 32.sp,
                            letterSpacing = 1.6.sp,
                            color = colors.primaryText
                        )
                    )
                    Text(
                        text = stringResource(R.string.history_subtitle),
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                    )
                }
            }

            // A. Personal Best Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PersonalBestCard(
                            label = stringResource(R.string.best_100m_label),
                            session = best100m,
                            showCentiseconds = settings.showCentiseconds,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("history_best_100m")
                        )
                        PersonalBestCard(
                            label = stringResource(R.string.best_200m_label),
                            session = best200m,
                            showCentiseconds = settings.showCentiseconds,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("history_best_200m")
                        )
                        PersonalBestCard(
                            label = stringResource(R.string.best_400m_label),
                            session = best400m,
                            showCentiseconds = settings.showCentiseconds,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("history_best_400m")
                        )
                    }

                    if (longestRunSession != null || totalLongRunMeters > 0) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_best_long"),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DirectionsRun,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = stringResource(R.string.best_long_label),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.secondaryAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "Total ${TimeFormatter.formatKilometers(totalLongRunMeters)}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.secondaryText,
                                                fontSize = 10.sp
                                            )
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (longestRunSession != null) {
                                            TimeFormatter.formatCentimeterDistance(longestRunSession.effectiveDistanceCm)
                                        } else {
                                            "—"
                                        },
                                        style = TextStyle(
                                            fontFamily = BebasNeueFontFamily,
                                            fontSize = 24.sp,
                                            letterSpacing = 1.sp,
                                            fontFeatureSettings = "tnum",
                                            color = colors.primaryText
                                        )
                                    )
                                    if (longestRunSession != null && longestRunSession.avgPaceSecPerKm > 0) {
                                        Text(
                                            text = "${TimeFormatter.formatPace(longestRunSession.avgPaceSecPerKm)} /km",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.secondaryText,
                                                fontSize = 10.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // B. History Filters
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryFilter.entries.forEach { filter ->
                        val isSelected = activeFilter == filter
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) colors.accent else colors.cardBackground,
                            animationSpec = tween(160),
                            label = "filter_bg"
                        )
                        val textColor = when {
                            isSelected && colors.isDark -> colors.background
                            isSelected -> Color.White
                            else -> colors.secondaryText
                        }

                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectFilter(filter) }
                                .testTag("history_filter_${filter.label.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) colors.accent else colors.divider
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = textColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Rewarded Pro Split Insights & CSV Export Card
            item {
                ProSplitInsightsCard(
                    proInsightsUnlocked = proInsightsUnlocked,
                    best100m = best100m,
                    best200m = best200m,
                    best400m = best400m,
                    hasSessions = allSessionsCount > 0,
                    rewardedAdStatus = rewardedAdStatus,
                    isNetworkConnected = isNetworkConnected,
                    onUnlockClick = onUnlockProInsights,
                    onExportCsvClick = onExportCsv
                )
            }

            // Loading, Empty, or In-Feed History Records (Native ad placed cleanly in-feed only when sessions exist)
            when (historyUiState) {
                HistoryUiState.Loading -> {
                    item(key = "history_loading") {
                        LoadingHistoryState()
                    }
                }

                is HistoryUiState.Empty -> {
                    item(key = "history_empty") {
                        EmptyHistoryState(
                            hasAnySessions = historyUiState.hasAnySessions || allSessionsCount > 0,
                            onStartRunning = onStartRunning,
                            onShowAll = { onSelectFilter(HistoryFilter.ALL) }
                        )
                    }
                }

                is HistoryUiState.Content -> {
                    val contentSessions = historyUiState.sessions
                    val totalFiltered = contentSessions.size
                    itemsIndexed(
                        items = contentSessions,
                        key = { _, item -> item.id }
                    ) { index, session ->
                        val sessionNumber = totalFiltered - index
                        val isPb = bestIds.contains(session.id)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HistoryRecordCard(
                                session = session,
                                sessionNumber = sessionNumber,
                                isPersonalBest = isPb,
                                showCentiseconds = settings.showCentiseconds,
                                onClick = { selectedSession = session },
                                modifier = Modifier
                                    .animateItem()
                                    .testTag("history_record_${session.id}")
                            )
                            if (contentSessions.size >= 2 && index == 1) {
                                AthletimerNativeAdCard(
                                    isFocusModeActive = isFocusModeActive,
                                    isNetworkConnected = isNetworkConnected
                                )
                            }
                        }
                    }

                    if (contentSessions.size == 1) {
                        item(key = "native_ad_single_post") {
                            AthletimerNativeAdCard(
                                isFocusModeActive = isFocusModeActive,
                                isNetworkConnected = isNetworkConnected
                            )
                        }
                    }
                }
            }
        }
    }

    // D. Record Details Bottom Sheet
    selectedSession?.let { session ->
        val isPb = bestIds.contains(session.id)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var noteText by remember(session.id) { mutableStateOf(session.notes.orEmpty()) }

        ModalBottomSheet(
            onDismissRequest = { selectedSession = null },
            sheetState = sheetState,
            containerColor = colors.cardBackground,
            contentColor = colors.primaryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (session.distance == SprintDistance.CUSTOM && session.targetMeters > 0) {
                            "CUSTOM ${session.targetMeters}M"
                        } else {
                            session.distance.title
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.secondaryAccent,
                            letterSpacing = 1.4.sp
                        )
                    )
                    if (isPb) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.accent)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = stringResource(R.string.personal_best_badge),
                                tint = if (colors.isDark) colors.background else Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.personal_best_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (colors.isDark) colors.background else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                if (session.distance.isGpsTracked && session.effectiveDistanceCm > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = TimeFormatter.formatCentimeterDistance(session.effectiveDistanceCm),
                                style = TextStyle(
                                    fontFamily = BebasNeueFontFamily,
                                    fontSize = 48.sp,
                                    letterSpacing = 1.8.sp,
                                    fontFeatureSettings = "tnum",
                                    color = colors.primaryText
                                )
                            )
                            Text(
                                text = "${TimeFormatter.formatKilometers(session.distanceMeters)} · ${
                                    TimeFormatter.formatStopwatch(session.elapsedTimeMs, settings.showCentiseconds)
                                }",
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryAccent)
                            )
                        }
                        Text(
                            text = "${TimeFormatter.formatPace(session.avgPaceSecPerKm)} /km",
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 28.sp,
                                letterSpacing = 1.2.sp,
                                fontFeatureSettings = "tnum",
                                color = colors.accent
                            )
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Top ${TimeFormatter.formatSpeedKmh(session.topSpeedKmh)}",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.secondaryText)
                        )
                        if (session.cadenceSpm > 0) {
                            Text(
                                text = "${session.cadenceSpm} spm · ${session.stepsCount} steps",
                                style = MaterialTheme.typography.labelMedium.copy(color = colors.secondaryText)
                            )
                        }
                        Text(
                            text = "Elev +${session.elevationGainMeters} m",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.secondaryText)
                        )
                        Text(
                            text = "${session.caloriesKcal} kcal",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.secondaryText)
                        )
                    }

                    if (session.routePoints.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, colors.divider, RoundedCornerShape(14.dp))
                        ) {
                            RouteTraceCanvas(
                                points = session.routePoints,
                                isActive = false,
                                animationsEnabled = settings.animationsEnabled,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    Text(
                        text = TimeFormatter.formatStopwatch(session.elapsedTimeMs, settings.showCentiseconds),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 56.sp,
                            letterSpacing = 2.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.primaryText
                        )
                    )
                }

                Text(
                    text = "${TimeFormatter.formatDateUpper(session.sessionTimestamp)} · ${
                        TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                    }",
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )

                HorizontalDivider(color = colors.divider)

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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            pendingDeleteSession = session
                        },
                        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = colors.danger,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            onUpdateNotes(session.id, noteText)
                            selectedSession = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = if (colors.isDark) colors.background else Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.save_notes),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // E. Delete Confirmation Dialog
    pendingDeleteSession?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSession = null },
            containerColor = colors.cardBackground,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            title = {
                Text(
                    text = stringResource(R.string.dialog_delete_record_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.dialog_delete_record_message,
                        target.distance.code,
                        TimeFormatter.formatStopwatch(target.elapsedTimeMs, settings.showCentiseconds)
                    ),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSession(target.id)
                        pendingDeleteSession = null
                        selectedSession = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_delete_record_button")
                ) {
                    Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSession = null }) {
                    Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
                }
            }
        )
    }
}

@Composable
private fun PersonalBestCard(
    label: String,
    session: StopwatchSession?,
    showCentiseconds: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            1.dp,
            if (session != null) colors.accent.copy(alpha = 0.45f) else colors.divider
        )
    ) {
        BoxWithConstraints {
            val isTight = maxWidth < 104.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTight) 7.dp else 10.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isTight) 10.sp else 11.sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = if (session != null) {
                        TimeFormatter.formatStopwatch(session.elapsedTimeMs, showCentiseconds)
                    } else {
                        stringResource(R.string.empty_time_placeholder)
                    },
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = if (isTight) 19.sp else 24.sp,
                        letterSpacing = 0.7.sp,
                        fontFeatureSettings = "tnum",
                        color = if (session != null) colors.primaryText else colors.secondaryText.copy(alpha = 0.6f)
                    ),
                    maxLines = 1
                )
                Text(
                    text = if (session != null) {
                        TimeFormatter.formatDateUpper(session.sessionTimestamp)
                    } else {
                        "—"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 9.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HistoryRecordCard(
    session: StopwatchSession,
    sessionNumber: Int,
    isPersonalBest: Boolean,
    showCentiseconds: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = if (isPersonalBest) 1.5.dp else 1.dp,
            color = if (isPersonalBest) colors.accent.copy(alpha = 0.55f) else colors.divider
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (session.distance == SprintDistance.CUSTOM && session.targetMeters > 0) {
                            "CUSTOM ${session.targetMeters}M"
                        } else {
                            session.distance.title
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.secondaryAccent,
                            letterSpacing = 1.2.sp
                        )
                    )
                    Text(
                        text = stringResource(R.string.session_number_format, sessionNumber),
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                    )
                }

                AnimatedVisibility(visible = isPersonalBest, enter = fadeIn()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.accent.copy(alpha = 0.16f))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = stringResource(R.string.personal_best_badge),
                            tint = if (colors.isDark) colors.accent else colors.primaryText,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.personal_best_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (colors.isDark) colors.accent else colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                if (session.distance.isGpsTracked && session.effectiveDistanceCm > 0L) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = TimeFormatter.formatCentimeterDistance(session.effectiveDistanceCm),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 34.sp,
                                letterSpacing = 1.4.sp,
                                fontFeatureSettings = "tnum",
                                color = colors.primaryText
                            )
                        )
                        Text(
                            text = "${TimeFormatter.formatDurationCompact(session.elapsedTimeMs)} · ${
                                TimeFormatter.formatPace(session.avgPaceSecPerKm)
                            } /km${if (session.cadenceSpm > 0) " · ${session.cadenceSpm} spm" else ""}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.secondaryAccent,
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${TimeFormatter.formatDateUpper(session.sessionTimestamp)} · ${
                                TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                            }",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.secondaryText,
                                fontSize = 11.sp
                            )
                        )
                    }

                    if (session.routePoints.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 86.dp, height = 62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, colors.divider, RoundedCornerShape(12.dp))
                        ) {
                            RouteTraceCanvas(
                                points = session.routePoints,
                                isActive = false,
                                animationsEnabled = false,
                                compact = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    Text(
                        text = TimeFormatter.formatStopwatch(session.elapsedTimeMs, showCentiseconds),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 36.sp,
                            letterSpacing = 1.5.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.primaryText
                        )
                    )

                    Text(
                        text = "${TimeFormatter.formatDateUpper(session.sessionTimestamp)} · ${
                            TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                        }",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.secondaryText,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            if (!session.notes.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Notes,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = session.notes,
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryState(
    hasAnySessions: Boolean,
    onStartRunning: () -> Unit,
    onShowAll: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AthletimerMark(
                accentColor = colors.accent,
                secondaryColor = colors.secondaryAccent,
                sweepDegrees = 210f,
                modifier = Modifier.size(74.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.history_empty_title),
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 28.sp,
                    letterSpacing = 1.5.sp,
                    color = colors.primaryText
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.history_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (hasAnySessions) {
                OutlinedButton(
                    onClick = onShowAll,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.filter_all))
                }
            } else {
                Button(
                    onClick = onStartRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = if (colors.isDark) colors.background else Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_start_running_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_start_running),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingHistoryState() {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .testTag("history_loading_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = colors.accent,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = stringResource(R.string.history_loading_label),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )
        }
    }
}

@Composable
private fun ProSplitInsightsCard(
    proInsightsUnlocked: Boolean,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    hasSessions: Boolean,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onUnlockClick: () -> Unit,
    onExportCsvClick: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_split_insights_card"),
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            1.dp,
            if (proInsightsUnlocked) colors.accent.copy(alpha = 0.55f) else colors.divider
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.history_pro_splits_title),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.secondaryAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                )
                if (proInsightsUnlocked && hasSessions) {
                    OutlinedButton(
                        onClick = onExportCsvClick,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("export_csv_button")
                    ) {
                        Text(
                            text = stringResource(R.string.reward_export_share_cta),
                            style = MaterialTheme.typography.labelMedium.copy(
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
                Text(
                    text = stringResource(R.string.history_pro_splits_locked),
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )
                val ctaLabel = when {
                    !isNetworkConnected -> stringResource(R.string.ad_status_offline)
                    rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                    rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                    else -> stringResource(R.string.history_pro_splits_unlock)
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
                    }
                    Text(
                        text = ctaLabel,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                val speed100 = best100m?.takeIf { it.elapsedTimeMs > 0 }?.let {
                    100.0 / (it.elapsedTimeMs / 1000.0)
                }
                val speed200 = best200m?.takeIf { it.elapsedTimeMs > 0 }?.let {
                    200.0 / (it.elapsedTimeMs / 1000.0)
                }
                val speed400 = best400m?.takeIf { it.elapsedTimeMs > 0 }?.let {
                    400.0 / (it.elapsedTimeMs / 1000.0)
                }
                if (speed100 == null && speed200 == null && speed400 == null) {
                    Text(
                        text = "Record a 100M, 200M, or 400M sprint to compute peak sprint velocity & 100m split projections.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SplitProjectionPill(
                            label = "100M PACE",
                            value = speed100?.let { String.format(Locale.US, "%.2f m/s", it) } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        SplitProjectionPill(
                            label = "200M/100",
                            value = best200m?.let {
                                String.format(Locale.US, "%.2fs", it.elapsedTimeMs / 2000.0)
                            } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        SplitProjectionPill(
                            label = "400M/100",
                            value = best400m?.let {
                                String.format(Locale.US, "%.2fs", it.elapsedTimeMs / 4000.0)
                            } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitProjectionPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = 9.sp
                ),
                maxLines = 1
            )
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 18.sp,
                    letterSpacing = 0.8.sp,
                    color = colors.primaryText
                ),
                maxLines = 1
            )
        }
    }
}
