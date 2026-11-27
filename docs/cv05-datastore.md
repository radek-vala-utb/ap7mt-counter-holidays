# CV5 – Počítadlo si pamatuje data (DataStore)

> Tento návod realizujte v [prvním repozitáři ak7mt-first-counter](https://github.com/radek-vala-utb/ak7mt-first-counter). Zde je přiložen jako návazný materiál; uvedené větve CV1–CV5 patří do prvního repozitáře.

Po ukončení aplikace se dnes ztratí rozepsaný název, hodnota i historie. Přidáme **persistenci**, tedy uložení na disk a načtení při dalším spuštění. Otočení displeje už řeší ViewModel; nyní potřebujeme přežít i ukončení procesu.

Použijeme **typovaný DataStore**, konkrétně `DataStore<CounterState>`. Ukládá celý stav počítadla včetně seznamu snímků. Vlastní serializér jej převede na JSON, tedy textový zápis objektu. Pro tuto malou historii s nejvýše 100 snímky to stačí; pro rozsáhlou historii by byla vhodnější databáze.

Typovaný DataStore může používat JSON i Protocol Buffers. Zde zůstaneme u Kotlin datových tříd a JSON; `.proto` soubor nepotřebujeme.

## 1. Připravte projekt

Pracujte v **prvním repozitáři `ak7mt-first-counter`** (zde složka `ap7mt-counter`). Výchozí větev: `first_counter_viewmodel_tabs`. Hotové řešení: `first_counter_persistance` (název včetně překlepu).

Otevřete kořen projektu v Android Studiu a spusťte výchozí aplikaci. Pokud pokračujete ve vlastním řešení, založte větev z něj. Pro připravený výchozí stav použijte:

```bash
git status
git switch first_counter_viewmodel_tabs
git switch -c student/cv05
```

Před přepnutím uložte rozpracované změny do commitu. Existující studentskou větev otevřete bez `-c`; chybějící vzdálené větve stáhněte přes `git fetch origin`. Nastavení prostředí je v [README](../README.md).

Všechny cesty jsou od kořene projektu. Kotlin soubory vytvářejte pod `app/src/main/java/cz/utb/ap7mt/counter/`; podbalíček odpovídá řádku `package`. V Android Studiu použijte **New → Kotlin Class/File**.

**Celý obsah** znamená nahradit soubor. **Kostra** znamená nejprve nahradit soubor a potom do ní postupně vložit uvedené části před poslední `}` třídy nebo objektu. Importy patří nahoru za `package`. V Gradle a TOML přidávejte řádky do existujících sekcí, nevytvářejte je podruhé. Mezi navazujícími kroky může IDE hlásit dosud chybějící metody; místa vhodná ke spuštění jsou označena jako **Kontrola**.

## 2. Přidejte knihovny

V `gradle/libs.versions.toml` v sekci **`[versions]`** přejmenujte `datastorePreferences` na `datastore`; číslo verze ponechte `1.2.1`.

V sekci **`[libraries]`** nahraďte existující řádek `androidx-datastore-preferences = ...` tímto:

```toml
androidx-datastore = { module = "androidx.datastore:datastore", version.ref = "datastore" }
```

Do téže sekce **`[libraries]`** doplňte:

```toml
androidx-lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "lifecycleRuntimeKtx" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version = "1.7.3" }
kotlinx-coroutines-test = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version = "1.9.0" }
```

Do existující sekce **`[plugins]`** přidejte:

```toml
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
```

V **`app/build.gradle.kts`** do `plugins` přidejte:

```kotlin
    alias(libs.plugins.kotlin.serialization)
```

Do `dependencies` téhož souboru přidejte:

```kotlin
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation(libs.kotlinx.coroutines.test)
```

Používáme knihovnu `datastore`, která pracuje přímo s objekty. Serializace převádí objekt na JSON a zpět; plugin k tomu vygeneruje potřebný kód. Lifecycle knihovna umožní bezpečně číst stav v Compose.

**Kontrola:** Klikněte na **Sync Now**. Před dalšími kroky musí synchronizace projít.

## 3. Popište ukládaná data

Do `CounterHistoryItem.kt` přidejte přímo nad `data class CounterHistoryItem` anotaci `@kotlinx.serialization.Serializable`. Ostatní obsah ponechte. Serializovat musíme i položky uvnitř historie.

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/CounterState.kt` – celý obsah:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/CounterState.kt -->
```kotlin
package cz.utb.ap7mt.counter

import kotlinx.serialization.Serializable

@Serializable
data class CounterState(
    val name: String = "",
    val count: Int = 0,
    val history: List<CounterHistoryItem> = emptyList(),
) {
    fun increment() = copy(count = if (count < Int.MAX_VALUE) count + 1 else count)
    fun decrement() = copy(count = (count - 1).coerceAtLeast(0))
    fun save(id: String, now: Long): CounterState {
        if (name.isBlank()) return this
        val item = CounterHistoryItem(id, name.trim(), count, now)
        return CounterState(history = (listOf(item) + history).take(100))
    }
}
```

`CounterState` sdružuje celý ukládaný stav. `copy(...)` vytvoří jeho upravenou kopii. `save` přidá snímek na začátek historie, ponechá posledních 100 a vyprázdní formulář. Prázdný název neuloží.

## 4. Naučte DataStore číst a zapisovat JSON

**Serializér** propojí Kotlin objekt a obsah souboru: `readFrom` čte JSON, `writeTo` zapisuje JSON. Hodnota `defaultValue` se použije, pokud soubor při prvním spuštění ještě neexistuje.

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/CounterStateSerializer.kt` – nejprve vytvořte tuto kostru:**

<!-- source-base: app/src/main/java/cz/utb/ap7mt/counter/CounterStateSerializer.kt -->
```kotlin
package cz.utb.ap7mt.counter

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

object CounterStateSerializer : Serializer<CounterState> {
    override val defaultValue = CounterState()
    private val json = Json { ignoreUnknownKeys = true }
}
```

**Přidejte čtení.** Metodu vložte dovnitř objektu před jeho poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/CounterStateSerializer.kt -->
```kotlin
    override suspend fun readFrom(input: InputStream): CounterState {
        val state = try {
            json.decodeFromString<CounterState>(input.readBytes().decodeToString())
        } catch (exception: SerializationException) {
            throw CorruptionException("Uložená data nejsou platný JSON počítadla.", exception)
        }
        if (state.count < 0 || state.history.any { it.value < 0 }) {
            throw CorruptionException("Uložené počítadlo obsahuje zápornou hodnotu.")
        }
        return state
    }
```

`ignoreUnknownKeys` dovolí přečíst i JSON s dalšími poli. Poškozený JSON nebo zápornou hodnotu ohlásíme jako `CorruptionException`; nesmíme je tiše nahradit prázdnou historií. Výchozí stav slouží pro chybějící soubor, nikoli pro poškozený.

**Přidejte zápis.** Opět vložte před poslední `}` objektu:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/CounterStateSerializer.kt -->
```kotlin
    override suspend fun writeTo(t: CounterState, output: OutputStream) {
        output.write(json.encodeToString(t).encodeToByteArray())
    }
```

`encodeToString` převede stav včetně historie na text a `encodeToByteArray` na bajty pro zápis do souboru. Serializér soubor sám neotevírá; proudy `input` a `output` mu předá DataStore.

## 5. Přidejte jednoduché repository

**Repository** schová přístup k úložišti. ViewModel pracuje se stavem, aniž by znal JSON nebo umístění souboru.

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/CounterRepository.kt` – celý obsah:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/CounterRepository.kt -->
```kotlin
package cz.utb.ap7mt.counter

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow

class CounterRepository(private val store: DataStore<CounterState>) {
    val state: Flow<CounterState> = store.data

    suspend fun update(transform: (CounterState) -> CounterState) {
        store.updateData { current -> transform(current) }
    }
}
```

`state` je **Flow**, zdroj postupně přicházejících stavů. `update` přijme funkci `transform`, například „zvyš hodnotu o jedna“. `updateData` načte aktuální stav, provede změnu a uloží výsledek jako jednu transakci. Souběžné přírůstky se tak neztratí. `suspend` dovoluje počkat na disk bez blokování obrazovky.

## 6. Vytvořte jednu instanci pro aplikaci

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt` – celý obsah:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt -->
```kotlin
package cz.utb.ap7mt.counter

import android.app.Application
import android.content.Context
import androidx.datastore.dataStore

val Context.counterDataStore by dataStore(
    fileName = "counter.json",
    serializer = CounterStateSerializer,
)

class CounterApplication : Application() {
    val counterRepository by lazy { CounterRepository(counterDataStore) }
}
```

Řádek s `Context.counterDataStore` patří **mimo třídu**. `fileName` určuje soubor `counter.json` v interním úložišti aplikace, `serializer` způsob jeho čtení a zápisu. Pro tento soubor vytváříme jedno sdílené úložiště; `lazy` vytvoří repository až při prvním použití.

V `app/src/main/AndroidManifest.xml` přidejte do otevíracího tagu `<application>` atribut:

```xml
android:name=".CounterApplication"
```

Ostatní atributy a obsah manifestu zachovejte. Android tak při startu použije naši třídu `Application`.

## 7. Složte nový ViewModel

Data nejprve načteme. Při psaní pak měníme obrazovku ihned a požadavky na zápis zpracujeme v pořadí. **Channel** je zde fronta těchto požadavků; potřebujeme ji, aby rychlé klikání nebo psaní nepřeházelo změny.

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/CounterViewModel.kt` – nejprve nahraďte celý obsah touto kostrou:**

<!-- source-base: app/src/main/java/cz/utb/ap7mt/counter/CounterViewModel.kt -->
```kotlin
package cz.utb.ap7mt.counter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class CounterUiState(
    val data: CounterState = CounterState(),
    val loading: Boolean = true,
    val error: String? = null,
)

class CounterViewModel(private val repository: CounterRepository) : ViewModel() {
    private val mutableUi = MutableStateFlow(CounterUiState())
    val ui = mutableUi.asStateFlow()
    private val operations = Channel<(CounterState) -> CounterState>(Channel.UNLIMITED)
    private var observation: Job? = null
}
```

`CounterUiState` rozlišuje data, načítání a chybu. Blok `init` se spustí při vytvoření ViewModelu. `viewModelScope.launch` spustí práci, kterou Android ukončí spolu s ViewModelem.

**Spusťte načtení a zpracování fronty.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/CounterViewModel.kt -->
```kotlin
    init {
        reload()
        viewModelScope.launch {
            for (operation in operations) {
                try {
                    repository.update(operation)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Reject queued edits after an error, instead of replaying stale input later.
                    while (operations.tryReceive().isSuccess) { }
                    mutableUi.update { it.copy(error = "Zápis se nezdařil. Načtěte uložená data znovu.") }
                }
            }
        }
    }
```

**Načtěte uložená data.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/CounterViewModel.kt -->
```kotlin
    fun reload() {
        observation?.cancel()
        mutableUi.update { it.copy(loading = true, error = null) }
        observation = viewModelScope.launch {
            try {
                // Load once. While editing, the ViewModel owns the live UI state;
                // delayed disk emissions must not move the text cursor backwards.
                val data = repository.state.first()
                mutableUi.update { it.copy(data = data, loading = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUi.update { it.copy(loading = false, error = "Uložená data nelze načíst. Nebyla přepsána.") }
            }
        }
    }
```

`reload()` přes `first()` načte jeden stav z disku; během editace drží aktuální text ViewModel, aby opožděný zápis neposouval kurzor.

**Přidejte reakce na akce uživatele.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/CounterViewModel.kt -->
```kotlin
    private fun change(transform: (CounterState) -> CounterState) {
        if (!ui.value.loading && ui.value.error == null) {
            mutableUi.update { it.copy(data = transform(it.data)) }
            operations.trySend(transform)
        }
    }
    fun rename(name: String) = change { it.copy(name = name) }
    fun increment() = change { it.increment() }
    fun decrement() = change { it.decrement() }
    fun reset() = change { it.copy(count = 0) }
    fun save() {
        val id = UUID.randomUUID().toString()
        val time = System.currentTimeMillis()
        change { it.save(id, time) }
    }
    fun remove(id: String) = change { it.copy(history = it.history.filterNot { item -> item.id == id }) }
    override fun onCleared() { operations.close() }
```

`change` ihned aktualizuje UI a stejnou změnu pošle do fronty. Dokud probíhá načítání nebo nastala chyba, úpravy nepřijímá. Při chybě zápisu se zahodí čekající operace a nabídne se nové načtení. `CancellationException` se předává dál, aby fungovalo ukončení korutiny. `onCleared` uzavře frontu.

## 8. Připojte obrazovku

V `CounterApp.kt` přidejte nahoru tyto importy:

```kotlin
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
```

Nahraďte řádek `fun CounterApp(model: CounterViewModel = viewModel()) {` následujícím začátkem funkce. Zbytek funkce zatím ponechte:

```kotlin
fun CounterApp() {
    val application = LocalContext.current.applicationContext as CounterApplication
    val model: CounterViewModel = viewModel(factory = viewModelFactory {
        initializer { CounterViewModel(application.counterRepository) }
    })
    val ui by model.ui.collectAsStateWithLifecycle()
```

Factory vysvětluje Androidu, jak vytvořit ViewModel s repository v konstruktoru. `collectAsStateWithLifecycle` převádí jeho průběžný stav na hodnotu, kterou Compose vykresluje.

Uvnitř `Column` zachovejte nadpis a záložky. Původní `if (selectedTab == 0) { ... } else { ... }` **nahraďte celý** tímto blokem:

```kotlin
        if (ui.loading) {
            CircularProgressIndicator(Modifier.padding(24.dp))
        } else if (ui.error != null) {
            Text(ui.error.orEmpty(), Modifier.padding(24.dp))
            Button(onClick = model::reload) { Text("Načíst znovu") }
        } else if (selectedTab == 0) {
            CounterScreen(ui.data.name, ui.data.count, model::rename, model::increment,
                model::decrement, model::reset, Modifier.verticalScroll(rememberScrollState()), model::save)
        } else {
            HistoryScreen(ui.data.history, model::remove)
        }
```

**Kontrola:** Spusťte aplikaci. Nejprve krátce načítá, potom dovolí upravovat počítadlo a historii. `CounterScreen`, `HistoryScreen` ani `MainActivity` se v tomto cvičení nemění.

## 9. Ověřte uložení

1. Pojmenujte počítadlo „Knihy“, nastavte 3 a uložte snímek.
2. Do nového formuláře napište „Stránky“ a nastavte 5. Chvíli počkejte na zápis.
3. V nastavení Androidu otevřete aplikaci a zvolte **Vynutit ukončení**. Znovu ji spusťte ikonou.
4. Očekávejte „Stránky / 5“ i snímek „Knihy / 3“ v historii.
5. Snímek smažte, počkejte a zopakujte ukončení. Nesmí se vrátit.

Pouhé otočení ověřuje ViewModel, nikoli uložení na disk. Odinstalace nebo **Vymazat data** úložiště smaže. Okamžité vynucené ukončení může přerušit ještě nedokončené zápisy ve frontě.

Původní `app/src/test/java/cz/utb/ap7mt/counter/CounterViewModelTest.kt` používá staré rozhraní a už se nepřeloží. Nahraďte jej testy podle [samostatného doplňku k ověření](cv05-testy.md). Doplněk obsahuje kompletní soubory i příkazy; není nutné opisovat testy během výkladu persistence.

| Potíž | Co zkontrolovat |
| --- | --- |
| `Serializer ... not found` | Plugin serializace a anotace obou modelů; pak Sync. |
| Pád při převodu na `CounterApplication` | Atribut `android:name` v manifestu. |
| Červené `copy`, `first` nebo `update` | Umístění metod a importy z kostry. |
| Data po novém spuštění chybí | Stejná aplikace, dokončený zápis; neodinstalovávat. |

Před commitem zkontrolujte `git diff`. Neukládejte `local.properties` ani adresáře `build`. Dokážete vysvětlit cestu **tlačítko → ViewModel → repository → DataStore** a odkud se bere stav po startu?

Podrobnosti: [typovaný DataStore a JSON serializace](https://developer.android.com/topic/libraries/architecture/datastore).
