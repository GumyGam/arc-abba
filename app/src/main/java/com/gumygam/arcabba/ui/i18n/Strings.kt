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
}

object En : Strings() {
    override val direction = LayoutDirection.Ltr
    override val locale: Locale = Locale.ENGLISH
    override val datePattern = "EEEE, d MMMM"

    override val tagline = "Find the rule. Paint the answer."
    override val settings = "Settings"
    override val back = "Back"
    override val worlds = "Worlds"
    override fun continueTo(label: String) = "Continue · $label"
    override fun puzzleLabel(world: Int, puzzle: Int) = "World $world · #$puzzle"
    override fun solvedOf(total: Int) = "of $total solved"
    override val stars = "stars"
    override fun streakLabel(best: Int) = "day streak · best $best"
    override val dailyPuzzle = "DAILY PUZZLE"
    override val dailyDone = "Solved today. Come back tomorrow to keep your streak."
    override val dailyTodo = "Solve it to grow your streak."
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
}

object He : Strings() {
    override val direction = LayoutDirection.Rtl
    override val locale: Locale = Locale.forLanguageTag("he")
    override val datePattern = "EEEE, d 'ב'MMMM"

    private fun tries(n: Int) = if (n == 1) "ניסיון אחד" else "$n ניסיונות"
    private fun starsWord(n: Int) = if (n == 1) "כוכב אחד" else "$n כוכבים"

    override val tagline = "מוצאים את הכלל. מציירים את התשובה."
    override val settings = "הגדרות"
    override val back = "חזרה"
    override val worlds = "עולמות"
    override fun continueTo(label: String) = "המשך · $label"
    override fun puzzleLabel(world: Int, puzzle: Int) = "עולם $world · חידה $puzzle"
    override fun solvedOf(total: Int) = "נפתרו מתוך $total"
    override val stars = "כוכבים"
    override fun streakLabel(best: Int) = "ימים ברצף · שיא $best"
    override val dailyPuzzle = "החידה היומית"
    override val dailyDone = "נפתרה היום. אפשר לחזור מחר כדי לשמור על הרצף."
    override val dailyTodo = "פתרון החידה מאריך את הרצף."
    override val dailyPreview = "תצוגה מקדימה של החידה היומית"
    override val locked = "נעול"
    override fun unlockHint(need: Int, world: Int) = "כדי לפתוח צריך לפתור $need חידות בעולם $world"
    override fun worldTitle(id: String, fallback: String) = when (id) {
        "w1" -> "ARC-1 · אימון"
        "w2" -> "ARC-1 · הערכה"
        "w3" -> "ARC-2 · אימון"
        "w4" -> "ARC-2 · הערכה"
        else -> fallback
    }
    override fun worldSubtitle(id: String, fallback: String) = when (id) {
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
}

/** SYSTEM follows the phone: Hebrew if the device language is Hebrew (reported as "iw" or "he"), else English. */
fun stringsFor(lang: AppLanguage, deviceLocale: Locale = Locale.getDefault()): Strings = when (lang) {
    AppLanguage.EN -> En
    AppLanguage.HE -> He
    AppLanguage.SYSTEM -> if (deviceLocale.language in setOf("iw", "he")) He else En
}

val LocalStrings = staticCompositionLocalOf<Strings> { En }
