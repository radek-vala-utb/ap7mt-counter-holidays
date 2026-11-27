# CV7 – Svátky dostupné i bez internetu (Room)

V CV6 seznam svátků zmizel s ukončením aplikace. Nyní jej uložíme do **Room**, knihovny nad databází SQLite. Uloženému seznamu říkáme **cache**: místní kopie dat ze serveru. Po úspěšném stažení ji zobrazíme i bez internetu.

| Co ukládáme | Kam | Proč |
| --- | --- | --- |
| Počítadlo a jeho malou historii z CV5 | DataStore | Už hotová část aplikace. |
| Seznam svátků a údaje o jeho aktuálnosti | Room | Strukturovaná data v tabulkách. |
| ID vybraného svátku | DataStore | Jedna drobná preference. |

**Historii počítadla do Room nepřevádíme.** Tok nových dat bude: **API → repository → Room → ViewModel → obrazovka**. Obrazovka čte uloženou kopii; úspěšné stažení ji aktualizuje.

## 1. Připravte projekt

Pracujte ve **druhém repozitáři `ap7mt-counter-holidays`**. Výchozí větev: `holidays_api`; hotové řešení: `holidays_repository_room`. Nejprve musí fungovat [CV6 – načítání z API](cv06-holidays-api.md).

Otevřete kořen projektu v Android Studiu a spusťte výchozí aplikaci. Pokud pokračujete ve vlastním řešení, založte větev z něj. Pro připravený výchozí stav použijte:

```bash
git status
git switch holidays_api
git switch -c student/cv07
```

Před přepnutím uložte rozpracované změny do commitu. Existující studentskou větev otevřete bez `-c`; chybějící vzdálené větve stáhněte přes `git fetch origin`. Nastavení prostředí je v [README](../README.md).

Všechny cesty jsou od kořene projektu. Kotlin soubory vytvářejte pod `app/src/main/java/cz/utb/ap7mt/counter/`; podbalíček odpovídá řádku `package`. V Android Studiu použijte **New → Kotlin Class/File**.

**Celý obsah** znamená nahradit soubor. **Kostra** znamená nejprve nahradit soubor a potom do ní postupně vložit uvedené části před poslední `}`. Importy patří nahoru za `package`. V Gradle a TOML přidávejte řádky do existujících sekcí, nevytvářejte je podruhé. Mezi navazujícími kroky může IDE hlásit dosud chybějící metody; místa vhodná ke spuštění jsou označena jako **Kontrola**.

## 2. Zapojte Room

Do `gradle/libs.versions.toml`, sekce **`[libraries]`**, přidejte:

```toml
room-runtime = { module = "androidx.room:room-runtime", version = "2.8.5" }
room-compiler = { module = "androidx.room:room-compiler", version = "2.8.5" }
```

Do existující sekce **`[plugins]`** přidejte:

```toml
ksp = { id = "com.google.devtools.ksp", version = "2.3.10" }
room = { id = "androidx.room", version = "2.8.5" }
```

V **`app/build.gradle.kts`** do `plugins` přidejte:

```kotlin
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
```

Do `dependencies` téhož souboru přidejte:

```kotlin
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
```

Za blok `android { ... }`, mimo něj, přidejte:

```kotlin
room { schemaDirectory("$projectDir/schemas") }
```

Room compiler přečte naše anotace a pomocí **KSP** vygeneruje obsluhu databáze. `schemaDirectory` určuje, kam se uloží popis tabulek. Kořenový `build.gradle.kts` se nemění.

**Kontrola:** Proveďte **Sync Now**. Dokud neprojde, nepokračujte.

## 3. Popište tabulky

Vytvořte balíček `cz.utb.ap7mt.counter.data.local` a v něm `HolidayEntity.kt`. Soubor sestavte ze tří částí. **První část je začátek souboru:**

<!-- source-start: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt -->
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
```

`@Entity` označuje tabulku, vlastnosti třídy její sloupce. `@PrimaryKey` jednoznačně určuje řádek. Datum ukládáme jako text `YYYY-MM-DD`; `toHoliday` jej převádí na model používaný obrazovkou.

**Za uzavírací `}` třídy `HolidayEntity` připojte druhou tabulku:**

<!-- source-append: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt -->
```kotlin
@Entity(tableName = "holiday_cache")
data class CacheMetadata(
    @PrimaryKey val id: Int = 1,
    val validFrom: String,
    val validTo: String,
    val updatedAt: Long,
)
```

Tato tabulka má jeden řádek s ID 1: období, které jsme stáhli, a čas aktualizace. Díky ní rozeznáme „ještě nic nenačteno“ od „server úspěšně vrátil prázdný seznam“.

**Na konec stejného souboru, mimo předchozí třídy, připojte:**

<!-- source-append: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt -->
```kotlin
data class StoredHolidayCache(
    @Embedded val metadata: CacheMetadata,
    @Relation(parentColumn = "id", entityColumn = "cacheId")
    val holidays: List<HolidayEntity>,
)
```

`StoredHolidayCache` není další tabulka. Spojuje metadata a seznam do výsledku dotazu. `@Relation` přiřazuje řádky svátků přes `cacheId` k metadatům s ID 1.

## 4. Přidejte databázové operace (DAO)

**DAO** sdružuje dotazy a zápisy. SQL příkaz `SELECT` čte řádky, `DELETE` je maže.

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt` – nejprve nahraďte celý obsah touto kostrou:**

<!-- source-base: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt -->
```kotlin
package cz.utb.ap7mt.counter.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HolidayDao {
}
```

**Přidejte čtení a jednotlivé zápisy.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt -->
```kotlin
    @Transaction
    @Query("SELECT * FROM holiday_cache WHERE id = 1")
    abstract fun observeCache(): Flow<StoredHolidayCache?>

    @Query("DELETE FROM holidays")
    abstract suspend fun deleteHolidays()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertHolidays(items: List<HolidayEntity>)

    @Upsert
    abstract suspend fun putMetadata(metadata: CacheMetadata)
```

**Přidejte bezpečné nahrazení celé cache.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt -->
```kotlin
    @Transaction
    open suspend fun replaceCache(items: List<HolidayEntity>, metadata: CacheMetadata) {
        deleteHolidays()
        insertHolidays(items)
        putMetadata(metadata)
    }
```

`observeCache` vrací **Flow**: po změně tabulek dodá nový výsledek. Zápisové metody jsou `suspend`, takže mohou čekat bez blokování UI.

`replaceCache` provede tři operace jako **jednu transakci**. Buď se dokončí všechny, nebo se změny vrátí zpět. Když vložení selže, nezůstane databáze prázdná po předchozím smazání. `@Transaction` u čtení zase zajistí společný konzistentní výsledek obou tabulek.

## 5. Deklarujte databázi

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDatabase.kt` – celý obsah:**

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

Anotace uvádí tabulky a verzi jejich struktury. `holidays()` poskytne DAO. Tělo abstraktních metod doplní Room při sestavení; třídu `HolidayDatabase_Impl` sami nepíšeme.

## 6. Oddělte načítání od obrazovky

Vytvořte balíček `cz.utb.ap7mt.counter.data.repository`.

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/data/repository/HolidayRepository.kt` – celý obsah:**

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

Rozhraní `HolidayRepository` je dohoda: umíme sledovat uložená data a vyvolat jejich obnovu. `HolidayCache` nese seznam a jeho platnost. `covers` kontroluje pokrytí od dneška do konce příštího roku, což je rozsah používaný v CV6.

Nyní sestavte třídu, která tuto dohodu provede:

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt` – nejprve nahraďte celý obsah touto kostrou:**

<!-- source-base: app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt -->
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
}
```

**Převeďte databázové řádky na data pro aplikaci.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt -->
```kotlin
    override fun observeHolidays() = dao.observeCache().map { cache ->
        cache?.let {
            HolidayCache(it.holidays.map { row -> row.toHoliday() },
                LocalDate.parse(it.metadata.validFrom), LocalDate.parse(it.metadata.validTo), it.metadata.updatedAt)
        }
    }
```

**Přidejte stažení a uložení nové kopie.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt -->
```kotlin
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
```

`observeHolidays` jen převádí výsledek DAO. `refresh` nejprve stáhne a zkontroluje odpověď, **teprve potom** zavolá transakci. Při chybě sítě zůstává původní cache. Opakovaná obnova stejných dat nevytváří další kopie řádků.

`Mutex` brání souběžným obnovám; `finally` uvolní zámek i při chybě. `Clock` dodává čas a umožňuje jej v testech nastavit předvídatelně. Tyto pomocné části při prvním průchodu stačí převzít.

## 7. Zapamatujte výběr a propojte závislosti

Vybraný svátek potřebuje jen jeden textový údaj, proto použijeme známý DataStore.

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayPreferences.kt` – celý obsah:**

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

`selectedId` čte uložené ID, `select` zapisuje nové. Použijeme existující DataStore počítadla, ale jiný klíč; oba údaje se proto nepřepisují.

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt` – celý obsah:**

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

Databázi vytváříme jednou pro celou aplikaci, nikoli při vykreslení obrazovky. Repository dostane API a DAO přes konstruktor. `CounterApplication` už je od CV5 zapsaná v manifestu.

**Kontrola:** Spusťte **Build → Make Project** (nebo `./gradlew assembleDebug`). Dosavadní obrazovka ještě čte přímo API, ale Room už musí vygenerovat databázový kód a schéma v `app/schemas/`. Schéma nevytvářejte ručně; patří do Gitu a později pomáhá při změnách struktury databáze.

## 8. Složte ViewModel, který sleduje uložená data

**Soubor `app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt` – nejprve nahraďte celý obsah touto kostrou:**

<!-- source-base: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt -->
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
}
```

**Spusťte sledování cache a výběru.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt -->
```kotlin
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
```

`combine` počká na první hodnotu **databáze i preference**, potom reaguje na změny obou. `collect` promítá hodnoty do stavu obrazovky. Seznam už tedy nenastavujeme z odpovědi API; jeho zdrojem je Room.

**Přidejte reakci na otevření a změnu dne.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt -->
```kotlin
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
```

**Přidejte uložení vybraného ID.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt -->
```kotlin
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
```

**Přidejte obnovu dat a obsluhu chyby.** Vložte dovnitř třídy před její poslední `}`:

<!-- source-insert: app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt -->
```kotlin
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
```

`refresh` požádá repository o obnovu. Při chybě přidá zprávu a ponechá uložený obsah. `loading` označuje počáteční čtení, `refreshing` síťovou obnovu. `onVisible` a `updateToday` zachovávají přepočet odpočtu z CV6. Uložení výběru probíhá zvlášť a jeho nová hodnota se vrátí přes sledovanou preferenci.

## 9. Předejte ViewModelu nové závislosti

V `ui/holidays/HolidayRoute.kt` uvnitř factory nahraďte:

```kotlin
initializer { HolidayViewModel(app.holidayApi) }
```

za:

```kotlin
initializer { HolidayViewModel(app.holidayRepository, app.holidayPreferences) }
```

Zbytek Route ponechte. `HolidayScreen`, model `Holiday`, DTO, API i `CounterApp` se nemění. Právě oddělení obrazovky od zdroje dat nám tuto změnu usnadnilo.

## 10. Ověřte offline provoz

1. S připojením otevřete Svátky a počkejte na načtení. Očekávejte seznam i čas aktualizace.
2. Vyberte jiný svátek a počkejte na uložení volby.
3. V nastavení Androidu dejte aplikaci **Vynutit ukončení**, vypněte síť a spusťte ji ikonou.
4. Seznam i výběr musí zůstat dostupné. Obnova může hlásit chybu; uložená data nesmějí zmizet.
5. Zapněte síť a několikrát stiskněte **Obnovit**. Nesmějí vznikat duplicity.

Čerstvě nainstalovaná aplikace offline nemá žádnou cache a zobrazí chybu. Starší cache také nemusí pokrývat nové období; proto zobrazujeme čas a upozornění na neúplný rozsah. Obnova bez internetu z uložených dat neudělá aktuálně ověřená data.

Původní `app/src/test/java/cz/utb/ap7mt/counter/HolidayViewModelTest.kt` má starý konstruktor a je potřeba jej nahradit. [Doplněk k ověření](cv07-testy.md) obsahuje náhradu testů i příkazy pro sestavení a kontrolu transakcí. Ostatní testy zachovejte.

| Potíž | Co zkontrolovat |
| --- | --- |
| Chybí `HolidayDatabase_Impl` | KSP plugin, `ksp(libs.room.compiler)` a první chybu při sestavení. |
| Po chybě sítě zmizel seznam | Databázi měňte až po úspěšném stažení a převodu odpovědi. |
| Nová data se neprojeví | Sledujte Flow z Room; `refresh` jen obnovuje databázi. |
| Výběr se neobnoví | Factory musí předat i `holidayPreferences`; čtení používá `combine`. |

Před commitem zkontrolujte `git diff`, včetně vygenerovaného schématu. Neukládejte `local.properties` ani adresáře `build`. Dokážete vysvětlit, proč jsou svátky dostupné offline a proč bez prvního online načtení dostupné nejsou?

Podrobnosti: [asynchronní dotazy Room](https://developer.android.com/training/data-storage/room/async-queries), [transakce](https://developer.android.com/reference/androidx/room/Transaction).
