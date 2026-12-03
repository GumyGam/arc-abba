package com.gumygam.arcabba.core.console

// ================================================================ Keys: keys open doors of their colour
object Keys : ConsoleGame("keys") {
    override val levels get() = Levels.keys
    override fun start(level: Level): GameState {
        val b = Board(level.map)
        val keys = b.all().filter { b[it] in 'a'..'d' }.associateWith { colourOf(b[it]) }
        val doors = b.all().filter { b[it] in 'A'..'D' }.associateWith { colourOf(b[it]) }
        val spec = KeysSpec(b.rows, b.cols, b.walls(), keys, doors, b.find('E').single(), b.wallCells())
        return KeysState(spec, b.find('P').single(), emptyList(), emptySet(), emptySet())
    }
}

internal class KeysSpec(
    val rows: Int, val cols: Int, val walls: Set<Pos>, val keys: Map<Pos, Int>, val doors: Map<Pos, Int>,
    val exit: Pos, val wallCells: IntArray,
)

internal data class KeysState(
    val spec: KeysSpec, val p: Pos, val held: List<Int>, val taken: Set<Pos>, val opened: Set<Pos>,
) : GameState {
    override val key get() = listOf(p, held, taken, opened)
    override val won get() = p == spec.exit

    private fun move(d: Dir): KeysState? {
        val n = p + d
        if (n.r !in 0 until spec.rows || n.c !in 0 until spec.cols || n in spec.walls) return null
        var held = held
        var opened = opened
        var taken = taken
        val door = spec.doors[n]
        if (door != null && n !in opened) {
            if (door !in held) return null
            held = held - door // a key is used up by the door it opens
            opened = opened + n
        }
        val k = spec.keys[n]
        if (k != null && n !in taken) {
            held = (held + k).sorted()
            taken = taken + n
        }
        return copy(p = n, held = held, taken = taken, opened = opened)
    }

    override fun apply(a: Action): Step? = moveOf(a)?.let { move(it) }?.let { Step(it, true) }
    override fun successors() = Dir.entries.mapNotNull { move(it) }

    override fun screen(): Screen {
        val sprites = ArrayList<Sprite>()
        spec.doors.forEach { (pos, c) -> if (pos !in opened) sprites += Sprite(pos, Shape.DOOR, c) }
        spec.keys.forEach { (pos, c) -> if (pos !in taken) sprites += Sprite(pos, Shape.KEY, c) }
        sprites += Sprite(spec.exit, Shape.EXIT, 4)
        sprites += Sprite(p, Shape.PLAYER, 8)
        return Screen(spec.rows, spec.cols, spec.wallCells, sprites, inventory = held)
    }
}

// ================================================================ Sorter: push each block onto a pad of its colour
object Sorter : ConsoleGame("sorter") {
    override val levels get() = Levels.sorter
    override fun start(level: Level): GameState {
        val b = Board(level.map)
        val blocks = b.all().filter { b[it] in 'a'..'d' }.associateWith { colourOf(b[it]) }
        val pads = b.all().filter { b[it] in 'A'..'D' }.associateWith { colourOf(b[it]) }
        return SorterState(SorterSpec(b.rows, b.cols, b.walls(), pads, b.wallCells()), b.find('P').single(), blocks)
    }
}

internal class SorterSpec(val rows: Int, val cols: Int, val walls: Set<Pos>, val pads: Map<Pos, Int>, val wallCells: IntArray)

internal data class SorterState(val spec: SorterSpec, val p: Pos, val blocks: Map<Pos, Int>) : GameState {
    override val key get() = listOf(p, blocks)
    override val won get() = spec.pads.all { (pos, c) -> blocks[pos] == c }

    private fun free(q: Pos) = q.r in 0 until spec.rows && q.c in 0 until spec.cols && q !in spec.walls

    private fun move(d: Dir): SorterState? {
        val n = p + d
        if (!free(n)) return null
        val block = blocks[n] ?: return copy(p = n)
        val beyond = n + d
        if (!free(beyond) || beyond in blocks) return null // one block at a time
        return copy(p = n, blocks = blocks - n + (beyond to block))
    }

    override fun apply(a: Action): Step? = moveOf(a)?.let { move(it) }?.let { Step(it, true) }
    override fun successors() = Dir.entries.mapNotNull { move(it) }

    override fun screen(): Screen {
        val sprites = ArrayList<Sprite>()
        spec.pads.forEach { (pos, c) -> sprites += Sprite(pos, Shape.PAD, c) }
        blocks.forEach { (pos, c) -> sprites += Sprite(pos, Shape.BLOCK, c) }
        sprites += Sprite(p, Shape.PLAYER, 8)
        return Screen(spec.rows, spec.cols, spec.wallCells, sprites)
    }
}

// ================================================================ Trail: every step paints; draw the small picture
object Trail : ConsoleGame("trail") {
    override val levels get() = Levels.trail
    override fun start(level: Level): GameState {
        val b = Board(level.map)
        val t = Board(level.target)
        val target = t.all().filter { t[it].isDigit() }.associateWith { t[it].digitToInt() }
        val pads = b.all().filter { b[it].isDigit() }.associateWith { b[it].digitToInt() }
        val start = b.find('P').single()
        val brush = target[start] ?: error("trail start must be part of the picture")
        val pattern = Pattern(t.rows, t.cols, IntArray(t.rows * t.cols) { i -> target[Pos(i / t.cols, i % t.cols)] ?: -1 })
        val spec = TrailSpec(b.rows, b.cols, b.walls(), pads, target, pattern, b.wallCells())
        return TrailState(spec, start, brush, mapOf(start to brush))
    }
}

internal class TrailSpec(
    val rows: Int, val cols: Int, val walls: Set<Pos>, val pads: Map<Pos, Int>, val target: Map<Pos, Int>,
    val pattern: Pattern, val wallCells: IntArray,
)

internal data class TrailState(val spec: TrailSpec, val p: Pos, val brush: Int, val painted: Map<Pos, Int>) : GameState {
    override val key get() = listOf(p, brush, painted)
    override val won get() = painted == spec.target

    private fun move(d: Dir): TrailState? {
        val n = p + d
        if (n.r !in 0 until spec.rows || n.c !in 0 until spec.cols || n in spec.walls) return null
        spec.pads[n]?.let { return copy(p = n, brush = it) } // a pad changes the brush and is never painted
        if (n in painted) return null // paint is wet: no walking back over it
        return copy(p = n, painted = painted + (n to brush))
    }

    override fun apply(a: Action): Step? = moveOf(a)?.let { move(it) }?.let { Step(it, true) }

    /** Solver prunes paint that can never match the picture (a wrong cell cannot be repainted). */
    override fun successors() = Dir.entries.mapNotNull { move(it) }.filter { s ->
        s.painted.size == painted.size || s.painted[s.p] == spec.target[s.p]
    }

    override fun screen(): Screen {
        val cells = spec.wallCells.copyOf()
        painted.forEach { (pos, c) -> cells[pos.r * spec.cols + pos.c] = c }
        val sprites = ArrayList<Sprite>()
        spec.pads.forEach { (pos, c) -> sprites += Sprite(pos, Shape.PAD, c) }
        sprites += Sprite(p, Shape.BRUSH, brush)
        return Screen(spec.rows, spec.cols, cells, sprites, target = spec.pattern)
    }
}

// ================================================================ Twins: one moves as told, the other mirrored
object Twins : ConsoleGame("twins") {
    override val levels get() = Levels.twins
    override fun start(level: Level): GameState {
        val b = Board(level.map)
        val spec = TwinsSpec(b.rows, b.cols, b.walls(), b.find('G').single(), b.find('H').single(), b.wallCells())
        return TwinsState(spec, b.find('P').single(), b.find('Q').single())
    }
}

internal class TwinsSpec(val rows: Int, val cols: Int, val walls: Set<Pos>, val goalP: Pos, val goalQ: Pos, val wallCells: IntArray)

internal data class TwinsState(val spec: TwinsSpec, val p: Pos, val q: Pos) : GameState {
    override val key get() = p to q
    override val won get() = p == spec.goalP && q == spec.goalQ

    private fun step(from: Pos, d: Dir): Pos {
        val n = from + d
        return if (n.r !in 0 until spec.rows || n.c !in 0 until spec.cols || n in spec.walls) from else n
    }

    private fun move(d: Dir): TwinsState? {
        val np = step(p, d)
        val nq = step(q, d.mirrored())
        return if (np == p && nq == q) null else copy(p = np, q = nq)
    }

    override fun apply(a: Action): Step? = moveOf(a)?.let { move(it) }?.let { Step(it, true) }
    override fun successors() = Dir.entries.mapNotNull { move(it) }

    override fun screen() = Screen(
        spec.rows, spec.cols, spec.wallCells,
        listOf(Sprite(spec.goalP, Shape.GOAL, 8), Sprite(spec.goalQ, Shape.GOAL, 6), Sprite(p, Shape.PLAYER, 8), Sprite(q, Shape.TWIN, 6)),
    )
}

// ================================================================ Gridlock: slide cars to free the red one
object Gridlock : ConsoleGame("gridlock") {
    override val levels get() = Levels.gridlock
    override fun start(level: Level): GameState {
        val b = Board(level.map)
        val letters = b.all().map { b[it] }.filter { it in 'A'..'Z' }.distinct().sortedBy { if (it == 'R') ' ' else it }.toList()
        require(letters.firstOrNull() == 'R') { "gridlock level needs a red car R" }
        val cars = letters.map { ch ->
            val cells = b.find(ch)
            val horizontal = cells.all { it.r == cells[0].r }
            require(horizontal || cells.all { it.c == cells[0].c }) { "car $ch not straight" }
            Car(cells.minWith(compareBy({ it.r }, { it.c })), cells.size, horizontal)
        }
        require(cars[0].horizontal) { "red car must be horizontal" }
        return GridlockState(GridlockSpec(b.rows, b.cols, b.walls(), cars.map { it.len }, cars.map { it.horizontal }, b.wallCells()),
            cars.map { it.head }, 0)
    }
}

internal data class Car(val head: Pos, val len: Int, val horizontal: Boolean)

internal class GridlockSpec(
    val rows: Int, val cols: Int, val walls: Set<Pos>, val lens: List<Int>, val horizontal: List<Boolean>, val wallCells: IntArray,
)

internal data class GridlockState(val spec: GridlockSpec, val heads: List<Pos>, val selected: Int) : GameState {
    override val key get() = heads
    override val won get() = heads[0].c + spec.lens[0] == spec.cols

    private fun cells(i: Int, head: Pos = heads[i]): List<Pos> =
        List(spec.lens[i]) { k -> if (spec.horizontal[i]) Pos(head.r, head.c + k) else Pos(head.r + k, head.c) }

    private fun occupied(except: Int): Set<Pos> = heads.indices.filter { it != except }.flatMap { cells(it) }.toSet()

    private fun slide(i: Int, d: Dir): GridlockState? {
        if (spec.horizontal[i] != (d == Dir.LEFT || d == Dir.RIGHT)) return null
        val head = heads[i] + d
        val moved = cells(i, head)
        val blocked = occupied(i)
        if (moved.any { it.r !in 0 until spec.rows || it.c !in 0 until spec.cols || it in spec.walls || it in blocked }) return null
        return copy(heads = heads.toMutableList().also { it[i] = head }, selected = i)
    }

    override fun apply(a: Action): Step? = when (a) {
        is Action.Move -> slide(selected, a.dir)?.let { Step(it, true) }
        Action.A -> Step(copy(selected = (selected + 1) % heads.size), false)
        is Action.Tap -> heads.indices.firstOrNull { Pos(a.r, a.c) in cells(it) }
            ?.takeIf { it != selected }?.let { Step(copy(selected = it), false) }
    }

    override fun successors() = heads.indices.flatMap { i -> Dir.entries.mapNotNull { slide(i, it) } }

    override fun screen(): Screen {
        val sprites = heads.indices.map { i ->
            val colour = if (i == 0) 2 else CAR_COLOURS[(i - 1) % CAR_COLOURS.size]
            val w = if (spec.horizontal[i]) spec.lens[i] else 1
            val h = if (spec.horizontal[i]) 1 else spec.lens[i]
            Sprite(heads[i], if (i == selected) Shape.SELECTED else Shape.CAR, colour, w, h)
        }
        return Screen(spec.rows, spec.cols, spec.wallCells, sprites, exitRow = heads[0].r)
    }

    companion object { val CAR_COLOURS = listOf(1, 3, 4, 6, 7, 8, 9) }
}

val ConsoleGames: List<ConsoleGame> = listOf(Keys, Sorter, Trail, Twins, Gridlock)
