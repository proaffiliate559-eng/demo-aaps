# Arrow Lock

A calm puzzle game. Each level is a picture filled with snake-shaped arrows. Tap an arrow and
it slides out along the direction it points, but only if nothing blocks its path to the edge.
Clear every arrow to finish the picture. Crash into another arrow and you lose a heart.

This folder holds:

- **The Android app** (`app/`): Kotlin, Jetpack Compose, MVVM. Application ID `com.arrowlock.game`.
- **A browser version** (`web/arrow-drift.html`): one self-contained HTML file with the same engine, so
  every level is identical to the app's.
- **A level validator** (`web/validate-levels.mjs`): a Node script that generates and checks all 1500 levels.

## Features

- 1500 levels made by code, fully deterministic: the same level number always gives the same board, on every device.
- Three tiers: **Easy** (levels 1–5, the tutorial), **Hard** (6–300) and **Expert** (301–1500).
  Arrow counts are 3, 4, 5, 6, 8 for levels 1–5, then jump to 28 long arrows at level 6 and grow to 120.
- **Danger levels**: every 5th level from level 10 on has 30% more arrows (up to 150) and longer
  chains of blocked arrows. They show a red Danger badge.
- 15 picture shapes (heart, star, cat, house, gem, and more). A new shape every level, never the same twice in a row.
- Every level is checked to be solvable when it is generated.
- 3 hearts per level. 3 hints per level on levels 1–5, then 1 per level (a hint shows the arrow
  that frees the most others).
- Pinch to zoom, drag to pan, "Fit" to reset the view. Optional grid.
- Daily Challenges: a calendar with one Expert level per day, kept separate from main progress.
- Stars (3 for no crashes, 2 for one, 1 for two), confetti and a sunburst win screen.
- Sound effects and background music are synthesised in code: there are no audio files.
- Vibration on taps and crashes.
- **Android app: banner ads (Google AdMob)** at the bottom of every screen except the splash and
  win screens, with Google's consent form (UMP) where the law requires it. See "Ads" below.
- **Rewarded video ads** (opt-in): when the level's hints are used up, watch a video for 1 more hint;
  in the Out of Hearts dialog, watch a video to keep the board and continue with 1 heart (once per try).
- Progress is stored on the device only (SharedPreferences in the app, localStorage in the browser).
  No accounts and no analytics of our own. The browser version has no ads and no network use.
- Respects the system "remove animations" setting.

## Project structure

```
arrow-lock/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/arrowlock/game/
│       │   │   ├── MainActivity.kt          splash API, view model factory, back handling, music lifecycle, ads
│       │   │   ├── ads/                     AdsManager (consent + SDK start), BannerAd (adaptive banner)
│       │   │   ├── core/                    pure Kotlin engine (no Android imports)
│       │   │   │   ├── Model.kt             Level, Dir, Tier, Mulberry32 PRNG
│       │   │   │   ├── Difficulty.kt        seeds, tiers, arrow counts, board size, daily level
│       │   │   │   ├── Shapes.kt            the 15 picture shapes
│       │   │   │   ├── LevelGenerator.kt    level generation, fingerprints, validation
│       │   │   │   └── Solver.kt            wave solver, free arrows, hints
│       │   │   ├── data/                    ProgressRepository + SharedPreferences store
│       │   │   ├── audio/                   Synth (sound effects), SoundManager, MusicGenerator, MusicPlayer
│       │   │   ├── game/                    GameViewModel, game state, haptics
│       │   │   └── ui/
│       │   │       ├── theme/               colours, fonts, theme
│       │   │       ├── components/          board, controls, icons, logo, confetti
│       │   │       ├── screens/             Splash, Home, Daily, Profile, Settings, How to play,
│       │   │       │                        Privacy, Game, Win
│       │   │       └── AppRoot.kt           screen switching, tab bar, toasts
│       │   └── res/                         adaptive icon (with monochrome layer), splash theme, fonts
│       └── test/                            JUnit + Robolectric tests (see below)
├── gradle/libs.versions.toml               dependency versions
├── gradlew, gradlew.bat, gradle/wrapper/    Gradle wrapper (Gradle 9.9.3)
├── keystore.properties.example
├── admob.properties.example         template for your AdMob IDs
├── licenses/                                SIL Open Font License for Sora and DM Sans
└── web/
    ├── arrow-drift.html                     browser version (open it directly)
    └── validate-levels.mjs                  checks all 1500 levels
```

## How levels are generated

Levels are not stored. Each one is built from its number every time it is needed:

1. **Seed.** `seed = (n * 2654435761) XOR 0x5bd1e995` (32-bit), fed to a mulberry32 random generator.
   The Kotlin and JavaScript versions produce exactly the same numbers.
2. **Size and count.** Arrow count is 3, 4, 5, 6, 8 for levels 1–5, then `round(28 + 92 * f^0.55)`
   where `f` runs from 0 to 1 across the remaining levels. Danger levels (every 5th level from 10)
   get 30% more, capped at 150. The board has about 8 cells per arrow, up to 28×38, and only
   pictures with at least 3.8 cells per arrow are used.
3. **Picture.** A shape is chosen from a shuffled order per block of levels (never the same as the
   previous level, and only shapes big enough for the arrow count). The shape is "carved" out of
   the grid to give the playable cells.
4. **Arrows.** Random paths are grown to fill every cell of the picture, then each path is given
   a direction. A repair loop flips, splits or removes arrows until the board can be solved, then
   arrows are joined or split until the count is exact. Finally arrows grow into the empty cells
   left in the picture (shortest first, only while the board stays solvable), so arrows average
   about 5 cells. A hardening pass then flips arrows around whenever that makes the chains
   longer or leaves fewer arrows free at the start, again only while the board stays solvable.
5. **Difficulty.** Up to 16 candidate boards are built and the solver measures each one's *depth*
   (how many rounds of "remove every free arrow" it takes to clear it). The candidate closest to the
   tier's target depth wins. Danger levels aim 5 waves deeper.
6. **Check.** Every level is verified: arrows stay inside the picture and never overlap, every
   arrow is a connected path that does not point back into itself, the count is exact, and the
   board is solvable.

Each level has a fingerprint (an FNV-1a hash of its layout). `app/src/test/resources/level-fingerprints.txt`
holds the fingerprints of all 1500 levels made by the browser engine, and a unit test checks that
the Kotlin engine produces the same 1500.

To check every level with Node (18 or newer):

```bash
node web/validate-levels.mjs
```

Options: `--from 1 --to 100` to check a range, `--fingerprints out.txt` to write fingerprints.

## Run in Android Studio

1. Install a current Android Studio with JDK 17 or newer and Android SDK platform 36.
2. **File → Open** and choose the `arrow-lock` folder. Let Gradle sync (it downloads the wrapper and dependencies).
3. Pick a device or emulator (Android 8.0 / API 26 or newer) and press **Run**.

From the command line:

```bash
./gradlew installDebug
```

## Tests

```bash
./gradlew testDebugUnitTest
```

| Test | What it checks |
| --- | --- |
| `core/LevelGeneratorTest` | All 1500 levels are valid, solvable and have the exact arrow count; fingerprints match the browser engine; arrow counts, tiers, seeds, daily levels, hints, PRNG reference values. |
| `data/ProgressRepositoryTest` | Saving and loading progress, stars, boards and daily results; corrupt data is ignored; reset keeps settings. |
| `audio/SynthTest` | Every sound is audible and does not clip; combos raise the pitch; music fades in. |
| `game/GameViewModelTest` | Winning, stars, crashes, Out of Hearts, hints, resuming, daily challenges, calendar limits, back navigation, settings, tapping. |
| `ui/ScreensTest` (Robolectric) | Renders every screen and plays through levels 1 and 2, hints, grid, the game settings sheet, Out of Hearts, and a daily challenge. |
| `ui/MainActivityTest` (Robolectric) | Launches the real activity through the splash screen to Home and starts a game. |

## Release build for Google Play

### 1. Create an upload key (once)

```bash
keytool -genkeypair -v -keystore upload-keystore.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```

Keep this file and its passwords safe and backed up. Never commit them (`.gitignore` already
excludes `*.jks` and `keystore.properties`).

### 2. Point the build at it

```bash
cp keystore.properties.example keystore.properties
```

Edit `keystore.properties` with the store file path (relative to the project root), the
passwords and the alias. Without this file, release builds are signed with the debug key, which
Google Play does not accept.

### 3. Build the app bundle

```bash
./gradlew bundleRelease
```

The bundle is written to `app/build/outputs/bundle/release/app-release.aab`. Release builds are
minified and resource-shrunk with R8.

### Pre-upload checklist

- [ ] **Application ID** is `com.arrowlock.game` (in `app/build.gradle.kts`). It can never change after the first upload.
- [ ] **versionCode** goes up by one for every upload; update **versionName** too.
- [ ] `keystore.properties` exists and the bundle is signed with your upload key (enrol in Play App Signing).
- [ ] Run `./gradlew testDebugUnitTest` and play a few levels on a real device, with sound, music and vibration.
- [ ] `admob.properties` holds your real App ID, banner ad unit ID and rewarded ad unit ID (otherwise release
      builds use test IDs; the build prints a warning for each one missing).
- [ ] **Privacy policy URL**: Play and AdMob require one. Host the text from the in-app Privacy policy page
      (Profile → Settings → Privacy policy) on a public web page and enter its URL in Play Console.
- [ ] **Ads**: in Play Console → App content → Ads, answer **Yes, my app contains ads**.
- [ ] **Advertising ID**: in App content → Advertising ID, answer **Yes** and tick **Advertising or marketing**.
- [ ] **Data safety form**: because of AdMob, declare that the app **collects and shares** *Device or other IDs*
      (advertising ID) and *App interactions*, and that it may collect *Approximate location* (from the IP
      address), for **Advertising or marketing**, **Analytics** and **Fraud prevention, security and compliance**.
      Data is encrypted in transit; users cannot request deletion through the app (they reset the
      advertising ID in Google settings). Check Google's current guide for the AdMob SDK before you submit:
      developers.google.com/admob/android/privacy/play-data-disclosure
- [ ] **Target audience**: the privacy policy says the game is *not directed at children under 13*. If you pick an
      audience that includes children, you must also follow the Families policy and change the ad settings.
- [ ] **Content rating** questionnaire (no violence, no user content, no purchases, contains ads).
- [ ] Store listing: icon (512×512), feature graphic (1024×500), at least 2 phone screenshots, short and full description.
- [ ] Target API level 36 meets the current Play requirement.

## Ads (Google AdMob, Android only)

### Banner

The app shows one anchored adaptive banner at the bottom of the screen (above the tab bar on
Home, Daily and Profile; below the Hint and Grid buttons in a game, separated by a gap and a line).
There is no banner on the splash screen or the win screen.

### Set up your IDs

1. In [AdMob](https://admob.google.com), **Apps → Add app → Android**, and link it to
   `com.arrowlock.game` once the app is on Google Play.
2. **Ad units → Add ad unit → Banner**. Copy the ad unit ID (`ca-app-pub-…/…`).
3. Copy the App ID from **App settings** (`ca-app-pub-…~…`).
4. Edit `admob.properties` in the project root (start from `admob.properties.example`) and paste
   `appId`, `bannerId` and `rewardedId`. The IDs are not secret, so this file is committed.
   The rewarded unit `ca-app-pub-7896030058246650/8723511160` is already in it; the App ID and
   banner unit are still to be added.

Any ID missing from `admob.properties` falls back to Google's sample ID (the build prints a
warning), and those only show test ads. Your real ad units only serve with your real App ID.
**Debug builds always use the test banner and rewarded units**, so you never click your own live ads
(that can get an AdMob account suspended). Release builds use your IDs.

### Rewarded video

`AdsManager` keeps one rewarded ad loaded (it retries every minute if none is available) and loads
the next one after each show. The game never starts a video by itself: the player taps
**Watch ad: +1 hint** (after tapping the Hint button marked **AD**) or **Watch ad: +1 heart** in
the Out of Hearts dialog. The reward is given only if the video is watched to the end. The
heart revive works once per try; Try Again resets it.

### Consent (GDPR)

`AdsManager` asks Google's User Messaging Platform for consent at startup. In the EEA, the UK and
Switzerland it shows Google's consent form, then starts the ads SDK; elsewhere ads start right away.
For the form to appear you must create a **GDPR message** in AdMob → **Privacy & messaging**.
When the user is in a region that needs it, **Settings → Ad privacy choices** reopens the form.

### Files

- `app/src/main/java/com/arrowlock/game/ads/AdsManager.kt`: consent, SDK start, privacy options, rewarded ads.
- `app/src/main/java/com/arrowlock/game/game/GameViewModel.kt`: `watchAdForHint`, `watchAdToContinue`.
- `app/src/main/java/com/arrowlock/game/ads/BannerAd.kt`: the adaptive banner composable.
- `app/src/main/AndroidManifest.xml`: `INTERNET` permission and the AdMob App ID (`${admobAppId}`).
- `app/build.gradle.kts`: reads `admob.properties`, sets `BuildConfig.BANNER_AD_UNIT_ID` and `REWARDED_AD_UNIT_ID`.

## Browser version

Open `web/arrow-drift.html` in any modern browser. It needs no server and no network: fonts, engine
and sounds are all inside the file. Progress is kept in the browser's localStorage.

## Fonts

Sora and DM Sans are bundled under the SIL Open Font License 1.1 (see `licenses/`).
