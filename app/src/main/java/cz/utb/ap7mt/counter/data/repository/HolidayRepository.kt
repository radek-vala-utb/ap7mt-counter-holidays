package cz.utb.ap7mt.counter.data.repository

import cz.utb.ap7mt.counter.data.local.CacheMetadata
import cz.utb.ap7mt.counter.data.local.HolidayDao
import cz.utb.ap7mt.counter.data.local.HolidayEntity
import cz.utb.ap7mt.counter.data.local.HolidayPreferences
import cz.utb.ap7mt.counter.data.remote.HolidayApi
import cz.utb.ap7mt.counter.ui.holidays.Holiday
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import java.time.Clock
import java.time.LocalDate

data class HolidayCache(
    val holidays: List<Holiday>,
    val from: LocalDate,
    val to: LocalDate,
    val updatedAt: Long,
) {
    fun covers(today: LocalDate) = !from.isAfter(today) && !to.isBefore(LocalDate.of(today.year + 1, 12, 31))
}

class HolidayRepository(
    private val api: HolidayApi,
    private val dao: HolidayDao,
    private val preferences: HolidayPreferences,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val refreshLock = Mutex()

    fun observeHolidays(): Flow<HolidayCache?> = dao.observeCache().map { cache ->
        cache?.let {
            HolidayCache(
                it.holidays.map { row -> row.toHoliday() },
                LocalDate.parse(it.metadata.validFrom),
                LocalDate.parse(it.metadata.validTo),
                it.metadata.updatedAt,
            )
        }
    }

    fun observeSelectedHolidayId(): Flow<String?> = preferences.selectedId

    suspend fun selectHoliday(id: String) {
        preferences.select(id)
    }

    suspend fun refresh(today: LocalDate) {
        if (!refreshLock.tryLock()) return
        try {
            val end = LocalDate.of(today.year + 1, 12, 31)
            // Network and validation happen BEFORE changing the database.
            val holidays = api.holidays(today.toString(), end.toString()).map { it.toHoliday() }
            require(holidays.map { it.id }.distinct().size == holidays.size) { "Duplicitní ID svátku" }
            val rows = holidays.filter { !it.date.isBefore(today) && !it.date.isAfter(end) }
                .map { HolidayEntity(it.id, it.name, it.date.toString()) }
            dao.replaceCache(
                rows,
                CacheMetadata(
                    validFrom = today.toString(),
                    validTo = end.toString(),
                    updatedAt = clock.millis(),
                ),
            )
        } finally { refreshLock.unlock() }
    }
}
