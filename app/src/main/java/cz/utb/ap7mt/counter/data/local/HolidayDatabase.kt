package cz.utb.ap7mt.counter.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [HolidayEntity::class, CacheMetadata::class], version = 1, exportSchema = true)
abstract class HolidayDatabase : RoomDatabase() {
    abstract fun holidays(): HolidayDao
}
