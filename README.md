# NagyAnyaCsavar

[English version](README.en.md)

Anyacsavar-szortírozós kirakós játék Androidra, **gyengénlátóknak és nagyszülőknek tervezve**: nagy, jól
megérinthető csavarok és anyák, erős kontraszt, minden színnek saját jele, nincs időkorlát, és **minden szint
biztosan megoldható**. A [Mahjong Nagyi](https://github.com/X1wer/Mahjong-Nagyi) testvérjátéka.

Ez egy saját, ingyenes megvalósítás a közismert „anyacsavar-szortírozós” játékötletre. Csak a műfaj mechanikája
közös: a név, a grafika, a hangok, a pályák és a felület mind saját.

> **Letöltés:** az aláírt APK a [kiadások oldalán](https://github.com/X1wer/NagyAnyaCsavar/releases/latest)
> érhető el (`NagyAnyaCsavar-<verzió>.apk`). A [RepoShelf](https://github.com/X1wer/reposhelf) alkalmazás
> katalógusába is felkerül, onnan telepíthető és frissíthető. A GitHub Actions csak tesztel és **debug APK-t**
> készít; a kiadás aláírása a repón kívül történik (a kulcs soha nem kerül ide).

## A játék

Csavarokon színes anyák vannak összekeverve. Koppints egy csavarra: a legfelső anyája (és az alatta lévő,
vele egyszínű anyák) felemelkedik. Koppints egy másik csavarra: oda kerül, ha az üres, vagy ha a legfelső
anyája ugyanolyan színű; ahány elfér, annyi megy át. A cél: minden csavaron csak egyféle szín legyen.
A tele, egyszínű csavar kész, és zöld pipát kap.

## Funkciók

- **Végtelen sok szint, eljárásos generálással.** A szint száma határozza meg a pályát, így ugyanaz a szint
  mindig ugyanúgy néz ki. Minden kiosztást a beépített megoldó ellenőriz, és csak megoldható pálya kerül
  játékba.
- **Lassan nehezedik:** 2 színtől 10-ig (3-tól 12 csavarig), később 5 anya magas csavarokkal. A 35. szinttől
  minden ötödik szint szűkös: csak egy üres csavar van, ott előre kell gondolkodni.
- **Színtévesztőknek is:** 12 szín, mindegyik saját jellel (pötty, négyzet, háromszög, csillag, szív, rombusz,
  plusz, iksz, hold, gyűrű, csíkok, nyíl). A jelek kikapcsolhatók; a Játékszabály oldalon színlista van.
- **Nagy elemek:** legfeljebb 12 csavar, egy sorban legfeljebb 6; a tábla mindig kitölti a képernyőt, a
  csavar egész oszlopa megérinthető.
- **Vissza** (korlátlan), **Újra** (ez is visszavonható), **Súgó**: a megoldó felemeli a jó anyát, és villogó
  nyíllal mutatja, hová tedd.
- **Zsákutca-jelzés:** minden lépés után a háttérben megnézi, kirakható-e még a szint; ha nem, szól, hogy lépj
  vissza.
- Felemeléskor zöld nyíl mutatja, hová teheted az anyát (kikapcsolható). A felemelt anya színe és jele
  felirattal is megjelenik („Felemelve: 2 piros pötty”).
- **Méret:** Kisebb / Normál / Nagyobb betű és gomb. **Háttér:** kék, sötét vagy világos. Hangok és rezgés
  kikapcsolhatók.
- TalkBack-kel minden csavar felolvasható („3. csavar, alulról felfelé: piros pötty, kék négyzet”).
- Minden lépés után ment, ott folytatható, ahol abbamaradt. Játék közben nem sötétül el a képernyő.
- Magyar és angol felület (a telefon nyelvét követi; Android 13-tól az alkalmazás nyelve külön is
  beállítható).
- Teljesen offline: nincs internet-hozzáférés, reklám, analitika, fiók vagy engedélykérés.

## Követelmények

Android 7.0 (API 24) vagy újabb. Álló helyzetben fut. Kipróbálva Android 9 és Android 17 emulátoron.

## Telepítés

1. Töltsd le a `NagyAnyaCsavar-<verzió>.apk` fájlt a
   [kiadások oldaláról](https://github.com/X1wer/NagyAnyaCsavar/releases/latest), vagy telepítsd a
   [RepoShelf](https://github.com/X1wer/reposhelf) alkalmazásból.
2. Nyisd meg a telefonon. Ha kéri, engedélyezd az „Ismeretlen alkalmazások telepítése” lehetőséget annak az
   alkalmazásnak, amelyikkel megnyitottad.
3. Az ikon felirata: **NagyAnyaCsavar**.

Az APK ellenőrzése: a kiadás mellett lévő `SHA256SUMS` fájl tartalmazza az ujjlenyomatát.
Az aláíró tanúsítvány SHA-256 ujjlenyomata:
`7c2d5cd3f7d736a05a55eb1ee14d0d503c72d091bada15b29ac92272638633fe`

## Fordítás

- JDK 21 (pl. az Android Studio beépített JBR-je), Android SDK 37.
- Tesztek és debug APK: `./gradlew testDebugUnitTest assembleDebug`
- Release APK: `./gradlew assembleRelease` – aláírás csak a `RELEASE_KEYSTORE_FILE`,
  `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` környezeti változókkal,
  ezek nélkül aláíratlan APK készül.
- A hangeffektusok újragenerálása: `python tools/make_sounds.py`

## Felépítés

- `game/` – a szabályok (`Board.kt`), a megoldó (`Solver.kt`, súlyozott A*-keresés, amely a kilátástalan
  állást is bizonyítani tudja), a szintek és a pályagenerátor (`Levels.kt`), a mentés (`SaveFormat.kt`).
  Tiszta Kotlin, JVM-tesztekkel: a megoldót egy egyszerű, kimerítő kereséssel vetik össze, és az első 80 szintet
  végig is játsszák.
- `ui/` – Jetpack Compose: a tábla elrendezése (`BoardGeometry.kt`) és rajzolása (`BoardView.kt`), az anyák és a
  jelek (`NutArt.kt`), a képernyők.
- Minden grafika kódból rajzolva, a hangok szintetizálva (`tools/make_sounds.py`); külső kép, hang vagy pálya
  nincs benne.

A név szójáték: *nagyanya* + *anyacsavar*.

## Licenc

[GPL-3.0](LICENSE). A grafika és a hangok saját készítésűek, a forráskód részei.
