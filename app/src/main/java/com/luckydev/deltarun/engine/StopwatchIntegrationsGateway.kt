package com.luckydev.deltarun.engine

import android.content.Context
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.domain.model.ThemeMode
import com.luckydev.deltarun.health.HealthConnectManager
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.location.GpsRunTracker
import com.luckydev.deltarun.map.MapVisualStyle
import com.luckydev.deltarun.map.OfflineMapRepository
import com.luckydev.deltarun.map.OfflineMapUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class StopwatchIntegrationsGateway(
    private val gpsRunTracker: GpsRunTracker,
    private val offlineMapRepository: OfflineMapRepository,
    private val healthConnectManager: HealthConnectManager,
    private val sideEffects: StopwatchSideEffects,
    private val settings: StateFlow<AppSettings>,
    private val gpsTelemetry: StateFlow<GpsRunTelemetry>,
    private val offlineMapState: StateFlow<OfflineMapUiState>,
    private val backgroundReadiness: MutableStateFlow<BackgroundReadinessState>,
    private val isCurrentSessionGpsTracked: () -> Boolean
) {
    fun updateOfflineSettings(cfg: AppSettings) {
        offlineMapRepository.updateSettings(
            autoDownload = cfg.autoDownloadOfflineMap,
            radiusKm = cfg.offlineMapRadiusKm,
            wifiOnly = cfg.offlineMapWifiOnly,
            isDarkTheme = cfg.themeMode == ThemeMode.DARK,
            mapVisualStyle = cfg.mapVisualStyle
        )
    }

    fun refreshLocationPermissionState() {
        val granted = sideEffects.hasLocationPermission()
        gpsRunTracker.setPermissionState(granted)
        backgroundReadiness.value = sideEffects.readBackgroundReadiness()
        offlineMapRepository.refreshNetworkState()
        if (granted && isCurrentSessionGpsTracked()) sideEffects.ensureGpsUpdatesStarted()
    }

    fun refreshBackgroundReadiness() {
        backgroundReadiness.value = sideEffects.readBackgroundReadiness()
        gpsRunTracker.setPermissionState(sideEffects.hasLocationPermission())
        offlineMapRepository.refreshNetworkState()
        healthConnectManager.refreshStatus()
    }

    fun refreshHealthConnectStatus() = healthConnectManager.refreshStatus()

    fun syncAllHistoryToHealthConnect(sessions: List<StopwatchSession>) =
        healthConnectManager.syncAllHistoryAsync(sessions)

    fun syncSingleSessionToHealthConnect(session: StopwatchSession) =
        healthConnectManager.syncSingleSessionAsync(session)

    fun logHydrationMl(amountMl: Int): Job = sideEffects.logHydration(amountMl)

    fun logWeightKg(weightKg: Double) = healthConnectManager.logWeightKgAsync(weightKg)

    fun openHealthConnectSettings(context: Context) =
        healthConnectManager.openHealthConnectSettingsOrInstall(context)

    fun downloadOfflineMap(
        routePoints: List<RoutePoint> = gpsTelemetry.value.routePoints,
        isDarkTheme: Boolean = settings.value.themeMode == ThemeMode.DARK,
        visualStyle: MapVisualStyle = settings.value.mapVisualStyle
    ) {
        val telemetry = gpsTelemetry.value
        offlineMapRepository.downloadArea(
            centerLat = telemetry.currentLatitude ?: offlineMapState.value.centerLatitude,
            centerLon = telemetry.currentLongitude ?: offlineMapState.value.centerLongitude,
            routePoints = routePoints,
            radiusKm = settings.value.offlineMapRadiusKm,
            isDarkTheme = isDarkTheme,
            visualStyle = visualStyle
        )
    }

    fun deleteOfflineRegion(regionId: Long) = offlineMapRepository.deleteRegion(regionId)
    fun cancelOfflineMapDownload() = offlineMapRepository.cancelDownload()
    fun clearOfflineMapCache() = offlineMapRepository.clearCache()
    fun refreshOfflineRegions() = offlineMapRepository.refreshRegions()
}
