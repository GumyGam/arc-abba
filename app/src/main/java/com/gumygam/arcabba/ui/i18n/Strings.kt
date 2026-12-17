package com.gumygam.arcabba.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.LayoutDirection
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** In-app language choice (Settings). SYSTEM follows the phone's language. */
enum class AppLanguage { SYSTEM, EN, HE }

/**
 * Every user-visible string. One implementation per language so wording, plurals and word order can differ
 * freely. Hebrew avoids gendered imperatives: buttons use nouns or infinitives, messages are impersonal.
 * Puzzle grids are never mirrored in RTL (a mirrored ARC grid is a different puzzle); only the UI flips.
 */
abstract class Strings {
    abstract val direction: LayoutDirection
    abstract val locale: Locale

    // home
    abstract val tagline: String
    abstract val settings: String
    abstract val back: String
    abstract val worlds: String
    abstract fun continueTo(label: String): String
    abstract fun puzzleLabel(world: Int, puzzle: Int): String
    abstract fun solvedOf(total: Int): String
    abstract val stars: String
    abstract fun streakLabel(best: Int): String
    abstract val dailyPuzzle: String
    abstract val dailyDone: String
    abstract val dailyTodo: String
    abstract val dailyPreview: String
    abstract val locked: String
    abstract fun unlockHint(need: Int, world: Int): String
    abstract fun worldTitle(id: String, fallback: String): String
    abstract fun worldSubtitle(id: String, fallback: String): String
    /** e.g. "Thursday, 3 December" / "יום חמישי, 3 בדצמבר" (Hebrew needs the ב before the month). */
    abstract val datePattern: String
    fun dailyDate(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern(datePattern, locale))

    /** The arcade monospace face has no Hebrew glyphs; RTL languages use the default face throughout. */
    val monospaceHeadings: Boolean get() = direction == LayoutDirection.Ltr

    // world map
    abstract fun worldProgress(title: String, solved: Int, total: Int): String
    abstract fun tile(index: Int, status: String): String
    abstract fun tileSolved(stars: Int): String
    abstract val tileFailed: String
    abstract val tileOpen: String
    abstract val tileLocked: String

    // puzzle
    abstract fun puzzleSubtitle(examples: Int, tests: Int): String
    abstract fun example(n: Int): String
    abstract fun exampleInput(n: Int): String
    abstract fun exampleOutput(n: Int): String
    abstract val testInput: String
    abstract fun test(n: Int): String
    abstract val solved: String
    abstract fun triesLeft(left: Int, of: Int): String
    abstract fun wrong(triesLeft: Int, sizeWrong: Boolean): String
    abstract val checkAnswer: String
    abstract val outOfTries: String
    abstract val yourAnswer: String
    abstract val rows: String
    abstract val columns: String
    abstract fun fewer(what: String): String
    abstract fun more(what: String): String
    abstract fun countOf(n: Int, what: String): String
    abstract val pencil: String
    abstract val fill: String
    abstract val pickColour: String
    abstract val copyInput: String
    abstract val clearGrid: String
    abstract val undo: String
    abstract val redo: String
    abstract val close: String
    abstract fun gridDescription(label: String, rows: Int, cols: Int): String
    abstract fun answerGrid(rows: Int, cols: Int): String
    abstract val colourNames: List<String>
    abstract fun starsOf(n: Int): String

    // result
    abstract val solvedTitle: String
    abstract fun dailyStreak(days: Int): String
    abstract fun worldUnlocked(name: String): String
    abstract val failNote: String
    abstract val showAnswer: String
    abstract val correctAnswer: String
    abstract val nextPuzzle: String
    abstract val retry: String
    abstract val backToMap: String

    // settings
    abstract val language: String
    abstract val languageSystem: String
    abstract val theme: String
    abstract val themeSystem: String
    abstract val themeDark: String
    abstract val themeLight: String
    abstract val feel: String
    abstract val sound: String
    abstract val haptics: String
    abstract val puzzles: String
    abstract val answerSized: String
    abstract val answerSizedHelp: String
    abstract val progress: String
    abstract val progressHelp: String
    abstract val exportProgress: String
    abstract val importProgress: String
    abstract val about: String
    abstract val credits: String
    abstract val orderNote: String
    abstract val exported: String
    abstract val exportFailed: String
    abstract val notProgressFile: String
    abstract val replaceTitle: String
    abstract fun replaceBody(current: Int, incoming: Int): String
    abstract val replaceConfirm: String
    abstract val keepCurrent: String
    abstract val imported: String

    // console
    abstract val console: String
    abstract val consoleTagline: String
    abstract fun gameName(id: String): String
    abstract fun level(n: Int): String
    abstract fun starsCount(have: Int, max: Int): String
    abstract fun moves(n: Int): String
    abstract fun par(n: Int): String
    abstract fun best(n: Int): String
    abstract val restart: String
    abstract val levelCleared: String
    abstract fun clearedIn(moves: Int, par: Int): String
    abstract val nextLevel: String
    abstract val playAgain: String
    abstract val backToGames: String
    abstract val allCleared: String
    abstract val up: String
    abstract val down: String
    abstract val left: String
    abstract val right: String
    abstract val buttonA: String
    abstract val keysHeld: String
    abstract val targetPicture: String
    abstract val consoleScreen: String

    // rewards
    abstract val rewards: String
    abstract fun coins(n: Int): String
    abstract fun plusCoins(n: Int): String
    abstract fun playerLevel(n: Int): String
    abstract val levelTitles: List<String>
    fun levelTitle(level: Int): String = levelTitles[(level - 1).coerceIn(0, levelTitles.lastIndex)]
    abstract fun xpProgress(have: Int, need: Int): String
    abstract val dailySpin: String
    abstract val spin: String
    abstract val spinReady: String
    abstract val spinUsed: String
    abstract fun spinWon(n: Int): String
    abstract val chests: String
    abstract fun chestsReady(n: Int): String
    abstract val openChest: String
    abstract fun chestProgress(left: Int): String
    abstract fun chestWon(n: Int): String
    abstract val missions: String
    abstract fun missionsCount(done: Int, total: Int): String
    abstract fun missionText(id: String): String
    abstract val missionsBonus: String
    abstract val achievements: String
    abstract fun achievementName(id: String): String
    abstract fun achievementDesc(id: String): String
    abstract val secretAchievement: String
    abstract val secretDesc: String
    abstract fun achievementUnlocked(name: String): String
    abstract fun missionDone(text: String): String
    abstract val chestEarned: String
    abstract fun levelUp(n: Int): String
    abstract val hints: String
    abstract fun hintSize(cost: Int): String
    abstract fun hintCell(cost: Int): String
    abstract val hintNote: String
    abstract val hintNothing: String
    abstract val notEnoughCoins: String
    abstract val secretFound: String

    // v1.5: tutorial prompts, daily trio, freezes, symbols, stats, share
    abstract fun familyPrompt(id: String): String
    abstract val dailyTiers: List<String>
    abstract fun dailyTitle(tier: Int): String
    abstract val dailyAllDone: String
    abstract fun freezes(n: Int): String
    abstract val display: String
    abstract val symbols: String
    abstract val symbolsHelp: String
    abstract val stats: String
    abstract val statSolved: String
    abstract val statFirstTry: String
    abstract fun statThisMonth(n: Int): String
    abstract val statBestStreak: String
    abstract val statConsole: String
    abstract val statLastWeeks: String
    abstract val share: String
    abstract fun shareStats(solved: Int, stars: Int, streak: Int): String
    abstract fun shareStreak(n: Int): String
    abstract val statStreak: String

    // sudoku
    abstract val sudoku: String
    abstract val sudokuTagline: String
    abstract fun packName(id: String): String
    abstract fun packDesc(id: String): String
    abstract val dailySudoku: String
    abstract fun dailySudokuTier(tier: String): String
    abstract val resume: String
    abstract fun mistakes(n: Int, max: Int?): String
    abstract val notes: String
    abstract val autoNotes: String
    abstract val erase: String
    abstract val hint: String
    abstract val sudokuHintNote: String
    abstract fun sudokuHintCost(cost: Int): String
    abstract val outOfMistakes: String
    abstract val outOfMistakesBody: String
    abstract fun solvedIn(time: String): String
    abstract fun bestTime(time: String): String
    abstract fun techName(id: String): String
    abstract fun houseName(kind: String, index: Int): String
    abstract fun hintPlace(tech: String, house: String?, digit: Int): String
    abstract fun hintVia(tech: String): String
    abstract val hintWrong: String
    abstract fun hintReveal(digit: Int): String
    abstract fun placeDigit(d: Int): String
    abstract val eraseIt: String
    abstract fun cellLabel(row: Int, col: Int, value: Int?, given: Boolean, wrong: Boolean, notes: List<Int>): String
    abstract fun digitButton(d: Int, left: Int): String
    abstract val mistakeLimit: String
    abstract val mistakeLimitHelp: String
    abstract val autoRemoveNotes: String
    abstract fun monthDaily(done: Int, total: Int): String
    abstract fun trophy(tier: Int): String
    abstract val sudokuSolved: String
    abstract val playAgainSudoku: String
    abstract fun keepGoing(cost: Int): String
    abstract val paused: String
    abstract val tapToResume: String
    abstract val pause: String
    abstract val backToPacks: String
    abstract fun sudokuLevel(pack: String, n: Int): String
    abstract val applyHint: String
    abstract val newBest: String
    abstract val dailyDoneToday: String
    abstract val preparing: String
    /** Calendar header, starting from the first day of the week. */
    abstract val weekdayInitials: List<String>
    abstract val weekStartsSunday: Boolean

    // arcade
    abstract val arcade: String
    abstract val arcadeTagline: String
    abstract val diveName: String
    abstract val diveTagline: String
    abstract val runnerName: String
    abstract val runnerTagline: String
    abstract val bgName: String
    abstract val bgTagline: String
    abstract val collection: String
    abstract val collectionTagline: String
    abstract val newFish: String
    abstract val bagFull: String
    abstract val airPlus: String
    abstract val air: String
    abstract fun airLeft(n: Int): String
    abstract fun metres(n: Int): String
    abstract val tooDeep: String
    abstract val lowAir: String
    abstract val diveHelp: String
    abstract val netButton: String
    abstract fun pearls(n: Int): String
    abstract fun diveStats(best: Int, dives: Int): String
    abstract val diveStart: String
    abstract val gear: String
    abstract val fishBook: String
    abstract fun gearName(id: String): String
    abstract fun gearDesc(id: String): String
    abstract val maxed: String
    abstract fun fishName(id: String): String
    abstract val unknownFish: String
    abstract fun depthRange(a: Int, b: Int): String
    abstract val diveGreat: String
    abstract val diveBlackout: String
    abstract val diveBlackoutBody: String
    abstract val diveEmpty: String
    abstract fun diveSummary(pearls: Int, depth: Int): String
    abstract fun newSpecies(names: String): String
    abstract val diveAgain: String
    abstract fun percentDone(n: Int): String
    abstract fun attempt(n: Int): String
    abstract val runnerHelp: String
    abstract fun runnerLevelName(i: Int): String
    abstract fun runnerLevelDesc(n: Int, best: Int, unlocked: Boolean): String
    abstract fun bpm(n: Int): String
    abstract val runnerCleared: String
    abstract fun runnerSummary(gems: Int, attempts: Int): String
    abstract val backToMenu: String
    abstract fun bgBoardDesc(you: Int, them: Int): String
    abstract fun bgMode(mode: String): String
    abstract fun bgModeDesc(mode: String): String
    abstract fun winsCount(n: Int): String
    abstract val bgRules: String
    abstract fun pips(n: Int): String
    abstract fun offCount(n: Int): String
    abstract val doneWord: String
    abstract val rollDice: String
    abstract val you: String
    abstract val computer: String
    abstract val player1: String
    abstract val player2: String
    abstract val noMoves: String
    abstract val yourMove: String
    abstract val bgWin: String
    abstract val bgLose: String
    abstract fun bgWinner(name: String): String
    abstract fun bgPoints(points: Int): String
    abstract fun slotName(slot: String): String
    abstract fun cosmeticName(id: String): String
    abstract val inUse: String
    abstract val useIt: String
    abstract fun unlockBy(achievement: String): String
    abstract val secretUnlock: String
    abstract val dailyGift: String
    abstract fun giftDay(n: Int): String
    abstract val claim: String
    abstract val giftTomorrow: String
    abstract val tapToOpen: String
    abstract fun levelUpTo(level: Int): String
}

object En : Strings() {
    override val direction = LayoutDirection.Ltr
    override val locale: Locale = Locale.ENGLISH
    override val datePattern = "EEEE, d MMMM"

    override val tagline = "The test they give the AI. Now it's your turn."
    override val settings = "Settings"
    override val back = "Back"
    override val worlds = "Worlds"
    override fun continueTo(label: String) = "Continue · $label"
    override fun puzzleLabel(world: Int, puzzle: Int) = "World $world · #$puzzle"
    override fun solvedOf(total: Int) = "of $total solved"
    override val stars = "stars"
    override fun streakLabel(best: Int) = "day streak · best $best"
    override val dailyPuzzle = "DAILY PUZZLES"
    override val dailyDone = "Solved today. Come back tomorrow to keep your streak."
    override val dailyTodo = "Any win today keeps your streak."
    override val dailyPreview = "Daily puzzle preview"
    override val locked = "Locked"
    override fun unlockHint(need: Int, world: Int) = "Solve $need puzzles in world $world to open"
    override fun worldTitle(id: String, fallback: String) = fallback
    override fun worldSubtitle(id: String, fallback: String) = fallback

    override fun worldProgress(title: String, solved: Int, total: Int) = "$title · $solved/$total solved"
    override fun tile(index: Int, status: String) = "Puzzle $index, $status"
    override fun tileSolved(stars: Int) = "solved, $stars ${if (stars == 1) "star" else "stars"}"
    override val tileFailed = "failed, try again"
    override val tileOpen = "open"
    override val tileLocked = "locked"

    override fun puzzleSubtitle(examples: Int, tests: Int) =
        "$examples examples · $tests ${if (tests == 1) "test" else "tests"}"
    override fun example(n: Int) = "Example $n"
    override fun exampleInput(n: Int) = "Example $n input"
    override fun exampleOutput(n: Int) = "Example $n output"
    override val testInput = "Test input"
    override fun test(n: Int) = "Test $n"
    override val solved = "Solved"
    override fun triesLeft(left: Int, of: Int) = "$left of $of tries left"
    override fun wrong(triesLeft: Int, sizeWrong: Boolean): String {
        val left = "$triesLeft ${if (triesLeft == 1) "try" else "tries"} left."
        return if (sizeWrong) "Not quite: the size is wrong. $left" else "Not quite. $left"
    }
    override val checkAnswer = "Check answer"
    override val outOfTries = "Out of tries"
    override val yourAnswer = "YOUR ANSWER"
    override val rows = "rows"
    override val columns = "columns"
    override fun fewer(what: String) = "Fewer $what"
    override fun more(what: String) = "More $what"
    override fun countOf(n: Int, what: String) = "$n $what"
    override val pencil = "Pencil"
    override val fill = "Fill"
    override val pickColour = "Pick colour"
    override val copyInput = "Copy test input"
    override val clearGrid = "Clear grid"
    override val undo = "Undo"
    override val redo = "Redo"
    override val close = "Close"
    override fun gridDescription(label: String, rows: Int, cols: Int) = "$label, $rows by $cols"
    override fun answerGrid(rows: Int, cols: Int) = "Answer grid, $rows by $cols"
    override val colourNames = listOf("Black", "Blue", "Red", "Green", "Yellow", "Grey", "Magenta", "Orange", "Sky", "Maroon")
    override fun starsOf(n: Int) = "$n of 3 stars"

    override val solvedTitle = "Solved!"
    override fun dailyStreak(days: Int) = "Daily streak: $days ${if (days == 1) "day" else "days"} 🔥"
    override fun worldUnlocked(name: String) = "New world unlocked: $name"
    override val failNote = "Retrying later is allowed, but a puzzle solved after a fail earns at most 1 star."
    override val showAnswer = "Show the answer"
    override val correctAnswer = "Correct answer"
    override val nextPuzzle = "Next puzzle"
    override val retry = "Retry"
    override val backToMap = "Back to map"

    override val language = "Language"
    override val languageSystem = "System"
    override val theme = "Theme"
    override val themeSystem = "System"
    override val themeDark = "Dark"
    override val themeLight = "Light"
    override val feel = "Feel"
    override val sound = "Sound effects"
    override val haptics = "Haptics"
    override val puzzles = "Puzzles"
    override val answerSized = "Start the answer at the correct size"
    override val answerSizedHelp = "The answer grid starts with the right number of rows and columns, so you only " +
        "paint the cells. Official ARC rules leave the size to you, so this makes puzzles easier. " +
        "Applies to the next puzzle you open."
    override val progress = "Progress"
    override val progressHelp = "Progress is stored only on this phone. Export it to a file to keep a backup or " +
        "move it to another device."
    override val exportProgress = "Export progress"
    override val importProgress = "Import progress"
    override val about = "About"
    override val credits = "Puzzles come from the Abstraction and Reasoning Corpus: ARC-AGI-1 by François Chollet and " +
        "ARC-AGI-2 by the ARC Prize Foundation, both under the Apache License 2.0. " +
        "ARC-Abba is an unofficial fan project and is not affiliated with or endorsed by ARC Prize."
    override val orderNote = "Order within each world is an estimated difficulty, not an official ranking. " +
        "The app works fully offline and collects no data."
    override val exported = "Progress exported"
    override val exportFailed = "Export failed, try another location"
    override val notProgressFile = "That file isn't ARC-Abba progress"
    override val replaceTitle = "Replace progress?"
    override fun replaceBody(current: Int, incoming: Int) =
        "This replaces your current progress ($current solved) with the file ($incoming solved). This can't be undone."
    override val replaceConfirm = "Replace progress"
    override val keepCurrent = "Keep current"
    override val imported = "Progress imported"

    override val console = "Console"
    override val consoleTagline = "5 games, no instructions. Work out the rules by playing."
    override fun gameName(id: String) = when (id) {
        "keys" -> "Keys"; "sorter" -> "Sorter"; "trail" -> "Trail"; "twins" -> "Twins"; "gridlock" -> "Gridlock"
        else -> id
    }
    override fun level(n: Int) = "Level $n"
    override fun starsCount(have: Int, max: Int) = "$have/$max stars"
    override fun moves(n: Int) = "$n ${if (n == 1) "move" else "moves"}"
    override fun par(n: Int) = "3 stars: $n"
    override fun best(n: Int) = "best $n"
    override val restart = "Restart level"
    override val levelCleared = "Level cleared!"
    override fun clearedIn(moves: Int, par: Int) = "${moves(moves)} (3 stars at $par)"
    override val nextLevel = "Next level"
    override val playAgain = "Play again"
    override val backToGames = "Back to games"
    override val allCleared = "All 12 levels cleared!"
    override val up = "Up"
    override val down = "Down"
    override val left = "Left"
    override val right = "Right"
    override val buttonA = "A button"
    override val keysHeld = "Keys held"
    override val targetPicture = "Target picture"
    override val consoleScreen = "Game screen"

    override val rewards = "Rewards"
    override fun coins(n: Int) = "$n ${if (n == 1) "coin" else "coins"}"
    override fun plusCoins(n: Int) = "+${coins(n)}"
    override fun playerLevel(n: Int) = "Level $n"
    override val levelTitles = listOf("Newcomer", "Apprentice", "Solver", "Pattern Finder", "Rule Breaker",
        "Strategist", "Expert", "Master", "Grandmaster", "Legend")
    override fun xpProgress(have: Int, need: Int) = "$have/$need XP"
    override val dailySpin = "Daily spin"
    override val spin = "Spin"
    override val spinReady = "Spin ready"
    override val spinUsed = "Come back tomorrow for another spin."
    override fun spinWon(n: Int) = "You won ${coins(n)}!"
    override val chests = "Chests"
    override fun chestsReady(n: Int) = if (n == 1) "1 chest ready" else "$n chests ready"
    override val openChest = "Open a chest"
    override fun chestProgress(left: Int) = "A new chest every 5 wins · ${if (left == 1) "1 win" else "$left wins"} to go"
    override fun chestWon(n: Int) = "The chest had ${coins(n)}!"
    override val missions = "Daily missions"
    override fun missionsCount(done: Int, total: Int) = "$done/$total missions"
    override fun missionText(id: String) = when (id) {
        "solve2" -> "Solve 2 puzzles"
        "star3" -> "Solve a puzzle with 3 stars"
        "daily" -> "Solve a daily puzzle"
        "console3" -> "Clear 3 Console levels"
        "console_star3" -> "Clear a Console level with 3 stars"
        "stars6" -> "Earn 6 stars"
        "sudoku1" -> "Solve a Sudoku"
        "sudoku_clean" -> "Solve a Sudoku with no mistakes or hints"
        "dive1" -> "Bring fish home from a dive"
        "fish8" -> "Catch 8 fish"
        "runner1" -> "Clear a Beat Hop level"
        "bg1" -> "Win a game of Backgammon"
        else -> id
    }
    override val missionsBonus = "Finish all three for a bonus chest."
    override val achievements = "Achievements"
    override fun achievementName(id: String) = when (id) {
        "first_solve" -> "First light"; "solve_10" -> "Getting warm"; "solve_50" -> "Pattern hunter"
        "solve_100" -> "Century"; "solve_500" -> "Unstoppable"; "stars_100" -> "Star collector"; "stars_500" -> "Galaxy"
        "streak_3" -> "Habit"; "streak_7" -> "Full week"; "streak_30" -> "Month of logic"
        "console_first" -> "Power on"; "console_game" -> "Cartridge complete"; "console_all" -> "Console champion"
        "console_perfect" -> "Flawless"; "level_5" -> "Rising"; "level_10" -> "Legendary"; "coins_1000" -> "Treasure"
        "missions_day" -> "Mission control"; "spinner" -> "Round and round"
        "lucky" -> "Jackpot"; "konami" -> "Old school"; "comeback" -> "Comeback"
        "sudoku_first" -> "First grid"; "sudoku_25" -> "Number cruncher"; "sudoku_100" -> "Sudoku centurion"
        "sudoku_expert" -> "Expert eye"; "sudoku_master" -> "Sudoku master"; "sudoku_daily_7" -> "Week of numbers"
        "sudoku_all_packs" -> "Grand tour"; "sudoku_flawless" -> "Clean sheet"
        "dive_first" -> "First splash"; "fish_25" -> "Fisher"; "book_half" -> "Naturalist"; "book_full" -> "Marine biologist"
        "deep_120" -> "Into the abyss"; "gear_max" -> "Top gear"
        "runner_first" -> "On the beat"; "runner_half" -> "Half way there"; "runner_all" -> "Beat master"; "runner_gems" -> "Gem hunter"
        "bg_first" -> "First bear-off"; "bg_10" -> "Board regular"; "bg_hard" -> "Giant slayer"; "bg_gammon" -> "Gammon!"
        "collector" -> "Collector"; "gift_7" -> "Seven gifts"
        "abba_poke" -> "Stop poking me!"; "golden_fish" -> "The golden fish"; "boxcars" -> "Boxcars"; "persistent" -> "Never give up"
        else -> id
    }
    override fun achievementDesc(id: String) = when (id) {
        "first_solve" -> "Solve your first puzzle"; "solve_10" -> "Solve 10 puzzles"; "solve_50" -> "Solve 50 puzzles"
        "solve_100" -> "Solve 100 puzzles"; "solve_500" -> "Solve 500 puzzles"
        "stars_100" -> "Earn 100 puzzle stars"; "stars_500" -> "Earn 500 puzzle stars"
        "streak_3" -> "Reach a 3-day daily streak"; "streak_7" -> "Reach a 7-day daily streak"; "streak_30" -> "Reach a 30-day daily streak"
        "console_first" -> "Clear a Console level"; "console_game" -> "Clear all 12 levels of one game"
        "console_all" -> "Clear all 60 Console levels"; "console_perfect" -> "Get all 36 stars in one game"
        "level_5" -> "Reach level 5"; "level_10" -> "Reach level 10"; "coins_1000" -> "Hold 1,000 coins"
        "missions_day" -> "Finish all three daily missions"; "spinner" -> "Use the daily spin"
        "lucky" -> "Hit 100 on the daily spin"; "konami" -> "Enter the classic code on the D-pad"
        "comeback" -> "Solve a puzzle after failing it"
        "sudoku_first" -> "Solve your first Sudoku"; "sudoku_25" -> "Solve 25 Sudoku"; "sudoku_100" -> "Solve 100 Sudoku"
        "sudoku_expert" -> "Solve an Expert Sudoku"; "sudoku_master" -> "Solve a Master Sudoku"
        "sudoku_daily_7" -> "Solve 7 Daily Sudoku"; "sudoku_all_packs" -> "Solve a Sudoku in every pack"
        "sudoku_flawless" -> "Solve a Hard or harder Sudoku with no mistakes or hints"
        "dive_first" -> "Finish your first dive"; "fish_25" -> "Catch 25 fish"; "book_half" -> "Find 6 kinds of fish"
        "book_full" -> "Find all 12 kinds of fish"; "deep_120" -> "Dive to 120 metres"; "gear_max" -> "Upgrade one piece of gear to the top"
        "runner_first" -> "Clear a Beat Hop level"; "runner_half" -> "Clear 4 Beat Hop levels"; "runner_all" -> "Clear all 8 Beat Hop levels"
        "runner_gems" -> "Collect every gem in Beat Hop"
        "bg_first" -> "Win a game of Backgammon"; "bg_10" -> "Win 10 games against the computer"; "bg_hard" -> "Beat the computer on Hard"
        "bg_gammon" -> "Win with a gammon against the computer"
        "collector" -> "Buy 6 skins"; "gift_7" -> "Claim 7 daily gifts"
        "abba_poke" -> "Tap Abba seven times"; "golden_fish" -> "Catch the golden fish"; "boxcars" -> "Roll double six twice in one game"
        "persistent" -> "Crash 50 times in Beat Hop"
        else -> ""
    }
    override val secretAchievement = "Secret"
    override val secretDesc = "Keep playing to find it."
    override fun achievementUnlocked(name: String) = "Achievement: $name"
    override fun missionDone(text: String) = "Mission done: $text"
    override val chestEarned = "Chest earned!"
    override fun levelUp(n: Int) = "Level up! Level $n"
    override val hints = "Hints"
    override fun hintSize(cost: Int) = "Show the answer size · $cost"
    override fun hintCell(cost: Int) = "Reveal one cell · $cost"
    override val hintNote = "Using a hint limits this puzzle to 2 stars."
    override val hintNothing = "Nothing to reveal right now."
    override val notEnoughCoins = "Not enough coins"
    override val secretFound = "Secret found!"

    override fun familyPrompt(id: String) = when (id) {
        "recolor" -> "Each colour turns into another colour."
        "mirror" -> "The picture is flipped, like in a mirror."
        "rotate" -> "The picture is turned."
        "scale" -> "Everything grows bigger."
        "tile" -> "The picture repeats."
        "reflect" -> "The picture gets a mirrored twin."
        else -> ""
    }
    override val dailyTiers = listOf("Easy", "Medium", "Hard")
    override fun dailyTitle(tier: Int) = "Daily · ${dailyTiers[tier]}"
    override val dailyAllDone = "All three solved. See you tomorrow!"
    override fun freezes(n: Int) = if (n == 1) "1 streak freeze" else "$n streak freezes"
    override val display = "Display"
    override val symbols = "Symbols on colours"
    override val symbolsHelp = "Each colour also gets a shape, so colour is never the only clue. " +
        "Long-press a colour in the palette to highlight it everywhere."
    override val stats = "Stats"
    override val statSolved = "Puzzles solved"
    override val statFirstTry = "Solved with 3 stars"
    override fun statThisMonth(n: Int) = "This month: ${if (n == 1) "1 puzzle" else "$n puzzles"}"
    override val statBestStreak = "Best streak"
    override val statConsole = "Console levels"
    override val statLastWeeks = "Last 5 weeks"
    override val share = "Share"
    override fun shareStats(solved: Int, stars: Int, streak: Int) =
        "ARC-Abba: $solved puzzles solved, $stars stars, best streak $streak."
    override fun shareStreak(n: Int) = "Streak: $n"
    override val statStreak = "Current streak"

    override val sudoku = "Sudoku"
    override val sudokuTagline = "1,000 puzzles in 8 packs. Every row, column and box holds each digit once."
    override fun packName(id: String) = when (id) {
        "mini" -> "Mini 6×6"; "beginner" -> "Beginner"; "easy" -> "Easy"; "medium" -> "Medium"; "hard" -> "Hard"
        "expert" -> "Expert"; "master" -> "Master"; "diagonal" -> "Diagonal"; else -> id
    }
    override fun packDesc(id: String) = when (id) {
        "mini" -> "A smaller grid with digits 1 to 6. A gentle start."
        "beginner" -> "Lots of given digits. Only the simplest steps."
        "easy" -> "Fewer givens, still only simple steps."
        "medium" -> "Needs locked candidates."
        "hard" -> "Needs pairs and triples."
        "expert" -> "Needs one X-Wing, XY-Wing or Swordfish."
        "master" -> "Needs several advanced patterns."
        "diagonal" -> "Both long diagonals also hold every digit once."
        else -> ""
    }
    override val dailySudoku = "Daily Sudoku"
    override fun dailySudokuTier(tier: String) = "Today: ${packName(tier)}. Harder as the week goes on."
    override val resume = "Resume"
    override fun mistakes(n: Int, max: Int?) = if (max != null) "Mistakes $n/$max" else "Mistakes $n"
    override val notes = "Notes"
    override val autoNotes = "Auto notes"
    override val erase = "Erase"
    override val hint = "Hint"
    override val sudokuHintNote = "A hint shows the next logical step and explains it. Each hint counts like a mistake for stars."
    override fun sudokuHintCost(cost: Int) = "Show a hint · $cost"
    override val outOfMistakes = "Out of mistakes"
    override val outOfMistakesBody = "Three mistakes end the puzzle. You can turn the mistake limit off in Settings."
    override fun solvedIn(time: String) = "Solved in $time"
    override fun bestTime(time: String) = "Best $time"
    override fun techName(id: String) = when (id) {
        "NAKED_SINGLE" -> "Last possible digit"; "HIDDEN_SINGLE" -> "Only place left"; "LOCKED" -> "Locked candidates"
        "NAKED_PAIR" -> "Naked pair"; "HIDDEN_PAIR" -> "Hidden pair"; "NAKED_TRIPLE" -> "Naked triple"; "HIDDEN_TRIPLE" -> "Hidden triple"
        "X_WING" -> "X-Wing"; "XY_WING" -> "XY-Wing"; "SWORDFISH" -> "Swordfish"; else -> id
    }
    override fun houseName(kind: String, index: Int) = when (kind) {
        "ROW" -> "row ${index + 1}"; "COL" -> "column ${index + 1}"; "BOX" -> "box ${index + 1}"
        else -> if (index == 0) "the main diagonal" else "the other diagonal"
    }
    override fun hintPlace(tech: String, house: String?, digit: Int) = when (tech) {
        "NAKED_SINGLE" -> "Every other digit already appears in this cell's row, column or box, so only $digit can go here."
        "HIDDEN_SINGLE" -> "In ${house ?: "this group"}, $digit can only go in the highlighted cell."
        else -> "$digit goes in the highlighted cell."
    }
    override fun hintVia(tech: String) = "First, a ${techName(tech)} step rules out some options."
    override val hintWrong = "The highlighted digit is not right. Erase it and look again."
    override fun hintReveal(digit: Int) = "No simple step was found here, so this hint shows the answer: $digit."
    override fun placeDigit(d: Int) = "Place $d"
    override val eraseIt = "Erase it"
    override fun cellLabel(row: Int, col: Int, value: Int?, given: Boolean, wrong: Boolean, notes: List<Int>) =
        "Row $row, column $col, " + when {
            value != null -> "$value" + (if (given) ", given" else "") + (if (wrong) ", wrong" else "")
            notes.isNotEmpty() -> "empty, notes " + notes.joinToString(" ")
            else -> "empty"
        }
    override fun digitButton(d: Int, left: Int) = "$d, $left left"
    override val mistakeLimit = "Mistake limit"
    override val mistakeLimitHelp = "End a Sudoku after 3 mistakes, like a real challenge. Turn off to play without pressure."
    override val autoRemoveNotes = "Remove notes automatically"
    override fun monthDaily(done: Int, total: Int) = "This month: $done/$total"
    override fun trophy(tier: Int) = when (tier) { 1 -> "Bronze trophy"; 2 -> "Silver trophy"; 3 -> "Gold trophy"; else -> "" }
    override val sudokuSolved = "Sudoku solved"
    override val playAgainSudoku = "Play again"
    override fun keepGoing(cost: Int) = "Keep going · $cost"
    override val paused = "Paused"
    override val tapToResume = "Tap to continue"
    override val pause = "Pause"
    override val backToPacks = "Back to packs"
    override fun sudokuLevel(pack: String, n: Int) = "${packName(pack)} · $n"
    override val applyHint = "Fill it in"
    override val newBest = "New best time!"
    override val dailyDoneToday = "Solved today. Come back tomorrow!"
    override val preparing = "Preparing…"
    override val weekdayInitials = listOf("M", "T", "W", "T", "F", "S", "S")
    override val weekStartsSunday = false

    override val arcade = "Arcade"
    override val arcadeTagline = "Three action games: dive, jump and roll the dice."
    override val diveName = "Reef Dive"
    override val diveTagline = "Dive deep, catch fish in bubbles, and get back before the air runs out."
    override val runnerName = "Beat Hop"
    override val runnerTagline = "One tap. Jump on the beat. Don't touch the shards."
    override val bgName = "Backgammon"
    override val bgTagline = "The classic board game, against the computer or a friend."
    override val collection = "Collection"
    override val collectionTagline = "Skins for your hero, diver, board and dice."
    override val newFish = "NEW!"
    override val bagFull = "Bag full"
    override val airPlus = "+air"
    override val air = "AIR"
    override fun airLeft(n: Int) = "Air left: $n seconds"
    override fun metres(n: Int) = "$n m"
    override val tooDeep = "Too deep for this suit: air runs out faster!"
    override val lowAir = "Low air. Swim up!"
    override val diveHelp = "Drag to swim. Hold the round button to shoot bubbles."
    override val netButton = "Shoot bubbles"
    override fun pearls(n: Int) = "$n pearls"
    override fun diveStats(best: Int, dives: Int) = "Deepest: $best m · Dives: $dives"
    override val diveStart = "Dive!"
    override val gear = "Gear"
    override val fishBook = "Fish book"
    override fun gearName(id: String) = when (id) {
        "tank" -> "Air tank"; "fins" -> "Fins"; "net" -> "Bubble net"; "bag" -> "Fish bag"; "suit" -> "Diving suit"; else -> id
    }
    override fun gearDesc(id: String) = when (id) {
        "tank" -> "More air for longer dives."; "fins" -> "Swim faster."; "net" -> "Shoots faster, further and harder."
        "bag" -> "Carry more fish."; "suit" -> "Dive deeper safely."; else -> ""
    }
    override val maxed = "MAX"
    override fun fishName(id: String) = when (id) {
        "sardine" -> "Sardine"; "clownfish" -> "Clownfish"; "bluetang" -> "Blue tang"; "butterfly" -> "Butterflyfish"
        "puffer" -> "Pufferfish"; "parrotfish" -> "Parrotfish"; "angelfish" -> "Angelfish"; "tuna" -> "Tuna"
        "lionfish" -> "Lionfish"; "lanternfish" -> "Lanternfish"; "swordfish" -> "Swordfish"; "anglerfish" -> "Anglerfish"
        "golden" -> "Golden fish"; else -> id
    }
    override val unknownFish = "???"
    override fun depthRange(a: Int, b: Int) = "$a–$b m"
    override val diveGreat = "Great dive!"
    override val diveBlackout = "Out of air!"
    override val diveBlackoutBody = "You were pulled up in time, but half the catch got away."
    override val diveEmpty = "No catch this time"
    override fun diveSummary(pearls: Int, depth: Int) = "$pearls pearls · deepest $depth m"
    override fun newSpecies(names: String) = "New in the fish book: $names"
    override val diveAgain = "Dive again"
    override fun percentDone(n: Int) = "$n percent done"
    override fun attempt(n: Int) = "Attempt $n"
    override val runnerHelp = "Tap to jump. Hold to keep jumping."
    override fun runnerLevelName(i: Int) =
        listOf("First Steps", "Night Drive", "Mint Rush", "Sunset Run", "Gold Line", "Deep Violet", "Red Alert", "Final Glitch").getOrElse(i) { "${i + 1}" }
    override fun runnerLevelDesc(n: Int, best: Int, unlocked: Boolean) = "Level $n, " + if (unlocked) "best $best percent" else "locked"
    override fun bpm(n: Int) = "$n BPM"
    override val runnerCleared = "Level complete!"
    override fun runnerSummary(gems: Int, attempts: Int) = "Gems $gems/3 · Attempts $attempts"
    override val backToMenu = "Back"
    override fun bgBoardDesc(you: Int, them: Int) = "Backgammon board. Your pips: $you. Opponent's pips: $them."
    override fun bgMode(mode: String) = when (mode) { "easy" -> "Easy"; "medium" -> "Medium"; "hard" -> "Hard"; else -> "Two players" }
    override fun bgModeDesc(mode: String) = when (mode) {
        "easy" -> "A relaxed opponent that makes mistakes."; "medium" -> "Plays solid, sensible moves."
        "hard" -> "Thinks about your best reply."; else -> "Pass the phone and play a friend."
    }
    override fun winsCount(n: Int) = if (n == 1) "1 win" else "$n wins"
    override val bgRules = "Move all 15 of your checkers into your home (bottom right) and take them off before your opponent does. Each die is one move; doubles give four moves. Land on a single enemy checker to send it to the bar. A point with two or more enemy checkers is blocked. No doubling cube."
    override fun pips(n: Int) = "$n pips"
    override fun offCount(n: Int) = "$n/15"
    override val doneWord = "Done"
    override val rollDice = "Roll"
    override val you = "You"
    override val computer = "Computer"
    override val player1 = "Player 1"
    override val player2 = "Player 2"
    override val noMoves = "No legal move. The turn passes."
    override val yourMove = "Tap a glowing checker, then where it should go."
    override val bgWin = "You win!"
    override val bgLose = "The computer wins"
    override fun bgWinner(name: String) = "$name wins!"
    override fun bgPoints(points: Int) = when (points) { 2 -> "Gammon! Double win."; 3 -> "Backgammon! Triple win."; else -> "A clean win." }
    override fun slotName(slot: String) = when (slot) { "hero" -> "Beat Hop hero"; "suit" -> "Diving suit"; "board" -> "Backgammon board"; else -> "Dice" }
    override fun cosmeticName(id: String) = when (id) {
        "hero_sky" -> "Sky"; "hero_sun" -> "Sun"; "hero_mint" -> "Mint"; "hero_berry" -> "Berry"; "hero_ember" -> "Ember"; "hero_glitch" -> "Glitch"
        "suit_orange" -> "Orange"; "suit_teal" -> "Teal"; "suit_pink" -> "Pink"; "suit_violet" -> "Violet"; "suit_gold" -> "Gold"
        "board_classic" -> "Classic"; "board_ocean" -> "Ocean"; "board_neon" -> "Neon"; "board_royal" -> "Royal"
        "dice_ivory" -> "Ivory"; "dice_ruby" -> "Ruby"; "dice_onyx" -> "Onyx"; "dice_gold" -> "Gold"; else -> id
    }
    override val inUse = "In use"
    override val useIt = "Use"
    override fun unlockBy(achievement: String) = "Unlock with: $achievement"
    override val secretUnlock = "A secret unlocks this"
    override val dailyGift = "Daily gift"
    override fun giftDay(n: Int) = "Day $n"
    override val claim = "Claim"
    override val giftTomorrow = "Next gift tomorrow."
    override val tapToOpen = "Tap the chest to open it"
    override fun levelUpTo(level: Int) = "Level up! You are now level $level."
}

object He : Strings() {
    override val direction = LayoutDirection.Rtl
    override val locale: Locale = Locale.forLanguageTag("he")
    override val datePattern = "EEEE, d 'ב'MMMM"

    private fun tries(n: Int) = if (n == 1) "ניסיון אחד" else "$n ניסיונות"
    private fun starsWord(n: Int) = if (n == 1) "כוכב אחד" else "$n כוכבים"

    override val tagline = "המבחן שנותנים לבינה המלאכותית. עכשיו תורך."
    override val settings = "הגדרות"
    override val back = "חזרה"
    override val worlds = "עולמות"
    override fun continueTo(label: String) = "המשך · $label"
    override fun puzzleLabel(world: Int, puzzle: Int) = "עולם $world · חידה $puzzle"
    override fun solvedOf(total: Int) = "נפתרו מתוך $total"
    override val stars = "כוכבים"
    override fun streakLabel(best: Int) = "ימים ברצף · שיא $best"
    override val dailyPuzzle = "החידות היומיות"
    override val dailyDone = "נפתרה היום. אפשר לחזור מחר כדי לשמור על הרצף."
    override val dailyTodo = "כל ניצחון היום שומר על הרצף."
    override val dailyPreview = "תצוגה מקדימה של החידה היומית"
    override val locked = "נעול"
    override fun unlockHint(need: Int, world: Int) = "כדי לפתוח צריך לפתור $need חידות בעולם $world"
    override fun worldTitle(id: String, fallback: String) = when (id) {
        "w0" -> "יסודות"
        "w1" -> "ARC-1 · אימון"
        "w2" -> "ARC-1 · הערכה"
        "w3" -> "ARC-2 · אימון"
        "w4" -> "ARC-2 · הערכה"
        else -> fallback
    }
    override fun worldSubtitle(id: String, fallback: String) = when (id) {
        "w0" -> "צעדים ראשונים"
        "w1" -> "מגרש החימום"
        "w2" -> "אולמות המבחן"
        "w3" -> "דפוסים עמוקים"
        "w4" -> "הפסגה"
        else -> fallback
    }

    override fun worldProgress(title: String, solved: Int, total: Int) = "$title · נפתרו $solved/$total"
    override fun tile(index: Int, status: String) = "חידה $index, $status"
    override fun tileSolved(stars: Int) = "נפתרה, ${starsWord(stars)}"
    override val tileFailed = "נכשלה, אפשר לנסות שוב"
    override val tileOpen = "פתוחה"
    override val tileLocked = "נעולה"

    override fun puzzleSubtitle(examples: Int, tests: Int) =
        "$examples דוגמאות · ${if (tests == 1) "מבחן אחד" else "$tests מבחנים"}"
    override fun example(n: Int) = "דוגמה $n"
    override fun exampleInput(n: Int) = "קלט של דוגמה $n"
    override fun exampleOutput(n: Int) = "פלט של דוגמה $n"
    override val testInput = "קלט המבחן"
    override fun test(n: Int) = "מבחן $n"
    override val solved = "נפתרה"
    override fun triesLeft(left: Int, of: Int) =
        if (left == 1) "נותר ניסיון אחד מתוך $of" else "נותרו $left ניסיונות מתוך $of"
    override fun wrong(triesLeft: Int, sizeWrong: Boolean): String {
        val left = if (triesLeft == 1) "נותר ${tries(1)}." else "נותרו ${tries(triesLeft)}."
        return if (sizeWrong) "לא בדיוק: גודל הרשת שגוי. $left" else "לא בדיוק. $left"
    }
    override val checkAnswer = "בדיקת התשובה"
    override val outOfTries = "נגמרו הניסיונות"
    override val yourAnswer = "התשובה שלך"
    override val rows = "שורות"
    override val columns = "עמודות"
    override fun fewer(what: String) = "פחות $what"
    override fun more(what: String) = "יותר $what"
    override fun countOf(n: Int, what: String) = "$n $what"
    override val pencil = "עיפרון"
    override val fill = "מילוי"
    override val pickColour = "דגימת צבע"
    override val copyInput = "העתקת קלט המבחן"
    override val clearGrid = "ניקוי הרשת"
    override val undo = "ביטול"
    override val redo = "ביצוע חוזר"
    override val close = "סגירה"
    override fun gridDescription(label: String, rows: Int, cols: Int) = "$label, $rows על $cols"
    override fun answerGrid(rows: Int, cols: Int) = "רשת התשובה, $rows על $cols"
    override val colourNames = listOf("שחור", "כחול", "אדום", "ירוק", "צהוב", "אפור", "מג׳נטה", "כתום", "תכלת", "בורדו")
    override fun starsOf(n: Int) = "$n מתוך 3 כוכבים"

    override val solvedTitle = "נפתרה!"
    override fun dailyStreak(days: Int) = "רצף יומי: ${if (days == 1) "יום אחד" else "$days ימים"} 🔥"
    override fun worldUnlocked(name: String) = "נפתח עולם חדש: $name"
    override val failNote = "אפשר לנסות שוב מאוחר יותר, אבל חידה שנפתרת אחרי כישלון מקבלת לכל היותר כוכב אחד."
    override val showAnswer = "הצגת התשובה"
    override val correctAnswer = "התשובה הנכונה"
    override val nextPuzzle = "לחידה הבאה"
    override val retry = "ניסיון חוזר"
    override val backToMap = "חזרה למפה"

    override val language = "שפה"
    override val languageSystem = "לפי המכשיר"
    override val theme = "ערכת נושא"
    override val themeSystem = "לפי המכשיר"
    override val themeDark = "כהה"
    override val themeLight = "בהירה"
    override val feel = "צליל ורטט"
    override val sound = "אפקטים קוליים"
    override val haptics = "רטט"
    override val puzzles = "חידות"
    override val answerSized = "להתחיל את התשובה בגודל הנכון"
    override val answerSizedHelp = "רשת התשובה מתחילה עם מספר השורות והעמודות הנכון, כך שנשאר רק לצבוע את " +
        "המשבצות. לפי חוקי ARC הרשמיים קביעת הגודל היא חלק מהאתגר, ולכן האפשרות הזו מקלה על החידות. " +
        "השינוי חל מהחידה הבאה שנפתחת."
    override val progress = "התקדמות"
    override val progressHelp = "ההתקדמות נשמרת רק בטלפון הזה. אפשר לייצא אותה לקובץ כדי לשמור גיבוי או " +
        "כדי להעביר אותה למכשיר אחר."
    override val exportProgress = "ייצוא ההתקדמות"
    override val importProgress = "ייבוא התקדמות"
    override val about = "אודות"
    override val credits = "החידות לקוחות מתוך Abstraction and Reasoning Corpus: ‏ARC-AGI-1 של François Chollet " +
        "ו-ARC-AGI-2 של ARC Prize Foundation, שתיהן ברישיון Apache 2.0. ‏ARC-Abba הוא פרויקט מעריצים " +
        "לא רשמי, שאינו קשור ל-ARC Prize ואינו מאושר על ידה."
    override val orderNote = "הסדר בכל עולם מבוסס על הערכת קושי ואינו דירוג רשמי. " +
        "האפליקציה פועלת במלואה ללא אינטרנט ואינה אוספת מידע."
    override val exported = "ההתקדמות יוצאה"
    override val exportFailed = "הייצוא נכשל. כדאי לנסות מיקום אחר"
    override val notProgressFile = "הקובץ הזה אינו קובץ התקדמות של ARC-Abba"
    override val replaceTitle = "להחליף את ההתקדמות?"
    override fun replaceBody(current: Int, incoming: Int) =
        "ההתקדמות הנוכחית ($current חידות פתורות) תוחלף בזו שבקובץ ($incoming חידות פתורות). אי אפשר לבטל את הפעולה."
    override val replaceConfirm = "החלפת ההתקדמות"
    override val keepCurrent = "השארת הנוכחית"
    override val imported = "ההתקדמות יובאה"

    override val console = "קונסולה"
    override val consoleTagline = "5 משחקים, בלי הוראות. מגלים את החוקים תוך כדי משחק."
    override fun gameName(id: String) = when (id) {
        "keys" -> "מפתחות"; "sorter" -> "מיון"; "trail" -> "שביל"; "twins" -> "תאומים"; "gridlock" -> "פקק"
        else -> id
    }
    override fun level(n: Int) = "שלב $n"
    override fun starsCount(have: Int, max: Int) = "$have/$max כוכבים"
    override fun moves(n: Int) = if (n == 1) "מהלך אחד" else "$n מהלכים"
    override fun par(n: Int) = "3 כוכבים: $n"
    override fun best(n: Int) = "שיא $n"
    override val restart = "התחלת השלב מחדש"
    override val levelCleared = "השלב הושלם!"
    override fun clearedIn(moves: Int, par: Int) = "${moves(moves)} (3 כוכבים ב-$par)"
    override val nextLevel = "לשלב הבא"
    override val playAgain = "משחק חוזר"
    override val backToGames = "חזרה למשחקים"
    override val allCleared = "כל 12 השלבים הושלמו!"
    override val up = "למעלה"
    override val down = "למטה"
    override val left = "שמאלה"
    override val right = "ימינה"
    override val buttonA = "כפתור A"
    override val keysHeld = "מפתחות שנאספו"
    override val targetPicture = "התמונה הנדרשת"
    override val consoleScreen = "מסך המשחק"

    override val rewards = "פרסים"
    override fun coins(n: Int) = if (n == 1) "מטבע אחד" else "$n מטבעות"
    override fun plusCoins(n: Int) = "+${coins(n)}"
    override fun playerLevel(n: Int) = "רמה $n"
    override val levelTitles = listOf("התחלה", "התלמדות", "פתרון", "זיהוי דפוסים", "פיצוח חוקים",
        "אסטרטגיה", "מומחיות", "אומנות", "רב-אומנות", "אגדה")
    override fun xpProgress(have: Int, need: Int) = "$have/$need נק׳ ניסיון"
    override val dailySpin = "הסיבוב היומי"
    override val spin = "סיבוב"
    override val spinReady = "הסיבוב מוכן"
    override val spinUsed = "הסיבוב הבא יהיה זמין מחר."
    override fun spinWon(n: Int) = "זכייה: ${coins(n)}!"
    override val chests = "תיבות"
    override fun chestsReady(n: Int) = if (n == 1) "תיבה אחת מחכה" else "$n תיבות מחכות"
    override val openChest = "פתיחת תיבה"
    override fun chestProgress(left: Int) =
        "תיבה חדשה בכל 5 ניצחונות · ${if (left == 1) "נותר ניצחון אחד" else "נותרו $left ניצחונות"}"
    override fun chestWon(n: Int) = if (n == 1) "בתיבה היה מטבע אחד!" else "בתיבה היו $n מטבעות!"
    override val missions = "משימות יומיות"
    override fun missionsCount(done: Int, total: Int) = "$done/$total משימות"
    override fun missionText(id: String) = when (id) {
        "solve2" -> "לפתור 2 חידות"
        "star3" -> "לפתור חידה עם 3 כוכבים"
        "daily" -> "לפתור חידה יומית"
        "console3" -> "להשלים 3 שלבים בקונסולה"
        "console_star3" -> "להשלים שלב בקונסולה עם 3 כוכבים"
        "stars6" -> "לצבור 6 כוכבים"
        "sudoku1" -> "לפתור סודוקו"
        "sudoku_clean" -> "לפתור סודוקו בלי טעויות ובלי רמזים"
        "dive1" -> "לחזור מצלילה עם דגים"
        "fish8" -> "לתפוס 8 דגים"
        "runner1" -> "להשלים שלב בקפיצת קצב"
        "bg1" -> "לנצח במשחק שש-בש"
        else -> id
    }
    override val missionsBonus = "השלמת שלוש המשימות מזכה בתיבת בונוס."
    override val achievements = "הישגים"
    override fun achievementName(id: String) = when (id) {
        "first_solve" -> "אור ראשון"; "solve_10" -> "חימום"; "solve_50" -> "ציד דפוסים"
        "solve_100" -> "מאה"; "solve_500" -> "בלי עצירה"; "stars_100" -> "אוסף כוכבים"; "stars_500" -> "גלקסיה"
        "streak_3" -> "הרגל"; "streak_7" -> "שבוע שלם"; "streak_30" -> "חודש של היגיון"
        "console_first" -> "הדלקה"; "console_game" -> "משחק שלם"; "console_all" -> "אליפות הקונסולה"
        "console_perfect" -> "בלי רבב"; "level_5" -> "בעלייה"; "level_10" -> "אגדה חיה"; "coins_1000" -> "אוצר"
        "missions_day" -> "כל המשימות"; "spinner" -> "סחור סחור"
        "lucky" -> "ג׳קפוט"; "konami" -> "אולד סקול"; "comeback" -> "קאמבק"
        "sudoku_first" -> "לוח ראשון"; "sudoku_25" -> "מכונת מספרים"; "sudoku_100" -> "מאה לוחות"
        "sudoku_expert" -> "עין של מומחה"; "sudoku_master" -> "מאסטר סודוקו"; "sudoku_daily_7" -> "שבוע של מספרים"
        "sudoku_all_packs" -> "המסע הגדול"; "sudoku_flawless" -> "דף נקי"
        "dive_first" -> "טבילה ראשונה"; "fish_25" -> "דיג רציני"; "book_half" -> "חוקר טבע"; "book_full" -> "ביולוגיה ימית"
        "deep_120" -> "אל התהום"; "gear_max" -> "ציוד על"
        "runner_first" -> "על הקצב"; "runner_half" -> "חצי הדרך"; "runner_all" -> "מאסטר הקצב"; "runner_gems" -> "ציד יהלומים"
        "bg_first" -> "ניצחון ראשון בלוח"; "bg_10" -> "אורח קבוע בלוח"; "bg_hard" -> "ניצחון על הענק"; "bg_gammon" -> "מארס!"
        "collector" -> "אספנות"; "gift_7" -> "שבע מתנות"
        "abba_poke" -> "די לדגדג!"; "golden_fish" -> "דג הזהב"; "boxcars" -> "שש-שש"; "persistent" -> "לא מוותרים"
        else -> id
    }
    override fun achievementDesc(id: String) = when (id) {
        "first_solve" -> "פתרון החידה הראשונה"; "solve_10" -> "פתרון 10 חידות"; "solve_50" -> "פתרון 50 חידות"
        "solve_100" -> "פתרון 100 חידות"; "solve_500" -> "פתרון 500 חידות"
        "stars_100" -> "צבירת 100 כוכבים בחידות"; "stars_500" -> "צבירת 500 כוכבים בחידות"
        "streak_3" -> "רצף יומי של 3 ימים"; "streak_7" -> "רצף יומי של 7 ימים"; "streak_30" -> "רצף יומי של 30 ימים"
        "console_first" -> "השלמת שלב בקונסולה"; "console_game" -> "השלמת כל 12 השלבים במשחק אחד"
        "console_all" -> "השלמת כל 60 השלבים בקונסולה"; "console_perfect" -> "צבירת כל 36 הכוכבים במשחק אחד"
        "level_5" -> "הגעה לרמה 5"; "level_10" -> "הגעה לרמה 10"; "coins_1000" -> "החזקת 1,000 מטבעות"
        "missions_day" -> "השלמת שלוש המשימות היומיות"; "spinner" -> "שימוש בסיבוב היומי"
        "lucky" -> "זכייה ב-100 בסיבוב היומי"; "konami" -> "הקשת הקוד הקלאסי בכפתורי הכיוון"
        "comeback" -> "פתרון חידה אחרי כישלון"
        "sudoku_first" -> "פתרון הסודוקו הראשון"; "sudoku_25" -> "פתרון 25 סודוקו"; "sudoku_100" -> "פתרון 100 סודוקו"
        "sudoku_expert" -> "פתרון סודוקו ברמת מומחים"; "sudoku_master" -> "פתרון סודוקו ברמת מאסטר"
        "sudoku_daily_7" -> "פתרון 7 סודוקו יומיים"; "sudoku_all_packs" -> "פתרון סודוקו בכל אחת מהחבילות"
        "sudoku_flawless" -> "פתרון סודוקו קשה או יותר בלי טעויות ובלי רמזים"
        "dive_first" -> "סיום הצלילה הראשונה"; "fish_25" -> "תפיסת 25 דגים"; "book_half" -> "גילוי 6 מיני דגים"
        "book_full" -> "גילוי כל 12 מיני הדגים"; "deep_120" -> "צלילה לעומק 120 מטר"; "gear_max" -> "שדרוג פריט ציוד אחד עד הסוף"
        "runner_first" -> "השלמת שלב בקפיצת קצב"; "runner_half" -> "השלמת 4 שלבים בקפיצת קצב"; "runner_all" -> "השלמת כל 8 השלבים בקפיצת קצב"
        "runner_gems" -> "איסוף כל היהלומים בקפיצת קצב"
        "bg_first" -> "ניצחון במשחק שש-בש"; "bg_10" -> "10 ניצחונות מול המחשב"; "bg_hard" -> "ניצחון על המחשב ברמה קשה"
        "bg_gammon" -> "ניצחון במארס מול המחשב"
        "collector" -> "קניית 6 מראות"; "gift_7" -> "קבלת 7 מתנות יומיות"
        "abba_poke" -> "שבע נגיעות ב-Abba"; "golden_fish" -> "תפיסת דג הזהב"; "boxcars" -> "פעמיים שש-שש באותו משחק"
        "persistent" -> "50 התרסקויות בקפיצת קצב"
        else -> ""
    }
    override val secretAchievement = "הישג סודי"
    override val secretDesc = "ממשיכים לשחק כדי לגלות."
    override fun achievementUnlocked(name: String) = "הישג חדש: $name"
    override fun missionDone(text: String) = "משימה הושלמה: $text"
    override val chestEarned = "התקבלה תיבה!"
    override fun levelUp(n: Int) = "עלייה לרמה $n!"
    override val hints = "רמזים"
    override fun hintSize(cost: Int) = "גילוי גודל התשובה · $cost"
    override fun hintCell(cost: Int) = "גילוי משבצת אחת · $cost"
    override val hintNote = "שימוש ברמז מגביל את החידה ל-2 כוכבים."
    override val hintNothing = "אין כרגע מה לגלות."
    override val notEnoughCoins = "אין מספיק מטבעות"
    override val secretFound = "התגלה סוד!"

    override fun familyPrompt(id: String) = when (id) {
        "recolor" -> "כל צבע הופך לצבע אחר."
        "mirror" -> "התמונה מתהפכת, כמו במראה."
        "rotate" -> "התמונה מסתובבת."
        "scale" -> "הכול גדל."
        "tile" -> "התמונה חוזרת על עצמה."
        "reflect" -> "לתמונה מתווסף תאום במראה."
        else -> ""
    }
    override val dailyTiers = listOf("קלה", "בינונית", "קשה")
    override fun dailyTitle(tier: Int) = "יומית · ${dailyTiers[tier]}"
    override val dailyAllDone = "שלוש החידות נפתרו. נתראה מחר!"
    override fun freezes(n: Int) = if (n == 1) "הקפאת רצף אחת" else "$n הקפאות רצף"
    override val display = "תצוגה"
    override val symbols = "סמלים על הצבעים"
    override val symbolsHelp = "כל צבע מקבל גם צורה, כך שהצבע אינו הרמז היחיד. " +
        "לחיצה ארוכה על צבע בלוח הצבעים מדגישה אותו בכל הרשתות."
    override val stats = "נתונים"
    override val statSolved = "חידות שנפתרו"
    override val statFirstTry = "נפתרו עם 3 כוכבים"
    override fun statThisMonth(n: Int) = "החודש: ${if (n == 1) "חידה אחת" else "$n חידות"}"
    override val statBestStreak = "שיא הרצף"
    override val statConsole = "שלבי קונסולה"
    override val statLastWeeks = "5 השבועות האחרונים"
    override val share = "שיתוף"
    override fun shareStats(solved: Int, stars: Int, streak: Int) =
        "ARC-Abba: $solved חידות נפתרו, $stars כוכבים, שיא רצף $streak."
    override fun shareStreak(n: Int) = "רצף: $n"
    override val statStreak = "הרצף הנוכחי"

    override val sudoku = "סודוקו"
    override val sudokuTagline = "1,000 חידות ב-8 חבילות. בכל שורה, עמודה וריבוע כל ספרה מופיעה פעם אחת."
    override fun packName(id: String) = when (id) {
        "mini" -> "מיני 6×6"; "beginner" -> "מתחילים"; "easy" -> "קל"; "medium" -> "בינוני"; "hard" -> "קשה"
        "expert" -> "מומחים"; "master" -> "מאסטר"; "diagonal" -> "אלכסונים"; else -> id
    }
    override fun packDesc(id: String) = when (id) {
        "mini" -> "לוח קטן עם הספרות 1 עד 6. התחלה רכה."
        "beginner" -> "הרבה ספרות נתונות. רק הצעדים הפשוטים ביותר."
        "easy" -> "פחות ספרות נתונות, עדיין רק צעדים פשוטים."
        "medium" -> "דורש מועמדים נעולים."
        "hard" -> "דורש זוגות ושלשות."
        "expert" -> "דורש X-Wing, ‏XY-Wing או Swordfish אחד."
        "master" -> "דורש כמה דפוסים מתקדמים."
        "diagonal" -> "גם בשני האלכסונים הארוכים כל ספרה מופיעה פעם אחת."
        else -> ""
    }
    override val dailySudoku = "הסודוקו היומי"
    override fun dailySudokuTier(tier: String) = "היום: ${packName(tier)}. נעשה קשה יותר לאורך השבוע."
    override val resume = "להמשיך"
    override fun mistakes(n: Int, max: Int?) = if (max != null) "טעויות $n/$max" else "טעויות $n"
    override val notes = "הערות"
    override val autoNotes = "הערות אוטומטיות"
    override val erase = "מחיקה"
    override val hint = "רמז"
    override val sudokuHintNote = "רמז מראה את הצעד הלוגי הבא ומסביר אותו. כל רמז נחשב כמו טעות בחישוב הכוכבים."
    override fun sudokuHintCost(cost: Int) = "הצגת רמז · $cost"
    override val outOfMistakes = "נגמרו הטעויות"
    override val outOfMistakesBody = "שלוש טעויות מסיימות את החידה. אפשר לכבות את מגבלת הטעויות בהגדרות."
    override fun solvedIn(time: String) = "נפתר ב-$time"
    override fun bestTime(time: String) = "שיא $time"
    override fun techName(id: String) = when (id) {
        "NAKED_SINGLE" -> "הספרה האחרונה האפשרית"; "HIDDEN_SINGLE" -> "המקום היחיד שנשאר"; "LOCKED" -> "מועמדים נעולים"
        "NAKED_PAIR" -> "זוג גלוי"; "HIDDEN_PAIR" -> "זוג נסתר"; "NAKED_TRIPLE" -> "שלשה גלויה"; "HIDDEN_TRIPLE" -> "שלשה נסתרת"
        "X_WING" -> "X-Wing"; "XY_WING" -> "XY-Wing"; "SWORDFISH" -> "Swordfish"; else -> id
    }
    override fun houseName(kind: String, index: Int) = when (kind) {
        "ROW" -> "שורה ${index + 1}"; "COL" -> "עמודה ${index + 1}"; "BOX" -> "ריבוע ${index + 1}"
        else -> if (index == 0) "האלכסון הראשי" else "האלכסון השני"
    }
    override fun hintPlace(tech: String, house: String?, digit: Int) = when (tech) {
        "NAKED_SINGLE" -> "כל שאר הספרות כבר מופיעות בשורה, בעמודה או בריבוע של המשבצת, ולכן רק $digit יכולה להיכנס כאן."
        "HIDDEN_SINGLE" -> {
            // "ב" + "האלכסון" contracts to "באלכסון"
            val where = house?.let { if (it.startsWith("ה")) "ב" + it.drop(1) else "ב$it" } ?: "בקבוצה הזו"
            "$where, הספרה $digit יכולה להיכנס רק למשבצת המסומנת."
        }
        else -> "הספרה $digit נכנסת למשבצת המסומנת."
    }
    override fun hintVia(tech: String) = "קודם צעד של ${techName(tech)} פוסל חלק מהאפשרויות."
    override val hintWrong = "הספרה המסומנת אינה נכונה. כדאי למחוק אותה ולבדוק שוב."
    override fun hintReveal(digit: Int) = "לא נמצא כאן צעד פשוט, ולכן הרמז מגלה את התשובה: $digit."
    override fun placeDigit(d: Int) = "הצבת $d"
    override val eraseIt = "מחיקה"
    override fun cellLabel(row: Int, col: Int, value: Int?, given: Boolean, wrong: Boolean, notes: List<Int>) =
        "שורה $row, עמודה $col, " + when {
            value != null -> "$value" + (if (given) ", נתונה" else "") + (if (wrong) ", שגויה" else "")
            notes.isNotEmpty() -> "ריקה, הערות " + notes.joinToString(" ")
            else -> "ריקה"
        }
    override fun digitButton(d: Int, left: Int) = if (left == 1) "$d, נשארה אחת" else "$d, נשארו $left"
    override val mistakeLimit = "מגבלת טעויות"
    override val mistakeLimitHelp = "סיום הסודוקו אחרי 3 טעויות, כמו אתגר אמיתי. אפשר לכבות כדי לשחק בלי לחץ."
    override val autoRemoveNotes = "מחיקת הערות אוטומטית"
    override fun monthDaily(done: Int, total: Int) = "החודש: $done/$total"
    override fun trophy(tier: Int) = when (tier) { 1 -> "גביע ארד"; 2 -> "גביע כסף"; 3 -> "גביע זהב"; else -> "" }
    override val sudokuSolved = "סודוקו שנפתרו"
    override val playAgainSudoku = "משחק חוזר"
    override fun keepGoing(cost: Int) = "להמשיך · $cost"
    override val paused = "בהשהיה"
    override val tapToResume = "הקשה להמשך"
    override val pause = "השהיה"
    override val backToPacks = "חזרה לחבילות"
    override fun sudokuLevel(pack: String, n: Int) = "${packName(pack)} · $n"
    override val applyHint = "למלא"
    override val newBest = "שיא זמן חדש!"
    override val dailyDoneToday = "נפתר היום. נתראה מחר!"
    override val preparing = "בהכנה…"
    override val weekdayInitials = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")
    override val weekStartsSunday = true

    override val arcade = "ארקייד"
    override val arcadeTagline = "שלושה משחקי פעולה: צלילה, קפיצות וקוביות."
    override val diveName = "צלילה בשונית"
    override val diveTagline = "לצלול לעומק, לתפוס דגים בבועות ולחזור לפני שהאוויר נגמר."
    override val runnerName = "קפיצת קצב"
    override val runnerTagline = "נגיעה אחת. לקפוץ לפי הקצב. לא לגעת בקוצים."
    override val bgName = "שש-בש"
    override val bgTagline = "משחק הלוח הקלאסי, מול המחשב או מול חבר או חברה."
    override val collection = "אוסף"
    override val collectionTagline = "מראות חדשים לדמות, לצוללן, ללוח ולקוביות."
    override val newFish = "חדש!"
    override val bagFull = "התיק מלא"
    override val airPlus = "+אוויר"
    override val air = "אוויר"
    override fun airLeft(n: Int) = "נשאר אוויר ל-$n שניות"
    override fun metres(n: Int) = "$n מ׳"
    override val tooDeep = "עמוק מדי לחליפה הזו: האוויר נגמר מהר יותר!"
    override val lowAir = "האוויר עומד להיגמר. למעלה!"
    override val diveHelp = "גרירה כדי לשחות. לחיצה ארוכה על הכפתור העגול יורה בועות."
    override val netButton = "ירי בועות"
    override fun pearls(n: Int) = "$n פנינים"
    override fun diveStats(best: Int, dives: Int) = "שיא עומק: $best מ׳ · צלילות: $dives"
    override val diveStart = "לצלול!"
    override val gear = "ציוד"
    override val fishBook = "ספר הדגים"
    override fun gearName(id: String) = when (id) {
        "tank" -> "מכל אוויר"; "fins" -> "סנפירים"; "net" -> "רשת בועות"; "bag" -> "תיק דגים"; "suit" -> "חליפת צלילה"; else -> id
    }
    override fun gearDesc(id: String) = when (id) {
        "tank" -> "יותר אוויר לצלילות ארוכות."; "fins" -> "שחייה מהירה יותר."; "net" -> "יורה מהר יותר, רחוק יותר וחזק יותר."
        "bag" -> "מקום ליותר דגים."; "suit" -> "צלילה בטוחה לעומק רב יותר."; else -> ""
    }
    override val maxed = "מקסימום"
    override fun fishName(id: String) = when (id) {
        "sardine" -> "סרדין"; "clownfish" -> "דג ליצן"; "bluetang" -> "דג מנתח כחול"; "butterfly" -> "דג פרפר"
        "puffer" -> "אבו־נפחא"; "parrotfish" -> "דג תוכי"; "angelfish" -> "דג מלאך"; "tuna" -> "טונה"
        "lionfish" -> "זהרון"; "lanternfish" -> "דג פנס"; "swordfish" -> "דג חרב"; "anglerfish" -> "דג חכאי"
        "golden" -> "דג הזהב"; else -> id
    }
    override val unknownFish = "טרם נתפס"
    override fun depthRange(a: Int, b: Int) = "$a–$b מ׳"
    override val diveGreat = "צלילה מעולה!"
    override val diveBlackout = "נגמר האוויר!"
    override val diveBlackoutBody = "החילוץ הגיע בזמן, אבל חצי מהשלל ברח."
    override val diveEmpty = "הפעם בלי שלל"
    override fun diveSummary(pearls: Int, depth: Int) = "$pearls פנינים · עומק מרבי $depth מ׳"
    override fun newSpecies(names: String) = "חדש בספר הדגים: $names"
    override val diveAgain = "צלילה נוספת"
    override fun percentDone(n: Int) = "הושלמו $n אחוזים"
    override fun attempt(n: Int) = "ניסיון $n"
    override val runnerHelp = "נגיעה כדי לקפוץ. החזקה כדי להמשיך לקפוץ."
    override fun runnerLevelName(i: Int) =
        listOf("צעדים ראשונים", "נסיעת לילה", "ריצת מנטה", "ריצת שקיעה", "קו הזהב", "סגול עמוק", "אזעקה אדומה", "הגליץ׳ האחרון").getOrElse(i) { "${i + 1}" }
    override fun runnerLevelDesc(n: Int, best: Int, unlocked: Boolean) = "שלב $n, " + if (unlocked) "שיא $best אחוזים" else "נעול"
    override fun bpm(n: Int) = "$n BPM"
    override val runnerCleared = "השלב הושלם!"
    override fun runnerSummary(gems: Int, attempts: Int) = "יהלומים $gems/3 · ניסיונות $attempts"
    override val backToMenu = "חזרה"
    override fun bgBoardDesc(you: Int, them: Int) = "לוח שש-בש. הנקודות שלך: $you. הנקודות של היריב: $them."
    override fun bgMode(mode: String) = when (mode) { "easy" -> "קל"; "medium" -> "בינוני"; "hard" -> "קשה"; else -> "שני שחקנים" }
    override fun bgModeDesc(mode: String) = when (mode) {
        "easy" -> "יריב רגוע שעושה טעויות."; "medium" -> "משחק מהלכים יציבים והגיוניים."
        "hard" -> "חושב גם על התשובה הטובה ביותר שלך."; else -> "מעבירים את הטלפון ומשחקים יחד."
    }
    override fun winsCount(n: Int) = if (n == 1) "ניצחון אחד" else "$n ניצחונות"
    override val bgRules = "המטרה: להביא את כל 15 האבנים לבית (מימין למטה) ולהוציא אותן מהלוח לפני היריב. כל קובייה היא מהלך אחד; דאבל נותן ארבעה מהלכים. נחיתה על אבן בודדת של היריב שולחת אותה לבר. משבצת עם שתי אבני יריב או יותר חסומה. בלי קוביית הכפלה."
    override fun pips(n: Int) = "$n נק׳"
    override fun offCount(n: Int) = "$n/15"
    override val doneWord = "סיום"
    override val rollDice = "הטלה"
    override val you = "את/ה"
    override val computer = "המחשב"
    override val player1 = "שחקן 1"
    override val player2 = "שחקן 2"
    override val noMoves = "אין מהלך חוקי. התור עובר."
    override val yourMove = "נגיעה באבן זוהרת, ואז במקום שאליו היא תעבור."
    override val bgWin = "ניצחון!"
    override val bgLose = "המחשב ניצח"
    override fun bgWinner(name: String) = "$name – ניצחון!"
    override fun bgPoints(points: Int) = when (points) { 2 -> "מארס! ניצחון כפול."; 3 -> "מארס טורקי! ניצחון משולש."; else -> "ניצחון נקי." }
    override fun slotName(slot: String) = when (slot) { "hero" -> "הדמות בקפיצת קצב"; "suit" -> "חליפת צלילה"; "board" -> "לוח שש-בש"; else -> "קוביות" }
    override fun cosmeticName(id: String) = when (id) {
        "hero_sky" -> "שמיים"; "hero_sun" -> "שמש"; "hero_mint" -> "מנטה"; "hero_berry" -> "פטל"; "hero_ember" -> "גחלת"; "hero_glitch" -> "גליץ׳"
        "suit_orange" -> "כתום"; "suit_teal" -> "טורקיז"; "suit_pink" -> "ורוד"; "suit_violet" -> "סגול"; "suit_gold" -> "זהב"
        "board_classic" -> "קלאסי"; "board_ocean" -> "אוקיינוס"; "board_neon" -> "ניאון"; "board_royal" -> "מלכותי"
        "dice_ivory" -> "שנהב"; "dice_ruby" -> "אודם"; "dice_onyx" -> "אוניקס"; "dice_gold" -> "זהב"; else -> id
    }
    override val inUse = "בשימוש"
    override val useIt = "לבחור"
    override fun unlockBy(achievement: String) = "נפתח עם ההישג: $achievement"
    override val secretUnlock = "נפתח בעזרת סוד"
    override val dailyGift = "מתנה יומית"
    override fun giftDay(n: Int) = "יום $n"
    override val claim = "לקבל"
    override val giftTomorrow = "המתנה הבאה מחר."
    override val tapToOpen = "נגיעה בתיבה פותחת אותה"
    override fun levelUpTo(level: Int) = "עלית רמה! הרמה שלך עכשיו: $level."
}

/** SYSTEM follows the phone: Hebrew if the device language is Hebrew (reported as "iw" or "he"), else English. */
fun stringsFor(lang: AppLanguage, deviceLocale: Locale = Locale.getDefault()): Strings = when (lang) {
    AppLanguage.EN -> En
    AppLanguage.HE -> He
    AppLanguage.SYSTEM -> if (deviceLocale.language in setOf("iw", "he")) He else En
}

val LocalStrings = staticCompositionLocalOf<Strings> { En }

/** Human-readable lines for what a win/spin/chest gave beyond coins (achievements, missions, chests, level up). */
fun Strings.rewardLines(sum: com.gumygam.arcabba.core.RewardSummary): List<String> = buildList {
    sum.levelUp?.let { add(levelUp(it)) }
    sum.missions.forEach { add(missionDone(missionText(it))) }
    sum.achievements.forEach { add(achievementUnlocked(achievementName(it))) }
    repeat(sum.chests) { add(chestEarned) }
}
