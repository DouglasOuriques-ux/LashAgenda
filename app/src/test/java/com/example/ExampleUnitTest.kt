package com.example

import com.example.calendar.buildCalendarEventWindow
import com.example.data.LashMappingRecord
import com.example.data.MAPPING_NAO_INFORMADO
import com.example.data.MappingPreset
import com.example.data.buildCalendarMonthGrid
import com.example.data.formatSectorSizes
import com.example.data.parseCustomMappingDetails
import com.example.data.parseMappingSelection
import com.example.data.parseSectorSizes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class ExampleUnitTest {
    @Test
    fun parseSectorSizes_handlesDelimitersAndClamps() {
        assertEquals(listOf(8, 9, 10, 11, 12, 11), parseSectorSizes("8-9-10-11-12-11"))
        assertEquals(listOf(7, 8, 9, 10, 12, 13), parseSectorSizes("7 / 8 / 9 / 10 / 12 / 13"))
        assertEquals(listOf(6, 16, 10, 10, 10, 10), parseSectorSizes("5-18-10"))
        assertEquals(listOf(8, 9, 10, 11, 12, 11), parseSectorSizes("Gatinho sem tamanhos"))
    }

    @Test
    fun mappingPreset_formatsConsistentSixSectors() {
        val fox = MappingPreset.fromLabel("fox eyes")
        assertNotNull(fox)
        assertEquals("7-8-9-10-12-13", formatSectorSizes(fox!!.sizes))
    }

    @Test
    fun mappingRecord_toCreateMap_clampsRatingAndOmitsDocumentId() {
        val record = LashMappingRecord(
            id = "temp_id",
            clientId = "cli_1",
            clientName = "Juliana Mendes",
            sectorSizes = "8-9-10-11-12-11",
            retentionRating = 99L
        )
        val map = record.toCreateMap("uid_1")
        assertFalse(map.containsKey("id"))
        assertEquals("uid_1", map["userId"])
        assertEquals(5L, map["retentionRating"])
        assertEquals("8-9-10-11-12-11", map["sectorSizes"])
    }

    @Test
    fun parseMappingSelection_extractsStyleAndCurvatureAndHandlesUninformed() {
        assertEquals("" to "", parseMappingSelection(MAPPING_NAO_INFORMADO))
        assertEquals("Gatinho" to "CC", parseMappingSelection("Gatinho • Curv. CC"))
        assertEquals("Kim K" to "CC", parseMappingSelection("Kim K (Spikes) • Curv. CC"))
    }

    @Test
    fun parseCustomMappingDetails_extractsStyleCurvatureAndRange() {
        val details = parseCustomMappingDetails("Wispy Fox • Curv. L • 8-12mm")
        assertEquals("Wispy Fox", details.style)
        assertEquals("L", details.curvature)
        assertEquals("0.07", details.thickness)
        assertEquals("8-8-9-10-11-12", details.sectorSizes)
    }

    @Test
    fun buildCalendarMonthGrid_alignsWeeksToSevenColumns() {
        val dec2026 = buildCalendarMonthGrid(2026, 11)
        assertTrue(dec2026.size % 7 == 0)
        val days = dec2026.filterNotNull()
        assertEquals(31, days.size)
        assertEquals("2026-12-01", days.first().dateKey)
        assertEquals("2026-12-31", days.last().dateKey)
    }

    @Test
    fun buildCalendarEventWindow_formatsIsoDatesAndHandlesMidnightRollover() {
        val tz = TimeZone.getTimeZone("America/Sao_Paulo")
        val sameDay = buildCalendarEventWindow("2026-12-10", "14:00", 120L, tz)
        assertEquals("2026-12-10T14:00:00", sameDay.startDateTimeIso)
        assertEquals("2026-12-10T16:00:00", sameDay.endDateTimeIso)
        assertEquals("America/Sao_Paulo", sameDay.timeZoneId)

        val rollover = buildCalendarEventWindow("2026-12-10", "23:00", 120L, tz)
        assertEquals("2026-12-10T23:00:00", rollover.startDateTimeIso)
        assertEquals("2026-12-11T01:00:00", rollover.endDateTimeIso)
    }
}


