# Příkazy
- Kartičky: `python3 karticky/vytvor.py`, potom `python3 karticky/kontrola.py`
- Testy: `gradle testDebugUnitTest` (běží i v GitHub Actions)

# Pravidla
- Zadání je v SPEC.md, při změně rozhodnutí ho upravit.
- Texty v aplikaci česky, neutrální tón.
- Hotovou a otestovanou verzi vydat bez čekání na souhlas (pokyn uživatele z 2026-12-28) a poslat odkaz. Push do main rovnou vydá novou verzi.
- Repozitář je veřejný, klíče a `podpis*` do něj nepatří.
- Po změně `skladby.csv` vždy znovu vytvořit a zkontrolovat PDF.

# Na co pozor
- Spotify u starších skladeb uvádí rok reedice. Rok ověřovat jinde.
- U hledání odkazu pozor na živé a znovu nahrané verze.
- Zakrytí se skrývá až v `MainActivity.handle`, dřív by problikl název.
- Celá obrazovka je ve `Full.kt`. Lišty (na tabletu i panel s aplikacemi) schová jen okno s fokusem, proto stůl nad přehrávačem nemá `FLAG_NOT_FOCUSABLE`, a pod lišty sahá díky `fitInsetsTypes = 0`. Každý nový dialog potřebuje `fullscreen()`. Když se skladba nerozehraje, `Cover.active(false)` přenechá fokus přehrávači a `Player.shy` si to pamatuje.
- S volbou YouTube Premium (`Player.minimize`) se přehrávač po rozehrání minimalizuje: pod stůl se otevře `MainActivity` s doplňkem `UNDER` a nic nedělá, její obsah je pod stolem skrytý. Zpátky ho vrací `Player.front`. Když na pozadí ztichne (systém ho zastaví i po 10 s), vrátí se sám a do změny volby se už neminimalizuje.
- Dotyky rozděluje `BoardView.begin`: hádaná kartička, odkrytá kartička, stůl (`Stage.touch`). Ve scénách jsou jako `uTouch` a `uSlide`, společnou reakci mají v `_prevod.glsl` (`finger`), částice v `_telo.glsl` a kapaliny v `_tok.glsl` (`poke`, `drip`, barvu určuje `PAINT`).
- Světlo palet, předání tahu a vlnky kreslí `_slozeni.glsl` (`lamps`, `pond`) přes celý stůl, plátno v `BoardView` má jen jednoduchou náhradu pro telefon bez grafického čipu (`plain`). Stav posílá `BoardView.shift` v poli `Stage.lamps`. Vlna je elipsa (vodorovně krát 0,62), stejný výpočet má `far` pro nadzvednutí kartiček. Hladinu počítá `_voda.glsl` stálým krokem 270 za sekundu. Uživatel nechce záblesk celé plochy.
- Oslava vítěze: časy raket i fanfáru drží `Fanfare.kt` (seznam `shells`), zvuk `res/raw/fanfara.ogg` z něj a z nahrávek skutečných žesťů (CC0, seznam `zvuk/vzorky.json`) skládá `zvuk/fanfara.py`, po změně dob spustit znovu. Kreslí ji `Fireworks.kt` na plátně `BoardView` nad stolem, proto funguje ve všech vzhledech. Obraz se řídí časem zvuku. Přehrávač se ztiší přes zvukový fokus a po fanfáře pokračuje, při ukončení hry se musí zastavit dřív než fanfára (`hush` v `Cover`).
- V nastavení (`nastaveni`) je uložená rozehraná hra (`hra`, `Table.save`), už zahrané skladby (`hralo`) a vyřazené vadné skladby (`vadne`). Všude je klíčem ID videa, skladba s vyměněným odkazem se proto do hry vrátí sama. Nový stav v `Table` je potřeba přidat i do `save` a `load`.
- V shaderech nedávat příkaz za komentář `//` na stejný řádek. Takto od v18 do v23 nefungoval pohyb obrazu s hudbou.
- Odkaz nemusí skladbu spustit. Po 6 s ticha se zkusí vyhledání (YouTube Music, Spotify). Na telefonu zatím neověřeno.
- Po konci skladby může přehrávač sám pokračovat jinou. Aplikace to nepozná.
- ID videí: název a kanál ověřuje `https://www.youtube.com/oembed?format=json&url=…`. Přednost mají kanály „- Topic“ (studiové nahrávky od vydavatele). Stránky videí YouTube po pár dotazech blokuje.
- Sloupec `refren`: časy jsou z textů s časy na LRCLIB. Většina skladeb začíná v pauze mezi verši před refrénem. Kde pauza nešla určit, je začátek na přání uživatele kolem třetiny skladby (138 skladeb). U 22 z nich není známá délka a začátek je odhad 55 s. Dva začátky určil uživatel (Ezop a brabenec 1:39, Whisky 0:15). Konec verše je odhad podle délky textu. Časy platí pro studiovou nahrávku, video s delším úvodem se může lišit. Odkaz `&t=` umí YouTube a YouTube Music, Spotify hraje od začátku.
- Zvuk čte `Visualizer(0)` v `Glow.kt` (Beat) ve vlastním vlákně, rozbor je v `Spectrum.kt`. Android zesílí každý kousek zvuku naplno (režim `NORMALIZED`). Když je hudba dost hlasitá (průměr z `getMeasurementPeakRms` nad 0,012), čte se proto režimem `AS_PLAYED`, potichu by v něm z osmi bitů nic nezbylo. Sílu jednotlivých kousků z průměru nedopočítávat: měření předbíhá obraz zvuku o zpoždění výstupu a délka kousků se mezi telefony liší. Údery hledá `Drums.kt` v souvislém zvuku, výřezy spojuje `Spectrum.join`. Hodnoty v `Drums` jsou naladěné na skladbách se známými časy bubnů. Čtečka zůstává na výstupu, který byl běžný při jejím otevření, a přehrávač ho může při každé skladbě změnit. Po 0,4 s ticha se proto zavře a otevře znovu, nikdy nesmí běžet dvě najednou. Od 1,2 s ticha pomáhá mikrofon (`AudioRecord`), dokud se výstup neozve. Mikrofon za přehrávačem drží služba `Listening.kt`, spustit ji jde jen z viditelné aplikace. Bez oprávnění k mikrofonu se vizualizace jen klidně vlní. Volba Zkouška zvuku pod Pauzou (`Probe.kt`) ukazuje jen naměřený zvuk bez vlnění a efektů. Testovací skladba (`Tune.kt`) má známé časy úderů a počítá, kolik jich aplikace zachytila.
- Přečtený zvuk čeká v `Beat` o `delay` ms, protože ho telefon předává dřív, než vyjde z reproduktoru. Hodnotu změří testovací skladba po dohrání (`Probe.align`) a uloží ji do nastavení. Úplné ticho se rozboru předává také, `Drums` při něm nesmí zapomínat měřítko, jinak první zvuk po pauze vypadá jako úder všech nástrojů.
- Vizualizace jsou shadery v `app/src/main/assets/sceny`: `_spolecne.glsl` je společný začátek každé scény (zvuk, údery, barvy, pomocné funkce), `_slozeni.glsl` skládá celý stůl. Nová scéna: soubor s funkcí `scene`, položka v `Motif` (`Mood.kt`) s rozsahem švihu, žánry a vzhledy. Kód pro prvek, který na daném místě není vidět, přeskočit, `shock` a `beatAt` procházejí osm úderů, do vnitřní smyčky nepatří. Uživatel chce abstrakci, která bere dech: světlo, hloubku, materiál. Postavy, zvířata, domy ani ploché vzorky ne. Scény, které svítí, skládají barvy `lamp` a převádějí je `film`.
- Reakce na hudbu je společná všem scénám: `Spectrum.pulse` (nástup), `swell` (hlasitost v rozsahu skladby) a `accents` jdou do `_prevod.glsl` a do rychlosti `uMove` v `Stage.listen`, sílu podle švihu určuje `STIR`. Novou scénu neposuzovat ze snímku: změřit, že se obraz při nástupu mění výrazně víc než mezi nástupy.
- Programy scén překládá předem `Shaders.kt` ve vlastním grafickém kontextu a ukládá je do `cacheDir/sceny`. `Stage` je bere přes `Shaders.program`, nic nepřekládat jinde během hry.
- Soubor scény může mít tři části. Řádek `// SVETLO` na začátku znamená, že `scene` vrací světlo bez horní meze, záři počítá `_zare.glsl` a převod na obrazovku `_prevod.glsl`. Za řádkem `// TELO počet [inkoust]` je funkce `spot(i)` pro částice (`_telo.glsl`, `_tecka.glsl`). Za řádkem `// TOK slábnutí víry` jsou funkce `push` a `pour` pro kapalinu (`_tok.glsl`), její barva je v `uDye` a proud v `uFlow`. Pořadí kroků je v `Stage.paint`. Tečky menší než dva body se jen ztlumí, jinak blikají.
- Síla reakce obrazu závisí na povaze skladby: `Spectrum.drive` je 0 u klidného zpěvu a 1 u bicích, `power` je síla posledního úderu. Nástup hlasu nebo struny spadá do pásma basů, ale nemá hloubku a náraz kopáku (`Drums.punch`). Sloupec `svih` v seznamu (1 tichý zpěv až 5 divoká, odhad podle znalosti skladby) vybírá vizualizaci (`Motif.fit`), omezuje `drive` (`Spectrum.temper`) a mění rychlost pohybu. Scény dostávají `uBlow` a `uHits` už zeslabené, novou scénu proto stavět tak, aby velikost úderu `h.y` opravdu používala.
- Barvy a oblouky kartiček jsou v `vytvor.py` i `BoardView.kt`, měnit obojí.

# Nejisté roky
Roky byly 2026-12-28 ověřené vyhledáváním (Discogs, Supraphonline, Wikipedie), ne přímo na stránkách. Sporné:
- Bratříčku, zavírej vrátka: deska 1969, v rádiu už 12/1968.
- Holubí dům: singl 1973, jinde 1972 i 1974.
- Hodinový hotel a Proměny: starší nahrávky o rok dřív, rok odpovídá verzi ve videu.
- Škoda lásky: 1934 je text a název, melodie 1927–29, video je pozdější nahrávka. Po starých zámeckých schodech: 1910, video z filmu 1941. Nebe na zemi: 1936, nahrávka 1952.
- Není nutno: premiéra v kinech 1984, film bývá datovaný 1983. Levandulová: singl 1986, LP 1987. Je po dešti: 1961, jinde 1962.
- Světové: u Billie Jean, Hotel California, Sweet Child o' Mine, La Isla Bonita, Wind of Change, Nothing Else Matters, In the End a Back to Black platí rok alba, singl vyšel o rok později.
- Pramínek vlasů, Hej, páni konšelé, Discopříběh, Za všechno může čas, Traktor, Má jí motorovou, Báječná ženská, Lásko, voníš deštěm, Proklínám, Ještě že tě, lásko, mám, Dvě malá křídla tu nejsou, Andělé (ATMO Music): jediný zdroj nebo rozdíl o rok.
- Skladby 511 až 1010 (2026-12-29, číslo 649 je vyřazené a zůstává volné): roky světových jsou porovnané s články na anglické Wikipedii, 14 z nich článek nemá. Platí rok alba, když vyšlo dřív než singl (Wonderful Tonight, Don't Stop Me Now, Ironic, Don't Speak, Toxic, You're Beautiful, Halo). Dobrák od kosti: album 2002, v rádiích 2003. Whisky, to je moje gusto a Rekviem jsou původní nahrávky z neoficiálních kanálů.
- Filmové a seriálové písně mají rok premiéry (Lásko má, já stůňu; Když máš v chalupě orchestrion; Severní vítr).

# Stav a další krok (2026-12-29)
- Vydaná je v30. Trvalý podpis je od v2, jen přes v1 aktualizovat nejde.
- Hotové: 349 českých a 660 světových skladeb, dvě sady černých kartiček s odkazem na YouTube, výběr podle původu, dekád a žánru, hra na zařízení pro 1 až 8 hráčů a s tištěnými kartami (`MainActivity.kt` stránky úvod, nastavení a nápověda, `Menu.kt` jejich prvky a značky, `Table.kt` pravidla, `BoardView.kt` stůl a přetahování, `Glow.kt` čtení zvuku a sklo, `Spectrum.kt` rozbor zvuku, `Mood.kt` vzhledy stolu a vizualizace podle švihu a žánru, `Stage.kt` jejich vykreslení grafickým čipem). Nic se zatím netisklo.
1. Na telefonu ověřit: zda se skladba v YouTube Music spustí sama, zakrytí, výběr v nastavení, přetahování kartiček, zda vizualizace reagují na skutečnou hudbu, zda úsek začne od refrénu, koš, žetony (cena jen když skladba opravdu hrála), plynulost na tabletu, vyrovnání hlasitosti, čtečku na vytištěném archu.
2. Vytisknout všechny archy.
