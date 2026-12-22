package com.virgees.deltarun.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.ThemeMode
import com.virgees.deltarun.domain.model.TickVolume
import com.virgees.deltarun.engine.SprintStartSequenceController
import com.virgees.deltarun.map.MapHeatmapOption
import com.virgees.deltarun.map.MapTerrainOption
import com.virgees.deltarun.map.MapTypeOption
import com.virgees.deltarun.map.MapVisualStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "deltarun_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

data class InterruptedSessionSnapshot(
    val distance: SprintDistance,
    val elapsedMs: Long,
    val wasRunning: Boolean,
    val customTargetMeters: Int = 0,
    val customTargetTimeSeconds: Int = 0,
    val customGpsEnabled: Boolean = false,
    val distanceCm: Long = 0L
)

interface UserPreferencesRepository {
    val settingsFlow: Flow<AppSettings>
    val hasPromptedInitialPermissionsFlow: Flow<Boolean>
    val hasPromptedHealthActivityFlow: Flow<Boolean>
    val hasPromptedVolumeMusicControlFlow: Flow<Boolean>
    val unlockedProWidgetsFlow: Flow<Set<String>>
    val unlockedShareTemplatesFlow: Flow<Set<String>>
    val todayLocalHydrationFlow: Flow<Pair<String, Int>>
    val acceptedLegalVersionFlow: Flow<Int>
    val lastUpdateCheckEpochMsFlow: Flow<Long>
    val lastSeenVersionCodeFlow: Flow<Int>
    val syncedHealthConnectSessionIdsFlow: Flow<Set<String>>

    suspend fun getInitialSettings(): AppSettings
    suspend fun setAcceptedLegalVersion(version: Int)
    suspend fun setAutoCheckUpdates(enabled: Boolean)
    suspend fun getLastUpdateCheckEpochMs(): Long
    suspend fun setLastUpdateCheckEpochMs(epochMs: Long)
    suspend fun getLastSeenVersionCode(): Int
    suspend fun setLastSeenVersionCode(versionCode: Int)
    suspend fun getLastAppOpenShownAtMs(): Long
    suspend fun setLastAppOpenShownAtMs(timestampMs: Long)
    suspend fun getSyncedHealthConnectSessionIds(): Set<String>
    suspend fun markHealthConnectSessionsSynced(sessionIds: Set<Long>)
    suspend fun getLastDailyHealthSyncEpochMs(): Long
    suspend fun setLastDailyHealthSyncEpochMs(epochMs: Long)
    suspend fun unlockProWidget(widgetId: String)
    suspend fun getUnlockedProWidgets(): Set<String>
    suspend fun unlockShareTemplate(templateId: String)
    suspend fun getUnlockedShareTemplates(): Set<String>
    suspend fun readTodayLocalHydrationMl(todayIso: String): Int
    suspend fun addTodayLocalHydrationMl(amountMl: Int, todayIso: String): Int
    suspend fun markInitialPermissionsPrompted()
    suspend fun markHealthActivityPrompted()
    suspend fun markVolumeMusicControlPrompted()
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setTickSoundEnabled(enabled: Boolean)
    suspend fun setTickVolume(volume: TickVolume)
    suspend fun setDefaultDistance(distance: SprintDistance)
    suspend fun setVolumeControlsEnabled(enabled: Boolean)
    suspend fun setVolumeAllowWhenMusicPlaying(allowed: Boolean)
    suspend fun setStopConfirmation(enabled: Boolean)
    suspend fun setKeepScreenAwake(enabled: Boolean)
    suspend fun setShowCentiseconds(enabled: Boolean)
    suspend fun setAnimationsEnabled(enabled: Boolean)
    suspend fun setHapticFeedbackEnabled(enabled: Boolean)
    suspend fun setCustomRunConfig(targetMeters: Int, gpsEnabled: Boolean, targetTimeSeconds: Int = 0)
    suspend fun setAutoPauseEnabled(enabled: Boolean)
    suspend fun setWarmUpGuideEnabled(enabled: Boolean)
    suspend fun setCoolDownGuideEnabled(enabled: Boolean)
    suspend fun setVoiceCoachEnabled(enabled: Boolean)
    suspend fun setSprintStartSequenceEnabled(enabled: Boolean)
    suspend fun setSprintStartMarksPauseSec(seconds: Int)
    suspend fun setMapVisualStyle(style: MapVisualStyle)
    suspend fun setMapType(type: MapTypeOption)
    suspend fun setMapHeatmap(heatmap: MapHeatmapOption)
    suspend fun setShowPointsOfInterest(enabled: Boolean)
    suspend fun setShowBikeLanes(enabled: Boolean)
    suspend fun setMapTerrain(terrain: MapTerrainOption)
    suspend fun setAutoDownloadOfflineMap(enabled: Boolean)
    suspend fun setOfflineMapRadiusKm(radiusKm: Int)
    suspend fun setOfflineMapWifiOnly(wifiOnly: Boolean)
    suspend fun setDailyFitnessGoals(
        stepsGoal: Int,
        distanceGoalMeters: Int,
        caloriesGoalKcal: Int,
        activeMinutesGoal: Int,
        hydrationGoalMl: Int,
        weeklyRunsGoal: Int? = null,
        weeklyDistanceGoalMeters: Int? = null
    )
    suspend fun resetSettings()
    suspend fun restoreSettings(settings: AppSettings)
    suspend fun clearAll()
    suspend fun saveActiveSessionCheckpoint(
        distance: SprintDistance,
        accumulatedMs: Long,
        startedElapsedRealtimeMs: Long,
        isRunning: Boolean,
        customTargetMeters: Int = 0,
        customTargetTimeSeconds: Int = 0,
        customGpsEnabled: Boolean = false,
        distanceCm: Long = 0L
    )
    suspend fun clearActiveSessionCheckpoint()
    suspend fun readInterruptedSession(currentElapsedRealtimeMs: Long): InterruptedSessionSnapshot?
}

class PreferencesRepository(private val context: Context) : UserPreferencesRepository {
    private val Keys = PreferencesKeys

    override val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            tickSoundEnabled = prefs[Keys.TICK_SOUND_ENABLED] ?: true,
            tickVolume = TickVolume.fromKey(prefs[Keys.TICK_VOLUME]),
            defaultDistance = SprintDistance.fromCode(prefs[Keys.DEFAULT_DISTANCE]),
            volumeControlsEnabled = prefs[Keys.VOLUME_CONTROLS_ENABLED] ?: true,
            volumeAllowWhenMusicPlaying = prefs[Keys.VOLUME_ALLOW_WHEN_MUSIC_PLAYING] ?: false,
            stopConfirmation = prefs[Keys.STOP_CONFIRMATION] ?: false,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
            showCentiseconds = prefs[Keys.SHOW_CENTISECONDS] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
            customTargetTimeSeconds = (prefs[Keys.CUSTOM_TARGET_TIME_SECONDS] ?: 0).coerceIn(0, 86_400),
            customTargetMeters = normalizeCustomMeters(
                rawMeters = prefs[Keys.CUSTOM_TARGET_METERS] ?: 800,
                clampedTimeSec = (prefs[Keys.CUSTOM_TARGET_TIME_SECONDS] ?: 0).coerceIn(0, 86_400)
            ),
            customGpsEnabled = prefs[Keys.CUSTOM_GPS_ENABLED] ?: true,
            autoPauseEnabled = prefs[Keys.AUTO_PAUSE_ENABLED] ?: true,
            warmUpGuideEnabled = prefs[Keys.WARM_UP_GUIDE_ENABLED] ?: false,
            coolDownGuideEnabled = prefs[Keys.COOL_DOWN_GUIDE_ENABLED] ?: false,
            voiceCoachEnabled = prefs[Keys.VOICE_COACH_ENABLED] ?: true,
            mapVisualStyle = MapVisualStyle.fromKey(prefs[Keys.MAP_VISUAL_STYLE]),
            mapType = MapTypeOption.fromKey(prefs[Keys.MAP_TYPE]),
            mapHeatmap = MapHeatmapOption.fromKey(prefs[Keys.MAP_HEATMAP]),
            showPointsOfInterest = prefs[Keys.SHOW_POINTS_OF_INTEREST] ?: true,
            showBikeLanes = prefs[Keys.SHOW_BIKE_LANES] ?: false,
            mapTerrain = MapTerrainOption.fromKey(prefs[Keys.MAP_TERRAIN]),
            autoDownloadOfflineMap = prefs[Keys.AUTO_DOWNLOAD_OFFLINE_MAP] ?: false,
            offlineMapRadiusKm = (prefs[Keys.OFFLINE_MAP_RADIUS_KM] ?: 3).coerceIn(1, 25),
            offlineMapWifiOnly = prefs[Keys.OFFLINE_MAP_WIFI_ONLY] ?: true,
            dailyStepsGoal = (prefs[Keys.DAILY_STEPS_GOAL] ?: 10_000).coerceIn(1_000, 100_000),
            dailyDistanceGoalMeters = (prefs[Keys.DAILY_DISTANCE_GOAL_METERS] ?: 5_000).coerceIn(500, 100_000),
            dailyCaloriesGoalKcal = (prefs[Keys.DAILY_CALORIES_GOAL_KCAL] ?: 500).coerceIn(100, 10_000),
            dailyActiveMinutesGoal = (prefs[Keys.DAILY_ACTIVE_MINUTES_GOAL] ?: 45).coerceIn(10, 600),
            dailyHydrationGoalMl = (prefs[Keys.DAILY_HYDRATION_GOAL_ML] ?: 2_500).coerceIn(500, 10_000),
            weeklyRunsGoal = (prefs[Keys.WEEKLY_RUNS_GOAL] ?: 4).coerceIn(1, 21),
            weeklyDistanceGoalMeters = (prefs[Keys.WEEKLY_DISTANCE_GOAL_METERS] ?: 20_000).coerceIn(1_000, 300_000),
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: false,
            sprintStartSequenceEnabled = prefs[Keys.SPRINT_START_SEQUENCE_ENABLED] ?: false,
            sprintStartMarksPauseSec = SprintStartSequenceController.clampMarksPauseSec(
                prefs[Keys.SPRINT_START_MARKS_PAUSE_SEC] ?: SprintStartSequenceController.DEFAULT_MARKS_PAUSE_SEC
            )
        )
    }

    override val hasPromptedInitialPermissionsFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.HAS_PROMPTED_INITIAL_PERMISSIONS] ?: false
    }

    override val hasPromptedHealthActivityFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.HAS_PROMPTED_HEALTH_ACTIVITY] ?: false
    }

    override val hasPromptedVolumeMusicControlFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.HAS_PROMPTED_VOLUME_MUSIC_CONTROL] ?: false
    }

    override val unlockedProWidgetsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.UNLOCKED_PRO_WIDGETS] ?: emptySet()
    }

    override val unlockedShareTemplatesFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.UNLOCKED_SHARE_TEMPLATES] ?: emptySet()
    }

    override val todayLocalHydrationFlow: Flow<Pair<String, Int>> = context.dataStore.data.map { prefs ->
        (prefs[Keys.TODAY_HYDRATION_DATE] ?: "") to (prefs[Keys.TODAY_HYDRATION_ML] ?: 0)
    }

    override val acceptedLegalVersionFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACCEPTED_LEGAL_VERSION] ?: 0
    }

    override val lastUpdateCheckEpochMsFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_UPDATE_CHECK_EPOCH_MS] ?: 0L
    }

    override val lastSeenVersionCodeFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0
    }

    override val syncedHealthConnectSessionIdsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.SYNCED_HC_SESSION_IDS] ?: emptySet()
    }

    override suspend fun getInitialSettings(): AppSettings = settingsFlow.first()

    override suspend fun setAcceptedLegalVersion(version: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCEPTED_LEGAL_VERSION] = version
        }
    }

    override suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_CHECK_UPDATES] = enabled
        }
    }

    override suspend fun getLastUpdateCheckEpochMs(): Long =
        context.dataStore.data.first()[Keys.LAST_UPDATE_CHECK_EPOCH_MS] ?: 0L

    override suspend fun setLastUpdateCheckEpochMs(epochMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_UPDATE_CHECK_EPOCH_MS] = epochMs.coerceAtLeast(0L)
        }
    }

    override suspend fun getLastSeenVersionCode(): Int =
        context.dataStore.data.first()[Keys.LAST_SEEN_VERSION_CODE] ?: 0

    override suspend fun setLastSeenVersionCode(versionCode: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_VERSION_CODE] = versionCode.coerceAtLeast(0)
        }
    }

    override suspend fun getLastAppOpenShownAtMs(): Long =
        context.dataStore.data.first()[Keys.LAST_APP_OPEN_SHOWN_AT_MS] ?: 0L

    override suspend fun setLastAppOpenShownAtMs(timestampMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_APP_OPEN_SHOWN_AT_MS] = timestampMs.coerceAtLeast(0L)
        }
    }

    override suspend fun getSyncedHealthConnectSessionIds(): Set<String> =
        context.dataStore.data.first()[Keys.SYNCED_HC_SESSION_IDS] ?: emptySet()

    override suspend fun markHealthConnectSessionsSynced(sessionIds: Set<Long>) {
        if (sessionIds.isEmpty()) return
        val encoded = sessionIds.mapTo(HashSet()) { it.toString() }
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SYNCED_HC_SESSION_IDS] ?: emptySet()
            prefs[Keys.SYNCED_HC_SESSION_IDS] = current + encoded
        }
    }

    override suspend fun getLastDailyHealthSyncEpochMs(): Long =
        context.dataStore.data.first()[Keys.LAST_DAILY_HC_SYNC_EPOCH_MS] ?: 0L

    override suspend fun setLastDailyHealthSyncEpochMs(epochMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_DAILY_HC_SYNC_EPOCH_MS] = epochMs.coerceAtLeast(0L)
        }
    }

    override suspend fun unlockProWidget(widgetId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_PRO_WIDGETS] ?: emptySet()
            prefs[Keys.UNLOCKED_PRO_WIDGETS] = current + widgetId
        }
    }

    override suspend fun getUnlockedProWidgets(): Set<String> {
        return context.dataStore.data.first()[Keys.UNLOCKED_PRO_WIDGETS] ?: emptySet()
    }

    override suspend fun unlockShareTemplate(templateId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_SHARE_TEMPLATES] ?: emptySet()
            prefs[Keys.UNLOCKED_SHARE_TEMPLATES] = current + templateId
        }
    }

    override suspend fun getUnlockedShareTemplates(): Set<String> {
        return context.dataStore.data.first()[Keys.UNLOCKED_SHARE_TEMPLATES] ?: emptySet()
    }

    override suspend fun readTodayLocalHydrationMl(todayIso: String): Int {
        val prefs = context.dataStore.data.first()
        return if (prefs[Keys.TODAY_HYDRATION_DATE] == todayIso) {
            (prefs[Keys.TODAY_HYDRATION_ML] ?: 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    override suspend fun addTodayLocalHydrationMl(amountMl: Int, todayIso: String): Int {
        var updatedTotal = 0
        context.dataStore.edit { prefs ->
            val existing = if (prefs[Keys.TODAY_HYDRATION_DATE] == todayIso) {
                (prefs[Keys.TODAY_HYDRATION_ML] ?: 0).coerceAtLeast(0)
            } else {
                0
            }
            updatedTotal = (existing + amountMl).coerceIn(0, 20_000)
            prefs[Keys.TODAY_HYDRATION_DATE] = todayIso
            prefs[Keys.TODAY_HYDRATION_ML] = updatedTotal
        }
        return updatedTotal
    }

    override suspend fun markInitialPermissionsPrompted() {
        context.dataStore.edit {
            it[Keys.HAS_PROMPTED_INITIAL_PERMISSIONS] = true
        }
    }

    override suspend fun markHealthActivityPrompted() {
        context.dataStore.edit {
            it[Keys.HAS_PROMPTED_HEALTH_ACTIVITY] = true
        }
    }

    override suspend fun markVolumeMusicControlPrompted() {
        context.dataStore.edit {
            it[Keys.HAS_PROMPTED_VOLUME_MUSIC_CONTROL] = true
        }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    override suspend fun setTickSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TICK_SOUND_ENABLED] = enabled }
    }

    override suspend fun setTickVolume(volume: TickVolume) {
        context.dataStore.edit { it[Keys.TICK_VOLUME] = volume.key }
    }

    override suspend fun setDefaultDistance(distance: SprintDistance) {
        context.dataStore.edit { it[Keys.DEFAULT_DISTANCE] = distance.code }
    }

    override suspend fun setVolumeControlsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOLUME_CONTROLS_ENABLED] = enabled }
    }

    override suspend fun setVolumeAllowWhenMusicPlaying(allowed: Boolean) {
        context.dataStore.edit { it[Keys.VOLUME_ALLOW_WHEN_MUSIC_PLAYING] = allowed }
    }

    override suspend fun setStopConfirmation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STOP_CONFIRMATION] = enabled }
    }

    override suspend fun setKeepScreenAwake(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_AWAKE] = enabled }
    }

    override suspend fun setShowCentiseconds(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_CENTISECONDS] = enabled }
    }

    override suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    override suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    override suspend fun setCustomRunConfig(
        targetMeters: Int,
        gpsEnabled: Boolean,
        targetTimeSeconds: Int
    ) {
        val clampedTime = targetTimeSeconds.coerceIn(0, 86_400)
        val clampedMeters = normalizeCustomMeters(targetMeters, clampedTime)
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_TARGET_METERS] = clampedMeters
            prefs[Keys.CUSTOM_TARGET_TIME_SECONDS] = clampedTime
            prefs[Keys.CUSTOM_GPS_ENABLED] = gpsEnabled
        }
    }

    override suspend fun setAutoPauseEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PAUSE_ENABLED] = enabled }
    }

    override suspend fun setWarmUpGuideEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WARM_UP_GUIDE_ENABLED] = enabled }
    }

    override suspend fun setCoolDownGuideEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COOL_DOWN_GUIDE_ENABLED] = enabled }
    }

    override suspend fun setVoiceCoachEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VOICE_COACH_ENABLED] = enabled }
    }

    override suspend fun setSprintStartSequenceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SPRINT_START_SEQUENCE_ENABLED] = enabled }
    }

    override suspend fun setSprintStartMarksPauseSec(seconds: Int) {
        context.dataStore.edit {
            it[Keys.SPRINT_START_MARKS_PAUSE_SEC] = SprintStartSequenceController.clampMarksPauseSec(seconds)
        }
    }

    override suspend fun setMapVisualStyle(style: MapVisualStyle) {
        context.dataStore.edit { it[Keys.MAP_VISUAL_STYLE] = style.key }
    }

    override suspend fun setMapType(type: MapTypeOption) {
        context.dataStore.edit { it[Keys.MAP_TYPE] = type.key }
    }

    override suspend fun setMapHeatmap(heatmap: MapHeatmapOption) {
        context.dataStore.edit { it[Keys.MAP_HEATMAP] = heatmap.key }
    }

    override suspend fun setShowPointsOfInterest(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_POINTS_OF_INTEREST] = enabled }
    }

    override suspend fun setShowBikeLanes(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_BIKE_LANES] = enabled }
    }

    override suspend fun setMapTerrain(terrain: MapTerrainOption) {
        context.dataStore.edit { it[Keys.MAP_TERRAIN] = terrain.key }
    }

    override suspend fun setAutoDownloadOfflineMap(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DOWNLOAD_OFFLINE_MAP] = enabled }
    }

    override suspend fun setOfflineMapRadiusKm(radiusKm: Int) {
        context.dataStore.edit { it[Keys.OFFLINE_MAP_RADIUS_KM] = radiusKm.coerceIn(1, 25) }
    }

    override suspend fun setOfflineMapWifiOnly(wifiOnly: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_MAP_WIFI_ONLY] = wifiOnly }
    }

    override suspend fun setDailyFitnessGoals(
        stepsGoal: Int,
        distanceGoalMeters: Int,
        caloriesGoalKcal: Int,
        activeMinutesGoal: Int,
        hydrationGoalMl: Int,
        weeklyRunsGoal: Int?,
        weeklyDistanceGoalMeters: Int?
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DAILY_STEPS_GOAL] = stepsGoal.coerceIn(1_000, 100_000)
            prefs[Keys.DAILY_DISTANCE_GOAL_METERS] = distanceGoalMeters.coerceIn(500, 100_000)
            prefs[Keys.DAILY_CALORIES_GOAL_KCAL] = caloriesGoalKcal.coerceIn(100, 10_000)
            prefs[Keys.DAILY_ACTIVE_MINUTES_GOAL] = activeMinutesGoal.coerceIn(10, 600)
            prefs[Keys.DAILY_HYDRATION_GOAL_ML] = hydrationGoalMl.coerceIn(500, 10_000)
            if (weeklyRunsGoal != null) {
                prefs[Keys.WEEKLY_RUNS_GOAL] = weeklyRunsGoal.coerceIn(1, 21)
            }
            if (weeklyDistanceGoalMeters != null) {
                prefs[Keys.WEEKLY_DISTANCE_GOAL_METERS] = weeklyDistanceGoalMeters.coerceIn(1_000, 300_000)
            }
        }
    }

    override suspend fun resetSettings() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.THEME_MODE)
            prefs.remove(Keys.TICK_SOUND_ENABLED)
            prefs.remove(Keys.TICK_VOLUME)
            prefs.remove(Keys.DEFAULT_DISTANCE)
            prefs.remove(Keys.VOLUME_CONTROLS_ENABLED)
            prefs.remove(Keys.VOLUME_ALLOW_WHEN_MUSIC_PLAYING)
            prefs.remove(Keys.STOP_CONFIRMATION)
            prefs.remove(Keys.KEEP_SCREEN_AWAKE)
            prefs.remove(Keys.SHOW_CENTISECONDS)
            prefs.remove(Keys.ANIMATIONS_ENABLED)
            prefs.remove(Keys.HAPTIC_FEEDBACK_ENABLED)
            prefs.remove(Keys.CUSTOM_TARGET_METERS)
            prefs.remove(Keys.CUSTOM_TARGET_TIME_SECONDS)
            prefs.remove(Keys.CUSTOM_GPS_ENABLED)
            prefs.remove(Keys.AUTO_PAUSE_ENABLED)
            prefs.remove(Keys.WARM_UP_GUIDE_ENABLED)
            prefs.remove(Keys.COOL_DOWN_GUIDE_ENABLED)
            prefs.remove(Keys.VOICE_COACH_ENABLED)
            prefs.remove(Keys.MAP_VISUAL_STYLE)
            prefs.remove(Keys.MAP_TYPE)
            prefs.remove(Keys.MAP_HEATMAP)
            prefs.remove(Keys.SHOW_POINTS_OF_INTEREST)
            prefs.remove(Keys.SHOW_BIKE_LANES)
            prefs.remove(Keys.MAP_TERRAIN)
            prefs.remove(Keys.AUTO_DOWNLOAD_OFFLINE_MAP)
            prefs.remove(Keys.OFFLINE_MAP_RADIUS_KM)
            prefs.remove(Keys.OFFLINE_MAP_WIFI_ONLY)
            prefs.remove(Keys.DAILY_STEPS_GOAL)
            prefs.remove(Keys.DAILY_DISTANCE_GOAL_METERS)
            prefs.remove(Keys.DAILY_CALORIES_GOAL_KCAL)
            prefs.remove(Keys.DAILY_ACTIVE_MINUTES_GOAL)
            prefs.remove(Keys.DAILY_HYDRATION_GOAL_ML)
            prefs.remove(Keys.WEEKLY_RUNS_GOAL)
            prefs.remove(Keys.WEEKLY_DISTANCE_GOAL_METERS)
            prefs.remove(Keys.AUTO_CHECK_UPDATES)
            prefs.remove(Keys.SPRINT_START_SEQUENCE_ENABLED)
            prefs.remove(Keys.SPRINT_START_MARKS_PAUSE_SEC)
        }
    }

    override suspend fun restoreSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.key
            prefs[Keys.TICK_SOUND_ENABLED] = settings.tickSoundEnabled
            prefs[Keys.TICK_VOLUME] = settings.tickVolume.key
            prefs[Keys.DEFAULT_DISTANCE] = settings.defaultDistance.code
            prefs[Keys.VOLUME_CONTROLS_ENABLED] = settings.volumeControlsEnabled
            prefs[Keys.VOLUME_ALLOW_WHEN_MUSIC_PLAYING] = settings.volumeAllowWhenMusicPlaying
            prefs[Keys.STOP_CONFIRMATION] = settings.stopConfirmation
            prefs[Keys.KEEP_SCREEN_AWAKE] = settings.keepScreenAwake
            prefs[Keys.SHOW_CENTISECONDS] = settings.showCentiseconds
            prefs[Keys.ANIMATIONS_ENABLED] = settings.animationsEnabled
            prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = settings.hapticFeedbackEnabled
            val restoredTime = settings.customTargetTimeSeconds.coerceIn(0, 86_400)
            prefs[Keys.CUSTOM_TARGET_TIME_SECONDS] = restoredTime
            prefs[Keys.CUSTOM_TARGET_METERS] = normalizeCustomMeters(settings.customTargetMeters, restoredTime)
            prefs[Keys.CUSTOM_GPS_ENABLED] = settings.customGpsEnabled
            prefs[Keys.AUTO_PAUSE_ENABLED] = settings.autoPauseEnabled
            prefs[Keys.WARM_UP_GUIDE_ENABLED] = settings.warmUpGuideEnabled
            prefs[Keys.COOL_DOWN_GUIDE_ENABLED] = settings.coolDownGuideEnabled
            prefs[Keys.VOICE_COACH_ENABLED] = settings.voiceCoachEnabled
            prefs[Keys.MAP_VISUAL_STYLE] = settings.mapVisualStyle.key
            prefs[Keys.MAP_TYPE] = settings.mapType.key
            prefs[Keys.MAP_HEATMAP] = settings.mapHeatmap.key
            prefs[Keys.SHOW_POINTS_OF_INTEREST] = settings.showPointsOfInterest
            prefs[Keys.SHOW_BIKE_LANES] = settings.showBikeLanes
            prefs[Keys.MAP_TERRAIN] = settings.mapTerrain.key
            prefs[Keys.AUTO_DOWNLOAD_OFFLINE_MAP] = settings.autoDownloadOfflineMap
            prefs[Keys.OFFLINE_MAP_RADIUS_KM] = settings.offlineMapRadiusKm.coerceIn(1, 25)
            prefs[Keys.OFFLINE_MAP_WIFI_ONLY] = settings.offlineMapWifiOnly
            prefs[Keys.DAILY_STEPS_GOAL] = settings.dailyStepsGoal.coerceIn(1_000, 100_000)
            prefs[Keys.DAILY_DISTANCE_GOAL_METERS] = settings.dailyDistanceGoalMeters.coerceIn(500, 100_000)
            prefs[Keys.DAILY_CALORIES_GOAL_KCAL] = settings.dailyCaloriesGoalKcal.coerceIn(100, 10_000)
            prefs[Keys.DAILY_ACTIVE_MINUTES_GOAL] = settings.dailyActiveMinutesGoal.coerceIn(10, 600)
            prefs[Keys.DAILY_HYDRATION_GOAL_ML] = settings.dailyHydrationGoalMl.coerceIn(500, 10_000)
            prefs[Keys.WEEKLY_RUNS_GOAL] = settings.weeklyRunsGoal.coerceIn(1, 21)
            prefs[Keys.WEEKLY_DISTANCE_GOAL_METERS] = settings.weeklyDistanceGoalMeters.coerceIn(1_000, 300_000)
            prefs[Keys.AUTO_CHECK_UPDATES] = settings.autoCheckUpdates
            prefs[Keys.SPRINT_START_SEQUENCE_ENABLED] = settings.sprintStartSequenceEnabled
            prefs[Keys.SPRINT_START_MARKS_PAUSE_SEC] = SprintStartSequenceController.clampMarksPauseSec(
                settings.sprintStartMarksPauseSec
            )
        }
    }

    override suspend fun clearAll() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }

    override suspend fun saveActiveSessionCheckpoint(
        distance: SprintDistance,
        accumulatedMs: Long,
        startedElapsedRealtimeMs: Long,
        isRunning: Boolean,
        customTargetMeters: Int,
        customTargetTimeSeconds: Int,
        customGpsEnabled: Boolean,
        distanceCm: Long
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_ACTIVE_SESSION] = true
            prefs[Keys.ACTIVE_DISTANCE] = distance.code
            prefs[Keys.ACTIVE_ACCUMULATED_MS] = accumulatedMs
            prefs[Keys.ACTIVE_STARTED_ELAPSED_REALTIME_MS] = startedElapsedRealtimeMs
            prefs[Keys.ACTIVE_WAS_RUNNING] = isRunning
            prefs[Keys.ACTIVE_CUSTOM_TARGET_METERS] = customTargetMeters.coerceAtLeast(0)
            prefs[Keys.ACTIVE_CUSTOM_TARGET_TIME_SECONDS] = customTargetTimeSeconds.coerceAtLeast(0)
            prefs[Keys.ACTIVE_CUSTOM_GPS_ENABLED] = customGpsEnabled
            prefs[Keys.ACTIVE_DISTANCE_CM] = distanceCm.coerceAtLeast(0L)
        }
    }

    override suspend fun clearActiveSessionCheckpoint() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_ACTIVE_SESSION] = false
            prefs.remove(Keys.ACTIVE_DISTANCE)
            prefs.remove(Keys.ACTIVE_ACCUMULATED_MS)
            prefs.remove(Keys.ACTIVE_STARTED_ELAPSED_REALTIME_MS)
            prefs.remove(Keys.ACTIVE_WAS_RUNNING)
            prefs.remove(Keys.ACTIVE_CUSTOM_TARGET_METERS)
            prefs.remove(Keys.ACTIVE_CUSTOM_TARGET_TIME_SECONDS)
            prefs.remove(Keys.ACTIVE_CUSTOM_GPS_ENABLED)
            prefs.remove(Keys.ACTIVE_DISTANCE_CM)
        }
    }

    override suspend fun readInterruptedSession(currentElapsedRealtimeMs: Long): InterruptedSessionSnapshot? {
        val prefs = context.dataStore.data.first()
        if (prefs[Keys.HAS_ACTIVE_SESSION] != true) return null
        val distance = SprintDistance.fromCode(prefs[Keys.ACTIVE_DISTANCE])
        val accumulatedMs = prefs[Keys.ACTIVE_ACCUMULATED_MS] ?: 0L
        val startedRealtimeMs = prefs[Keys.ACTIVE_STARTED_ELAPSED_REALTIME_MS] ?: 0L
        val wasRunning = prefs[Keys.ACTIVE_WAS_RUNNING] ?: false
        val totalMs = if (wasRunning && currentElapsedRealtimeMs >= startedRealtimeMs && startedRealtimeMs > 0L) {
            accumulatedMs + (currentElapsedRealtimeMs - startedRealtimeMs)
        } else {
            accumulatedMs
        }
        return if (totalMs > 0L) {
            InterruptedSessionSnapshot(
                distance = distance,
                elapsedMs = totalMs,
                wasRunning = wasRunning,
                customTargetMeters = (prefs[Keys.ACTIVE_CUSTOM_TARGET_METERS] ?: 0).coerceAtLeast(0),
                customTargetTimeSeconds = (prefs[Keys.ACTIVE_CUSTOM_TARGET_TIME_SECONDS] ?: 0).coerceAtLeast(0),
                customGpsEnabled = prefs[Keys.ACTIVE_CUSTOM_GPS_ENABLED] ?: false,
                distanceCm = (prefs[Keys.ACTIVE_DISTANCE_CM] ?: 0L).coerceAtLeast(0L)
            )
        } else {
            clearActiveSessionCheckpoint()
            null
        }
    }

    private fun normalizeCustomMeters(rawMeters: Int, clampedTimeSec: Int): Int {
        return if (clampedTimeSec > 0) {
            rawMeters.coerceIn(0, 100_000)
        } else {
            rawMeters.coerceIn(1, 100_000)
        }
    }
}
