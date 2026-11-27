# CV5 – Doplněk: automatické ověření

> Tento návod realizujte v [prvním repozitáři ak7mt-first-counter](https://github.com/radek-vala-utb/ak7mt-first-counter). Zde je přiložen jako návazný materiál; uvedené větve CV1–CV5 patří do prvního repozitáře.

[Zpět na postup](cv05-datastore.md). Tento doplněk otevřete po dokončení aplikace. Testy jsou uvedené jako celé soubory.


Vytvořte dva lokální testovací soubory v `src/test` a jeden test obrazovky v `src/androidTest`. Starý CounterViewModelTest z předchozí větve následně odstraňte podle samostatné části níže.

**Vytvořte nový soubor `app/src/test/java/cz/utb/ap7mt/counter/CounterStateTest.kt`:**

<!-- source-file: app/src/test/java/cz/utb/ap7mt/counter/CounterStateTest.kt -->
```kotlin
package cz.utb.ap7mt.counter

import org.junit.Assert.*
import org.junit.Test

class CounterStateTest {
    @Test fun bounds() {
        assertEquals(0, CounterState().decrement().count)
        assertEquals(Int.MAX_VALUE, CounterState(count = Int.MAX_VALUE).increment().count)
    }
    @Test fun snapshotAndResetAreOneChange() {
        val original = CounterState("  Hosté  ", 7)
        val saved = original.save("one", 42)
        assertEquals("", saved.name)
        assertEquals(0, saved.count)
        assertEquals(CounterHistoryItem("one", "Hosté", 7, 42), saved.history.single())
        assertEquals(7, original.count)
        assertEquals(CounterState(), CounterState("  ").save("empty", 1).copy(name = ""))
    }
    @Test fun retainsOnlyNewestHundred() {
        var state = CounterState()
        repeat(101) { state = state.copy(name = "N").save(it.toString(), it.toLong()) }
        assertEquals(100, state.history.size)
        assertEquals("100", state.history.first().id)
        assertEquals("1", state.history.last().id)
    }
}
```

**Vytvořte nový soubor `app/src/test/java/cz/utb/ap7mt/counter/CounterRepositoryTest.kt`:**

<!-- source-file: app/src/test/java/cz/utb/ap7mt/counter/CounterRepositoryTest.kt -->
```kotlin
package cz.utb.ap7mt.counter

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CounterRepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun roundTripAndConcurrentUpdates() = runBlocking {
        val file = folder.newFolder().resolve("test.preferences_pb")
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(scope = firstScope) { file }
        val repository = CounterRepository(store)
        val name = "A | B ;;; \"Citace\"".replace("\\", "")
        repository.update { it.copy(name = name) }
        coroutineScope { repeat(30) { launch { repository.update { it.increment() } } } }
        repository.update { it.save("id", 12).copy(name = "Rozepsané", count = 4) }
        firstScope.coroutineContext[Job]!!.cancelAndJoin()
        val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val reopened = CounterRepository(PreferenceDataStoreFactory.create(scope = secondScope) { file })
            val state = reopened.state.first()
            assertEquals(30, state.history.single().value)
            assertEquals(name, state.history.single().name)
            assertEquals("Rozepsané", state.name)
            assertEquals(4, state.count)
            reopened.update { it.copy(history = emptyList()) }
            assertTrue(reopened.state.first().history.isEmpty())
        } finally { secondScope.coroutineContext[Job]!!.cancelAndJoin() }
    }

    @Test fun corruptJsonIsNotOverwritten() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(scope = scope) { folder.newFolder().resolve("bad.preferences_pb") }
        val key = stringPreferencesKey("counter_state")
        try {
            store.edit { it[key] = "not json" }
            val result = runCatching { CounterRepository(store).update { CounterState() } }
            assertTrue(result.isFailure)
            assertEquals("not json", store.data.first()[key])
        } finally { scope.coroutineContext[Job]!!.cancelAndJoin() }
    }
}
```

**Vytvořte nový soubor `app/src/androidTest/java/cz/utb/ap7mt/counter/CounterAppTest.kt`:**

<!-- source-file: app/src/androidTest/java/cz/utb/ap7mt/counter/CounterAppTest.kt -->
```kotlin
package cz.utb.ap7mt.counter

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class CounterAppTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun rapidTypingSavingAndTabs() {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Název počítadla").fetchSemanticsNodes().isNotEmpty()
        }
        val name = "Návštěvníci | ;;; " + System.nanoTime()
        compose.onNodeWithText("Reset").performClick()
        compose.onNodeWithText("Název počítadla").performTextReplacement(name)
        repeat(5) { compose.onNodeWithText("+1").performClick() }
        compose.onNodeWithText("Název počítadla").assertTextContains(name)
        compose.onNodeWithText("Uložit do historie").performScrollTo().performClick()
        compose.onNodeWithText("Historie").performClick()
        compose.onNodeWithText(name).assertIsDisplayed()
        compose.onNodeWithText("5").assertIsDisplayed()
        compose.onAllNodesWithText("Smazat záznam")[0].performClick()
        compose.onNodeWithText(name).assertDoesNotExist()
    }
}
```

`CounterStateTest` ověřuje číselné hranice, vytvoření snímku s resetem formuláře a omezení historie na sto položek. Nepotřebuje Android.

`CounterRepositoryTest` používá skutečný DataStore v dočasné složce. Ověřuje souběžné přírůstky, JSON s nestandardními znaky, zavření původního úložiště a obnovení dat novou instancí. Původní scope se před znovuotevřením ukončí; dva aktivní DataStore pro jeden soubor bychom vytvářet neměli. Druhý test vloží neplatný JSON a kontroluje, že neúspěšná změna původní obsah nepřepíše.

`CounterAppTest` běží v Androidu a obsluhuje skutečné UI: zadání názvu, přírůstky, uložení, přepnutí záložky a smazání snímku. `createAndroidComposeRule` spustí MainActivity; `waitUntil` počká na načtení formuláře. Test vytváří vlastní rozpoznatelný název, aby nebyl závislý na jiném uloženém snímku.

## Odstranění nahrazených testů

Následující testy patří ke starému rozhraní. Nové testy uvedené výše je nahrazují, proto tyto původní soubory **odstraňte** (Delete v IDE). Nemažte celý adresář testů:

- `app/src/test/java/cz/utb/ap7mt/counter/CounterViewModelTest.kt`

<!-- delete-file: app/src/test/java/cz/utb/ap7mt/counter/CounterViewModelTest.kt -->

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

