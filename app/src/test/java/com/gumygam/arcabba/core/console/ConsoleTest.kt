package com.gumygam.arcabba.core.console

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun GameState.go(vararg dirs: Dir): GameState =
    dirs.fold(this) { s, d -> s.apply(Action.Move(d))?.state ?: error("move $d blocked") }

class ConsoleLevelsTest {
    /** Every shipped level is solvable and its stored par is exactly the fewest moves under the app's rules. */
    @Test fun everyLevelSolvesAtPar() {
        for (game in ConsoleGames) {
            assertEquals("${game.id}: level count", 12, game.levels.size)
            game.levels.forEachIndexed { i, lv ->
                val start = game.start(lv)
                assertFalse("${game.id} #${i + 1} starts won", start.won)
                assertEquals("${game.id} #${i + 1} par", lv.par, Solver.minMoves(start))
            }
            val pars = game.levels.map { it.par }
            assertEquals("${game.id}: easiest first", pars.sorted(), pars)
        }
    }

    @Test fun levelsAreDistinct() {
        for (game in ConsoleGames) assertEquals(game.id, 12, game.levels.map { it.map }.toSet().size)
    }
}

class ConsoleRulesTest {
    @Test fun keysOpenOnlyMatchingDoorAndAreUsedUp() {
        val s = Keys.start(Level(listOf("PaA.E", "#####"), par = 0))
        val withKey = s.go(Dir.RIGHT)
        assertEquals(listOf(2), withKey.screen().inventory)
        val through = withKey.go(Dir.RIGHT)
        assertTrue(through.screen().inventory.isEmpty()) // used up
        assertTrue(through.go(Dir.RIGHT, Dir.RIGHT).won)
        val wrong = Keys.start(Level(listOf("PbA.E"), par = 0)).go(Dir.RIGHT)
        assertNull(wrong.apply(Action.Move(Dir.RIGHT))) // blue key does not open a red door
    }

    @Test fun sorterPushesOneBlockOnly() {
        val s = Sorter.start(Level(listOf("Pa.A"), par = 0))
        assertTrue(s.go(Dir.RIGHT, Dir.RIGHT).won)
        val two = Sorter.start(Level(listOf("Pab.A"), par = 0))
        assertNull(two.apply(Action.Move(Dir.RIGHT)))
        val wall = Sorter.start(Level(listOf("Pa#A"), par = 0))
        assertNull(wall.apply(Action.Move(Dir.RIGHT)))
    }

    @Test fun trailPaintsCannotCrossWetPaintAndPadsSwitchColour() {
        val lv = Level(listOf("P..", "..."), par = 0, target = listOf("22.", "..."))
        val s = Trail.start(lv)
        val one = s.go(Dir.RIGHT)
        assertTrue(one.won)
        assertNull(one.apply(Action.Move(Dir.LEFT))) // wet paint
        val pad = Trail.start(Level(listOf("P1."), par = 0, target = listOf("2.1"))).go(Dir.RIGHT, Dir.RIGHT)
        assertTrue(pad.won) // the pad itself stays unpainted, the next cell is blue
        val cells = pad.screen().cells
        assertEquals(2, cells[0]); assertEquals(-1, cells[1]); assertEquals(1, cells[2])
        assertNotNull(Trail.start(lv).screen().target)
    }

    @Test fun twinsMirrorLeftRightAndBlockIndependently() {
        val s = Twins.start(Level(listOf(".P.Q.", "G...H"), par = 0))
        val r = s.go(Dir.RIGHT) as TwinsState
        assertEquals(Pos(0, 2), r.p); assertEquals(Pos(0, 2), r.q)
        val d = (s.go(Dir.DOWN)) as TwinsState
        assertEquals(Pos(1, 1), d.p); assertEquals(Pos(1, 3), d.q)
        val edge = Twins.start(Level(listOf("P..Q#", "G...H"), par = 0))
        assertNull(edge.apply(Action.Move(Dir.LEFT))) // both blocked (edge and wall): nothing happens, no move counted
        val oneMoves = Twins.start(Level(listOf(".P.Q#", "G...H"), par = 0)).go(Dir.LEFT) as TwinsState
        assertEquals(Pos(0, 0), oneMoves.p); assertEquals(Pos(0, 3), oneMoves.q) // Q stays against the wall
    }

    @Test fun gridlockSelectionIsFreeAndCarsSlideAlongTheirAxis() {
        val s = Gridlock.start(Level(listOf("..A...", "..A...", "RR....", "......", "......", "......"), par = 0))
        assertNull(s.apply(Action.Move(Dir.RIGHT))?.takeIf { (it.state as GridlockState).heads[0].c > 1 })
        val sel = s.apply(Action.Tap(0, 2))!!
        assertFalse(sel.counted)
        assertNull(sel.state.apply(Action.Move(Dir.LEFT))) // vertical car cannot slide sideways
        val moved = sel.state.go(Dir.DOWN) // A now covers rows 1-2: blocks red
        assertEquals(Pos(1, 2), (moved as GridlockState).heads[1])
        assertTrue(Solver.minMoves(s)!! >= 4)
        assertEquals(false, s.apply(Action.A)!!.counted)
    }

    @Test fun scoring() {
        assertEquals(3, Scoring.stars(10, 10))
        assertEquals(2, Scoring.stars(15, 10))
        assertEquals(1, Scoring.stars(16, 10))
    }
}
