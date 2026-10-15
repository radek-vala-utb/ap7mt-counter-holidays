package cz.utb.ap7mt.counter.data.remote

import cz.utb.ap7mt.counter.ui.holidays.Holiday
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class HolidayNameDto(val language: String, val text: String)

@Serializable
data class HolidayDto(val id: String, val startDate: String, val name: List<HolidayNameDto>) {
    fun toHoliday(): Holiday {
        require(id.isNotBlank()) { "Svátek nemá ID" }
        val title = name.firstOrNull { it.language.equals("CS", ignoreCase = true) }?.text
            ?: name.firstOrNull()?.text ?: "Svátek"
        return Holiday(id, title.ifBlank { "Svátek" }, LocalDate.parse(startDate))
    }
}
