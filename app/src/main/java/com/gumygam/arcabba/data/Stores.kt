package com.gumygam.arcabba.data

import android.content.Context
import android.util.AtomicFile
import com.gumygam.arcabba.core.Progress
import com.gumygam.arcabba.core.Puzzle
import com.gumygam.arcabba.core.PuzzleFormat
import com.gumygam.arcabba.core.WorldInfo
import com.gumygam.arcabba.ui.i18n.AppLanguage
import com.gumygam.arcabba.ui.theme.ThemeMode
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

    /** Daily pool: the first two worlds, in a fixed order. */
    fun dailyPool(): List<Puzzle> = worlds.take(2).flatMap { puzzles(it.id) }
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
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load() = Settings(
        theme = runCatching { ThemeMode.valueOf(prefs.getString("theme", "SYSTEM")!!) }.getOrDefault(ThemeMode.SYSTEM),
        sound = prefs.getBoolean("sound", true),
        haptics = prefs.getBoolean("haptics", true),
        answerSized = prefs.getBoolean("answer_sized", false),
        language = runCatching { AppLanguage.valueOf(prefs.getString("language", "SYSTEM")!!) }.getOrDefault(AppLanguage.SYSTEM),
    )

    fun save(s: Settings) = prefs.edit()
        .putString("theme", s.theme.name)
        .putBoolean("sound", s.sound)
        .putBoolean("haptics", s.haptics)
        .putBoolean("answer_sized", s.answerSized)
        .putString("language", s.language.name)
        .apply()
}
