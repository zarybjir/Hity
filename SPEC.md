# Hity

## Účel
Společenská hra pro partu přátel: podle ukázky zařadit českou nebo světovou skladbu do časové osy podle roku vydání. Vlastní obdoba her s hudební časovou osou.

## Prostředí
- Tištěné kartičky A4 oboustranně, 65 × 65 mm s ostrými rohy, 12 na arch. Kolem kódu jsou barevné oblouky, v rozích označení sady a číslo.
- Android 9 a novější, nativní Kotlin. V telefonu YouTube Music, YouTube nebo Spotify (v tomto pořadí), počítat s Premium.
- QR kód je běžný odkaz `https://youtu.be/…`, bílý na černém pozadí. Kartička funguje i bez aplikace, pokud čtečka v telefonu umí obrácené kódy.

## Data
`app/src/main/assets/skladby.csv` (rok; interpret; název; ID videa na YouTube; ID na Spotify, nepovinné; původ; styly; číslo kartičky; začátek úseku v sekundách) je jediný zdroj pro aplikaci i kartičky. Ukládá se jen volba odhalení a výběr skladeb, nic se neodesílá.

## První verze
- 349 českých skladeb z let 1910 až 2026 (30 listů) a 660 světových z let 1939 až 2025 (55 listů). Od 60. let 46 až 51 českých na dekádu, od roku 2020 je jich 39, starších 22. Světových 73 až 120 na dekádu od 60. do 10. let.
- Výběr skladeb pro hru na zařízení: původ, dekády, žánr a nálada. Prázdná skupina neomezuje, skupiny se kombinují.
- Úvod nabízí dva stejně vypadající režimy: Hrát na zařízení a Hrát s kartami. Nastavení a nápověda jsou samostatné stránky.
- Hra na zařízení pro 1 až 8 hráčů u jednoho telefonu nebo tabletu: střídání tahů, vlastní časová osa, skrytá kartička se vkládá přetažením a ostatní jí dělají místo. Po umístění se otočí, špatná se odloží. Vyhrává první osa s deseti kartičkami, při dobraném balíčku nejdelší.
- Nastavení → Vzhled i Pauza → Vzhled nabízejí Hity Original (výchozí), Retro Vinyl, Neon Party a Premium Minimal. Náhodný vzhled vybírá při začátku hry, nikoli při další skladbě. Volba se ukládá. Přepnutí během pauzy zachovává rozehranou hru. Motivy sdílejí pravidla, značky hráčů a vizualizace. Rub neprozrazuje rok.
- Vzhled hry na zařízení (Hity Original): stůl jako tlustá skleněná deska s broušenou hranou a odlesky, palety z kouřového skla, menu je tmavé. Pod sklem běží vizualizace podle švihu a žánru skladby, kreslí ji grafický čip. Je jich 28 a jsou abstraktní. Nových 21 stojí na světle s velkým rozsahem jasu a filmovou září, na částicích (až 110 tisíc) s hloubkou ostrosti a na simulaci kapaliny: zrcadlená krajina ze světelných nití, vír, kaňon ekvalizérů, světelná vlákna, galaxie, černá díra, zlato v popraskaném kameni, duny z bodů, chapadla z perel, planeta s prstencem, inkoust na papíře, srážka kouřů, noty v inkoustu, stuhy nad vodou, svatozář, turbína, hranol, flitry, nadsvětelný tunel, výbuch a cákance barvy. Ze starších zůstala mlhovina, mýdlová blána, porcelánové vlny, česané proudy, zvukové obrazce, koróna a drahokam. Tichá skladba má klidné scény, divoká ty, které reagují rázně. Každá skladba má na výběr aspoň tři a střídají se. S motivem se mění celý stůl: papír, tisk, tuš, pastel, retro, zlato, zemité tóny, neon jen u některých tanečních. Motiv ani barvy nesmějí prozradit rok. Vypnout ji jde v nastavení i v nabídce pod Pauzou, zůstane jen barva stolu. Vizualizace nezasahuje do palet karet: je nad paletou, ve dvou proti sobě v pásu mezi paletami. Pohybuje se podle skutečného zvuku: údery kopáku a virblu, basy, středy a výšky, průběh vlny a síla právě hrané části. Vše se měří proti tomu, co je v dané skladbě obvyklé, takže reaguje i hlasitá hudba a na hlasitosti telefonu nezáleží. Bez oprávnění ke zvuku se jen klidně vlní a stůl na několik sekund napíše důvod. Změny jsou plynulé, nic nebliká. Skrytá kartička uprostřed má rub jako tištěná. Mezi kartičkami se podle vzdálenosti rozevírá mezera. Ve všech vzhledech se karta přitáhne do jejího středu. Správnou odpověď potvrdí zelená fajfka a kruh, při výhře vyletí konfety z obou stran. Ovládání jen Pustit a Pauza (otevře nabídku). Hra je na šířku i se zamčeným otáčením, na výšku ji přepne volba Poloha v nabídce.
- Bonusy (jdou vypnout v nastavení): hráč řekne interpreta a název před umístěním kartičky, po otočení ostatní klepnutím uznají, co bylo správně. Každá správná odpověď je žeton, na místě kartičky nezáleží.
- Stav hry ukazuje stůl bez textu. Každý hráč má barvu a značku a na okraji stolu deset dílků, za správně zařazenou kartičku se jeden rozsvítí, plná řada vyhrává. Hráč na tahu má svůj díl okraje vždy u sebe: okraj se mezi tahy otočí, proti sobě má každý svou polovinu. Deska hráče na tahu se celá rozsvítí v jeho barvě, stejně svítí skrytá kartička, deska čekajícího soupeře naproti pohasne i s kartičkami. Tlačítko dalšího tahu je bez textu: barva a značka toho, kdo je na řadě, a šipky. Žetony jsou mince na paletě, u čekajících hráčů kuličky u jejich značky, cena přeskočení jsou místa na mince u koše. Odkrytá kartička se na chvíli zvětší, klepnutím znovu. Výhra zaplaví okraj barvou vítěze. Totéž slovy dostane čtečka obrazovky.
- Přeskočení: přetažením skryté kartičky na koš na straně se skladba vymění za další z balíčku, na tahu zůstává stejný hráč. Se zapnutými bonusy stojí dva žetony. Skladba, která se nespustila, se mění zdarma, vadnou hrající skladbu jde zdarma vyměnit v nabídce pod Pauzou. Bez bonusů je koš zdarma.
- Přehrávání: celá skladba od začátku, nebo úsek 45 s začínající v pauze mezi verši před refrénem, nikdy uprostřed slova. Kde pauza nebo časy textu nejsou známé, hraje úsek od začátku skladby.
- Tablet: dva hráči proti sobě, obě osy jsou vidět současně a hráči se střídají.
- Načtení kódu, puštění skladby, zakrytí názvu, pauza, další kartička.
- Aktualizace z GitHub Releases.

## Mimo rozsah
Automatické rozpoznání řečené odpovědi, iPhone, přihlášení ke Spotify a YouTube.

## Hotovo znamená
- [x] Každý QR kód se přečte a na rubu je správná skladba (`karticky/kontrola.py`).
- [x] APK se sestaví a testy projdou (GitHub Actions).
- [ ] Na telefonu se po načtení spustí správná skladba a její název není vidět.
- [ ] Vytištěný arch lícuje po otočení podél delší strany.

## Okrajové případy
- Cizí QR kód, chybějící přehrávač, chybějící povolení k zakrytí, skladba se nespustí sama: aplikace zobrazí vysvětlení.

## Rozhodnutí
- 2026-12-27: bez Spotify API. Ukázky `preview_url` jsou pro nové aplikace zrušené a podmínky pro vývojáře zakazují hry a kvízy. Aplikace jen otevírá odkazy.
- 2026-12-27: rok je rok prvního vydání nebo uvedení, ne rok reedice na Spotify.
- 2026-12-27: hra jde i bez QR kódů, kartičky zůstávají jako druhá volba. Bez zakrytí názvu hra bez kartiček nejde spustit.
- 2026-12-28: 3 sekundy se počítají od začátku hraní, ne od klepnutí. Výchozí je otočení telefonu, protože čeká na tipy.
- 2026-12-27: přednost má YouTube Music. Jen běžné odkazy, bez YouTube API.
- 2026-12-28: QR kódy vedou na YouTube, krátký odkaz se lépe čte. Aplikace dál přečte i kartičky s odkazem na Spotify.
- 2026-12-28: strana s QR kódem je bílá na černé. Knihovna ML Kit (podle Google stejný model jako čtečka v aplikaci) obrácené kódy přečetla.

- 2026-12-28: skladba musí být všeobecně známá. Počty zhlédnutí nejsou změřené (chybí klíč k YouTube Data API), výběr je podle filmů, hitparád a odhadu.
- 2026-12-28: hlasitost vyrovnává volba Consistent volume v YouTube Music, aplikace na ni jen odkazuje. Vlastní měření by vyžadovalo oprávnění k mikrofonu a měnilo hlasitost po hrubých krocích.

- 2026-12-28: světla čtou společný zvukový výstup (Visualizer, oprávnění k mikrofonu, volitelné). Bez něj se obraz jen klidně vlní. Nálada vychází z žánru, sada barev z ID skladby, aby neprozradila rok ani původ.
- 2026-12-28: vizualizace počítá grafický čip (OpenGL ES 3, shadery v `assets/sceny`) místo kreslení na plátno. Android při čtení zvuku každý kousek zesílí naplno a údery v něm zaniknou, režim bez zesílení je zase při běžné hlasitosti telefonu příliš slabý. Skutečná síla se proto dopočítává z měření hlasitosti, které je přesné vždy.
- 2026-12-28: na telefonu uživatele společný výstup zvuku chvílemi nic nevracel, čtečka se proto při tichu rychle otevírá znovu. Než se ozve, aplikace během hry poslouchá hudbu z reproduktoru mikrofonem, k tomu běží služba s oznámením. Zvuk se jen rozebere v paměti, neukládá se ani neodesílá. Se sluchátky mikrofon hudbu neslyší. Když selžou obě cesty, stůl ukáže krátký kód.
- 2026-12-28: přehrávač se otevírá až pod hotové a otočené okno hry, jinak na začátku hry probliknul.
- 2026-12-28: na přání uživatele je pod Pauzou Zkouška zvuku. Místo vizualizace ukazuje zachycené údery basů, virblu a činelu a hlasitost. Testovací skladba hraje nástroje zvlášť a potom všechny najednou a počítá zachycené údery. Odliší to chybu čtení zvuku od slabé reakce vizualizace.
- 2026-12-28: na telefonu uživatele údery neseděly s hudbou. Hledají se nově podle vzestupu proti obvyklé síle každého kmitočtu a podle rytmu skladby. Kopák a tóny basy se spolehlivě odlišit nedají, světlo se proto jmenuje basy.
- 2026-12-28: čísla kartiček jsou zamíchaná a uložená v seznamu, aby neprozradila rok a po přidání skladeb se neměnila.
- 2026-12-28: hra na obrazovce běží v okně nad přehrávačem, protože odkaz přehrávač vždy přenese do popředí. Rozehraná hra se neukládá, po ukončení procesu aplikace zaniká.
- 2026-12-28: podle zkoušky na telefonu uživatele údery předbíhaly zvuk o 75 ms. Obraz se proto zdržuje, přesnou hodnotu si aplikace změří testovací skladbou. Zkouška ukazuje i melodii a znějící basu, dřív u nich nesvítilo nic. Krátké ticho ve skladbě už nepřepíná čtení na mikrofon.
- 2026-12-28: klidný zpěv rozbouřil obraz, protože se nástup každé slabiky bral jako úder basů. Aplikace nově pozná, jestli skladba stojí na bicích. Klidná skladba hýbe obrazem jemně a plynule, taneční rázně. Inkoust se rozpíjí bez hranatých okrajů.
- 2026-12-28: každá skladba má v seznamu švih od 1 do 5 a podle něj dostane vizualizaci, která je pro takové tempo stavěná. Tichá stará nahrávka se nerozbouří ani praskáním desky, svižná hýbe obrazem i bez bicích. Přibylo 18 vizualizací, vesměs celé výjevy místo světelných efektů.
- 2026-12-28: na přání uživatele jsou vizualizace abstraktní. Přibylo 11 scén se světlem, hloubkou a materiálem, výjevy s postavami, domy a zvířaty a ploché vzorky jsou pryč.
- 2026-12-28: podle uživatele nebylo dost poznat, kdo hraje. Hráči na tahu se proto rozsvítí celá deska a tlačítko dalšího tahu je jen obrázek.
- 2026-12-28: uživatel poslal vzory vizualizací a dosavadní označil za slabé. Kreslení proto dostalo světlo bez horní meze (RGBA16F) se září, částice a simulaci kapaliny. Přibylo 21 vizualizací a 18 starších, slabších nebo zdvojených, je pryč. Zkouška pustila skutečný `Stage.kt` proti knihovně GLES na počítači, plynulost na telefonu ukáže až hra.
- 2026-12-29: uživatel hlásil, že obraz na hudbu nereaguje. Měření to potvrdilo: scény se při úderu měnily stejně jako mezi údery. Rozbor zvuku proto hledá nástupy čehokoli výrazného a hlasitost roztahuje na celý rozsah skladby. Společný převod obrazu podle nich řídí jas a záři, přitáhne obraz a pošle od kartičky vlnu, na papíře houstne barva. Mezi nástupy se pohyb skoro zastaví. Zkouška zvuku ukazuje i počet snímků za sekundu.
- 2026-12-29: na přání uživatele se vizualizace načtou před prvním kolem. Překlad scény pro grafický čip dřív začal až s písničkou a obraz při něm stál. Všechny se teď přeloží na pozadí po otevření aplikace (`Shaders.kt`), uloží se v telefonu a hra na ně počká, nejdéle 40 s.
- 2026-12-29: v testovací skladbě telefon uživatele hlásí po samotném virblu falešné činely. Vznikají, když telefon zesílí naplno konec dozvuku do ticha. Zkoušená oprava rušila i polovinu skutečných činelů ve skladbě, proto zůstalo původní chování.
- 2026-12-29: na přání uživatele zrušený režim bez kartiček (tipy na papírky, odhalení otočením nebo po 3 s). Skladby v balíčku se dál neopakují, dokud nezazní všechny.
- 2026-12-29: na přání uživatele přibylo 500 skladeb (50 českých, 450 světových), čísla 511 až 1010. Starší kartičky mají stejná čísla i místo na arších. Začátek úseku se vybírá tak, aby ležel v pauze ve všech běžných délkách nahrávky. U 20 nových skladeb nejde určit, hrají od začátku.
- 2026-12-29: na přání uživatele žádná skladba v režimu úseku nehraje od začátku. Kde nejde určit pauza před refrénem, začíná kolem třetiny. Vyřazená skladba Na shledanou v lepších časech, její číslo 649 zůstává volné, aby se nezměnila čísla ostatních kartiček.
- 2026-12-29: na tabletu byl vidět spodní panel a za ním přehrávač. Menu i stůl teď zabírají celou obrazovku a lišty jsou skryté, vrátí je přejetí od okraje. Ověřeno v emulátoru Androidu 11 s náhradním panelem a přehrávačem. Přehrávač dál běží pod stolem: hraní na pozadí umí YouTube Music jen s Premium a skryté napojení na něj oficiálně neexistuje.
- 2026-12-29: na přání uživatele je v nastavení volba YouTube Premium. Zapnutá po spuštění skladby přehrávač minimalizuje a pod stolem zůstane jen hra. Výchozí je vypnuto, bez předplatného by přehrávač na pozadí ztichl. Když se to stane, aplikace ho sama vrátí. Ověřeno v emulátoru s náhradním přehrávačem.
- 2026-12-29: na přání uživatele stůl reaguje na dotyk mimo kartičky. Obraz se pod prstem vyboulí a rozzáří svou barvou, klepnutí pošle vlnu, částice uhýbají a do kapaliny prst pouští barvu. V paletě se rozsvítí sklo v barvě hráče. Odkrytou kartičku zvětší nebo zmenší jen klepnutí na ni.
- 2026-12-29: na přání uživatele je předání tahu výraznější. Paleta naskočí nad stálý jas a do půl sekundy se na něj usadí.
- 2026-12-29: záblesk palety se uživateli nelíbil. Při předání tahu teď vyjde od předchozího hráče vějíř světelných vláken, přejde stolem, odhalí novou vizualizaci a rozsvítí paletu dalšího hráče. Kartičky na cestě lehce nadzvedne. U jedné palety vychází od spodního okraje. Trvá sekundu. Paleta svítí jako prosvícená voda a dotyk na ní i na obrazu dělá vlnky, které se odrážejí od okrajů.
- 2026-12-29: na přání uživatele má hlavní menu křížek, který zavře aplikaci i hudbu.
- 2026-12-29: Avicii – Wake Me Up podle uživatele hrála jinou píseň, i když název a kanál odkazu seděly. Odkaz je vyměněný za oficiální video s textem z kanálu Avicii.
- 2026-12-31: na přání uživatele má vítěz ohňostroj a fanfáru. Hudba ztichne, stůl potemní a asi 12 vteřin nad ním vybuchují rakety v rytmu žesťové fanfáry. V hlavním úderu se z jisker složí značka vítěze s korunou a přiletí konfety, při remíze má svou značku každý vítěz. Pak hudba pokračuje. Odkrytá kartička a tlačítko Ukončit hru zůstávají vidět.
- 2026-12-31: na přání uživatele hrají fanfáru skutečné žestě. Je složená z nahraných tónů trubek, lesních rohů, trombonů a tuby se skutečnými tympány, virblem a činely (Versilian Studios, CC0).
- 2027-01-01: vylepšení na obecný pokyn uživatele. Rozehraná hra se ukládá a z hlavního menu na ni jde navázat, i po zavření aplikace. Zahrané skladby si aplikace pamatuje i mezi večery, opakují se až po vyčerpání výběru. Vadnou skladbu (hraje jiná píseň, odkaz nefunguje) vyřadí tlačítko v nabídce pod Pauzou, seznam vyřazených je v nastavení, skladby jde vrátit nebo seznam sdílet. Po konci hry je vedle ukončení i tlačítko Hrát znovu se stejnými hráči.

## Později
- Jména hráčů, výběr podle počtu zhlédnutí, bodování, verze pro iPhone.
