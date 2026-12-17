package com.luckydev.deltarun.data.local

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

internal object PreferencesKeys {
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
    val SPRINT_START_SEQUENCE_ENABLED = booleanPreferencesKey("sprint_start_sequence_enabled")
    val SPRINT_START_MARKS_PAUSE_SEC = intPreferencesKey("sprint_start_marks_pause_sec")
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

    val ACTIVE_DISTANCE = stringPreferencesKey("active_session_distance")
    val ACTIVE_ACCUMULATED_MS = longPreferencesKey("active_session_accumulated_ms")
    val ACTIVE_STARTED_ELAPSED_REALTIME_MS = longPreferencesKey("active_session_started_realtime_ms")
    val ACTIVE_WAS_RUNNING = booleanPreferencesKey("active_session_was_running")
    val ACTIVE_CUSTOM_TARGET_METERS = intPreferencesKey("active_session_custom_target_meters")
    val ACTIVE_CUSTOM_TARGET_TIME_SECONDS = intPreferencesKey("active_session_custom_target_time_seconds")
    val ACTIVE_CUSTOM_GPS_ENABLED = booleanPreferencesKey("active_session_custom_gps_enabled")
    val ACTIVE_DISTANCE_CM = longPreferencesKey("active_session_distance_cm")
    val HAS_ACTIVE_SESSION = booleanPreferencesKey("has_active_session")

    val UNLOCKED_PRO_WIDGETS = stringSetPreferencesKey("unlocked_pro_widgets")
    val UNLOCKED_SHARE_TEMPLATES = stringSetPreferencesKey("unlocked_share_templates")

    val TODAY_HYDRATION_DATE = stringPreferencesKey("today_hydration_date")
    val TODAY_HYDRATION_ML = intPreferencesKey("today_hydration_ml")

    val ACCEPTED_LEGAL_VERSION = intPreferencesKey("accepted_legal_version")

    val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
    val LAST_UPDATE_CHECK_EPOCH_MS = longPreferencesKey("last_update_check_epoch_ms")
    val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
    val LAST_APP_OPEN_SHOWN_AT_MS = longPreferencesKey("last_app_open_shown_at_ms")

    val SYNCED_HC_SESSION_IDS = stringSetPreferencesKey("synced_hc_session_ids")
    val LAST_DAILY_HC_SYNC_EPOCH_MS = longPreferencesKey("last_daily_hc_sync_epoch_ms")
}
