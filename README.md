# AP7MT – CounterApp a odpočet do svátku

Druhý výukový repozitář navazuje na hotové počítadlo. Obsahuje dvě navazující cvičení:

| Cvičení | Výchozí větev | Referenční výsledek |
| --- | --- | --- |
| [CV6: REST API](docs/cv06-holidays-api.md) | `main` | `holidays_api` |
| [CV7: Repository a Room](docs/cv07-holidays-room.md) | `holidays_api` | `holidays_repository_room` |

`main` obsahuje převzaté počítadlo bez záložky Svátky. Původ základu je v [ORIGIN.md](ORIGIN.md). Starší návody CV1–CV5 odkazují na větve prvního repozitáře `ap7mt-counter`.

Ve větvi `holidays_api` ViewModel volá API přímo. Ve větvi `holidays_repository_room` čte UI výhradně Room přes repository, REST aktualizuje lokální cache. Počítadlo a jeho historie zůstávají v DataStore; výběr svátku se v poslední větvi také ukládá jako preference. Bez předchozího úspěšného načtení nelze svátky zobrazit offline.

## Prostředí a spuštění

Android Studio podporující AGP 9.4.1, Android SDK 37, JDK 25 (Embedded JDK v Android Studiu), emulátor nebo zařízení s Androidem 8/API 26 a vyšším. Gradle 9.6.0 se stáhne přes přiložený Wrapper. Verze knihoven jsou v `gradle/libs.versions.toml`. AGP používá vestavěný Kotlin.

1. Otevřete kořen projektu v Android Studiu a nechte proběhnout Gradle Sync.
2. SDK Managerem nainstalujte požadovanou platformu, v nastavení Gradle zvolte Embedded JDK.
3. Vyberte výchozí větev cvičení a založte vlastní větev, například:

```bash
git switch main
git switch -c student/holidays
```

4. V Device Manageru spusťte emulátor, vyberte konfiguraci `app` a Run.

Android Studio vytvoří neversionovaný `local.properties` s cestou k SDK. Do repozitáře jej nepřidávejte. Pro terminál nastavte `JAVA_HOME` na JDK; macOS s výchozí instalací Android Studia:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Windows PowerShell, po nastavení JDK a SDK:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

Instrumentační testy se spouštějí s připojeným emulátorem příkazem `./gradlew connectedDebugAndroidTest` (Windows `.\gradlew.bat connectedDebugAndroidTest`).


## Zdroj dat

[OpenHolidays API](https://www.openholidaysapi.org/en/) – veřejné svátky České republiky, české názvy, období od dneška do konce příštího roku. Nejde o jmeniny. Data poskytuje OpenHolidays pod [licencí ODbL a uvedenými podmínkami](https://www.openholidaysapi.org/en/faq/). Zdroj a licence jsou dostupné i na obrazovce aplikace.

Datum svátku je kalendářní den. Odpočet používá LocalDate, nikoliv dělení milisekund délkou 24 hodin. Při změně roku se načte nové období.

## Ověření

`./gradlew assembleDebug testDebugUnitTest lintDebug` sestaví aplikaci a provede lokální kontroly. `./gradlew connectedDebugAndroidTest` ověří Compose a Room na emulátoru. Testy používají připravené odpovědi; nejsou závislé na veřejném API. Síťové načítání navíc vyzkoušejte ručně online a po vypnutí Wi-Fi i mobilních dat.

- [Room](https://developer.android.com/training/data-storage/room)
- [Datová vrstva](https://developer.android.com/topic/architecture/data-layer)

## Výsledek ověření

Podrobný záznam testů a omezení: [OVERENI.md](OVERENI.md).
