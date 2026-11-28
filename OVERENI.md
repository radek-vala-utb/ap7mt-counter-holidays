# Ověření implementace – 15. 10. 2026

Ověřený zdrojový commit: `936910cfccc1aa51de6e384eddce8fe1e62a6cf5`, větev `holidays_repository_room`.

Prostředí: JDK 25 z Android Studia, Gradle Wrapper 9.6.0, SDK 37. Instrumentační testy: emulátor Pixel 8, Android 17/API 37.

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest
```

Výsledek: **BUILD SUCCESSFUL**, 8 lokálních testů a 4 instrumentačních testů, bez selhání. Lint nemá chyby; upozorňuje na dostupné novější závislosti, chybějící vlastní ikonu a konfiguraci záloh. Verze výukového základu nebyly automaticky aktualizovány.

Stejnou sadou příkazů prošly i `main` a `holidays_api`. Jednoduchá API větev navíc testuje ViewModel s řízenou odpovědí a výpadkem sítě.

Pokryté chování: kalendářní odpočet včetně změny času a přelomu roku, český název, fallback výběru, uložení a znovuotevření Room, výpadek API, poškozené datum, prázdná úspěšná odpověď, opakovaný refresh bez duplicit, rollback celé transakce a Compose výběr svátku. Součástí jsou také testy převzatého počítadla.

## Omezení ruční síťové kontroly

Veřejné OpenHolidays API z hostitelského počítače úspěšně vrátilo 19 českých svátků pro období 2026-10-15 až 2027-12-31. V emulátoru selhává DNS: `UnknownHostException: Unable to resolve host "openholidaysapi.org"`; stejné selhání potvrzuje `adb shell ping`. Aplikace zobrazuje chybu a nabízí obnovu.

Úspěšné živé načtení ze sítě přímo v emulátoru proto není ověřeno. Po obnovení síťového/DNS připojení emulátoru otevřete Svátky → Obnovit, zvolte jiný svátek a znovu spusťte aplikaci. Automatické testy používají řízené API a jejich výsledek nezávisí na této síťové překážce.

## Doplnění síťové diagnostiky – 27. 11. 2026

DNS v připojeném emulátoru fungovalo a aplikace měla udělené oprávnění INTERNET. Jednorázový instrumentační test přímo nad API klientem nainstalované aplikace zjistil `retrofit2.HttpException: HTTP 418`; tělo odpovědi bylo prázdné. Dřívější problém DNS tedy nebyl příčinou tohoto selhání.

Porovnání stejné URL z počítače potvrdilo odmítání User-Agent `okhttp/4.12.0` (HTTP 418), zatímco vlastní identifikace `AP7MT-Counter/1.0 (Android; educational project)` dostala HTTP 200 a 17 položek pro 2026-11-27 až 2027-12-31. Proto byla identifikace doplněna anotací `@Headers` k metodě Retrofit. Diagnostický test byl následně z emulátoru odstraněn; nainstalovaná aplikace ani její data se nepřepisovaly.
