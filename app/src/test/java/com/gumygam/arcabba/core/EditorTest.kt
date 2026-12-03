package com.gumygam.arcabba.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorTest {
    private val puzzle = Puzzle(
        id = "t", worldId = "w1", index = 0, difficulty = 1.0,
        train = listOf(Example(Grid.decode("1"), Grid.decode("2"))),
        test = listOf(
            Example(Grid.decode("00|00"), Grid.decode("11|11")),
            Example(Grid.decode("0"), Grid.decode("3")),
        ),
    )

    @Test fun startsFromTestInput() {
        assertEquals("00|00", Session(puzzle).grid.encode())
    }

    @Test fun sizedStartUsesAnswerSize() {
        val p = puzzle.copy(test = listOf(
            Example(Grid.decode("00|00"), Grid.decode("111|111|111")), // size changes
            Example(Grid.decode("12"), Grid.decode("34")),             // same size
        ))
        val official = Session.start(p, sizedToAnswer = false)
        assertEquals("00|00", official.grid.encode())
        val sized = Session.start(p, sizedToAnswer = true)
        assertEquals("000|000|000", sized.grid.encode())
        assertFalse(sized.history.canUndo)
        assertEquals("12", sized.selectTest(1).grid.encode()) // keeps the input when sizes already match
        assertEquals(sized.attempts, official.attempts)
    }

    @Test fun strokeIsOneUndoStep() {
        var s = Session(puzzle).selectColour(1).touch(0, 0).drag(0, 1).drag(1, 1).endStroke()
        assertEquals("11|01", s.grid.encode())
        s = s.undo()
        assertEquals("00|00", s.grid.encode())
        assertFalse(s.history.canUndo)
        assertEquals("11|01", s.redo().grid.encode())
    }

    @Test fun cancelStrokeRestoresGrid() {
        val s = Session(puzzle).selectColour(4).touch(0, 0).drag(1, 1).cancelStroke()
        assertEquals("00|00", s.grid.encode())
        assertFalse(s.history.canUndo)
    }

    @Test fun fillAndPicker() {
        var s = Session(puzzle).selectTool(Tool.FILL).selectColour(1).touch(0, 0)
        assertEquals("11|11", s.grid.encode())
        s = s.selectColour(5).selectTool(Tool.PICKER).touch(1, 1)
        assertEquals(1, s.colour); assertEquals(Tool.PENCIL, s.tool)
    }

    @Test fun solvingFirstTestMovesToSecond() {
        val s = Session(puzzle).selectTool(Tool.FILL).selectColour(1).touch(0, 0)
        val (next, r) = s.submit()
        assertEquals(SubmitResult.Correct, r)
        assertEquals(1, next.testIndex)
        assertFalse(next.finished)
        val (done, r2) = next.selectTool(Tool.FILL).selectColour(3).touch(0, 0).submit()
        assertEquals(SubmitResult.Correct, r2)
        assertTrue(done.allSolved)
        assertEquals(3, Rules.stars(done.attempts, false))
    }

    @Test fun resizeAndEditsArePerTest() {
        val s = Session(puzzle).resize(3, 1).selectTest(1)
        assertEquals("0", s.grid.encode())
        assertEquals("0|0|0", s.selectTest(0).grid.encode())
    }

    @Test fun historyIsBounded() {
        var h = History(Grid.blank(1, 1))
        repeat(History.LIMIT + 50) { h = h.push(Grid.blank(1, 1).set(0, 0, it % 9 + 1).resize(1 + it % 2, 1)) }
        assertEquals(History.LIMIT, h.undo.size)
    }
}
