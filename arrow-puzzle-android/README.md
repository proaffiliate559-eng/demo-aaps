# Arrow Lock

Arrow Lock is a tap-away arrow puzzle for Android, written in Kotlin with Jetpack Compose. Every board is a picture (a heart, a brain, a cat, a house…) made of snake-shaped arrows. Tap an arrow and it slides forward along its own path and off the board, as long as nothing stands in its lane. If another arrow is in the way, it crashes and you lose one of your three hearts. Clear every arrow to unlock the picture.

All 1500 levels are generated from a fixed seed per level and checked by an exact solver. A unit test regenerates every level and proves it is valid, solvable and unique, so the levels the test checks are exactly the levels players get.

The repository also contains a browser version of the same game in `web/` (one self-contained HTML file).

## Features

| Area | What the game does |
|---|---|
| Levels | 1500 levels in three tiers: **Easy** 1–15 (1–5 are a tutorial), **Hard** 16–750, **Expert** 751–1500. Difficulty jumps at level 6. |
| Arrow count | Exact and never decreasing: 3 arrows on level 1, 8 on level 5, 20 on level 6, 68 on level 750 and 110 on level 1500. |
| Pictures | After the tutorial every board is a picture, from 15 shapes (Heart, Star, Cat, House, Cloud, Brain, Apple, Bunny window, Diamond, Moon, Butterfly, Frame, Hourglass, Cross, Arch). Two neighbouring levels never share a shape. |
| Level preview | Before each new level a card shows the whole picture, its name, tier and arrow count, then **Start**. |
| Hearts | 3 per level. A crash makes the arrow bump and turn red, the blocker flashes, a heart pops and the board shakes. |
| Hints | 3 per level. They do not stack up or carry over. A hint lights up the free arrow that unlocks the most others. |
| Grid (#) | Shows clear grid lines and a dotted guide from every arrow to the board edge, in the direction it will travel. |
| Zoom | Two-finger pinch to zoom (up to 3× or more on big boards), one finger to pan while zoomed, and a **Fit** button to see the whole board again. |
| Level complete | Full-screen blue sunburst, confetti, stars that pop in one by one, the finished picture, **New Game** and **Main**. |
| Navigation | Bottom tabs: **Home** (Continue, All Levels, Up-next picture) and **Profile** → **Settings** → Game settings, How to play, Privacy policy. |
| Splash | Animated logo: the lock pops in, the arrow shackle draws itself, lifts open with an "unlock" chime, then the name appears. |
| Sound | Tap, remove (pitch rises with combos), crash, hint, star, level complete, game over and a calm music loop. All synthesized in code (`audio/Synth.kt`), with no audio files. |
| Saving | Progress, stars, settings and the board in progress are saved automatically on the device. |
| Privacy | No permission prompts, no internet access, no accounts, ads or tracking. The only system feature used is vibration (`VIBRATE`, granted automatically). |

## How the puzzle works

* Each arrow fills a chain of adjacent cells and points in the direction of its last segment.
* An arrow can leave only when every cell from its head to the board edge, in that direction, is empty.
* Removing an arrow only ever frees lanes, so greedy removal is an exact solver: a level is solvable if and only if repeatedly removing any free arrow clears the board. The number of removal "waves" is the level's **depth**, used as a difficulty measure.

## Level generation

1. Pick the level's picture, board size and exact arrow count (`core/Difficulty.kt`).
2. Carve the picture mask and grow random snake-shaped arrows through it, with lengths chosen to fit the arrow count.
3. Orient every arrow so its exit lane never runs into its own body.
4. Solve. While arrows are deadlocked, flip, split or (as a last resort) remove a deadlocked arrow.
5. Split long arrows or join touching ones until the board has exactly the target number of arrows, keeping each change only if the board stays solvable.
6. Build several candidates and keep the one whose depth is closest to the level's target.

## Project layout

```
app/src/main/java/com/arrowdrift/game/
├── core/        Game engine in pure Kotlin: Model, Solver, Shapes, Difficulty, LevelGenerator
├── data/        ProgressRepository (SharedPreferences)
├── audio/       Synth (sound effects and music rendered to WAV), SoundManager, MusicPlayer
├── game/        GameViewModel: navigation, lives, hints, toasts, board events
└── ui/
    ├── theme/       Colours and typography from the design
    ├── components/  Board (renderer, animations, pinch zoom), Logo, Confetti, buttons, hearts, stars, tab bar
    └── screens/     Splash, Home, Profile, Settings pages, All Levels, Game (preview, settings sheet, win, out of hearts)
app/src/test/.../core/LevelGeneratorTest.kt   Checks all 1500 levels
app/src/test/.../ui/ScreenshotTest.kt         Robolectric: renders every screen, plays levels end to end, tests pinch zoom
web/arrow-drift.html                          Browser version (open the file in any browser)
web/engine.js, web/validate.js                Browser engine and its 1500-level check (node validate.js ./engine.js)
```

## Build

Requirements: JDK 17 or newer and the Android SDK (platform 35).

Run all tests (checks all 1500 levels and renders the screens):

```bash
./gradlew testDebugUnitTest
```

Build an installable APK (`app/build/outputs/apk/debug/app-debug.apk`):

```bash
./gradlew assembleDebug
```

Build a minified release APK (signed with the debug key; use your own keystore before publishing to Google Play):

```bash
./gradlew assembleRelease
```

Install on a connected phone:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The application ID is `com.arrowdrift.game`; the name shown on the phone is **Arrow Lock**.
