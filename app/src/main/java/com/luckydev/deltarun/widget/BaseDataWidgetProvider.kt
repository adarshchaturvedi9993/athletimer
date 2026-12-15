package com.luckydev.deltarun.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.luckydev.deltarun.DeltaRunApp
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.FeatureFlagsProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class BaseDataWidgetProvider(
    private val specId: String
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        scope.launch {
            try {
                updateIds(context, appWidgetManager, appWidgetIds, specId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun updateForProvider(
            context: Context,
            providerClass: Class<out AppWidgetProvider>,
            specId: String
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
            if (ids.isEmpty()) return
            scope.launch {
                updateIds(context, manager, ids, specId)
            }
        }

        private suspend fun updateIds(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            specId: String
        ) {
            val app = context.applicationContext as? DeltaRunApp ?: return
            val spec = DeltaRunWidgetCatalog.findById(specId) ?: return
            val snapshot = DeltaRunWidgetCatalog.loadTelemetrySnapshot(app)
            val featureFlags = app.container.featureFlagsProvider
            for (widgetId in appWidgetIds) {
                val views = buildRemoteViews(context, spec, snapshot, featureFlags)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        fun buildRemoteViews(
            context: Context,
            spec: DeltaRunWidgetSpec,
            snapshot: WidgetTelemetrySnapshot,
            featureFlags: FeatureFlagsProvider = DefaultFeatureFlagsProvider
        ): RemoteViews {
            val isEnabled = featureFlags.isWidgetEnabled(spec.id)
            val isUnlocked = isEnabled && DeltaRunWidgetCatalog.isWidgetUnlocked(spec, snapshot.unlockedProWidgetIds)
            if (!isUnlocked) {
                return WidgetProgressRemoteViews.buildLockedRemoteViews(context, spec)
            }

            return when (spec.id) {
                DeltaRunWidgetCatalog.ID_WEEKLY_GOAL -> WidgetProgressRemoteViews.buildWeeklyGoalViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_TODAY_SUMMARY -> WidgetTelemetryRemoteViews.buildTodaySummaryViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_TODAY_DISTANCE_RUNS -> WidgetProgressRemoteViews.buildTodayDistanceRunsViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_TODAY_STEPS_BURN -> WidgetProgressRemoteViews.buildTodayStepsBurnViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_WEEKLY_STREAK -> WidgetProgressRemoteViews.buildWeeklyStreakViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_HYDRATION -> WidgetProgressRemoteViews.buildHydrationViews(context, snapshot)

                DeltaRunWidgetCatalog.ID_DAILY_STEPS -> WidgetProgressRemoteViews.buildDailyStepsViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_CALORIES_BURN -> WidgetProgressRemoteViews.buildCaloriesViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_RELATIVE_EFFORT -> WidgetProgressRemoteViews.buildRelativeEffortViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_ELEVATION_CLIMB -> WidgetProgressRemoteViews.buildElevationViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_ACHIEVEMENTS -> WidgetProgressRemoteViews.buildAchievementsViews(context, snapshot)

                DeltaRunWidgetCatalog.ID_RACE_PREDICTOR -> WidgetTelemetryRemoteViews.buildRacePredictorViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_ROAD_PRS -> WidgetTelemetryRemoteViews.buildRoadPrsViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_CADENCE_SPEED -> WidgetTelemetryRemoteViews.buildCadenceSpeedViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_RECOVERY_VITALS -> WidgetTelemetryRemoteViews.buildRecoveryVitalsViews(context, snapshot)
                DeltaRunWidgetCatalog.ID_LAST_RUN -> WidgetTelemetryRemoteViews.buildLastRunViews(context, snapshot)
                else -> WidgetProgressRemoteViews.buildLockedRemoteViews(context, spec)
            }
        }
    }
}
