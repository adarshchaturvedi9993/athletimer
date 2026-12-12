package com.luckydev.athletimer.widget

import android.content.Context
import android.content.Intent
import com.luckydev.athletimer.AthletimerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WeeklyGoalWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_WEEKLY_GOAL)

class TodaySummaryWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_TODAY_SUMMARY)

class TodayDistanceRunsWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_TODAY_DISTANCE_RUNS)

class TodayStepsBurnWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_TODAY_STEPS_BURN)

class DailyStepsWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_DAILY_STEPS)

class CaloriesBurnWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_CALORIES_BURN)

class RelativeEffortWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_RELATIVE_EFFORT)

class ElevationClimbWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_ELEVATION_CLIMB)

class AchievementsWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_ACHIEVEMENTS)

class RacePredictorWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_RACE_PREDICTOR)

class WeeklyStreakWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_WEEKLY_STREAK)

class RoadPrsWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_ROAD_PRS)

class CadenceSpeedWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_CADENCE_SPEED)

class RecoveryVitalsWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_RECOVERY_VITALS)

class LastRunWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_LAST_RUN)

class HydrationWidgetProvider : BaseDataWidgetProvider(AthletimerWidgetCatalog.ID_HYDRATION) {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val amountMl = when (intent.action) {
            ACTION_ADD_250ML -> 250
            ACTION_ADD_500ML -> 500
            else -> return
        }
        val app = context.applicationContext as? AthletimerApp ?: return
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
        const val ACTION_ADD_250ML = "com.luckydev.stopwatch.widget.ACTION_HYDRATION_250"
        const val ACTION_ADD_500ML = "com.luckydev.stopwatch.widget.ACTION_HYDRATION_500"
        private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
