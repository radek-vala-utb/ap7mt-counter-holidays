# CV07 – Svátky dostupné offline (Room)

V CV06 měl ViewModel seznam jen v paměti. Nyní přidáme **cache**, místní kopii ze serveru uloženou do databáze Room. ViewModel bude přes `HolidayRepository` sledovat seznam svátků i uložené ID výběru. Počítadlo i jeho historie nadále používají Preferences DataStore.

Stáhněte si [interaktivní animaci k CV07 (HTML)](cv07-mvvm-animace.html) a otevřete ji v prohlížeči. Funguje i bez připojení k internetu.

## 1. Příprava

Pracujte v repozitáři **ap7mt-counter-holidays**. Výchozí větev: **`holidays_api`**; hotové řešení: **`holidays_repository_room`**. Nejprve spusťte výchozí aplikaci. Nastavení prostředí je v [README](../README.md).

Pokud pokračujete ve vlastním funkčním řešení, založte větev z něj. Pro připravený výchozí stav použijte:

```bash
git status
git switch holidays_api
git switch -c student/cv07
```

Před přepnutím uložte rozpracované změny do commitu. Existující studentskou větev otevřete bez `-c`; chybějící větve načtěte přes `git fetch origin`.

**Jak vkládat kód:** cesty jsou od kořene projektu. Kotlin soubory vytvářejte přes **New → Kotlin Class/File** v balíčku podle řádku `package`. **Kostra** nahradí celý soubor. Další vlastnosti a metody vkládejte před poslední `}` uvedené třídy; označené části mimo třídu patří až za ni. U existujících souborů měňte pouze popsaná místa. Importy přidávejte až u kroku, který je používá. Knihovny doplňujte do existujících sekcí Gradlu a TOML, sekce nevytvářejte podruhé.

Mezi navazujícími kroky mohou být červeně označené dosud chybějící metody nebo třídy. Celý projekt sestavte v označených kontrolách. Při skládání vyhledejte v souboru správnou závorku; nevkládejte metodu dovnitř jiné metody.

Při obnově jdou data cestou **API → Repository → Room**. Při čtení jdou cestou **Room → Repository → ViewModel → obrazovka**. Výběr se čte i zapisuje přes stejnou hranici **ViewModel ↔ Repository ↔ HolidayPreferences ↔ DataStore**.

Pokud začínáte ze starší referenční větve `holidays_api`, zkontrolujte opravu síťového volání z CV06: v `data/remote/HolidayApi.kt` musí být následující import a hlavička. Pokud už je máte, **nevkládejte je znovu**.

Do importů patří:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt", "op": "ensure-imports"} -->
```kotlin
import retrofit2.http.Headers
```

Přímo nad `@GET("PublicHolidays")` patří:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/remote/HolidayApi.kt", "op": "ensure-before", "anchor": "    @GET(\"PublicHolidays\")"} -->
```kotlin
    @Headers("User-Agent: AP7MT-Counter/1.0 (Android; educational project)")
```

Hlavička identifikuje naši aplikaci; při ověření odstranila odpověď HTTP 418. Room sám chybu síťového požadavku neřeší.

## 2. Zapojte Room

Do `[libraries]` v `gradle/libs.versions.toml` přidejte:

<!-- edit: {"file": "gradle/libs.versions.toml", "op": "after", "anchor": "[libraries]\n"} -->
```toml
room-runtime = { module = "androidx.room:room-runtime", version = "2.8.5" }
room-compiler = { module = "androidx.room:room-compiler", version = "2.8.5" }
```

Do `[plugins]` téhož katalogu přidejte:

<!-- edit: {"file": "gradle/libs.versions.toml", "op": "after", "anchor": "[plugins]\n"} -->
```toml
ksp = { id = "com.google.devtools.ksp", version = "2.3.10" }
room = { id = "androidx.room", version = "2.8.5" }
```

Do `plugins` v `app/build.gradle.kts` přidejte:

<!-- edit: {"file": "app/build.gradle.kts", "op": "after", "anchor": "plugins {\n"} -->
```kotlin
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
```

Do `dependencies` stejného souboru přidejte:

<!-- edit: {"file": "app/build.gradle.kts", "op": "after", "anchor": "dependencies {\n"} -->
```kotlin
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
```

Mimo blok `android`, před `dependencies`, přidejte:

<!-- edit: {"file": "app/build.gradle.kts", "op": "before", "anchor": "dependencies {"} -->
```kotlin
room { schemaDirectory("$projectDir/schemas") }
```

Runtime poskytuje databázové API. Compiler přes **KSP** vygeneruje implementaci z našich anotací. `schemaDirectory` určí místo exportu popisu tabulek. **Kontrola:** proveďte Sync Now.

## 3. Popište tabulky

V balíčku `cz.utb.ap7mt.counter.data.local` vytvořte soubor pro řádek tabulky svátků. `@Entity` určuje tabulku, `@PrimaryKey` jednoznačné ID řádku.

**`app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "holidays")
data class HolidayEntity(
    @PrimaryKey val id: String,
    val name: String,
    val date: String,
    val cacheId: Int = 1,
) {
}
```

Do **`HolidayEntity`** přidejte převod řádku na model obrazovky:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt", "op": "imports"} -->
```kotlin
import cz.utb.ap7mt.counter.ui.holidays.Holiday
import java.time.LocalDate
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt", "op": "inside"} -->
```kotlin
    fun toHoliday() = Holiday(id, name, LocalDate.parse(date))
```

Datum v tabulce je text `YYYY-MM-DD`. Při čtení ho převádíme na `LocalDate`, se kterým už umí pracovat odpočet.

**Za třídu, mimo ni**, připojte druhou tabulku:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt", "op": "append"} -->
```kotlin
@Entity(tableName = "holiday_cache")
data class CacheMetadata(
    @PrimaryKey val id: Int = 1,
    val validFrom: String,
    val validTo: String,
    val updatedAt: Long,
)
```

`CacheMetadata` má jediný řádek s ID 1: načtené období a čas aktualizace. Rozlišíme tím „ještě nic nenačteno“ od „server úspěšně vrátil prázdný seznam“.

Na konec stejného souboru, opět mimo předchozí třídy, připojte výsledek společného čtení:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt", "op": "imports"} -->
```kotlin
import androidx.room.Embedded
import androidx.room.Relation
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayEntity.kt", "op": "append"} -->
```kotlin
data class StoredHolidayCache(
    @Embedded val metadata: CacheMetadata,
    @Relation(parentColumn = "id", entityColumn = "cacheId")
    val holidays: List<HolidayEntity>,
)
```

`StoredHolidayCache` není tabulka navíc. `@Embedded` vloží metadata do výsledku a `@Relation` k nim přiřadí svátky přes `cacheId`. Všechny svátky této cache mají hodnotu `cacheId = 1`.

## 4. Složte DAO

**DAO** sdružuje operace s tabulkami. SQL `SELECT` čte řádky a `DELETE` je maže. Metody označené `abstract` doplní Room při sestavení.

**`app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.data.local

import androidx.room.Dao

@Dao
abstract class HolidayDao {
}
```

**4a. Přidejte čtení:**

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt", "op": "imports"} -->
```kotlin
import androidx.room.Transaction
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt", "op": "inside"} -->
```kotlin
    @Transaction
    @Query("SELECT * FROM holiday_cache WHERE id = 1")
    abstract fun observeCache(): Flow<StoredHolidayCache?>
```

`Flow` dodá nový výsledek, když se tabulky změní. `null` znamená, že neexistují metadata první úspěšné cache. `@Transaction` zajistí, aby metadata a související svátky pocházely ze stejného okamžiku.

**4b. Přidejte jednotlivé zápisy:**

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt", "op": "imports"} -->
```kotlin
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Upsert
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt", "op": "inside"} -->
```kotlin
    @Query("DELETE FROM holidays")
    abstract suspend fun deleteHolidays()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertHolidays(items: List<HolidayEntity>)

    @Upsert
    abstract suspend fun putMetadata(metadata: CacheMetadata)
```

`suspend` dovoluje čekat na databázi bez blokování UI. `ABORT` odmítne vložení duplicitního ID. `@Upsert` metadata vloží, nebo aktualizuje podle jejich ID.

**4c. Přidejte nahrazení cache jako celku:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDao.kt", "op": "inside"} -->
```kotlin
    @Transaction
    open suspend fun replaceCache(items: List<HolidayEntity>, metadata: CacheMetadata) {
        deleteHolidays()
        insertHolidays(items)
        putMetadata(metadata)
    }
```

Transakce provede smazání, vložení a změnu metadat společně. Pokud některý krok selže, vrátí všechny změny zpět. Nezůstane tedy prázdná databáze po neúspěšném vložení. `open` umožní Room obalit tuto metodu transakcí.

## 5. Deklarujte databázi

V témže balíčku vytvořte malou databázovou třídu:

**`app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDatabase.kt` – celý obsah:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayDatabase.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [HolidayEntity::class, CacheMetadata::class], version = 1, exportSchema = true)
abstract class HolidayDatabase : RoomDatabase() {
    abstract fun holidays(): HolidayDao
}
```

Anotace uvádí tabulky a verzi jejich struktury. `holidays()` zpřístupní DAO. Třídu `HolidayDatabase_Impl` sami nepíšeme; vygeneruje ji Room.

## 6. Popište rozhraní repository

Vytvořte balíček `cz.utb.ap7mt.counter.data.repository`. Cache obsahuje seznam a údaj, pro jaké období ho máme uložený.

**`app/src/main/java/cz/utb/ap7mt/counter/data/repository/HolidayRepository.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/HolidayRepository.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.data.repository

import cz.utb.ap7mt.counter.ui.holidays.Holiday
import java.time.LocalDate

data class HolidayCache(
    val holidays: List<Holiday>,
    val from: LocalDate,
    val to: LocalDate,
    val updatedAt: Long,
) {
}
```

Do **`HolidayCache`** doplňte kontrolu období:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/HolidayRepository.kt", "op": "inside"} -->
```kotlin
    fun covers(today: LocalDate) = !from.isAfter(today) && !to.isBefore(LocalDate.of(today.year + 1, 12, 31))
```

Cache pokrývá požadavek, když začíná nejpozději dnes a končí nejdříve posledním dnem příštího roku.

**Za třídu, mimo ni**, připojte rozhraní:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/HolidayRepository.kt", "op": "imports"} -->
```kotlin
import kotlinx.coroutines.flow.Flow
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/HolidayRepository.kt", "op": "append"} -->
```kotlin
interface HolidayRepository {
    fun observeHolidays(): Flow<HolidayCache?>
    suspend fun refresh(today: LocalDate)
    fun observeSelectedHolidayId(): Flow<String?>
    suspend fun selectHoliday(id: String)
}
```

Rozhraní nabízí čtyři operace. `observeHolidays()` sleduje cache a `refresh(today)` žádá o její obnovu. `observeSelectedHolidayId()` sleduje uložené ID a `selectHoliday(id)` uloží novou volbu. Hodnota `null` znamená, že cache nebo uložená volba zatím chybí.

## 7. Zapamatujte výběr svátku

Jedno vybrané ID uložíme do již existujícího Preferences DataStore. Použijeme jiný klíč než počítadlo, jeho data tím nepřepíšeme.

**`app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayPreferences.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayPreferences.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

class HolidayPreferences(private val store: DataStore<Preferences>) {
}
```

Přidejte klíč a čtení jeho hodnoty:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayPreferences.kt", "op": "imports"} -->
```kotlin
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.map
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayPreferences.kt", "op": "inside"} -->
```kotlin
    private val selectedKey = stringPreferencesKey("selected_holiday_id")
    val selectedId = store.data.map { it[selectedKey] }
```

`selectedId` je Flow s aktuální volbou. Pokud klíč ještě neexistuje, dostaneme `null`.

Přidejte zápis nové volby:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayPreferences.kt", "op": "imports"} -->
```kotlin
import androidx.datastore.preferences.core.edit
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/local/HolidayPreferences.kt", "op": "inside"} -->
```kotlin
    suspend fun select(id: String) { store.edit { it[selectedKey] = id } }
```

`edit` zapíše nové ID do DataStore. Repository v dalším kroku zpřístupní čtení a zápis prostřednictvím svého rozhraní.

## 8. Složte implementaci repository

**`app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.data.repository

import cz.utb.ap7mt.counter.data.local.HolidayDao
import cz.utb.ap7mt.counter.data.local.HolidayPreferences
import cz.utb.ap7mt.counter.data.remote.HolidayApi
import java.time.Clock

class DefaultHolidayRepository(
    private val api: HolidayApi,
    private val dao: HolidayDao,
    private val preferences: HolidayPreferences,
    private val clock: Clock = Clock.systemDefaultZone(),
) : HolidayRepository {
}
```

Konstruktor dostane API pro síť, DAO pro databázi, `HolidayPreferences` pro uložený výběr a hodiny pro čas aktualizace. Přidejte vlastnost, která zabrání souběžným obnovám:

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt", "op": "imports"} -->
```kotlin
import kotlinx.coroutines.sync.Mutex
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt", "op": "inside"} -->
```kotlin
    private val refreshLock = Mutex()
```

`Mutex` je zámek. Druhý pokus o obnovu skončí, pokud už jeden požadavek běží.

**8a. Přidejte čtení uložených dat:**

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt", "op": "imports"} -->
```kotlin
import kotlinx.coroutines.flow.map
import java.time.LocalDate
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt", "op": "inside"} -->
```kotlin
    override fun observeHolidays() = dao.observeCache().map { cache ->
        cache?.let {
            HolidayCache(
                it.holidays.map { row -> row.toHoliday() },
                LocalDate.parse(it.metadata.validFrom),
                LocalDate.parse(it.metadata.validTo),
                it.metadata.updatedAt,
            )
        }
    }
```

`map` převádí databázový výsledek na `HolidayCache`. `cache?.let` provede převod jen pro existující cache; proměnná `it` uvnitř označuje tento výsledek, `row` jeden řádek svátku.

**8b. Přidejte obnovu:**

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt", "op": "imports"} -->
```kotlin
import cz.utb.ap7mt.counter.data.local.HolidayEntity
import cz.utb.ap7mt.counter.data.local.CacheMetadata
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt", "op": "inside"} -->
```kotlin
    override suspend fun refresh(today: LocalDate) {
        if (!refreshLock.tryLock()) return
        try {
            val end = LocalDate.of(today.year + 1, 12, 31)
            val holidays = api.holidays(today.toString(), end.toString()).map { it.toHoliday() }
            require(holidays.map { it.id }.distinct().size == holidays.size) { "Duplicitní ID svátku" }
            val rows = holidays.filter { !it.date.isBefore(today) && !it.date.isAfter(end) }
                .map { HolidayEntity(it.id, it.name, it.date.toString()) }
            dao.replaceCache(
                rows,
                CacheMetadata(
                    validFrom = today.toString(),
                    validTo = end.toString(),
                    updatedAt = clock.millis(),
                ),
            )
        } finally { refreshLock.unlock() }
    }
```

Nejprve stáhneme a ověříme odpověď, potom připravíme řádky a zavoláme transakci. Při chybě sítě zůstává databáze beze změny. Kontrola ID odmítne duplicity a filtr ponechá jen požadované období. `finally` uvolní zámek i po chybě.

**8c. Připojte čtení a zápis výběru:**

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt", "op": "imports"} -->
```kotlin
import kotlinx.coroutines.flow.Flow
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/data/repository/DefaultHolidayRepository.kt", "op": "inside"} -->
```kotlin
    override fun observeSelectedHolidayId(): Flow<String?> = preferences.selectedId

    override suspend fun selectHoliday(id: String) {
        preferences.select(id)
    }
```

Repository předá operace s výběrem třídě `HolidayPreferences`. ViewModel bude používat pouze metody rozhraní `HolidayRepository`.

## 9. Propojte závislosti v Application

V existující třídě `CounterApplication` ponechte `holidayApi`, `counterRepository` i deklaraci DataStore mimo třídu. Postupně doplňte tyto **tři vlastnosti dovnitř třídy**, vždy před její poslední `}`.

**9a. Jedna databáze pro aplikaci:**

Nejprve doplňte k importům v `CounterApplication.kt`:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt", "op": "imports"} -->
```kotlin
import androidx.room.Room
import cz.utb.ap7mt.counter.data.local.HolidayDatabase
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt", "op": "inside"} -->
```kotlin
    private val holidayDatabase by lazy {
        Room.databaseBuilder(this, HolidayDatabase::class.java, "holidays.db").build()
    }
```

`databaseBuilder` určí typ databáze a soubor `holidays.db`. `lazy` ji vytvoří až při prvním použití.

**9b. Připravte zdroj pro výběr v existujícím DataStore:**

Nejprve doplňte k importům v `CounterApplication.kt`:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt", "op": "imports"} -->
```kotlin
import cz.utb.ap7mt.counter.data.local.HolidayPreferences
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt", "op": "inside"} -->
```kotlin
    private val holidayPreferences by lazy { HolidayPreferences(counterDataStore) }
```

**9c. Sestavte repository ze tří zdrojů:**

Nejprve doplňte k importům v `CounterApplication.kt`:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt", "op": "imports"} -->
```kotlin
import cz.utb.ap7mt.counter.data.repository.HolidayRepository
import cz.utb.ap7mt.counter.data.repository.DefaultHolidayRepository
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/CounterApplication.kt", "op": "inside"} -->
```kotlin
    val holidayRepository: HolidayRepository by lazy {
        DefaultHolidayRepository(holidayApi, holidayDatabase.holidays(), holidayPreferences)
    }
```

Rozhraní umožní ViewModelu používat repository bez znalosti konkrétního způsobu uložení.

Databázi nevytváříme při vykreslení obrazovky. **Kontrola:** spusťte `./gradlew assembleDebug` (Windows `.\gradlew.bat assembleDebug`). Obrazovka zatím používá původní ViewModel, ale Room už musí vygenerovat databázi a schéma v `app/schemas/`. Schéma nevytvářejte ručně; patří do Gitu.

## 10. Složte ViewModel nad repository

Nahraďte dosavadní ViewModel touto kostrou. Pro seznam svátků, obnovu i uložený výběr používá jedno rozhraní `HolidayRepository`.

**`app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt` – vytvořte soubor s touto kostrou:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "write"} -->
```kotlin
package cz.utb.ap7mt.counter.ui.holidays

import androidx.lifecycle.ViewModel
import cz.utb.ap7mt.counter.data.repository.HolidayRepository
import java.time.Clock

class HolidayViewModel(
    private val repository: HolidayRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
}
```

**10a. Přidejte vlastnosti:**

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "imports"} -->
```kotlin
import cz.utb.ap7mt.counter.data.repository.HolidayCache
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
```kotlin
    private val mutableUi = MutableStateFlow(HolidayUiState(today = LocalDate.now(clock)))
    val ui = mutableUi.asStateFlow()
    private var cache: HolidayCache? = null
    private var observation: Job? = null
```

`cache` si pamatuje poslední data pro kontrolu období. `observation` uchová běžící odběr, aby šel při opakování ukončit. Stav `ui` má stejný význam jako v CV06.

**10b. Sledujte seznam a výběr z repository:**

Nejprve doplňte k importům na začátku souboru:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "imports"} -->
```kotlin
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
```

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
```kotlin
    private fun observe() {
        observation?.cancel()
        observation = viewModelScope.launch {
            try {
                combine(
                    repository.observeHolidays(),
                    repository.observeSelectedHolidayId(),
                ) { data, selected -> data to selected }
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

`combine` počká na první hodnotu obou proudů z repository a pak reaguje na změnu kteréhokoli z nich. `collect` promítne výsledek do stavu obrazovky. `orEmpty()` pro chybějící cache vrátí prázdný seznam. Při novém spuštění odběru předchozí práci zrušíme.

Výraz `coverageWarning = data != null && !data.covers(it.today)` čteme: „cache existuje **a zároveň** nepokrývá požadované období“. `&&` znamená současné splnění obou podmínek a `!` obrací výsledek kontroly `covers`. Pak bude příznak `true` a obrazovka z CV06 zobrazí text „Uložená data nepokrývají celé požadované období. Připojte se a obnovte je.“ Uložené svátky přitom zůstanou dostupné. Pokud cache neexistuje, příznak zůstane `false`; prázdný stav a případnou chybu řeší jiné části UI. Samotné `false` tedy nezaručuje, že máme aktuální data.

Teprve nyní přidejte inicializaci, která odběr spustí při vytvoření ViewModelu:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
```kotlin
    init { observe() }
```

**10c. Přidejte reakci na otevření a změnu dne:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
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

Při otevření zkusíme obnovu. Při změně dne zkontrolujeme, zda uložené období ještě stačí; případně požádáme o nová data.

**10d. Přidejte uložení volby:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
```kotlin
    fun select(id: String) {
        viewModelScope.launch {
            try {
                repository.selectHoliday(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUi.update { it.copy(error = "Výběr svátku se nepodařilo uložit.") }
            }
        }
    }
```

ViewModel předá ID repository, které ho přes `HolidayPreferences` uloží do DataStore. Nové ID se vrátí přes `observeSelectedHolidayId()` a `combine` ho promítne do stavu obrazovky.

**10e. Přidejte obnovu:**

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayViewModel.kt", "op": "inside"} -->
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

`refresh` už nevolá HTTP přímo: požádá repository. Seznam nepřiřazuje, jeho nová hodnota přijde z Room. Při chybě zůstává uložený obsah a přibude zpráva. `loading` označuje první čtení, `refreshing` síťovou obnovu; `finally` ji vždy ukončí.

## 11. Upravte factory v Route

V `ui/holidays/HolidayRoute.kt` nahraďte `initializer { HolidayViewModel(app.holidayApi) }` tímto:

<!-- edit: {"file": "app/src/main/java/cz/utb/ap7mt/counter/ui/holidays/HolidayRoute.kt", "op": "replace", "old": "initializer { HolidayViewModel(app.holidayApi) }"} -->
```kotlin
initializer { HolidayViewModel(app.holidayRepository) }
```

Factory předá ViewModelu repository. Zbytek Route, obrazovka, DTO i API zůstávají stejné. **Kontrola:** sestavte a spusťte aplikaci. Po online načtení se má nově ukazovat čas uložení.

## 12. Ověřte offline provoz

1. Online načtěte seznam a vyberte jiný svátek. Počkejte na uložení.
2. V nastavení Androidu zvolte **Vynutit ukončení**, vypněte síť a spusťte aplikaci ikonou.
3. Seznam a výběr se obnoví z disku. Obnova může hlásit chybu, ale cache nesmí zmizet.
4. Zapněte síť a opakovaně obnovte seznam. Nesmějí přibývat duplicity.

Nově nainstalovaná aplikace offline žádné svátky nemá. Starší cache nemusí pokrývat nové období; proto ukazujeme čas a případné upozornění. Otočení displeje samo o sobě uložení na disk neověří.

Podle [testovacího doplňku CV07](cv07-testy.md) přidejte testy cache a **odstraňte pouze původní `HolidayViewModelTest.kt`** — používá starý konstruktor s API. Ostatní testy zachovejte. Doplněk ověřuje také vrácení transakce po chybě vložení.

V kořeni projektu spusťte:

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Ve Windows použijte `.\gradlew.bat` se stejnými úlohami. Testy Room potřebují emulátor: spusťte také `./gradlew connectedDebugAndroidTest`. Samotné `assembleDebugAndroidTest` ověří jen jejich překlad.

Pokud chybí `HolidayDatabase_Impl`, zkontrolujte KSP, `ksp(libs.room.compiler)` a první chybu sestavení. Pokud po chybě sítě zmizí data, ověřte pořadí stažení → převod → transakce.

Před commitem zkontrolujte `git diff`, včetně vygenerovaného schématu. Neukládejte `local.properties` ani `build`. Dokážete popsat, odkud UI získá data po online načtení a po spuštění offline?

Podrobnosti: [Room](https://developer.android.com/training/data-storage/room), [asynchronní dotazy](https://developer.android.com/training/data-storage/room/async-queries).
