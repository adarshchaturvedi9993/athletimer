package com.luckydev.deltarun.widget

import android.content.Context
import android.content.Intent
import com.luckydev.deltarun.DeltaRunApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WeeklyGoalWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_WEEKLY_GOAL)

class TodaySummaryWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_TODAY_SUMMARY)

class TodayDistanceRunsWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_TODAY_DISTANCE_RUNS)

class TodayStepsBurnWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_TODAY_STEPS_BURN)

class DailyStepsWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_DAILY_STEPS)

class CaloriesBurnWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_CALORIES_BURN)

class RelativeEffortWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_RELATIVE_EFFORT)

class ElevationClimbWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_ELEVATION_CLIMB)

class AchievementsWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_ACHIEVEMENTS)

class RacePredictorWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_RACE_PREDICTOR)

class WeeklyStreakWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_WEEKLY_STREAK)

class RoadPrsWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_ROAD_PRS)

class CadenceSpeedWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_CADENCE_SPEED)

class RecoveryVitalsWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_RECOVERY_VITALS)

class LastRunWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_LAST_RUN)

class HydrationWidgetProvider : BaseDataWidgetProvider(DeltaRunWidgetCatalog.ID_HYDRATION) {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val amountMl = when (intent.action) {
            ACTION_ADD_250ML -> 250
            ACTION_ADD_500ML -> 500
            else -> return
        }
        val app = context.applicationContext as? DeltaRunApp ?: return
        val pendingResult = goAsync()
        val hydrationJob = app.container.stopwatchCoordinator.logHydrationMl(amountMl)
        receiverScope.launch {
            try {
                hydrationJob.join()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_ADD_250ML = "com.luckydev.deltarun.widget.ACTION_HYDRATION_250"
        const val ACTION_ADD_500ML = "com.luckydev.deltarun.widget.ACTION_HYDRATION_500"
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
