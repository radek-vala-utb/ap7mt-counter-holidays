# AP7MT – CounterApp a odpočet do svátku

Druhý výukový repozitář navazuje na hotové počítadlo. Přidává záložku Svátky s REST API a následně lokální databází. Návody obsahují postup, vysvětlení a kontrolní scénáře. Třídy a obrazovky v CV06 a CV07 skládáme po menších částech; podrobné testy mají vlastní doplňky.

## Naklonování a návaznost

```bash
git clone https://github.com/radek-vala-utb/ap7mt-counter-holidays.git
cd ap7mt-counter-holidays
git switch main
git switch -c student/cv06
```

Příkazy fungují i ve Windows PowerShellu. Pokud už repozitář máte, otevřete jeho existující složku. Nezakládejte tento projekt uvnitř prvního repozitáře.

`main` obsahuje převzaté počítadlo s historií a DataStore, zatím bez záložky Svátky. Původ kódu je v [ORIGIN.md](ORIGIN.md). Druhá aplikace má vlastní applicationId `cz.utb.ap7mt.counter.holidays`; lze ji instalovat vedle původní a její data jsou oddělená. Historie z první aplikace se automaticky nepřenese.

Odkazy na návody a testovací doplňky vedou na aktuální materiály ve větvi `holidays_repository_room`, takže fungují stejně po přepnutí na kteroukoli výukovou větev.

## Přehled cvičení

| Návod | Výchozí větev | Referenční řešení | Co přibude |
| --- | --- | --- | --- |
| [CV6 – REST API](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv06-holidays-api.md) | `main` | `holidays_api` | Načtení svátků, výběr, odpočet, stavy načítání a chyby. |
| [CV7 – Repository a Room](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv07-holidays-room.md) | `holidays_api` | `holidays_repository_room` | Cache v databázi a uchování výběru. |

V `holidays_api` ViewModel volá API přímo. V `holidays_repository_room` repository obnovuje data do Room a UI je získává z databáze. Historie počítadla nadále zůstává v DataStore; Room obsahuje svátky. Vybrané ID svátku se v poslední větvi ukládá jako drobná preference do DataStore.

### Předchozí cvičení

Následující návody jsou přiložené pro kontext, ale jejich výchozí a cílové větve patří do [prvního repozitáře ak7mt-first-counter](https://github.com/radek-vala-utb/ak7mt-first-counter). V tomto repozitáři je nezakládejte z jeho main, který už obsahuje pokročilé počítadlo.

- [CV1 – Compose a stav](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv01-first-counter.md)
- [CV2 – ViewModel](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv02-viewmodel.md)
- [CV3 – Historie](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv03-history.md)
- [CV4 – Záložky](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv04-tabs.md)
- [CV5 – DataStore](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv05-datastore.md)

## Jak číst návody a pracovat s kódem

Návody uvádějí výchozí a výslednou větev, postup a kontrolu. V CV06 a CV07 začínáme kostrou a postupně doplňujeme vlastnosti, metody nebo části obrazovky. U každého bloku je uvedeno, kam patří; importy přidáváme před jejich prvním použitím. Nahrazení jednoho řádku není pokyn k přepsání celého souboru. Nevytvářejte druhou definici stejné třídy nebo funkce.

Výchozí větev obsahuje stav před cvičením, cílová referenční větev hotové řešení. Pro vlastní práci si založte `student/...`. Pokud pokračujete ve svém funkčním řešení, další větev založte z něj. Přepnutí na referenční větev je alternativa, když potřebujete známý výchozí bod.

Před přepínáním vždy spusťte `git status`. Rozpracované změny nejprve dokončete a commitněte. Existující studentskou větev otevřete přes `git switch student/...`; `-c` použijte pouze při jejím prvním vytvoření.

## Prostředí a spuštění

Projekt používá **AGP 9.4.1, Gradle 9.6.0, Android SDK 37 a JDK 25**. Verze knihoven jsou zapsané v `gradle/libs.versions.toml`; pro cvičení je neměňte podle náhodného staršího návodu. AGP používá vestavěnou podporu Kotlinu. Aplikace potřebuje Android 8/API 26 nebo novější.

1. Nainstalujte Git a Android Studio podporující uvedený AGP.
2. V Android Studiu zvolte **Open** a otevřete kořen naklonované složky, kde leží `settings.gradle.kts`. Neotvírejte pouze `app`.
3. V **SDK Manageru** nainstalujte požadovanou platformu Android SDK 37 a doporučené nástroje, pokud chybějí.
4. V nastavení projektu pro Gradle vyberte **Gradle JDK** odpovídající JDK 25. Zde byl projekt ověřen s Embedded JDK dodaným Android Studiem; verzi zkontrolujte, pokud máte jinou instalaci.
5. Počkejte na **Gradle Sync**. Při prvním spuštění je potřeba připojení pro stažení Wrapperu a závislostí.
6. V **Device Manageru** vytvořte a spusťte emulátor, případně připojte vlastní testovací zařízení s povoleným USB debugging. Pro shodu s ověřeným prostředím lze použít Pixel 8 / API 37.
7. Na horní liště vyberte konfiguraci **app**, cílové zařízení a **Run**. Android Studio aplikaci sestaví, nainstaluje a otevře.

Android Studio vytvoří místní `local.properties` s cestou k SDK. Tento soubor, adresáře `build`, `.gradle` a osobní nastavení IDE nejsou určeny ke sdílení. V repozitáři je pro ně připravený `.gitignore`.

## Orientace v souborech

```text
README.md                         rozcestník a spuštění
app/build.gradle.kts              konfigurace Android modulu a jeho závislosti
app/src/main/AndroidManifest.xml  registrace aplikace, aktivity a oprávnění
app/src/main/java/                Kotlin kód aplikace
app/src/main/res/                 Android zdroje
app/src/test/                     lokální testy na počítači
app/src/androidTest/              testy vyžadující Android zařízení nebo emulátor
docs/                            návody jednotlivých cvičení
gradle/libs.versions.toml         katalog verzí a aliasů knihoven
gradlew, gradlew.bat              spouštění přiloženého Gradle Wrapperu
```

Kotlin balíček aplikace je `cz.utb.ap7mt.counter`. V některých větvích je kód přímo v něm, v dalších přibývají podbalíčky. Ne všechny soubory uvedené v pozdějším návodu existují už na `main`; vznikají právě během cvičení.

## Sestavení a testy v terminálu

Otevřete terminál v kořeni repozitáře. Používejte přiložený Wrapper, ne libovolnou globální instalaci Gradle.

macOS s výchozí instalací Android Studia:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Linux nebo jiná instalace: nastavte `JAVA_HOME` na svou JDK 25 a použijte stejný příkaz `./gradlew`. Na Windows PowerShellu nastavte `JAVA_HOME` na skutečnou složku JDK a spusťte:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

| Úloha | Co ověřuje | Potřebuje emulátor? |
| --- | --- | --- |
| `assembleDebug` | Překlad a sestavení debug aplikace. | Ne |
| `testDebugUnitTest` | Lokální testy pravidel a pomocných tříd. | Ne |
| `lintDebug` | Statickou analýzu Android projektu. | Ne |
| `connectedDebugAndroidTest` | Instrumentační testy UI a případně databáze. | Ano |

Očekávaný konec je `BUILD SUCCESSFUL`. V časných větvích nemusí ještě být vlastní testy; `NO-SOURCE` není potvrzení otestování uživatelského chování. Proto má každý návod také ruční scénáře.

Pokud dané cvičení obsahuje instrumentační testy, se spuštěným emulátorem použijte:

```bash
./gradlew connectedDebugAndroidTest
```

Ve Windows použijte `.\gradlew.bat connectedDebugAndroidTest`. Lokální report najdete v `app/build/reports/tests/testDebugUnitTest/index.html`; lint v `app/build/reports/lint-results-debug.html`. Debug APK vzniká v `app/build/outputs/apk/debug/app-debug.apk`.

## Uložení práce a porovnání

Po dokončení kroku zkontrolujte `git diff`, přidejte pouze soubory popsané v návodu a vytvořte commit. Nepřidávejte soubory s místními cestami nebo build výstupy. Samostatné úkoly ukládejte odděleně, aby základní řešení šlo snadno rozpoznat.

Pokud Git při commitu nezná vaše jméno nebo e-mail, nastavte je pro tento repozitář pomocí `git config user.name` a `git config user.email` se svými skutečnými údaji. Nezadávejte do příkazů heslo ani přístupový token.

## Časté potíže při spuštění

| Problém | Co zkontrolovat |
| --- | --- |
| Projekt se neotevře jako Android projekt | Otevřete složku se settings.gradle.kts, nikoliv jen app/src. |
| Gradle hlásí chybějící nebo nepodporovanou Javu | Gradle JDK v IDE a JAVA_HOME v terminálu jsou dvě oddělená nastavení; obě musí ukazovat na vhodné JDK. |
| SDK location not found | Nainstalujte SDK a nechte IDE vytvořit místní local.properties. Nekopírujte cestu ze spolužákova počítače. |
| Unresolved reference po přidání knihovny | Proveďte Gradle Sync a zkontrolujte import i modulovou závislost. |
| Git nezná výukovou větev | Ověřte správný repozitář a spusťte git fetch origin. |
| Přepnutí větve blokují změny | Zkontrolujte git status a svou práci uložte do commitu. |
| Testy zařízení hlásí no connected devices | Spusťte emulátor a ověřte, že je vidět v Android Studiu. |

## Zdroj dat a síť

Používáme [OpenHolidays API](https://www.openholidaysapi.org/en/) pro veřejné svátky České republiky, nikoliv jmeniny. Požadujeme české názvy a období od dneška do konce příštího roku. Zdroj a [licenční informace ODbL](https://www.openholidaysapi.org/en/faq/) jsou uvedeny také přímo v aplikaci.

V API větvi jsou svátky pouze v paměti. Room větev je umí zobrazit offline až po předchozím úspěšném načtení. Cache nemusí pokrývat nové období navždy, proto obrazovka ukazuje čas aktualizace a případné omezení.

Při potížích rozlišujte chybu DNS (`UnknownHostException`) a odmítnutý HTTP požadavek. Při ověření 27. 11. 2026 DNS v emulátoru fungovalo, ale server pro výchozí User-Agent `okhttp/4.12.0` vracel HTTP 418. Proto v CV06 přidáváme `@Headers` s vlastní identifikací `AP7MT-Counter/1.0 (Android; educational project)`; stejný požadavek s touto hlavičkou z počítače vrátil HTTP 200 a 17 svátků. Postup a diagnostika přes Logcat jsou v [CV06](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv06-holidays-api.md). Testy s řízenými odpověďmi samy dostupnost veřejného API neověřují.

Porovnání dvou milníků:

```bash
git diff origin/holidays_api..origin/holidays_repository_room -- app gradle
```

## Dokumentace

- [OpenHolidays API](https://www.openholidaysapi.org/en/)
- [Room](https://developer.android.com/training/data-storage/room)
- [Datová vrstva Android](https://developer.android.com/topic/architecture/data-layer)

## Samostatné studium

Postupujte po očíslovaných krocích a zastavujte se u průběžných kontrol. Nejdříve zprovozněte ukládání, potom otevřete doplněk s automatickými testy:

- [CV5 – DataStore: postup](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv05-datastore.md) · [testy](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv05-testy.md)
- [CV6 – REST API: postup](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv06-holidays-api.md) · [testy](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv06-testy.md)
- [CV7 – Room: postup](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv07-holidays-room.md) · [testy](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv07-testy.md)

CV5 patří do prvního repozitáře. Room v CV7 ukládá svátky; historie počítadla zůstává v DataStore.

## Ověření návodů

Kód vložený do návodů byl ověřen rekonstrukcí projektů z jednotlivých kroků. Výsledky: [ověření návodů CV2–CV7](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/overeni-navodu.md).

Záznam předchozího ověření aplikace: [OVERENI.md](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/OVERENI.md).
