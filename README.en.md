# NagyAnyaCsavar

[Magyar változat](README.md)

A nut-sorting puzzle for Android, **designed for people with poor eyesight and for grandparents**: large bolts
and nuts that are easy to tap, strong contrast, a symbol for every colour, no time limit, and **every level can
certainly be solved**. A sister game of [Mahjong Nagyi](https://github.com/X1wer/Mahjong-Nagyi).

This is an original, free take on the well-known "nut sort" puzzle idea. Only the genre's mechanics are shared:
the name, graphics, sounds, levels and interface are all its own.

> **Download:** the signed APK is on the [releases page](https://github.com/X1wer/NagyAnyaCsavar/releases/latest)
> (`NagyAnyaCsavar-<version>.apk`). It is also being added to the catalogue of the
> [RepoShelf](https://github.com/X1wer/reposhelf) app, which can install and update it. GitHub Actions only tests
> and builds a **debug APK**; releases are signed outside the repository (the key never comes here).

## How it plays

Coloured nuts are mixed up on bolts. Tap a bolt: its top nut (together with the nuts of the same colour right
under it) is lifted. Tap another bolt: the nuts go there if it is empty or its top nut has the same colour, as
many as fit. The goal: every bolt holds only one colour. A full bolt of one colour is finished and gets a green
tick.

## Features

- **Endless levels, generated procedurally.** The level number decides the dealing, so a level always looks the
  same. Every dealing is checked by the built-in solver; only solvable ones are played.
- **Slowly getting harder:** from 2 to 10 colours (3 to 12 bolts), later bolts five nuts tall. From level 35,
  every fifth level is a tight one with a single empty bolt, where planning ahead matters.
- **Colour-blind friendly:** 12 colours, each with its own symbol (dot, square, triangle, star, heart, diamond,
  plus, cross, moon, ring, stripes, arrow). The symbols can be turned off; the help page lists every colour.
- **Large pieces:** at most 12 bolts, at most 6 in a row; the board always fills the screen and a bolt's whole
  column can be tapped.
- **Undo** (unlimited), **Restart** (can be undone too), **Hint**: the solver lifts the right nut and shows with a
  flashing arrow where it goes. All of them free.
- **New levels by walking (from 1.1.0):** the first 10 levels are open, and every day 2 new ones open for free.
  More open with the points of the [Sétappont](https://github.com/X1wer/Setapont) (Walk Points) step counter:
  1000 steps = 1 point, 1 point = the next 10 levels. The game spends a point only after a big Yes / No question;
  without Sétappont only the 2 free levels a day open. The levels already reached stay open, and finished levels
  can always be played again for free.
- **Dead-end warning:** after every move the game checks in the background whether the level can still be
  solved, and if not, it says so and suggests going back.
- After lifting, green arrows show where the nut can go (can be turned off). The lifted nut's colour and symbol
  are also written out ("Lifted: 2 × red dot").
- **Size:** Smaller / Normal / Larger texts and buttons. **Background:** blue, dark or light. Sounds and
  vibration can be turned off.
- With TalkBack every bolt is read out ("Bolt 3, from the bottom up: red dot, blue square").
- Saves after every move and continues where it was left. The screen does not go dark during a level.
- Hungarian and English interface (follows the phone's language; from Android 13 the app's language can also be
  set on its own).
- Fully offline: no internet access, ads, analytics, accounts or permission requests. It talks only to Sétappont
  on the same phone: it asks for the points balance and, after a yes, spends one point. It sees no step counts or
  history; the two apps check each other's signing certificate.

## Requirements

Android 7.0 (API 24) or newer. Portrait only. Tested on Android 9 and Android 17 emulators. Levels beyond the 2
free ones a day need Sétappont (called Sétapont in 1.0.0) 1.0.0 or newer on the same phone.

## Installing

1. Download `NagyAnyaCsavar-<version>.apk` from the
   [releases page](https://github.com/X1wer/NagyAnyaCsavar/releases/latest), or install it from the
   [RepoShelf](https://github.com/X1wer/reposhelf) app.
2. Open it on the phone. If asked, allow "Install unknown apps" for the app you opened it with.
3. The icon's label is **NagyAnyaCsavar**.

Checking the APK: the `SHA256SUMS` file next to the release holds its fingerprint.
The SHA-256 fingerprint of the signing certificate:
`7c2d5cd3f7d736a05a55eb1ee14d0d503c72d091bada15b29ac92272638633fe`

## Building

- JDK 21 (for example Android Studio's bundled JBR), Android SDK 37.
- Tests and debug APK: `./gradlew testDebugUnitTest assembleDebug`
- The emulator test of the Sétappont points (with Sétappont's **debug** build on the same emulator):
  `./gradlew assembleDebugAndroidTest`, then after installing both APKs
  `adb shell am instrument -w -e class hu.ulpifex.nagyanyacsavar.SetapontPointsTest hu.ulpifex.nagyanyacsavar.test/androidx.test.runner.AndroidJUnitRunner`
  (the test spends the emulator's Sétappont points).
- The emulator test of the board's layout (the bolts must not move during play, on several screen and text sizes):
  the same way, `hu.ulpifex.nagyanyacsavar.BoardStaysPutTest`; it does not need Sétappont.
- Release APK: `./gradlew assembleRelease` – signed only through the `RELEASE_KEYSTORE_FILE`,
  `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` environment variables;
  without them the APK stays unsigned.
- Regenerating the sound effects: `python tools/make_sounds.py`

## Structure

- `game/` – the rules (`Board.kt`), the solver (`Solver.kt`, a weighted A* search that can also prove a position
  hopeless), the levels and the generator (`Levels.kt`), saving (`SaveFormat.kt`). Plain Kotlin with JVM tests:
  the solver is compared with a simple exhaustive search, and the first 80 levels are played to the end.
- `ui/` – Jetpack Compose: the board's layout (`BoardGeometry.kt`) and drawing (`BoardView.kt`), the nuts and
  symbols (`NutArt.kt`), the screens.
- `data/` – settings and saving (`Store.kt`); the rules of opening levels (`Unlocker.kt`, with JVM tests) and the
  link to Sétappont (`SetapontGate.kt`).
- `hu/ulpifex/setapont/client/SetapontClient.kt` – the client taken unchanged from the Sétappont repository (calls
  the points provider after checking its signature, the free levels of the day, purchases never charged twice).
- All graphics are drawn in code and the sounds are synthesised (`tools/make_sounds.py`); no outside images,
  sounds or levels are included.

The name is a Hungarian pun: *nagyanya* means grandmother, *anyacsavar* means a nut (as in nuts and bolts).

## Licence

[GPL-3.0](LICENSE). The graphics and sounds are original and part of the source code.
