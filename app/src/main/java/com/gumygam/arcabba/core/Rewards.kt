package com.gumygam.arcabba.core

import kotlinx.serialization.Serializable
import java.time.LocalDate
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The reward loop: coins, XP levels, daily missions, achievements, a free daily spin and chests.
 * Everything is earned by playing. Nothing is wagered and nothing can be bought.
 */
@Serializable
data class RewardState(
    val coins: Int = 0,
    val xp: Int = 0,
    val achievements: Set<String> = emptySet(),
    val missionDay: Long? = null,
    val missionProgress: Map<String, Int> = emptyMap(),
    val lastSpinDay: Long? = null,
    /** Wins since the last chest (a chest every [Rewards.WINS_PER_CHEST]). */
    val chestProgress: Int = 0,
    val chests: Int = 0,
)

sealed interface GameEvent {
    data class PuzzleSolved(val stars: Int, val firstTime: Boolean, val daily: Boolean, val afterFail: Boolean, val bonus: Int = 0) : GameEvent
    data class ConsoleCleared(val stars: Int, val firstTime: Boolean) : GameEvent
    /** [tier]: 0 mini .. 7 diagonal (SudokuTier ordinal). */
    data class SudokuSolved(val stars: Int, val firstTime: Boolean, val daily: Boolean, val tier: Int) : GameEvent
    /** A finished dive that brought fish home. */
    data class DiveDone(val fish: Int, val pearls: Int, val newSpecies: Int) : GameEvent
    data class RunnerCleared(val level: Int, val firstTime: Boolean, val gems: Int) : GameEvent
    /** [difficulty]: 0 easy, 1 medium, 2 hard, -1 a friend on the same phone. [points]: 1 win, 2 gammon, 3 backgammon. */
    data class BackgammonWon(val difficulty: Int, val points: Int) : GameEvent
}

data class Mission(val id: String, val target: Int, val reward: Int = Rewards.MISSION_REWARD)

data class Achievement(val id: String, val secret: Boolean = false)

/** What one event (or spin, chest, secret) gave the player, for the result screens. */
data class RewardSummary(
    val coins: Int = 0,
    val achievements: List<String> = emptyList(),
    val missions: List<String> = emptyList(),
    val chests: Int = 0,
    val levelUp: Int? = null,
)

data class SpinResult(val segment: Int, val prize: Int)

object Rewards {
    const val MISSION_REWARD = 30
    const val ACHIEVEMENT_REWARD = 25
    const val WINS_PER_CHEST = 5
    const val HINT_SIZE_COST = 15
    const val HINT_CELL_COST = 10
    const val SUDOKU_HINT_COST = 5
    /** Coins to keep playing a Sudoku after the third mistake. */
    const val SUDOKU_CONTINUE_COST = 15
    /** Bonus coins for today's easy / medium / hard daily puzzle (once each per day). */
    val DAILY_BONUS = listOf(10, 15, 25)

    /** Wheel segments, clockwise from the top. One spin a day, free: there is no stake to lose. */
    val SPIN_PRIZES = listOf(10, 20, 15, 50, 10, 30, 15, 100)

    val MISSION_POOL = listOf(
        Mission("solve2", 2), Mission("star3", 1), Mission("daily", 1),
        Mission("console3", 3), Mission("console_star3", 1), Mission("stars6", 6),
        Mission("sudoku1", 1), Mission("sudoku_clean", 1),
        Mission("dive1", 1), Mission("fish8", 8), Mission("runner1", 1), Mission("bg1", 1),
    )

    val ACHIEVEMENTS = listOf(
        Achievement("first_solve"), Achievement("solve_10"), Achievement("solve_50"), Achievement("solve_100"),
        Achievement("solve_500"), Achievement("stars_100"), Achievement("stars_500"),
        Achievement("streak_3"), Achievement("streak_7"), Achievement("streak_30"),
        Achievement("console_first"), Achievement("console_game"), Achievement("console_all"), Achievement("console_perfect"),
        Achievement("level_5"), Achievement("level_10"), Achievement("coins_1000"),
        Achievement("missions_day"), Achievement("spinner"),
        Achievement("sudoku_first"), Achievement("sudoku_25"), Achievement("sudoku_100"), Achievement("sudoku_expert"),
        Achievement("sudoku_master"), Achievement("sudoku_daily_7"), Achievement("sudoku_all_packs"),
        Achievement("dive_first"), Achievement("fish_25"), Achievement("book_half"), Achievement("book_full"),
        Achievement("deep_120"), Achievement("gear_max"),
        Achievement("runner_first"), Achievement("runner_half"), Achievement("runner_all"), Achievement("runner_gems"),
        Achievement("bg_first"), Achievement("bg_10"), Achievement("bg_hard"), Achievement("bg_gammon"),
        Achievement("collector"), Achievement("gift_7"),
        Achievement("lucky", secret = true), Achievement("konami", secret = true), Achievement("comeback", secret = true),
        Achievement("sudoku_flawless", secret = true),
        Achievement("abba_poke", secret = true), Achievement("golden_fish", secret = true),
        Achievement("boxcars", secret = true), Achievement("persistent", secret = true),
    )

    /** Extra first-solve coins by Sudoku tier (mini, beginner, easy, medium, hard, expert, master, diagonal). */
    private val SUDOKU_TIER_BONUS = listOf(0, 0, 2, 5, 9, 14, 20, 10)
    private val SECRET_IDS = setOf("konami", "abba_poke", "golden_fish", "boxcars")
    private val SUDOKU_PACKS = listOf("mini", "beginner", "easy", "medium", "hard", "expert", "master", "diagonal")

    // ---- levels: level L starts at 40 * (L-1)^2 XP
    fun level(xp: Int): Int = 1 + sqrt(xp / 40.0).toInt()
    fun xpForLevel(level: Int): Int = 40 * (level - 1) * (level - 1)

    /** Three missions for a day, the same for the whole day. */
    fun missionsFor(day: Long): List<Mission> = MISSION_POOL.shuffled(Random(day * 7919 + 13)).take(3)

    private fun RewardState.forDay(day: Long) = if (missionDay == day) this else copy(missionDay = day, missionProgress = emptyMap())

    fun missionProgress(r: RewardState, today: LocalDate): List<Pair<Mission, Int>> {
        val day = today.toEpochDay()
        val cur = r.forDay(day)
        return missionsFor(day).map { it to minOf(cur.missionProgress[it.id] ?: 0, it.target) }
    }

    private fun basePay(e: GameEvent): Int = when (e) {
        is GameEvent.PuzzleSolved -> (if (e.firstTime) 10 + 5 * e.stars else 2) + e.bonus
        is GameEvent.ConsoleCleared -> if (e.firstTime) 5 + 3 * e.stars else 1
        is GameEvent.SudokuSolved ->
            if (e.firstTime) 8 + 4 * e.stars + SUDOKU_TIER_BONUS.getOrElse(e.tier) { 0 } + (if (e.daily) 15 else 0) else 1
        is GameEvent.DiveDone -> 3 + minOf(30, e.pearls / 8) + 5 * e.newSpecies
        is GameEvent.RunnerCleared -> if (e.firstTime) 15 + 3 * e.level + 2 * e.gems else 2
        is GameEvent.BackgammonWon -> if (e.difficulty < 0) 2 else 10 + 8 * e.difficulty + 6 * (e.points - 1)
    }

    private fun missionGain(id: String, e: GameEvent): Int = when (id) {
        "solve2" -> if (e is GameEvent.PuzzleSolved) 1 else 0
        "star3" -> if (e is GameEvent.PuzzleSolved && e.stars == 3) 1 else 0
        "daily" -> if (e is GameEvent.PuzzleSolved && e.daily) 1 else 0
        "console3" -> if (e is GameEvent.ConsoleCleared) 1 else 0
        "console_star3" -> if (e is GameEvent.ConsoleCleared && e.stars == 3) 1 else 0
        "stars6" -> when (e) { is GameEvent.PuzzleSolved -> e.stars; is GameEvent.ConsoleCleared -> e.stars; is GameEvent.SudokuSolved -> e.stars; else -> 0 }
        "dive1" -> if (e is GameEvent.DiveDone) 1 else 0
        "fish8" -> if (e is GameEvent.DiveDone) e.fish else 0
        "runner1" -> if (e is GameEvent.RunnerCleared) 1 else 0
        "bg1" -> if (e is GameEvent.BackgammonWon) 1 else 0
        "sudoku1" -> if (e is GameEvent.SudokuSolved) 1 else 0
        "sudoku_clean" -> if (e is GameEvent.SudokuSolved && e.stars == 3) 1 else 0
        else -> 0
    }

    private fun earned(p: Progress, r: RewardState): Set<String> {
        val out = HashSet<String>()
        fun on(id: String, cond: Boolean) { if (cond) out += id }
        on("first_solve", p.totalSolved >= 1); on("solve_10", p.totalSolved >= 10); on("solve_50", p.totalSolved >= 50)
        on("solve_100", p.totalSolved >= 100); on("solve_500", p.totalSolved >= 500)
        on("stars_100", p.totalStars >= 100); on("stars_500", p.totalStars >= 500)
        on("streak_3", p.bestStreak >= 3); on("streak_7", p.bestStreak >= 7); on("streak_30", p.bestStreak >= 30)
        val byGame = p.console.entries.groupBy({ it.key.substringBefore(':') }, { it.value })
        on("console_first", p.console.isNotEmpty())
        on("console_game", byGame.values.any { it.size >= 12 })
        on("console_all", p.console.size >= 60)
        on("console_perfect", byGame.values.any { g -> g.sumOf { it.stars } >= 36 })
        on("level_5", level(r.xp) >= 5); on("level_10", level(r.xp) >= 10)
        on("coins_1000", r.coins >= 1000)
        on("sudoku_first", p.sudokuSolved >= 1); on("sudoku_25", p.sudokuSolved >= 25); on("sudoku_100", p.sudokuSolved >= 100)
        on("sudoku_expert", p.sudoku.keys.any { it.startsWith("expert:") })
        on("sudoku_master", p.sudoku.keys.any { it.startsWith("master:") })
        on("sudoku_daily_7", p.sudokuDaily.size >= 7)
        on("sudoku_all_packs", SUDOKU_PACKS.all { pack -> p.sudoku.keys.any { it.startsWith("$pack:") } })
        val a = p.arcade
        val book = a.fishBook.keys.count { it != "golden" }
        on("dive_first", a.dives >= 1); on("fish_25", a.fishTotal >= 25)
        on("book_half", book >= 6); on("book_full", book >= 12)
        on("deep_120", a.diveBestDepth >= 120); on("gear_max", a.gear.values.any { it >= com.gumygam.arcabba.core.arcade.DiveGear.MAX })
        on("runner_first", a.runnerCleared >= 1); on("runner_half", a.runnerCleared >= 4)
        on("runner_all", a.runnerCleared >= com.gumygam.arcabba.core.arcade.RunnerLevels.COUNT)
        on("runner_gems", a.gemsTotal >= 3 * com.gumygam.arcabba.core.arcade.RunnerLevels.COUNT)
        on("bg_first", a.bgWins.values.sum() >= 1); on("bg_10", a.bgWinsVsComputer >= 10)
        on("bg_hard", (a.bgWins["hard"] ?: 0) >= 1); on("bg_gammon", a.bgGammons >= 1)
        on("collector", a.owned.size >= 6); on("gift_7", a.giftCount >= 7)
        on("persistent", a.runnerDeaths >= 50); on("golden_fish", "golden" in a.fishBook)
        return out
    }

    /** Pay coins/XP, then grant any newly met achievements (each pays [ACHIEVEMENT_REWARD]). */
    private fun settle(p: Progress, before: RewardState, r0: RewardState, extra: Set<String>, missions: List<String>, chests: Int): Pair<Progress, RewardSummary> {
        var r = r0
        val fresh = (earned(p, r) + extra) - r.achievements
        if (fresh.isNotEmpty()) {
            val bonus = fresh.size * ACHIEVEMENT_REWARD
            r = r.copy(achievements = r.achievements + fresh, coins = r.coins + bonus, xp = r.xp + bonus)
        }
        val ordered = ACHIEVEMENTS.map { it.id }.filter { it in fresh }
        val up = level(r.xp).takeIf { it > level(before.xp) }
        return p.copy(rewards = r) to RewardSummary(r.coins - before.coins, ordered, missions, chests, up)
    }

    /** Apply a win. Call after the solve itself is recorded in [p], so totals are current. */
    fun onEvent(p: Progress, e: GameEvent, today: LocalDate): Pair<Progress, RewardSummary> {
        val before = p.rewards
        val day = today.toEpochDay()
        var r = before.forDay(day)
        val pay = basePay(e)
        r = r.copy(coins = r.coins + pay, xp = r.xp + pay)

        val extra = HashSet<String>()
        val done = ArrayList<String>()
        var chests = 0
        val todays = missionsFor(day)
        val prog = r.missionProgress.toMutableMap()
        for (m in todays) {
            val was = prog[m.id] ?: 0
            if (was >= m.target) continue
            val now = minOf(m.target, was + missionGain(m.id, e))
            prog[m.id] = now
            if (now >= m.target) {
                done += m.id
                r = r.copy(coins = r.coins + m.reward, xp = r.xp + m.reward)
            }
        }
        r = r.copy(missionProgress = prog)
        if (done.isNotEmpty() && todays.all { (prog[it.id] ?: 0) >= it.target }) {
            chests++ // bonus chest for finishing all three
            extra += "missions_day"
        }
        val cp = r.chestProgress + 1
        if (cp >= WINS_PER_CHEST) { chests++; r = r.copy(chestProgress = 0) } else r = r.copy(chestProgress = cp)
        r = r.copy(chests = r.chests + chests)
        if (e is GameEvent.PuzzleSolved && e.afterFail) extra += "comeback"
        if (e is GameEvent.SudokuSolved && e.stars == 3 && e.tier >= 4 && e.tier <= 6) extra += "sudoku_flawless" // hard..master
        return settle(p, before, r, extra, done, chests)
    }

    fun canSpin(r: RewardState, today: LocalDate) = r.lastSpinDay != today.toEpochDay()

    fun spin(p: Progress, today: LocalDate, rnd: Random): Triple<Progress, SpinResult, RewardSummary>? {
        if (!canSpin(p.rewards, today)) return null
        val seg = rnd.nextInt(SPIN_PRIZES.size)
        val prize = SPIN_PRIZES[seg]
        val r = p.rewards.copy(lastSpinDay = today.toEpochDay(), coins = p.rewards.coins + prize)
        val extra = buildSet { add("spinner"); if (prize == SPIN_PRIZES.max()) add("lucky") }
        val (np, sum) = settle(p, p.rewards, r, extra, emptyList(), 0)
        return Triple(np, SpinResult(seg, prize), sum)
    }

    /** Open one chest: 20-60 coins, with a 1 in 20 chance of 150. */
    fun openChest(p: Progress, rnd: Random): Triple<Progress, Int, RewardSummary>? {
        if (p.rewards.chests <= 0) return null
        val prize = if (rnd.nextInt(20) == 0) 150 else 20 + rnd.nextInt(41)
        val r = p.rewards.copy(chests = p.rewards.chests - 1, coins = p.rewards.coins + prize)
        val (np, sum) = settle(p, p.rewards, r, emptySet(), emptyList(), 0)
        return Triple(np, prize, sum)
    }

    /** Re-check achievements after a change that is not a win (a purchase, an upgrade, a lost run). */
    fun refresh(p: Progress): Pair<Progress, RewardSummary> = settle(p, p.rewards, p.rewards, emptySet(), emptyList(), 0)

    /** Take today's gift: coins, and a chest with every 7th. Null when already taken today. */
    fun claimGift(p: Progress, today: LocalDate): Triple<Progress, Int, RewardSummary>? {
        val day = today.toEpochDay()
        val a = p.arcade
        if (!com.gumygam.arcabba.core.arcade.Arcade.giftReady(a, day)) return null
        val gifts = com.gumygam.arcabba.core.arcade.Arcade.GIFTS
        val idx = a.giftCount % gifts.size
        val chest = if (idx == gifts.size - 1) 1 else 0
        val r = p.rewards.copy(coins = p.rewards.coins + gifts[idx], chests = p.rewards.chests + chest)
        val np = p.copy(arcade = a.copy(giftDay = day, giftCount = a.giftCount + 1))
        val (out, sum) = settle(np, p.rewards, r, emptySet(), emptyList(), chest)
        return Triple(out, gifts[idx], sum)
    }

    /** Secrets found in the UI (only ids in the allow-list). Null when already unlocked. */
    fun unlockSecret(p: Progress, id: String): Pair<Progress, RewardSummary>? {
        if (id !in SECRET_IDS || id in p.rewards.achievements) return null
        return settle(p, p.rewards, p.rewards, setOf(id), emptyList(), 0)
    }

    /** Spend coins; null when the balance is too low (coins never go negative). */
    fun spend(p: Progress, cost: Int): Progress? {
        require(cost > 0)
        if (p.rewards.coins < cost) return null
        return p.copy(rewards = p.rewards.copy(coins = p.rewards.coins - cost))
    }

    fun validate(r: RewardState) {
        require(r.coins in 0..100_000_000 && r.xp in 0..100_000_000) { "invalid coins/xp" }
        require(r.chests in 0..10_000 && r.chestProgress in 0 until WINS_PER_CHEST) { "invalid chests" }
        val ids = ACHIEVEMENTS.map { it.id }.toSet()
        require(r.achievements.all { it in ids }) { "unknown achievement" }
        val missions = MISSION_POOL.associateBy { it.id }
        require(r.missionProgress.all { (k, v) -> missions[k]?.let { v in 0..it.target } == true }) { "invalid mission progress" }
    }
}
