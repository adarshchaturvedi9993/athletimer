package com.luckydev.athletimer.map

import android.content.Context
import org.maplibre.android.MapLibre

/**
 * Single source of truth for map style URLs, OpenStreetMap attribution, and offline zoom/radius defaults.
 * Powered by OpenFreeMap + MapLibre Native SDK (no API key required).
 */
object MapStyleProvider {
    const val LIBERTY_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
    const val DARK_STYLE_URL = "https://tiles.openfreemap.org/styles/dark"
    const val POSITRON_STYLE_URL = "https://tiles.openfreemap.org/styles/positron"

    const val ATTRIBUTION_TEXT = "© OpenMapTiles © OpenStreetMap contributors"

    const val MIN_OFFLINE_ZOOM = 10.0
    const val MAX_OFFLINE_ZOOM = 16.0
    const val DEFAULT_OFFLINE_RADIUS_KM = 3
    val SUPPORTED_RADIUS_OPTIONS_KM = listOf(1, 3, 5, 10)

    fun defaultStyleUrl(isDarkTheme: Boolean): String {
        return if (isDarkTheme) DARK_STYLE_URL else LIBERTY_STYLE_URL
    }
}

/**
 * Initializes MapLibre Native safely once per process. Returns false in JVM/Robolectric
 * environments where native JNI libraries are absent.
 */
object MapLibreInitializer {
    @Volatile
    private var initialized: Boolean? = null

    @Synchronized
    fun ensureInitialized(context: Context): Boolean {
        initialized?.let { return it }
        val ok = try {
            MapLibre.getInstance(context.applicationContext)
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        } catch (_: Throwable) {
            false
        }
        initialized = ok
        return ok
    }
}
