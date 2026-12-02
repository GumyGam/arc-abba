package com.gumygam.arcabba.core

/** Immutable ARC grid: [rows] x [cols] cells, each a colour 0..9. */
class Grid private constructor(val rows: Int, val cols: Int, private val cells: IntArray) {

    init {
        require(rows in 1..MAX && cols in 1..MAX) { "grid size $rows x $cols out of range" }
    }

    operator fun get(r: Int, c: Int): Int = cells[r * cols + c]

    fun set(r: Int, c: Int, colour: Int): Grid {
        if (this[r, c] == colour) return this
        val copy = cells.copyOf()
        copy[r * cols + c] = colour
        return Grid(rows, cols, copy)
    }

    /** 4-connected flood fill from (r, c) with [colour]. */
    fun floodFill(r: Int, c: Int, colour: Int): Grid {
        val target = this[r, c]
        if (target == colour) return this
        val copy = cells.copyOf()
        val stack = ArrayDeque<Int>()
        stack.addLast(r * cols + c)
        while (stack.isNotEmpty()) {
            val i = stack.removeLast()
            if (copy[i] != target) continue
            copy[i] = colour
            val rr = i / cols
            val cc = i % cols
            if (rr > 0) stack.addLast(i - cols)
            if (rr < rows - 1) stack.addLast(i + cols)
            if (cc > 0) stack.addLast(i - 1)
            if (cc < cols - 1) stack.addLast(i + 1)
        }
        return Grid(rows, cols, copy)
    }

    /** Resize keeping the top-left content; new cells are colour 0. */
    fun resize(newRows: Int, newCols: Int): Grid {
        val r2 = newRows.coerceIn(1, MAX)
        val c2 = newCols.coerceIn(1, MAX)
        val out = IntArray(r2 * c2)
        for (r in 0 until minOf(rows, r2)) for (c in 0 until minOf(cols, c2)) out[r * c2 + c] = this[r, c]
        return Grid(r2, c2, out)
    }

    fun encode(): String = (0 until rows).joinToString("|") { r ->
        buildString { for (c in 0 until cols) append(this@Grid[r, c]) }
    }

    override fun equals(other: Any?): Boolean =
        other is Grid && other.rows == rows && other.cols == cols && other.cells.contentEquals(cells)

    override fun hashCode(): Int = 31 * (31 * rows + cols) + cells.contentHashCode()

    override fun toString(): String = "Grid(${rows}x$cols ${encode()})"

    companion object {
        const val MAX = 30
        const val COLOURS = 10

        fun blank(rows: Int, cols: Int): Grid =
            Grid(rows.coerceIn(1, MAX), cols.coerceIn(1, MAX), IntArray(rows.coerceIn(1, MAX) * cols.coerceIn(1, MAX)))

        /** Decode "01|23" into a grid. Throws on ragged rows or bad digits. */
        fun decode(s: String): Grid {
            val lines = s.split('|')
            val cols = lines.first().length
            require(lines.all { it.length == cols }) { "ragged grid" }
            val cells = IntArray(lines.size * cols)
            lines.forEachIndexed { r, line ->
                line.forEachIndexed { c, ch ->
                    val v = ch - '0'
                    require(v in 0 until COLOURS) { "bad colour '$ch'" }
                    cells[r * cols + c] = v
                }
            }
            return Grid(lines.size, cols, cells)
        }
    }
}
