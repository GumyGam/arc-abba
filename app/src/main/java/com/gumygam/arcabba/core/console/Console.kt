package com.gumygam.arcabba.core.console

/*
 * ARC-Abba Console: small turn-based grid games with no instructions. Original games and levels, written for this
 * app (independent of, and not affiliated with, ARC Prize). Rules are pure Kotlin so the solver and tests can drive
 * them without any UI.
 */

enum class Dir(val dr: Int, val dc: Int) {
    UP(-1, 0), DOWN(1, 0), LEFT(0, -1), RIGHT(0, 1);

    /** Left/right swapped, up/down kept: how the second twin moves. */
    fun mirrored(): Dir = when (this) { LEFT -> RIGHT; RIGHT -> LEFT; else -> this }
}

data class Pos(val r: Int, val c: Int) {
    operator fun plus(d: Dir) = Pos(r + d.dr, c + d.dc)
}

sealed interface Action {
    data class Move(val dir: Dir) : Action
    data object A : Action
    data class Tap(val r: Int, val c: Int) : Action
}

enum class Shape { PLAYER, TWIN, KEY, DOOR, EXIT, GOAL, BLOCK, PAD, BRUSH, CAR, SELECTED }

/** One drawn object. [w] x [h] cells from [pos] (cars span several). */
data class Sprite(val pos: Pos, val shape: Shape, val colour: Int, val w: Int = 1, val h: Int = 1)

/** What the console screen shows. [cells]: colour per cell, -1 = empty floor. */
class Screen(
    val rows: Int,
    val cols: Int,
    val cells: IntArray,
    val sprites: List<Sprite>,
    val inventory: List<Int> = emptyList(),
    val target: Pattern? = null,
    val exitRow: Int? = null,
)

/** A small colour pattern (Trail's goal picture). -1 = not part of it. */
class Pattern(val rows: Int, val cols: Int, val cells: IntArray)

/** Result of an action: the new state and whether it counts as a move. */
data class Step(val state: GameState, val counted: Boolean)

interface GameState {
    /** Apply a player action; null when nothing happens (blocked move, empty tap...). */
    fun apply(a: Action): Step?
    val won: Boolean
    fun screen(): Screen
    /** Every state one counted move away, for the solver. Free actions (e.g. selecting a car) are folded in. */
    fun successors(): List<GameState>
    /** Solver identity: excludes UI-only state such as the selected car. */
    val key: Any
}

data class Level(val map: List<String>, val par: Int, val target: List<String> = emptyList())

abstract class ConsoleGame(val id: String) {
    abstract val levels: List<Level>
    abstract fun start(level: Level): GameState
    fun start(index: Int): GameState = start(levels[index])
}

object Solver {
    /** Fewest counted moves from [start] to a won state (breadth-first), or null if none within [maxStates]. */
    fun minMoves(start: GameState, maxStates: Int = 3_000_000): Int? {
        if (start.won) return 0
        val seen = HashSet<Any>()
        seen.add(start.key)
        var frontier = listOf(start)
        var depth = 0
        while (frontier.isNotEmpty()) {
            depth++
            val next = ArrayList<GameState>()
            for (s in frontier) for (n in s.successors()) {
                if (!seen.add(n.key)) continue
                if (n.won) return depth
                next.add(n)
                if (seen.size > maxStates) return null
            }
            frontier = next
        }
        return null
    }
}

object Scoring {
    /** 3 stars at par, 2 within 50% over par, 1 for any other win. */
    fun stars(moves: Int, par: Int): Int = when {
        moves <= par -> 3
        moves * 2 <= par * 3 -> 2
        else -> 1
    }
}

// ---------------------------------------------------------------- shared map parsing
internal class Board(map: List<String>) {
    val rows = map.size
    val cols = map.maxOf { it.length }
    private val g = Array(rows) { r -> CharArray(cols) { c -> map[r].getOrElse(c) { '#' } } }
    operator fun get(p: Pos): Char = if (inside(p)) g[p.r][p.c] else '#'
    fun inside(p: Pos) = p.r in 0 until rows && p.c in 0 until cols
    fun all(): Sequence<Pos> = sequence { for (r in 0 until rows) for (c in 0 until cols) yield(Pos(r, c)) }
    fun find(ch: Char): List<Pos> = all().filter { this[it] == ch }.toList()
    fun walls(): Set<Pos> = find('#').toSet()
    fun wallCells(): IntArray = IntArray(rows * cols) { i -> if (g[i / cols][i % cols] == '#') WALL else -1 }

    companion object { const val WALL = 5 }
}

/** Letter -> ARC colour for keys/doors/blocks/pads: a/A red, b/B blue, c/C green, d/D yellow. */
internal fun colourOf(ch: Char): Int = when (ch.lowercaseChar()) {
    'a' -> 2; 'b' -> 1; 'c' -> 3; 'd' -> 4
    else -> error("no colour for '$ch'")
}

internal fun moveOf(a: Action): Dir? = (a as? Action.Move)?.dir
