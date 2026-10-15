package cz.utb.ap7mt.counter

import cz.utb.ap7mt.counter.data.remote.*
import cz.utb.ap7mt.counter.ui.holidays.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*

@OptIn(ExperimentalCoroutinesApi::class)
class HolidayViewModelTest {
    @Test fun refreshFailureKeepsPreviousDataAndDoesNotDuplicateRequests() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var calls = 0
            val api = object : HolidayApi {
                override suspend fun holidays(from: String, to: String, country: String, language: String): List<HolidayDto> {
                    calls++
                    assertEquals("2026-10-15", from)
                    assertEquals("2027-12-31", to)
                    if (calls > 1) throw java.io.IOException("offline")
                    return listOf(HolidayDto("id", "2026-10-28", listOf(HolidayNameDto("CS", "Svátek"))))
                }
            }
            val model = HolidayViewModel(api, Clock.fixed(Instant.parse("2026-10-15T12:00:00Z"), ZoneOffset.UTC))
            model.onVisible(); model.onVisible()
            runCurrent()
            assertEquals(1, calls)
            assertEquals("id", model.ui.value.selected?.id)
            model.refresh(); runCurrent()
            assertNotNull(model.ui.value.error)
            assertEquals("id", model.ui.value.selected?.id)
            assertFalse(model.ui.value.refreshing)
        } finally { Dispatchers.resetMain() }
    }
}
