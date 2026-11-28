# CV06 – Svátky z REST API

Přidáme třetí záložku **Svátky**. Stáhneme české veřejné svátky, vybereme jeden a zobrazíme počet dnů do něj. V tomto cvičení jsou svátky pouze v paměti; počítadlo dál používá své původní Preferences DataStore.

## 1. Příprava

Pracujte v repozitáři **ap7mt-counter-holidays**. Výchozí větev: **`main`**; hotové řešení: **`holidays_api`**. Nejprve spusťte výchozí aplikaci. Nastavení prostředí je v [README](../README.md).

Pokud pokračujete ve vlastním funkčním řešení, založte větev z něj. Pro připravený výchozí stav použijte:

```bash
git status
git switch main
git switch -c student/cv06
```

Před přepnutím uložte rozpracované změny do commitu. Existující studentskou větev otevřete bez `-c`; chybějící větve načtěte přes `git fetch origin`.

**Jak vkládat kód:** cesty jsou od kořene projektu. Kotlin soubory vytvářejte přes **New → Kotlin Class/File** v balíčku podle řádku `package`. **Kostra** nahradí celý soubor. Další vlastnosti a metody vkládejte před poslední `}` uvedené třídy; označené části mimo třídu patří až za ni. U existujících souborů měňte pouze popsaná místa. Importy přidávejte až u kroku, který je používá. Knihovny doplňujte do existujících sekcí Gradlu a TOML, sekce nevytvářejte podruhé.

Mezi navazujícími kroky mohou být červeně označené dosud chybějící metody nebo třídy. Celý projekt sestavte v označených kontrolách. Při skládání vyhledejte v souboru správnou závorku; nevkládejte metodu dovnitř jiné metody.

## 2. Přidejte síťové knihovny a oprávnění

Použijeme [OpenHolidays API](https://www.openholidaysapi.org/en/). Požadavek `GET /PublicHolidays` dostane zemi `CZ`, jazyk `CS` a období od dneška do konce příštího roku. Jde o veřejné svátky, nikoli jmeniny.

Do `[libraries]` v `gradle/libs.versions.toml` přidejte:

<!-- edit: {"file": "gradle/libs.versions.toml", "op": "after", "anchor": "[libraries]\n"} -->
```toml
retrofit = { module = "com.squareup.retrofit2:retrofit", version = "3.0.0" }
retrofit-serialization = { module = "com.squareup.retrofit2:converter-kotlinx-serialization", version = "3.0.0" }
```

Do `dependencies` v **`app/build.gradle.kts`** přidejte:

<!-- edit: {"file": "app/build.gradle.kts", "op": "after", "anchor": "dependencies {\n"} -->
```kotlin
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
```

Kotlin serializaci už máme z počítadla. Retrofit provede HTTP požadavek a konvertor převede odpověď JSON na Kotlin objekty.

V `app/src/main/AndroidManifest.xml` vložte tento řádek před `<application ...>`:

<!-- edit: {"file": "app/src/main/AndroidManifest.xml", "op": "before", "anchor": "    <application"} -->
```xml
    <uses-permission android:name="android.permission.INTERNET" />
```

Oprávnění je uvnitř `<manifest>`, ale mimo `<application>`. Android se na něj neptá dialogem. Neměňte `applicationId`: tento repozitář už používá `cz.utb.ap7mt.counter.holidays`, takže má data oddělená od původní aplikace. **Kontrola:** proveďte **Sync Now**.

## 3. Popište data pro obrazovku

Vytvořte balíček `cz.utb.ap7mt.counter.ui.holidays`. Model `Holiday` má ID, název a datum bez času. Datum porovnáváme jako kalendářní den, nikoli dělením milisekund 24 hodinami.

**`app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/Holiday.kt` – začněte tímto obsahem:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/Holiday.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.ui.holidays

import java.time.LocalDate

data class Holiday(val id: String, val name: String, val date: LocalDate)
```

**Za model, mimo třídu**, připojte pomocné funkce:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/Holiday.kt", "op": "imports"} -->
```kotlin
import java.time.temporal.ChronoUnit
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/Holiday.kt", "op": "append"} -->
```kotlin
fun daysUntil(today: LocalDate, holiday: LocalDate): Long = ChronoUnit.DAYS.between(today, holiday)
fun upcoming(holidays: List<Holiday>, today: LocalDate): List<Holiday> = holidays
    .filter { !it.date.isBefore(today) }
    .sortedWith(compareBy<Holiday> { it.date }.thenBy { it.name }.thenBy { it.id })
fun selectedHoliday(holidays: List<Holiday>, id: String?): Holiday? =
    holidays.firstOrNull { it.id == id } ?: holidays.firstOrNull()
```

`daysUntil` vrátí rozdíl dnů. `upcoming` vyřadí minulé svátky a seřadí ostatní. `selectedHoliday` najde uložené ID; když ho nenajde, vybere první položku. Pro prázdný seznam vrátí `null`.

Na konec stejného souboru připojte stav celé obrazovky:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/Holiday.kt", "op": "append"} -->
```kotlin
data class HolidayUiState(
    val today: LocalDate = LocalDate.now(),
    val holidays: List<Holiday> = emptyList(),
    val selectedId: String? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val lastUpdated: Long? = null,
    val coverageWarning: Boolean = false,
) {
}
```

`val coverageWarning: Boolean = false` je příznak pro zobrazení upozornění na **nedostatečný rozsah uložených dat**. `val` označuje vlastnost stavu, `Boolean` dovoluje hodnoty `true` a `false` a `= false` nastavuje výchozí hodnotu: upozornění se nezobrazuje. Hodnota `true` obrazovce říká, aby upozornění zobrazila. Nový stav s jinou hodnotou později vytvoříme pomocí `copy(...)`.

V CV06 příznak zůstává `false`, protože svátky ještě neukládáme do databáze. V CV07 jej ViewModel nastaví na `true`, pokud uložená cache nepokrývá celé požadované období od dneška do konce příštího roku. Například máme svátky jen do konce roku 2027, ale aplikace už požaduje i rok 2028. Uložený seznam můžeme dál zobrazovat, uživatel ale dostane upozornění, aby data obnovil.

Před poslední `}` **třídy `HolidayUiState`** vložte odvozené vlastnosti:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/Holiday.kt", "op": "inside"} -->
```kotlin
    val available: List<Holiday> get() = upcoming(holidays, today)
    val selected: Holiday? get() = selectedHoliday(available, selectedId)
```

`holidays` je stažený seznam, `selectedId` volba uživatele a `loading`, `refreshing`, `error` stav načítání. `available` a `selected` se z nich dopočítají; nedržíme další kopie seznamu. Čas aktualizace a upozornění na rozsah budou mít význam v CV07; zatím mají výchozí hodnoty `null` a `false`.

## 4. Převeďte odpověď serveru na model

Vytvořte balíček `cz.utb.ap7mt.counter.data.remote`. **DTO** popisuje tvar dat na síti. API posílá název jako seznam jazykových variant a datum jako text.

**`app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayDto.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayDto.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class HolidayNameDto(val language: String, val text: String)

@Serializable
data class HolidayDto(val id: String, val startDate: String, val name: List<HolidayNameDto>) {
}
```

Anotace `@Serializable` umožní převod JSON na obě DTO třídy. Teď do **`HolidayDto`** doplňte převod:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayDto.kt", "op": "imports"} -->
```kotlin
import cz.utb.ap7mt.counter.ui.holidays.Holiday
import java.time.LocalDate
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayDto.kt", "op": "inside"} -->
```kotlin
    fun toHoliday(): Holiday {
        require(id.isNotBlank()) { "Svátek nemá ID" }
        val title = name.firstOrNull { it.language.equals("CS", ignoreCase = true) }?.text
            ?: name.firstOrNull()?.text ?: "Svátek"
        return Holiday(id, title.ifBlank { "Svátek" }, LocalDate.parse(startDate))
    }
```

Metoda odmítne prázdné ID, vybere český název (případně první dostupný) a z textu vytvoří `LocalDate`. Zápis `?.` pracuje s hodnotou, jen pokud není `null`; `?:` nabízí náhradní hodnotu. Obrazovka díky převodu nemusí znát formát API.

## 5. Připravte Retrofit klienta

Ve stejném balíčku vytvořte rozhraní. Je to popis volání; jeho implementaci vytvoří Retrofit.

**`app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.data.remote

interface HolidayApi {
}
```

Do rozhraní vložte metodu pro načtení svátků:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt", "op": "imports"} -->
```kotlin
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt", "op": "inside"} -->
```kotlin
    @Headers("User-Agent: AP7MT-Counter/1.0 (Android; educational project)")
    @GET("PublicHolidays")
    suspend fun holidays(
        @Query("validFrom") from: String,
        @Query("validTo") to: String,
        @Query("countryIsoCode") country: String = "CZ",
        @Query("languageIsoCode") language: String = "CS",
    ): List<HolidayDto>
```

`@GET` určuje cestu a `@Query` názvy parametrů URL. `suspend` dovoluje čekat na síť bez blokování obrazovky. Výsledkem je seznam DTO.

`@Headers` přidá k požadavku HTTP hlavičku. **`User-Agent` říká serveru, která aplikace požadavek posílá.** Používáme vlastní označení výukové aplikace. Při ověření server odmítal výchozí označení `okhttp/4.12.0` odpovědí **HTTP 418**; s uvedeným označením aplikace stejný požadavek vrátil **HTTP 200** a seznam svátků. Chyba tedy nemusí znamenat nefunkční internet. Hlavičku ponechte i při pokračování do CV07.

**Za rozhraní, mimo něj**, připojte vytvoření klienta:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt", "op": "imports"} -->
```kotlin
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt", "op": "append"} -->
```kotlin
fun createHolidayApi(): HolidayApi = Retrofit.Builder()
    .baseUrl("https://openholidaysapi.org/")
    .client(OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build())
    .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
    .build().create(HolidayApi::class.java)
```

`baseUrl` končí lomítkem. OkHttp omezuje čekání na 20 sekund. `ignoreUnknownKeys` dovolí API poslat i pole, která naše DTO nepoužívají. Klienta zatím jen vytváříme, požadavek spustíme až ve ViewModelu.

## 6. Složte ViewModel

ViewModel drží stav obrazovky a reaguje na její akce. V CV06 dostává přímo `HolidayApi`; repository přidáme až v CV07. `Clock` určuje dnešek a v testu jej můžeme nahradit pevnými hodinami.

**`app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.ui.holidays

import androidx.lifecycle.ViewModel
import cz.utb.ap7mt.counter.data.remote.HolidayApi
import java.time.Clock

class HolidayViewModel(private val api: HolidayApi, private val clock: Clock = Clock.systemDefaultZone()) : ViewModel() {
}
```

**6a. Přidejte vlastnosti** před poslední `}` třídy:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "imports"} -->
```kotlin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
```kotlin
    private val mutableUi = MutableStateFlow(HolidayUiState(today = LocalDate.now(clock)))
    val ui = mutableUi.asStateFlow()
    private var loaded = false
    private var attempted = false
    private var requestedYear: Int? = null
```

`mutableUi` smí měnit ViewModel, `ui` vystavuje stav ke čtení. `attempted` si pamatuje první pokus o načtení, `loaded` úspěšný výsledek a `requestedYear` rok požadavku.

**6b. Přidejte reakci na otevření obrazovky:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
```kotlin
    fun onVisible() {
        updateToday()
        if (!attempted) refresh()
    }
```

Při návratu na záložku aktualizujeme dnešek. Automatické načtení vyvoláme jen při prvním otevření; opakovat jej lze tlačítkem Obnovit.

**6c. Přidejte změnu dne a výběr svátku:**

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "imports"} -->
```kotlin
import kotlinx.coroutines.flow.update
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
```kotlin
    fun updateToday() {
        val today = LocalDate.now(clock)
        mutableUi.update { it.copy(today = today) }
        if (loaded && requestedYear != today.year) refresh()
    }
    fun select(id: String) { mutableUi.update { it.copy(selectedId = id) } }
```

`updateToday` změní datum a při přechodu do dalšího roku požádá o nový seznam. `select` mění ID; odpočet se z něj dopočítá. `copy` vytvoří upravený stav a `update` ho předá pozorovatelům.

**6d. Přidejte načtení dat:**

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "imports"} -->
```kotlin
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
```kotlin
    fun refresh() {
        if (ui.value.refreshing) return
        attempted = true
        val today = LocalDate.now(clock)
        mutableUi.update { it.copy(refreshing = true, error = null, today = today) }
        viewModelScope.launch {
            try {
                val holidays = api.holidays(
                    today.toString(),
                    LocalDate.of(today.year + 1, 12, 31).toString(),
                ).map { it.toHoliday() }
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
```

`refreshing` zablokuje druhý současný požadavek. `viewModelScope.launch` spustí korutinu; po úspěchu uložíme seznam do stavu. Při chybě zobrazíme zprávu a původní seznam ponecháme. `finally` ukončí indikaci načítání v obou případech. `CancellationException` předáváme dál, aby fungovalo ukončení korutiny.

## 7. Složte obrazovku po menších částech

Obrazovka dostává stav a dvě funkce: `onSelect` pro výběr a `onRefresh` pro obnovu. Sama nevolá API ani nevytváří ViewModel.

**`app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.ui.holidays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HolidayScreen(ui: HolidayUiState, onSelect: (String) -> Unit, onRefresh: () -> Unit) {
    // nastaveni
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // nadpis
        // zpravy
        // odpocet
        // seznam
        // zdroj
    }
}
```

**7a. Nahraďte komentář `// nastaveni`** uvnitř funkce:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "imports"} -->
```kotlin
import androidx.compose.runtime.remember
import java.time.format.DateTimeFormatter
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "replace", "old": "    // nastaveni"} -->
```kotlin
    val dateFormat = remember { DateTimeFormatter.ofPattern("d. M. yyyy") }
```

`LazyColumn` je posouvatelný seznam. `item` vloží jednu část, `items` později vloží kolekci. `remember` uchová formátovač mezi vykresleními.

**7b. Nahraďte `// nadpis`** nadpisem a tlačítkem:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "imports"} -->
```kotlin
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "replace", "old": "        // nadpis"} -->
```kotlin
        item {
            Text("Odpočet do svátku", style = MaterialTheme.typography.headlineMedium)
            Text("Dnes: ${ui.today.format(dateFormat)}")
            Button(onClick = onRefresh, enabled = !ui.refreshing) { Text(if (ui.refreshing) "Načítám…" else "Obnovit") }
        }
```

Kliknutí pouze zavolá `onRefresh`. Text a dostupnost tlačítka vycházejí ze stavu; obrazovka neřeší síťový požadavek.

**7c. Nahraďte `// zpravy`** informacemi o načítání a chybě:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "imports"} -->
```kotlin
import androidx.compose.material3.CircularProgressIndicator
import java.time.Instant
import java.time.ZoneId
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "replace", "old": "        // zpravy"} -->
```kotlin
        if (ui.loading) item { CircularProgressIndicator() }
        ui.error?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
        ui.lastUpdated?.let { time -> item {
            Text(
                "Uloženo: " + Instant.ofEpochMilli(time)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("d. M. yyyy HH:mm"))
            )
        } }
        if (ui.coverageWarning) item { Text("Uložená data nepokrývají celé požadované období. Připojte se a obnovte je.") }
```

Podmínky vykreslí jen potřebné zprávy. `?.let` vytvoří obsah pouze pro nenulovou hodnotu. Čas uložení a upozornění na rozsah zde zatím neuvidíte; využijeme je s cache v CV07.

**7d. Nahraďte `// odpocet`** kartou vybraného svátku:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "imports"} -->
```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "replace", "old": "        // odpocet"} -->
```kotlin
        ui.selected?.let { holiday -> item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(holiday.name, style = MaterialTheme.typography.titleLarge)
                    Text(holiday.date.format(dateFormat))
                    val days = daysUntil(ui.today, holiday.date)
                    Text(if (days == 0L) "Dnes" else "Zbývá dnů: $days", style = MaterialTheme.typography.headlineMedium)
                }
            }
        } }
```

Karta se vykreslí, jen když `ui.selected` existuje. Nulový rozdíl dnů znamená „Dnes“, jinak ukážeme počet zbývajících dnů.

**7e. Nahraďte `// seznam`** volbami svátků:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "imports"} -->
```kotlin
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedButton
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "replace", "old": "        // seznam"} -->
```kotlin
        if (!ui.loading && ui.available.isEmpty()) item { Text("Pro zvolené období nejsou dostupné žádné svátky.") }
        item { Text("Vyberte svátek", style = MaterialTheme.typography.titleMedium) }
        items(ui.available, key = { it.id }) { holiday ->
            OutlinedButton(onClick = { onSelect(holiday.id) }, modifier = Modifier.fillMaxWidth()) {
                Text((if (holiday.id == ui.selected?.id) "✓ " else "") + "${holiday.date.format(dateFormat)} – ${holiday.name}")
            }
        }
```

Každé tlačítko předá ID do `onSelect`. Stabilní `key` pomáhá Compose poznat stejnou položku při změně seznamu. Vybraná položka dostane zaškrtnutí.

**7f. Před `val dateFormat`** ve funkci přidejte obsluhu odkazů:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "imports"} -->
```kotlin
import androidx.compose.ui.platform.LocalUriHandler
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "before", "anchor": "    val dateFormat"} -->
```kotlin
    val uri = LocalUriHandler.current
```

Potom nahraďte `// zdroj` odkazy:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "imports"} -->
```kotlin
import androidx.compose.material3.TextButton
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt", "op": "replace", "old": "        // zdroj"} -->
```kotlin
        item {
            TextButton(onClick = { uri.openUri("https://www.openholidaysapi.org/en/") }) { Text("Zdroj: OpenHolidays API") }
            TextButton(onClick = { uri.openUri("https://www.openholidaysapi.org/en/faq/") }) { Text("Licence dat: ODbL") }
        }
```

`LocalUriHandler` otevře web mimo aplikaci. Zdroj dat a licence tak zůstávají dostupné přímo z obrazovky.

## 8. Propojte ViewModel s obrazovkou

Do existující třídy `CounterApplication` přidejte jednu vlastnost. Původní DataStore i `counterRepository` ponechte:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt", "op": "inside"} -->
```kotlin
    val holidayApi by lazy { cz.utb.ap7mt.counter.data.remote.createHolidayApi() }
```

`lazy` vytvoří klienta až při prvním použití. Application ho sdílí po dobu běhu aplikace.

Nová funkce **Route** propojí závislosti, ViewModel a obrazovku:

**`app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.ui.holidays

import androidx.compose.runtime.Composable

@Composable
fun HolidayRoute() {
    // obrazovka
}
```

**8a. Před `// obrazovka`** vložte vytvoření ViewModelu a čtení jeho stavu:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt", "op": "imports"} -->
```kotlin
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.utb.ap7mt.counter.CounterApplication
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt", "op": "before", "anchor": "    // obrazovka"} -->
```kotlin
    val app = LocalContext.current.applicationContext as CounterApplication
    val model: HolidayViewModel = viewModel(factory = viewModelFactory {
        initializer { HolidayViewModel(app.holidayApi) }
    })
    val ui by model.ui.collectAsStateWithLifecycle()
```

Factory říká, jak ViewModel vytvořit s API v konstruktoru. `collectAsStateWithLifecycle` převádí jeho `Flow` na stav pro Compose a respektuje viditelnost aplikace.

**8b. Nahraďte `// obrazovka`** voláním obrazovky:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt", "op": "replace", "old": "    // obrazovka"} -->
```kotlin
    HolidayScreen(ui, model::select, model::refresh)
```

`model::select` předává funkci, která se zavolá až po kliknutí. Stejným způsobem předáme obnovu.

**8c. Před volání `HolidayScreen(...)`** vložte reakci na návrat do aplikace:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt", "op": "imports"} -->
```kotlin
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt", "op": "before", "anchor": "    HolidayScreen"} -->
```kotlin
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.onVisible() }
```

Událost `ON_RESUME` vyvolá `onVisible`: aktualizuje dnešek a při prvním otevření načte data.

**8d. Před stejný řádek `HolidayScreen(...)`** vložte kontrolu přechodu přes půlnoc:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt", "op": "imports"} -->
```kotlin
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.ZonedDateTime
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt", "op": "before", "anchor": "    HolidayScreen"} -->
```kotlin
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, model) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                model.updateToday()
                val now = ZonedDateTime.now()
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1000))
            }
        }
    }
```

Tato část řeší ponechání otevřené obrazovky přes noc. `repeatOnLifecycle` ji spouští jen při aktivní aplikaci; `delay` čeká bez blokování UI. Po půlnoci se přepočítá den. Není potřeba ji odvozovat zpaměti: podstatné je vědět, proč běží a kdy se zastaví.

## 9. Přidejte záložku Svátky

V existujícím `CounterApp.kt` nahraďte `listOf("Počítadlo", "Historie")` tímto seznamem:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/CounterApp.kt", "op": "replace", "old": "listOf(\"Počítadlo\", \"Historie\")"} -->
```kotlin
listOf("Počítadlo", "Historie", "Svátky")
```

Ve stejné funkci nahraďte **pouze řádek** `if (ui.loading) {` následujícím začátkem podmínky. Její zbývající větve ponechte:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/CounterApp.kt", "op": "replace", "old": "        if (ui.loading) {"} -->
```kotlin
        if (selectedTab == 2) {
            cz.utb.ap7mt.counter.ui.holidays.HolidayRoute()
        } else if (ui.loading) {
```

Indexy začínají nulou, proto třetí záložka používá `2`. Původní obrazovky počítadla zůstávají stejné. **Kontrola:** sestavte a spusťte aplikaci. Otevřete Svátky, vyberte jiný svátek a sledujte změnu odpočtu.

## 10. Ověřte výsledek

1. Online otevřete Svátky: objeví se seznam a odpočet do vybrané položky.
2. Vyberte jiný svátek: změní se karta a počet dnů.
3. Vypněte síť a stiskněte Obnovit: zobrazí se chyba, dříve načtený seznam zůstane v paměti.
4. Vynuceně ukončete aplikaci a spusťte ji offline: svátky se znovu nenačtou, protože je zatím neukládáme na disk.

Přidejte [testy výpočtů a síťových stavů](cv06-testy.md). Testy používají řízené odpovědi; skutečné připojení ověřuje až ruční zkouška. Při potížích otevřete API v prohlížeči emulátoru — funkční internet na počítači nezaručuje funkční síť emulátoru.

### Když se svátky nenačtou

Pokud API funguje v prohlížeči, ale aplikace hlásí chybu, zkontrolujte nejprve `@Headers` z kroku 5. **HTTP 418** v našem ověření souviselo s výchozím User-Agent, zatímco `UnknownHostException` označuje problém s překladem adresy. Tyto příčiny mají odlišné řešení.

Pro zjištění původní výjimky můžete **dočasně při ladění** ve ViewModelu nahradit `catch (_: Exception)` následující větví. Předem přidejte import `android.util.Log`; větev pro `CancellationException` ponechte před ní:

```kotlin
} catch (error: Exception) {
    Log.e("HolidayApi", "Načtení svátků selhalo", error)
    mutableUi.update {
        it.copy(error = "Svátky se nepodařilo načíst. Zkuste Obnovit.")
    }
}
```

V Android Studiu otevřete **Logcat**, vyberte spuštěnou aplikaci a vyhledejte `HolidayApi`. Záznam ukáže skutečný typ chyby; uživateli dál zobrazujeme krátkou srozumitelnou zprávu.

V kořeni projektu spusťte:

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Ve Windows použijte `.\gradlew.bat` se stejnými úlohami. Očekávejte `BUILD SUCCESSFUL`. Před commitem zkontrolujte `git diff`; nepřidávejte `local.properties` ani `build`.

Dokážete popsat cestu **obrazovka → ViewModel → API → DTO → stav obrazovky**? V [CV07](cv07-holidays-room.md) přidáme databázi, aby svátky přežily ukončení procesu.
