package com.luckydev.stopwatch.domain.model

import com.luckydev.stopwatch.map.MapHeatmapOption
import com.luckydev.stopwatch.map.MapTerrainOption
import com.luckydev.stopwatch.map.MapTypeOption
import com.luckydev.stopwatch.map.MapVisualStyle

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class TickVolume(val key: String, val gain: Float) {
    LOW("low", 0.40f),
    MEDIUM("medium", 0.78f),
    HIGH("high", 1.0f);

    companion object {
        fun fromKey(key: String?): TickVolume =
            entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val tickSoundEnabled: Boolean = true,
    val tickVolume: TickVolume = TickVolume.MEDIUM,
    val defaultDistance: SprintDistance = SprintDistance.D100M,
    val volumeControlsEnabled: Boolean = true,
    val volumeAllowWhenMusicPlaying: Boolean = false,
    val stopConfirmation: Boolean = false,
    val keepScreenAwake: Boolean = true,
    val showCentiseconds: Boolean = true,
    val animationsEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val customTargetMeters: Int = 800,
    val customTargetTimeSeconds: Int = 0,
    val customGpsEnabled: Boolean = true,
    val autoPauseEnabled: Boolean = true,
    val warmUpGuideEnabled: Boolean = true,
    val coolDownGuideEnabled: Boolean = true,
    val voiceCoachEnabled: Boolean = true,
    val mapVisualStyle: MapVisualStyle = MapVisualStyle.AUTO,
    val mapType: MapTypeOption = MapTypeOption.STANDARD,
    val mapHeatmap: MapHeatmapOption = MapHeatmapOption.NONE,
    val showPointsOfInterest: Boolean = true,
    val showBikeLanes: Boolean = false,
    val mapTerrain: MapTerrainOption = MapTerrainOption.NONE,
    val autoDownloadOfflineMap: Boolean = false,
    val offlineMapRadiusKm: Int = 3,
    val offlineMapWifiOnly: Boolean = true,
    val dailyStepsGoal: Int = 10_000,
    val dailyDistanceGoalMeters: Int = 5_000,
    val dailyCaloriesGoalKcal: Int = 500,
    val dailyActiveMinutesGoal: Int = 45,
    val dailyHydrationGoalMl: Int = 2_500,
    val weeklyRunsGoal: Int = 4,
    val weeklyDistanceGoalMeters: Int = 20_000,
    val autoCheckUpdates: Boolean = false,
    val sprintStartSequenceEnabled: Boolean = false,
    val sprintStartMarksPauseSec: Int = 4
)
