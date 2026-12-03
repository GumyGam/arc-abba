package com.gumygam.arcabba.core

enum class Tool { PENCIL, FILL, PICKER }

/** Grid plus bounded undo/redo history. Immutable: every edit returns a new value. */
data class History(
    val current: Grid,
    val undo: List<Grid> = emptyList(),
    val redo: List<Grid> = emptyList(),
) {
    val canUndo get() = undo.isNotEmpty()
    val canRedo get() = redo.isNotEmpty()

    /** Commit [next] as a new step. No-op edits are not recorded. */
    fun push(next: Grid): History =
        if (next == current) this else History(next, (undo + current).takeLast(LIMIT), emptyList())

    /** Replace current without a history step (used while dragging a stroke). */
    fun replace(next: Grid): History = copy(current = next)

    fun undo(): History = if (!canUndo) this else History(undo.last(), undo.dropLast(1), redo + current)
    fun redo(): History = if (!canRedo) this else History(redo.last(), undo + current, redo.dropLast(1))

    companion object { const val LIMIT = 200 }
}

/**
 * Full play state for one puzzle: one editable grid per test input, the
 * active tool and colour, and the per-test attempts.
 */
data class Session(
    val puzzle: Puzzle,
    val testIndex: Int = 0,
    val tool: Tool = Tool.PENCIL,
    val colour: Int = 1,
    val histories: List<History> = puzzle.test.map { History(it.input) },
    val attempts: List<TestAttempt> = puzzle.test.map { TestAttempt() },
    /** Grid before the current drag stroke started, so a stroke is one undo step. */
    val strokeBase: Grid? = null,
) {
    val history get() = histories[testIndex]
    val grid get() = history.current
    val attempt get() = attempts[testIndex]
    val testInput get() = puzzle.test[testIndex].input
    val finished get() = attempts.all { it.solved || it.failed }
    val allSolved get() = attempts.all { it.solved }

    private fun withHistory(h: History) = copy(histories = histories.toMutableList().also { it[testIndex] = h })

    fun selectTest(i: Int) = copy(testIndex = i.coerceIn(0, puzzle.test.lastIndex), strokeBase = null)
    fun selectTool(t: Tool) = copy(tool = t)
    fun selectColour(c: Int) = copy(colour = c.coerceIn(0, 9), tool = if (tool == Tool.PICKER) Tool.PENCIL else tool)

    /** A tap or the first cell of a drag. */
    fun touch(r: Int, c: Int): Session {
        if (r !in 0 until grid.rows || c !in 0 until grid.cols) return this
        return when (tool) {
            Tool.PICKER -> copy(colour = grid[r, c], tool = Tool.PENCIL)
            Tool.FILL -> withHistory(history.push(grid.floodFill(r, c, colour)))
            Tool.PENCIL -> withHistory(history.replace(grid.set(r, c, colour))).copy(strokeBase = grid)
        }
    }

    /** Further cells of a pencil drag. */
    fun drag(r: Int, c: Int): Session {
        if (tool != Tool.PENCIL || strokeBase == null) return this
        if (r !in 0 until grid.rows || c !in 0 until grid.cols) return this
        return withHistory(history.replace(grid.set(r, c, colour)))
    }

    /** End of a pencil stroke: record it as a single undo step. */
    fun endStroke(): Session {
        val base = strokeBase ?: return this
        val painted = grid
        return withHistory(History(base, history.undo, history.redo).push(painted)).copy(strokeBase = null)
    }

    /** Abandon the current stroke (e.g. the gesture became a pinch). */
    fun cancelStroke(): Session {
        val base = strokeBase ?: return this
        return withHistory(history.replace(base)).copy(strokeBase = null)
    }

    fun copyInput() = withHistory(history.push(testInput))
    fun clear() = withHistory(history.push(Grid.blank(grid.rows, grid.cols)))
    fun resize(rows: Int, cols: Int) = withHistory(history.push(grid.resize(rows, cols)))
    fun undo() = withHistory(history.undo())
    fun redo() = withHistory(history.redo())

    fun submit(): Pair<Session, SubmitResult> {
        val (next, result) = Rules.submit(attempt, grid, puzzle.test[testIndex].output)
        val s = copy(attempts = attempts.toMutableList().also { it[testIndex] = next })
        // Move on to the next unfinished test automatically when this one is done.
        val nextTest = if (next.solved || next.failed)
            s.attempts.indices.firstOrNull { !s.attempts[it].solved && !s.attempts[it].failed } ?: testIndex
        else testIndex
        return s.copy(testIndex = nextTest) to result
    }

    companion object {
        /**
         * New session. Official ARC rules: the answer starts as a copy of the test input and the player sets the
         * size. With [sizedToAnswer] (Settings) it starts at the expected output size: the input itself when the
         * sizes already match, otherwise a blank grid of the answer's rows x columns.
         */
        fun start(puzzle: Puzzle, sizedToAnswer: Boolean): Session =
            Session(puzzle, histories = puzzle.test.map { History(startGrid(it, sizedToAnswer)) })

        fun startGrid(test: Example, sizedToAnswer: Boolean): Grid {
            val sameSize = test.input.rows == test.output.rows && test.input.cols == test.output.cols
            return if (!sizedToAnswer || sameSize) test.input else Grid.blank(test.output.rows, test.output.cols)
        }
    }
}
