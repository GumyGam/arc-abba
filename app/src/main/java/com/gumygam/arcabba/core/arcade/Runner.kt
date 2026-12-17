package com.gumygam.arcabba.core.arcade

import kotlin.math.floor
import kotlin.random.Random

/**
 * Beat Hop: an original one-tap runner. The hero rolls right at four tiles per beat and a jump lasts exactly one
 * beat, so obstacles land on the music. Rows: row 0 is the ground ('#' solid, ' ' pit); rows 1.. sit above it.
 * '#' block, '^' shard (deadly), 'o' gem, 'J' jump pad, 'R' air ring (tap inside it to jump again).
 */
class RunnerLevel(val index: Int, val bpm: Int, val rows: Array<CharArray>) {
    val length = rows[0].size
    val beat = 60f / bpm
    val speed = TILES_PER_BEAT / beat
    val jumpV = 4f * JUMP_HEIGHT / beat
    val gravity = 8f * JUMP_HEIGHT / (beat * beat)
    /** Gem positions (column, row), in level order: gem k sets bit k. */
    val gems: List<Pair<Int, Int>> = buildList {
        for (c in 0 until rows[0].size) for (r in 1 until rows.size) if (rows[r][c] == 'o') add(c to r)
    }

    fun at(col: Int, row: Int): Char = if (row < 0 || row >= rows.size || col < 0 || col >= length) (if (row == 0 && col >= length) '#' else ' ') else rows[row][col]
    fun solid(col: Int, row: Int) = at(col, row) == '#'

    companion object {
        const val TILES_PER_BEAT = 4f
        const val JUMP_HEIGHT = 2.3f
        const val ROWS = 5
    }
}

object RunnerLevels {
    const val COUNT = 8
    private const val W = 16

    // Each chunk is one bar (16 tiles): rows 3, 2, 1 and the ground, top to bottom. '.' is empty.
    private val EASY = listOf(
        arrayOf("......o.........", "................", "......^.........", "################"),
        arrayOf("............o...", "................", "....^.......^...", "################"),
        arrayOf("......o.........", "................", "......#.........", "################"),
        arrayOf(".......o........", "................", "................", "######..########"),
        arrayOf("..o.............", "................", "..^...^...^.....", "################"),
    )
    private val MEDIUM = listOf(
        arrayOf(".......o........", "................", "......^^........", "################"),
        arrayOf("...........o....", "................", "....#......^....", "################"),
        arrayOf("........o.......", "................", "................", "######...#######"),
        arrayOf("...o............", "................", "...^..##...^....", "################"),
        arrayOf("................", "................", "...#########....", "################"),
        arrayOf(".........o......", "................", ".........^......", "#####..#########"),
    )
    private val HARD = listOf(
        arrayOf("................", "........##......", "....#...##......", "################"),
        arrayOf(".......o........", "................", ".....J^^^.......", "################"),
        arrayOf(".......R........", "................", "................", "#####......#####"),
        arrayOf(".....o..........", "................", "....^^...#.^^...", "################"),
        arrayOf("................", "......^.........", "...#########....", "################"),
        arrayOf("............o...", "................", "..^^.......^^...", "######.#########"),
    )
    private val POOLS = listOf(EASY, MEDIUM, HARD)
    private val BPM = listOf(100, 108, 116, 122, 128, 134, 140, 148)
    private val BARS = listOf(10, 12, 14, 16, 18, 20, 22, 24)
    private val SEEDS = longArrayOf(7, 8, 9, 10, 25, 40, 258, 56)
    private val cache = arrayOfNulls<RunnerLevel>(COUNT)

    fun level(index: Int): RunnerLevel {
        require(index in 0 until COUNT)
        return cache[index] ?: generate(index, SEEDS[index]).also { cache[index] = it }
    }

    /** Build level [index] from a seed. The shipped seeds are the ones the tests prove beatable. */
    fun generate(index: Int, seed: Long): RunnerLevel {
        val rnd = Random(seed)
        val bars = BARS[index]
        val chunks = ArrayList<Array<String>>()
        var last = -1
        for (b in 0 until bars) {
            // Difficulty ramps inside a level and from level to level.
            val heat = index / (COUNT - 1f) * 0.75f + b / bars.toFloat() * 0.35f
            val roll = rnd.nextFloat()
            val pid = when {
                roll < heat - 0.35f -> 2
                roll < heat + 0.25f -> 1
                else -> 0
            }
            val pool = POOLS[pid]
            var pick = rnd.nextInt(pool.size)
            if (pid * 31 + pick == last) pick = (pick + 1) % pool.size
            last = pid * 31 + pick
            chunks += pool[pick]
        }
        val total = W / 2 + bars * W + W
        val rows = Array(RunnerLevel.ROWS) { CharArray(total) { ' ' } }
        java.util.Arrays.fill(rows[0], '#')
        // Keep three gems, spread through the level; the rest of the authored gems are dropped.
        val gemBars = setOf(bars / 4, bars / 2, bars * 3 / 4)
        var pending = 0
        chunks.forEachIndexed { b, ch ->
            val x0 = W / 2 + b * W
            if (b in gemBars) pending++
            for (c in 0 until W) {
                rows[0][x0 + c] = if (ch[3][c] == '#') '#' else ' '
                for (r in 1..3) {
                    val t = ch[3 - r][c]
                    if (t == '.') continue
                    if (t == 'o') { if (pending > 0) { rows[r][x0 + c] = 'o'; pending-- } }
                    else rows[r][x0 + c] = t
                }
            }
        }
        // Any gem still owed sits over the flat run-out: one last jump collects it.
        var tail = W / 2 + bars * W + 3
        while (pending > 0) { rows[3][tail] = 'o'; tail += 5; pending-- }
        return RunnerLevel(index, BPM[index], rows)
    }
}

/** The running game. Fixed time step; the same inputs always give the same run. */
class RunnerWorld(val level: RunnerLevel) {
    var x = 0f
    var y = 0f
    var vy = 0f
    var onGround = true
    var dead = false
    var won = false
    var tick = 0
    var gems = 0
    var jumps = 0
    private var buffer = 0f
    private var ringUsed = -1
    /** What happened in the last step, for sound and effects: 1 jump, 2 pad, 3 ring, 4 gem, 5 land. */
    var event = 0

    val percent get() = (x / (level.length - HERO) * 100f).toInt().coerceIn(0, if (won) 100 else 99)
    val time get() = tick * DT
    /** How far into the current beat we are, 0..1. */
    val beatPhase get() = (time / level.beat) % 1f

    /** Remember a tap for a moment, so a tap just before landing still jumps. */
    fun press() { buffer = 0.11f }

    fun copyFrom(o: RunnerWorld) {
        x = o.x; y = o.y; vy = o.vy; onGround = o.onGround; dead = o.dead; won = o.won; tick = o.tick
        gems = o.gems; jumps = o.jumps; buffer = o.buffer; ringUsed = o.ringUsed
    }

    private fun ringAt(): Int {
        val c0 = floor(x).toInt(); val c1 = floor(x + HERO).toInt()
        val r0 = floor(y).toInt() + 1; val r1 = floor(y + HERO).toInt() + 1
        for (c in c0..c1) for (r in r0..r1) if (level.at(c, r) == 'R') return c * 8 + r
        return -1
    }

    /** True when a tap right now would do something. */
    fun canJump(): Boolean = !dead && !won && (onGround || ringAt().let { it >= 0 && it != ringUsed })

    fun step(held: Boolean) {
        if (dead || won) return
        event = 0
        tick++
        buffer -= DT
        val want = buffer > 0f || (held && onGround)
        if (want && onGround) {
            vy = level.jumpV; onGround = false; buffer = 0f; jumps++; event = 1
        } else if (buffer > 0f) {
            val ring = ringAt()
            if (ring >= 0 && ring != ringUsed) { vy = level.jumpV * 0.95f; ringUsed = ring; buffer = 0f; jumps++; event = 3 }
        }
        val prevY = y
        x += level.speed * DT
        if (!onGround) { vy -= level.gravity * DT; y += vy * DT }

        val c0 = floor(x).toInt(); val c1 = floor(x + HERO - 0.001f).toInt()
        // Land on the highest surface under the feet that we were above a moment ago.
        var top = Float.NEGATIVE_INFINITY
        for (c in c0..c1) for (r in RunnerLevel.ROWS - 1 downTo 0) if (level.solid(c, r)) {
            val t = r.toFloat() // top of row r is at height r
            if (t <= prevY + 0.001f) { top = maxOf(top, t); break }
        }
        if (vy <= 0f && y <= top) {
            if (!onGround) event = 5
            y = top; vy = 0f; onGround = true
        } else if (onGround && top < y - 0.001f) onGround = false

        // Anything solid still overlapping the body is a crash (a wall or a ceiling).
        val r0 = floor(y + 0.001f).toInt() + 1; val r1 = floor(y + HERO - 0.001f).toInt() + 1
        for (c in c0..c1) for (r in r0..r1) {
            when (level.at(c, r)) {
                '#' -> { dead = true; return }
                '^' -> if (x + HERO > c + 0.25f && x < c + 0.75f && y < r - 1 + 0.7f) { dead = true; return }
                'o' -> { val i = level.gems.indexOf(c to r); if (i >= 0 && gems and (1 shl i) == 0) { gems = gems or (1 shl i); event = 4 } }
                'J' -> if (onGround) { vy = level.jumpV * 1.35f; onGround = false; jumps++; event = 2 }
            }
        }
        if (y < -3f) { dead = true; return }
        if (x >= level.length - HERO) won = true
    }

    companion object {
        const val DT = 1f / 120f
        const val HERO = 0.8f
    }
}

/** Proves a level can be finished, by trying taps. [every]: only tap on every n-th tick (bigger = sloppier timing). */
object RunnerBot {
    fun solve(level: RunnerLevel, every: Int = 1, phase: Int = 0): List<Int>? {
        val seen = HashSet<Long>()
        val taps = ArrayList<Int>()
        // Depth-first over "tap now or not", iteratively, with snapshots at each decision point.
        class Frame(val snap: RunnerWorld, var tried: Int, val tapsSize: Int)
        val stack = ArrayList<Frame>()
        val w = RunnerWorld(level)
        var guard = 0
        while (true) {
            if (++guard > 6_000_000) return null
            if (w.won) return taps.toList()
            var backtrack = w.dead
            if (!backtrack) {
                val decide = w.canJump() && (w.tick + phase) % every == 0
                if (decide) {
                    val key = (w.tick.toLong() shl 32) or ((((w.y + 4f) * 64f).toLong() and 0xFFFF) shl 16) or (((w.vy + 40f) * 8f).toLong() and 0xFFFF)
                    if (!seen.add(key)) backtrack = true
                    else { stack += Frame(RunnerWorld(level).also { it.copyFrom(w) }, 0, taps.size); w.step(false) }
                } else w.step(false)
            }
            if (backtrack) {
                while (true) {
                    val f = stack.removeLastOrNull() ?: return null
                    if (f.tried == 0) {
                        w.copyFrom(f.snap)
                        while (taps.size > f.tapsSize) taps.removeAt(taps.size - 1)
                        taps += w.tick
                        f.tried = 1
                        stack += f
                        w.press(); w.step(false)
                        break
                    }
                }
            }
        }
    }
}
