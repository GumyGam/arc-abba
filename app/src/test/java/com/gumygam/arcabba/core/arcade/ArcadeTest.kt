package com.gumygam.arcabba.core.arcade

import com.gumygam.arcabba.core.GameEvent
import com.gumygam.arcabba.core.Progress
import com.gumygam.arcabba.core.Rewards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

class BackgammonTest {
    private fun empty() = BgBoard(IntArray(24), IntArray(2), IntArray(2))

    @Test fun startPositionIsStandard() {
        val b = BgBoard.start()
        assertEquals(167, b.pips(0)); assertEquals(167, b.pips(1))
        assertEquals(15, (0..23).sumOf { b.own(0, it) }); assertEquals(15, (0..23).sumOf { b.own(1, it) })
        // The two sides mirror each other.
        for (r in 0..23) assertEquals(b.own(0, r), b.own(1, r))
    }

    @Test fun barEntryComesFirstAndBlockedPointsStop() {
        val b = empty()
        b.bar[0] = 1; b.pts[10] = 1; b.pts[21] = -2 // 24 - 3 = 21 is blocked by Black
        assertTrue(b.movesFor(0, 3).isEmpty())
        assertEquals(listOf(BgMove(BgMove.BAR, 19, 5, false)), b.movesFor(0, 5))
    }

    @Test fun hitSendsTheBlotToTheBar() {
        val b = empty(); b.pts[10] = 1; b.pts[7] = -1
        val m = b.movesFor(0, 3).single()
        assertTrue(m.hit)
        val nb = b.apply(0, m)
        assertEquals(1, nb.pts[7]); assertEquals(1, nb.bar[1])
    }

    @Test fun mustUseBothDiceWhenPossibleAndTheLargerOtherwise() {
        // White: one checker on 8 (index 7). With 6-1 it can go 6 then 1 or 1 then 6, unless a block forbids it.
        val b = empty(); b.pts[7] = 1; b.pts[20] = -2
        b.pts[1] = -2 // blocks landing after the 6 (7 - 6 = 1)
        // Only 1 then 6 would work: 7-1 = 6, 6-6 = 0. So the first move must be the 1.
        assertEquals(listOf(BgMove(7, 6, 1, false)), BgRules.legalMoves(b, 0, listOf(6, 1)))
        // If only one die can be played at all, it must be the larger one when both are possible singly.
        val c = empty(); c.pts[10] = 1; c.pts[3] = -2; c.pts[20] = -2 // after 6 (->4) the 1 is blocked at 3; after 1 (->9) the 6 is blocked at 3
        assertEquals(listOf(6), BgRules.legalMoves(c, 0, listOf(6, 1)).map { it.die })
    }

    @Test fun bearingOffRules() {
        val b = empty(); b.pts[3] = 2; b.pts[1] = 1; b.pts[20] = -1
        // A 6 may bear off from the highest point (4-point, index 3) because nothing is behind it.
        assertTrue(b.movesFor(0, 6).all { it.from == 3 && it.to == BgMove.OFF })
        // A 2 bears off exactly from index 1, or moves inside the board.
        assertTrue(BgMove(1, BgMove.OFF, 2, false) in b.movesFor(0, 2))
        // Not allowed while a checker is outside the home board.
        b.pts[9] = 1
        assertTrue(b.movesFor(0, 6).none { it.to == BgMove.OFF })
    }

    @Test fun gammonAndBackgammonScoring() {
        val b = empty(); b.off[0] = 15; b.pts[12] = -15
        assertEquals(2, BgRules.points(b, 0))
        b.pts[12] = -14; b.pts[2] = -1 // a Black checker still in White's home
        assertEquals(3, BgRules.points(b, 0))
        b.off[1] = 1
        assertEquals(1, BgRules.points(b, 0))
    }

    @Test fun fullGamesFinishAndHardBeatsEasy() {
        var hardWins = 0
        repeat(12) { g ->
            val rnd = Random(100 + g)
            var game = BgGame.open(rnd)
            val hardSide = g % 2
            var guard = 0
            while (game.winner == null) {
                check(++guard < 2000) { "game did not end" }
                if (!game.rolled) game = game.roll(rnd.nextInt(1, 7), rnd.nextInt(1, 7))
                val level = if (game.turn == hardSide) 2 else 0
                for (m in BgAi.choose(game.board, game.turn, game.left, level, rnd)) game = game.play(m)
                if (game.winner == null) { assertTrue(game.turnOver); game = game.endTurn() }
                // Checkers are never lost.
                for (s in 0..1) assertEquals(15, (0..23).sumOf { game.board.own(s, it) } + game.board.bar[s] + game.board.off[s])
            }
            if (game.winner == hardSide) hardWins++
            assertTrue(game.points in 1..3)
        }
        assertTrue("hard won only $hardWins of 12", hardWins >= 9)
    }

    @Test fun undoRestoresTheTurn() {
        var g = BgGame(turn = 0).roll(3, 1)
        val before = g.board.key()
        g = g.play(g.legal.first())
        assertFalse(before == g.board.key())
        g = g.undoMove()
        assertEquals(before, g.board.key()); assertEquals(listOf(3, 1), g.left)
    }
}

class RunnerTest {
    /** Opt-in: finds seeds whose levels pass the bot checks (-Pprobe). */
    @Test fun probeSeeds() {
        org.junit.Assume.assumeTrue(System.getProperty("probe") != null)
        for (i in 0 until RunnerLevels.COUNT) {
            val ok = (1L..400L).filter { seed ->
                val lv = RunnerLevels.generate(i, seed * 7 + i)
                RunnerBot.solve(lv) != null && RunnerBot.solve(lv, 6, 0) != null && RunnerBot.solve(lv, 6, 3) != null && RunnerBot.solve(lv, 8, 5) != null
            }.take(3).map { it * 7 + i }
            println("SEEDS level $i -> $ok")
        }
    }

    @Test fun everyLevelCanBeFinishedEvenWithSloppyTiming() {
        for (i in 0 until RunnerLevels.COUNT) {
            val lv = RunnerLevels.level(i)
            assertNotNull("level $i cannot be finished", RunnerBot.solve(lv))
            // Taps only every 50 ms, at two different offsets: there is slack in the timing.
            assertNotNull("level $i needs frame-perfect taps", RunnerBot.solve(lv, every = 6, phase = 0))
            assertNotNull("level $i needs frame-perfect taps (offset)", RunnerBot.solve(lv, every = 6, phase = 3))
            assertEquals(3, lv.gems.size)
        }
    }

    @Test fun levelsAreStableAndGetFaster() {
        val a = RunnerLevels.level(3).rows.joinToString("\n") { String(it) }
        assertEquals(a, RunnerLevels.level(3).rows.joinToString("\n") { String(it) })
        assertTrue(RunnerLevels.level(7).speed > RunnerLevels.level(0).speed)
        assertTrue(RunnerLevels.level(7).length > RunnerLevels.level(0).length)
    }

    @Test fun replayingTheBotTapsWinsAndDoingNothingLoses() {
        val lv = RunnerLevels.level(0)
        val taps = RunnerBot.solve(lv)!!.toSet()
        val w = RunnerWorld(lv)
        while (!w.won && !w.dead) { if (w.tick in taps) w.press(); w.step(false) }
        assertTrue(w.won); assertEquals(100, w.percent)
        val idle = RunnerWorld(lv)
        while (!idle.won && !idle.dead) idle.step(false)
        assertTrue(idle.dead); assertTrue(idle.percent < 100)
    }

    @Test fun jumpLastsExactlyOneBeat() {
        val lv = RunnerLevels.level(0)
        val w = RunnerWorld(lv)
        w.press(); w.step(false)
        val x0 = w.x
        while (!w.onGround) w.step(false)
        assertEquals(4f, w.x - x0, 0.15f)
    }
}

class DiveTest {
    /** A simple diver: go down, chase the nearest fish, shoot, come back up while there is still air. */
    private fun botDive(seed: Long, gear: ArcadeState = ArcadeState(), targetDepth: Float = 28f): DiveWorld {
        val w = DiveWorld(seed, gear)
        var guard = 0
        while (w.result == null) {
            check(++guard < 60 * 600) { "dive did not end" }
            val needUp = w.y / w.speed + 8f
            var ix = 0f; var iy = 0f
            if (w.air < needUp || w.bag.size >= w.bagSize || w.time > 80f) iy = -1f // out of air, full, or simply done
            else {
                val t = w.fish.filter { it.state == 0 && it.sp.catchable }.minByOrNull { hypot(it.x - w.x, it.y - w.y) }
                if (t != null && w.y > 6f && hypot(t.x - w.x, t.y - w.y) < 12f) { // get below the shallows first
                    val d = hypot(t.x - w.x, t.y - w.y).coerceAtLeast(0.1f)
                    ix = (t.x - w.x) / d; iy = (t.y - w.y) / d
                } else iy = if (w.y < targetDepth) 1f else 0f
            }
            w.step(DiveWorld.STEP, ix, iy, true)
        }
        return w
    }

    @Test fun aDiveBringsFishHome() {
        val w = botDive(7)
        val r = w.result!!
        assertFalse(r.blackout)
        assertTrue("caught ${r.fish}", r.fish.isNotEmpty())
        assertTrue(r.fish.size <= w.bagSize)
        assertTrue(r.pearls > 0 && r.maxDepth > 4)
    }

    @Test fun runningOutOfAirCostsHalfTheBag() {
        val w = DiveWorld(3)
        repeat(5) { w.bag += "sardine" }
        while (w.result == null) w.step(DiveWorld.STEP, 0f, if (w.y < 5f) 1f else 0f, false) // wait in the shallows
        val r = w.result!!
        assertTrue(r.blackout); assertEquals(3, r.fish.size)
    }

    @Test fun sameSeedSameDive() {
        val a = botDive(11); val b = botDive(11)
        assertEquals(a.result, b.result); assertEquals(a.time, b.time, 0f)
    }

    @Test fun gearHelps() {
        val base = ArcadeState()
        val best = ArcadeState(gear = DiveGear.IDS.associateWith { DiveGear.MAX })
        assertTrue(DiveGear.airSeconds(best) > DiveGear.airSeconds(base))
        assertTrue(DiveGear.speed(best) > DiveGear.speed(base))
        assertTrue(DiveGear.bagSize(best) > DiveGear.bagSize(base))
        assertTrue(DiveGear.netCooldown(best) < DiveGear.netCooldown(base) && DiveGear.netCooldown(best) > 0.1f)
        assertEquals(12, Species.BOOK.size)
    }
}

class ArcadeRulesTest {
    private val day = LocalDate.of(2026, 12, 17)

    @Test fun buyEquipAndUpgrade() {
        var p = Progress()
        assertNull(Arcade.buy(p, "hero_sun")) // no coins
        p = p.copy(rewards = p.rewards.copy(coins = 200))
        p = Arcade.buy(p, "hero_sun")!!
        assertEquals(50, p.rewards.coins); assertEquals("hero_sun", Cosmetics.equipped(p, Cosmetics.HERO))
        assertNull(Arcade.buy(p, "hero_sun")) // already owned
        assertNull(Arcade.buy(p, "hero_glitch")) // achievement only
        assertNull(Arcade.equip(p, "suit_gold"))
        p = Arcade.equip(p, "hero_sky")!!
        assertEquals("hero_sky", Cosmetics.equipped(p, Cosmetics.HERO))
        assertNull(Arcade.upgrade(p, "tank"))
        p = p.copy(arcade = p.arcade.copy(pearls = 45))
        p = Arcade.upgrade(p, "tank")!!
        assertEquals(5, p.arcade.pearls); assertEquals(1, p.arcade.gearLevel("tank"))
        Progress.fromJson(p.toJson())
    }

    @Test fun dailyGiftOncePerDayWithAChestOnTheSeventh() {
        var p = Progress()
        var chests = 0
        for (i in 0 until 7) {
            val d = day.plusDays(i.toLong())
            val (np, prize, sum) = Rewards.claimGift(p, d)!!
            assertEquals(Arcade.GIFTS[i], prize); chests += sum.chests
            assertNull(Rewards.claimGift(np, d))
            p = np
        }
        assertEquals(1, chests)
        assertTrue("gift_7" in p.rewards.achievements)
        assertEquals(0, Arcade.giftIndex(p.arcade, day.plusDays(7).toEpochDay()))
    }

    @Test fun arcadeEventsPayAndUnlock() {
        var p = Progress().let { it.copy(arcade = it.arcade.copy(dives = 1, fishBook = mapOf("sardine" to 3))) }
        val (p1, s1) = Rewards.onEvent(p, GameEvent.DiveDone(3, 9, 1), day)
        assertTrue(s1.coins >= 3 + 1 + 5); assertTrue("dive_first" in p1.rewards.achievements)
        p = p1.copy(arcade = p1.arcade.copy(runnerBest = mapOf(0 to 100), runnerGems = mapOf(0 to 7)))
        val (p2, s2) = Rewards.onEvent(p, GameEvent.RunnerCleared(0, true, 3), day)
        assertTrue(s2.coins >= 21); assertTrue("runner_first" in p2.rewards.achievements)
        p = p2.copy(arcade = p2.arcade.copy(bgWins = mapOf("hard" to 1), bgGammons = 1))
        val (p3, _) = Rewards.onEvent(p, GameEvent.BackgammonWon(2, 2), day)
        assertTrue(p3.rewards.achievements.containsAll(listOf("bg_first", "bg_hard", "bg_gammon")))
        assertTrue(Cosmetics.owned(p3, Cosmetics.get("board_royal")!!))
        // Old progress files (no arcade block) still load.
        val old = Progress.fromJson("""{"version":1,"records":{}}""")
        assertEquals(ArcadeState(), old.arcade)
        Progress.fromJson(p3.toJson())
    }

    @Test fun badArcadeDataIsRejected() {
        val bad = Progress(arcade = ArcadeState(gear = mapOf("tank" to 9)))
        assertTrue(runCatching { Progress.fromJson(bad.toJson()) }.isFailure)
        val bad2 = Progress(arcade = ArcadeState(owned = setOf("nope")))
        assertTrue(runCatching { Progress.fromJson(bad2.toJson()) }.isFailure)
    }
}
