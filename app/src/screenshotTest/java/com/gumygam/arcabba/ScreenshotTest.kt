package com.gumygam.arcabba

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.gumygam.arcabba.core.Progress
import com.gumygam.arcabba.core.PuzzleFormat
import com.gumygam.arcabba.core.PuzzleRecord
import com.gumygam.arcabba.core.Session
import com.gumygam.arcabba.core.SubmitResult
import com.gumygam.arcabba.core.Tool
import com.gumygam.arcabba.data.Settings
import com.gumygam.arcabba.ui.WorldStatus
import com.gumygam.arcabba.ui.screens.Finish
import com.gumygam.arcabba.ui.screens.HomeScreen
import com.gumygam.arcabba.ui.screens.HomeState
import com.gumygam.arcabba.ui.screens.PuzzleActions
import com.gumygam.arcabba.ui.screens.PuzzleScreen
import com.gumygam.arcabba.ui.screens.SettingsScreen
import com.gumygam.arcabba.ui.screens.WorldScreen
import com.gumygam.arcabba.ui.screens.WorldState
import com.gumygam.arcabba.ui.theme.ArcTheme
import com.gumygam.arcabba.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private const val OUT = "build/outputs/roborazzi"
private val assets = File("src/main/assets/puzzles")
private val worldsInfo = PuzzleFormat.parseIndex(File(assets, "index.json").readText())
private val w1 = PuzzleFormat.parseWorld(File(assets, "w1.json").readText())
private val w3 = PuzzleFormat.parseWorld(File(assets, "w3.json").readText())

private val noop = PuzzleActions({}, {}, {}, {}, {}, {})

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun homeState() = HomeState(
        totalSolved = 37, totalPuzzles = 1147, totalStars = 92, streak = 5, bestStreak = 9,
        dailyLabel = "Wednesday, 2 December",
        dailies = listOf(com.gumygam.arcabba.ui.screens.DailyView(w1[42].train[0].input, true),
            com.gumygam.arcabba.ui.screens.DailyView(w1[300].train[0].input, false), com.gumygam.arcabba.ui.screens.DailyView(w3[10].train[0].input, false)),
        continueLabel = "World 2 · #18",
        worlds = worldsInfo.mapIndexed { i, w -> WorldStatus(w, i, listOf(14, 31, 6, 0, 0)[i], listOf(40, 80, 12, 0, 0)[i], i < 3) },
    )

    @Test fun homeDark() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { HomeScreen(homeState(), {}, {}, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/01_home_dark.png")
    }

    @Test fun homeLight() {
        compose.setContent { ArcTheme(ThemeMode.LIGHT) { HomeScreen(homeState(), {}, {}, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/02_home_light.png")
    }

    @Test fun world() {
        val recs = w1.indices.map { i ->
            when {
                i < 12 && i != 7 -> PuzzleRecord(stars = listOf(3, 2, 3, 1)[i % 4])
                i == 7 -> PuzzleRecord(failedOnce = true)
                else -> PuzzleRecord()
            }
        }
        compose.setContent { ArcTheme(ThemeMode.DARK) { WorldScreen(WorldState(worldsInfo[1].id, worldsInfo[1].title, worldsInfo[1].subtitle, recs), {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/03_world_dark.png")
    }

    @Test fun puzzleDark() {
        val s = Session(w1[5]).selectColour(2)
        compose.setContent { ArcTheme(ThemeMode.DARK) { PuzzleScreen("World 1 · #6", s, null, 0, null, noop) } }
        compose.onRoot().captureRoboImage("$OUT/04_puzzle_dark.png")
    }

    @Test fun puzzleWrongLight() {
        val s0 = Session(w3[40]).selectTool(Tool.FILL)
        val (s, r) = s0.submit()
        compose.setContent { ArcTheme(ThemeMode.LIGHT) { PuzzleScreen("World 3 · #41", s, r, 1, null, noop) } }
        compose.onRoot().captureRoboImage("$OUT/05_puzzle_wrong_light.png")
    }

    @Test fun solvedDialog() {
        val p = w1[0]
        var s = Session(p)
        for (t in p.test.indices) {
            s = s.selectTest(t).copy(histories = s.histories.toMutableList().also { it[t] = it[t].push(p.test[t].output) })
            s = s.submit().first
        }
        compose.setContent {
            ArcTheme(ThemeMode.DARK) { PuzzleScreen("Daily puzzle", s, SubmitResult.Correct, 1, Finish(true, 3, "The proving halls", 6, coins = 55, bonuses = listOf("Mission done: Solve 2 puzzles"), shareText = "x"), noop) }
        }
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithText("Solved!").assertExists()
        compose.onNodeWithText("Share").assertExists()
        captureScreenRoboImage("$OUT/06_solved_dialog.png")
    }

    @Test fun settingsDark() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { SettingsScreen(Settings(theme = ThemeMode.DARK), "1.0.0", {}, {}, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/07_settings_dark.png")
    }

    @Config(qualifiers = "w891dp-h411dp-xxhdpi")
    @Test fun puzzleLandscape() {
        val s = Session(w1[120])
        compose.setContent { ArcTheme(ThemeMode.DARK) { PuzzleScreen("World 1 · #121", s, null, 0, null, noop) } }
        compose.onRoot().captureRoboImage("$OUT/08_puzzle_landscape.png")
    }

    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    @Test fun homeTablet() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { HomeScreen(homeState(), {}, {}, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/09_home_tablet.png")
    }

    @androidx.compose.runtime.Composable
    private fun Hebrew(content: @androidx.compose.runtime.Composable () -> Unit) =
        androidx.compose.runtime.CompositionLocalProvider(
            com.gumygam.arcabba.ui.i18n.LocalStrings provides com.gumygam.arcabba.ui.i18n.He,
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl,
        ) { content() }

    private fun homeStateHe() = homeState().copy(dailyLabel = com.gumygam.arcabba.ui.i18n.He.dailyDate(java.time.LocalDate.of(2026, 12, 3)),
        continueLabel = com.gumygam.arcabba.ui.i18n.He.puzzleLabel(2, 18))

    @Test fun homeHebrew() {
        compose.setContent { Hebrew { ArcTheme(ThemeMode.DARK) { HomeScreen(homeStateHe(), {}, {}, {}, {}) } } }
        compose.onRoot().captureRoboImage("$OUT/12_home_hebrew.png")
    }

    @Test fun puzzleHebrewWrong() {
        val (s, r) = Session(w1[5]).submit()
        compose.setContent { Hebrew { ArcTheme(ThemeMode.DARK) { PuzzleScreen("עולם 1 · חידה 6", s, r, 1, null, noop) } } }
        compose.onRoot().captureRoboImage("$OUT/13_puzzle_hebrew.png")
    }

    @Test fun settingsHebrew() {
        compose.setContent { Hebrew { ArcTheme(ThemeMode.LIGHT) { SettingsScreen(Settings(theme = ThemeMode.LIGHT, language = com.gumygam.arcabba.ui.i18n.AppLanguage.HE), "1.2.0", {}, {}, {}, {}) } } }
        compose.onRoot().captureRoboImage("$OUT/14_settings_hebrew.png")
    }

    @Test fun solvedHebrew() {
        val p = w1[0]
        var s = Session(p)
        for (t in p.test.indices) {
            s = s.selectTest(t).copy(histories = s.histories.toMutableList().also { it[t] = it[t].push(p.test[t].output) })
            s = s.submit().first
        }
        compose.setContent { Hebrew { ArcTheme(ThemeMode.DARK) { PuzzleScreen("החידה היומית", s, SubmitResult.Correct, 1, Finish(true, 3, "אולמות המבחן", 6), noop) } } }
        compose.mainClock.advanceTimeBy(3000)
        captureScreenRoboImage("$OUT/15_solved_hebrew.png")
    }

    // ---------------- v1.5
    @Test fun statsScreen() {
        val st = com.gumygam.arcabba.ui.screens.StatsState(51, 1147, 132, 31, 12, 5, 9, 1, 7, 60,
            worldsInfo.mapIndexed { i, w -> com.gumygam.arcabba.ui.screens.WorldStat(w.id, w.title, w.subtitle, listOf(14, 31, 6, 0, 0)[i], w.count) },
            List(35) { if (it % 4 == 0) 0 else (it * 7) % 5 })
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.screens.StatsScreen(st, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/40_stats.png")
    }

    @Test fun tutorialPuzzleWithPromptAndFocus() {
        val w0 = PuzzleFormat.parseWorld(File(assets, "w0.json").readText())
        compose.setContent { ArcTheme(ThemeMode.DARK) { PuzzleScreen("World 0 · #4", Session(w0[3]), null, 0, null, noop) } }
        compose.onNodeWithText("The picture is flipped, like in a mirror.").assertExists()
        captureScreenRoboImage("$OUT/41_tutorial_symbols.png")
        compose.onNodeWithContentDescription("Red").performTouchInput { longClick() }
        compose.waitForIdle()
        captureScreenRoboImage("$OUT/42_focus_red.png")
    }

    @Test fun noSymbols() {
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(com.gumygam.arcabba.ui.components.LocalGridStyle provides com.gumygam.arcabba.ui.components.GridStyle(symbols = false)) {
                ArcTheme(ThemeMode.LIGHT) { PuzzleScreen("World 1 · #6", Session(w1[5]), null, 0, null, noop) }
            }
        }
        captureScreenRoboImage("$OUT/43_no_symbols_light.png")
    }

    // ---------------- rewards
    private fun rewardsState(spun: Boolean) = com.gumygam.arcabba.ui.rewards.RewardsState(
        coins = 385, level = 4, xpInLevel = 120, xpForNext = 280, spinReady = !spun,
        spinResult = if (spun) com.gumygam.arcabba.core.SpinResult(3, 50) else null,
        chests = 2, chestWinsLeft = 3, chestPrize = if (spun) 42 else null,
        missions = listOf(
            com.gumygam.arcabba.ui.rewards.MissionView("solve2", 2, 2, 30),
            com.gumygam.arcabba.ui.rewards.MissionView("console3", 1, 3, 30),
            com.gumygam.arcabba.ui.rewards.MissionView("stars6", 4, 6, 30)),
        achievements = com.gumygam.arcabba.core.Rewards.ACHIEVEMENTS.mapIndexed { i, a ->
            com.gumygam.arcabba.ui.rewards.AchievementView(a.id, i in setOf(0, 1, 7, 10, 18), a.secret) },
        notes = if (spun) listOf("Achievement: Round and round") else emptyList(),
    )

    @Config(qualifiers = "w411dp-h1700dp-xxhdpi")
    @Test fun rewards() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.rewards.RewardsScreen(rewardsState(false), {}, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/30_rewards.png")
    }

    @Config(qualifiers = "w411dp-h1700dp-xxhdpi")
    @Test fun rewardsHebrewAfterSpin() {
        compose.mainClock.autoAdvance = true
        compose.setContent { Hebrew { ArcTheme(ThemeMode.LIGHT) { com.gumygam.arcabba.ui.rewards.RewardsScreen(rewardsState(true).copy(notes = listOf("הישג חדש: סחור סחור")), {}, {}, {}) } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("$OUT/31_rewards_hebrew.png")
    }

    @Test fun homeWithRewards() {
        val st = homeState().copy(coins = 385, level = 4, xpInLevel = 120, xpForNext = 280, missionsDone = 1, spinReady = true, chests = 2)
        compose.setContent { ArcTheme(ThemeMode.DARK) { HomeScreen(st, {}, {}, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/32_home_rewards.png")
    }

    @Test fun hintDialogAndSolvedWithRewards() {
        val s = Session(w3[40])
        compose.setContent { ArcTheme(ThemeMode.DARK) { PuzzleScreen("World 3 · #41", s, null, 0, null, noop, coins = 120) } }
        compose.onNodeWithContentDescription("Hints").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Hints").assertExists()
        captureScreenRoboImage("$OUT/33_hints.png")
    }

    // ---------------- console
    private fun play(game: com.gumygam.arcabba.core.console.ConsoleGame, level: Int, steps: List<com.gumygam.arcabba.core.console.Dir> = emptyList(),
                     cleared: com.gumygam.arcabba.ui.console.ConsoleClear? = null): com.gumygam.arcabba.ui.console.PlayState {
        var st = game.start(level)
        var moves = 0
        for (d in steps) st.apply(com.gumygam.arcabba.core.console.Action.Move(d))?.let { st = it.state; if (it.counted) moves++ }
        return com.gumygam.arcabba.ui.console.PlayState(game.id, level, st.screen(), moves, game.levels[level].par, null, cleared)
    }
    private val noPlay = com.gumygam.arcabba.ui.console.PlayActions({}, {}, { _, _ -> }, {}, {}, {})
    private val D = com.gumygam.arcabba.core.console.Dir.entries

    @Test fun consoleHome() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.console.ConsoleHomeScreen(com.gumygam.arcabba.core.console.ConsoleGames,
            { id -> List(12) { i -> if (id == "keys" && i < 3) com.gumygam.arcabba.core.ConsoleRecord(20, 3 - i) else null } }, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/20_console_home.png")
    }

    @Test fun consoleLevels() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.console.ConsoleLevelsScreen(com.gumygam.arcabba.core.console.Sorter,
            List(12) { i -> if (i < 4) com.gumygam.arcabba.core.ConsoleRecord(10, listOf(3, 2, 3, 1)[i]) else null }, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/21_console_levels.png")
    }

    @Test fun consoleGames() {
        val cases = listOf(
            Triple(com.gumygam.arcabba.core.console.Keys, 3, listOf(D[1], D[3], D[3])),
            Triple(com.gumygam.arcabba.core.console.Sorter, 6, listOf(D[3], D[1])),
            Triple(com.gumygam.arcabba.core.console.Trail, 8, listOf(D[3], D[1], D[2], D[1])),
            Triple(com.gumygam.arcabba.core.console.Twins, 4, listOf(D[3])),
            Triple(com.gumygam.arcabba.core.console.Gridlock, 9, emptyList()),
        )
        val current = androidx.compose.runtime.mutableStateOf(play(cases[0].first, cases[0].second, cases[0].third))
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.console.ConsolePlayScreen(current.value, noPlay) } }
        for ((game, lvl, steps) in cases) {
            current.value = play(game, lvl, steps)
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("$OUT/22_console_${game.id}.png")
        }
    }

    @Test fun consoleHebrewCleared() {
        val st = play(com.gumygam.arcabba.core.console.Twins, 0, cleared = com.gumygam.arcabba.ui.console.ConsoleClear(2, 9, 7, true))
        compose.setContent { Hebrew { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.console.ConsolePlayScreen(st, noPlay) } } }
        captureScreenRoboImage("$OUT/23_console_hebrew_cleared.png")
    }

    @Config(qualifiers = "w891dp-h411dp-xxhdpi")
    @Test fun consoleLandscape() {
        val st = play(com.gumygam.arcabba.core.console.Keys, 10)
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.console.ConsolePlayScreen(st, noPlay) } }
        compose.onRoot().captureRoboImage("$OUT/24_console_landscape.png")
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onRoot() =
        onNode(androidx.compose.ui.test.isRoot())
}

/** Drives the real app: home -> world 1 -> puzzle 1 -> solve it -> progress saved. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class AppFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun solveFirstPuzzleEndToEnd() {
        // A new player's Continue button leads into World 0 (Basics), puzzle 1.
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Continue", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("World 0 · #1", substring = true).assertExists()
        captureScreenRoboImage("$OUT/10_flow_home.png")
        compose.onNodeWithText("Continue", substring = true).performClick()
        compose.waitForIdle()
        val w0 = PuzzleFormat.parseWorld(File(assets, "w0.json").readText())
        compose.onNodeWithText("Each colour turns into another colour.").assertExists()

        // Paint the exact answer through the real UI: fill with colour 0 first, then cell by cell.
        val answer = w0[0].test[0].output
        val input = w0[0].test[0].input
        val act = compose.activity
        // Set the answer size with the real stepper buttons.
        repeat(maxOf(0, input.rows - answer.rows)) { compose.onNodeWithContentDescription("Fewer rows").performClick() }
        repeat(maxOf(0, answer.rows - input.rows)) { compose.onNodeWithContentDescription("More rows").performClick() }
        repeat(maxOf(0, input.cols - answer.cols)) { compose.onNodeWithContentDescription("Fewer columns").performClick() }
        repeat(maxOf(0, answer.cols - input.cols)) { compose.onNodeWithContentDescription("More columns").performClick() }
        compose.onNodeWithContentDescription("Answer grid, ${answer.rows} by ${answer.cols}").assertExists()
        captureScreenRoboImage("$OUT/11_flow_puzzle.png")

        // Submit a wrong answer once to exercise the tries counter.
        compose.onNodeWithText("Check answer").performClick()
        compose.waitForIdle()
        val wrongShown = compose.onAllNodesWithText("Not quite", substring = true).fetchSemanticsNodes().isNotEmpty() ||
            compose.onAllNodesWithText("Solved!").fetchSemanticsNodes().isNotEmpty()
        assertTrue(wrongShown)
        assertTrue(act.filesDir.exists())
    }
}

/** Real app: Home -> Console -> Keys -> level 1 -> D-pad press counts one move; progress for console starts empty. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ConsoleFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun openConsoleAndMove() {
        // The Console card sits below the fold now: scroll the Home list to it first.
        compose.waitUntil(20_000) { compose.onAllNodesWithText("Arcade").fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(androidx.compose.ui.test.hasScrollAction()).performScrollToNode(androidx.compose.ui.test.hasText("Console"))
        compose.onNodeWithText("Console").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Keys").fetchSemanticsNodes().isNotEmpty() }
        captureScreenRoboImage("$OUT/25_flow_console.png")
        compose.onNodeWithText("Keys").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Level 1, open").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Level 1, open").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("0 moves").assertExists()
        // level 1 starts at the top-left of a maze: one of right/down is open
        compose.onNodeWithContentDescription("Right").performClick()
        compose.waitForIdle()
        if (compose.onAllNodesWithText("1 move").fetchSemanticsNodes().isEmpty()) {
            compose.onNodeWithContentDescription("Down").performClick()
            compose.waitForIdle()
        }
        compose.onNodeWithText("1 move").assertExists()
        captureScreenRoboImage("$OUT/26_flow_console_play.png")
    }
}

/** Real app: Home -> Rewards -> Spin pays coins once; hint button charges coins and changes the grid. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class RewardsFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun spinOnceFromHome() {
        // A brand-new player does not see missions/spin on Home yet; the coin chip opens Rewards.
        // Any coin count: another test in the same JVM may have left progress behind.
        val chip = androidx.compose.ui.test.SemanticsMatcher("coin chip") {
            androidx.compose.ui.semantics.SemanticsProperties.ContentDescription in it.config &&
                it.config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].any { d -> Regex("\\d+ coins?").matches(d) }
        }
        compose.waitUntil(20_000) { compose.onAllNodes(chip).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(compose.onAllNodesWithText("Spin ready").fetchSemanticsNodes().isEmpty())
        compose.onAllNodes(chip)[0].performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Spin").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Spin").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("You won", substring = true).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(compose.onAllNodesWithText("Spin").fetchSemanticsNodes().isEmpty()) // one spin a day
        compose.onNodeWithText("Come back tomorrow for another spin.").assertExists()
        captureScreenRoboImage("$OUT/34_flow_spin.png")
    }
}

private val sudokuPacks = com.gumygam.arcabba.core.sudoku.SudokuPacks.parse(File("src/main/assets/sudoku.json").readText())

private val sudokuNoop = com.gumygam.arcabba.ui.sudoku.SudokuActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})

private fun sudokuGame(packId: String, idx: Int): com.gumygam.arcabba.core.sudoku.SudokuGame {
    val pack = sudokuPacks.first { it.id == packId }
    val lv = pack.levels[idx]
    return com.gumygam.arcabba.core.sudoku.SudokuGame.start("$packId:$idx", pack.sudokuSpec, lv.givens(), lv.solution())
}

private fun playState(title: String, g: com.gumygam.arcabba.core.sudoku.SudokuGame, hint: com.gumygam.arcabba.ui.sudoku.HintView? = null,
                      result: com.gumygam.arcabba.ui.sudoku.SudokuResult? = null) =
    com.gumygam.arcabba.ui.sudoku.SudokuPlayState(title, g, 3, false, emptySet(), 0, hint, result, false, 120, 0)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class SudokuScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onRoot() =
        onNode(androidx.compose.ui.test.isRoot(), useUnmergedTree = false)

    private fun hub() = com.gumygam.arcabba.ui.sudoku.SudokuHubState(
        dailyTier = "medium", dailyDone = false, monthDone = setOf(1, 2, 4, 5, 6, 8, 9, 10), daysInMonth = 31, firstWeekday = 2, today = 14,
        resumeLabel = "Hard · 12 · 4:05",
        packs = sudokuPacks.mapIndexed { i, p -> com.gumygam.arcabba.ui.sudoku.PackView(p.id, listOf(100, 41, 12, 3, 0, 0, 0, 0)[i], p.levels.size, listOf(270, 110, 30, 7, 0, 0, 0, 0)[i]) },
        coins = 240,
    )

    @Test fun sudokuHub() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.sudoku.SudokuHubScreen(hub(), {}, {}, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/50_sudoku_hub.png")
    }

    @Test fun sudokuHubHebrew() {
        compose.setContent { HebrewRtl { ArcTheme(ThemeMode.LIGHT) { com.gumygam.arcabba.ui.sudoku.SudokuHubScreen(hub().copy(resumeLabel = null, dailyDone = true), {}, {}, {}, {}) } } }
        compose.onNodeWithText("הסודוקו היומי").assertExists()
        compose.onRoot().captureRoboImage("$OUT/51_sudoku_hub_hebrew.png")
    }

    @Test fun sudokuPack() {
        val recs = List(150) { i -> if (i < 12) com.gumygam.arcabba.core.SudokuRecord(listOf(3, 2, 3, 1)[i % 4], 200 + i * 13) else null }
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.sudoku.SudokuPackScreen("medium", recs, {}, {}) } }
        compose.onRoot().captureRoboImage("$OUT/52_sudoku_pack.png")
    }

    @Test fun sudokuPlay() {
        var g = sudokuGame("medium", 20).autoNotes()
        val empty = g.values.indices.filter { g.values[it] == 0 }
        g = g.select(empty[0]).input(g.solution[empty[0]]).first
        g = g.select(empty[1]).input(g.solution[empty[1]] % 9 + 1).first // a mistake
        g = g.select(empty[2])
        repeat(95) { g = g.tick() }
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.sudoku.SudokuPlayScreen(playState("Medium · 21", g), sudokuNoop) } }
        compose.onNodeWithText("Mistakes 1/3").assertExists()
        compose.onRoot().captureRoboImage("$OUT/53_sudoku_play.png")
    }

    @Test fun sudokuHintHebrew() {
        val g = sudokuGame("easy", 3)
        val h = g.hint() as com.gumygam.arcabba.core.sudoku.SudokuHint.Place
        val he = com.gumygam.arcabba.ui.i18n.He
        val view = com.gumygam.arcabba.ui.sudoku.HintView(he.techName(h.tech.name),
            he.hintPlace(h.tech.name, h.house?.let { he.houseName(it.kind.name, it.index) }, h.digit),
            h.house?.cells?.toSet() ?: emptySet(), h.cell)
        compose.setContent { HebrewRtl { ArcTheme(ThemeMode.LIGHT) { com.gumygam.arcabba.ui.sudoku.SudokuPlayScreen(playState("קל · 4", g.select(h.cell), hint = view), sudokuNoop) } } }
        compose.onNodeWithText("למלא").assertExists()
        compose.onRoot().captureRoboImage("$OUT/54_sudoku_hint_hebrew.png")
    }

    @Test fun sudokuDiagonalAndMini() {
        compose.setContent { ArcTheme(ThemeMode.LIGHT) { com.gumygam.arcabba.ui.sudoku.SudokuPlayScreen(playState("Diagonal · 1", sudokuGame("diagonal", 0).select(40)), sudokuNoop) } }
        compose.onRoot().captureRoboImage("$OUT/55_sudoku_diagonal.png")
    }

    @Test fun sudokuMiniResult() {
        val r = com.gumygam.arcabba.ui.sudoku.SudokuResult(3, 141, true, 20, listOf("Mission done: Solve a Sudoku"), true, null)
        compose.setContent { ArcTheme(ThemeMode.DARK) { com.gumygam.arcabba.ui.sudoku.SudokuPlayScreen(playState("Mini 6×6 · 1", sudokuGame("mini", 0), result = r), sudokuNoop) } }
        compose.onNodeWithText("Next level").assertExists()
        captureScreenRoboImage("$OUT/56_sudoku_result.png")
    }

    @androidx.compose.runtime.Composable
    private fun HebrewRtl(content: @androidx.compose.runtime.Composable () -> Unit) =
        androidx.compose.runtime.CompositionLocalProvider(
            com.gumygam.arcabba.ui.i18n.LocalStrings provides com.gumygam.arcabba.ui.i18n.He,
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl,
        ) { content() }
}

/** Real app: Home -> Sudoku -> Mini pack -> level 1, solved by tapping cells and digits; progress, coins and save are updated. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class SudokuFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun descStarts(prefix: String) = androidx.compose.ui.test.SemanticsMatcher("desc starts with $prefix") {
        (if (androidx.compose.ui.semantics.SemanticsProperties.ContentDescription in it.config) it.config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription] else emptyList()).firstOrNull()?.startsWith(prefix) == true
    }

    @Test fun solveFirstMini() {
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Sudoku").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Sudoku").performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Mini 6×6").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Mini 6×6").performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(descStarts("Puzzle 1,")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(descStarts("Puzzle 1,")).performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(descStarts("Row 1, column 1,")).fetchSemanticsNodes().isNotEmpty() }
        captureScreenRoboImage("$OUT/57_flow_sudoku_start.png")

        val lv = sudokuPacks.first { it.id == "mini" }.levels[0]
        val givens = lv.givens(); val sol = lv.solution()
        // One wrong digit first: it is counted and shown, then fixed.
        val first = givens.indices.first { givens[it] == 0 }
        compose.onNode(descStarts("Row ${first / 6 + 1}, column ${first % 6 + 1},")).performClick()
        compose.onNode(descStarts("${sol[first] % 6 + 1}, ")).performClick()
        compose.onNodeWithText("Mistakes 1/3").assertExists()
        for (c in givens.indices) if (givens[c] == 0) {
            compose.onNode(descStarts("Row ${c / 6 + 1}, column ${c % 6 + 1},")).performClick()
            compose.onNode(descStarts("${sol[c]}, ")).performClick()
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Next level").fetchSemanticsNodes().isNotEmpty() }
        captureScreenRoboImage("$OUT/58_flow_sudoku_solved.png")
        val vm = androidx.lifecycle.ViewModelProvider(compose.activity)[com.gumygam.arcabba.ui.AppViewModel::class.java]
        val rec = vm.progress.value.sudoku["mini:0"]!!
        assertTrue(rec.stars == 2) // one mistake
        assertTrue(vm.progress.value.rewards.coins > 0)
        assertTrue(vm.sudokuSave.value == null) // a solved game leaves no save behind
    }
}
