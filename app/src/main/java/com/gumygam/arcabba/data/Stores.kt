package com.gumygam.arcabba.data

import android.content.Context
import android.util.AtomicFile
import com.gumygam.arcabba.core.Progress
import com.gumygam.arcabba.core.Puzzle
import com.gumygam.arcabba.core.PuzzleFormat
import com.gumygam.arcabba.core.WorldInfo
import com.gumygam.arcabba.ui.i18n.AppLanguage
import com.gumygam.arcabba.ui.theme.ThemeMode
import com.gumygam.arcabba.core.sudoku.SudokuPack
import com.gumygam.arcabba.core.sudoku.SudokuPacks
import com.gumygam.arcabba.core.sudoku.SudokuSave
import kotlinx.serialization.json.Json
import java.io.File

/** Bundled puzzles, parsed lazily per world and cached. */
class PuzzleRepository(private val context: Context) {
    val worlds: List<WorldInfo> by lazy {
        PuzzleFormat.parseIndex(context.assets.open("puzzles/index.json").bufferedReader().use { it.readText() })
    }
    private val cache = HashMap<String, List<Puzzle>>()

    @Synchronized
    fun puzzles(worldId: String): List<Puzzle> = cache.getOrPut(worldId) {
        require(worlds.any { it.id == worldId }) { "unknown world $worldId" }
        PuzzleFormat.parseWorld(context.assets.open("puzzles/$worldId.json").bufferedReader().use { it.readText() })
    }

    fun puzzle(worldId: String, index: Int): Puzzle = puzzles(worldId)[index]

    /** Daily pools by tier: 0 easy, 1 medium, 2 hard. Fixed order, so a date always maps to the same puzzle. */
    fun dailyPool(tier: Int): List<Puzzle> {
        val w1 = puzzles("w1"); val w2 = puzzles("w2"); val w3 = puzzles("w3")
        return when (tier) {
            0 -> puzzles("w0") + w1.take(180)
            1 -> w1.drop(180) + w2.take(150)
            else -> w2.drop(150) + w3
        }
    }
}

/** Progress in app-private storage, written atomically so a crash can't corrupt it. */
class ProgressStore(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "progress.json"))

    fun load(): Progress = try {
        Progress.fromJson(file.readFully().decodeToString())
    } catch (_: Exception) {
        Progress()
    }

    fun save(p: Progress) {
        val out = file.startWrite()
        try {
            out.write(p.toJson().encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }
}

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    /** Answer grid starts at the expected output size (an assist; off = official ARC rules). */
    val answerSized: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
    /** Shape symbols on colours (accessibility). On by default. */
    val symbols: Boolean = true,
    /** Sudoku ends after 3 mistakes. */
    val sudokuMistakeLimit: Boolean = true,
    /** Placing a digit clears it from the notes of the same row, column and box. */
    val sudokuAutoRemoveNotes: Boolean = true,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load() = Settings(
        theme = runCatching { ThemeMode.valueOf(prefs.getString("theme", "SYSTEM")!!) }.getOrDefault(ThemeMode.SYSTEM),
        sound = prefs.getBoolean("sound", true),
        haptics = prefs.getBoolean("haptics", true),
        answerSized = prefs.getBoolean("answer_sized", false),
        symbols = prefs.getBoolean("symbols", true),
        sudokuMistakeLimit = prefs.getBoolean("sudoku_mistake_limit", true),
        sudokuAutoRemoveNotes = prefs.getBoolean("sudoku_auto_notes", true),
        language = runCatching { AppLanguage.valueOf(prefs.getString("language", "SYSTEM")!!) }.getOrDefault(AppLanguage.SYSTEM),
    )

    fun save(s: Settings) = prefs.edit()
        .putString("theme", s.theme.name)
        .putBoolean("sound", s.sound)
        .putBoolean("haptics", s.haptics)
        .putBoolean("answer_sized", s.answerSized)
        .putBoolean("symbols", s.symbols)
        .putBoolean("sudoku_mistake_limit", s.sudokuMistakeLimit)
        .putBoolean("sudoku_auto_notes", s.sudokuAutoRemoveNotes)
        .putString("language", s.language.name)
        .apply()
}

/** The 1,000 bundled Sudoku levels (assets/sudoku.json), parsed once on first use. */
class SudokuRepository(private val context: Context) {
    val packs: List<SudokuPack> by lazy {
        SudokuPacks.parse(context.assets.open("sudoku.json").bufferedReader().use { it.readText() })
    }
    fun pack(id: String): SudokuPack = packs.first { it.id == id }
}

/** The one unfinished Sudoku, so leaving the screen never loses work. Written atomically; a bad file is ignored. */
class SudokuStore(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "sudoku_save.json"))
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): SudokuSave? = runCatching {
        val bytes = file.readFully()
        require(bytes.size < 64_000) // a save is tiny; refuse anything large (CWE-400)
        json.decodeFromString(SudokuSave.serializer(), bytes.decodeToString())
    }.getOrNull()

    fun save(s: SudokuSave?) {
        if (s == null) { file.delete(); return }
        val out = file.startWrite()
        try {
            out.write(json.encodeToString(SudokuSave.serializer(), s).encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }
}
