# Arrow Lock: Android Arrow Puzzle

Arrow Lock is a tap-away arrow puzzle for Android, written in Kotlin with Jetpack Compose. The board is covered in snake-shaped arrows. Tap an arrow and it glides forward along its own body and off the board, as long as nothing sits in its lane. If another arrow is in the way, your arrow crashes into it and you lose one of your three lives. Clear every arrow to finish the level.

All 1500 levels are built procedurally from a fixed seed per level and checked by an exact solver. A unit test regenerates and checks every one of them.

## Features

| Requirement | Implementation |
|---|---|
| 1500 levels with rising difficulty | `core/Difficulty.kt` maps each level to board size, arrow length, twistiness, coverage, silhouette and a target dependency depth |
| Easy / Hard / Expert | Levels 1–15 (1–5 tutorial) / 16–750 / 751–1500 (`Tier`); difficulty jumps at level 6 |
| Every level solvable and tested | `core/Solver.kt` (exact) + repair loop in `core/LevelGenerator.kt` + `LevelGeneratorTest` checks all 1500 |
| Unique layouts | 12 silhouettes (heart, diamond, ring, hourglass, arch, mirrored blobs…), per-level seeds; the test checks there are no duplicates |
| Three lives | Hearts pop and drain, the screen shakes, the arrow bumps and turns red, the blocker flashes |
| Hint & Grid buttons | Hint points out the safe move that frees the most other arrows. Grid toggles alignment guides. Both settings are saved |
| Smooth animations & touch effects | The arrow slides along its own path with a speed trail, touches leave a ripple, buttons squash when pressed, and screens fade and scale between each other |
| Music | Calm background loop synthesized in code (`Synth.music()`), toggled in Settings |
| Sound effects | Tap, remove (pitch rises with combos), mistake, hint, star, level complete and game over. All are synthesized in code by `audio/Synth.kt`, so there are no third-party assets |
| Level-complete screen | Full-screen blue sunburst with confetti, stars that pop in one by one, the finished picture on a card, a **New Game** button and a **Main** link |
| Auto-save | Unlocked level, stars, hints and settings are saved, plus the board in progress (removed arrows and lives), so closing the app mid-level resumes exactly where you left off |
| Responsive UI | The board scales to any screen, layouts handle edge-to-edge system bars, and level generation runs off the main thread with the next level pre-generated |

The UI follows the Figma design file "Arrow Lock – UI/UX Design" (research board, style guide, components and 8 screens).

## Rules (exact)

* Each arrow fills a chain of adjacent cells and points in the direction of its last segment.
* An arrow can leave only when every cell from its head to the board edge is empty.
* Removing arrows only ever frees lanes, so the puzzle is *monotone*. The greedy solver (keep removing any free arrow) is therefore exact: a level is solvable if and only if greedy removal clears it. The number of removal "waves" is the level's **depth** and is used as the difficulty measure.

## Generation pipeline

1. Pick the spec for the level number (size, lengths, straightness, density, silhouette).
2. Carve the silhouette mask and grow random snakes through free cells. Fill single-cell holes by extending a neighbouring snake.
3. Orient each snake so its exit lane never runs into its own body.
4. Solve. While arrows are deadlocked in a cycle, flip a deadlocked arrow. If that doesn't help, split it, and as a last resort remove it.
5. Build several candidates and keep the one whose depth is closest to the level's target.

Generation is deterministic (`Random(seedFor(level))`), so the levels the test checks are exactly the levels players get.

## Project layout

```
app/src/main/java/com/arrowdrift/game/
├── core/        Pure Kotlin game engine (no Android deps): Model, Solver, Shapes, Difficulty, LevelGenerator
├── data/        ProgressRepository: SharedPreferences persistence
├── audio/       Synth (procedural SFX → WAV) + SoundManager (SoundPool + haptics)
├── game/        GameViewModel: state machine, lives, hints, events
└── ui/
    ├── theme/       Blue-and-white palette & typography
    ├── components/  Board (Canvas renderer + animations), Confetti, buttons, hearts, stars
    └── screens/     Home, Level Select, Game (+ level-complete / out-of-lives overlays)
app/src/test/.../LevelGeneratorTest.kt   Validates all 1500 levels
app/src/test/.../ScreenshotTest.kt       Robolectric: renders every screen and plays a level end-to-end
web/                                     Browser version of the same game (single HTML file)
```

## Build

Requirements: JDK 17+ and the Android SDK (platform 35).

```bash
./gradlew testDebugUnitTest      # validates all 1500 levels
```

```bash
./gradlew assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
```

```bash
./gradlew assembleRelease        # minified APK (debug-signed; add your own keystore for Play)
```

Install on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
