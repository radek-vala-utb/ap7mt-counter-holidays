# CV7 – Doplněk: automatické ověření

[Zpět na postup](cv07-holidays-room.md). Tento doplněk otevřete po dokončení aplikace. Testy jsou uvedené jako celé soubory.


Přidejte dva testy do `app/src/androidTest`. Místo skutečného veřejného serveru používají řízené vstupy. Původní lokální HolidayViewModelTest z CV6 následně odstraňte podle pokynů níže; ostatní lokální testy zůstávají.

**Vytvořte nový soubor `app/src/androidTest/java/cz/utb/ap7mt/counter/HolidayRepositoryTest.kt`:**

<!-- source-file: app/src/androidTest/java/cz/utb/ap7mt/counter/HolidayRepositoryTest.kt -->
```kotlin
package cz.utb.ap7mt.counter

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import cz.utb.ap7mt.counter.data.local.*
import cz.utb.ap7mt.counter.data.remote.*
import cz.utb.ap7mt.counter.data.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.util.UUID

class HolidayRepositoryTest {
    private val today = LocalDate.parse("2026-10-15")
    private class FakeApi : HolidayApi {
        var fail = false
        var response = listOf(HolidayDto("id", "2026-10-28", listOf(HolidayNameDto("CS", "Svátek"))))
        override suspend fun holidays(from: String, to: String, country: String, language: String): List<HolidayDto> {
            if (fail) throw java.io.IOException("offline")
            return response
        }
    }

    @Test fun cacheSurvivesRestartFailureAndRemovesStaleRows() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "test-${UUID.randomUUID()}.db"
        val preferencesFile = File(context.cacheDir, "$name.preferences_pb")
        val storeJob = SupervisorJob()
        val preferences = HolidayPreferences(
            PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + storeJob)) { preferencesFile }
        )
        var database = Room.databaseBuilder(context, HolidayDatabase::class.java, name).build()
        val api = FakeApi()
        try {
            var repository = DefaultHolidayRepository(api, database.holidays(), preferences)
            assertNull(repository.observeHolidays().first())
            assertNull(repository.observeSelectedHolidayId().first())
            api.fail = true
            assertTrue(runCatching { repository.refresh(today) }.isFailure)
            assertNull(repository.observeHolidays().first())
            api.fail = false
            repository.refresh(today); repository.refresh(today)
            assertEquals(1, repository.observeHolidays().first()!!.holidays.size)
            repository.selectHoliday("id")
            database.close()
            database = Room.databaseBuilder(context, HolidayDatabase::class.java, name).build()
            repository = DefaultHolidayRepository(api, database.holidays(), preferences)
            api.fail = true
            assertTrue(runCatching { repository.refresh(today) }.isFailure)
            assertEquals("id", repository.observeHolidays().first()!!.holidays.single().id)
            assertEquals("id", repository.observeSelectedHolidayId().first())
            api.fail = false
            api.response = listOf(HolidayDto("id", "invalid", emptyList()))
            assertTrue(runCatching { repository.refresh(today) }.isFailure)
            assertEquals("id", repository.observeHolidays().first()!!.holidays.single().id)
            api.response = emptyList()
            repository.refresh(today)
            val empty = repository.observeHolidays().first()!!
            assertTrue(empty.holidays.isEmpty())
            assertTrue(empty.covers(today))
            assertFalse(empty.covers(LocalDate.parse("2027-01-01")))
        } finally {
            database.close()
            context.deleteDatabase(name)
            storeJob.cancelAndJoin()
            preferencesFile.delete()
        }
    }

    @Test fun failedInsertRollsBackDeletion() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, HolidayDatabase::class.java).build()
        try {
            val dao = database.holidays()
            val metadata = CacheMetadata(validFrom = "2026-10-15", validTo = "2027-12-31", updatedAt = 42)
            val original = HolidayEntity("original", "Původní", "2026-10-28")
            dao.replaceCache(listOf(original), metadata)
            val duplicate = HolidayEntity("same", "Nový", "2026-11-17")
            assertTrue(runCatching { dao.replaceCache(listOf(duplicate, duplicate), metadata.copy(updatedAt = 99)) }.isFailure)
            val retained = dao.observeCache().first()!!
            assertEquals(listOf(original), retained.holidays)
            assertEquals(42L, retained.metadata.updatedAt)
        } finally { database.close() }
    }
}
```

**Vytvořte nový soubor `app/src/androidTest/java/cz/utb/ap7mt/counter/HolidayScreenTest.kt`:**

<!-- source-file: app/src/androidTest/java/cz/utb/ap7mt/counter/HolidayScreenTest.kt -->
```kotlin
package cz.utb.ap7mt.counter

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import cz.utb.ap7mt.counter.ui.holidays.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

class HolidayScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsCountdownAndForwardsSelection() {
        val today = LocalDate.parse("2026-10-15")
        var selected: String? = null
        compose.setContent {
            MaterialTheme {
                HolidayScreen(HolidayUiState(today = today, holidays = listOf(
                    Holiday("one", "První", today.plusDays(1)), Holiday("two", "Druhý", today.plusDays(3)),
                ), loading = false), { selected = it }, {})
            }
        }
        compose.onNodeWithText("Zbývá dnů: 1").assertIsDisplayed()
        compose.onNodeWithText("18. 10. 2026 – Druhý").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("two", selected) }
    }
}
```

HolidayRepositoryTest používá skutečnou Room databázi. První scénář ověřuje prázdný začátek, chybu bez cache, opakované načtení bez duplicit, zavření a znovuotevření souboru, výpadek API i neplatné datum při již existujících datech. V odděleném testovacím DataStore také uloží výběr přes repository a po znovuvytvoření repository a výpadku API přečte stejné ID. Nakonec ověří, že úspěšná prázdná odpověď vymaže staré položky, ale zachová metadata pokrytí.

Druhý scénář záměrně vloží duplicitní primární klíč do transakce. Očekává chybu a kontroluje, že starý řádek i metadata zůstaly zachované. Tím skutečně ověřuje rollback, nikoliv pouze volání pomocné metody.

HolidayScreenTest vykreslí obrazovku se dvěma svátky, ověří odpočet a klikne na druhou volbu. `performScrollTo()` zpřístupní prvek, který může být níže v seznamu. Callback si test zaznamená do proměnné a zkontroluje předané ID.

Testy nevypínají Wi-Fi a nepotřebují online server; chybu sítě vytváří FakeApi. Skutečné online načtení je samostatný ruční scénář.

## Odstranění nahrazených testů

Následující testy patří ke starému rozhraní. Nové testy uvedené výše je nahrazují, proto tyto původní soubory **odstraňte** (Delete v IDE). Nemažte celý adresář testů:

- `app/src/test/java/cz/utb/ap7mt/counter/HolidayViewModelTest.kt`

<!-- delete-file: app/src/test/java/cz/utb/ap7mt/counter/HolidayViewModelTest.kt -->

Pokud starý test ponecháte, může volat konstruktor nebo metody, které už neexistují, a blokovat testovací sestavení.

## Spuštění

Příkazy patří do kořene projektu, vedle `gradlew` a `gradlew.bat`.

macOS / Linux:

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

`assembleDebug` vytváří debug APK, `testDebugUnitTest` spouští lokální testy na počítači a `lintDebug` hledá problémy statickou analýzou. Očekávejte `BUILD SUCCESSFUL`; samotné sestavení neověřuje ruční scénáře. Lokální testy najdete v `app/src/test`, report v `app/build/reports/tests/testDebugUnitTest/index.html`. U testu lze v Android Studiu použít také zelenou šipku vedle jeho názvu.

Toto cvičení přidává i testy v `app/src/androidTest`. Spusťte emulátor nebo připojte testovací zařízení a proveďte:

```bash
./gradlew connectedDebugAndroidTest
```

Ve Windows použijte `.\gradlew.bat connectedDebugAndroidTest`. Tyto testy používají Android: v CV5 skutečnou obrazovku, v CV7 také Room databázi. Zelené lokální testy nejsou náhradou za jejich spuštění.

