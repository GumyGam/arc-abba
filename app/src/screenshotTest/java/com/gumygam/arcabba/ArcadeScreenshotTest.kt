package com.gumygam.arcabba

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.gumygam.arcabba.core.RewardSummary
import com.gumygam.arcabba.core.SpinResult
import com.gumygam.arcabba.core.arcade.ArcadeState
import com.gumygam.arcabba.core.arcade.BgAi
import com.gumygam.arcabba.core.arcade.BgGame
import com.gumygam.arcabba.core.arcade.BgMove
import com.gumygam.arcabba.core.arcade.Cosmetics
import com.gumygam.arcabba.core.arcade.DiveWorld
import com.gumygam.arcabba.core.arcade.RunnerBot
import com.gumygam.arcabba.core.arcade.RunnerLevels
import com.gumygam.arcabba.core.arcade.Species
import com.gumygam.arcabba.ui.arcade.*
import com.gumygam.arcabba.ui.i18n.He
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.rewards.AchievementView
import com.gumygam.arcabba.ui.rewards.MissionView
import com.gumygam.arcabba.ui.rewards.RewardsScreen
import com.gumygam.arcabba.ui.rewards.RewardsState
import com.gumygam.arcabba.ui.theme.ArcTheme
import com.gumygam.arcabba.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.hypot
import kotlin.random.Random

private const val OUT2 = "build/outputs/roborazzi"

@Composable
private fun HeRtl(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalStrings provides He, LocalLayoutDirection provides LayoutDirection.Rtl) { content() }

/** A dive played by a simple bot for [seconds], so the still shows a real moment of play. */
private fun divedWorld(seed: Long, seconds: Float, depth: Float, gear: ArcadeState = ArcadeState()): DiveView {
    val w = DiveWorld(seed, gear)
    var t = 0f
    while (t < seconds && w.result == null) {
        val f = w.fish.filter { it.state == 0 && it.sp.catchable }.minByOrNull { hypot(it.x - w.x, it.y - w.y) }
        var ix = 0f; var iy = if (w.y < depth) 1f else 0f
        if (f != null && w.y > depth - 6f && hypot(f.x - w.x, f.y - w.y) < 9f) { val d = hypot(f.x - w.x, f.y - w.y).coerceAtLeast(0.1f); ix = (f.x - w.x) / d; iy = (f.y - w.y) / d }
        w.step(DiveWorld.STEP, ix, iy, true); t += DiveWorld.STEP
        if (w.air < 20f) w.air = 40f
    }
    w.events.clear()
    return DiveView(w)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ArcadeScreenshotTest {
    @get:Rule val compose = createComposeRule()
    private fun shot(name: String) = compose.onNode(isRoot()).captureRoboImage("$OUT2/$name.png")

    private val hub = ArcadeHubState(1240, "Deepest: 96 m · Dives: 14", "3/8 · ◆ 7/24", "5 wins", "9/19")

    @Test fun arcadeHub() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { ArcadeHubScreen(hub, {}, {}, {}, {}, {}) } }
        compose.onNodeWithText("Reef Dive").assertExists(); compose.onNodeWithText("Beat Hop").assertExists(); compose.onNodeWithText("Backgammon").assertExists()
        shot("60_arcade_hub")
    }

    @Test fun arcadeHubHebrew() {
        compose.setContent { HeRtl { ArcTheme(ThemeMode.DARK) { ArcadeHubScreen(hub.copy(diveStat = He.diveStats(96, 14), bgStat = He.winsCount(5)), {}, {}, {}, {}, {}) } } }
        compose.onNodeWithText("שש-בש").assertExists()
        shot("61_arcade_hub_hebrew")
    }

    private val diveHub = DiveHubState(215, mapOf("tank" to 2, "fins" to 1, "net" to 4), mapOf("sardine" to 12, "clownfish" to 7, "bluetang" to 3, "puffer" to 2, "tuna" to 1, "angelfish" to 1), 96, 14, "suit_orange", 500)

    @Test fun diveHubGear() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { DiveHubScreen(diveHub, {}, {}, {}) } }
        compose.onNodeWithText("Dive!").assertExists(); compose.onNodeWithText("MAX").assertExists()
        shot("62_dive_hub_gear")
    }

    @Test fun diveHubBook() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { DiveHubScreen(diveHub.copy(suit = "suit_teal"), {}, {}, {}) } }
        compose.onNodeWithText("Fish book 6/12").performClick()
        compose.onNodeWithText("Clownfish").assertExists()
        shot("63_dive_hub_book")
    }

    @Test fun divePlayShallow() {
        val v = divedWorld(21, 9f, 14f)
        compose.setContent { ArcTheme(ThemeMode.DARK) { DivePlay(v, suitColor("suit_orange"), emptySet(), {}, {}) } }
        shot("64_dive_play_shallow")
    }

    @Test fun divePlayReef() {
        val v = divedWorld(5, 26f, 46f, ArcadeState(gear = mapOf("bag" to 2, "fins" to 2, "net" to 2, "suit" to 1)))
        assertTrue("bot caught nothing", v.world.bag.isNotEmpty())
        compose.setContent { ArcTheme(ThemeMode.DARK) { DivePlay(v, suitColor("suit_pink"), emptySet(), {}, {}) } }
        shot("65_dive_play_reef")
    }

    @Test fun divePlayDeep() {
        val v = divedWorld(9, 44f, 118f, ArcadeState(gear = mapOf("fins" to 4, "suit" to 4, "tank" to 4)))
        compose.setContent { ArcTheme(ThemeMode.DARK) { DivePlay(v, suitColor("suit_gold"), emptySet(), {}, {}) } }
        shot("66_dive_play_deep")
    }

    @Test fun diveResult() {
        val v = divedWorld(21, 2f, 5f)
        compose.setContent {
            ArcTheme(ThemeMode.DARK) {
                androidx.compose.foundation.layout.Box {
                    DivePlay(v, suitColor("suit_orange"), emptySet(), {}, {})
                    ResultOverlay("Great dive!", "64 pearls · deepest 52 m", 16, listOf("New in the fish book: Pufferfish", "Mission done: Catch 8 fish"), "Dive again", {}, "Back", {}) {
                        CatchRow(listOf("clownfish", "clownfish", "bluetang", "puffer", "sardine", "sardine", "sardine", "parrotfish"))
                    }
                }
            }
        }
        compose.onNodeWithText("Dive again").assertExists()
        shot("67_dive_result")
    }

    @Test fun fishGallery() {
        compose.setContent {
            ArcTheme(ThemeMode.DARK) {
                androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.fillMaxSize()) {
                    drawRect(waterColor(40f))
                    Species.ALL.forEachIndexed { i, sp ->
                        drawFish(sp, androidx.compose.ui.geometry.Offset(size.width * (0.2f + (i % 3) * 0.3f), size.height * (0.1f + (i / 3) * 0.19f)), size.width * 0.22f * (if (sp.id == "shark") 1.3f else 1f), if (i % 2 == 0) 1 else -1, i * 0.3f)
                    }
                }
            }
        }
        shot("68_fish_gallery")
    }

    @Test fun runnerSelect() {
        val levels = (0 until 8).map { RunnerLevelView(it, RunnerLevels.level(it).bpm, listOf(100, 100, 100, 62, 0, 0, 0, 0)[it], listOf(7, 5, 1, 0, 0, 0, 0, 0)[it], it <= 3) }
        compose.setContent { ArcTheme(ThemeMode.DARK) { RunnerSelectScreen(levels, "hero_sky", 320, {}, {}) } }
        compose.onNodeWithText("First Steps").assertExists()
        shot("70_runner_select")
    }

    private fun runTo(level: Int, tick: Int): RunnerView {
        val lv = RunnerLevels.level(level)
        val taps = RunnerBot.solve(lv)!!.toSet()
        val v = RunnerView(lv)
        while (v.world.tick < tick && !v.world.won) {
            if (v.world.tick in taps) v.world.press()
            v.world.step(false)
            v.trail += androidx.compose.ui.geometry.Offset(v.world.x, v.world.y); if (v.trail.size > 9) v.trail.removeAt(0)
        }
        assertTrue(!v.world.dead)
        return v
    }

    @Test fun runnerPlay() {
        val lv = RunnerLevels.level(0)
        // Stop in mid-air: the first tick where the hero is well off the ground after the first seconds.
        val taps = RunnerBot.solve(lv)!!
        val v = runTo(0, taps.first { it > 500 } + 28)
        compose.setContent { ArcTheme(ThemeMode.DARK) { RunnerPlay(v, "hero_sky", {}, {}, {}, {}) } }
        shot("71_runner_play")
    }

    @Test fun runnerPlayLate() {
        val taps = RunnerBot.solve(RunnerLevels.level(6))!!
        val v = runTo(6, taps[taps.size / 2] + 30)
        v.attempt = 14
        compose.setContent { ArcTheme(ThemeMode.DARK) { RunnerPlay(v, "hero_berry", {}, {}, {}, {}) } }
        shot("72_runner_play_level7")
    }

    @Test fun runnerWin() {
        val v = runTo(1, 100_000)
        assertTrue(v.world.won)
        compose.setContent {
            ArcTheme(ThemeMode.DARK) {
                androidx.compose.foundation.layout.Box {
                    RunnerPlay(v, "hero_sun", {}, {}, {}, {})
                    ResultOverlay("Level complete!", "Night Drive\nGems 2/3 · Attempts 9", 22, listOf("New achievement: On the beat"), "Next level", {}, "Back", {}) {
                        androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(84.dp)) { drawHero(center, size.minDimension * 0.36f, heroColor("hero_sun"), 20f) }
                    }
                }
            }
        }
        shot("73_runner_win")
    }

    private fun midGame(): BgGame {
        val rnd = Random(4)
        var g = BgGame.open(rnd)
        repeat(9) {
            if (!g.rolled) g = g.roll(rnd.nextInt(1, 7), rnd.nextInt(1, 7))
            for (m in BgAi.choose(g.board, g.turn, g.left, 1, rnd)) g = g.play(m)
            g = g.endTurn()
        }
        while (g.turn != 0) { g = g.roll(2, 1); for (m in BgAi.choose(g.board, g.turn, g.left, 1, rnd)) g = g.play(m); g = g.endTurn() }
        return g.roll(6, 4)
    }

    private fun bgState(g: BgGame, board: String, dice: String): BackgammonState {
        val from = g.legal.map { it.from }.max()
        return BackgammonState(
            g, "Computer", "You", board, dice, selected = from,
            targets = g.legal.filter { it.from == from }.map { if (it.to == BgMove.OFF) BgMove.OFF else g.board.abs(0, it.to) }.toSet(),
            movable = g.legal.map { it.from }.toSet(), flight = null, rollTick = 0, canRoll = false, canDone = false, canUndo = false,
            message = "Tap a glowing checker, then where it should go.", thinking = false,
        )
    }

    @Test fun backgammonMenu() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { BackgammonMenuScreen(mapOf("easy" to 4, "medium" to 1), 9, "board_classic", 320, {}, {}) } }
        compose.onNodeWithText("Two players").assertExists()
        shot("75_backgammon_menu")
    }

    @Test fun backgammonPlay() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { BackgammonScreen(bgState(midGame(), "board_classic", "dice_ivory"), {}, {}, {}, {}, {}) } }
        compose.onNodeWithText("Done").assertExists()
        shot("76_backgammon_play")
    }

    @Test fun backgammonThemesHebrew() {
        compose.setContent { HeRtl { ArcTheme(ThemeMode.DARK) { BackgammonScreen(bgState(midGame(), "board_royal", "dice_gold").copy(topName = He.computer, bottomName = He.you, message = He.yourMove), {}, {}, {}, {}, {}) } } }
        compose.onNodeWithText("סיום").assertExists()
        shot("77_backgammon_royal_hebrew")
    }

    @Test fun collection() {
        val p = com.gumygam.arcabba.core.Progress(arcade = ArcadeState(owned = setOf("hero_sun", "board_ocean", "dice_ruby"), equipped = mapOf("hero" to "hero_sun")))
        val items = Cosmetics.ALL.map { c ->
            CosmeticView(c.id, c.slot, c.price, Cosmetics.owned(p, c), Cosmetics.equipped(p, c.slot) == c.id, if (c.achievement == null) null else "A secret unlocks this")
        }
        compose.setContent { ArcTheme(ThemeMode.DARK) { CollectionScreen(CollectionState(260, items), {}, {}, {}) } }
        compose.onNodeWithText("Beat Hop hero").assertExists()
        shot("78_collection")
    }

    private fun rewards(spun: Boolean) = RewardsState(
        coins = 385, level = 4, xpInLevel = 120, xpForNext = 280, spinReady = !spun, spinResult = if (spun) SpinResult(3, 50) else null,
        chests = 2, chestWinsLeft = 3, chestPrize = if (spun) 45 else null,
        missions = listOf(MissionView("dive1", 1, 1, 30), MissionView("fish8", 5, 8, 30), MissionView("bg1", 0, 1, 30)),
        achievements = listOf(AchievementView("dive_first", true, false), AchievementView("golden_fish", false, true)),
        giftIndex = 2, giftReady = !spun, giftPrize = if (spun) 20 else null,
    )

    @Test fun rewardsNew() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { RewardsScreen(rewards(false), {}, {}, {}) } }
        compose.onNodeWithText("Spin").assertExists()
        shot("80_rewards_ready")
    }

    @Test fun rewardsAfter() {
        compose.setContent { ArcTheme(ThemeMode.DARK) { RewardsScreen(rewards(true), {}, {}, {}) } }
        compose.onNodeWithText("Next gift tomorrow.").assertExists()
        shot("81_rewards_won")
    }
}


/** The real app: Home -> Arcade -> each game opens, and a Backgammon turn can be rolled. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ArcadeFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun waitText(text: String) = compose.waitUntil(20_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test fun openEveryGame() {
        waitText("Arcade")
        compose.onNodeWithText("Arcade").performScrollTo().performClick()
        waitText("Reef Dive")
        captureScreenRoboImage("$OUT2/85_flow_arcade.png")
        // Reef Dive: hub, then into the water.
        compose.onNodeWithText("Reef Dive").performClick()
        waitText("Dive!")
        compose.onNodeWithText("Dive!").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Shoot bubbles")).fetchSemanticsNodes().isNotEmpty() }
        captureScreenRoboImage("$OUT2/86_flow_dive.png")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitText("Dive!")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        // Beat Hop: level list, then level 1.
        waitText("Beat Hop")
        compose.onNodeWithText("Beat Hop").performClick()
        waitText("First Steps")
        compose.onNodeWithText("First Steps").performClick()
        waitText("Attempt 1")
        captureScreenRoboImage("$OUT2/87_flow_runner.png")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitText("First Steps")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        // Backgammon against a friend: whoever starts already has the opening roll on the board.
        waitText("Backgammon")
        compose.onNodeWithText("Backgammon").performScrollTo().performClick()
        waitText("Two players")
        compose.onNodeWithText("Two players").performScrollTo().performClick()
        waitText("Player 1")
        compose.onNodeWithText("Player 2").assertExists()
        captureScreenRoboImage("$OUT2/88_flow_backgammon.png")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitText("Two players")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        // Collection: the free skins are there from the start.
        waitText("Collection")
        compose.onNodeWithText("Collection").performScrollTo().performClick()
        waitText("Beat Hop hero")
        assertTrue(compose.onAllNodesWithText("In use").fetchSemanticsNodes().isNotEmpty())
    }
}
