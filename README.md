# ARC-Abba

**The test they give the AI. Now it's your turn.**

An Android puzzle game made from the ARC-AGI benchmark, the reasoning test designed to measure AI: 1,147 hand-made grid puzzles with no words and no maths. Each puzzle shows a few input → output examples. Work out the hidden rule, then paint the output for the test input. Offline, no ads, no tracking, no accounts.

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
- **Five worlds.** World 0 teaches the basics and is optional. From world 1 on, solve 20 puzzles in a world to open the next one.

| World | Source | Puzzles |
|---|---|---|
| 0 · First steps | 14 taught puzzles, one simple idea each, with a one-line prompt (optional) | 14 |
| 1 · Warm-up grounds | ARC-AGI-1 training | 386 |
| 2 · The proving halls | ARC-AGI-1 evaluation | 399 |
| 3 · Deep patterns | ARC-AGI-2 training (new puzzles only) | 234 |
| 4 · The summit | ARC-AGI-2 evaluation | 114 |

- **Skips.** Puzzles open in order, and you can leave up to 3 unsolved behind you.
- **Daily trio and streaks.** An easy, a medium and a hard puzzle every day, with bonus coins. Any win keeps your streak. Every 7 streak days earns a streak freeze (up to 2) that covers a missed day automatically.
- **Symbols on colours.** Every colour also has a shape, so colour is never the only clue (Settings → Display). Long-press a palette colour to highlight it on every grid.
- **Feel.** Each colour plays its own note as you paint; cells pop, fills ripple, and a solve sends a wave across the grid.
- **Stats and sharing.** A stats page with a 5-week calendar, and a spoiler-free share text for daily results (through the Android share sheet; the app itself stays offline).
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

## Sudoku

**1,000 Sudoku puzzles in 8 packs**: Mini 6×6, Beginner, Easy, Medium, Hard, Expert, Master and Diagonal (both long
diagonals hold every digit once). Each puzzle has exactly one solution, and the packs are graded by the hardest
solving technique a person needs, from simple singles up to X-Wing, XY-Wing and Swordfish. Every puzzle can be solved
by logic alone, with no guessing.

- **Daily Sudoku**, generated on the phone from the date. It gets harder as the week goes on (Monday is Easy, Sunday
  is Expert). A month calendar tracks solved days and awards bronze, silver and gold trophies.
- **Play features**: notes (pencil marks), auto notes, notes cleared automatically when a digit is placed, undo,
  erase, and highlighting of the row, column, box and same digits. The number pad shows how many of each digit are
  left. There is a pause button, and the game is saved, so leaving the screen never loses work.
- **Teaching hints** (5 coins): the hint names the technique, highlights the cells it uses, explains the step and
  then fills in the digit.
- **Mistakes**: a wrong digit shows in red. Three mistakes end the game, unless you spend 15 coins to keep going.
  The limit can be turned off in Settings.
- **Rewards**: 1 to 3 stars, best times, coins and XP. There are two new daily missions and eight new achievements,
  one of them secret.

The puzzles were generated by `SudokuPackGen` (`./gradlew :app:testDebugUnitTest -PgenSudoku --tests '*SudokuPackGen'`).
`SudokuPacksTest` checks every bundled puzzle: that it has one solution, can be solved by logic and is in the right
pack.

## Arcade

Three action games, all original to this app (their own names, characters, art, levels and music), drawn and
animated in code with no image or sound files:

- **Reef Dive.** Abba dives from a boat down a 150 m reef. Drag to swim, hold the round button to shoot bubbles that
  catch fish, and get back up before the air runs out. Twelve kinds of fish live at different depths, plus jellyfish
  and sharks to avoid, air vents, treasure chests and one rare golden fish. Fish pay pearls, and pearls upgrade the
  tank, fins, bubble net, bag and suit. A fish book tracks every kind caught.
- **Beat Hop.** A one-tap runner with 8 levels. The hero moves four tiles per beat and a jump lasts exactly one beat,
  so the obstacles sit on the music. The music itself is written by a small synthesiser in the app
  (`feedback/Music.kt`). Crashing restarts at once. Each level hides three gems. `RunnerTest` proves every level can
  be finished, including with taps that are up to 50 ms late.
- **Backgammon.** The traditional game with the full rules (bar, hitting, bearing off, forced dice, gammon and
  backgammon scoring; no doubling cube). Play the computer on Easy, Medium or Hard, or a friend on the same phone.

**Collection.** Nineteen skins for the Beat Hop hero, the diver, the Backgammon board and the dice. Most are bought
with coins; four come only from achievements.

**More prizes.** A daily gift track (seven gifts, the seventh with a chest), four new daily missions, twenty new
achievements (four secret), a rebuilt prize wheel and chest opening with coins that fly to the counter, and a short
animated opening. There is an easter egg on the Home screen.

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
- Font: [Rubik](https://github.com/googlefonts/rubik), SIL Open Font License 1.1 (see `licenses/Rubik-OFL.txt`).
- Puzzles: [ARC-AGI-1](https://github.com/fchollet/ARC-AGI) by François Chollet and [ARC-AGI-2](https://github.com/arcprize/ARC-AGI-2) by the ARC Prize Foundation, both Apache 2.0 (see `NOTICE` and `licenses/`).

ARC-Abba is an unofficial fan project and is not affiliated with or endorsed by ARC Prize.
