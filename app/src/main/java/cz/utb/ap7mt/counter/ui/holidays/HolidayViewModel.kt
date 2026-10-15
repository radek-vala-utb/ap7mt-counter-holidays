package cz.utb.ap7mt.counter.ui.holidays

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.ap7mt.counter.data.remote.HolidayApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

class HolidayViewModel(private val api: HolidayApi, private val clock: Clock = Clock.systemDefaultZone()) : ViewModel() {
    private val mutableUi = MutableStateFlow(HolidayUiState(today = LocalDate.now(clock)))
    val ui = mutableUi.asStateFlow()
    private var loaded = false
    private var attempted = false
    private var requestedYear: Int? = null

    fun onVisible() {
        updateToday()
        if (!attempted) refresh()
    }
    fun updateToday() {
        val today = LocalDate.now(clock)
        mutableUi.update { it.copy(today = today) }
        if (loaded && requestedYear != today.year) refresh()
    }
    fun select(id: String) { mutableUi.update { it.copy(selectedId = id) } }
    fun refresh() {
        if (ui.value.refreshing) return
        attempted = true
        val today = LocalDate.now(clock)
        mutableUi.update { it.copy(refreshing = true, error = null, today = today) }
        viewModelScope.launch {
            try {
                val holidays = api.holidays(today.toString(), LocalDate.of(today.year + 1, 12, 31).toString()).map { it.toHoliday() }
                loaded = true
                requestedYear = today.year
                mutableUi.update { it.copy(holidays = holidays) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUi.update { it.copy(error = "Svátky se nepodařilo načíst. Zkontrolujte připojení a zkuste Obnovit.") }
            } finally {
                mutableUi.update { it.copy(loading = false, refreshing = false) }
            }
        }
    }
}
