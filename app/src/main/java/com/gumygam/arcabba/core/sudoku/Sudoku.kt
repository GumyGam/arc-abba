package com.gumygam.arcabba.core.sudoku

import kotlin.random.Random

/*
 * Sudoku engine: grid geometry, a counting solver, a generator and a human-style logical solver that grades
 * puzzles by the techniques they need and explains hints. Pure Kotlin, no Android, fully unit-tested.
 * Digits are 1..n; 0 is empty. Candidate sets are bitmasks with bit (d - 1) for digit d.
 */

enum class HouseKind { ROW, COL, BOX, DIAG }

class House(val kind: HouseKind, val index: Int, val cells: IntArray)

class SudokuSpec private constructor(val id: String, val n: Int, val boxRows: Int, val boxCols: Int, val diagonal: Boolean) {
    val size = n * n
    val full = (1 shl n) - 1
    val houses: List<House>
    /** House indices of each cell. */
    val cellHouses: Array<IntArray>
    /** Cells sharing a house with each cell (excluding itself). */
    val peers: Array<IntArray>

    fun row(c: Int) = c / n
    fun col(c: Int) = c % n
    fun box(c: Int) = (row(c) / boxRows) * (n / boxCols) + col(c) / boxCols

    init {
        val hs = ArrayList<House>()
        for (r in 0 until n) hs += House(HouseKind.ROW, r, IntArray(n) { r * n + it })
        for (c in 0 until n) hs += House(HouseKind.COL, c, IntArray(n) { it * n + c })
        for (b in 0 until n) hs += House(HouseKind.BOX, b, (0 until size).filter { box(it) == b }.toIntArray())
        if (diagonal) {
            hs += House(HouseKind.DIAG, 0, IntArray(n) { it * n + it })
            hs += House(HouseKind.DIAG, 1, IntArray(n) { it * n + (n - 1 - it) })
        }
        houses = hs
        cellHouses = Array(size) { c -> hs.indices.filter { c in hs[it].cells }.toIntArray() }
        peers = Array(size) { c -> cellHouses[c].flatMap { hs[it].cells.toList() }.filter { it != c }.distinct().sorted().toIntArray() }
    }

    companion object {
        val CLASSIC = SudokuSpec("classic", 9, 3, 3, false)
        val MINI = SudokuSpec("mini", 6, 2, 3, false)
        val DIAGONAL = SudokuSpec("diagonal", 9, 3, 3, true)
        fun byId(id: String) = when (id) { "mini" -> MINI; "diagonal" -> DIAGONAL; else -> CLASSIC }
    }
}

internal fun bit(d: Int) = 1 shl (d - 1)
internal fun digitsOf(mask: Int): List<Int> = (1..16).filter { mask and bit(it) != 0 }

/** Backtracking solver with fewest-candidates-first; counts solutions up to a limit. */
object SudokuSolver {
    /** Number of solutions of [grid] (capped at [limit]); the first one found is copied into [out]. */
    fun count(spec: SudokuSpec, grid: IntArray, limit: Int = 2, rnd: Random? = null, out: IntArray? = null): Int {
        val g = grid.copyOf()
        val used = IntArray(spec.houses.size)
        for (c in 0 until spec.size) {
            val d = g[c]
            if (d == 0) continue
            for (h in spec.cellHouses[c]) {
                if (used[h] and bit(d) != 0) return 0
                used[h] = used[h] or bit(d)
            }
        }
        var found = 0
        fun cand(c: Int): Int {
            var m = 0
            for (h in spec.cellHouses[c]) m = m or used[h]
            return spec.full and m.inv()
        }
        fun search(): Boolean { // returns true to stop
            var best = -1
            var bestMask = 0
            var bestCount = 99
            for (c in 0 until spec.size) {
                if (g[c] != 0) continue
                val m = cand(c)
                val k = Integer.bitCount(m)
                if (k == 0) return false
                if (k < bestCount) { best = c; bestMask = m; bestCount = k; if (k == 1) break }
            }
            if (best < 0) {
                if (found == 0 && out != null) g.copyInto(out)
                found++
                return found >= limit
            }
            val ds = digitsOf(bestMask).let { if (rnd != null) it.shuffled(rnd) else it }
            for (d in ds) {
                g[best] = d
                for (h in spec.cellHouses[best]) used[h] = used[h] or bit(d)
                val stop = search()
                for (h in spec.cellHouses[best]) used[h] = used[h] and bit(d).inv()
                g[best] = 0
                if (stop) return true
            }
            return false
        }
        search()
        return found
    }

    fun solve(spec: SudokuSpec, grid: IntArray): IntArray? {
        val out = IntArray(spec.size)
        return if (count(spec, grid, 1, null, out) == 1) out else null
    }
}

// ================================================================ human techniques
enum class Tech(val level: Int) {
    NAKED_SINGLE(0), HIDDEN_SINGLE(1), LOCKED(2), NAKED_PAIR(3), HIDDEN_PAIR(3),
    NAKED_TRIPLE(4), HIDDEN_TRIPLE(4), X_WING(5), XY_WING(6), SWORDFISH(7),
}

/** One logical step: a placement, or eliminations (cell -> digits removed). [house] is the focus for hints. */
class Step(
    val tech: Tech,
    val place: Pair<Int, Int>? = null,
    val eliminate: Map<Int, Int> = emptyMap(),
    val house: House? = null,
    val digit: Int = 0,
    val focus: IntArray = IntArray(0),
)

class Grade(val solved: Boolean, val hardest: Tech?, val steps: Map<Tech, Int>) {
    val advancedSteps get() = steps.filterKeys { it.level >= Tech.X_WING.level }.values.sum()
}

/** Candidate-based solver that only uses human techniques, easiest first. */
class LogicSolver(val spec: SudokuSpec, start: IntArray) {
    val values = start.copyOf()
    val cand = IntArray(spec.size)

    init {
        for (c in 0 until spec.size) if (values[c] == 0) {
            var m = spec.full
            for (p in spec.peers[c]) if (values[p] != 0) m = m and bit(values[p]).inv()
            cand[c] = m
        }
    }

    val solved get() = values.all { it != 0 }

    fun place(c: Int, d: Int) {
        values[c] = d
        cand[c] = 0
        for (p in spec.peers[c]) cand[p] = cand[p] and bit(d).inv()
    }

    fun apply(s: Step) {
        s.place?.let { (c, d) -> place(c, d) }
        s.eliminate.forEach { (c, m) -> cand[c] = cand[c] and m.inv() }
    }

    /** Easiest available step, or null when stuck. */
    fun next(): Step? = nakedSingle() ?: hiddenSingle() ?: locked() ?: nakedSubset(2) ?: hiddenSubset(2)
        ?: nakedSubset(3) ?: hiddenSubset(3) ?: fish(2) ?: xyWing() ?: fish(3)

    fun grade(): Grade {
        val steps = HashMap<Tech, Int>()
        var hardest: Tech? = null
        while (!solved) {
            val s = next() ?: return Grade(false, hardest, steps)
            apply(s)
            steps[s.tech] = (steps[s.tech] ?: 0) + 1
            if (hardest == null || s.tech.level > hardest.level) hardest = s.tech
        }
        return Grade(true, hardest, steps)
    }

    private fun elim(map: MutableMap<Int, Int>, c: Int, m: Int) {
        val hit = cand[c] and m
        if (hit != 0) map[c] = (map[c] ?: 0) or hit
    }

    private fun nakedSingle(): Step? {
        for (c in 0 until spec.size) if (values[c] == 0 && Integer.bitCount(cand[c]) == 1) {
            val d = Integer.numberOfTrailingZeros(cand[c]) + 1
            return Step(Tech.NAKED_SINGLE, place = c to d, digit = d, focus = intArrayOf(c))
        }
        return null
    }

    private fun hiddenSingle(): Step? {
        for (h in spec.houses) for (d in 1..spec.n) {
            var where = -1
            var k = 0
            for (c in h.cells) if (cand[c] and bit(d) != 0) { where = c; k++ }
            if (k == 1 && h.cells.none { values[it] == d }) return Step(Tech.HIDDEN_SINGLE, place = where to d, house = h, digit = d, focus = intArrayOf(where))
        }
        return null
    }

    /** Pointing and claiming, generalised: d's spots in house A all inside house B -> remove d from the rest of B. */
    private fun locked(): Step? {
        for (a in spec.houses) for (d in 1..spec.n) {
            val spots = a.cells.filter { cand[it] and bit(d) != 0 }
            if (spots.size < 2) continue
            for (b in spec.houses) {
                if (b === a) continue
                if (!spots.all { it in b.cells }) continue
                val e = HashMap<Int, Int>()
                for (c in b.cells) if (c !in spots) elim(e, c, bit(d))
                if (e.isNotEmpty()) return Step(Tech.LOCKED, eliminate = e, house = a, digit = d, focus = spots.toIntArray())
            }
        }
        return null
    }

    private fun combos(items: List<Int>, k: Int): Sequence<List<Int>> = sequence {
        val idx = IntArray(k) { it }
        if (items.size < k) return@sequence
        while (true) {
            yield(idx.map { items[it] })
            var i = k - 1
            while (i >= 0 && idx[i] == items.size - k + i) i--
            if (i < 0) break
            idx[i]++
            for (j in i + 1 until k) idx[j] = idx[j - 1] + 1
        }
    }

    private fun nakedSubset(k: Int): Step? {
        val tech = if (k == 2) Tech.NAKED_PAIR else Tech.NAKED_TRIPLE
        for (h in spec.houses) {
            val open = h.cells.filter { values[it] == 0 && Integer.bitCount(cand[it]) in 2..k }
            for (set in combos(open, k)) {
                var union = 0
                for (c in set) union = union or cand[c]
                if (Integer.bitCount(union) != k) continue
                val e = HashMap<Int, Int>()
                for (c in h.cells) if (c !in set && values[c] == 0) elim(e, c, union)
                if (e.isNotEmpty()) return Step(tech, eliminate = e, house = h, focus = set.toIntArray())
            }
        }
        return null
    }

    private fun hiddenSubset(k: Int): Step? {
        val tech = if (k == 2) Tech.HIDDEN_PAIR else Tech.HIDDEN_TRIPLE
        for (h in spec.houses) {
            val digits = (1..spec.n).filter { d -> h.cells.none { values[it] == d } && h.cells.count { cand[it] and bit(d) != 0 } in 2..k }
            for (ds in combos(digits, k)) {
                val cells = h.cells.filter { c -> ds.any { cand[c] and bit(it) != 0 } }
                if (cells.size != k) continue
                var keep = 0
                for (d in ds) keep = keep or bit(d)
                val e = HashMap<Int, Int>()
                for (c in cells) elim(e, c, keep.inv() and spec.full)
                if (e.isNotEmpty()) return Step(tech, eliminate = e, house = h, focus = cells.toIntArray())
            }
        }
        return null
    }

    /** X-Wing (k = 2) and Swordfish (k = 3) on rows and on columns. */
    private fun fish(k: Int): Step? {
        val tech = if (k == 2) Tech.X_WING else Tech.SWORDFISH
        val n = spec.n
        for (d in 1..n) for (byRow in listOf(true, false)) {
            fun cell(line: Int, pos: Int) = if (byRow) line * n + pos else pos * n + line
            val lines = (0 until n).mapNotNull { line ->
                val pos = (0 until n).filter { cand[cell(line, it)] and bit(d) != 0 }
                if (pos.size in 2..k) line to pos else null
            }
            for (set in combos(lines.indices.toList(), k)) {
                val chosen = set.map { lines[it] }
                val cover = chosen.flatMap { it.second }.toSet()
                if (cover.size != k) continue
                val baseLines = chosen.map { it.first }.toSet()
                val e = HashMap<Int, Int>()
                for (line in 0 until n) if (line !in baseLines) for (p in cover) elim(e, cell(line, p), bit(d))
                if (e.isNotEmpty()) {
                    val focus = chosen.flatMap { (line, ps) -> ps.map { cell(line, it) } }.toIntArray()
                    return Step(tech, eliminate = e, digit = d, focus = focus)
                }
            }
        }
        return null
    }

    private fun xyWing(): Step? {
        val bivalue = (0 until spec.size).filter { values[it] == 0 && Integer.bitCount(cand[it]) == 2 }
        for (pivot in bivalue) {
            val pv = cand[pivot]
            val wings = spec.peers[pivot].filter { it in bivalue && Integer.bitCount(cand[it] and pv) == 1 }
            for (a in wings) for (b in wings) {
                if (a >= b) continue
                val z = (cand[a] and pv.inv())
                if (z != (cand[b] and pv.inv()) || Integer.bitCount(z) != 1) continue
                if ((cand[a] and pv) == (cand[b] and pv)) continue
                val e = HashMap<Int, Int>()
                for (c in spec.peers[a]) if (c != b && c != pivot && c in spec.peers[b]) elim(e, c, z)
                if (e.isNotEmpty()) return Step(Tech.XY_WING, eliminate = e, digit = Integer.numberOfTrailingZeros(z) + 1, focus = intArrayOf(pivot, a, b))
            }
        }
        return null
    }
}

/** A hint for the player, computed from their board and the solution. */
sealed interface SudokuHint {
    data class Wrong(val cell: Int) : SudokuHint
    /** The next placement; [via] = an advanced technique used on the way, if any. */
    data class Place(val cell: Int, val digit: Int, val tech: Tech, val house: House?, val via: Tech?, val focus: IntArray) : SudokuHint
    data class Reveal(val cell: Int, val digit: Int) : SudokuHint
}

object SudokuHints {
    fun hint(spec: SudokuSpec, values: IntArray, solution: IntArray): SudokuHint? {
        values.indices.firstOrNull { values[it] != 0 && values[it] != solution[it] }?.let { return SudokuHint.Wrong(it) }
        if (values.all { it != 0 }) return null
        val solver = LogicSolver(spec, values)
        var via: Tech? = null
        repeat(200) {
            val s = solver.next() ?: return@repeat
            if (s.place != null) return SudokuHint.Place(s.place.first, s.place.second, s.tech, s.house, via, s.focus)
            if (via == null || s.tech.level > via!!.level) via = s.tech
            solver.apply(s)
        }
        val c = values.indices.filter { values[it] == 0 }.minBy { Integer.bitCount(solver.cand[it]).let { k -> if (k == 0) 99 else k } }
        return SudokuHint.Reveal(c, solution[c])
    }
}

// ================================================================ generation
enum class SudokuTier { MINI, BEGINNER, EASY, MEDIUM, HARD, EXPERT, MASTER, DIAGONAL }

object SudokuGenerator {
    class Puzzle(val givens: IntArray, val solution: IntArray, val grade: Grade) {
        val clues get() = givens.count { it != 0 }
    }

    fun solution(spec: SudokuSpec, rnd: Random): IntArray {
        val out = IntArray(spec.size)
        check(SudokuSolver.count(spec, IntArray(spec.size), 1, rnd, out) == 1)
        return out
    }

    /** Remove clues in 180-degree-symmetric pairs while the solution stays unique, down to [minClues]. */
    fun puzzle(spec: SudokuSpec, rnd: Random, minClues: Int = 0): Puzzle {
        val sol = solution(spec, rnd)
        val p = sol.copyOf()
        var clues = spec.size
        for (c in (0 until spec.size).shuffled(rnd)) {
            val m = spec.size - 1 - c
            if (p[c] == 0) continue
            val drop = if (m != c && p[m] != 0) 2 else 1
            if (clues - drop < minClues) continue
            val a = p[c]; val b = p[m]
            p[c] = 0; p[m] = 0
            if (SudokuSolver.count(spec, p, 2) != 1) { p[c] = a; p[m] = b } else clues -= drop
        }
        return Puzzle(p, sol, LogicSolver(spec, p).grade())
    }

    fun specFor(tier: SudokuTier) = when (tier) {
        SudokuTier.MINI -> SudokuSpec.MINI
        SudokuTier.DIAGONAL -> SudokuSpec.DIAGONAL
        else -> SudokuSpec.CLASSIC
    }

    private fun minCluesFor(tier: SudokuTier) = when (tier) {
        SudokuTier.BEGINNER -> 38
        SudokuTier.EASY -> 32
        SudokuTier.MINI -> 12
        else -> 0
    }

    /** Does a graded puzzle belong in [tier]? Tiers are defined by the hardest technique needed. */
    fun fits(tier: SudokuTier, p: Puzzle): Boolean {
        val g = p.grade
        if (!g.solved) return false
        val lv = g.hardest?.level ?: 0
        return when (tier) {
            SudokuTier.BEGINNER -> lv <= Tech.HIDDEN_SINGLE.level && p.clues >= 38
            SudokuTier.EASY -> lv <= Tech.HIDDEN_SINGLE.level && p.clues in 32..37
            SudokuTier.MEDIUM -> lv == Tech.LOCKED.level
            SudokuTier.HARD -> lv in Tech.NAKED_PAIR.level..Tech.NAKED_TRIPLE.level
            SudokuTier.EXPERT -> lv in Tech.X_WING.level..Tech.SWORDFISH.level && g.advancedSteps == 1
            SudokuTier.MASTER -> lv >= Tech.X_WING.level && g.advancedSteps >= 2
            SudokuTier.MINI -> lv <= Tech.LOCKED.level
            SudokuTier.DIAGONAL -> lv <= Tech.NAKED_TRIPLE.level
        }
    }

    /** First puzzle from [seed] that fits [tier]; deterministic. Null after [maxTries]. */
    fun forTier(tier: SudokuTier, seed: Long, maxTries: Int = 5000): Puzzle? {
        val rnd = Random(seed)
        val spec = specFor(tier)
        repeat(maxTries) {
            val p = puzzle(spec, rnd, minCluesFor(tier))
            if (fits(tier, p)) return p
        }
        return null
    }
}
