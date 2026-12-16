package com.luckydev.deltarun.data.transfer

import android.util.JsonReader
import android.util.JsonWriter
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.ThemeMode
import com.luckydev.deltarun.domain.model.TickVolume
import com.luckydev.deltarun.engine.SprintStartSequenceController
import com.luckydev.deltarun.map.MapHeatmapOption
import com.luckydev.deltarun.map.MapTerrainOption
import com.luckydev.deltarun.map.MapTypeOption
import com.luckydev.deltarun.map.MapVisualStyle

internal object BackupSettingsJsonCodec {

    private val VALID_DISTANCE_CODES = SprintDistance.entries.mapTo(HashSet()) { it.code }
    private val VALID_THEME_KEYS = ThemeMode.entries.mapTo(HashSet()) { it.key }
    private val VALID_TICK_VOLUME_KEYS = TickVolume.entries.mapTo(HashSet()) { it.key }
    private val VALID_MAP_VISUAL_KEYS = MapVisualStyle.entries.mapTo(HashSet()) { it.key }
    private val VALID_MAP_TYPE_KEYS = MapTypeOption.entries.mapTo(HashSet()) { it.key }
    private val VALID_MAP_HEATMAP_KEYS = MapHeatmapOption.entries.mapTo(HashSet()) { it.key }
    private val VALID_MAP_TERRAIN_KEYS = MapTerrainOption.entries.mapTo(HashSet()) { it.key }

    fun writeSettings(out: JsonWriter, s: AppSettings) {
        out.beginObject()
        out.name("themeMode").value(s.themeMode.key)
        out.name("tickSoundEnabled").value(s.tickSoundEnabled)
        out.name("tickVolume").value(s.tickVolume.key)
        out.name("defaultDistance").value(s.defaultDistance.code)
        out.name("volumeControlsEnabled").value(s.volumeControlsEnabled)
        out.name("volumeAllowWhenMusicPlaying").value(s.volumeAllowWhenMusicPlaying)
        out.name("stopConfirmation").value(s.stopConfirmation)
        out.name("keepScreenAwake").value(s.keepScreenAwake)
        out.name("showCentiseconds").value(s.showCentiseconds)
        out.name("animationsEnabled").value(s.animationsEnabled)
        out.name("hapticFeedbackEnabled").value(s.hapticFeedbackEnabled)
        out.name("customTargetMeters").value(s.customTargetMeters)
        out.name("customTargetTimeSeconds").value(s.customTargetTimeSeconds)
        out.name("customGpsEnabled").value(s.customGpsEnabled)
        out.name("autoPauseEnabled").value(s.autoPauseEnabled)
        out.name("warmUpGuideEnabled").value(s.warmUpGuideEnabled)
        out.name("coolDownGuideEnabled").value(s.coolDownGuideEnabled)
        out.name("voiceCoachEnabled").value(s.voiceCoachEnabled)
        out.name("mapVisualStyle").value(s.mapVisualStyle.key)
        out.name("mapType").value(s.mapType.key)
        out.name("mapHeatmap").value(s.mapHeatmap.key)
        out.name("showPointsOfInterest").value(s.showPointsOfInterest)
        out.name("showBikeLanes").value(s.showBikeLanes)
        out.name("mapTerrain").value(s.mapTerrain.key)
        out.name("autoDownloadOfflineMap").value(s.autoDownloadOfflineMap)
        out.name("offlineMapRadiusKm").value(s.offlineMapRadiusKm)
        out.name("offlineMapWifiOnly").value(s.offlineMapWifiOnly)
        out.name("dailyStepsGoal").value(s.dailyStepsGoal)
        out.name("dailyDistanceGoalMeters").value(s.dailyDistanceGoalMeters)
        out.name("dailyCaloriesGoalKcal").value(s.dailyCaloriesGoalKcal)
        out.name("dailyActiveMinutesGoal").value(s.dailyActiveMinutesGoal)
        out.name("dailyHydrationGoalMl").value(s.dailyHydrationGoalMl)
        out.name("weeklyRunsGoal").value(s.weeklyRunsGoal)
        out.name("weeklyDistanceGoalMeters").value(s.weeklyDistanceGoalMeters)
        out.name("autoCheckUpdates").value(s.autoCheckUpdates)
        out.name("sprintStartSequenceEnabled").value(s.sprintStartSequenceEnabled)
        out.name("sprintStartMarksPauseSec").value(s.sprintStartMarksPauseSec)
        out.endObject()
    }

    fun readSettings(jr: JsonReader): AppSettings {
        val defaults = AppSettings()
        var themeMode = defaults.themeMode
        var tickSoundEnabled = defaults.tickSoundEnabled
        var tickVolume = defaults.tickVolume
        var defaultDistance = defaults.defaultDistance
        var volumeControlsEnabled = defaults.volumeControlsEnabled
        var volumeAllowWhenMusicPlaying = defaults.volumeAllowWhenMusicPlaying
        var stopConfirmation = defaults.stopConfirmation
        var keepScreenAwake = defaults.keepScreenAwake
        var showCentiseconds = defaults.showCentiseconds
        var animationsEnabled = defaults.animationsEnabled
        var hapticFeedbackEnabled = defaults.hapticFeedbackEnabled
        var customTargetMeters = defaults.customTargetMeters
        var customTargetTimeSeconds = defaults.customTargetTimeSeconds
        var customGpsEnabled = defaults.customGpsEnabled
        var autoPauseEnabled = defaults.autoPauseEnabled
        var warmUpGuideEnabled = defaults.warmUpGuideEnabled
        var coolDownGuideEnabled = defaults.coolDownGuideEnabled
        var voiceCoachEnabled = defaults.voiceCoachEnabled
        var mapVisualStyle = defaults.mapVisualStyle
        var mapType = defaults.mapType
        var mapHeatmap = defaults.mapHeatmap
        var showPointsOfInterest = defaults.showPointsOfInterest
        var showBikeLanes = defaults.showBikeLanes
        var mapTerrain = defaults.mapTerrain
        var autoDownloadOfflineMap = defaults.autoDownloadOfflineMap
        var offlineMapRadiusKm = defaults.offlineMapRadiusKm
        var offlineMapWifiOnly = defaults.offlineMapWifiOnly
        var dailyStepsGoal = defaults.dailyStepsGoal
        var dailyDistanceGoalMeters = defaults.dailyDistanceGoalMeters
        var dailyCaloriesGoalKcal = defaults.dailyCaloriesGoalKcal
        var dailyActiveMinutesGoal = defaults.dailyActiveMinutesGoal
        var dailyHydrationGoalMl = defaults.dailyHydrationGoalMl
        var weeklyRunsGoal = defaults.weeklyRunsGoal
        var weeklyDistanceGoalMeters = defaults.weeklyDistanceGoalMeters
        var autoCheckUpdates = defaults.autoCheckUpdates
        var sprintStartSequenceEnabled = defaults.sprintStartSequenceEnabled
        var sprintStartMarksPauseSec = defaults.sprintStartMarksPauseSec

        jr.beginObject()
        while (jr.hasNext()) {
            when (jr.nextName()) {
                "themeMode" -> themeMode = ThemeMode.fromKey(readValidKey(jr, "themeMode", VALID_THEME_KEYS))
                "tickSoundEnabled" -> tickSoundEnabled = jr.nextBoolean()
                "tickVolume" -> tickVolume = TickVolume.fromKey(readValidKey(jr, "tickVolume", VALID_TICK_VOLUME_KEYS))
                "defaultDistance" -> defaultDistance = SprintDistance.fromCode(readValidKey(jr, "defaultDistance", VALID_DISTANCE_CODES))
                "volumeControlsEnabled" -> volumeControlsEnabled = jr.nextBoolean()
                "volumeAllowWhenMusicPlaying" -> volumeAllowWhenMusicPlaying = jr.nextBoolean()
                "stopConfirmation" -> stopConfirmation = jr.nextBoolean()
                "keepScreenAwake" -> keepScreenAwake = jr.nextBoolean()
                "showCentiseconds" -> showCentiseconds = jr.nextBoolean()
                "animationsEnabled" -> animationsEnabled = jr.nextBoolean()
                "hapticFeedbackEnabled" -> hapticFeedbackEnabled = jr.nextBoolean()
                "customTargetMeters" -> customTargetMeters = readIntRange(jr, "customTargetMeters", 0, 100_000)
                "customTargetTimeSeconds" -> customTargetTimeSeconds = readIntRange(jr, "customTargetTimeSeconds", 0, 86_400)
                "customGpsEnabled" -> customGpsEnabled = jr.nextBoolean()
                "autoPauseEnabled" -> autoPauseEnabled = jr.nextBoolean()
                "warmUpGuideEnabled" -> warmUpGuideEnabled = jr.nextBoolean()
                "coolDownGuideEnabled" -> coolDownGuideEnabled = jr.nextBoolean()
                "voiceCoachEnabled" -> voiceCoachEnabled = jr.nextBoolean()
                "mapVisualStyle" -> mapVisualStyle = MapVisualStyle.fromKey(readValidKey(jr, "mapVisualStyle", VALID_MAP_VISUAL_KEYS))
                "mapType" -> mapType = MapTypeOption.fromKey(readValidKey(jr, "mapType", VALID_MAP_TYPE_KEYS))
                "mapHeatmap" -> mapHeatmap = MapHeatmapOption.fromKey(readValidKey(jr, "mapHeatmap", VALID_MAP_HEATMAP_KEYS))
                "showPointsOfInterest" -> showPointsOfInterest = jr.nextBoolean()
                "showBikeLanes" -> showBikeLanes = jr.nextBoolean()
                "mapTerrain" -> mapTerrain = MapTerrainOption.fromKey(readValidKey(jr, "mapTerrain", VALID_MAP_TERRAIN_KEYS))
                "autoDownloadOfflineMap" -> autoDownloadOfflineMap = jr.nextBoolean()
                "offlineMapRadiusKm" -> offlineMapRadiusKm = readIntRange(jr, "offlineMapRadiusKm", 1, 25)
                "offlineMapWifiOnly" -> offlineMapWifiOnly = jr.nextBoolean()
                "dailyStepsGoal" -> dailyStepsGoal = readIntRange(jr, "dailyStepsGoal", 1_000, 100_000)
                "dailyDistanceGoalMeters" -> dailyDistanceGoalMeters = readIntRange(jr, "dailyDistanceGoalMeters", 500, 100_000)
                "dailyCaloriesGoalKcal" -> dailyCaloriesGoalKcal = readIntRange(jr, "dailyCaloriesGoalKcal", 100, 10_000)
                "dailyActiveMinutesGoal" -> dailyActiveMinutesGoal = readIntRange(jr, "dailyActiveMinutesGoal", 10, 600)
                "dailyHydrationGoalMl" -> dailyHydrationGoalMl = readIntRange(jr, "dailyHydrationGoalMl", 500, 10_000)
                "weeklyRunsGoal" -> weeklyRunsGoal = readIntRange(jr, "weeklyRunsGoal", 1, 21)
                "weeklyDistanceGoalMeters" -> weeklyDistanceGoalMeters = readIntRange(jr, "weeklyDistanceGoalMeters", 1_000, 300_000)
                "autoCheckUpdates" -> autoCheckUpdates = jr.nextBoolean()
                "sprintStartSequenceEnabled" -> sprintStartSequenceEnabled = jr.nextBoolean()
                "sprintStartMarksPauseSec" -> sprintStartMarksPauseSec = readIntRange(
                    jr,
                    "sprintStartMarksPauseSec",
                    SprintStartSequenceController.MIN_MARKS_PAUSE_SEC,
                    SprintStartSequenceController.MAX_MARKS_PAUSE_SEC
                )
                else -> jr.skipValue()
            }
        }
        jr.endObject()
        if (customTargetMeters <= 0 && customTargetTimeSeconds <= 0) {
            throw BackupValidationException(
                BackupValidationError.InvalidFormat("Custom run requires target meters or target time.")
            )
        }

        return AppSettings(
            themeMode = themeMode,
            tickSoundEnabled = tickSoundEnabled,
            tickVolume = tickVolume,
            defaultDistance = defaultDistance,
            volumeControlsEnabled = volumeControlsEnabled,
            volumeAllowWhenMusicPlaying = volumeAllowWhenMusicPlaying,
            stopConfirmation = stopConfirmation,
            keepScreenAwake = keepScreenAwake,
            showCentiseconds = showCentiseconds,
            animationsEnabled = animationsEnabled,
            hapticFeedbackEnabled = hapticFeedbackEnabled,
            customTargetMeters = customTargetMeters,
            customTargetTimeSeconds = customTargetTimeSeconds,
            customGpsEnabled = customGpsEnabled,
            autoPauseEnabled = autoPauseEnabled,
            warmUpGuideEnabled = warmUpGuideEnabled,
            coolDownGuideEnabled = coolDownGuideEnabled,
            voiceCoachEnabled = voiceCoachEnabled,
            mapVisualStyle = mapVisualStyle,
            mapType = mapType,
            mapHeatmap = mapHeatmap,
            showPointsOfInterest = showPointsOfInterest,
            showBikeLanes = showBikeLanes,
            mapTerrain = mapTerrain,
            autoDownloadOfflineMap = autoDownloadOfflineMap,
            offlineMapRadiusKm = offlineMapRadiusKm,
            offlineMapWifiOnly = offlineMapWifiOnly,
            dailyStepsGoal = dailyStepsGoal,
            dailyDistanceGoalMeters = dailyDistanceGoalMeters,
            dailyCaloriesGoalKcal = dailyCaloriesGoalKcal,
            dailyActiveMinutesGoal = dailyActiveMinutesGoal,
            dailyHydrationGoalMl = dailyHydrationGoalMl,
            weeklyRunsGoal = weeklyRunsGoal,
            weeklyDistanceGoalMeters = weeklyDistanceGoalMeters,
            autoCheckUpdates = autoCheckUpdates,
            sprintStartSequenceEnabled = sprintStartSequenceEnabled,
            sprintStartMarksPauseSec = sprintStartMarksPauseSec
        )
    }

    private fun readValidKey(jr: JsonReader, field: String, allowed: Set<String>): String {
        val value = jr.nextString()
        if (value !in allowed) {
            throw BackupValidationException(BackupValidationError.InvalidFormat("Invalid $field: $value"))
        }
        return value
    }

    private fun readIntRange(jr: JsonReader, field: String, min: Int, max: Int): Int {
        val value = jr.nextInt()
        if (value !in min..max) {
            throw BackupValidationException(BackupValidationError.InvalidFormat("$field out of range: $value"))
        }
        return value
    }
}
