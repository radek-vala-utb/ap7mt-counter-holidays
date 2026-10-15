package cz.utb.ap7mt.counter.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HolidayDao {
    @Transaction
    @Query("SELECT * FROM holiday_cache WHERE id = 1")
    abstract fun observeCache(): Flow<StoredHolidayCache?>

    @Query("DELETE FROM holidays")
    abstract suspend fun deleteHolidays()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertHolidays(items: List<HolidayEntity>)

    @Upsert
    abstract suspend fun putMetadata(metadata: CacheMetadata)

    @Transaction
    open suspend fun replaceCache(items: List<HolidayEntity>, metadata: CacheMetadata) {
        deleteHolidays()
        insertHolidays(items)
        putMetadata(metadata)
    }
}
