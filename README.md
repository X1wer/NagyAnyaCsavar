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
  nyíllal mutatja, hová tedd. Mind ingyenes.
- **Új szintek sétával (1.1.0-tól):** az első 10 szint nyitva van, utána naponta 2 új szint ingyen nyílik.
  Továbbiakat a [Sétappont](https://github.com/X1wer/Setapont) lépésszámláló pontjaival lehet megnyitni:
  1000 lépés = 1 pont, 1 pont = a következő 10 szint. Pontot a játék csak egy nagy Igen/Nem kérdés után használ
  fel; Sétappont nélkül csak a napi 2 ingyenes szint nyílik. A már elért szintek nyitva maradnak, a kész szinteket
  bármikor ingyen újra lehet játszani.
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
- Teljesen offline: nincs internet-hozzáférés, reklám, analitika, fiók vagy engedélykérés. Csak az ugyanazon a
  telefonon lévő Sétapponttal beszél: lekérdezi a pontegyenleget, és jóváhagyás után 1 pontot elkölt. Lépésszámot
  vagy előzményt nem lát; a két app kölcsönösen ellenőrzi egymás aláíró tanúsítványát.

## Követelmények

Android 7.0 (API 24) vagy újabb. Álló helyzetben fut. Kipróbálva Android 9 és Android 17 emulátoron. A napi
2 ingyenes szinten túli szintekhez a Sétappont (az 1.0.0-ban még Sétapont) 1.0.0 vagy újabb kell ugyanazon a
telefonon.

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
- A Sétappont-pontok emulátoros tesztje (a Sétappont **debug** buildjével ugyanazon az emulátoron):
  `./gradlew assembleDebugAndroidTest`, a két APK telepítése után
  `adb shell am instrument -w -e class hu.ulpifex.nagyanyacsavar.SetapontPointsTest hu.ulpifex.nagyanyacsavar.test/androidx.test.runner.AndroidJUnitRunner`
  (a teszt elkölti az emulátor Sétappont-pontjait).
- A pálya elrendezésének emulátoros tesztje (a csavarok játék közben nem mozdulhatnak el, több képernyő- és
  betűméreten): ugyanígy, `hu.ulpifex.nagyanyacsavar.BoardStaysPutTest`; Sétappont nem kell hozzá.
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
- `data/` – beállítások és mentés (`Store.kt`); a szintek megnyitásának szabályai (`Unlocker.kt`, JVM-tesztekkel)
  és a Sétappont-kapcsolat (`SetapontGate.kt`).
- `hu/ulpifex/setapont/client/SetapontClient.kt` – a Sétappont repójából változatlanul átvett kliens (a
  pontszolgáltató hívása az aláírás ellenőrzésével, a napi ingyenes szintek, a kétszeres levonás nélküli
  vásárlás).
- Minden grafika kódból rajzolva, a hangok szintetizálva (`tools/make_sounds.py`); külső kép, hang vagy pálya
  nincs benne.

A név szójáték: *nagyanya* + *anyacsavar*.

## Licenc

[GPL-3.0](LICENSE). A grafika és a hangok saját készítésűek, a forráskód részei.
