package com.gumygam.arcabba.core.arcade

import kotlin.random.Random

/**
 * Backgammon, the traditional game. Side 0 (White, the bottom player) moves from point index 23 down to 0 and
 * bears off from 0..5. Side 1 (Black) moves from 0 up to 23 and bears off from 18..23. No doubling cube.
 *
 * Moves are written in the mover's own "relative" numbering, where every player moves from 23 down to 0:
 * for White relative = absolute, for Black relative = 23 - absolute. [BAR] and [OFF] are special ends.
 */
data class BgMove(val from: Int, val to: Int, val die: Int, val hit: Boolean) {
    companion object { const val BAR = 24; const val OFF = -1 }
}

/** Checkers on the 24 points (positive = White, negative = Black), on the bar and borne off. Treated as immutable. */
class BgBoard(val pts: IntArray, val bar: IntArray, val off: IntArray) {
    fun copy() = BgBoard(pts.copyOf(), bar.copyOf(), off.copyOf())

    fun abs(side: Int, rel: Int) = if (side == 0) rel else 23 - rel
    /** Mover's own checkers on a relative point. */
    fun own(side: Int, rel: Int): Int { val v = pts[abs(side, rel)]; return if (side == 0) maxOf(v, 0) else maxOf(-v, 0) }
    /** Opponent's checkers on the mover's relative point. */
    fun opp(side: Int, rel: Int): Int { val v = pts[abs(side, rel)]; return if (side == 0) maxOf(-v, 0) else maxOf(v, 0) }

    fun pips(side: Int): Int {
        var n = bar[side] * 25
        for (r in 0..23) n += own(side, r) * (r + 1)
        return n
    }

    private fun allHome(side: Int): Boolean {
        if (bar[side] > 0) return false
        for (r in 6..23) if (own(side, r) > 0) return false
        return true
    }

    /** Every single move that die [d] allows right now. */
    fun movesFor(side: Int, d: Int): List<BgMove> {
        val out = ArrayList<BgMove>(8)
        if (bar[side] > 0) {
            val to = 24 - d
            val o = opp(side, to)
            if (o <= 1) out += BgMove(BgMove.BAR, to, d, o == 1)
            return out
        }
        val home = allHome(side)
        var highest = -1
        for (r in 23 downTo 0) if (own(side, r) > 0) { highest = r; break }
        for (r in 23 downTo 0) {
            if (own(side, r) == 0) continue
            val to = r - d
            if (to >= 0) {
                val o = opp(side, to)
                if (o <= 1) out += BgMove(r, to, d, o == 1)
            } else if (home && (to == -1 || r == highest)) {
                out += BgMove(r, BgMove.OFF, d, false)
            }
        }
        return out
    }

    fun apply(side: Int, m: BgMove): BgBoard {
        val b = copy()
        val sign = if (side == 0) 1 else -1
        if (m.from == BgMove.BAR) b.bar[side]-- else b.pts[abs(side, m.from)] -= sign
        if (m.to == BgMove.OFF) b.off[side]++ else {
            val t = abs(side, m.to)
            if (m.hit) { b.pts[t] = 0; b.bar[1 - side]++ }
            b.pts[t] += sign
        }
        return b
    }

    fun key(): String = buildString(40) { pts.forEach { append(('a' + it + 15)) }; append(bar[0]).append(bar[1]).append('|').append(off[0]).append('|').append(off[1]) }

    companion object {
        fun start(): BgBoard {
            val p = IntArray(24)
            p[23] = 2; p[12] = 5; p[7] = 3; p[5] = 5
            p[0] = -2; p[11] = -5; p[16] = -3; p[18] = -5
            return BgBoard(p, IntArray(2), IntArray(2))
        }
    }
}

object BgRules {
    /** The most dice that can still be played from here. */
    fun maxPlayable(b: BgBoard, side: Int, dice: List<Int>): Int {
        if (dice.isEmpty()) return 0
        if (dice.size >= 2 && dice[0] == dice[1]) return maxDoubles(b, side, dice[0], dice.size, BgMove.BAR)
        var best = 0
        for (i in dice.indices) {
            val rest = dice.filterIndexed { k, _ -> k != i }
            for (m in b.movesFor(side, dice[i])) {
                best = maxOf(best, 1 + maxPlayable(b.apply(side, m), side, rest))
                if (best == dice.size) return best
            }
        }
        return best
    }

    // With equal dice the order of moves does not matter, so only try checkers from the back forward.
    private fun maxDoubles(b: BgBoard, side: Int, d: Int, left: Int, maxFrom: Int): Int {
        if (left == 0) return 0
        var best = 0
        for (m in b.movesFor(side, d)) {
            if (m.from > maxFrom) continue
            best = maxOf(best, 1 + maxDoubles(b.apply(side, m), side, d, left - 1, m.from))
            if (best == left) return best
        }
        return best
    }

    /**
     * The single moves allowed next. A player must use as many dice as possible, and when only one of two
     * different dice can be played, the larger one if it can be.
     */
    fun legalMoves(b: BgBoard, side: Int, dice: List<Int>): List<BgMove> {
        val best = maxPlayable(b, side, dice)
        if (best == 0) return emptyList()
        val out = ArrayList<BgMove>()
        for (d in dice.distinct()) {
            val rest = dice.toMutableList().also { it.remove(d) }
            for (m in b.movesFor(side, d)) if (1 + maxPlayable(b.apply(side, m), side, rest) == best) out += m
        }
        if (best == 1 && dice.size == 2 && dice[0] != dice[1]) {
            val big = maxOf(dice[0], dice[1])
            if (out.any { it.die == big }) return out.filter { it.die == big }
        }
        return out
    }

    /** Every complete turn for a roll, one per distinct resulting position. */
    fun turns(b: BgBoard, side: Int, dice: List<Int>): List<Pair<List<BgMove>, BgBoard>> {
        val seen = HashMap<String, Pair<List<BgMove>, BgBoard>>()
        val doubles = dice.size >= 2 && dice[0] == dice[1]
        fun go(cur: BgBoard, left: List<Int>, path: List<BgMove>, maxFrom: Int) {
            val moves = legalMoves(cur, side, left)
            if (moves.isEmpty()) { seen.getOrPut(cur.key()) { path to cur }; return }
            for (m in moves) {
                if (doubles && m.from > maxFrom) continue
                go(cur.apply(side, m), left.toMutableList().also { it.remove(m.die) }, path + m, if (doubles) m.from else BgMove.BAR)
            }
        }
        go(b, dice, emptyList(), BgMove.BAR)
        return seen.values.toList()
    }

    fun diceList(d1: Int, d2: Int): List<Int> = if (d1 == d2) listOf(d1, d1, d1, d1) else listOf(d1, d2)

    /** 1 = plain win, 2 = gammon (loser bore nothing off), 3 = backgammon (and still has a checker far back). */
    fun points(b: BgBoard, winner: Int): Int {
        val loser = 1 - winner
        if (b.off[loser] > 0) return 1
        if (b.bar[loser] > 0) return 3
        for (r in 18..23) if (b.own(loser, r) > 0) return 3
        return 2
    }
}

/** The computer player: scores positions by hand-written features; "hard" also looks at the opponent's replies. */
object BgAi {
    private fun contact(b: BgBoard): Boolean {
        if (b.bar[0] > 0 || b.bar[1] > 0) return true
        var lastWhite = -1
        for (i in 23 downTo 0) if (b.pts[i] > 0) { lastWhite = i; break }
        for (i in 0..23) if (b.pts[i] < 0) return i < lastWhite
        return false
    }

    /** Higher is better for [side]. */
    fun evaluate(b: BgBoard, side: Int): Double {
        val opp = 1 - side
        if (b.off[side] == 15) return 10_000.0 + 1000.0 * BgRules.points(b, side)
        var score = (b.pips(opp) - b.pips(side)).toDouble() + 6.0 * (b.off[side] - b.off[opp])
        if (!contact(b)) return score
        var homePoints = 0
        var run = 0
        for (r in 0..23) {
            val n = b.own(side, r)
            if (n >= 2) {
                score += 3.0
                if (r <= 5) { score += 2.0; homePoints++ }
                if (r == 4 || r == 6) score += 2.0
                if (r >= 18) score += 3.0
                run++
                if (run >= 3) score += 4.0
            } else run = 0
            if (n > 4) score -= 1.5 * (n - 4)
            if (n == 1) {
                // A lone checker: how likely is a hit, and how far back would it be sent?
                var chance = 0.0
                if (b.bar[opp] > 0 && r <= 5) chance = 0.33
                for (q in 0 until r) if (b.opp(side, q) > 0) {
                    val dist = r - q
                    chance = maxOf(chance, if (dist <= 6) 0.31 + 0.03 * dist else if (dist <= 12) 0.12 else 0.0)
                }
                score -= chance * (10.0 + (24 - r) * 0.9)
            }
        }
        score += b.bar[opp] * (5.0 + 2.5 * homePoints)
        return score
    }

    /** Pick a turn. [level]: 0 easy, 1 medium, 2 hard. */
    fun choose(b: BgBoard, side: Int, dice: List<Int>, level: Int, rnd: Random): List<BgMove> {
        val options = BgRules.turns(b, side, dice)
        if (options.isEmpty()) return emptyList()
        val scored = options.map { it to evaluate(it.second, side) }.sortedByDescending { it.second }
        return when (level) {
            0 -> scored[rnd.nextInt(minOf(scored.size, maxOf(2, scored.size / 2)))].first.first
            1 -> scored[0].first.first
            else -> {
                val opp = 1 - side
                scored.take(6).maxByOrNull { (opt, own) ->
                    if (opt.second.off[side] == 15) return@maxByOrNull Double.MAX_VALUE
                    var total = 0.0
                    for (a in 1..6) for (c in a..6) {
                        val replies = BgRules.turns(opt.second, opp, BgRules.diceList(a, c))
                        val worst = replies.minOfOrNull { evaluate(it.second, side) } ?: evaluate(opt.second, side)
                        total += worst * (if (a == c) 1 else 2)
                    }
                    total / 36.0 + own * 0.05
                }!!.first.first
            }
        }
    }
}

/** One game in progress, as shown on screen. Every change returns a new state. */
data class BgGame(
    val board: BgBoard = BgBoard.start(),
    val turn: Int = 0,
    /** The roll as thrown (two dice), empty before the roll. */
    val roll: List<Int> = emptyList(),
    /** Dice not played yet this turn. */
    val left: List<Int> = emptyList(),
    /** Positions earlier in this turn, for undo. */
    val undo: List<Pair<BgBoard, List<Int>>> = emptyList(),
    val winner: Int? = null,
    val doublesRolled: IntArray = IntArray(2),
    val turns: Int = 0,
) {
    val rolled get() = roll.isNotEmpty()
    val legal: List<BgMove> by lazy { if (winner != null || !rolled) emptyList() else BgRules.legalMoves(board, turn, left) }
    /** True when the mover has nothing (more) to play and must pass the dice. */
    val turnOver get() = rolled && winner == null && legal.isEmpty()
    val points get() = winner?.let { BgRules.points(board, it) } ?: 0

    fun roll(d1: Int, d2: Int): BgGame {
        require(!rolled && winner == null && d1 in 1..6 && d2 in 1..6)
        val dbl = doublesRolled.copyOf().also { if (d1 == d2) it[turn]++ }
        return copy(roll = listOf(d1, d2), left = BgRules.diceList(d1, d2), undo = emptyList(), doublesRolled = dbl)
    }

    fun play(m: BgMove): BgGame {
        require(m in legal) { "illegal move $m" }
        val nb = board.apply(turn, m)
        val rest = left.toMutableList().also { it.remove(m.die) }
        return copy(board = nb, left = rest, undo = undo + (board to left), winner = if (nb.off[turn] == 15) turn else null)
    }

    fun undoMove(): BgGame = if (undo.isEmpty() || winner != null) this else undo.last().let { (b, l) -> copy(board = b, left = l, undo = undo.dropLast(1)) }

    /** Pass the dice to the other player. */
    fun endTurn(): BgGame {
        require(turnOver)
        return copy(turn = 1 - turn, roll = emptyList(), left = emptyList(), undo = emptyList(), turns = turns + 1)
    }

    companion object {
        /** The opening: each side throws one die and the higher one starts with that roll. */
        fun open(rnd: Random): BgGame {
            var a: Int; var b: Int
            do { a = rnd.nextInt(1, 7); b = rnd.nextInt(1, 7) } while (a == b)
            return BgGame(turn = if (a > b) 0 else 1).roll(a, b)
        }
    }
}
