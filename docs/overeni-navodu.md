# Ověření návodů

## Oprava User-Agent v API klientu – 27. 11. 2026

CV06 přidává před prvním použitím import `retrofit2.http.Headers` a anotaci s vlastní identifikací aplikace. CV07 obsahuje stejnou opravu pro studenty začínající ze starší větve `holidays_api`; už existující import ani anotace se nevkládají podruhé. Doplněna je diagnostika původní výjimky v Logcat a vysvětlení rozdílu HTTP 418 oproti chybě DNS. Referenční `HolidayApi.kt` používá stejnou hlavičku jako návod.

Oba projekty byly znovu zrekonstruovány podle návodů a prošly `assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest`: CV06 má 9 a CV07 8 úspěšných lokálních testů. Instrumentační testy byly při této změně pouze přeloženy. Živá síťová diagnostika před touto opravou je samostatně zaznamenána v [OVERENI.md](../OVERENI.md); nepotvrzuje spuštění opraveného APK v emulátoru.

## Revize CV06 a CV07 pro začátečníky – 27. 11. 2026

CV06 i CV07 nyní začínají kostrou a postupně přidávají vlastnosti, metody a části Compose obrazovky. Importy jsou rozepsané a doplňují se až u prvního použití. CV06 mění jen potřebné řádky konfigurace, Application a záložek; delší testovací výpisy jsou v [doplňku CV06](cv06-testy.md). CV07 podrobněji vysvětluje vztah tabulek, transakci, Flow a obsluhu chyb. Chování aplikace, výukové větve a Preferences DataStore se neměnily.

Oba projekty byly znovu sestaveny z výchozích větví podle všech kroků návodu včetně testovacích doplňků. Kontrola porovnala výsledný kód a konfiguraci s referenčními milníky; připouští pouze formátování, rozepsané importy a jiné umístění stejných lazy vlastností či deklarace init. V CV07 bylo ověřeno také vygenerované schéma Room.

| Návod | Výchozí větev → výsledek | Pokryté změny milníku | Lokální testy | Sestavení, lint a překlad testů pro zařízení |
| --- | --- | --- | --- | --- |
| CV06 | `main` → `holidays_api` | 13 souborů | 9 úspěšných | Úspěšné |
| CV07 | `holidays_api` → `holidays_repository_room` | 14 souborů + generované schéma | 8 úspěšných | Úspěšné |

Příkaz: `./gradlew assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest`. Oba projekty skončily `BUILD SUCCESSFUL` s JDK 25, Gradlem 9.6.0 a SDK 37. Lint nemá chyby, ponechává upozornění původního projektu. Testy na zařízení ani živé online/offline scénáře nebyly při této revizi spuštěny; instrumentační testy byly pouze přeloženy. Níže jsou historické záznamy starších úprav.

## Aktualizace přiloženého CV5 – 27. 11. 2026

Přiložené CV5 a jeho testovací doplněk byly sjednoceny s prvním repozitářem: používají typovaný DataStore s JSON serializérem. Rekonstrukce v prvním repozitáři prošla sestavením, 7 lokálními testy, lintem a překladem testů pro zařízení. CV5 se realizuje pouze v prvním repozitáři; aplikační kód tohoto druhého repozitáře a postup CV7 se při této změně neměnily.

## Úprava pro samostatné studium – 27. 11. 2026

Návody CV5 a CV7 jsou rozdělené na menší kroky. Dlouhé třídy se skládají z kostry a metod; konfigurace se doplňuje do existujících souborů. Kompletní automatické testy jsou v doplňcích [CV5](https://github.com/radek-vala-utb/ap7mt-counter-holidays/blob/holidays_repository_room/docs/cv05-testy.md) a [CV7](cv07-testy.md). Předchozí záznam níže popisuje starší podobu dokumentace s celými soubory.

Z výchozích větví byly v dočasných složkách znovu složeny oba projekty podle nových návodů včetně doplňků. Kontrola zahrnula kostry, vložení metod, dílčí změny konfigurace, úpravu obrazovky/factory a náhradu starých testů. Výsledky odpovídají referenčním větvím (bez ohledu na bílé znaky a pořadí importů či položek závislostí).

| Návod | Pokryté změněné soubory milníku | Lokální testy | Sestavení, lint a překlad testů pro zařízení |
| --- | --- | --- | --- |
| CV5 | 13 | 5 úspěšných | Úspěšné |
| CV7 | 15 včetně generovaného Room schématu | 8 úspěšných | Úspěšné |

Použitý příkaz v obou rekonstruovaných projektech:

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest
```

JDK 25 z Android Studia, Gradle Wrapper 9.6.0 a Android SDK 37. Chybějící závislosti bylo nutné stáhnout; následně oba běhy skončily `BUILD SUCCESSFUL`. Lint nemá chyby, ponechává upozornění původního projektu. Testy na zařízení ani ruční offline scénáře nebyly při této úpravě znovu spuštěny; `assembleDebugAndroidTest` ověřuje pouze jejich překlad. Aplikační kód se neměnil.

## Předchozí ověření – 16. 10. 2026

Datum: 16. 10. 2026.

Pro každý návod byl vytvořen dočasný projekt z jeho výchozí Git větve. Do něj byly vloženy kompletní soubory z bloků kódu v návodu a odstraněny testy, které návod výslovně nahrazuje. Kontrola ověřila, že návod obsahuje všechny změněné zdrojové a konfigurační soubory příslušného milníku, nikoliv jen vybrané ukázky. Export Room schématu byl ponechán generátoru.

| Cvičení | Kompletní soubory v návodu | Lokální testy | Sestavení, testy a lint |
| --- | --- | --- | --- |
| CV6 | 13 | 9 | Úspěšné |
| CV7 | 13 | 8 | Úspěšné |

Ověřovací příkaz:

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Pro CV5 a CV7 se navíc spustilo `assembleDebugAndroidTest`, které ověřilo překlad instrumentačních testů. Při této úpravě dokumentace nebyly testy znovu spuštěny na zařízení; jejich předchozí běh byl zaznamenán u implementace. Všechny nové příklady odpovídají již existujícím referenčním souborům, rozdíl může být jen v koncových mezerách.

Ověřovací prostředí: Gradle Wrapper 9.6.0, JDK 25 z Android Studia, SDK 37. Lint skončil bez chyb; ponechává stávající upozornění referenčního projektu, například na novější závislosti. Aplikační kód se při rozšíření návodů neměnil.

Obdobným postupem byly dříve ověřeny všechny postupné ukázky CV1. Kopie CV1–CV5 ve druhém repozitáři jsou opatřené upozorněním, že jejich realizace patří do prvního repozitáře.
