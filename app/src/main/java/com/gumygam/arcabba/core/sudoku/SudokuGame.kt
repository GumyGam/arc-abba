package com.gumygam.arcabba.core.sudoku

import kotlinx.serialization.Serializable

/**
 * One Sudoku being played. Immutable: every action returns a new value. Entries are checked against the solution
 * as they are made (like most Sudoku apps): a wrong digit stays visible in red, counts as a mistake and can be
 * erased; a correct digit is locked in.
 */
data class SudokuGame(
    val key: String,
    val spec: SudokuSpec,
    val givens: IntArray,
    val solution: IntArray,
    val values: IntArray = givens.copyOf(),
    val notes: IntArray = IntArray(givens.size),
    val selected: Int = -1,
    val notesMode: Boolean = false,
    val mistakes: Int = 0,
    val hints: Int = 0,
    val seconds: Int = 0,
    private val undoStack: List<Pair<IntArray, IntArray>> = emptyList(),
) {
    val canUndo get() = undoStack.isNotEmpty()
    val solved get() = values.indices.all { values[it] == solution[it] }

    fun isGiven(c: Int) = givens[c] != 0
    fun isWrong(c: Int) = values[c] != 0 && values[c] != solution[c]
    private fun locked(c: Int) = isGiven(c) || (values[c] != 0 && values[c] == solution[c])

    /** How many of digit [d] are still to be placed (correct placements only). */
    fun remaining(d: Int): Int = spec.n - values.indices.count { values[it] == d && values[it] == solution[it] }

    /** Stars: 3 with no mistakes and no hints, 2 with up to two in total, otherwise 1. */
    val stars get() = when (mistakes + hints) { 0 -> 3; in 1..2 -> 2; else -> 1 }

    fun select(c: Int) = copy(selected = if (c in 0 until spec.size) c else -1)
    fun toggleNotes() = copy(notesMode = !notesMode)
    fun tick() = copy(seconds = seconds + 1)

    private fun snapshot() = (undoStack + (values.copyOf() to notes.copyOf())).takeLast(200)

    /**
     * Enter [d] in the selected cell. In notes mode it toggles a pencil mark. Returns the new game and what happened.
     * [autoRemoveNotes] clears [d] from the notes of every peer when it is placed correctly.
     */
    fun input(d: Int, autoRemoveNotes: Boolean = true): Pair<SudokuGame, Event> {
        val c = selected
        if (c < 0 || d !in 1..spec.n || locked(c)) return this to Event.NONE
        if (notesMode) {
            if (values[c] != 0) return this to Event.NONE
            val n = notes.copyOf().also { it[c] = it[c] xor bit(d) }
            return copy(notes = n, undoStack = snapshot()) to Event.NOTE
        }
        if (values[c] == d) return this to Event.NONE
        val v = values.copyOf().also { it[c] = d }
        val n = notes.copyOf().also { it[c] = 0 }
        if (d != solution[c]) return copy(values = v, notes = n, mistakes = mistakes + 1, undoStack = snapshot()) to Event.MISTAKE
        if (autoRemoveNotes) for (p in spec.peers[c]) n[p] = n[p] and bit(d).inv()
        val g = copy(values = v, notes = n, undoStack = snapshot())
        val completed = spec.cellHouses[c].map { spec.houses[it] }.filter { h -> h.cells.all { g.values[it] == solution[it] } }
        return g to when {
            g.solved -> Event.SOLVED
            completed.isNotEmpty() -> Event.HOUSE(completed)
            else -> Event.CORRECT
        }
    }

    fun erase(): SudokuGame {
        val c = selected
        if (c < 0 || locked(c) || (values[c] == 0 && notes[c] == 0)) return this
        return copy(values = values.copyOf().also { it[c] = 0 }, notes = notes.copyOf().also { it[c] = 0 }, undoStack = snapshot())
    }

    /** Fill every empty cell's notes with the digits still possible from the correct entries. */
    fun autoNotes(): SudokuGame {
        val n = IntArray(spec.size)
        for (c in 0 until spec.size) if (values[c] == 0) {
            var m = spec.full
            for (p in spec.peers[c]) if (values[p] != 0 && values[p] == solution[p]) m = m and bit(values[p]).inv()
            n[c] = m
        }
        return copy(notes = n, undoStack = snapshot())
    }

    fun undo(): SudokuGame {
        val (v, n) = undoStack.lastOrNull() ?: return this
        return copy(values = v, notes = n, undoStack = undoStack.dropLast(1))
    }

    /** Apply a hint: erase a wrong digit, or place the hinted digit. Counts as a hint. */
    fun applyHint(h: SudokuHint): SudokuGame = when (h) {
        is SudokuHint.Wrong -> select(h.cell).erase().copy(hints = hints + 1, selected = h.cell)
        is SudokuHint.Place -> select(h.cell).copy(notesMode = false).input(h.digit).first.copy(hints = hints + 1, selected = h.cell)
        is SudokuHint.Reveal -> select(h.cell).copy(notesMode = false).input(h.digit).first.copy(hints = hints + 1, selected = h.cell)
    }

    fun hint(): SudokuHint? = SudokuHints.hint(spec, values, solution)

    fun toSave() = SudokuSave(key, values.toList(), notes.toList(), mistakes, hints, seconds)

    sealed interface Event {
        data object NONE : Event
        data object NOTE : Event
        data object CORRECT : Event
        data object MISTAKE : Event
        data object SOLVED : Event
        class HOUSE(val houses: List<House>) : Event
    }

    override fun equals(other: Any?) = other is SudokuGame && other.key == key && other.values.contentEquals(values) &&
        other.notes.contentEquals(notes) && other.selected == selected && other.notesMode == notesMode &&
        other.mistakes == mistakes && other.hints == hints && other.seconds == seconds

    override fun hashCode() = 31 * key.hashCode() + values.contentHashCode()

    companion object {
        const val MISTAKE_LIMIT = 3

        fun start(key: String, spec: SudokuSpec, givens: IntArray, solution: IntArray, save: SudokuSave? = null): SudokuGame {
            val g = SudokuGame(key, spec, givens, solution)
            if (save == null || save.key != key) return g
            return runCatching {
                require(save.values.size == spec.size && save.notes.size == spec.size)
                val v = IntArray(spec.size) { i -> if (givens[i] != 0) givens[i] else save.values[i].also { require(it in 0..spec.n) } }
                val n = IntArray(spec.size) { i -> save.notes[i].also { require(it in 0..spec.full) } }
                g.copy(values = v, notes = n, mistakes = save.mistakes.coerceIn(0, 999), hints = save.hints.coerceIn(0, 999),
                    seconds = save.seconds.coerceIn(0, 360_000))
            }.getOrDefault(g)
        }
    }
}

/** An unfinished game, stored so the player can leave and resume. */
@Serializable
data class SudokuSave(val key: String, val values: List<Int>, val notes: List<Int>, val mistakes: Int, val hints: Int, val seconds: Int)

/** Daily Sudoku: a classic puzzle generated from the date; difficulty climbs through the week (Mon easy .. Sun expert). */
object SudokuDaily {
    fun tier(dayOfWeek: Int): SudokuTier = when (dayOfWeek) { // 1 = Monday
        1, 2 -> SudokuTier.EASY
        3, 4 -> SudokuTier.MEDIUM
        5, 6 -> SudokuTier.HARD
        else -> SudokuTier.EXPERT
    }

    fun puzzle(epochDay: Long, dayOfWeek: Int): SudokuGenerator.Puzzle {
        val tier = tier(dayOfWeek)
        return SudokuGenerator.forTier(tier, epochDay * 7919 + 17, maxTries = 20_000)
            ?: SudokuGenerator.forTier(SudokuTier.MEDIUM, epochDay, maxTries = 20_000)!!
    }

    fun key(epochDay: Long) = "daily:$epochDay"
}

fun formatTime(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
