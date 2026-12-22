package com.virgees.deltarun

import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.RunActivityType
import com.virgees.deltarun.domain.model.SessionLogMetadata
import com.virgees.deltarun.domain.model.TrailMapStylePreset
import com.virgees.deltarun.map.MapTypeOption
import com.virgees.deltarun.map.MapVisualStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SessionLogMetadataTest {

    @Test
    fun encodeAndParse_fullMetadataRoundTrip() {
        val original = SessionLogMetadata(
            title = "Morning Tempo",
            description = "Felt smooth through 5K.\nNegative split on final loop.",
            activityType = RunActivityType.TEMPO,
            tags = listOf("Session", "Push", "PB Attempt"),
            mapStylePreset = TrailMapStylePreset.FIORD
        )

        val encoded = original.encodeToNotes()
        val parsed = SessionLogMetadata.parse(encoded)

        assertEquals(original.title, parsed.title)
        assertEquals(original.description, parsed.description)
        assertEquals(original.activityType, parsed.activityType)
        assertEquals(original.tags, parsed.tags)
        assertEquals(original.mapStylePreset, parsed.mapStylePreset)
    }

    @Test
    fun encode_emptyMetadataReturnsNull() {
        val empty = SessionLogMetadata(
            title = "   ",
            description = "",
            activityType = null,
            tags = emptyList(),
            mapStylePreset = null
        )
        assertNull(empty.encodeToNotes())
    }

    @Test
    fun parse_legacyPlainNotesBackwardsCompatible() {
        val parsed = SessionLogMetadata.parse("Track Intervals\nGreat wind conditions")

        assertEquals("Track Intervals", parsed.title)
        assertEquals("Great wind conditions", parsed.description)
        assertNull(parsed.activityType)
        assertEquals(emptyList<String>(), parsed.tags)
        assertNull(parsed.mapStylePreset)
    }

    @Test
    fun parse_tagsOnlyWithoutTitleOrDescription() {
        val original = SessionLogMetadata(
            activityType = RunActivityType.WALK,
            tags = listOf("Recovery", "Easy"),
            mapStylePreset = TrailMapStylePreset.SATELLITE
        )
        val parsed = SessionLogMetadata.parse(original.encodeToNotes())

        assertEquals("", parsed.title)
        assertEquals("", parsed.description)
        assertEquals(RunActivityType.WALK, parsed.activityType)
        assertEquals(listOf("Recovery", "Easy"), parsed.tags)
        assertEquals(TrailMapStylePreset.SATELLITE, parsed.mapStylePreset)
    }

    @Test
    fun trailMapPreset_mapsFromCurrentSettings() {
        assertEquals(
            TrailMapStylePreset.SATELLITE,
            TrailMapStylePreset.fromCurrentSettings(MapVisualStyle.LIBERTY, MapTypeOption.SATELLITE)
        )
        assertEquals(
            TrailMapStylePreset.SATELLITE,
            TrailMapStylePreset.fromCurrentSettings(MapVisualStyle.DARK, MapTypeOption.HYBRID)
        )
        assertEquals(
            TrailMapStylePreset.BRIGHT,
            TrailMapStylePreset.fromCurrentSettings(MapVisualStyle.BRIGHT, MapTypeOption.STANDARD)
        )
    }

    @Test
    fun appSettings_warmUpAndCoolDownDefaultToOptionalOff() {
        val defaults = AppSettings()
        assertFalse(defaults.warmUpGuideEnabled)
        assertFalse(defaults.coolDownGuideEnabled)
    }
}
