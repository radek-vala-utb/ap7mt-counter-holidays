package cz.utb.ap7mt.counter.ui.holidays

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Holiday(val id: String, val name: String, val date: LocalDate)
fun daysUntil(today: LocalDate, holiday: LocalDate): Long = ChronoUnit.DAYS.between(today, holiday)
fun upcoming(holidays: List<Holiday>, today: LocalDate): List<Holiday> = holidays
    .filter { !it.date.isBefore(today) }
    .sortedWith(compareBy<Holiday> { it.date }.thenBy { it.name }.thenBy { it.id })
fun selectedHoliday(holidays: List<Holiday>, id: String?): Holiday? =
    holidays.firstOrNull { it.id == id } ?: holidays.firstOrNull()

data class HolidayUiState(
    val today: LocalDate = LocalDate.now(),
    val holidays: List<Holiday> = emptyList(),
    val selectedId: String? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val lastUpdated: Long? = null,
    val coverageWarning: Boolean = false,
) {
    val available: List<Holiday> get() = upcoming(holidays, today)
    val selected: Holiday? get() = selectedHoliday(available, selectedId)
}
