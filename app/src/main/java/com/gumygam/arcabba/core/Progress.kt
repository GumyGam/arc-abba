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
) {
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

    /** Streak counts consecutive days on which the daily puzzle was solved. */
    fun withDailySolved(today: LocalDate): Progress {
        val day = today.toEpochDay()
        if (lastDailyEpochDay == day) return this
        val s = if (lastDailyEpochDay == day - 1) streak + 1 else 1
        return copy(streak = s, bestStreak = maxOf(bestStreak, s), lastDailyEpochDay = day)
    }

    /** Streak as displayed today: it is broken if yesterday's daily was missed. */
    fun liveStreak(today: LocalDate): Int {
        val last = lastDailyEpochDay ?: return 0
        return if (today.toEpochDay() - last <= 1) streak else 0
    }

    fun toJson(): String = json.encodeToString(serializer(), this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

        /** Parse exported progress. Rejects anything that is not a valid progress file. */
        fun fromJson(text: String): Progress {
            val p = json.decodeFromString(serializer(), text)
            require(p.version == 1) { "unsupported progress version ${p.version}" }
            require(p.records.values.all { it.stars in 0..3 }) { "invalid star count" }
            require(p.streak >= 0 && p.bestStreak >= 0) { "invalid streak" }
            Rewards.validate(p.rewards)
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

    fun worldUnlocked(worldPosition: Int, solvedInPreviousWorld: Int): Boolean =
        worldPosition == 0 || solvedInPreviousWorld >= WORLD_UNLOCK

    /** Deterministic daily pick over the first two worlds (friendlier difficulty). */
    fun dailyIndex(date: LocalDate, poolSize: Int): Int {
        require(poolSize > 0)
        var x = date.toEpochDay() * 0x9E3779B97F4A7C15uL.toLong()
        x = x xor (x ushr 31)
        x *= 0xBF58476D1CE4E5B9uL.toLong()
        x = x xor (x ushr 29)
        return Math.floorMod(x, poolSize.toLong()).toInt()
    }
}
