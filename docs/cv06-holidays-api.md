# CV6 – Odpočet do svátku z REST API

Začínáme ve druhém repozitáři, který obsahuje dokončené počítadlo s DataStore. Přidáme třetí záložku Svátky: ze serveru načte veřejné svátky České republiky, umožní vybrat jeden z nich a zobrazí počet zbývajících kalendářních dnů. Jde o veřejné svátky, nikoliv jmeniny.

## Cíl cvičení

- Zavolat REST endpoint pomocí Retrofit a suspend funkce.
- Převést JSON odpověď na vlastní model obrazovky.
- Rozlišit načítání, data, prázdný výsledek a chybu sítě.
- Počítat kalendářní dny pomocí LocalDate.
- Otestovat síťovou logiku bez závislosti na skutečném serveru.

## Příprava a výchozí stav

Pracujte v druhém repozitáři **ap7mt-counter-holidays**. Výchozí větev je **`main`**, referenční výsledek **`holidays_api`**. Otevřete kořen projektu v Android Studiu, dokončete Gradle Sync a nejprve spusťte výchozí aplikaci. Prostředí a spuštění popisuje [hlavní README](../README.md).

Pokud pokračujete ve vlastním funkčním řešení předchozího cvičení, založte novou větev přímo z něj. Následující příkazy jsou alternativa pro začátek z připravené referenční větve; spouštějte je v terminálu v kořeni správného repozitáře:

```bash
git status
git switch main
git switch -c student/cv06
```

Před přepnutím musí být vaše změny uložené v commitu. Pokud pracovní větev už existuje, pokračujte příkazem `git switch student/cv06` bez `-c`. Při čerstvém klonování Git obvykle dohledá výchozí větev na origin; pokud ji nevidí, nejprve spusťte `git fetch origin`.

## Jak vkládat kód

Každý blok označený cestou k souboru níže obsahuje **celý výsledný soubor včetně importů**. Existující obsah nahraďte; u nového souboru jej vytvořte. Nevkládejte nové definice pod staré a nevytvářejte další bloky `plugins`, `dependencies` či další třídu se stejným názvem. Části kódu se odkazují jedna na druhou, proto může být rozpracovaný projekt mezi kroky dočasně označen chybami; kompletní sestavení proveďte až po propojení všech částí.

Kotlin soubory aplikace patří pod `app/src/main/java/cz/utb/ap7mt/counter/`. V Android Studiu použijte na příslušném balíčku **New → Kotlin Class/File** a zvolte soubor. Podbalíčky vytvářejte jako **Package**; řádek `package` v ukázce musí odpovídat umístění. Pokud IDE vygenerovalo prázdnou třídu, nahraďte ji celou. Značka `*` v některých importech zpřístupňuje veřejné názvy z daného balíčku; při kopírování zachovejte uvedené importy.

## Postup

1. Prohlédněte API, přidejte knihovny a oprávnění INTERNET.
2. Vytvořte model svátku, stav obrazovky a výpočet kalendářních dnů.
3. Připravte DTO a převod síťových dat.
4. Nastavte Retrofit rozhraní a klienta.
5. Napište ViewModel pro načítání, chybu a výběr svátku.
6. Vytvořte obrazovku s odpočtem a seznamem voleb.
7. Propojte Application, Route a třetí záložku.
8. Přidejte testy výpočtů a síťových stavů.

Následuje podrobná realizace. Po každé části si ověřte její význam; při červeném podtržení rozlišujte chybějící soubor z dalšího kroku a skutečný překlep.

### Krok 1 – API, knihovny a oprávnění

Použijeme [OpenHolidays API](https://www.openholidaysapi.org/en/), stejně jako v AP5PM. V prohlížeči si lze prohlédnout například [české svátky roku 2026](https://openholidaysapi.org/PublicHolidays?countryIsoCode=CZ&languageIsoCode=CS&validFrom=2026-01-01&validTo=2026-12-31). V samotné aplikaci datum nebudeme mít pevně zapsané.

| Parametr | Hodnota a význam |
| --- | --- |
| `countryIsoCode` | `CZ` – země. |
| `languageIsoCode` | `CS` – jazyk názvů, není to kód CZ. |
| `validFrom` | První den období ve formátu YYYY-MM-DD. |
| `validTo` | Poslední den období ve stejném formátu. |

Aplikace načte od dneška do konce příštího roku, aby nabídka pokračovala i za 31. prosinec. Endpoint `PublicHolidays` používá HTTP metodu GET. Doplníme Retrofit, jeho JSON konvertor a oprávnění pro síť.

**Nahraďte celý obsah souboru `gradle/libs.versions.toml`:**

<!-- source-file: gradle/libs.versions.toml -->
```toml
[versions]
agp = "9.4.1"
coreKtx = "1.19.0"
junit = "4.13.2"
junitVersion = "1.1.5"
espressoCore = "3.7.0"
lifecycleRuntimeKtx = "2.11.0"
activityCompose = "1.13.0"
kotlin = "2.2.10"
composeBom = "2026.02.01"
datastorePreferences = "1.2.1"

[libraries]
retrofit = { module = "com.squareup.retrofit2:retrofit", version = "3.0.0" }
retrofit-serialization = { module = "com.squareup.retrofit2:converter-kotlinx-serialization", version = "3.0.0" }

androidx-lifecycle-runtime-compose = { module = "androidx.lifecycle:lifecycle-runtime-compose", version.ref = "lifecycleRuntimeKtx" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version = "1.7.3" }
kotlinx-coroutines-test = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version = "1.9.0" }

androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
junit = { group = "junit", name = "junit", version.ref = "junit" }
androidx-junit = { group = "androidx.test.ext", name = "junit", version.ref = "junitVersion" }
androidx-espresso-core = { group = "androidx.test.espresso", name = "espresso-core", version.ref = "espressoCore" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycleRuntimeKtx" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleRuntimeKtx" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }
androidx-compose-ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4" }
androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastorePreferences" }

[plugins]
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }

android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```

**Nahraďte celý obsah souboru `app/build.gradle.kts`:**

<!-- source-file: app/build.gradle.kts -->
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}
android {
    namespace = "cz.utb.ap7mt.counter"
    compileSdk { version = release(37) }
    defaultConfig {
        applicationId = "cz.utb.ap7mt.counter.holidays"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures { compose = true }
}
dependencies {
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
```

**Nahraďte celý obsah souboru `app/src/main/AndroidManifest.xml`:**

<!-- source-file: app/src/main/AndroidManifest.xml -->
```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <application android:name=".CounterApplication" android:label="Counter + Svátky" android:theme="@style/Theme.Counter" android:allowBackup="false" android:supportsRtl="true">
        <activity android:name=".MainActivity" android:exported="true" android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

V katalogu přibudou `retrofit` a `retrofit-serialization`; modul app oba aliasy použije. Kotlin serialization už máme z počítadla. Po úpravě závislostí spusťte Gradle Sync.

`<uses-permission android:name="android.permission.INTERNET" />` leží přímo pod elementem manifest, **mimo application**. Pro toto oprávnění se nezobrazuje runtime dialog.

Application má stále třídu CounterApplication. Aplikace druhého repozitáře má vlastní applicationId `cz.utb.ap7mt.counter.holidays`, proto ji lze instalovat vedle prvního počítadla. Její uložená data jsou oddělená; historie z první aplikace se automaticky nepřenáší.

### Krok 2 – Model pro obrazovku a výpočet dnů

Vytvořte balíček `cz.utb.ap7mt.counter.ui.holidays` a v něm soubor Holiday.kt. Obsahuje datový model i malé pomocné funkce, které později otestujeme.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/Holiday.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/Holiday.kt -->
```kotlin
package cz.utb.ap7mt.counter.ui.holidays

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Holiday(val id: String, val name: String, val date: LocalDate)
fun daysUntil(today: LocalDate, holiday: LocalDate): Long = ChronoUnit.DAYS.between(today, holiday)
fun upcoming(holidays: List<Holiday>, today: LocalDate): List<Holiday> = holidays
    .filter { !it.date.isBefore(today) }
    .sortedWith(compareBy<Holiday> { it.date }.thenBy { it.name }.thenBy { it.id })
fun selectedHoliday(holidays: List<Holiday>, id: String?): Holiday? =
    holidays.firstOrNull { it.id == id } ?: holidays.firstOrNull()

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
    val available: List<Holiday> get() = upcoming(holidays, today)
    val selected: Holiday? get() = selectedHoliday(available, selectedId)
}
```

`Holiday` drží ID, zobrazovaný název a datum typu LocalDate. To představuje kalendářní den bez času. `ChronoUnit.DAYS.between(today, holiday)` počítá rozdíl dnů; nepoužíváme dělení milisekund číslem 24 hodin, které by bylo problematické při změně času.

`upcoming` odfiltruje minulé svátky a seřadí zbytek podle data, názvu a ID. Dva různé svátky ve stejný den mohou zůstat dvěma položkami. `selectedHoliday` najde zvolené ID a při neplatné volbě vrátí první dostupnou položku; prázdný seznam dává `null`.

`HolidayUiState` zahrnuje data i načítací a chybové stavy. Vlastnosti `available` a `selected` se počítají z ostatních hodnot, netvoří další nezávislé kopie seznamu. Položky `lastUpdated` a `coverageWarning` využije až Room v CV7; v této větvi mají neutrální výchozí hodnoty.

### Krok 3 – DTO a převod odpovědi serveru

Vytvořte balíček `cz.utb.ap7mt.counter.data.remote`. DTO (Data Transfer Object) popisuje data přenášená přes síť, tedy tvar JSON odpovědi.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayDto.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayDto.kt -->
```kotlin
package cz.utb.ap7mt.counter.data.remote

import cz.utb.ap7mt.counter.ui.holidays.Holiday
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class HolidayNameDto(val language: String, val text: String)

@Serializable
data class HolidayDto(val id: String, val startDate: String, val name: List<HolidayNameDto>) {
    fun toHoliday(): Holiday {
        require(id.isNotBlank()) { "Svátek nemá ID" }
        val title = name.firstOrNull { it.language.equals("CS", ignoreCase = true) }?.text
            ?: name.firstOrNull()?.text ?: "Svátek"
        return Holiday(id, title.ifBlank { "Svátek" }, LocalDate.parse(startDate))
    }
}
```

API vrací `name` jako seznam objektů `language` a `text`, nikoliv jako jediný String. `HolidayNameDto` proto představuje jeden jazykový název a HolidayDto celý svátek.

`toHoliday()` vybere český název, případně první dostupný překlad, a datum převede pomocí `LocalDate.parse`. Prázdné ID nebo neplatné datum odmítne. DTO ponechává datum jako řetězec, zatímco UI pracuje s kalendářním typem; převod je hranice mezi formátem serveru a modelem aplikace.

Obě DTO třídy mají `@Serializable`. Další pole odpovědi, která nevyužíváme, dovolí nastavení JSON klienta v následujícím kroku ignorovat.

### Krok 4 – Retrofit rozhraní

Ve stejném balíčku vytvořte soubor s rozhraním API a funkcí pro sestavení klienta.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt -->
```kotlin
package cz.utb.ap7mt.counter.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface HolidayApi {
    @GET("PublicHolidays")
    suspend fun holidays(
        @Query("validFrom") from: String,
        @Query("validTo") to: String,
        @Query("countryIsoCode") country: String = "CZ",
        @Query("languageIsoCode") language: String = "CS",
    ): List<HolidayDto>
}

fun createHolidayApi(): HolidayApi = Retrofit.Builder()
    .baseUrl("https://openholidaysapi.org/")
    .client(OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build())
    .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
    .build().create(HolidayApi::class.java)
```

`@GET("PublicHolidays")` určuje cestu relativně k baseUrl, která končí lomítkem. `@Query` přiřadí parametrům názvy v URL; nemusíme ručně spojovat řetězce ani escapovat hodnoty. Návratový typ je seznam DTO.

Rozhraní nemá ručně napsanou implementaci: vytvoří ji Retrofit metodou `create`. `suspend fun holidays(...)` lze volat z korutiny ve ViewModelu. OkHttp klient má časový limit 20 sekund. JSON konvertor používá `ignoreUnknownKeys = true`, takže pole jako další popisné údaje svátku nevyvolají chybu jen proto, že nejsou v DTO.

Dosud žádný požadavek neposíláme; pouze máme způsob, jak vytvořit klienta a později zavolat jeho metodu.

### Krok 5 – ViewModel pro přímé načítání API

Vytvořte HolidayViewModel. Pro první REST milník dostává přímo HolidayApi; repository přidáme až v CV7.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt -->
```kotlin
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
```

`onVisible()` aktualizuje dnešní datum a při prvním otevření spustí požadavek. Příznak `attempted` zabrání opakovanému automatickému načítání při každém návratu na záložku; tlačítko Obnovit jej obejde voláním `refresh()`.

`refreshing` zabrání dvěma současným požadavkům z UI. `viewModelScope.launch` spustí korutinu a zavolá suspend metodu API. Po úspěchu se DTO převedou na modely. `finally` ukončí indikaci načítání při úspěchu i chybě. Zrušení korutiny znovu vyhazujeme; ostatní chyby převedeme na srozumitelnou zprávu.

Při neúspěšné obnově nepřepisujeme starý seznam. Pokud jsme už nějaká data načetli, zůstanou dostupná v paměti spolu s chybou. `select(id)` mění jen zvolené ID; odpočet se z něj odvodí. `requestedYear` umožňuje po změně roku požádat o nové období.

`Clock` je předaná závislost pro určení dneška. V aplikaci má výchozí systémové hodiny, v testu mu dáme pevné datum. Výsledek testu pak nezávisí na dni, kdy jej spouštíme.

### Krok 6 – Obrazovka odpočtu

Vytvořte obrazovku, která dostává HolidayUiState a dva callbacky. Sama neprovádí HTTP ani nevytváří ViewModel.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayScreen.kt -->
```kotlin
package cz.utb.ap7mt.counter.ui.holidays

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HolidayScreen(ui: HolidayUiState, onSelect: (String) -> Unit, onRefresh: () -> Unit) {
    val uri = LocalUriHandler.current
    val dateFormat = remember { DateTimeFormatter.ofPattern("d. M. yyyy") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Odpočet do svátku", style = MaterialTheme.typography.headlineMedium)
            Text("Dnes: ${ui.today.format(dateFormat)}")
            Button(onClick = onRefresh, enabled = !ui.refreshing) { Text(if (ui.refreshing) "Načítám…" else "Obnovit") }
        }
        if (ui.loading) item { CircularProgressIndicator() }
        ui.error?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
        ui.lastUpdated?.let { time -> item {
            Text("Uloženo: " + Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d. M. yyyy HH:mm")))
        } }
        if (ui.coverageWarning) item { Text("Uložená data nepokrývají celé požadované období. Připojte se a obnovte je.") }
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
        if (!ui.loading && ui.available.isEmpty()) item { Text("Pro zvolené období nejsou dostupné žádné svátky.") }
        item { Text("Vyberte svátek", style = MaterialTheme.typography.titleMedium) }
        items(ui.available, key = { it.id }) { holiday ->
            OutlinedButton(onClick = { onSelect(holiday.id) }, modifier = Modifier.fillMaxWidth()) {
                Text((if (holiday.id == ui.selected?.id) "✓ " else "") + "${holiday.date.format(dateFormat)} – ${holiday.name}")
            }
        }
        item {
            TextButton(onClick = { uri.openUri("https://www.openholidaysapi.org/en/") }) { Text("Zdroj: OpenHolidays API") }
            TextButton(onClick = { uri.openUri("https://www.openholidaysapi.org/en/faq/") }) { Text("Licence dat: ODbL") }
        }
    }
}
```

Obrazovka je LazyColumn. Samostatné `item` obsahují titulek, tlačítko, zprávy a kartu; `items` vykresluje dostupné svátky. Tlačítko každé položky předá `holiday.id` do `onSelect`. Vybraná položka má zaškrtnutí.

Karta používá `ui.selected`; pokud není vybraný ani dostupný svátek, nevykreslí se. Rozdíl nula znamená text „Dnes“, jinak ukazujeme počet zbývajících dnů. Datum formátujeme až při zobrazení.

`LocalUriHandler` otevře odkazy na zdroj dat a licenční informace. Viditelná informace o původu dat zůstává součástí aplikace, ne pouze README. Datum poslední aktualizace a upozornění na pokrytí období zde ještě neuvidíte, protože přijdou s databázovou cache v CV7.

### Krok 7 – Application, Route a třetí záložka

Nahraďte Application a CounterApp, vytvořte HolidayRoute. Ostatní soubory počítadla ponechte beze změny.

**Nahraďte celý obsah souboru `app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt -->
```kotlin
package cz.utb.ap7mt.counter

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

val Context.counterDataStore by preferencesDataStore(name = "counter")

class CounterApplication : Application() {
    val holidayApi by lazy { cz.utb.ap7mt.counter.data.remote.createHolidayApi() }
    val counterRepository by lazy { CounterRepository(counterDataStore) }
}
```

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt -->
```kotlin
package cz.utb.ap7mt.counter.ui.holidays

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.utb.ap7mt.counter.CounterApplication
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.ZonedDateTime

@Composable
fun HolidayRoute() {
    val app = LocalContext.current.applicationContext as CounterApplication
    val model: HolidayViewModel = viewModel(factory = viewModelFactory {
        initializer { HolidayViewModel(app.holidayApi) }
    })
    val ui by model.ui.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.onVisible() }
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
    HolidayScreen(ui, model::select, model::refresh)
}
```

**Nahraďte celý obsah souboru `app/src/main/java/cz/utb/ap7mt/counter/CounterApp.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/CounterApp.kt -->
```kotlin
package cz.utb.ap7mt.counter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext

@Composable
fun CounterApp() {
    val application = LocalContext.current.applicationContext as CounterApplication
    val model: CounterViewModel = viewModel(factory = viewModelFactory {
        initializer { CounterViewModel(application.counterRepository) }
    })
    val ui by model.ui.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Text("CounterApp", Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            listOf("Počítadlo", "Historie", "Svátky").forEachIndexed { index, title ->
                Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
            }
        }
        if (selectedTab == 2) {
            cz.utb.ap7mt.counter.ui.holidays.HolidayRoute()
        } else if (ui.loading) {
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
    }
}
```

`CounterApplication.holidayApi by lazy` uchovává jeden klientský objekt. Route získá Application, vytvoří factory a přes `viewModel()` získá HolidayViewModel s tímto API. ViewModel má vlastní stav nezávislý na CounterViewModelu.

Route propojuje životní cyklus Androidu s čistě zobrazovací HolidayScreen. `collectAsStateWithLifecycle` převádí stav pro UI. `LifecycleEventEffect(ON_RESUME)` oznámí viditelnost; korutina spuštěná v `LaunchedEffect` a `repeatOnLifecycle(RESUMED)` přepočítá dnešek a počká do příští místní půlnoci. Po opuštění aktivního stavu se čekající blok zastaví. Díky tomu se odpočet aktualizuje i na obrazovce ponechané otevřené přes půlnoc.

CounterApp rozšíří názvy záložek o „Svátky“ a při indexu 2 zobrazí HolidayRoute. Tato větev podmínky je před kontrolami stavu počítadla: svátky mají vlastní načítání a chyby. API se nevolá při každé rekompozici obrazovky.

**Průběžná kontrola:** Po dokončení souborů spusťte aplikaci, otevřete Svátky a počkejte na načtení. Vyberte jinou položku a zkontrolujte kartu i počet dnů.

### Krok 8 – Testy výpočtů a síťových stavů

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

## Ověření aplikace

Po dokončení všech kroků spusťte aplikaci přes Run. Vyzkoušejte tyto situace v uvedeném pořadí:

| Akce | Očekávaný výsledek |
| --- | --- |
| Otevřít Svátky s připojením | Načte se seznam, automaticky se vybere nejbližší dostupný svátek. |
| Vybrat jiný svátek | Karta a odpočet odpovídají zvolenému datu. |
| Otočit zařízení | Výběr a již načtený seznam zůstávají ve ViewModelu. |
| Po úspěšném načtení odpojit síť a stisknout Obnovit | Zobrazí se chyba, ale načtený seznam zůstane. |
| Spustit nový proces bez sítě | Obnova nemá uložená síťová data; zobrazí se chyba. |
| Vrátit připojení a stisknout Obnovit | Chyba se při úspěchu nahradí novým výsledkem. |
| Přepnout zpět na Počítadlo a Historii | Původní funkce i DataStore stále fungují. |

### Sestavení a testy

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

Převzatý instrumentační test počítadla můžete spustit pomocí `./gradlew connectedDebugAndroidTest` na emulátoru. Nové testy svátků v tomto kroku jsou lokální a nepotřebují veřejné API.

### Ruční kontrola sítě

Nejprve otevřete stránku API v prohlížeči samotného emulátoru. Pokud nefunguje ani tam, zkontrolujte připojení a DNS emulátoru. Úspěšné načtení na hostitelském počítači samo nepotvrzuje funkční síť v Androidu. Při dosavadním ověření projektu byla právě DNS emulátoru překážkou reálného požadavku.

Data svátků se v této větvi drží jen v paměti. Po ukončení procesu je potřeba nové načtení a výběr znovu začíná nejbližší dostupnou položkou. Ukládání počítadla v DataStore tím není dotčené.

## Nejčastější problémy

| Problém | Kontrola nebo oprava |
| --- | --- |
| České názvy se nezobrazují | countryIsoCode je CZ, ale languageIsoCode je CS; name je pole překladů. |
| V seznamu chybí příští rok | validTo musí být konec následujícího roku, ne letošního. |
| Odpočet se rozchází o den | Používejte LocalDate a ChronoUnit.DAYS, nikoliv rozdíl časových razítek. |
| Chybí internetové oprávnění | uses-permission INTERNET musí být mimo application v manifestu. |
| Po návratu se opakuje více požadavků | Požadavek nevolejte přímo z těla Composable; zachovejte attempted a refreshing. |
| Test ViewModelu hlásí chybějící Main dispatcher | Použijte coroutines-test a setMain/resetMain podle ukázky. |

## Samostatná práce

Doplňte test `HolidayDto.toHoliday()` s neplatným startDate. Potom přidejte test, že při prázdné odpovědi není vybraný žádný svátek. Bonus: vyhledávání svátků podle názvu.

## Kontrolní seznam a uložení do Gitu

- [ ] Začal/a jsem ze správného výchozího milníku a pracuji ve vlastní větvi.
- [ ] Vytvořil/a jsem všechny uvedené soubory v příslušných balíčcích.
- [ ] Dokážu vysvětlit, která část vlastní stav a jak se změna dostane na obrazovku.
- [ ] Vyzkoušel/a jsem uvedené ruční scénáře, včetně chybových a hraničních situací.
- [ ] Sestavení, lokální testy a lint skončily bez chyb; případné instrumentační testy jsem spustil/a zvlášť.
- [ ] Do commitu nepřidávám `local.properties`, `build` ani nastavení IDE.

```bash
git status
git diff
git add app gradle build.gradle.kts
git commit -m "Dokonci CV6: Odpočet do svátku z REST API"
git status
```

Před `git add` ověřte, že změny patří k tomuto cvičení. Příkaz zahrnuje také odstraněné testy v `app`; adresáře build zůstávají ignorované. Referenční změny lze prohlédnout bez přepnutí větve:

```bash
git diff origin/main..origin/holidays_api -- app gradle
```

Případné rozšíření ze samostatné práce uložte do dalšího commitu, aby bylo zřejmé, co tvoří základní řešení.

## Dokumentace

- [OpenHolidays API](https://www.openholidaysapi.org/en/)
- [Zdroj a licence dat](https://www.openholidaysapi.org/en/faq/)
