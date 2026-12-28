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
- 300 českých skladeb z let 1910 až 2026 (25 listů) a 210 světových z let 1939 až 2025 (18 listů). Kolem 40 českých na dekádu od 60. let, starších 20.
- Výběr pro hru bez kartiček: původ, dekády, žánr a nálada. Prázdná skupina neomezuje, skupiny se kombinují.
- Hra bez kartiček: náhodná skladba, tipy na papírky, odhalení roku, interpreta a názvu po otočení telefonu displejem dolů, nebo po 3 sekundách hraní, vždy i tlačítkem. Skladby se neopakují, dokud nezazní všechny.
- Hra na obrazovce pro 1 až 8 hráčů u jednoho telefonu nebo tabletu: střídání tahů, vlastní časová osa, skrytá kartička se vkládá přetažením a ostatní jí dělají místo. Po umístění se otočí, špatná se odloží. Vyhrává první osa s deseti kartičkami, při dobraném balíčku nejdelší.
- Vzhled hry na obrazovce: stůl jako tlustá skleněná deska s broušenou hranou a odlesky, palety z kouřového skla, menu je tmavé. Pod sklem běží vizualizace podle žánru skladby. Každý z osmi žánrů má osm až deset motivů, které se střídají, víc než třetina je abstraktní. S motivem se mění celý stůl: papír, tisk, tuš, pastel, retro, zlato, zemité tóny, neon jen u některých tanečních. Motiv ani barvy nesmějí prozradit rok. Vypnout ji jde v nastavení i v nabídce pod Pauzou, zůstane jen barva stolu a světla. Vizualizace nezasahuje do palet karet: je nad paletou, ve dvou proti sobě v pásu mezi paletami. Pohybuje se podle skutečného zvuku jako analyzér ve Winampu: sloupce rychle vyskočí a plynule klesají, křivky kreslí průběh zvuku. Bez oprávnění ke zvuku se jen klidně vlní. Změny jsou plynulé, nic nebliká. Skrytá kartička uprostřed má rub jako tištěná. Mezi kartičkami se podle vzdálenosti rozevírá mezera. Ovládání jen Pustit a Pauza (otevře nabídku). Hra je na šířku i se zamčeným otáčením, na výšku ji přepne volba Poloha v nabídce.
- Bonusy (jdou vypnout v nastavení): hráč řekne interpreta a název před umístěním kartičky, po otočení ostatní klepnutím uznají, co bylo správně. Každá správná odpověď je žeton, na místě kartičky nezáleží.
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

- 2026-12-28: světla čtou společný zvukový výstup (Visualizer, oprávnění k mikrofonu, volitelné). Bez něj pulzují v odhadnutém tempu žánru. Nálada vychází z žánru, sada barev z ID skladby, aby neprozradila rok ani původ.
- 2026-12-28: čísla kartiček jsou zamíchaná a uložená v seznamu, aby neprozradila rok a po přidání skladeb se neměnila.
- 2026-12-28: hra na obrazovce běží v okně nad přehrávačem, protože odkaz přehrávač vždy přenese do popředí. Rozehraná hra se neukládá, po ukončení procesu aplikace zaniká.

## Později
- Jména hráčů, výběr podle počtu zhlédnutí, bodování, verze pro iPhone.
