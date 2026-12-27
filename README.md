# Hity
Hra na hádání roku českých skladeb s tištěnými kartičkami. Neoficiální projekt bez vazby na Spotify.

## Tisk kartiček
Soubor `karticky/Hity-karticky.pdf`: oboustranně, **otočit podél delší strany**, měřítko 100 %, papír 200 až 250 g. Rozřezat podle značek v okraji.

## Aplikace
V telefonu otevřít Releases, stáhnout `hity.apk` a nainstalovat. V aplikaci povolit zakrytí názvu.

## Vlastní skladby
Přidat řádek do `app/src/main/assets/skladby.csv`. ID je část odkazu na skladbu za `/track/`. Potom `python3 karticky/vytvor.py`.

## Podpis
Aby se nové verze instalovaly přes staré, patří do Settings, Secrets and variables, Actions secrets `HITY_KEYSTORE_B64` a `HITY_KEYSTORE_PASSWORD`. Bez nich vzniká zkušební APK a aktualizace vyžaduje odinstalování.
