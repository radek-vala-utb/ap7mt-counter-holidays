package cz.utb.ap7mt.counter

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

val Context.counterDataStore by preferencesDataStore(name = "counter")

class CounterApplication : Application() {
    val holidayApi by lazy { cz.utb.ap7mt.counter.data.remote.createHolidayApi() }
    private val holidayDatabase by lazy {
        androidx.room.Room.databaseBuilder(this, cz.utb.ap7mt.counter.data.local.HolidayDatabase::class.java, "holidays.db").build()
    }
    val holidayRepository: cz.utb.ap7mt.counter.data.repository.HolidayRepository by lazy {
        cz.utb.ap7mt.counter.data.repository.DefaultHolidayRepository(holidayApi, holidayDatabase.holidays())
    }
    val holidayPreferences by lazy { cz.utb.ap7mt.counter.data.local.HolidayPreferences(counterDataStore) }
    val counterRepository by lazy { CounterRepository(counterDataStore) }
}
