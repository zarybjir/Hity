# Hity
Hra na hádání roku českých a světových skladeb na telefonu, tabletu nebo s tištěnými kartičkami. Neoficiální projekt bez vazby na YouTube a Spotify.

## Tisk kartiček
České skladby: `karticky/Hity-karticky.pdf` (349 kartiček, 30 listů). Světové: `karticky/Hity-karticky-svet.pdf` (660 kartiček, 55 listů). Tisk oboustranně, **otočit podél delší strany**, měřítko 100 %, papír 200 až 250 g. Rozřezat podle značek v okraji, kartička má přesně 65 × 65 mm. QR kód je bílý na černé, některé čtečky mimo aplikaci ho nemusí přečíst. Kdo už má vytištěné kartičky do čísla 510, dotiskne u českých list 26 a další, u světových list 18 a další (na listu 18 je šest starších).

## Vzhled
V Nastavení → Vzhled jsou náhledy Hity Original (výchozí), Retro Vinyl, Neon Party a Premium Minimal. Během hry na zařízení se dá motiv změnit přes Pauza → Vzhled. Náhodný vzhled ponechá současný motiv do začátku nové hry, kdy se vylosuje jeden ze čtyř. Výběr se ukládá.

## Aplikace
V telefonu otevřít Releases, stáhnout `hity.apk` a nainstalovat. V aplikaci povolit zakrytí názvu.

- **Hrát na zařízení:** 1 až 8 hráčů se střídá u jednoho telefonu nebo tabletu. Každý má svou časovou osu a skrytou kartičku do ní vkládá přetažením, po umístění se otočí. Vyhrává první osa s deseti kartičkami. Na tabletu mohou dva hráči sedět proti sobě. Hra je na šířku, na výšku ji přepne nabídka pod tlačítkem Pauza. Vizualizace podle žánru může reagovat na hudbu, Android k tomu vyžaduje oprávnění k mikrofonu.
- **Hrát s kartami:** pustí skladbu podle QR kódu na vytištěné kartičce. Pravidla jsou v nápovědě.
- **Bonusy:** za správně řečeného interpreta a název je po žetonu, uznávají je ostatní hráči po otočení kartičky. Vypnout je jde v nastavení.
- **Přeskočit skladbu:** přetáhnout skrytou kartičku na koš na straně. S bonusy to stojí dva žetony, skladba, která se nespustila, se mění zdarma. Vadnou skladbu vymění i nabídka pod Pauzou.
- **Nastavení:** celá skladba, nebo úsek 45 s, obvykle s refrénem. Výběr českých a světových skladeb, dekád, žánru a nálady (například Letní party). Bez výběru se hraje všechno.

Skladby hraje YouTube Music, když v telefonu není, tak YouTube, a nakonec Spotify. Bez reklam s předplatným Premium. S ním jde také v nastavení zapnout volbu YouTube Premium: přehrávač se po spuštění skladby minimalizuje a hraje na pozadí.

Hlasitost skladeb vyrovnává YouTube Music: Nastavení, Přehrávání, Consistent volume (název se může lišit).

## Vlastní skladby
Přidat řádek do `app/src/main/assets/skladby.csv`. Sloupec `youtube` je část odkazu na video za `v=`. Sloupec `spotify` je část odkazu na skladbu za `/track/` a může zůstat prázdný, Spotify ji pak vyhledá podle názvu. Sloupec `puvod` je `CZ`, nebo `SVET`. Sloupec `styly` obsahuje jeden nebo více štítků oddělených čárkou: `leto`, `tanec`, `pop`, `rock`, `plouzaky`, `folk`, `rap`, `film`. Sloupec `cislo` je pořadí na kartičce, nová skladba dostane další volné. Sloupec `refren` je sekunda, od které hraje úsek, nejlépe v pauze mezi verši. Hodnota 0 znamená od začátku. Sloupec `svih` je tempo a síla skladby od 1 (tichý zpěv) po 5 (divoká) a vybírá se podle něj vizualizace. Potom `python3 karticky/vytvor.py`.

## Podpis
Aby se nové verze instalovaly přes staré, patří do Settings, Secrets and variables, Actions secrets `HITY_KEYSTORE_B64` a `HITY_KEYSTORE_PASSWORD`. Bez nich vzniká zkušební APK a aktualizace vyžaduje odinstalování.
