package com.luckydev.athletimer.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.ThemeMode
import com.luckydev.athletimer.domain.model.TickVolume
import com.luckydev.athletimer.map.MapHeatmapOption
import com.luckydev.athletimer.map.MapTerrainOption
import com.luckydev.athletimer.map.MapTypeOption
import com.luckydev.athletimer.map.MapVisualStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "athletimer_preferences")

data class InterruptedSessionSnapshot(
    val distance: SprintDistance,
    val elapsedMs: Long,
    val wasRunning: Boolean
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

    suspend fun getInitialSettings(): AppSettings
    suspend fun setAcceptedLegalVersion(version: Int)
    suspend fun setAutoCheckUpdates(enabled: Boolean)
    suspend fun getLastUpdateCheckEpochMs(): Long
    suspend fun setLastUpdateCheckEpochMs(epochMs: Long)
    suspend fun getLastSeenVersionCode(): Int
    suspend fun setLastSeenVersionCode(versionCode: Int)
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
    suspend fun clearAll()
    suspend fun saveActiveSessionCheckpoint(
        distance: SprintDistance,
        accumulatedMs: Long,
        startedElapsedRealtimeMs: Long,
        isRunning: Boolean
    )
    suspend fun clearActiveSessionCheckpoint()
    suspend fun readInterruptedSession(currentElapsedRealtimeMs: Long): InterruptedSessionSnapshot?
}

class PreferencesRepository(private val context: Context) : UserPreferencesRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TICK_SOUND_ENABLED = booleanPreferencesKey("tick_sound_enabled")
        val TICK_VOLUME = stringPreferencesKey("tick_volume")
        val DEFAULT_DISTANCE = stringPreferencesKey("default_distance")
        val VOLUME_CONTROLS_ENABLED = booleanPreferencesKey("volume_controls_enabled")
        val VOLUME_ALLOW_WHEN_MUSIC_PLAYING = booleanPreferencesKey("volume_allow_when_music_playing")
        val STOP_CONFIRMATION = booleanPreferencesKey("stop_confirmation")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val SHOW_CENTISECONDS = booleanPreferencesKey("show_centiseconds")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val CUSTOM_TARGET_METERS = intPreferencesKey("custom_target_meters")
        val CUSTOM_TARGET_TIME_SECONDS = intPreferencesKey("custom_target_time_seconds")
        val CUSTOM_GPS_ENABLED = booleanPreferencesKey("custom_gps_enabled")
        val AUTO_PAUSE_ENABLED = booleanPreferencesKey("auto_pause_enabled")
        val WARM_UP_GUIDE_ENABLED = booleanPreferencesKey("warm_up_guide_enabled")
        val COOL_DOWN_GUIDE_ENABLED = booleanPreferencesKey("cool_down_guide_enabled")
        val VOICE_COACH_ENABLED = booleanPreferencesKey("voice_coach_enabled")
        val MAP_VISUAL_STYLE = stringPreferencesKey("map_visual_style")
        val MAP_TYPE = stringPreferencesKey("map_type")
        val MAP_HEATMAP = stringPreferencesKey("map_heatmap")
        val SHOW_POINTS_OF_INTEREST = booleanPreferencesKey("map_show_poi")
        val SHOW_BIKE_LANES = booleanPreferencesKey("map_show_bike_lanes")
        val MAP_TERRAIN = stringPreferencesKey("map_terrain")
        val AUTO_DOWNLOAD_OFFLINE_MAP = booleanPreferencesKey("auto_download_offline_map")
        val OFFLINE_MAP_RADIUS_KM = intPreferencesKey("offline_map_radius_km")
        val OFFLINE_MAP_WIFI_ONLY = booleanPreferencesKey("offline_map_wifi_only")
        val HAS_PROMPTED_INITIAL_PERMISSIONS = booleanPreferencesKey("has_prompted_initial_permissions")
        val HAS_PROMPTED_HEALTH_ACTIVITY = booleanPreferencesKey("has_prompted_health_activity")
        val HAS_PROMPTED_VOLUME_MUSIC_CONTROL = booleanPreferencesKey("has_prompted_volume_music_control")
        val DAILY_STEPS_GOAL = intPreferencesKey("daily_steps_goal")
        val DAILY_DISTANCE_GOAL_METERS = intPreferencesKey("daily_distance_goal_meters")
        val DAILY_CALORIES_GOAL_KCAL = intPreferencesKey("daily_calories_goal_kcal")
        val DAILY_ACTIVE_MINUTES_GOAL = intPreferencesKey("daily_active_minutes_goal")
        val DAILY_HYDRATION_GOAL_ML = intPreferencesKey("daily_hydration_goal_ml")
        val WEEKLY_RUNS_GOAL = intPreferencesKey("weekly_runs_goal")
        val WEEKLY_DISTANCE_GOAL_METERS = intPreferencesKey("weekly_distance_goal_meters")

        // Unfinished session interruption recovery
        val ACTIVE_DISTANCE = stringPreferencesKey("active_session_distance")
        val ACTIVE_ACCUMULATED_MS = longPreferencesKey("active_session_accumulated_ms")
        val ACTIVE_STARTED_ELAPSED_REALTIME_MS = longPreferencesKey("active_session_started_realtime_ms")
        val ACTIVE_WAS_RUNNING = booleanPreferencesKey("active_session_was_running")
        val HAS_ACTIVE_SESSION = booleanPreferencesKey("has_active_session")

        // Rewarded-ad unlocked Pro home-screen widgets
        val UNLOCKED_PRO_WIDGETS = stringSetPreferencesKey("unlocked_pro_widgets")

        // Rewarded-ad unlocked Pro share highlight templates
        val UNLOCKED_SHARE_TEMPLATES = stringSetPreferencesKey("unlocked_share_templates")

        // Local daily hydration log (works even without Health Connect permission)
        val TODAY_HYDRATION_DATE = stringPreferencesKey("today_hydration_date")
        val TODAY_HYDRATION_ML = intPreferencesKey("today_hydration_ml")

        // Built-in legal terms & privacy policy acceptance version
        val ACCEPTED_LEGAL_VERSION = intPreferencesKey("accepted_legal_version")

        // GitHub Release update checker & What's New version tracking
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_EPOCH_MS = longPreferencesKey("last_update_check_epoch_ms")
        val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
    }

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
            customTargetMeters = (prefs[Keys.CUSTOM_TARGET_METERS] ?: 800).coerceIn(1, 100_000),
            customTargetTimeSeconds = (prefs[Keys.CUSTOM_TARGET_TIME_SECONDS] ?: 0).coerceIn(0, 86_400),
            customGpsEnabled = prefs[Keys.CUSTOM_GPS_ENABLED] ?: true,
            autoPauseEnabled = prefs[Keys.AUTO_PAUSE_ENABLED] ?: true,
            warmUpGuideEnabled = prefs[Keys.WARM_UP_GUIDE_ENABLED] ?: true,
            coolDownGuideEnabled = prefs[Keys.COOL_DOWN_GUIDE_ENABLED] ?: true,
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
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: false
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
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_TARGET_METERS] = targetMeters.coerceIn(1, 100_000)
            prefs[Keys.CUSTOM_TARGET_TIME_SECONDS] = targetTimeSeconds.coerceIn(0, 86_400)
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
        isRunning: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_ACTIVE_SESSION] = true
            prefs[Keys.ACTIVE_DISTANCE] = distance.code
            prefs[Keys.ACTIVE_ACCUMULATED_MS] = accumulatedMs
            prefs[Keys.ACTIVE_STARTED_ELAPSED_REALTIME_MS] = startedElapsedRealtimeMs
            prefs[Keys.ACTIVE_WAS_RUNNING] = isRunning
        }
    }

    override suspend fun clearActiveSessionCheckpoint() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_ACTIVE_SESSION] = false
            prefs.remove(Keys.ACTIVE_DISTANCE)
            prefs.remove(Keys.ACTIVE_ACCUMULATED_MS)
            prefs.remove(Keys.ACTIVE_STARTED_ELAPSED_REALTIME_MS)
            prefs.remove(Keys.ACTIVE_WAS_RUNNING)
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
                wasRunning = wasRunning
            )
        } else {
            clearActiveSessionCheckpoint()
            null
        }
    }
}
