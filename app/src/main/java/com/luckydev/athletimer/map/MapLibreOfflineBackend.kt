package com.luckydev.athletimer.map

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.luckydev.athletimer.util.AthletimerLog
import org.json.JSONObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition

internal class MapLibreOfflineBackend(
    private val appContext: Context
) : OfflineMapBackend {

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var activeRegion: OfflineRegion? = null

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    private fun offlineManagerOrNull(): OfflineManager? {
        if (!MapLibreInitializer.ensureInitialized(appContext)) return null
        return try {
            OfflineManager.getInstance(appContext)
        } catch (t: Throwable) {
            AthletimerLog.w("OfflineMapRepo", "OfflineManager unavailable", t)
            null
        }
    }

    override fun listRegions(onResult: (Result<List<OfflineRegionSummary>>) -> Unit) {
        runOnMain {
            val manager = offlineManagerOrNull()
            if (manager == null) {
                onResult(Result.success(emptyList()))
                return@runOnMain
            }
            manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    val regions = offlineRegions?.toList().orEmpty()
                    if (regions.isEmpty()) {
                        onResult(Result.success(emptyList()))
                        return
                    }
                    val summaries = ArrayList<OfflineRegionSummary>(regions.size)
                    var remaining = regions.size
                    regions.forEach { region ->
                        val meta = parseRegionMetadata(region.metadata)
                        region.getStatus(object : OfflineRegion.OfflineRegionStatusCallback {
                            override fun onStatus(status: OfflineRegionStatus?) {
                                summaries.add(
                                    OfflineRegionSummary(
                                        id = region.id,
                                        name = meta.name,
                                        centerLat = meta.centerLat,
                                        centerLon = meta.centerLon,
                                        radiusKm = meta.radiusKm,
                                        completedResourceCount = status?.completedResourceCount ?: 0L,
                                        requiredResourceCount = status?.requiredResourceCount ?: 0L,
                                        sizeBytes = status?.completedResourceSize ?: 0L,
                                        isComplete = status?.isComplete ?: false,
                                        createdAtMs = meta.createdAtMs
                                    )
                                )
                                remaining--
                                if (remaining == 0) {
                                    onResult(Result.success(summaries.sortedByDescending { it.createdAtMs }))
                                }
                            }

                            override fun onError(error: String?) {
                                summaries.add(
                                    OfflineRegionSummary(
                                        id = region.id,
                                        name = meta.name,
                                        centerLat = meta.centerLat,
                                        centerLon = meta.centerLon,
                                        radiusKm = meta.radiusKm,
                                        completedResourceCount = 0L,
                                        requiredResourceCount = 0L,
                                        sizeBytes = 0L,
                                        isComplete = false,
                                        createdAtMs = meta.createdAtMs
                                    )
                                )
                                remaining--
                                if (remaining == 0) {
                                    onResult(Result.success(summaries.sortedByDescending { it.createdAtMs }))
                                }
                            }
                        })
                    }
                }

                override fun onError(error: String) {
                    onResult(Result.failure(IllegalStateException(error)))
                }
            })
        }
    }

    override fun downloadRegion(
        styleUrl: String,
        bounds: GeoBoundingBox,
        minZoom: Double,
        maxZoom: Double,
        pixelRatio: Float,
        metadata: JSONObject,
        callbacks: OfflineMapBackend.DownloadCallbacks
    ) {
        runOnMain {
            val manager = offlineManagerOrNull()
            if (manager == null) {
                callbacks.onError("Offline map engine unavailable")
                return@runOnMain
            }
            val latLngBounds = LatLngBounds.from(bounds.north, bounds.east, bounds.south, bounds.west)
            val clampedMaxZoom = maxZoom.coerceAtMost(MapStyleProvider.MAX_OFFLINE_ZOOM)
            val definition = OfflineTilePyramidRegionDefinition(
                styleUrl,
                latLngBounds,
                minZoom.coerceAtLeast(MapStyleProvider.MIN_OFFLINE_ZOOM),
                clampedMaxZoom,
                pixelRatio
            )
            val metaBytes = metadata.toString().toByteArray(Charsets.UTF_8)
            manager.createOfflineRegion(
                definition,
                metaBytes,
                object : OfflineManager.CreateOfflineRegionCallback {
                    override fun onCreate(offlineRegion: OfflineRegion) {
                        activeRegion = offlineRegion
                        offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
                            override fun onStatusChanged(status: OfflineRegionStatus) {
                                callbacks.onProgress(
                                    completed = status.completedResourceCount,
                                    required = status.requiredResourceCount,
                                    completedBytes = status.completedResourceSize,
                                    isComplete = status.isComplete
                                )
                                if (status.isComplete) {
                                    offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                    if (activeRegion?.id == offlineRegion.id) {
                                        activeRegion = null
                                    }
                                }
                            }

                            override fun onError(error: OfflineRegionError) {
                                callbacks.onError(error.message.ifBlank { error.reason })
                            }

                            override fun mapboxTileCountLimitExceeded(limit: Long) {
                                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                callbacks.onError("Map tile limit ($limit) exceeded for offline region.")
                            }
                        })
                        offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
                    }

                    override fun onError(error: String) {
                        callbacks.onError(error)
                    }
                }
            )
        }
    }

    override fun cancelActiveDownload() {
        runOnMain {
            activeRegion?.setDownloadState(OfflineRegion.STATE_INACTIVE)
            activeRegion = null
        }
    }

    override fun deleteRegion(regionId: Long, onResult: (Result<Unit>) -> Unit) {
        runOnMain {
            val manager = offlineManagerOrNull()
            if (manager == null) {
                onResult(Result.success(Unit))
                return@runOnMain
            }
            if (activeRegion?.id == regionId) {
                activeRegion?.setDownloadState(OfflineRegion.STATE_INACTIVE)
                activeRegion = null
            }
            manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    val target = offlineRegions?.firstOrNull { it.id == regionId }
                    if (target == null) {
                        onResult(Result.success(Unit))
                        return
                    }
                    target.setDownloadState(OfflineRegion.STATE_INACTIVE)
                    target.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
                        override fun onDelete() {
                            onResult(Result.success(Unit))
                        }

                        override fun onError(error: String) {
                            onResult(Result.failure(IllegalStateException(error)))
                        }
                    })
                }

                override fun onError(error: String) {
                    onResult(Result.failure(IllegalStateException(error)))
                }
            })
        }
    }

    override fun clearAllRegions(onResult: (Result<Unit>) -> Unit) {
        runOnMain {
            activeRegion?.setDownloadState(OfflineRegion.STATE_INACTIVE)
            activeRegion = null
            val manager = offlineManagerOrNull()
            if (manager == null) {
                onResult(Result.success(Unit))
                return@runOnMain
            }
            manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    val regions = offlineRegions?.toList().orEmpty()
                    if (regions.isEmpty()) {
                        clearAmbientCacheSafe(manager) { onResult(Result.success(Unit)) }
                        return
                    }
                    var remaining = regions.size
                    regions.forEach { region ->
                        region.setDownloadState(OfflineRegion.STATE_INACTIVE)
                        region.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
                            override fun onDelete() {
                                remaining--
                                if (remaining == 0) {
                                    clearAmbientCacheSafe(manager) { onResult(Result.success(Unit)) }
                                }
                            }

                            override fun onError(error: String) {
                                remaining--
                                if (remaining == 0) {
                                    clearAmbientCacheSafe(manager) { onResult(Result.success(Unit)) }
                                }
                            }
                        })
                    }
                }

                override fun onError(error: String) {
                    onResult(Result.failure(IllegalStateException(error)))
                }
            })
        }
    }

    private fun clearAmbientCacheSafe(manager: OfflineManager, onDone: () -> Unit) {
        try {
            manager.clearAmbientCache(object : OfflineManager.FileSourceCallback {
                override fun onSuccess() = onDone()
                override fun onError(message: String) = onDone()
            })
        } catch (_: Throwable) {
            onDone()
        }
    }

    private data class ParsedRegionMeta(
        val name: String,
        val centerLat: Double,
        val centerLon: Double,
        val radiusKm: Int,
        val createdAtMs: Long
    )

    private fun parseRegionMetadata(bytes: ByteArray?): ParsedRegionMeta {
        if (bytes == null || bytes.isEmpty()) {
            return ParsedRegionMeta("Run Area", 0.0, 0.0, MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM, 0L)
        }
        return try {
            val json = JSONObject(String(bytes, Charsets.UTF_8))
            ParsedRegionMeta(
                name = json.optString("name", "Run Area"),
                centerLat = json.optDouble("centerLat", 0.0),
                centerLon = json.optDouble("centerLon", 0.0),
                radiusKm = json.optInt("radiusKm", MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM),
                createdAtMs = json.optLong("createdAtMs", 0L)
            )
        } catch (_: Throwable) {
            ParsedRegionMeta("Run Area", 0.0, 0.0, MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM, 0L)
        }
    }
}
