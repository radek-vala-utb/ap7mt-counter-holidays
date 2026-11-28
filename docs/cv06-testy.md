# CV06 – Doplněk: automatické ověření

[Zpět na postup](cv06-holidays-api.md). Otevřete po dokončení aplikace. Knihovny JUnit a coroutines-test už jsou v tomto výchozím projektu zapojené. Následující bloky představují celé soubory.


Přidejte dva lokální testovací soubory; testy převzatého počítadla zůstávají.

**Vytvořte nový soubor `app/src/test/java/cz/utb/ap7mt/counter/HolidayTest.kt`:**

<!-- source-file: app/src/test/java/cz/utb/ap7mt/counter/HolidayTest.kt -->
```kotlin
package cz.utb.ap7mt.counter

import cz.utb.ap7mt.counter.ui.holidays.*
import cz.utb.ap7mt.counter.data.remote.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HolidayTest {
    @Test fun calendarDaysAcrossDstAndYear() {
        assertEquals(1L, daysUntil(LocalDate.parse("2026-03-29"), LocalDate.parse("2026-03-30")))
        assertEquals(1L, daysUntil(LocalDate.parse("2026-12-31"), LocalDate.parse("2027-01-01")))
        assertEquals(0L, daysUntil(LocalDate.parse("2026-10-28"), LocalDate.parse("2026-10-28")))
    }
    @Test fun selectionFallsBackAndPreservesDistinctSameDayHolidays() {
        val today = LocalDate.parse("2027-01-01")
        val items = listOf(Holiday("past", "Old", today.minusDays(1)), Holiday("b", "B", today), Holiday("a", "A", today))
        val available = upcoming(items, today)
        assertEquals(listOf("a", "b"), available.map { it.id })
        assertEquals("a", selectedHoliday(available, "past")?.id)
        assertEquals("b", selectedHoliday(available, "b")?.id)
        assertNull(selectedHoliday(emptyList(), null))
    }
    @Test fun selectsCzechTranslation() {
        val dto = HolidayDto("id", "2026-10-28", listOf(HolidayNameDto("EN", "Holiday"), HolidayNameDto("CS", "Svátek")))
        assertEquals("Svátek", dto.toHoliday().name)
    }
}
```

**Vytvořte nový soubor `app/src/test/java/cz/utb/ap7mt/counter/HolidayViewModelTest.kt`:**

<!-- source-file: app/src/test/java/cz/utb/ap7mt/counter/HolidayViewModelTest.kt -->
```kotlin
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
```

HolidayTest ověřuje rozdíl kalendářních dnů při změně času i roku, dnešní svátek, výběr náhradní položky a český překlad. Udržuje také dvě různé položky se stejným datem.

HolidayViewModelTest použije náhradní implementaci HolidayApi. První volání vrátí připravený seznam, další vyhodí IOException. Test kontroluje, že druhé současné otevření nezpůsobí další požadavek a že chyba obnovy zachová starý výběr.

`runTest` poskytuje testovací prostředí pro korutiny. `Dispatchers.setMain` nahrazuje Android hlavní dispatcher, `runCurrent()` zpracuje naplánovanou práci a `resetMain` v `finally` obnoví původní nastavení. Pevný Clock určuje očekávané query datum. Tyto testy neověřují dostupnost veřejného serveru ani DNS emulátoru; nečekají na reálnou síť.

## Spuštění

V kořeni projektu spusťte `./gradlew testDebugUnitTest`, ve Windows `.\gradlew.bat testDebugUnitTest`. Očekávejte `BUILD SUCCESSFUL`. Testování živého API je samostatný ruční scénář.
