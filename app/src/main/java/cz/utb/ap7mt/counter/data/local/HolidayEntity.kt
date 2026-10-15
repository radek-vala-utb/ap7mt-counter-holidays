package cz.utb.ap7mt.counter.data.local

import androidx.room.*
import cz.utb.ap7mt.counter.ui.holidays.Holiday
import java.time.LocalDate

@Entity(tableName = "holidays")
data class HolidayEntity(
    @PrimaryKey val id: String,
    val name: String,
    val date: String,
    val cacheId: Int = 1,
) {
    fun toHoliday() = Holiday(id, name, LocalDate.parse(date))
}

@Entity(tableName = "holiday_cache")
data class CacheMetadata(
    @PrimaryKey val id: Int = 1,
    val validFrom: String,
    val validTo: String,
    val updatedAt: Long,
)

data class StoredHolidayCache(
    @Embedded val metadata: CacheMetadata,
    @Relation(parentColumn = "id", entityColumn = "cacheId")
    val holidays: List<HolidayEntity>,
)
