package com.gumygam.arcabba.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class RewardsTest {
    private val d = LocalDate.of(2026, 12, 3)
    private fun solve(p: Progress, id: String, stars: Int = 3, daily: Boolean = false, day: LocalDate = d): Pair<Progress, RewardSummary> {
        val first = !p.record(id).solved
        var n = p.withSolved(id, stars, day)
        if (daily) n = n.withDailySolved(day)
        return Rewards.onEvent(n, GameEvent.PuzzleSolved(stars, first, daily, afterFail = false), day)
    }

    @Test fun levels() {
        assertEquals(1, Rewards.level(0)); assertEquals(1, Rewards.level(39)); assertEquals(2, Rewards.level(40))
        assertEquals(5, Rewards.level(Rewards.xpForLevel(5))); assertEquals(4, Rewards.level(Rewards.xpForLevel(5) - 1))
    }

    @Test fun firstSolvePaysAndUnlocksAchievement() {
        val (p, sum) = solve(Progress(), "a")
        assertTrue(sum.coins >= 25 + Rewards.ACHIEVEMENT_REWARD)
        assertTrue("first_solve" in sum.achievements)
        assertEquals(sum.coins, p.rewards.coins)
        val (p2, again) = solve(p, "a") // repeat solves pay almost nothing and no achievement twice
        assertTrue(again.achievements.isEmpty())
        assertTrue(p2.rewards.coins - p.rewards.coins <= 2 + 3 * Rewards.MISSION_REWARD)
    }

    @Test fun missionsAreStablePerDayCompleteOnceAndReset() {
        val day = d.toEpochDay()
        assertEquals(Rewards.missionsFor(day), Rewards.missionsFor(day))
        assertEquals(3, Rewards.missionsFor(day).map { it.id }.toSet().size)
        assertTrue((0L..40L).map { Rewards.missionsFor(day + it).map { m -> m.id }.toSet() }.toSet().size > 5)
        // drive every mission to completion with both kinds of events
        var p = Progress()
        val done = ArrayList<String>()
        var chests = 0
        repeat(4) { i ->
            val (n, s) = solve(p, "p$i", 3, daily = i == 0); p = n; done += s.missions; chests += s.chests
            val (c, s2) = Rewards.onEvent(p.withConsole("keys", i, 5, 3), GameEvent.ConsoleCleared(3, true), d); p = c; done += s2.missions; chests += s2.chests
            val (k, s3) = Rewards.onEvent(p.withSudoku("easy:$i", 3, 300), GameEvent.SudokuSolved(3, true, false, 2), d); p = k; done += s3.missions; chests += s3.chests
            for (e in listOf(GameEvent.DiveDone(8, 40, 1), GameEvent.RunnerCleared(i, true, 3), GameEvent.BackgammonWon(1, 1))) {
                val (n2, s4) = Rewards.onEvent(p, e, d); p = n2; done += s4.missions; chests += s4.chests
            }
        }
        assertEquals(Rewards.missionsFor(day).map { it.id }.toSet(), done.toSet())
        assertEquals(3, done.size) // each paid exactly once
        assertTrue("missions_day" in p.rewards.achievements)
        assertEquals(1 + 24 / Rewards.WINS_PER_CHEST, chests) // bonus chest + one per 5 wins
        assertEquals(chests, p.rewards.chests)
        assertTrue(Rewards.missionProgress(p.rewards, d).all { (m, v) -> v == m.target })
        assertTrue(Rewards.missionProgress(p.rewards, d.plusDays(1)).all { (_, v) -> v == 0 }) // new day
    }

    @Test fun spinOncePerDayNeverLoses() {
        var p = Progress()
        val (p1, res, sum) = Rewards.spin(p, d, Random(1))!!
        assertEquals(Rewards.SPIN_PRIZES[res.segment], res.prize)
        assertTrue(res.prize > 0 && sum.coins >= res.prize && "spinner" in sum.achievements)
        assertNull(Rewards.spin(p1, d, Random(2)))
        assertNotNull(Rewards.spin(p1, d.plusDays(1), Random(2)))
        // jackpot unlocks the secret
        p = Progress()
        val jackpot = (0..500).firstNotNullOf { seed -> Rewards.spin(p, d, Random(seed))?.takeIf { it.second.prize == 100 } }
        assertTrue("lucky" in jackpot.third.achievements)
    }

    @Test fun chestsAndSpendingAndSecrets() {
        assertNull(Rewards.openChest(Progress(), Random(0)))
        val withChest = Progress(rewards = RewardState(chests = 2, coins = 5))
        val (p, prize, _) = Rewards.openChest(withChest, Random(3))!!
        assertTrue(prize in 20..150); assertEquals(1, p.rewards.chests); assertEquals(5 + prize, p.rewards.coins)
        assertNull(Rewards.spend(Progress(rewards = RewardState(coins = 9)), 10))
        assertEquals(0, Rewards.spend(Progress(rewards = RewardState(coins = 10)), 10)!!.rewards.coins)
        val (k, sum) = Rewards.unlockSecret(Progress(), "konami")!!
        assertEquals(listOf("konami"), sum.achievements)
        assertNull(Rewards.unlockSecret(k, "konami"))
        assertNull(Rewards.unlockSecret(Progress(), "console_all")) // not unlockable from the UI
    }

    @Test fun comebackAndLevelUp() {
        val p0 = Progress().withFailed("a").withSolved("a", 1, d)
        val (_, sum) = Rewards.onEvent(p0, GameEvent.PuzzleSolved(1, true, false, afterFail = true), d)
        assertTrue("comeback" in sum.achievements)
        assertEquals(2, sum.levelUp) // first win crosses 40 XP with the achievement bonuses
    }

    @Test fun sudokuRewardsAndAchievements() {
        var p = Progress().withSudoku("expert:0", 3, 400)
        val (p1, sum) = Rewards.onEvent(p, GameEvent.SudokuSolved(3, true, false, 5), d)
        assertTrue("sudoku_first" in sum.achievements && "sudoku_expert" in sum.achievements && "sudoku_flawless" in sum.achievements)
        assertTrue(sum.coins >= 8 + 12 + 14)
        p = p1
        for (day in 0L until 7L) p = p.withSudokuDaily(20_000 + day)
        assertTrue("sudoku_daily_7" in Rewards.onEvent(p, GameEvent.SudokuSolved(2, false, true, 3), d).second.achievements)
        assertEquals(SudokuRecord(3, 300), Progress().withSudoku("a:1", 2, 500).withSudoku("a:1", 3, 300).sudoku["a:1"])
        assertEquals(p, Progress.fromJson(p.toJson()))
        assertThrows(Exception::class.java) { Progress.fromJson("""{"version":1,"sudoku":{"x:1":{"stars":4,"bestSeconds":5}}}""") }
    }

    @Test fun rewardsRoundTripValidateAndOldFilesImport() {
        val (p, _) = solve(Progress(), "a", daily = true)
        assertEquals(p, Progress.fromJson(p.toJson()))
        assertEquals(RewardState(), Progress.fromJson("""{"version":1,"records":{}}""").rewards)
        assertThrows(Exception::class.java) { Progress.fromJson("""{"version":1,"rewards":{"coins":-5}}""") }
        assertThrows(Exception::class.java) { Progress.fromJson("""{"version":1,"rewards":{"achievements":["hax"]}}""") }
        assertThrows(Exception::class.java) { Progress.fromJson("""{"version":1,"rewards":{"missionProgress":{"solve2":99}}}""") }
    }
}

class HintTest {
    private val puzzle = Puzzle("t", "w1", 0, 1.0, listOf(Example(Grid.decode("1"), Grid.decode("2"))),
        listOf(Example(Grid.decode("00"), Grid.decode("12|34"))))

    @Test fun sizeThenCellsThenNothing() {
        val s = Session(puzzle)
        assertNull(s.hintCell()) // wrong size: cell hint not offered
        val sized = s.hintSize()!!
        assertEquals("00|00", sized.grid.encode()); assertEquals(1, sized.hintsUsed)
        assertNull(sized.hintSize())
        var cur = sized
        repeat(4) { cur = cur.hintCell()!! }
        assertEquals("12|34", cur.grid.encode()); assertEquals(5, cur.hintsUsed)
        assertNull(cur.hintCell())
        assertEquals("00|00", cur.undo().undo().undo().undo().grid.encode()) // hints are undoable edits
        val (done, r) = cur.submit()
        assertEquals(SubmitResult.Correct, r)
        assertNull(done.hintSize()); assertNull(done.hintCell())
    }
}
