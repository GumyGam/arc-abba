package com.gumygam.arcabba.core.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import java.io.File

private fun g(s: String) = IntArray(s.length) { if (s[it] == '.') 0 else s[it] - '0' }

/** Regenerates assets/sudoku.json. Run: ./gradlew :app:testDebugUnitTest -PnoScreenshots -PgenSudoku --tests '*SudokuPackGen' */
class SudokuPackGen {
    @Test fun generate() {
        Assume.assumeTrue(System.getProperty("genSudoku") != null)
        val packs = SudokuPacks.PLAN.mapIndexed { i, (tier, n) ->
            val t0 = System.currentTimeMillis()
            SudokuPacks.generate(tier, n, 2026L * 100 + i).also { println("GEN ${it.id}: ${it.levels.size} in ${System.currentTimeMillis() - t0} ms") }
        }
        File(System.getProperty("assetsDir"), "sudoku.json").writeText(SudokuPacks.encode(packs))
    }
}

class SudokuEngineTest {
    // A well-known easy classic puzzle and its solution.
    private val easy = g("53..7....6..195....98....6.8...6...34..8.3..17...2...6.6....28....419..5....8..79")
    private val easySol = g("534678912672195348198342567859761423426853791713924856961537284287419635345286179")

    @Test fun specGeometry() {
        val s = SudokuSpec.CLASSIC
        assertEquals(27, s.houses.size); assertEquals(20, s.peers[0].size)
        assertEquals(29, SudokuSpec.DIAGONAL.houses.size); assertEquals(26, SudokuSpec.DIAGONAL.peers[0].size)
        val m = SudokuSpec.MINI
        assertEquals(18, m.houses.size); assertEquals(0, m.box(0)); assertEquals(1, m.box(3)); assertEquals(2, m.box(12))
        assertTrue(m.houses.filter { it.kind == HouseKind.BOX }.all { it.cells.size == 6 })
    }

    @Test fun solverCountsAndSolves() {
        assertEquals(1, SudokuSolver.count(SudokuSpec.CLASSIC, easy))
        assertTrue(SudokuSolver.solve(SudokuSpec.CLASSIC, easy)!!.contentEquals(easySol))
        assertEquals(2, SudokuSolver.count(SudokuSpec.CLASSIC, IntArray(81)))
        val bad = easy.copyOf().also { it[2] = 5 } // two 5s in row 0
        assertEquals(0, SudokuSolver.count(SudokuSpec.CLASSIC, bad))
    }

    @Test fun logicGradesEasyAndHints() {
        val gr = LogicSolver(SudokuSpec.CLASSIC, easy).grade()
        assertTrue(gr.solved); assertTrue(gr.hardest!!.level <= Tech.HIDDEN_SINGLE.level)
        val h = SudokuHints.hint(SudokuSpec.CLASSIC, easy, easySol) as SudokuHint.Place
        assertEquals(easySol[h.cell], h.digit)
        val wrong = easy.copyOf().also { it[2] = 1 }
        assertEquals(SudokuHint.Wrong(2), SudokuHints.hint(SudokuSpec.CLASSIC, wrong, easySol))
        assertEquals(null, SudokuHints.hint(SudokuSpec.CLASSIC, easySol, easySol))
    }

    @Test fun techniquesNeverEliminateTheSolution() {
        // Every step on generated puzzles of every tier must agree with the unique solution.
        for (tier in SudokuTier.entries) {
            val p = SudokuGenerator.forTier(tier, 99L + tier.ordinal)
            assertNotNull("$tier", p); p!!
            val spec = SudokuGenerator.specFor(tier)
            val ls = LogicSolver(spec, p.givens)
            while (!ls.solved) {
                val s = ls.next() ?: break
                s.place?.let { (c, d) -> assertEquals("$tier ${s.tech}", p.solution[c], d) }
                s.eliminate.forEach { (c, m) -> assertEquals("$tier ${s.tech} removed the answer", 0, m and bit(p.solution[c])) }
                ls.apply(s)
            }
            assertTrue("$tier solved by logic", ls.solved)
            assertTrue(SudokuGenerator.fits(tier, p))
        }
    }

    @Test fun xWingFound() {
        // Candidate-level check: digit 1 only in columns 1 and 7 on rows 0 and 4 -> remove from those columns elsewhere.
        val spec = SudokuSpec.CLASSIC
        val ls = LogicSolver(spec, IntArray(81))
        for (c in 0 until 81) ls.cand[c] = spec.full and bit(1).inv()
        for (r in listOf(0, 4)) for (col in listOf(1, 7)) ls.cand[r * 9 + col] = ls.cand[r * 9 + col] or bit(1)
        ls.cand[2 * 9 + 1] = ls.cand[2 * 9 + 1] or bit(1)
        ls.cand[2 * 9 + 5] = ls.cand[2 * 9 + 5] or bit(1)
        val m = LogicSolver::class.java.getDeclaredMethod("fish", Int::class.javaPrimitiveType).apply { isAccessible = true }
        val step = m.invoke(ls, 2) as Step
        assertEquals(Tech.X_WING, step.tech)
        assertTrue(step.eliminate.keys.contains(2 * 9 + 1))
        assertFalse(step.eliminate.keys.contains(2 * 9 + 5))
    }
}

/** Every bundled level: unique solution that matches, solvable by logic, technique label and tier hold. */
class SudokuPacksTest {
    private val packs = SudokuPacks.parse(File("src/main/assets/sudoku.json").readText())

    @Test fun packsMatchPlanAndEveryLevelIsSound() {
        assertEquals(SudokuPacks.ids(), packs.map { it.id })
        var total = 0
        for (pack in packs) {
            val plan = SudokuPacks.PLAN.first { it.first.name.lowercase() == pack.id }
            assertEquals(pack.id, plan.second, pack.levels.size)
            assertEquals(pack.levels.size, pack.levels.map { it.p }.toSet().size)
            val spec = pack.sudokuSpec
            for ((i, lv) in pack.levels.withIndex()) {
                val giv = lv.givens(); val sol = lv.solution()
                assertEquals(spec.size, giv.size); assertEquals(spec.size, sol.size)
                assertEquals("${pack.id}#$i clues", lv.c, giv.count { it != 0 })
                assertTrue(giv.indices.all { giv[it] == 0 || giv[it] == sol[it] })
                assertEquals("${pack.id}#$i unique", 1, SudokuSolver.count(spec, giv))
                assertTrue(SudokuSolver.solve(spec, giv)!!.contentEquals(sol))
                val gr = LogicSolver(spec, giv).grade()
                assertTrue("${pack.id}#$i logic", gr.solved)
                assertEquals("${pack.id}#$i tech", lv.tech, gr.hardest ?: Tech.NAKED_SINGLE)
                val puzzle = SudokuGenerator.Puzzle(giv, sol, gr)
                assertTrue("${pack.id}#$i tier", SudokuGenerator.fits(pack.tier, puzzle))
                total++
            }
        }
        assertEquals(1000, total)
    }
}

class SudokuGameTest {
    private val pack = SudokuPacks.parse(File("src/main/assets/sudoku.json").readText()).first { it.id == "easy" }
    private val lv = pack.levels[0]
    private fun game() = SudokuGame.start("easy:0", SudokuSpec.CLASSIC, lv.givens(), lv.solution())
    private fun empty(g: SudokuGame) = g.values.indices.first { g.values[it] == 0 }

    @Test fun correctWrongNotesUndo() {
        var g = game()
        val c = empty(g)
        val right = g.solution[c]; val wrong = right % 9 + 1
        assertEquals(SudokuGame.Event.NONE, g.input(right).second) // nothing selected
        g = g.select(c)
        val (w, e1) = g.input(wrong)
        assertEquals(SudokuGame.Event.MISTAKE, e1); assertEquals(1, w.mistakes); assertTrue(w.isWrong(c))
        val fixed = w.erase()
        assertEquals(0, fixed.values[c])
        val (ok, e2) = fixed.input(right)
        assertTrue(e2 == SudokuGame.Event.CORRECT || e2 is SudokuGame.Event.HOUSE)
        assertEquals(ok, ok.erase()) // correct entries are locked
        assertEquals(0, ok.undo().values[c])
        val notes = g.toggleNotes().input(3).first.input(5).first
        assertEquals(bit(3) or bit(5), notes.notes[c]); assertEquals(0, notes.values[c])
        assertEquals(0, notes.select(g.givens.indices.first { g.givens[it] != 0 }).input(1).first.mistakes) // givens locked
    }

    @Test fun autoNotesAndAutoRemoval() {
        val g = game().autoNotes()
        for (c in g.values.indices) if (g.values[c] == 0) assertTrue(g.notes[c] and bit(g.solution[c]) != 0)
        val c = empty(g); val d = g.solution[c]
        val placed = g.select(c).input(d).first
        assertTrue(SudokuSpec.CLASSIC.peers[c].all { placed.notes[it] and bit(d) == 0 })
    }

    @Test fun solveWithHintsAndStars() {
        var g = game()
        var hints = 0
        while (!g.solved) { g = g.applyHint(g.hint()!!); hints++ }
        assertEquals(hints, g.hints); assertEquals(1, g.stars)
        var clean = game()
        for (c in clean.values.indices) if (clean.values[c] == 0) clean = clean.select(c).input(clean.solution[c]).first
        assertTrue(clean.solved); assertEquals(3, clean.stars)
        assertEquals(SudokuGame.Event.SOLVED, game().let { s ->
            var x = s; val cells = x.values.indices.filter { x.values[it] == 0 }
            for (c in cells.dropLast(1)) x = x.select(c).input(x.solution[c]).first
            x.select(cells.last()).input(x.solution[cells.last()]).second
        })
    }

    @Test fun saveRoundTripAndBadSaveIgnored() {
        val c = empty(game())
        val g = game().select(c).input(game().solution[c] % 9 + 1).first.tick().tick()
        val back = SudokuGame.start("easy:0", SudokuSpec.CLASSIC, lv.givens(), lv.solution(), g.toSave())
        assertTrue(back.values.contentEquals(g.values)); assertEquals(1, back.mistakes); assertEquals(2, back.seconds)
        val other = SudokuGame.start("easy:1", SudokuSpec.CLASSIC, lv.givens(), lv.solution(), g.toSave())
        assertEquals(0, other.mistakes) // save for another puzzle is ignored
        val corrupt = g.toSave().copy(values = listOf(1, 2))
        assertEquals(0, SudokuGame.start("easy:0", SudokuSpec.CLASSIC, lv.givens(), lv.solution(), corrupt).mistakes)
    }

    @Test fun dailyIsDeterministicAndFollowsTheWeek() {
        val a = SudokuDaily.puzzle(20_000, 3); val b = SudokuDaily.puzzle(20_000, 3)
        assertTrue(a.givens.contentEquals(b.givens))
        assertTrue(SudokuGenerator.fits(SudokuTier.MEDIUM, a))
        assertTrue(SudokuGenerator.fits(SudokuTier.EXPERT, SudokuDaily.puzzle(20_004, 7)))
        assertEquals("1:05", formatTime(65)); assertEquals("1:00:01", formatTime(3601))
    }
}
