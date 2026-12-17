package com.gumygam.arcabba.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class PuzzleRecord(
    val stars: Int = 0,
    val failedOnce: Boolean = false,
    val solvedEpochDay: Long? = null,
) {
    val solved get() = stars > 0
}

/** Sudoku level result: best stars and fastest time. */
@Serializable
data class SudokuRecord(val stars: Int, val bestSeconds: Int)

/** Console level result: fewest moves ever and best stars. */
@Serializable
data class ConsoleRecord(val bestMoves: Int, val stars: Int)

@Serializable
data class Progress(
    val version: Int = 1,
    val records: Map<String, PuzzleRecord> = emptyMap(),
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastDailyEpochDay: Long? = null,
    /** Console results keyed "<game>:<level index>". Absent in older files, which still import. */
    val console: Map<String, ConsoleRecord> = emptyMap(),
    /** Coins, XP, missions, achievements, spin and chests. Absent in older files, which still import. */
    val rewards: RewardState = RewardState(),
    val freezes: Int = 0,
    /** Which of today's three daily puzzles are solved (bit per tier), and for which day. */
    val dailyDay: Long? = null,
    val dailyMask: Int = 0,
    /** Sudoku results keyed "<pack>:<index>". */
    val sudoku: Map<String, SudokuRecord> = emptyMap(),
    /** Epoch days on which the Daily Sudoku was solved. */
    val sudokuDaily: Set<Long> = emptySet(),
    /** Arcade games, skins and the daily gift. */
    val arcade: com.gumygam.arcabba.core.arcade.ArcadeState = com.gumygam.arcabba.core.arcade.ArcadeState(),
) {
    val sudokuSolved get() = sudoku.size + sudokuDaily.size

    fun withSudoku(key: String, stars: Int, seconds: Int): Progress {
        val old = sudoku[key]
        val rec = if (old == null) SudokuRecord(stars, seconds) else SudokuRecord(maxOf(old.stars, stars), minOf(old.bestSeconds, seconds))
        return copy(sudoku = sudoku + (key to rec))
    }

    fun withSudokuDaily(day: Long) = copy(sudokuDaily = sudokuDaily + day)

    fun consoleRecord(game: String, level: Int): ConsoleRecord? = console["$game:$level"]

    fun withConsole(game: String, level: Int, moves: Int, stars: Int): Progress {
        val k = "$game:$level"
        val old = console[k]
        val rec = if (old == null) ConsoleRecord(moves, stars)
        else ConsoleRecord(minOf(old.bestMoves, moves), maxOf(old.stars, stars))
        return copy(console = console + (k to rec))
    }

    fun record(id: String) = records[id] ?: PuzzleRecord()

    val totalSolved get() = records.values.count { it.solved }
    val totalStars get() = records.values.sumOf { it.stars }

    /** Record a solve, keeping the best star count ever achieved. */
    fun withSolved(id: String, stars: Int, today: LocalDate): Progress {
        val old = record(id)
        val rec = old.copy(stars = maxOf(old.stars, stars), solvedEpochDay = old.solvedEpochDay ?: today.toEpochDay())
        return copy(records = records + (id to rec))
    }

    fun withFailed(id: String): Progress = copy(records = records + (id to record(id).copy(failedOnce = true)))

    /**
     * Record that the player won something today. The streak counts consecutive days with at least one win.
     * A missed day is covered automatically by a streak freeze when one is held; every 7th streak day earns a
     * freeze (at most [MAX_FREEZES] held).
     */
    fun withDailySolved(today: LocalDate): Progress {
        val day = today.toEpochDay()
        val last = lastDailyEpochDay
        if (last == day) return this
        val missed = if (last == null) Long.MAX_VALUE else day - last - 1
        var f = freezes
        val s = when {
            missed == 0L -> streak + 1
            missed in 1..f.toLong() -> { f -= missed.toInt(); streak + 1 }
            else -> 1
        }
        if (s % 7 == 0) f = minOf(MAX_FREEZES, f + 1)
        return copy(streak = s, bestStreak = maxOf(bestStreak, s), lastDailyEpochDay = day, freezes = f)
    }

    /** Streak as displayed today: still alive while held freezes can cover the missed days. */
    fun liveStreak(today: LocalDate): Int {
        val last = lastDailyEpochDay ?: return 0
        return if (today.toEpochDay() - last - 1 <= freezes) streak else 0
    }

    fun dailyDone(today: LocalDate, tier: Int): Boolean = dailyDay == today.toEpochDay() && (dailyMask shr tier) and 1 == 1

    fun withDailyTier(today: LocalDate, tier: Int): Progress {
        val day = today.toEpochDay()
        val mask = if (dailyDay == day) dailyMask else 0
        return copy(dailyDay = day, dailyMask = mask or (1 shl tier))
    }

    fun toJson(): String = json.encodeToString(serializer(), this)

    companion object {
        const val MAX_FREEZES = 2
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

        /** Parse exported progress. Rejects anything that is not a valid progress file. */
        fun fromJson(text: String): Progress {
            val p = json.decodeFromString(serializer(), text)
            require(p.version == 1) { "unsupported progress version ${p.version}" }
            require(p.records.values.all { it.stars in 0..3 }) { "invalid star count" }
            require(p.streak >= 0 && p.bestStreak >= 0) { "invalid streak" }
            Rewards.validate(p.rewards)
            com.gumygam.arcabba.core.arcade.Arcade.validate(p.arcade)
            require(p.freezes in 0..MAX_FREEZES && p.dailyMask in 0..7) { "invalid freezes/daily" }
            require(p.sudoku.size <= 5_000 && p.sudokuDaily.size <= 20_000) { "too many sudoku records" }
            require(p.sudoku.all { (k, v) -> k.matches(Regex("[a-z]{1,16}:\\d{1,4}")) && v.stars in 1..3 && v.bestSeconds in 0..360_000 }) {
                "invalid sudoku record"
            }
            require(p.console.size <= 1_000) { "too many console records" }
            require(p.console.all { (k, v) -> k.matches(Regex("[a-z]{1,16}:\\d{1,3}")) && v.stars in 1..3 && v.bestMoves in 1..100_000 }) {
                "invalid console record"
            }
            return p
        }
    }
}

object Progression {
    /** How many unsolved puzzles may sit before an open one (= skips allowed). */
    const val SKIPS = 3

    /** Solves needed in the previous world to open the next one. */
    const val WORLD_UNLOCK = 20

    /**
     * Puzzle [index] in a world is open when fewer than SKIPS + 1 unsolved
     * puzzles come before it. So the next puzzle plus three skips are open.
     */
    fun unlocked(solvedFlags: List<Boolean>, index: Int): Boolean {
        var unsolvedBefore = 0
        for (i in 0 until index) if (!solvedFlags[i]) unsolvedBefore++
        return unsolvedBefore <= SKIPS
    }

    /** World 0 (Basics) is an optional tutorial, so worlds 0 and 1 are always open. */
    fun worldUnlocked(worldPosition: Int, solvedInPreviousWorld: Int): Boolean =
        worldPosition <= 1 || solvedInPreviousWorld >= WORLD_UNLOCK

    /** Deterministic daily pick over the first two worlds (friendlier difficulty). */
    fun dailyIndex(date: LocalDate, poolSize: Int, tier: Int = 0): Int {
        require(poolSize > 0)
        var x = (date.toEpochDay() * 3 + tier) * 0x9E3779B97F4A7C15uL.toLong()
        x = x xor (x ushr 31)
        x *= 0xBF58476D1CE4E5B9uL.toLong()
        x = x xor (x ushr 29)
        return Math.floorMod(x, poolSize.toLong()).toInt()
    }
}
