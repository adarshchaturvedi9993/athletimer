package com.virgees.deltarun.domain.model

import com.virgees.deltarun.map.MapTypeOption
import com.virgees.deltarun.map.MapVisualStyle

/**
 * Activity category selectable when finishing a run.
 */
enum class RunActivityType(val id: String, val label: String) {
    RUN("run", "Run"),
    WALK("walk", "Walk"),
    SPRINT("sprint", "Sprint"),
    TEMPO("tempo", "Tempo"),
    INTERVAL("interval", "Interval"),
    TRAIL("trail", "Trail"),
    LONG_RUN("long_run", "Long Run"),
    RECOVERY("recovery", "Recovery");

    companion object {
        fun fromId(id: String?): RunActivityType? =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) || it.label.equals(id?.trim(), ignoreCase = true) }

        fun defaultForDistance(distance: SprintDistance): RunActivityType = when (distance) {
            SprintDistance.D100M, SprintDistance.D200M, SprintDistance.D400M -> SPRINT
            SprintDistance.LONG_RUN -> LONG_RUN
            SprintDistance.CUSTOM -> RUN
        }
    }
}

/**
 * Quick session tags selectable when finishing a run.
 */
object RunSessionTags {
    val presets: List<String> = listOf(
        "Session",
        "Recovery",
        "Push",
        "Easy",
        "Race",
        "Track",
        "Hills",
        "PB Attempt"
    )
}

/**
 * Trail map appearance selectable on the Finish Run screen.
 */
enum class TrailMapStylePreset(
    val id: String,
    val label: String,
    val visualStyle: MapVisualStyle,
    val mapType: MapTypeOption
) {
    DARK("dark", "Dark", MapVisualStyle.DARK, MapTypeOption.STANDARD),
    LIBERTY("liberty", "Classic", MapVisualStyle.LIBERTY, MapTypeOption.STANDARD),
    BRIGHT("bright", "Bright", MapVisualStyle.BRIGHT, MapTypeOption.STANDARD),
    MINIMAL("minimal", "Minimal", MapVisualStyle.MINIMAL, MapTypeOption.STANDARD),
    FIORD("fiord", "Fjord", MapVisualStyle.FIORD, MapTypeOption.STANDARD),
    SATELLITE("satellite", "Satellite", MapVisualStyle.DARK, MapTypeOption.SATELLITE);

    companion object {
        fun fromId(id: String?): TrailMapStylePreset? =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) }

        fun fromCurrentSettings(
            visualStyle: MapVisualStyle,
            mapType: MapTypeOption
        ): TrailMapStylePreset {
            if (mapType == MapTypeOption.SATELLITE || mapType == MapTypeOption.HYBRID) {
                return SATELLITE
            }
            return entries.firstOrNull { it.visualStyle == visualStyle && it.mapType == MapTypeOption.STANDARD }
                ?: DARK
        }
    }
}

/**
 * Structured Finish Run payload stored backwards-compatibly inside [StopwatchSession.notes]
 * so existing backups, CSV/GPX exports, and Room schemas remain 100% intact.
 */
data class SessionLogMetadata(
    val title: String = "",
    val description: String = "",
    val activityType: RunActivityType? = null,
    val tags: List<String> = emptyList(),
    val mapStylePreset: TrailMapStylePreset? = null
) {
    fun hasAnyContent(): Boolean =
        title.isNotBlank() ||
            description.isNotBlank() ||
            activityType != null ||
            tags.isNotEmpty() ||
            mapStylePreset != null

    fun encodeToNotes(): String? {
        val cleanTitle = title.trim().replace("\n", " ")
        val cleanDesc = description.trim()
        val cleanTags = tags.map { it.trim().replace(",", "").replace("]", "") }
            .filter { it.isNotEmpty() }
            .distinct()

        val metaTokens = buildList {
            activityType?.let { add("TYPE:${it.id}") }
            if (cleanTags.isNotEmpty()) add("TAGS:${cleanTags.joinToString(",")}")
            mapStylePreset?.let { add("MAP:${it.id}") }
        }
        if (cleanTitle.isEmpty() && cleanDesc.isEmpty() && metaTokens.isEmpty()) {
            return null
        }

        val lines = buildList {
            if (cleanTitle.isNotEmpty()) {
                add(cleanTitle)
            } else if (cleanDesc.isNotEmpty()) {
                // Keep first line blank if only description exists? No, preserve description directly
                // when title is omitted and avoid double newlines.
            }
            if (cleanDesc.isNotEmpty()) {
                add(cleanDesc)
            }
            if (metaTokens.isNotEmpty()) {
                add(META_PREFIX + metaTokens.joinToString(" | ") + META_SUFFIX)
            }
        }
        return lines.joinToString("\n").takeIf { it.isNotBlank() }
    }

    companion object {
        private const val META_PREFIX = "[[DR:"
        private const val META_SUFFIX = "]]"

        fun parse(rawNotes: String?): SessionLogMetadata {
            if (rawNotes.isNullOrBlank()) return SessionLogMetadata()
            val allLines = rawNotes.lines()
            val contentLines = mutableListOf<String>()
            var parsedType: RunActivityType? = null
            var parsedTags: List<String> = emptyList()
            var parsedMapStyle: TrailMapStylePreset? = null

            for (line in allLines) {
                val trimmed = line.trim()
                if (trimmed.startsWith(META_PREFIX) && trimmed.endsWith(META_SUFFIX)) {
                    val inner = trimmed.removePrefix(META_PREFIX).removeSuffix(META_SUFFIX)
                    for (token in inner.split("|")) {
                        val part = token.trim()
                        when {
                            part.startsWith("TYPE:") ->
                                parsedType = RunActivityType.fromId(part.removePrefix("TYPE:"))
                            part.startsWith("TAGS:") ->
                                parsedTags = part.removePrefix("TAGS:")
                                    .split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .distinct()
                            part.startsWith("MAP:") ->
                                parsedMapStyle = TrailMapStylePreset.fromId(part.removePrefix("MAP:"))
                        }
                    }
                } else {
                    contentLines.add(line)
                }
            }

            while (contentLines.isNotEmpty() && contentLines.last().isBlank()) {
                contentLines.removeAt(contentLines.lastIndex)
            }
            while (contentLines.isNotEmpty() && contentLines.first().isBlank()) {
                contentLines.removeAt(0)
            }

            val title = contentLines.firstOrNull()?.trim().orEmpty()
            val description = contentLines.drop(1).joinToString("\n").trim()
            return SessionLogMetadata(
                title = title,
                description = description,
                activityType = parsedType,
                tags = parsedTags,
                mapStylePreset = parsedMapStyle
            )
        }
    }
}
