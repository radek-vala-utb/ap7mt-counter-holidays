package cz.utb.ap7mt.counter.ui.holidays

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.ap7mt.counter.data.local.HolidayPreferences
import cz.utb.ap7mt.counter.data.repository.HolidayRepository
import cz.utb.ap7mt.counter.data.repository.HolidayCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

class HolidayViewModel(
    private val repository: HolidayRepository,
    private val preferences: HolidayPreferences,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val mutableUi = MutableStateFlow(HolidayUiState(today = LocalDate.now(clock)))
    val ui = mutableUi.asStateFlow()
    private var cache: HolidayCache? = null
    private var observation: Job? = null

    init { observe() }

    private fun observe() {
        observation?.cancel()
        observation = viewModelScope.launch {
            try {
                // Wait for BOTH database and saved selection, avoiding an initial reset.
                combine(repository.observeHolidays(), preferences.selectedId) { data, selected -> data to selected }
                    .collect { (data, selected) ->
                        cache = data
                        mutableUi.update { it.copy(
                            holidays = data?.holidays.orEmpty(), selectedId = selected,
                            lastUpdated = data?.updatedAt, loading = false,
                            coverageWarning = data != null && !data.covers(it.today),
                        ) }
                    }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUi.update { it.copy(loading = false, error = "Lokální data nelze načíst. Zkuste Obnovit.") }
            }
        }
    }
    fun onVisible() {
        updateToday()
        refresh()
    }
    fun updateToday() {
        val today = LocalDate.now(clock)
        val changed = ui.value.today != today
        mutableUi.update { it.copy(today = today, coverageWarning = cache?.covers(today) == false) }
        if (changed && cache?.covers(today) != true) refresh()
    }
    fun select(id: String) {
        viewModelScope.launch {
            try {
                preferences.select(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUi.update { it.copy(error = "Výběr svátku se nepodařilo uložit.") }
            }
        }
    }
    fun refresh() {
        if (ui.value.refreshing) return
        if (observation?.isActive != true) observe()
        val today = LocalDate.now(clock)
        mutableUi.update { it.copy(today = today, refreshing = true, error = null) }
        viewModelScope.launch {
            try {
                repository.refresh(today)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUi.update { it.copy(loading = false, error = "Obnova se nezdařila. Zobrazuji dostupná uložená data; zkuste Obnovit.") }
            } finally {
                mutableUi.update { it.copy(refreshing = false) }
            }
        }
    }
}
