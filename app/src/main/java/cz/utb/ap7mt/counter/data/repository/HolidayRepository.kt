package cz.utb.ap7mt.counter.data.repository

import cz.utb.ap7mt.counter.ui.holidays.Holiday
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class HolidayCache(
    val holidays: List<Holiday>,
    val from: LocalDate,
    val to: LocalDate,
    val updatedAt: Long,
) {
    fun covers(today: LocalDate) = !from.isAfter(today) && !to.isBefore(LocalDate.of(today.year + 1, 12, 31))
}

interface HolidayRepository {
    fun observeHolidays(): Flow<HolidayCache?>
    suspend fun refresh(today: LocalDate)
    fun observeSelectedHolidayId(): Flow<String?>
    suspend fun selectHoliday(id: String)
}
