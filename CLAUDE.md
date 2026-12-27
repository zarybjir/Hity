# Příkazy
- Kartičky: `python3 karticky/vytvor.py`, potom `python3 karticky/kontrola.py`
- Testy: `gradle testDebugUnitTest` (běží i v GitHub Actions)

# Pravidla
- Zadání je v SPEC.md, při změně rozhodnutí ho upravit.
- Texty v aplikaci česky, neutrální tón.
- Commit a push jen na pokyn. Push do main rovnou vydá novou verzi.
- Repozitář je veřejný, klíče a `podpis*` do něj nepatří.
- Po změně `skladby.csv` vždy znovu vytvořit a zkontrolovat PDF.

# Na co pozor
- Spotify u starších skladeb uvádí rok reedice. Rok ověřovat jinde.
- U hledání odkazu pozor na živé a znovu nahrané verze.
- Zakrytí se skrývá až v `MainActivity.handle`, dřív by problikl název.
- Odkaz `spotify:track` nemusí skladbu spustit. Po 4 s ticha se zkusí vyhledání. Na telefonu zatím neověřeno.

# Nejisté roky
- Holubí dům: 1972 podle Novinek a Wikipedie, 1974 podle Radia Praha.
- Bez dohledaného zdroje: Bratříčku, zavírej vrátka; Stříhali dohola malého chlapečka; Pohoda; Proměny; Voda živá; Cesta; Magdaléna; My Sister's Crown.

# Stav a další krok (2026-12-27)
- Kartičky jsou hotové a zkontrolované, zatím nevytištěné.
- Kód aplikace nebyl nikdy sestavený. První commit má `[skip ci]`, žádné APK tedy nevzniklo.
1. Se souhlasem spustit workflow Build APK (vydá i první verzi) a opravit případné chyby sestavení.
2. Na telefonu ověřit: čtečku kódů, zakrytí, zda se skladba spustí sama, návrat tlačítkem Další kartička.
3. Trvalý podpis APK (README.md, Podpis), jinak každá aktualizace vyžaduje odinstalování.
4. Před tiskem ověřit nejisté roky.
