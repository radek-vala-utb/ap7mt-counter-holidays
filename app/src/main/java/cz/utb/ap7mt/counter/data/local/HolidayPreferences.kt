package cz.utb.ap7mt.counter.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.map

class HolidayPreferences(private val store: DataStore<Preferences>) {
    private val selectedKey = stringPreferencesKey("selected_holiday_id")
    val selectedId = store.data.map { it[selectedKey] }
    suspend fun select(id: String) { store.edit { it[selectedKey] = id } }
}
