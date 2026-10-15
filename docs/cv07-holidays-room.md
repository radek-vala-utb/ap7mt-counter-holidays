# CV7 – Repository pattern a Room

## Cíl a výchozí stav

Navazujete na `holidays_api`; hotové řešení je `holidays_repository_room`. Vzhled záložky zachováte, datovou logiku přesunete do repository a přidáte lokální databázi.

```bash
git switch holidays_api
git switch -c student/cv07
```

## Postup

1. Přidejte Room runtime, compiler přes KSP a Room Gradle plugin. Nastavte adresář schémat a verzi databáze 1. Generované schéma commitněte, obsah build ne.
2. `HolidayEntity` obsahuje ID, název a datum jako ISO řetězec. Metadata cache obsahují pokryté období a čas načtení. Díky nim rozlišíte prázdný úspěšný výsledek od žádné cache.
3. V `HolidayDao` definujte pozorování celé cache jako Flow a transakční nahrazení záznamů i metadat. Při obnově odstraňte i položky, které API již nevrací. Pouhé INSERT bez mazání by je ponechalo v historii cache.
4. `HolidayDatabase` vytvořte jednou v aplikaci. Databázi neotvírejte v Composable a nepovolujte main-thread queries.
5. Rozhraní HolidayRepository má observeHolidays a refresh. DefaultHolidayRepository stáhne a převede odpověď před zahájením databázové transakce. Chyba sítě nesmí smazat cache.
6. ViewModel dostane repository přes factory a pozoruje pouze lokální data. Obnova pouze aktualizuje databázi; UI si neudržuje druhou kopii API výsledku. Mutex brání souběžné obnově.
7. Výběr ID ukládejte přes HolidayPreferences do existujícího DataStore. Při načítání počkejte na preference i databázi, potom vyřešte neplatný či minulý výběr.
8. UI ukáže čas poslední aktualizace a upozornění při selhání obnovy. Pokud cache nepokrývá požadované období, uživatel uvidí její omezení.

Tok změny: Obnovit → ViewModel → repository → API → převod → Room transakce → Flow → ViewModel → Compose. Počítadlo zůstává ve svém DataStore; Room v tomto cvičení obsahuje svátky.

## Ověření

- [ ] První spuštění offline zobrazí chybu bez vymyšlených dat.
- [ ] Online načtení a další spuštění offline zobrazí uložené svátky.
- [ ] Výběr přetrvá nové spuštění; minulé ID se nahradí nejbližším svátkem.
- [ ] Opakované načtení nevytvoří duplicity.
- [ ] Chyba API či neplatné datum nezničí cache.
- [ ] Úspěšná prázdná odpověď odstraní stará data, metadata zůstanou.
- [ ] Test transakce i repository běží nad skutečnou dočasnou Room databází a náhradním API.

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew connectedDebugAndroidTest
git status
git add app gradle build.gradle.kts
git commit -m "Oddel repository a uloz svatky do Room"
```

Ve Windows použijte `.\gradlew.bat`. Instrumentační testy potřebují spuštěný emulátor. Srovnání: `git diff holidays_api..holidays_repository_room -- app`.

## Samostatná práce a problémy

Doplňte test změny názvu existujícího svátku. Bonus: migrace schématu při přidání další země (pak upravte i identitu cache). Nezapínejte destruktivní migraci jako náhradu vysvětlení změny schématu.

Chybí implementace databáze: ověřte KSP a room-compiler. UI se neaktualizuje: sbírejte DAO Flow přes ViewModel s collectAsStateWithLifecycle. Offline nejsou data: nejprve musí úspěšně proběhnout načtení online. Výběr se resetuje: nevyhodnocujte jej nad dočasně prázdným seznamem při inicializaci.

[Dokumentace Room](https://developer.android.com/training/data-storage/room) · [Datová vrstva Android](https://developer.android.com/topic/architecture/data-layer)
