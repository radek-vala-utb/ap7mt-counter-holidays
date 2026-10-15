package cz.utb.ap7mt.counter

import cz.utb.ap7mt.counter.ui.holidays.*
import cz.utb.ap7mt.counter.data.remote.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HolidayTest {
    @Test fun calendarDaysAcrossDstAndYear() {
        assertEquals(1L, daysUntil(LocalDate.parse("2026-03-29"), LocalDate.parse("2026-03-30")))
        assertEquals(1L, daysUntil(LocalDate.parse("2026-12-31"), LocalDate.parse("2027-01-01")))
        assertEquals(0L, daysUntil(LocalDate.parse("2026-10-28"), LocalDate.parse("2026-10-28")))
    }
    @Test fun selectionFallsBackAndPreservesDistinctSameDayHolidays() {
        val today = LocalDate.parse("2027-01-01")
        val items = listOf(Holiday("past", "Old", today.minusDays(1)), Holiday("b", "B", today), Holiday("a", "A", today))
        val available = upcoming(items, today)
        assertEquals(listOf("a", "b"), available.map { it.id })
        assertEquals("a", selectedHoliday(available, "past")?.id)
        assertEquals("b", selectedHoliday(available, "b")?.id)
        assertNull(selectedHoliday(emptyList(), null))
    }
    @Test fun selectsCzechTranslation() {
        val dto = HolidayDto("id", "2026-10-28", listOf(HolidayNameDto("EN", "Holiday"), HolidayNameDto("CS", "Svátek")))
        assertEquals("Svátek", dto.toHoliday().name)
    }
}
