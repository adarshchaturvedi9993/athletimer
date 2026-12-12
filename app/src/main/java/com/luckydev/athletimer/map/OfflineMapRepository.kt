package com.luckydev.athletimer.map

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

class OfflineMapRepository(
    context: Context,
    private val backend: OfflineMapBackend = MapLibreOfflineBackend(context.applicationContext),
    private val initialNetworkDetector: (() -> MapNetworkState)? = null
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _uiState = MutableStateFlow(OfflineMapUiState())
    val uiState: StateFlow<OfflineMapUiState> = _uiState.asStateFlow()

    @Volatile
    private var autoDownloadEnabled = false

    @Volatile
    private var wifiOnlyEnabled = true

    @Volatile
    private var configuredRadiusKm = MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM

    @Volatile
    private var isDarkStylePreferred = false

    @Volatile
    private var preferredVisualStyle: MapVisualStyle = MapVisualStyle.AUTO

    @Volatile
    private var isDownloadActive = false

    @Volatile
    private var lastAutoTriggerTimestampMs = 0L

    private var lastSessionCompletedBytes = 0L

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetworkState()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) =
            refreshNetworkState()
        override fun onLost(network: Network) = refreshNetworkState()
    }

    init {
        registerNetworkObserver()
        cleanupLegacySatelliteCache()
        refreshNetworkState()
        refreshRegions()
    }

    fun updateSettings(
        autoDownload: Boolean,
        radiusKm: Int,
        wifiOnly: Boolean,
        isDarkTheme: Boolean? = null,
        mapVisualStyle: MapVisualStyle? = null
    ) {
        autoDownloadEnabled = autoDownload
        configuredRadiusKm = radiusKm.coerceIn(1, 25)
        wifiOnlyEnabled = wifiOnly
        if (isDarkTheme != null) {
            isDarkStylePreferred = isDarkTheme
        }
        if (mapVisualStyle != null) {
            preferredVisualStyle = mapVisualStyle
        }
        _uiState.update {
            it.copy(
                autoDownloadEnabled = autoDownload,
                radiusKm = configuredRadiusKm,
                wifiOnly = wifiOnly
            )
        }
        if (autoDownload && !isDownloadActive) {
            maybeAutoDownload()
        }
    }

    fun setAutoDownloadEnabled(enabled: Boolean) {
        updateSettings(
            autoDownload = enabled,
            radiusKm = configuredRadiusKm,
            wifiOnly = wifiOnlyEnabled
        )
    }

    fun updateCurrentCoordinate(lat: Double, lon: Double) {
        if (!lat.isFinite() || !lon.isFinite()) return
        val current = _uiState.value
        val movedSignificantly = current.centerLatitude == null ||
            current.centerLongitude == null ||
            approxGeoDistanceKm(current.centerLatitude, current.centerLongitude, lat, lon) > 1.5
        _uiState.update {
            it.copy(
                centerLatitude = lat,
                centerLongitude = lon
            )
        }
        if (autoDownloadEnabled && movedSignificantly && !isDownloadActive) {
            maybeAutoDownload()
        }
    }

    fun refreshNetworkState() {
        val state = initialNetworkDetector?.invoke() ?: detectNetworkState()
        val prev = _uiState.value
        val nextStatus = when {
            isDownloadActive -> MapDownloadStatus.DOWNLOADING
            state != MapNetworkState.OFFLINE && prev.downloadStatus == MapDownloadStatus.WAITING_FOR_NETWORK -> {
                if (prev.regions.any { it.isComplete }) MapDownloadStatus.READY_OFFLINE
                else MapDownloadStatus.NOT_DOWNLOADED
            }
            else -> prev.downloadStatus
        }
        _uiState.update {
            it.copy(
                networkState = state,
                downloadStatus = nextStatus
            )
        }
        if (autoDownloadEnabled && state == MapNetworkState.ONLINE_WIFI && !isDownloadActive) {
            maybeAutoDownload()
        }
    }

    fun refreshRegions() {
        backend.listRegions { result ->
            result.onSuccess { list ->
                val totalBytes = list.sumOf { it.sizeBytes }
                val hasComplete = list.any { it.isComplete }
                _uiState.update { prev ->
                    val status = when {
                        isDownloadActive -> MapDownloadStatus.DOWNLOADING
                        hasComplete -> MapDownloadStatus.READY_OFFLINE
                        prev.downloadStatus == MapDownloadStatus.READY_OFFLINE -> MapDownloadStatus.NOT_DOWNLOADED
                        else -> prev.downloadStatus
                    }
                    prev.copy(
                        regions = list,
                        cachedBytes = totalBytes,
                        downloadStatus = status
                    )
                }
            }.onFailure { err ->
                AthletimerLog.w("OfflineMapRepo", "Failed listing offline regions", err)
            }
        }
    }

    private fun maybeAutoDownload() {
        val current = _uiState.value
        if (current.networkState != MapNetworkState.ONLINE_WIFI) return
        val lat = current.centerLatitude ?: return
        val lon = current.centerLongitude ?: return
        val now = System.currentTimeMillis()
        if (now - lastAutoTriggerTimestampMs < 60_000L) return
        val coveredAlready = current.regions.any { region ->
            region.isComplete && approxGeoDistanceKm(region.centerLat, region.centerLon, lat, lon) <=
                (region.radiusKm * 0.5).coerceAtLeast(0.5)
        }
        if (!coveredAlready) {
            lastAutoTriggerTimestampMs = now
            downloadArea(centerLat = lat, centerLon = lon, routePoints = emptyList())
        }
    }

    fun downloadArea(
        centerLat: Double? = _uiState.value.centerLatitude,
        centerLon: Double? = _uiState.value.centerLongitude,
        routePoints: List<RoutePoint> = emptyList(),
        radiusKm: Int = configuredRadiusKm,
        isDarkTheme: Boolean = isDarkStylePreferred,
        visualStyle: MapVisualStyle = preferredVisualStyle
    ) {
        val safeRadius = radiusKm.coerceIn(1, 25)
        val net = _uiState.value.networkState
        if (net == MapNetworkState.OFFLINE) {
            _uiState.update {
                it.copy(
                    downloadStatus = MapDownloadStatus.WAITING_FOR_NETWORK,
                    errorMessage = "Connect to a network to download this offline map region."
                )
            }
            return
        }
        if (wifiOnlyEnabled && net == MapNetworkState.ONLINE_CELLULAR) {
            _uiState.update {
                it.copy(
                    downloadStatus = MapDownloadStatus.WAITING_FOR_NETWORK,
                    errorMessage = "Wi-Fi only is enabled. Connect to Wi-Fi or allow cellular downloads in Settings."
                )
            }
            return
        }

        val bounds = MapRegionGeometry.boundingBoxForRouteOrLocation(
            routePoints = routePoints,
            centerLat = centerLat,
            centerLon = centerLon,
            radiusKm = safeRadius.toDouble()
        )
        if (bounds == null) {
            _uiState.update {
                it.copy(
                    downloadStatus = MapDownloadStatus.WAITING_FOR_GPS,
                    errorMessage = "Waiting for GPS lock or run route to select an area."
                )
            }
            return
        }

        if (isDownloadActive) return
        isDownloadActive = true
        lastSessionCompletedBytes = 0L

        val nowMs = System.currentTimeMillis()
        val label = if (routePoints.size >= 2) {
            String.format(Locale.US, "Route · %d km (%.3f, %.3f)", safeRadius, bounds.centerLat, bounds.centerLon)
        } else {
            String.format(Locale.US, "Area · %d km (%.3f, %.3f)", safeRadius, bounds.centerLat, bounds.centerLon)
        }
        val metadata = JSONObject().apply {
            put("name", label)
            put("centerLat", bounds.centerLat)
            put("centerLon", bounds.centerLon)
            put("radiusKm", safeRadius)
            put("createdAtMs", nowMs)
        }
        val pixelRatio = appContext.resources.displayMetrics.density.coerceIn(1f, 2f)
        val styleUrl = MapStyleProvider.styleUrl(visualStyle, isDarkTheme)

        _uiState.update {
            it.copy(
                downloadStatus = MapDownloadStatus.DOWNLOADING,
                centerLatitude = bounds.centerLat,
                centerLongitude = bounds.centerLon,
                radiusKm = safeRadius,
                downloadedResources = 0L,
                totalResources = 0L,
                errorMessage = null
            )
        }

        backend.downloadRegion(
            styleUrl = styleUrl,
            bounds = bounds,
            minZoom = MapStyleProvider.MIN_OFFLINE_ZOOM,
            maxZoom = MapStyleProvider.MAX_OFFLINE_ZOOM,
            pixelRatio = pixelRatio,
            metadata = metadata,
            callbacks = object : OfflineMapBackend.DownloadCallbacks {
                override fun onProgress(
                    completed: Long,
                    required: Long,
                    completedBytes: Long,
                    isComplete: Boolean
                ) {
                    val deltaBytes = (completedBytes - lastSessionCompletedBytes).coerceAtLeast(0L)
                    lastSessionCompletedBytes = completedBytes
                    if (isComplete) {
                        isDownloadActive = false
                    }
                    _uiState.update { prev ->
                        prev.copy(
                            downloadStatus = if (isComplete) MapDownloadStatus.READY_OFFLINE else MapDownloadStatus.DOWNLOADING,
                            downloadedResources = completed,
                            totalResources = required,
                            sessionBytesFetched = prev.sessionBytesFetched + deltaBytes,
                            lastSyncedTimestampMs = if (isComplete) System.currentTimeMillis() else prev.lastSyncedTimestampMs,
                            errorMessage = null
                        )
                    }
                    if (isComplete) {
                        refreshRegions()
                    }
                }

                override fun onError(message: String) {
                    isDownloadActive = false
                    _uiState.update {
                        it.copy(
                            downloadStatus = MapDownloadStatus.FAILED,
                            errorMessage = message.ifBlank { "Offline map download failed." }
                        )
                    }
                }
            }
        )
    }

    fun cancelDownload() {
        isDownloadActive = false
        backend.cancelActiveDownload()
        _uiState.update { prev ->
            prev.copy(
                downloadStatus = if (prev.regions.any { it.isComplete }) {
                    MapDownloadStatus.READY_OFFLINE
                } else {
                    MapDownloadStatus.NOT_DOWNLOADED
                },
                errorMessage = null
            )
        }
        refreshRegions()
    }

    fun deleteRegion(regionId: Long) {
        backend.deleteRegion(regionId) {
            refreshRegions()
        }
    }

    fun clearCache() {
        scope.launch {
            clearCacheAndWait()
        }
    }

    suspend fun clearCacheAndWait() {
        isDownloadActive = false
        backend.cancelActiveDownload()
        cleanupLegacySatelliteCache()
        suspendCancellableCoroutine { cont ->
            backend.clearAllRegions {
                if (cont.isActive) cont.resume(Unit)
            }
        }
        deleteMapLibreFilesDirectFallback()
        _uiState.update { prev ->
            prev.copy(
                downloadStatus = MapDownloadStatus.NOT_DOWNLOADED,
                downloadedResources = 0L,
                totalResources = 0L,
                cachedBytes = 0L,
                regions = emptyList(),
                lastSyncedTimestampMs = 0L,
                errorMessage = null
            )
        }
    }

    fun release() {
        isDownloadActive = false
        backend.cancelActiveDownload()
        unregisterNetworkObserver()
    }

    private fun cleanupLegacySatelliteCache() {
        try {
            val legacyDir = File(appContext.filesDir, "offline_satellite_tiles")
            if (legacyDir.exists()) {
                legacyDir.deleteRecursively()
            }
        } catch (_: Throwable) {
        }
    }

    private fun deleteMapLibreFilesDirectFallback() {
        try {
            val names = listOf(
                "mbgl-offline.db",
                "mbgl-offline.db-wal",
                "mbgl-offline.db-shm",
                "mbgl-offline.db-journal",
                "mbgl-cache.db"
            )
            names.forEach { name ->
                File(appContext.filesDir, name).takeIf { it.exists() }?.delete()
            }
        } catch (_: Throwable) {
        }
    }

    private fun detectNetworkState(): MapNetworkState {
        val cm = connectivityManager ?: return MapNetworkState.OFFLINE
        val active = cm.activeNetwork ?: return MapNetworkState.OFFLINE
        val caps = cm.getNetworkCapabilities(active) ?: return MapNetworkState.OFFLINE
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return MapNetworkState.OFFLINE
        }
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> MapNetworkState.ONLINE_WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> MapNetworkState.ONLINE_CELLULAR
            else -> MapNetworkState.ONLINE_WIFI
        }
    }

    private fun registerNetworkObserver() {
        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Throwable) {
        }
    }

    private fun unregisterNetworkObserver() {
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Throwable) {
        }
    }
}
