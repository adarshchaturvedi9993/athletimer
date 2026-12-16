package com.luckydev.deltarun.map

import android.content.Context
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.Style

/**
 * Single source of truth for map style URLs, OpenStreetMap attribution, and offline zoom/radius defaults.
 * Powered by OpenFreeMap + MapLibre Native SDK (no API key required).
 */
enum class MapVisualStyle(val key: String) {
    AUTO("auto"),
    LIBERTY("liberty"),
    BRIGHT("bright"),
    MINIMAL("minimal"),
    DARK("dark"),
    FIORD("fiord");

    fun resolveStyleUrl(isDarkTheme: Boolean): String = when (this) {
        AUTO -> MapStyleProvider.defaultStyleUrl(isDarkTheme)
        LIBERTY -> MapStyleProvider.LIBERTY_STYLE_URL
        BRIGHT -> MapStyleProvider.BRIGHT_STYLE_URL
        MINIMAL -> MapStyleProvider.POSITRON_STYLE_URL
        DARK -> MapStyleProvider.DARK_STYLE_URL
        FIORD -> MapStyleProvider.FIORD_STYLE_URL
    }

    fun isDarkLook(isDarkTheme: Boolean): Boolean = when (this) {
        AUTO -> isDarkTheme
        LIBERTY, BRIGHT, MINIMAL -> false
        DARK, FIORD -> true
    }

    companion object {
        val selectableThemes: List<MapVisualStyle> = listOf(LIBERTY, BRIGHT, MINIMAL, DARK, FIORD)

        fun fromKey(key: String?): MapVisualStyle =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class MapTypeOption(val key: String) {
    STANDARD("standard"),
    SATELLITE("satellite"),
    HYBRID("hybrid"),
    WINTER("winter");

    fun isDarkLook(visualStyle: MapVisualStyle, isDarkTheme: Boolean): Boolean = when (this) {
        STANDARD -> visualStyle.isDarkLook(isDarkTheme)
        SATELLITE, HYBRID -> true
        WINTER -> false
    }

    companion object {
        fun fromKey(key: String?): MapTypeOption =
            entries.firstOrNull { it.key == key } ?: STANDARD
    }
}

enum class MapHeatmapOption(val key: String) {
    NONE("none"),
    GLOBAL("global"),
    WEEKLY("weekly"),
    NIGHT("night"),
    PERSONAL("personal");

    companion object {
        fun fromKey(key: String?): MapHeatmapOption =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class MapTerrainOption(val key: String) {
    NONE("none"),
    ASPECT("aspect"),
    AVALANCHE_GRADIENT("avalanche_gradient"),
    GRADIENT("gradient");

    companion object {
        fun fromKey(key: String?): MapTerrainOption =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

object MapStyleProvider {
    const val LIBERTY_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
    const val BRIGHT_STYLE_URL = "https://tiles.openfreemap.org/styles/bright"
    const val DARK_STYLE_URL = "https://tiles.openfreemap.org/styles/dark"
    const val POSITRON_STYLE_URL = "https://tiles.openfreemap.org/styles/positron"
    const val FIORD_STYLE_URL = "https://tiles.openfreemap.org/styles/fiord"
    const val OPENFREEMAP_VECTOR_TILEJSON_URL = "https://tiles.openfreemap.org/planet"
    const val ESRI_WORLD_IMAGERY_TILES =
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"

    const val ATTRIBUTION_TEXT = "© OpenMapTiles © OpenStreetMap contributors"

    const val MIN_OFFLINE_ZOOM = 10.0
    const val MAX_OFFLINE_ZOOM = 16.0
    const val DEFAULT_OFFLINE_RADIUS_KM = 3
    val SUPPORTED_RADIUS_OPTIONS_KM = listOf(1, 3, 5, 10)

    fun defaultStyleUrl(isDarkTheme: Boolean): String {
        return if (isDarkTheme) DARK_STYLE_URL else LIBERTY_STYLE_URL
    }

    fun styleUrl(style: MapVisualStyle, isDarkTheme: Boolean): String {
        return style.resolveStyleUrl(isDarkTheme)
    }

    fun styleCacheKey(
        mapType: MapTypeOption,
        visualStyle: MapVisualStyle,
        isDarkTheme: Boolean
    ): String = when (mapType) {
        MapTypeOption.STANDARD -> "standard:${styleUrl(visualStyle, isDarkTheme)}"
        MapTypeOption.SATELLITE -> "satellite"
        MapTypeOption.HYBRID -> "hybrid"
        MapTypeOption.WINTER -> "winter"
    }

    fun buildStyleBuilder(
        mapType: MapTypeOption,
        visualStyle: MapVisualStyle,
        isDarkTheme: Boolean
    ): Style.Builder = when (mapType) {
        MapTypeOption.STANDARD -> Style.Builder().fromUri(styleUrl(visualStyle, isDarkTheme))
        MapTypeOption.SATELLITE -> Style.Builder().fromJson(satelliteStyleJson())
        MapTypeOption.HYBRID -> Style.Builder().fromJson(hybridStyleJson())
        MapTypeOption.WINTER -> Style.Builder().fromUri(POSITRON_STYLE_URL)
    }

    fun offlineFallbackStyleJson(isDarkTheme: Boolean): String {
        val bgColor = if (isDarkTheme) "#0F172A" else "#F1F5F9"
        return """
            {
              "version": 8,
              "name": "DeltaRun Offline Grid",
              "sources": {},
              "layers": [
                {
                  "id": "offline-background",
                  "type": "background",
                  "paint": {
                    "background-color": "$bgColor"
                  }
                }
              ]
            }
        """.trimIndent()
    }

    fun satelliteStyleJson(): String = """
        {
          "version": 8,
          "name": "DeltaRun Satellite",
          "sources": {
            "satellite-imagery": {
              "type": "raster",
              "tiles": ["$ESRI_WORLD_IMAGERY_TILES"],
              "tileSize": 256,
              "maxzoom": 19,
              "attribution": "Esri, Maxar, Earthstar Geographics"
            }
          },
          "layers": [
            {
              "id": "satellite-imagery-layer",
              "type": "raster",
              "source": "satellite-imagery"
            }
          ]
        }
    """.trimIndent()

    fun hybridStyleJson(): String = """
        {
          "version": 8,
          "name": "DeltaRun Hybrid",
          "glyphs": "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
          "sources": {
            "satellite-imagery": {
              "type": "raster",
              "tiles": ["$ESRI_WORLD_IMAGERY_TILES"],
              "tileSize": 256,
              "maxzoom": 19,
              "attribution": "Esri & OpenStreetMap"
            },
            "openmaptiles": {
              "type": "vector",
              "url": "$OPENFREEMAP_VECTOR_TILEJSON_URL"
            }
          },
          "layers": [
            {
              "id": "satellite-imagery-layer",
              "type": "raster",
              "source": "satellite-imagery"
            },
            {
              "id": "hybrid-roads-casing",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "transportation",
              "layout": {
                "line-cap": "round",
                "line-join": "round"
              },
              "paint": {
                "line-color": "rgba(15, 23, 42, 0.72)",
                "line-width": ["interpolate", ["linear"], ["zoom"], 10, 1.5, 16, 6.0]
              }
            },
            {
              "id": "hybrid-roads-core",
              "type": "line",
              "source": "openmaptiles",
              "source-layer": "transportation",
              "layout": {
                "line-cap": "round",
                "line-join": "round"
              },
              "paint": {
                "line-color": "rgba(255, 255, 255, 0.85)",
                "line-width": ["interpolate", ["linear"], ["zoom"], 10, 0.9, 16, 3.2]
              }
            },
            {
              "id": "hybrid-place-labels",
              "type": "symbol",
              "source": "openmaptiles",
              "source-layer": "place",
              "layout": {
                "text-field": ["coalesce", ["get", "name:en"], ["get", "name"]],
                "text-font": ["Noto Sans Regular"],
                "text-size": ["interpolate", ["linear"], ["zoom"], 8, 11, 15, 14]
              },
              "paint": {
                "text-color": "#FFFFFF",
                "text-halo-color": "#0F172A",
                "text-halo-width": 1.6
              }
            },
            {
              "id": "hybrid-poi-labels",
              "type": "symbol",
              "source": "openmaptiles",
              "source-layer": "poi",
              "minzoom": 14,
              "layout": {
                "text-field": ["coalesce", ["get", "name:en"], ["get", "name"]],
                "text-font": ["Noto Sans Regular"],
                "text-size": 11
              },
              "paint": {
                "text-color": "#FDE68A",
                "text-halo-color": "#0F172A",
                "text-halo-width": 1.3
              }
            }
          ]
        }
    """.trimIndent()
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
