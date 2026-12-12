package com.luckydev.athletimer.ui.screens.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdsUiState
import com.luckydev.athletimer.config.LocalFeatureFlagsProvider
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.components.ProWidgetsCatalogList
import com.luckydev.athletimer.ui.components.StudioGroupHeader
import com.luckydev.athletimer.ui.components.WeeklyGoalFreeWidgetItem
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import com.luckydev.athletimer.widget.AthletimerWidgetProvider
import com.luckydev.athletimer.widget.AthletimerWidgetSpec
import com.luckydev.athletimer.widget.LongRunTelemetryWidgetProvider
import com.luckydev.athletimer.widget.PersonalBestWidgetProvider
import com.luckydev.athletimer.widget.WeeklyGoalWidgetProvider

@Composable
internal fun SettingsWidgetsSection(
    allSessions: List<StopwatchSession>,
    settings: AppSettings,
    healthConnectState: HealthConnectUiState,
    todayLocalHydrationMl: Int,
    unlockedProWidgetIds: Set<String>,
    stopwatchState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    longestRunSession: StopwatchSession?,
    totalSessionCount: Int,
    adsUiState: AdsUiState,
    onWatchAdToUnlockWidget: (AthletimerWidgetSpec) -> Unit
) {
    val colors = LocalAthletimerColors.current
    val featureFlags = LocalFeatureFlagsProvider.current
    val context = LocalContext.current
    val widgetRequestedMsg = stringResource(R.string.widget_pin_requested)
    val widgetManualMsg = stringResource(R.string.widget_pin_manual)
    val widgetSnapshot = remember(
        allSessions,
        settings,
        healthConnectState,
        todayLocalHydrationMl,
        unlockedProWidgetIds
    ) {
        AthletimerWidgetCatalog.buildTelemetrySnapshot(
            sessions = allSessions,
            settings = settings,
            healthState = healthConnectState,
            localTodayHydrationMl = todayLocalHydrationMl,
            unlockedProWidgetIds = unlockedProWidgetIds
        )
    }

    SettingsSection(title = stringResource(R.string.settings_section_widget)) {
        Text(
            text = stringResource(R.string.widget_studio_subtitle),
            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        StudioGroupHeader(
            title = stringResource(R.string.widget_studio_free_group),
            trailingBadge = stringResource(R.string.widget_free_badge)
        )

        WidgetStudioCard(
            title = stringResource(R.string.widget_compact_name),
            subtitle = stringResource(R.string.widget_description),
            sizeLabel = stringResource(R.string.widget_size_4x2),
            pinLabel = stringResource(R.string.widget_pin_cta),
            onPinClick = {
                requestHomeWidgetPin(
                    context = context,
                    providerClass = AthletimerWidgetProvider::class.java,
                    requestedMsg = widgetRequestedMsg,
                    manualMsg = widgetManualMsg
                )
            },
            testTag = "add_widget_button",
            previewContent = {
                StopwatchWidgetMiniPreview(
                    uiState = stopwatchState,
                    showCentiseconds = settings.showCentiseconds
                )
            }
        )

        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 14.dp))

        WidgetStudioCard(
            title = stringResource(R.string.widget_telemetry_name),
            subtitle = stringResource(R.string.widget_telemetry_description),
            sizeLabel = stringResource(R.string.widget_size_4x2),
            pinLabel = stringResource(R.string.widget_pin_cta),
            onPinClick = {
                requestHomeWidgetPin(
                    context = context,
                    providerClass = LongRunTelemetryWidgetProvider::class.java,
                    requestedMsg = widgetRequestedMsg,
                    manualMsg = widgetManualMsg
                )
            },
            testTag = "add_telemetry_widget_button",
            previewContent = {
                LiveRunWidgetMiniPreview(
                    uiState = stopwatchState,
                    gpsTelemetry = gpsTelemetry
                )
            }
        )

        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 14.dp))

        WidgetStudioCard(
            title = stringResource(R.string.widget_pb_name),
            subtitle = stringResource(R.string.widget_pb_description),
            sizeLabel = stringResource(R.string.widget_size_4x2),
            pinLabel = stringResource(R.string.widget_pin_cta),
            onPinClick = {
                requestHomeWidgetPin(
                    context = context,
                    providerClass = PersonalBestWidgetProvider::class.java,
                    requestedMsg = widgetRequestedMsg,
                    manualMsg = widgetManualMsg
                )
            },
            testTag = "add_pb_widget_button",
            previewContent = {
                TrophyBoardWidgetMiniPreview(
                    best100m = best100m,
                    best200m = best200m,
                    best400m = best400m,
                    longestRunSession = longestRunSession,
                    totalSessionCount = totalSessionCount,
                    showCentiseconds = settings.showCentiseconds
                )
            }
        )

        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 14.dp))

        WeeklyGoalFreeWidgetItem(
            snapshot = widgetSnapshot,
            onPinClick = {
                requestHomeWidgetPin(
                    context = context,
                    providerClass = WeeklyGoalWidgetProvider::class.java,
                    requestedMsg = widgetRequestedMsg,
                    manualMsg = widgetManualMsg
                )
            }
        )

        if (AthletimerWidgetCatalog.enabledProWidgets(featureFlags).isNotEmpty()) {
            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(vertical = 16.dp))

            ProWidgetsCatalogList(
                snapshot = widgetSnapshot,
                unlockedProWidgetIds = unlockedProWidgetIds,
                adsUiState = adsUiState,
                onWatchAdToUnlock = onWatchAdToUnlockWidget,
                onPinWidget = { spec ->
                    requestHomeWidgetPin(
                        context = context,
                        providerClass = spec.providerClass,
                        requestedMsg = widgetRequestedMsg,
                        manualMsg = widgetManualMsg
                    )
                }
            )
        }
    }
}

@Composable
private fun WidgetStudioCard(
    title: String,
    subtitle: String,
    sizeLabel: String,
    pinLabel: String,
    onPinClick: () -> Unit,
    testTag: String,
    previewContent: @Composable () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPinClick)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        previewContent()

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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText)
                    )
                    Surface(
                        color = colors.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = sizeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (colors.isDark) colors.accent else colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp
                            ),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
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

            OutlinedButton(
                onClick = onPinClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircleOutline,
                    contentDescription = "$pinLabel $title",
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = pinLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

private fun requestHomeWidgetPin(
    context: Context,
    providerClass: Class<*>,
    requestedMsg: String,
    manualMsg: String
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, providerClass)
        if (manager.isRequestPinAppWidgetSupported) {
            val accepted = manager.requestPinAppWidget(provider, null, null)
            Toast.makeText(
                context,
                if (accepted) requestedMsg else manualMsg,
                Toast.LENGTH_SHORT
            ).show()
            return
        }
    }
    Toast.makeText(context, manualMsg, Toast.LENGTH_LONG).show()
}
