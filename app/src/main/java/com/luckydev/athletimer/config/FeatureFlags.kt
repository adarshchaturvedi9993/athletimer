package com.luckydev.athletimer.config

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

    @Volatile
    var enableHumanAnatomyRenderer: Boolean = true

    @Volatile
    var enable3DMapView: Boolean = true

    @Volatile
    var enableBannerAds: Boolean = true

    @Volatile
    var enablePostRunInterstitialAds: Boolean = true

    @Volatile
    var enableRewardedAds: Boolean = true

    @Volatile
    var enableAppOpenAds: Boolean = false

    @Volatile
    var enableRewardedInterstitialAds: Boolean = false

    @Volatile
    var enableNativeAds: Boolean = false

    @Volatile
    var preferRewardedOnRunCompleted: Boolean = false

    @Volatile
    var enableWidgetDailySteps: Boolean = true

    @Volatile
    var enableWidgetCaloriesBurn: Boolean = true

    @Volatile
    var enableWidgetRelativeEffort: Boolean = true

    @Volatile
    var enableWidgetElevationClimb: Boolean = true

    @Volatile
    var enableWidgetAchievements: Boolean = true

    @Volatile
    var enableWidgetRacePredictor: Boolean = true

    @Volatile
    var enableWidgetWeeklyStreak: Boolean = true

    @Volatile
    var enableWidgetRoadPrs: Boolean = true

    @Volatile
    var enableWidgetCadenceSpeed: Boolean = true

    @Volatile
    var enableWidgetHydration: Boolean = true

    @Volatile
    var enableWidgetRecoveryVitals: Boolean = true

    @Volatile
    var enableWidgetLastRun: Boolean = true

    fun isProWidgetEnabled(id: String): Boolean = when (id) {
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

    fun resetToDefaults() {
        enableHumanAnatomyRenderer = true
        enable3DMapView = true
        enableBannerAds = true
        enablePostRunInterstitialAds = true
        enableRewardedAds = true
        enableAppOpenAds = false
        enableRewardedInterstitialAds = false
        enableNativeAds = false
        preferRewardedOnRunCompleted = false

        enableWidgetDailySteps = true
        enableWidgetCaloriesBurn = true
        enableWidgetRelativeEffort = true
        enableWidgetElevationClimb = true
        enableWidgetAchievements = true
        enableWidgetRacePredictor = true
        enableWidgetWeeklyStreak = true
        enableWidgetRoadPrs = true
        enableWidgetCadenceSpeed = true
        enableWidgetHydration = true
        enableWidgetRecoveryVitals = true
        enableWidgetLastRun = true
    }

    fun enableAll() {
        enableHumanAnatomyRenderer = true
        enable3DMapView = true
        enableBannerAds = true
        enablePostRunInterstitialAds = true
        enableRewardedAds = true
        enableAppOpenAds = true
        enableRewardedInterstitialAds = true
        enableNativeAds = true
        preferRewardedOnRunCompleted = true

        enableWidgetDailySteps = true
        enableWidgetCaloriesBurn = true
        enableWidgetRelativeEffort = true
        enableWidgetElevationClimb = true
        enableWidgetAchievements = true
        enableWidgetRacePredictor = true
        enableWidgetWeeklyStreak = true
        enableWidgetRoadPrs = true
        enableWidgetCadenceSpeed = true
        enableWidgetHydration = true
        enableWidgetRecoveryVitals = true
        enableWidgetLastRun = true
    }
}
