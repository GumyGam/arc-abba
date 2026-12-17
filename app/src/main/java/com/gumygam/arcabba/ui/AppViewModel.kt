package com.gumygam.arcabba.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gumygam.arcabba.core.GameEvent
import com.gumygam.arcabba.core.Progress
import com.gumygam.arcabba.core.RewardSummary
import com.gumygam.arcabba.core.Rewards
import com.gumygam.arcabba.core.SpinResult
import com.gumygam.arcabba.core.Progression
import com.gumygam.arcabba.core.Puzzle
import com.gumygam.arcabba.core.Rules
import com.gumygam.arcabba.core.Session
import com.gumygam.arcabba.core.WorldInfo
import com.gumygam.arcabba.data.ProgressStore
import com.gumygam.arcabba.data.PuzzleRepository
import com.gumygam.arcabba.data.Settings
import com.gumygam.arcabba.data.SettingsStore
import com.gumygam.arcabba.feedback.Feedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class WorldStatus(val info: WorldInfo, val position: Int, val solved: Int, val stars: Int, val unlocked: Boolean)

data class SolveOutcome(val stars: Int, val newlyUnlockedWorld: WorldInfo?, val dailyStreak: Int?, val rewards: RewardSummary = RewardSummary())

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = PuzzleRepository(app)
    private val progressStore = ProgressStore(app)
    private val settingsStore = SettingsStore(app)
    val feedback = Feedback()
    val sudokuRepo = com.gumygam.arcabba.data.SudokuRepository(app)
    private val sudokuStore = com.gumygam.arcabba.data.SudokuStore(app)

    private val _sudokuSave = MutableStateFlow<com.gumygam.arcabba.core.sudoku.SudokuSave?>(null)
    /** The unfinished Sudoku, if any. */
    val sudokuSave: StateFlow<com.gumygam.arcabba.core.sudoku.SudokuSave?> = _sudokuSave.asStateFlow()

    private val _sudokuDaily = MutableStateFlow<Pair<Long, com.gumygam.arcabba.core.sudoku.SudokuGenerator.Puzzle>?>(null)
    /** Today's Daily Sudoku, generated on a background thread from the date. */
    val sudokuDaily: StateFlow<Pair<Long, com.gumygam.arcabba.core.sudoku.SudokuGenerator.Puzzle>?> = _sudokuDaily.asStateFlow()

    private val _progress = MutableStateFlow(progressStore.load())
    val progress: StateFlow<Progress> = _progress.asStateFlow()

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    /** True once every world is parsed; screens wait for it instead of blocking the UI thread. */
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    init {
        applyFeedback(_settings.value)
        viewModelScope.launch(Dispatchers.Default) {
            repo.worlds.forEach { repo.puzzles(it.id) }
            _ready.value = true
        }
        viewModelScope.launch(Dispatchers.IO) {
            _sudokuSave.value = sudokuStore.load()
            runCatching { sudokuRepo.packs }
        }
        ensureSudokuDaily()
    }

    fun today(): LocalDate = LocalDate.now()

    fun worldStatuses(p: Progress = _progress.value): List<WorldStatus> {
        var prevSolved = 0
        return repo.worlds.mapIndexed { i, w ->
            val ps = repo.puzzles(w.id)
            val solved = ps.count { p.record(it.id).solved }
            val stars = ps.sumOf { p.record(it.id).stars }
            val st = WorldStatus(w, i, solved, stars, Progression.worldUnlocked(i, prevSolved))
            prevSolved = solved
            st
        }
    }

    fun solvedFlags(worldId: String, p: Progress = _progress.value): List<Boolean> =
        repo.puzzles(worldId).map { p.record(it.id).solved }

    fun dailyPuzzle(tier: Int, date: LocalDate = today()): Puzzle {
        val pool = repo.dailyPool(tier)
        return pool[Progression.dailyIndex(date, pool.size, tier)]
    }

    /** Next puzzle: the tutorial world first for a brand-new player, otherwise the furthest unlocked world. */
    fun continuePuzzle(p: Progress = _progress.value): Puzzle? {
        fun firstOpen(worldId: String): Puzzle? {
            val flags = solvedFlags(worldId, p)
            return flags.indices.firstOrNull { !flags[it] && Progression.unlocked(flags, it) }?.let { repo.puzzle(worldId, it) }
        }
        val statuses = worldStatuses(p)
        val solvedOutsideBasics = statuses.drop(1).sumOf { it.solved }
        if (solvedOutsideBasics == 0) firstOpen(statuses.first().info.id)?.let { return it }
        for (w in statuses.drop(1).filter { it.unlocked }.reversed()) firstOpen(w.info.id)?.let { return it }
        return firstOpen(statuses.first().info.id)
    }

    /** Persist a finished session and report what changed. */
    /** [dailyTier]: 0-2 when this is one of today's daily puzzles, else null. */
    fun finish(session: Session, dailyTier: Int?): SolveOutcome {
        val before = _progress.value
        val today = today()
        val rec = before.record(session.puzzle.id)
        var next = before
        var stars = 0
        var streak: Int? = null
        var summary = RewardSummary()
        if (session.allSolved) {
            val afterFail = rec.failedOnce && !rec.solved
            stars = Rules.stars(session.attempts, retriedAfterFail = afterFail)
            if (session.hintsUsed > 0) stars = minOf(stars, 2) // a hint caps the puzzle at 2 stars
            next = next.withSolved(session.puzzle.id, stars, today)
            next = next.withDailySolved(today)
            if (before.lastDailyEpochDay != today.toEpochDay()) streak = next.streak // first win today: show the streak
            var bonus = 0
            if (dailyTier != null && !next.dailyDone(today, dailyTier)) {
                bonus = Rewards.DAILY_BONUS[dailyTier]
                next = next.withDailyTier(today, dailyTier)
            }
            val (np, sum) = Rewards.onEvent(next,
                GameEvent.PuzzleSolved(stars, firstTime = !rec.solved, daily = dailyTier != null, afterFail = afterFail, bonus = bonus), today)
            next = np
            summary = sum
        } else {
            next = next.withFailed(session.puzzle.id)
        }
        val oldWorlds = worldStatuses(before)
        val newWorlds = worldStatuses(next)
        val unlocked = newWorlds.firstOrNull { nw -> nw.unlocked && oldWorlds.none { it.info.id == nw.info.id && it.unlocked } }
        commit(next)
        return SolveOutcome(stars, unlocked?.info, streak, summary)
    }

    private fun commit(p: Progress) {
        _progress.value = p
        viewModelScope.launch(Dispatchers.IO) { runCatching { progressStore.save(p) } }
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        _settings.update(transform)
        settingsStore.save(_settings.value)
        applyFeedback(_settings.value)
    }

    private fun applyFeedback(s: Settings) {
        feedback.soundOn = s.sound
        feedback.hapticsOn = s.haptics
    }

    suspend fun exportTo(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                ?: error("could not open file")
            out.use { it.write(_progress.value.toJson().encodeToByteArray()) }
        }
    }

    /** Read and validate a progress file without applying it. */
    suspend fun readImport(uri: Uri): Result<Progress> = withContext(Dispatchers.IO) {
        runCatching {
            val input = getApplication<Application>().contentResolver.openInputStream(uri)
                ?: error("could not open file")
            // Bounded read: a progress file is tiny, refuse anything large (CWE-400).
            val bytes = input.use { it.readNBytesCompat(MAX_IMPORT_BYTES + 1) }
            require(bytes.size <= MAX_IMPORT_BYTES) { "file is too large to be ARC-Abba progress" }
            val p = Progress.fromJson(bytes.decodeToString())
            require(p.records.size <= 5_000) { "too many records" }
            p
        }
    }

    fun applyImport(p: Progress) = commit(p)

    fun consoleRecords(gameId: String, p: Progress = _progress.value): List<com.gumygam.arcabba.core.ConsoleRecord?> =
        (0 until 12).map { p.consoleRecord(gameId, it) }

    /** Save a cleared console level; returns the stars earned this time. */
    fun finishConsole(gameId: String, level: Int, moves: Int, par: Int): Pair<Int, RewardSummary> {
        val stars = com.gumygam.arcabba.core.console.Scoring.stars(moves, par)
        val before = _progress.value
        val first = before.consoleRecord(gameId, level) == null
        val (next, sum) = Rewards.onEvent(before.withConsole(gameId, level, moves, stars).withDailySolved(today()), GameEvent.ConsoleCleared(stars, first), today())
        commit(next)
        return stars to sum
    }

    /** Free daily spin; null when already used today. */
    fun spin(): Pair<SpinResult, RewardSummary>? =
        Rewards.spin(_progress.value, today(), kotlin.random.Random.Default)?.let { (p, res, sum) -> commit(p); res to sum }

    fun openChest(): Pair<Int, RewardSummary>? =
        Rewards.openChest(_progress.value, kotlin.random.Random.Default)?.let { (p, prize, sum) -> commit(p); prize to sum }

    fun unlockSecret(id: String): RewardSummary? = Rewards.unlockSecret(_progress.value, id)?.let { (p, sum) -> commit(p); sum }

    /** Pay for a hint; false when there are not enough coins. */
    fun spend(cost: Int): Boolean = Rewards.spend(_progress.value, cost)?.let { commit(it); true } ?: false

    /** Generate today's Daily Sudoku once per day, off the UI thread. */
    fun ensureSudokuDaily() {
        val day = today()
        if (_sudokuDaily.value?.first == day.toEpochDay()) return
        viewModelScope.launch(Dispatchers.Default) {
            val p = com.gumygam.arcabba.core.sudoku.SudokuDaily.puzzle(day.toEpochDay(), day.dayOfWeek.value)
            _sudokuDaily.value = day.toEpochDay() to p
        }
    }

    /** Remember the game in progress (null clears it). */
    fun saveSudoku(s: com.gumygam.arcabba.core.sudoku.SudokuSave?) {
        _sudokuSave.value = s
        viewModelScope.launch(Dispatchers.IO) { runCatching { sudokuStore.save(s) } }
    }

    /**
     * Record a solved Sudoku. [key] is "<pack>:<index>" or "daily:<epochDay>".
     * Returns the coins and rewards earned.
     */
    fun finishSudoku(key: String, stars: Int, seconds: Int, tier: com.gumygam.arcabba.core.sudoku.SudokuTier): RewardSummary {
        val before = _progress.value
        val today = today()
        val daily = key.startsWith("daily:")
        val day = key.substringAfter(':').toLongOrNull() ?: 0L
        val first = if (daily) day !in before.sudokuDaily else before.sudoku[key] == null
        var next = if (daily) before.withSudokuDaily(day) else before.withSudoku(key, stars, seconds)
        next = next.withDailySolved(today)
        val (np, sum) = Rewards.onEvent(next, GameEvent.SudokuSolved(stars, first, daily, tier.ordinal), today)
        commit(np)
        saveSudoku(null)
        return sum
    }

    // ---- Arcade

    /** Bank a dive. Returns the rewards and the species that are new in the fish book. */
    fun finishDive(r: com.gumygam.arcabba.core.arcade.DiveResult): Pair<RewardSummary, List<String>> {
        val p = _progress.value
        val a = p.arcade
        val today = today()
        val fresh = r.fish.distinct().filter { it !in a.fishBook }
        val book = a.fishBook.toMutableMap().also { m -> r.fish.forEach { m[it] = (m[it] ?: 0) + 1 } }
        var next = p.copy(arcade = a.copy(pearls = a.pearls + r.pearls, fishBook = book, dives = a.dives + 1, diveBestDepth = maxOf(a.diveBestDepth, r.maxDepth)))
        val (np, sum) = if (r.fish.isNotEmpty()) {
            next = next.withDailySolved(today)
            Rewards.onEvent(next, GameEvent.DiveDone(r.fish.size, r.pearls, fresh.count { it != "golden" }), today)
        } else Rewards.refresh(next)
        commit(np)
        return sum to fresh
    }

    /** A crash in Beat Hop: remember the best distance and count it. */
    fun runnerCrash(level: Int, percent: Int): RewardSummary {
        val p = _progress.value
        val a = p.arcade
        val (np, sum) = Rewards.refresh(p.copy(arcade = a.copy(
            runnerBest = a.runnerBest + (level to maxOf(a.runnerBest[level] ?: 0, percent.coerceIn(0, 99))), runnerDeaths = a.runnerDeaths + 1)))
        commit(np)
        return sum
    }

    fun runnerWin(level: Int, gems: Int): RewardSummary {
        val p = _progress.value
        val a = p.arcade
        val today = today()
        val first = (a.runnerBest[level] ?: 0) < 100
        val mask = (a.runnerGems[level] ?: 0) or (gems and 7)
        val next = p.copy(arcade = a.copy(runnerBest = a.runnerBest + (level to 100), runnerGems = a.runnerGems + (level to mask))).withDailySolved(today)
        val (np, sum) = Rewards.onEvent(next, GameEvent.RunnerCleared(level, first, Integer.bitCount(gems and 7)), today)
        commit(np)
        return sum
    }

    /** [mode]: easy, medium, hard or friend. [won]: the bottom player won. */
    fun finishBackgammon(mode: String, won: Boolean, points: Int): RewardSummary {
        val p = _progress.value
        val a = p.arcade
        val today = today()
        val vsComputer = mode != "friend"
        var na = a.copy(bgGames = a.bgGames + 1)
        if (won) na = na.copy(bgWins = na.bgWins + (mode to (na.bgWins[mode] ?: 0) + 1), bgGammons = na.bgGammons + (if (vsComputer && points >= 2) 1 else 0))
        val next = p.copy(arcade = na)
        val (np, sum) = if (won) Rewards.onEvent(next.withDailySolved(today), GameEvent.BackgammonWon(listOf("easy", "medium", "hard").indexOf(mode), points), today)
        else Rewards.refresh(next)
        commit(np)
        return sum
    }

    fun buyCosmetic(id: String): RewardSummary? = com.gumygam.arcabba.core.arcade.Arcade.buy(_progress.value, id)?.let { Rewards.refresh(it) }?.let { (p, sum) -> commit(p); sum }
    fun equipCosmetic(id: String) { com.gumygam.arcabba.core.arcade.Arcade.equip(_progress.value, id)?.let { commit(it) } }
    fun upgradeGear(id: String): RewardSummary? = com.gumygam.arcabba.core.arcade.Arcade.upgrade(_progress.value, id)?.let { Rewards.refresh(it) }?.let { (p, sum) -> commit(p); sum }
    fun claimGift(): Pair<Int, RewardSummary>? = Rewards.claimGift(_progress.value, today())?.let { (p, prize, sum) -> commit(p); prize to sum }

    companion object { const val MAX_IMPORT_BYTES = 1_000_000 }
}

private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val buf = java.io.ByteArrayOutputStream()
    val chunk = ByteArray(8192)
    while (buf.size() < limit) {
        val n = read(chunk, 0, minOf(chunk.size, limit - buf.size()))
        if (n < 0) break
        buf.write(chunk, 0, n)
    }
    return buf.toByteArray()
}
