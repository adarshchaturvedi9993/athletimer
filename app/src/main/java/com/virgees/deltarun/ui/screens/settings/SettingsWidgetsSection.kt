package com.virgees.deltarun.ui.screens.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdsUiState
import com.virgees.deltarun.config.LocalFeatureFlagsProvider
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.components.ProWidgetsCatalogList
import com.virgees.deltarun.ui.components.StudioGroupHeader
import com.virgees.deltarun.ui.components.WeeklyGoalFreeWidgetItem
import com.virgees.deltarun.ui.components.WidgetStudioGridCard
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.TimeFormatter
import com.virgees.deltarun.widget.DeltaRunWidgetCatalog
import com.virgees.deltarun.widget.DeltaRunWidgetProvider
import com.virgees.deltarun.widget.DeltaRunWidgetSpec
import com.virgees.deltarun.widget.LongRunTelemetryWidgetProvider
import com.virgees.deltarun.widget.PersonalBestWidgetProvider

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
    @Suppress("UNUSED_PARAMETER") best200m: StopwatchSession?,
    @Suppress("UNUSED_PARAMETER") best400m: StopwatchSession?,
    @Suppress("UNUSED_PARAMETER") longestRunSession: StopwatchSession?,
    totalSessionCount: Int,
    adsUiState: AdsUiState,
    onWatchAdToUnlockWidget: (DeltaRunWidgetSpec) -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val featureFlags = LocalFeatureFlagsProvider.current
    val context = LocalContext.current
    val widgetRequestedMsg = stringResource(R.string.widget_pin_requested)
    val widgetManualMsg = stringResource(R.string.widget_pin_manual)
    val freeBadge = stringResource(R.string.widget_free_badge)
    val pinLabel = stringResource(R.string.widget_pin_cta)

    val widgetSnapshot = remember(
        allSessions,
        settings,
        healthConnectState,
        todayLocalHydrationMl,
        unlockedProWidgetIds
    ) {
        DeltaRunWidgetCatalog.buildTelemetrySnapshot(
            sessions = allSessions,
            settings = settings,
            healthState = healthConnectState,
            localTodayHydrationMl = todayLocalHydrationMl,
            unlockedProWidgetIds = unlockedProWidgetIds
        )
    }

    val stopwatchValue = TimeFormatter.formatStopwatch(stopwatchState.elapsedMs, settings.showCentiseconds)
    val liveRunValue = if (gpsTelemetry.exactDistanceCm > 0L) {
        TimeFormatter.formatCentimeterDistance(gpsTelemetry.exactDistanceCm).uppercase()
    } else {
        "0.00 KM"
    }
    val pbValue = if (best100m != null) {
        "${TimeFormatter.formatStopwatch(best100m.elapsedTimeMs, settings.showCentiseconds)} PB"
    } else {
        "$totalSessionCount RUNS"
    }

    SettingsSection(title = stringResource(R.string.settings_section_widget)) {
        Text(
            text = stringResource(R.string.widget_studio_subtitle),
            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
            modifier = Modifier.padding(bottom = 10.dp)
        )

        StudioGroupHeader(
            title = stringResource(R.string.widget_studio_free_group)
        )

        // 2x2 Free Widgets Grid matching 29_widget_studio.png
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WidgetStudioGridCard(
                    title = stringResource(R.string.widget_compact_name),
                    metricValue = stopwatchValue,
                    badgeLabel = freeBadge,
                    isLocked = false,
                    isFree = true,
                    ctaLabel = pinLabel,
                    buttonTestTag = "add_widget_pin_button",
                    onClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = DeltaRunWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_widget_button")
                )

                WidgetStudioGridCard(
                    title = stringResource(R.string.widget_telemetry_name),
                    metricValue = liveRunValue,
                    badgeLabel = freeBadge,
                    isLocked = false,
                    isFree = true,
                    ctaLabel = pinLabel,
                    buttonTestTag = "add_telemetry_widget_pin_button",
                    onClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = LongRunTelemetryWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_telemetry_widget_button")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WidgetStudioGridCard(
                    title = stringResource(R.string.widget_pb_name),
                    metricValue = pbValue,
                    badgeLabel = freeBadge,
                    isLocked = false,
                    isFree = true,
                    ctaLabel = pinLabel,
                    buttonTestTag = "add_pb_widget_pin_button",
                    onClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = PersonalBestWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_pb_widget_button")
                )

                WeeklyGoalFreeWidgetItem(
                    snapshot = widgetSnapshot,
                    onPinClick = {
                        requestHomeWidgetPin(
                            context = context,
                            providerClass = com.virgees.deltarun.widget.WeeklyGoalWidgetProvider::class.java,
                            requestedMsg = widgetRequestedMsg,
                            manualMsg = widgetManualMsg
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (DeltaRunWidgetCatalog.enabledProWidgets(featureFlags).isNotEmpty()) {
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
