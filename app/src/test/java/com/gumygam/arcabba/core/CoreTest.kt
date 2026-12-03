package com.gumygam.arcabba.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class GridTest {
    @Test fun decodeEncodeRoundTrip() {
        val g = Grid.decode("012|345")
        assertEquals(2, g.rows); assertEquals(3, g.cols); assertEquals(5, g[1, 2])
        assertEquals("012|345", g.encode())
    }

    @Test fun rejectsRaggedAndBadColours() {
        assertThrows(IllegalArgumentException::class.java) { Grid.decode("01|2") }
        assertThrows(IllegalArgumentException::class.java) { Grid.decode("0a") }
    }

    @Test fun floodFillIsFourConnected() {
        val g = Grid.decode("010|111|010").floodFill(0, 0, 5)
        assertEquals("510|111|010", g.encode())
        val h = Grid.decode("000|010|000").floodFill(0, 0, 2)
        assertEquals("222|212|222", h.encode())
    }

    @Test fun resizeKeepsTopLeftAndClamps() {
        assertEquals("01|34", Grid.decode("012|345").resize(2, 2).encode())
        assertEquals("10|00", Grid.decode("1").resize(2, 2).encode())
        assertEquals(30, Grid.blank(1, 1).resize(99, 0).rows)
        assertEquals(1, Grid.blank(1, 1).resize(99, 0).cols)
    }

    @Test fun setIsImmutable() {
        val a = Grid.blank(2, 2)
        val b = a.set(0, 0, 7)
        assertEquals(0, a[0, 0]); assertEquals(7, b[0, 0])
    }
}

class RulesTest {
    private val expected = Grid.decode("12|34")

    @Test fun correctFirstTryIsThreeStars() {
        val (s, r) = Rules.submit(TestAttempt(), expected, expected)
        assertEquals(SubmitResult.Correct, r)
        assertEquals(3, Rules.stars(listOf(s), retriedAfterFail = false))
    }

    @Test fun threeWrongTriesFail() {
        var s = TestAttempt()
        val wrong = Grid.decode("12|33")
        var r: SubmitResult = SubmitResult.Correct
        repeat(3) { val out = Rules.submit(s, wrong, expected); s = out.first; r = out.second }
        assertEquals(SubmitResult.OutOfTries, r)
        assertTrue(s.failed)
        assertThrows(IllegalStateException::class.java) { Rules.submit(s, expected, expected) }
    }

    @Test fun sizeMismatchReported() {
        val (_, r) = Rules.submit(TestAttempt(), Grid.decode("12"), expected)
        assertEquals(SubmitResult.Wrong(2, sizeMismatch = true), r)
    }

    @Test fun starsUseWorstTestAndRetryCap() {
        val a = listOf(TestAttempt(1, true), TestAttempt(2, true))
        assertEquals(2, Rules.stars(a, false))
        assertEquals(1, Rules.stars(a, true))
        assertEquals(0, Rules.stars(listOf(TestAttempt(1, true), TestAttempt(1, false)), false))
    }
}

class ProgressTest {
    private val d = LocalDate.of(2026, 12, 2)

    @Test fun unlockAllowsThreeSkips() {
        val flags = listOf(false, false, false, false, false)
        assertTrue(Progression.unlocked(flags, 3))
        assertFalse(Progression.unlocked(flags, 4))
        assertTrue(Progression.unlocked(listOf(true, false, false, false, false), 4))
    }

    @Test fun worldUnlock() {
        assertTrue(Progression.worldUnlocked(0, 0))
        assertTrue(Progression.worldUnlocked(1, 0)) // Basics is optional
        assertFalse(Progression.worldUnlocked(2, 19))
        assertTrue(Progression.worldUnlocked(2, 20))
    }

    @Test fun streakContinuesAndBreaks() {
        var p = Progress().withDailySolved(d).withDailySolved(d.plusDays(1))
        assertEquals(2, p.streak)
        assertEquals(2, p.withDailySolved(d.plusDays(1)).streak) // same day twice
        assertEquals(0, p.liveStreak(d.plusDays(3)))
        p = p.withDailySolved(d.plusDays(5))
        assertEquals(1, p.streak); assertEquals(2, p.bestStreak)
    }

    @Test fun freezeEarnedEverySevenDaysCoversMissedDays() {
        var p = Progress()
        for (i in 0 until 7) p = p.withDailySolved(d.plusDays(i.toLong()))
        assertEquals(7, p.streak); assertEquals(1, p.freezes)
        assertEquals(7, p.liveStreak(d.plusDays(8))) // one missed day is still covered
        assertEquals(0, p.liveStreak(d.plusDays(9)))
        val saved = p.withDailySolved(d.plusDays(8)) // skipped day 7
        assertEquals(8, saved.streak); assertEquals(0, saved.freezes)
        val lost = p.withDailySolved(d.plusDays(9)) // skipped two days with one freeze
        assertEquals(1, lost.streak)
        for (i in 7 until 30) p = p.withDailySolved(d.plusDays(i.toLong()))
        assertEquals(Progress.MAX_FREEZES, p.freezes)
    }

    @Test fun dailyTiersAreTrackedPerDay() {
        val p = Progress().withDailyTier(d, 0).withDailyTier(d, 2)
        assertTrue(p.dailyDone(d, 0)); assertFalse(p.dailyDone(d, 1)); assertTrue(p.dailyDone(d, 2))
        assertFalse(p.dailyDone(d.plusDays(1), 0))
        assertFalse(p.withDailyTier(d.plusDays(1), 1).dailyDone(d.plusDays(1), 0))
        assertTrue((0..2).map { Progression.dailyIndex(d, 500, it) }.toSet().size > 1)
    }

    @Test fun keepsBestStars() {
        val p = Progress().withSolved("a", 3, d).withSolved("a", 1, d)
        assertEquals(3, p.record("a").stars)
    }

    @Test fun jsonRoundTripAndValidation() {
        val p = Progress().withSolved("x", 2, d).withDailySolved(d)
        assertEquals(p, Progress.fromJson(p.toJson()))
        assertThrows(Exception::class.java) { Progress.fromJson("""{"version":1,"records":{"a":{"stars":9}}}""") }
        assertThrows(Exception::class.java) { Progress.fromJson("not json") }
    }

    @Test fun consoleRecordsKeepBestAndOldFilesImport() {
        var p = Progress().withConsole("keys", 0, 20, 2).withConsole("keys", 0, 25, 3)
        assertEquals(ConsoleRecord(20, 3), p.consoleRecord("keys", 0))
        p = p.withConsole("keys", 0, 18, 1)
        assertEquals(ConsoleRecord(18, 3), p.consoleRecord("keys", 0))
        assertEquals(p, Progress.fromJson(p.toJson()))
        assertTrue(Progress.fromJson("""{"version":1,"records":{}}""").console.isEmpty()) // v1.2 export still imports
        assertThrows(Exception::class.java) { Progress.fromJson("""{"version":1,"console":{"keys:0":{"bestMoves":5,"stars":7}}}""") }
        assertThrows(Exception::class.java) { Progress.fromJson("""{"version":1,"console":{"../x":{"bestMoves":5,"stars":1}}}""") }
    }

    @Test fun dailyIsStableAndInRange() {
        val a = Progression.dailyIndex(d, 799)
        assertEquals(a, Progression.dailyIndex(d, 799))
        val picks = (0..60).map { Progression.dailyIndex(d.plusDays(it.toLong()), 799) }
        assertTrue(picks.all { it in 0 until 799 })
        assertTrue(picks.toSet().size > 50)
    }
}

/** Loads every bundled puzzle: guards the data pipeline and the parser together. */
class BundledPuzzlesTest {
    private val dir = File("src/main/assets/puzzles")

    @Test fun allWorldsParseAndMatchIndex() {
        val worlds = PuzzleFormat.parseIndex(File(dir, "index.json").readText())
        assertEquals(listOf("w0", "w1", "w2", "w3", "w4"), worlds.map { it.id })
        val ids = mutableSetOf<String>()
        for (w in worlds) {
            val puzzles = PuzzleFormat.parseWorld(File(dir, "${w.id}.json").readText())
            assertEquals(w.count, puzzles.size)
            for (p in puzzles) {
                assertTrue("duplicate ${p.id}", ids.add(p.id))
                assertTrue(p.train.isNotEmpty() && p.test.isNotEmpty())
            }
            if (w.id == "w0") assertTrue("basics have a family", puzzles.size in 10..15 && puzzles.all { it.family != null })
            else assertTrue("sorted by difficulty", puzzles.all { it.family == null } && puzzles.zipWithNext().all { (a, b) -> a.difficulty <= b.difficulty })
        }
        assertEquals(1147, ids.size)
    }
}
