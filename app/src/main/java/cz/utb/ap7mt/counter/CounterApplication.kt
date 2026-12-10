package cz.utb.ap7mt.counter

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import cz.utb.ap7mt.counter.data.local.HolidayDatabase
import cz.utb.ap7mt.counter.data.local.HolidayPreferences
import cz.utb.ap7mt.counter.data.remote.createHolidayApi
import cz.utb.ap7mt.counter.data.repository.DefaultHolidayRepository
import cz.utb.ap7mt.counter.data.repository.HolidayRepository

val Context.counterDataStore by preferencesDataStore(name = "counter")

class CounterApplication : Application() {
    val holidayApi by lazy { createHolidayApi() }
    private val holidayDatabase by lazy {
        Room.databaseBuilder(this, HolidayDatabase::class.java, "holidays.db").build()
    }
    private val holidayPreferences by lazy { HolidayPreferences(counterDataStore) }
    val holidayRepository: HolidayRepository by lazy {
        DefaultHolidayRepository(holidayApi, holidayDatabase.holidays(), holidayPreferences)
    }
    val counterRepository by lazy { CounterRepository(counterDataStore) }
}
