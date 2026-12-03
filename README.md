# ARC-Abba

**Find the rule. Paint the answer.**

An Android puzzle game built from the ARC-AGI reasoning benchmark: 1,147 hand-made grid puzzles that are easy for people to reason about and famously hard for AI. Each puzzle shows a few input → output examples. Work out the hidden rule, then paint the output for the test input.

<p>
  <img src="docs/screenshots/home_dark.png" width="200" alt="Home screen">
  <img src="docs/screenshots/puzzle_dark.png" width="200" alt="Puzzle screen">
  <img src="docs/screenshots/world_dark.png" width="200" alt="World map">
  <img src="docs/screenshots/solved_dialog.png" width="200" alt="Solved">
</p>

## Install

1. On your Android phone (Android 8.0 or newer), open the [latest release](https://github.com/GumyGam/arc-abba/releases/latest).
2. Download `ARC-Abba-vX.Y.Z.apk` and open it.
3. When Android asks, allow your browser to install apps, then tap **Install**.

## How to play

- **Official ARC rules.** Each test output gets 3 tries and must match exactly, cell for cell, including its size.
- **Stars.** 3 for a first-try solve, 2 if it took two tries, 1 otherwise. A puzzle solved after a fail earns at most 1 star.
- **Four worlds**, opened in order. Solve 20 puzzles in a world to open the next one.

| World | Source | Puzzles |
|---|---|---|
| 1 · Warm-up grounds | ARC-AGI-1 training | 400 |
| 2 · The proving halls | ARC-AGI-1 evaluation | 399 |
| 3 · Deep patterns | ARC-AGI-2 training (new puzzles only) | 234 |
| 4 · The summit | ARC-AGI-2 evaluation | 114 |

- **Skips.** Puzzles open in order, and you can leave up to 3 unsolved behind you.
- **Daily puzzle and streaks.** A new daily puzzle from worlds 1 and 2 each day. Solve it on consecutive days to build your streak.
- **Easier sizing (optional).** Settings → Puzzles → *Start the answer at the correct size* starts the answer grid at the expected rows × columns, so you only paint the cells. Off by default (official rules: you set the size).
- **Tools.** Pencil (tap or drag), fill, colour picker, copy test input, clear, resize, undo and redo, and pinch-to-zoom with two fingers.
- **Languages.** English and Hebrew (עברית), right-to-left in Hebrew. Settings → Language, or follow the phone. Puzzle grids are never mirrored.
- **Themes.** Dark (default), light, or follow the system.

Puzzle order within each world is an *estimated* difficulty (grid size, colours, shape change and edit density). ARC publishes no official per-task difficulty.

## Console

A second mode: **ARC-Abba Console**, five small turn-based grid games played on a handheld-style screen with a
D-pad, an A button and a reset button (swipe and tap work too). There are no instructions: you work out each game's
rules by playing. 12 levels per game, stars for solving in the fewest moves.

| Game | Idea |
|---|---|
| Keys | Pick up keys, open the doors of the same colour, reach the exit. Keys are used up. |
| Sorter | Push each block onto the pad of its colour, one block at a time. |
| Trail | Every step paints the cell you enter; you cannot walk over wet paint. Draw the small picture. Pads change the brush colour. |
| Twins | One character moves as you press, the other moves mirrored left-right. Get both home. |
| Gridlock | Slide cars along their lanes (tap or A to choose a car) until the red car reaches the exit. |

All five games, their rules, art and every level are **original to ARC-Abba**. Levels are generated with a fixed
seed by `tools/console_levels.py` and checked by a breadth-first solver; `ConsoleLevelsTest` re-solves every level
with the app's own rules and asserts its par. No code, levels, art or names were taken from ARC Prize's ARC-AGI-3
games or from any commercial puzzle product; only common, generic game mechanics (grid movement, pushing,
sliding blocks) are used.

## Rewards

Everything is earned by playing. Nothing can be bought, and nothing is ever wagered.

- **Coins and levels.** Solving puzzles and clearing Console levels pays coins and XP; ten level titles from Newcomer to Legend.
- **Daily missions.** Three small goals a day, 30 coins each, plus a bonus chest for finishing all three.
- **Daily spin.** One free spin of the prize wheel per day. There is no stake, so a spin can only win.
- **Chests.** One every 5 wins, with a random coin prize.
- **Achievements.** 22 badges, three of them secret.
- **Hints.** Spend coins to show the answer size (15) or reveal one cell (10). Using a hint limits that puzzle to 2 stars.

## Privacy

ARC-Abba has **no internet permission**. Progress is stored only on the phone and is excluded from cloud backup. Export and Import in Settings move it between devices as a JSON file.

## Development

Requirements: JDK 17 and the Android SDK (platform 35).

```bash
./gradlew :app:testDebugUnitTest -PnoScreenshots   # fast logic tests (pure JVM)
./gradlew :app:recordRoborazziDebug                # all tests + screenshots in app/build/outputs/roborazzi
./gradlew :app:assembleDebug                       # debug APK
```

Regenerate the puzzle assets from the official repos:

```bash
python3 tools/build_puzzles.py path/to/ARC-AGI path/to/ARC-AGI-2 app/src/main/assets/puzzles
```

Layout:

- `core/`: grid, rules, editor history, progress and progression. Plain Kotlin, unit-tested.
- `data/`: asset loading, atomic progress file, settings.
- `ui/`: Jetpack Compose screens, theme, and the editable grid canvas.
- `feedback/`: synthesised sound effects (no audio files) and haptics.

### Releases

Pushing a tag `vX.Y.Z` makes the **Release** workflow run the tests, build and sign the APK, and publish it as a GitHub Release. Signing uses four repository secrets: `ARC_KEYSTORE_BASE64`, `ARC_KEYSTORE_PASSWORD`, `ARC_KEY_ALIAS` and `ARC_KEY_PASSWORD`. The keystore is never committed.

## Credits and licenses

- App code: MIT (see `LICENSE`).
- Puzzles: [ARC-AGI-1](https://github.com/fchollet/ARC-AGI) by François Chollet and [ARC-AGI-2](https://github.com/arcprize/ARC-AGI-2) by the ARC Prize Foundation, both Apache 2.0 (see `NOTICE` and `licenses/`).

ARC-Abba is an unofficial fan project and is not affiliated with or endorsed by ARC Prize.
