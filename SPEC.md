# Hity

## Účel
Společenská hra pro partu přátel: podle ukázky zařadit českou skladbu do časové osy podle roku vydání. Vlastní obdoba her s hudební časovou osou.

## Prostředí
- Tištěné kartičky A4 oboustranně, 62 × 62 mm, 12 na arch.
- Android 9 a novější, nativní Kotlin. Spotify v telefonu, pro přehrání konkrétní skladby počítat s Premium.
- QR kód je běžný odkaz `https://open.spotify.com/track/…`, kartička funguje i bez aplikace.

## Data
`app/src/main/assets/skladby.csv` (rok; interpret; název; ID skladby) je jediný zdroj pro aplikaci i kartičky. Nic se neukládá ani neodesílá.

## První verze
- 60 skladeb z let 1966 až 2023, PDF s kartičkami.
- Načtení kódu, puštění ve Spotify, zakrytí názvu, pauza, další kartička.
- Aktualizace z GitHub Releases.

## Mimo rozsah
Počítání bodů, iPhone, přihlášení ke Spotify.

## Hotovo znamená
- [x] Každý QR kód se přečte a na rubu je správná skladba (`karticky/kontrola.py`).
- [ ] APK se sestaví a testy projdou (GitHub Actions).
- [ ] Na telefonu se po načtení spustí správná skladba a její název není vidět.
- [ ] Vytištěný arch lícuje po otočení podél delší strany.

## Okrajové případy
- Cizí QR kód, chybějící Spotify, chybějící povolení k zakrytí, skladba se nespustí sama: aplikace zobrazí vysvětlení.

## Rozhodnutí
- 2026-12-27: bez Spotify API. Ukázky `preview_url` jsou pro nové aplikace zrušené a podmínky pro vývojáře zakazují hry a kvízy. Aplikace jen otevírá odkazy.
- 2026-12-27: rok je rok prvního vydání nebo uvedení, ne rok reedice na Spotify.

## Později
- Další balíčky skladeb, bodování, verze pro iPhone.
