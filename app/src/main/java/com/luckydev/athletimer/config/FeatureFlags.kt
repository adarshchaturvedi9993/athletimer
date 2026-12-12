package com.luckydev.athletimer.config

import androidx.compose.runtime.staticCompositionLocalOf
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog

/**
 * Centralized feature toggles for selectively disabling major UI/ad/widget modules
 * without deleting implementation code.
 *
 * Default ad setup enables Banner ads, post-run Interstitial ads, and Rewarded ads
 * for Pro unlocks, while keeping App-Open, Rewarded Interstitial, Native, and
 * automatic post-run Rewarded priority disabled by default.
 */
object FeatureFlags {
    const val enableHumanAnatomyRenderer: Boolean = true
    const val enable3DMapView: Boolean = true

    const val enableBannerAds: Boolean = true
    const val enablePostRunInterstitialAds: Boolean = true
    const val enableRewardedAds: Boolean = true
    const val enableAppOpenAds: Boolean = false
    const val enableRewardedInterstitialAds: Boolean = false
    const val enableNativeAds: Boolean = false
    const val preferRewardedOnRunCompleted: Boolean = false

    const val enableWidgetTodaySummary: Boolean = true
    const val enableWidgetTodayDistanceRuns: Boolean = true
    const val enableWidgetTodayStepsBurn: Boolean = true
    const val enableWidgetDailySteps: Boolean = true
    const val enableWidgetCaloriesBurn: Boolean = true
    const val enableWidgetRelativeEffort: Boolean = true
    const val enableWidgetElevationClimb: Boolean = true
    const val enableWidgetAchievements: Boolean = true
    const val enableWidgetRacePredictor: Boolean = true
    const val enableWidgetWeeklyStreak: Boolean = true
    const val enableWidgetRoadPrs: Boolean = true
    const val enableWidgetCadenceSpeed: Boolean = true
    const val enableWidgetHydration: Boolean = true
    const val enableWidgetRecoveryVitals: Boolean = true
    const val enableWidgetLastRun: Boolean = true
}

interface FeatureFlagsProvider {
    val enableHumanAnatomyRenderer: Boolean
    val enable3DMapView: Boolean

    val enableBannerAds: Boolean
    val enablePostRunInterstitialAds: Boolean
    val enableRewardedAds: Boolean
    val enableAppOpenAds: Boolean
    val enableRewardedInterstitialAds: Boolean
    val enableNativeAds: Boolean
    val preferRewardedOnRunCompleted: Boolean

    val enableWidgetTodaySummary: Boolean
    val enableWidgetTodayDistanceRuns: Boolean
    val enableWidgetTodayStepsBurn: Boolean
    val enableWidgetDailySteps: Boolean
    val enableWidgetCaloriesBurn: Boolean
    val enableWidgetRelativeEffort: Boolean
    val enableWidgetElevationClimb: Boolean
    val enableWidgetAchievements: Boolean
    val enableWidgetRacePredictor: Boolean
    val enableWidgetWeeklyStreak: Boolean
    val enableWidgetRoadPrs: Boolean
    val enableWidgetCadenceSpeed: Boolean
    val enableWidgetHydration: Boolean
    val enableWidgetRecoveryVitals: Boolean
    val enableWidgetLastRun: Boolean

    fun isProWidgetEnabled(id: String): Boolean = when (id) {
        AthletimerWidgetCatalog.ID_TODAY_SUMMARY -> enableWidgetTodaySummary
        AthletimerWidgetCatalog.ID_TODAY_DISTANCE_RUNS -> enableWidgetTodayDistanceRuns
        AthletimerWidgetCatalog.ID_TODAY_STEPS_BURN -> enableWidgetTodayStepsBurn
        AthletimerWidgetCatalog.ID_DAILY_STEPS -> enableWidgetDailySteps
        AthletimerWidgetCatalog.ID_CALORIES_BURN -> enableWidgetCaloriesBurn
        AthletimerWidgetCatalog.ID_RELATIVE_EFFORT -> enableWidgetRelativeEffort
        AthletimerWidgetCatalog.ID_ELEVATION_CLIMB -> enableWidgetElevationClimb
        AthletimerWidgetCatalog.ID_ACHIEVEMENTS -> enableWidgetAchievements
        AthletimerWidgetCatalog.ID_RACE_PREDICTOR -> enableWidgetRacePredictor
        AthletimerWidgetCatalog.ID_WEEKLY_STREAK -> enableWidgetWeeklyStreak
        AthletimerWidgetCatalog.ID_ROAD_PRS -> enableWidgetRoadPrs
        AthletimerWidgetCatalog.ID_CADENCE_SPEED -> enableWidgetCadenceSpeed
        AthletimerWidgetCatalog.ID_HYDRATION -> enableWidgetHydration
        AthletimerWidgetCatalog.ID_RECOVERY_VITALS -> enableWidgetRecoveryVitals
        AthletimerWidgetCatalog.ID_LAST_RUN -> enableWidgetLastRun
        else -> true
    }

    fun isWidgetEnabled(id: String): Boolean {
        val spec = AthletimerWidgetCatalog.findById(id) ?: return false
        return if (spec.isFree) true else isProWidgetEnabled(id)
    }
}

object DefaultFeatureFlagsProvider : FeatureFlagsProvider {
    override val enableHumanAnatomyRenderer: Boolean = FeatureFlags.enableHumanAnatomyRenderer
    override val enable3DMapView: Boolean = FeatureFlags.enable3DMapView

    override val enableBannerAds: Boolean = FeatureFlags.enableBannerAds
    override val enablePostRunInterstitialAds: Boolean = FeatureFlags.enablePostRunInterstitialAds
    override val enableRewardedAds: Boolean = FeatureFlags.enableRewardedAds
    override val enableAppOpenAds: Boolean = FeatureFlags.enableAppOpenAds
    override val enableRewardedInterstitialAds: Boolean = FeatureFlags.enableRewardedInterstitialAds
    override val enableNativeAds: Boolean = FeatureFlags.enableNativeAds
    override val preferRewardedOnRunCompleted: Boolean = FeatureFlags.preferRewardedOnRunCompleted

    override val enableWidgetTodaySummary: Boolean = FeatureFlags.enableWidgetTodaySummary
    override val enableWidgetTodayDistanceRuns: Boolean = FeatureFlags.enableWidgetTodayDistanceRuns
    override val enableWidgetTodayStepsBurn: Boolean = FeatureFlags.enableWidgetTodayStepsBurn
    override val enableWidgetDailySteps: Boolean = FeatureFlags.enableWidgetDailySteps
    override val enableWidgetCaloriesBurn: Boolean = FeatureFlags.enableWidgetCaloriesBurn
    override val enableWidgetRelativeEffort: Boolean = FeatureFlags.enableWidgetRelativeEffort
    override val enableWidgetElevationClimb: Boolean = FeatureFlags.enableWidgetElevationClimb
    override val enableWidgetAchievements: Boolean = FeatureFlags.enableWidgetAchievements
    override val enableWidgetRacePredictor: Boolean = FeatureFlags.enableWidgetRacePredictor
    override val enableWidgetWeeklyStreak: Boolean = FeatureFlags.enableWidgetWeeklyStreak
    override val enableWidgetRoadPrs: Boolean = FeatureFlags.enableWidgetRoadPrs
    override val enableWidgetCadenceSpeed: Boolean = FeatureFlags.enableWidgetCadenceSpeed
    override val enableWidgetHydration: Boolean = FeatureFlags.enableWidgetHydration
    override val enableWidgetRecoveryVitals: Boolean = FeatureFlags.enableWidgetRecoveryVitals
    override val enableWidgetLastRun: Boolean = FeatureFlags.enableWidgetLastRun
}

val LocalFeatureFlagsProvider = staticCompositionLocalOf<FeatureFlagsProvider> {
    DefaultFeatureFlagsProvider
}
