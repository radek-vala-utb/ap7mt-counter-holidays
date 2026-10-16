# CV7 – Repository pattern a lokální databáze Room

Ve větvi holidays_api volá ViewModel přímo REST API a seznam svátků má jen v paměti. Nyní před něj vložíme repository, data uložíme do Room a obrazovka bude číst lokální databázi. Po úspěšném online načtení tak bude mít data i při výpadku připojení.

## Cíl cvičení

- Oddělit datovou vrstvu od ViewModelu pomocí repository.
- Vytvořit Room entity, DAO a databázi.
- Pozorovat lokální data přes Flow a obnovovat je jednou transakcí.
- Uložit vybraný svátek jako drobnou preferenci do DataStore.
- Ověřit cache, rollback a obrazovku instrumentačními testy.

## Příprava a výchozí stav

Pracujte v druhém repozitáři **ap7mt-counter-holidays**. Výchozí větev je **`holidays_api`**, referenční výsledek **`holidays_repository_room`**. Otevřete kořen projektu v Android Studiu, dokončete Gradle Sync a nejprve spusťte výchozí aplikaci. Prostředí a spuštění popisuje [hlavní README](../README.md).

Pokud pokračujete ve vlastním funkčním řešení předchozího cvičení, založte novou větev přímo z něj. Následující příkazy jsou alternativa pro začátek z připravené referenční větve; spouštějte je v terminálu v kořeni správného repozitáře:

```bash
git status
git switch holidays_api
git switch -c student/cv07
```

Před přepnutím musí být vaše změny uložené v commitu. Pokud pracovní větev už existuje, pokračujte příkazem `git switch student/cv07` bez `-c`. Při čerstvém klonování Git obvykle dohledá výchozí větev na origin; pokud ji nevidí, nejprve spusťte `git fetch origin`.

## Jak vkládat kód

Každý blok označený cestou k souboru níže obsahuje **celý výsledný soubor včetně importů**. Existující obsah nahraďte; u nového souboru jej vytvořte. Nevkládejte nové definice pod staré a nevytvářejte další bloky `plugins`, `dependencies` či další třídu se stejným názvem. Části kódu se odkazují jedna na druhou, proto může být rozpracovaný projekt mezi kroky dočasně označen chybami; kompletní sestavení proveďte až po propojení všech částí.

Kotlin soubory aplikace patří pod `app/src/main/java/cz/utb/ap7mt/counter/`. V Android Studiu použijte na příslušném balíčku **New → Kotlin Class/File** a zvolte soubor. Podbalíčky vytvářejte jako **Package**; řádek `package` v ukázce musí odpovídat umístění. Pokud IDE vygenerovalo prázdnou třídu, nahraďte ji celou. Značka `*` v některých importech zpřístupňuje veřejné názvy z daného balíčku; při kopírování zachovejte uvedené importy.

## Postup

1. Nastavte Room, KSP a export schématu.
2. Vytvořte entity svátků a metadata cache.
3. Přidejte DAO pro pozorování a transakční změny.
4. Deklarujte Room databázi.
5. Navrhněte rozhraní repository a model cache.
6. Implementujte obnovu dat z API do Room.
7. Přidejte DataStore preferenci pro vybraný svátek.
8. Sestavte závislosti v Application.
9. Upravte ViewModel a jeho factory v Route.
10. Doplňte testy cache a obrazovky; sestavením vygenerujte schéma.

Následuje podrobná realizace. Po každé části si ověřte její význam; při červeném podtržení rozlišujte chybějící soubor z dalšího kroku a skutečný překlep.

### Krok 1 – Room a generování kódu

Nahraďte katalog a modulový build. Původní Retrofit i DataStore zachováme; přibudou závislosti Room a pluginy KSP a Room.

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
room-runtime = { module = "androidx.room:room-runtime", version = "2.8.5" }
room-compiler = { module = "androidx.room:room-compiler", version = "2.8.5" }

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
ksp = { id = "com.google.devtools.ksp", version = "2.3.10" }
room = { id = "androidx.room", version = "2.8.5" }

kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }

android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```

**Nahraďte celý obsah souboru `app/build.gradle.kts`:**

<!-- source-file: app/build.gradle.kts -->
```kotlin
plugins {
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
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
room { schemaDirectory("$projectDir/schemas") }

dependencies {
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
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

Room runtime poskytuje databázové API. Room compiler přes KSP vygeneruje implementace anotovaných tříd a metod. `ksp(libs.room.compiler)` patří do dependencies, alias KSP pluginu do plugins.

`room { schemaDirectory("$projectDir/schemas") }` určuje místo exportu databázového schématu. Z něj se později ověřují migrace. V katalogu jsou verze pinované k výukovému projektu; po úpravě spusťte Sync. Kořenový build soubor se nemění.

### Krok 2 – Entity a metadata cache

Vytvořte balíček `cz.utb.ap7mt.counter.data.local`. Soubor obsahuje dvě databázové entity a jeden model společného výsledku dotazu.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt -->
```kotlin
package cz.utb.ap7mt.counter.data.local

import androidx.room.*
import cz.utb.ap7mt.counter.ui.holidays.Holiday
import java.time.LocalDate

@Entity(tableName = "holidays")
data class HolidayEntity(
    @PrimaryKey val id: String,
    val name: String,
    val date: String,
    val cacheId: Int = 1,
) {
    fun toHoliday() = Holiday(id, name, LocalDate.parse(date))
}

@Entity(tableName = "holiday_cache")
data class CacheMetadata(
    @PrimaryKey val id: Int = 1,
    val validFrom: String,
    val validTo: String,
    val updatedAt: Long,
)

data class StoredHolidayCache(
    @Embedded val metadata: CacheMetadata,
    @Relation(parentColumn = "id", entityColumn = "cacheId")
    val holidays: List<HolidayEntity>,
)
```

`@Entity(tableName = "holidays")` definuje tabulku svátků. `@PrimaryKey` označí jedinečný klíč; použijeme ID ze serveru, ne název ani datum. Datum je v databázi ISO řetězec a `toHoliday()` ho převede zpět na LocalDate.

`CacheMetadata` obsahuje rozsah načteného období a čas úspěšné aktualizace. V tomto cvičení existuje jediná cache CZ/CS s ID 1. I **prázdná úspěšná odpověď** má metadata: tím ji odlišíme od situace, kdy jsme ještě nic nenačetli.

`StoredHolidayCache` není další tabulka. `@Embedded` do výsledku vloží metadata a `@Relation` připojí položky přes metadata.id a holidays.cacheId. DAO tento složený výsledek načte v transakci. Pro více zemí by bylo potřeba rozšířit identitu cache; nyní učíme jednu pevně danou zemi.

### Krok 3 – DAO a atomické nahrazení

Vytvořte DAO (Data Access Object), tedy rozhraní databázových operací. Zde používáme abstraktní třídu, abychom mohli spojit několik generovaných operací do vlastní metody.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt -->
```kotlin
package cz.utb.ap7mt.counter.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HolidayDao {
    @Transaction
    @Query("SELECT * FROM holiday_cache WHERE id = 1")
    abstract fun observeCache(): Flow<StoredHolidayCache?>

    @Query("DELETE FROM holidays")
    abstract suspend fun deleteHolidays()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertHolidays(items: List<HolidayEntity>)

    @Upsert
    abstract suspend fun putMetadata(metadata: CacheMetadata)

    @Transaction
    open suspend fun replaceCache(items: List<HolidayEntity>, metadata: CacheMetadata) {
        deleteHolidays()
        insertHolidays(items)
        putMetadata(metadata)
    }
}
```

`@Query` obsahuje SQL. `observeCache()` vrací Flow: když se dotčená data změní, odběratel dostane nový výsledek. Anotace `@Transaction` zajistí konzistentní načtení metadat i souvisejících svátků.

`replaceCache()` smaže dosavadní svátky, vloží nový seznam a aktualizuje metadata v **jediné transakci**. Selhání vložení vrátí i předchozí smazání. `ABORT` při konfliktu neignoruje chybný duplicitní klíč. `@Upsert` vloží metadata nebo aktualizuje existující řádek.

Pouhé opakované přidávání záznamů by nestačilo: v cache by zůstávaly svátky, které API už v aktualizovaném výsledku nevrací. Stejně tak neprovádíme smazání ještě před síťovým požadavkem.

### Krok 4 – Databáze

Vytvořte deklaraci Room databáze. Instanci zatím nesestavujeme; uděláme to až v Application.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDatabase.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDatabase.kt -->
```kotlin
package cz.utb.ap7mt.counter.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [HolidayEntity::class, CacheMetadata::class], version = 1, exportSchema = true)
abstract class HolidayDatabase : RoomDatabase() {
    abstract fun holidays(): HolidayDao
}
```

`@Database` uvádí entity, verzi schématu 1 a požadavek na jeho export. Metoda `holidays()` poskytne DAO. Room doplní implementaci při sestavení přes KSP, proto sami nevytvářejte třídu s příponou `_Impl`.

Verze zde není verze aplikace ani verze knihovny Room. Změnu struktury tabulek v budoucnu doprovodí zvýšení této hodnoty a migrace. V tomto úvodním příkladu zatím žádnou migraci nepotřebujeme.

### Krok 5 – Smlouva repository

Vytvořte balíček `cz.utb.ap7mt.counter.data.repository`. Nejprve definujte, jaké operace potřebuje ViewModel, bez detailů Retrofit a Room.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/data/repository/HolidayRepository.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/data/repository/HolidayRepository.kt -->
```kotlin
package cz.utb.ap7mt.counter.data.repository

import cz.utb.ap7mt.counter.ui.holidays.Holiday
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class HolidayCache(
    val holidays: List<Holiday>,
    val from: LocalDate,
    val to: LocalDate,
    val updatedAt: Long,
) {
    fun covers(today: LocalDate) = !from.isAfter(today) && !to.isBefore(LocalDate.of(today.year + 1, 12, 31))
}

interface HolidayRepository {
    fun observeHolidays(): Flow<HolidayCache?>
    suspend fun refresh(today: LocalDate)
}
```

`observeHolidays()` poskytuje Flow lokální cache. Hodnota `null` znamená, že dosud není uložený úspěšný výsledek; prázdný seznam uvnitř HolidayCache znamená úspěšně načtené období bez položek.

`refresh(today)` obnoví obsah ze sítě. Nevrací seznam přímo do ViewModelu, protože obrazovka má získat změněná data z databázového Flow. `covers(today)` porovná uložený rozsah s aktuálně potřebným obdobím do konce příštího roku.

### Krok 6 – Implementace API → Room

Vytvořte konkrétní implementaci repository. Závislosti api, dao a clock přijímá konstruktorem.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt -->
```kotlin
package cz.utb.ap7mt.counter.data.repository

import cz.utb.ap7mt.counter.data.local.*
import cz.utb.ap7mt.counter.data.remote.HolidayApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import java.time.Clock
import java.time.LocalDate

class DefaultHolidayRepository(
    private val api: HolidayApi,
    private val dao: HolidayDao,
    private val clock: Clock = Clock.systemDefaultZone(),
) : HolidayRepository {
    private val refreshLock = Mutex()

    override fun observeHolidays() = dao.observeCache().map { cache ->
        cache?.let {
            HolidayCache(it.holidays.map { row -> row.toHoliday() },
                LocalDate.parse(it.metadata.validFrom), LocalDate.parse(it.metadata.validTo), it.metadata.updatedAt)
        }
    }

    override suspend fun refresh(today: LocalDate) {
        if (!refreshLock.tryLock()) return
        try {
            val end = LocalDate.of(today.year + 1, 12, 31)
            // Network and validation happen BEFORE changing the database.
            val holidays = api.holidays(today.toString(), end.toString()).map { it.toHoliday() }
            require(holidays.map { it.id }.distinct().size == holidays.size) { "Duplicitní ID svátku" }
            val rows = holidays.filter { !it.date.isBefore(today) && !it.date.isAfter(end) }
                .map { HolidayEntity(it.id, it.name, it.date.toString()) }
            dao.replaceCache(rows, CacheMetadata(validFrom = today.toString(), validTo = end.toString(), updatedAt = clock.millis()))
        } finally { refreshLock.unlock() }
    }
}
```

Při pozorování převedeme databázový výsledek na HolidayCache, který neobsahuje Room anotace. Při obnově proběhne tento sled:

1. `tryLock()` zabrání souběžné obnově v jedné instanci repository.
2. Z dneška vypočítáme konec období.
3. Stáhneme a převedeme API odpověď, ověříme jedinečnost ID.
4. Připravíme databázové řádky v požadovaném intervalu.
5. Jediná DAO transakce nahradí položky i metadata.
6. DAO Flow oznámí změnu ViewModelu.

`finally` uvolní Mutex při úspěchu i chybě. Pokud síť nebo převod selže před transakcí, stará data zůstávají nedotčená. Chybu necháme vystoupat do ViewModelu, aby ji zobrazil. Formát DTO, databázová entita a model pro UI mají odlišné úlohy, proto mezi nimi používáme převod.

### Krok 7 – Vybraný svátek jako preference

V balíčku data.local vytvořte malou třídu pro vybrané ID. Samotné svátky patří do Room; toto je pouze uživatelská volba.

**Vytvořte nový soubor `app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayPreferences.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayPreferences.kt -->
```kotlin
package cz.utb.ap7mt.counter.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.map

class HolidayPreferences(private val store: DataStore<Preferences>) {
    private val selectedKey = stringPreferencesKey("selected_holiday_id")
    val selectedId = store.data.map { it[selectedKey] }
    suspend fun select(id: String) { store.edit { it[selectedKey] = id } }
}
```

Použijeme již existující DataStore, ale nový klíč `selected_holiday_id`. `store.edit` mění pouze tento klíč a nezasahuje do JSON počítadla. `selectedId` je Flow načtené preference; pokud klíč chybí, vrací null.

Při neplatném nebo minulém uloženém ID model pro UI vybere nejbližší dostupný svátek. Automatický fallback není stejný jako další ruční výběr; do preference zapisujeme při explicitním `select(id)`.

### Krok 8 – Sestavení závislostí v Application

Nahraďte Application novou verzí. Manifest už tuto třídu registruje z předchozích cvičení a není potřeba jej znovu upravovat.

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
    private val holidayDatabase by lazy {
        androidx.room.Room.databaseBuilder(this, cz.utb.ap7mt.counter.data.local.HolidayDatabase::class.java, "holidays.db").build()
    }
    val holidayRepository: cz.utb.ap7mt.counter.data.repository.HolidayRepository by lazy {
        cz.utb.ap7mt.counter.data.repository.DefaultHolidayRepository(holidayApi, holidayDatabase.holidays())
    }
    val holidayPreferences by lazy { cz.utb.ap7mt.counter.data.local.HolidayPreferences(counterDataStore) }
    val counterRepository by lazy { CounterRepository(counterDataStore) }
}
```

`Room.databaseBuilder` vytvoří databázi pojmenovanou `holidays.db`. Vlastnost je lazy, takže jde o jednu instanci na Application. Repository dostane API a DAO, HolidayPreferences dostane stejný DataStore jako počítadlo.

To je jednoduché ruční předávání závislostí. Žádná obrazovka databázi sama neotvírá. `holidayRepository` je deklarováno typem rozhraní, ale za ním je konkrétní DefaultHolidayRepository. CounterRepository se nemění a historie počítadla se v tomto cvičení do Room nepřesouvá.

### Krok 9 – ViewModel čte databázi

Nahraďte HolidayViewModel a Route. HolidayScreen, Holiday.kt, DTO, Retrofit klient a CounterApp z CV6 zůstávají beze změny.

**Nahraďte celý obsah souboru `app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt`:**

<!-- source-file: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt -->
```kotlin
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
```

**Nahraďte celý obsah souboru `app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt`:**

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
        initializer { HolidayViewModel(app.holidayRepository, app.holidayPreferences) }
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

ViewModel už nedostává HolidayApi, ale HolidayRepository a HolidayPreferences. V Route proto upravíme factory, aby obě závislosti předala.

`combine(repository.observeHolidays(), preferences.selectedId)` počká na hodnotu obou zdrojů a potom reaguje na změnu kteréhokoliv. Tím nevyhodnocujeme uložený výběr před prvním načtením cache i preference. `collect` promítá data do UI; při smazání/aktualizaci databáze nepotřebujeme ručně kopírovat výsledek API.

`onVisible()` aktualizuje dnešek a zkusí obnovu. Při otevření tak lze nejdříve zobrazit cache a následně nová data. `refresh()` pouze vyvolá repository; nepřiřazuje seznam z HTTP odpovědi. Při chybě zůstane dostupný uložený obsah a přibude zpráva. Příznak `coverageWarning` upozorní, pokud uložený rozsah nestačí pro aktuálně požadované období.

`select(id)` zapisuje volbu do DataStore. Odběr preference pak oznámí změnu UI. `updateToday()` přepočítává kalendářní den a při změně dne s nedostatečnou cache požádá o obnovu. Otočení ani rekompozice nevytvářejí nové databázové instance.

**Průběžná kontrola:** Proveďte Sync a sestavení. Po online načtení má obrazovka navíc ukazovat čas uložení. Při následném výpadku zůstanou položky dostupné.

### Krok 10 – Testy cache a obrazovky

Přidejte dva testy do `app/src/androidTest`. Místo skutečného veřejného serveru používají řízené vstupy. Původní lokální HolidayViewModelTest z CV6 následně odstraňte podle pokynů níže; ostatní lokální testy zůstávají.

**Vytvořte nový soubor `app/src/androidTest/java/cz/utb/ap7mt/counter/HolidayRepositoryTest.kt`:**

<!-- source-file: app/src/androidTest/java/cz/utb/ap7mt/counter/HolidayRepositoryTest.kt -->
```kotlin
package cz.utb.ap7mt.counter

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import cz.utb.ap7mt.counter.data.local.*
import cz.utb.ap7mt.counter.data.remote.*
import cz.utb.ap7mt.counter.data.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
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
        var database = Room.databaseBuilder(context, HolidayDatabase::class.java, name).build()
        val api = FakeApi()
        try {
            var repository = DefaultHolidayRepository(api, database.holidays())
            assertNull(repository.observeHolidays().first())
            api.fail = true
            assertTrue(runCatching { repository.refresh(today) }.isFailure)
            assertNull(repository.observeHolidays().first())
            api.fail = false
            repository.refresh(today); repository.refresh(today)
            assertEquals(1, repository.observeHolidays().first()!!.holidays.size)
            database.close()
            database = Room.databaseBuilder(context, HolidayDatabase::class.java, name).build()
            repository = DefaultHolidayRepository(api, database.holidays())
            api.fail = true
            assertTrue(runCatching { repository.refresh(today) }.isFailure)
            assertEquals("id", repository.observeHolidays().first()!!.holidays.single().id)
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

HolidayRepositoryTest používá skutečnou Room databázi. První scénář ověřuje prázdný začátek, chybu bez cache, opakované načtení bez duplicit, zavření a znovuotevření souboru, výpadek API i neplatné datum při již existujících datech. Nakonec ověří, že úspěšná prázdná odpověď vymaže staré položky, ale zachová metadata pokrytí.

Druhý scénář záměrně vloží duplicitní primární klíč do transakce. Očekává chybu a kontroluje, že starý řádek i metadata zůstaly zachované. Tím skutečně ověřuje rollback, nikoliv pouze volání pomocné metody.

HolidayScreenTest vykreslí obrazovku se dvěma svátky, ověří odpočet a klikne na druhou volbu. `performScrollTo()` zpřístupní prvek, který může být níže v seznamu. Callback si test zaznamená do proměnné a zkontroluje předané ID.

Testy nevypínají Wi-Fi a nepotřebují online server; chybu sítě vytváří FakeApi. Skutečné online načtení je samostatný ruční scénář.

## Odstranění nahrazených testů

Následující testy patří ke starému rozhraní. Nové testy uvedené výše je nahrazují, proto tyto původní soubory **odstraňte** (Delete v IDE). Nemažte celý adresář testů:

- `app/src/test/java/cz/utb/ap7mt/counter/HolidayViewModelTest.kt`

<!-- delete-file: app/src/test/java/cz/utb/ap7mt/counter/HolidayViewModelTest.kt -->

Pokud starý test ponecháte, může volat konstruktor nebo metody, které už neexistují, a blokovat testovací sestavení.

## Ověření aplikace

Po dokončení všech kroků spusťte aplikaci přes Run. Vyzkoušejte tyto situace v uvedeném pořadí:

| Akce | Očekávaný výsledek |
| --- | --- |
| První spuštění bez připojení a bez dřívější cache | Chyba s nabídkou obnovy; žádné smyšlené svátky. |
| Úspěšně načíst online a vybrat jiný svátek | Zobrazí se uložený seznam, datum aktualizace a nový výběr. |
| Vynutit ukončení, odpojit síť a znovu spustit | Dostupná cache i uložená volba se načtou; obnova může hlásit chybu. |
| Opakovaně obnovit stejná data | Nevzniknou duplicitní položky. |
| Neúspěšná obnova | Původní cache zůstává. |
| Vyzkoušet úspěšnou prázdnou odpověď testem | Staré řádky zmizí, metadata zachovají informaci o úspěšném načtení. |
| Spustit test rollbacku | Selhání vložení vrátí i smazání a změnu metadat. |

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

Toto cvičení přidává i testy v `app/src/androidTest`. Spusťte emulátor nebo připojte testovací zařízení a proveďte:

```bash
./gradlew connectedDebugAndroidTest
```

Ve Windows použijte `.\gradlew.bat connectedDebugAndroidTest`. Tyto testy používají Android: v CV5 skutečnou obrazovku, v CV7 také Room databázi. Zelené lokální testy nejsou náhradou za jejich spuštění.

### Vygenerované schéma databáze

Po prvním úspěšném sestavení najdete soubor:

```text
app/schemas/cz.utb.ap7mt.counter.data.local.HolidayDatabase/1.json
```

Tento JSON **nevytvářejte ručně** a nekopírujte jej z výsledného návodu; vytvoří jej Room compiler podle vašich entit. Otevřete jej a najděte obě tabulky, jejich sloupce a primární klíče. Schéma patří do Gitu, na rozdíl od výstupů v `app/build`. Pozdější změny tabulek porovnávejte proti této verzi a řešte migrací, nikoliv automatickým smazáním uživatelské databáze.

### Jak chápat offline režim

Cache může pomoci až po alespoň jednom úspěšném načtení. Nově nainstalovaná aplikace offline nemá odkud získat svátky. Také starší cache nemusí pokrývat celý nový požadovaný interval; aplikace proto ukazuje čas aktualizace a případné upozornění. Chyba obnovy není důvod zobrazovat staré údaje jako čerstvě ověřené.

## Nejčastější problémy

| Problém | Kontrola nebo oprava |
| --- | --- |
| Chybí HolidayDatabase_Impl | Ověřte KSP plugin, ksp(room-compiler), anotaci @Database a chyby prvního sestavení. |
| Room nelze otevřít | Databázi vytvářejte jednou v Application; nepovolujte main-thread queries jako obcházení asynchronních operací. |
| UI nereaguje na nové záznamy | Sledujte observeCache Flow a collectAsStateWithLifecycle; refresh sám data do UI nepřiřazuje. |
| Po výpadku zmizí cache | Nemažte ji před API požadavkem; replaceCache volejte až po úspěšném převodu. |
| Volba po startu působí prázdně | Načítejte preference i cache přes combine před vyhodnocením výběru. |
| Starý HolidayViewModelTest nejde přeložit | Odstraňte jej: používal konstruktor s přímým HolidayApi. |

## Samostatná práce

Doplňte test, v němž API vrátí existující ID svátku s novým názvem. Po refresh musí být v databázi jeden aktualizovaný záznam. Bonus: navrhněte migraci při přidání podpory další země; současně změňte identitu a rozsah cache.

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
git commit -m "Dokonci CV7: Repository pattern a lokální databáze Room"
git status
```

Před `git add` ověřte, že změny patří k tomuto cvičení. Příkaz zahrnuje také odstraněné testy v `app`; adresáře build zůstávají ignorované. Referenční změny lze prohlédnout bez přepnutí větve:

```bash
git diff origin/holidays_api..origin/holidays_repository_room -- app gradle
```

Případné rozšíření ze samostatné práce uložte do dalšího commitu, aby bylo zřejmé, co tvoří základní řešení.

## Dokumentace

- [Room – lokální databáze](https://developer.android.com/training/data-storage/room)
- [Datová vrstva Android](https://developer.android.com/topic/architecture/data-layer)
