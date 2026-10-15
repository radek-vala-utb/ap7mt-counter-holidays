# CV6 – Odpočet do svátku z REST API

## Cíl a výchozí stav

Výchozí větev: `main` tohoto repozitáře; řešení: `holidays_api`. Potřebujete funkční počítadlo s DataStore. Nyní přidáte třetí tab, HTTP požadavek, převod JSON a načítací/chybové stavy.

```bash
git switch main
git switch -c student/cv06
```

## Seznámení s API

Otevřete [dokumentaci OpenHolidays](https://www.openholidaysapi.org/en/). Endpoint `/PublicHolidays` přijímá `countryIsoCode=CZ`, `languageIsoCode=CS` a `validFrom`/`validTo` jako ISO datum. Název je pole objektů s language a text, nikoliv prostý String. Český jazyk je CS, země CZ.

## Postup

1. Přidejte Retrofit a converter-kotlinx-serialization do katalogu verzí a modulu app. Oprávnění INTERNET patří nad application v manifestu; runtime dialog nepotřebuje.
2. V `data/remote/HolidayApi.kt` definujte suspend GET metodu. Query parametry předávejte přes anotace, URL neskládejte ručně. Klient má timeout a Json ignoruje další pole odpovědi.
3. V `HolidayDto.kt` vytvořte serializovatelné DTO pro svátek i lokalizovaný název. Mapování na model `Holiday` ověří neprázdné ID a datum přes LocalDate.parse.
4. `HolidayViewModel` volá API v viewModelScope a drží HolidayUiState. V první verzi záměrně nepoužívejte repository. Nezapomeňte znovu vyhodit CancellationException.
5. Načítejte od dneška do konce příštího roku. Vyfiltrujte minulé svátky, seřaďte je a zvolte nejbližší, pokud dosavadní výběr není platný.
6. Přidejte `HolidayScreen`: výběr svátku, název, datum, odpočet, tlačítko Obnovit, prázdný výsledek a chybu. V odpočtu použijte ChronoUnit.DAYS.between; dnes znamená nulu.
7. V CounterApp přidejte tab Svátky a HolidayRoute. Route získává jediný HolidayViewModel, sbírá stav s lifecycle a aktualizuje dnešek při návratu do popředí a o půlnoci. Samotná rekompozice nespouští HTTP.
8. Odkazy na zdroj a licenci zobrazte i v aplikaci.

Soubory hledejte pod `app/src/main/java/cz/utb/ap7mt/counter/`, zejména `data/remote`, `ui/holidays` a `CounterApp.kt`. Vysvětlený kód referenčního milníku porovnáte příkazem `git diff main..holidays_api -- app`.

## Ověření

- [ ] Počítadlo i historie stále fungují.
- [ ] Vyberu jiný svátek a odpočet odpovídá jeho datu.
- [ ] Otočení neztratí výběr a nevytváří duplicitní požadavky.
- [ ] Při chybě zůstane starý seznam, pokud existuje, a lze opakovat požadavek.
- [ ] Při prvním načtení bez internetu vidím chybu, ne nekonečný spinner.
- [ ] Testy pokrývají dnešek, konec roku a změnu času.

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
git status
git add app gradle
git commit -m "Pridej odpocet svatku z REST API"
```

Ve Windows použijte `.\gradlew.bat`. Samostatně doplňte test chybného data odpovědi. Bonus: vyhledávání v seznamu svátků.

## Časté problémy

Chyba překladu názvu: name není String, ale seznam. Po ukončení procesu se data ztratí: v této větvi očekávané. Posun o den: pracujte s LocalDate, ne s časovým razítkem. Síť nefunguje: ověřte INTERNET v manifestu a připojení emulátoru.
