package com.gumygam.arcabba.ui.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.gumygam.arcabba.core.RewardSummary
import com.gumygam.arcabba.core.Rewards
import com.gumygam.arcabba.core.arcade.BgAi
import com.gumygam.arcabba.core.arcade.BgGame
import com.gumygam.arcabba.core.arcade.BgMove
import com.gumygam.arcabba.core.arcade.Cosmetics
import com.gumygam.arcabba.core.arcade.DiveResult
import com.gumygam.arcabba.core.arcade.DiveWorld
import com.gumygam.arcabba.core.arcade.RunnerLevels
import com.gumygam.arcabba.core.arcade.Species
import com.gumygam.arcabba.feedback.Cue
import com.gumygam.arcabba.ui.AppViewModel
import com.gumygam.arcabba.ui.fx.LocalFx
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.i18n.rewardLines
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun ArcadeHubRoute(vm: AppViewModel, nav: NavHostController) {
    val s = LocalStrings.current
    val p by vm.progress.collectAsStateWithLifecycle()
    val a = p.arcade
    ArcadeHubScreen(
        ArcadeHubState(
            coins = p.rewards.coins,
            diveStat = s.diveStats(a.diveBestDepth, a.dives),
            runnerStat = "${a.runnerCleared}/${RunnerLevels.COUNT} · ◆ ${a.gemsTotal}/${RunnerLevels.COUNT * 3}",
            bgStat = s.winsCount(a.bgWins.values.sum()),
            collectionStat = "${Cosmetics.ALL.count { Cosmetics.owned(p, it) }}/${Cosmetics.ALL.size}",
        ),
        onDive = { nav.navigate("dive") }, onRunner = { nav.navigate("runner") }, onBackgammon = { nav.navigate("backgammon") },
        onCollection = { nav.navigate("collection") }, onBack = { nav.popBackStack() },
    )
}

@Composable
fun DiveHubRoute(vm: AppViewModel, nav: NavHostController) {
    val view = LocalView.current
    val p by vm.progress.collectAsStateWithLifecycle()
    val a = p.arcade
    DiveHubScreen(
        DiveHubState(a.pearls, a.gear, a.fishBook, a.diveBestDepth, a.dives, Cosmetics.equipped(p, Cosmetics.SUIT), p.rewards.coins),
        onDive = { nav.navigate("dive/play") },
        onUpgrade = { id -> if (vm.upgradeGear(id) != null) vm.feedback.play(Cue.UNLOCK, view) },
        onBack = { nav.popBackStack() },
    )
}

@Composable
fun DivePlayRoute(vm: AppViewModel, nav: NavHostController) {
    val s = LocalStrings.current
    val view = LocalView.current
    val fx = LocalFx.current
    val px = LocalDensity.current.density
    val p by vm.progress.collectAsStateWithLifecycle()
    var round by remember { mutableIntStateOf(0) }
    val start = remember(round) { vm.progress.value.arcade }
    val dv = remember(round) { DiveView(DiveWorld(System.nanoTime(), start)) }
    var result by remember(round) { mutableStateOf<Triple<DiveResult, RewardSummary, List<String>>?>(null) }
    var paused by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { paused = true }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { paused = false }
    Box(Modifier.fillMaxSize()) {
        DivePlay(
            dv, suitColor(Cosmetics.equipped(p, Cosmetics.SUIT)), start.fishBook.keys, onCue = { vm.feedback.play(it, view) },
            onDone = { r ->
                val (sum, fresh) = vm.finishDive(r)
                result = Triple(r, sum, fresh)
                vm.feedback.play(if (r.blackout) Cue.WRONG else if (r.fish.isEmpty()) Cue.TAP else Cue.BIG_WIN, view)
                if (!r.blackout && r.fish.isNotEmpty()) fx.confetti(Offset(view.width / 2f, view.height * 0.35f), px = px)
            },
            paused = paused,
        )
        result?.let { (r, sum, fresh) ->
            ResultOverlay(
                title = if (r.blackout) s.diveBlackout else if (r.fish.isEmpty()) s.diveEmpty else s.diveGreat,
                subtitle = (if (r.blackout) s.diveBlackoutBody + "\n" else "") + s.diveSummary(r.pearls, r.maxDepth),
                coins = sum.coins,
                lines = (if (fresh.isNotEmpty()) listOf(s.newSpecies(fresh.joinToString(", ") { s.fishName(it) })) else emptyList()) + s.rewardLines(sum),
                primary = s.diveAgain, onPrimary = { round++ }, secondary = s.backToMenu, onSecondary = { nav.popBackStack() },
                win = !r.blackout && r.fish.isNotEmpty(),
            ) { if (r.fish.isEmpty()) Canvas(Modifier.size(90.dp)) { drawDiver(center, size.minDimension * 0.6f, 1, 0f, 0f, suitColor(Cosmetics.equipped(p, Cosmetics.SUIT))) } else CatchRow(r.fish) }
        }
    }
}

@Composable
fun RunnerSelectRoute(vm: AppViewModel, nav: NavHostController) {
    val p by vm.progress.collectAsStateWithLifecycle()
    val a = p.arcade
    RunnerSelectScreen(
        levels = (0 until RunnerLevels.COUNT).map { i ->
            RunnerLevelView(i, RunnerLevels.level(i).bpm, a.runnerBest[i] ?: 0, a.runnerGems[i] ?: 0, i == 0 || (a.runnerBest[i - 1] ?: 0) >= 100)
        },
        hero = Cosmetics.equipped(p, Cosmetics.HERO), coins = p.rewards.coins,
        onPlay = { nav.navigate("runner/$it") }, onBack = { nav.popBackStack() },
    )
}

@Composable
fun RunnerPlayRoute(vm: AppViewModel, nav: NavHostController, levelIndex: Int) {
    val s = LocalStrings.current
    val view = LocalView.current
    val fx = LocalFx.current
    val px = LocalDensity.current.density
    val p by vm.progress.collectAsStateWithLifecycle()
    val level = remember(levelIndex) { RunnerLevels.level(levelIndex) }
    val rv = remember(levelIndex) { RunnerView(level) }
    var win by remember(levelIndex) { mutableStateOf<Pair<Int, RewardSummary>?>(null) }
    var paused by remember { mutableStateOf(false) }
    DisposableEffect(levelIndex) {
        vm.feedback.startMusic(level.bpm, levelIndex + 1, view)
        onDispose { vm.feedback.stopMusic() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { paused = true; vm.feedback.stopMusic() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { if (paused) { paused = false; if (win == null) vm.feedback.startMusic(level.bpm, levelIndex + 1, view) } }
    Box(Modifier.fillMaxSize()) {
        RunnerPlay(
            rv, Cosmetics.equipped(p, Cosmetics.HERO), onCue = { vm.feedback.play(it, view) },
            onDeath = { pct -> vm.runnerCrash(levelIndex, pct) },
            onWin = { gems ->
                win = gems to vm.runnerWin(levelIndex, gems)
                vm.feedback.stopMusic()
                fx.confetti(Offset(view.width / 2f, view.height * 0.35f), 110, px)
            },
            onRestart = { vm.feedback.music.restart() },
            paused = paused,
        )
        win?.let { (gems, sum) ->
            val hasNext = levelIndex + 1 < RunnerLevels.COUNT
            ResultOverlay(
                title = s.runnerCleared, subtitle = s.runnerLevelName(levelIndex) + "\n" + s.runnerSummary(Integer.bitCount(gems), rv.attempt),
                coins = sum.coins, lines = s.rewardLines(sum),
                primary = if (hasNext) s.nextLevel else s.backToMenu,
                onPrimary = { nav.popBackStack(); if (hasNext) nav.navigate("runner/${levelIndex + 1}") },
                secondary = if (hasNext) s.backToMenu else null, onSecondary = { nav.popBackStack() },
            ) { Canvas(Modifier.size(84.dp)) { drawHero(center, size.minDimension * 0.36f, heroColor(Cosmetics.equipped(p, Cosmetics.HERO)), 20f) } }
        }
    }
}

@Composable
fun BackgammonMenuRoute(vm: AppViewModel, nav: NavHostController) {
    val p by vm.progress.collectAsStateWithLifecycle()
    BackgammonMenuScreen(p.arcade.bgWins, p.arcade.bgGames, Cosmetics.equipped(p, Cosmetics.BOARD), p.rewards.coins,
        onMode = { nav.navigate("backgammon/$it") }, onBack = { nav.popBackStack() })
}

@Composable
fun BackgammonPlayRoute(vm: AppViewModel, nav: NavHostController, mode: String) {
    val s = LocalStrings.current
    val view = LocalView.current
    val fx = LocalFx.current
    val px = LocalDensity.current.density
    val p by vm.progress.collectAsStateWithLifecycle()
    val rnd = remember { Random(System.nanoTime()) }
    val ai = mode != "friend"
    val level = listOf("easy", "medium", "hard").indexOf(mode).coerceAtLeast(0)
    var round by remember { mutableIntStateOf(0) }
    var game by remember(round) { mutableStateOf(BgGame.open(rnd)) }
    var selected by remember(round) { mutableStateOf<Int?>(null) }
    var flight by remember(round) { mutableStateOf<Flight?>(null) }
    var rollTick by remember(round) { mutableIntStateOf(1) }
    var message by remember(round) { mutableStateOf<String?>(null) }
    var thinking by remember(round) { mutableStateOf(false) }
    var result by remember(round) { mutableStateOf<Pair<Int, RewardSummary>?>(null) }
    var sixes by remember(round) { mutableIntStateOf(0) }
    val human = game.winner == null && (!ai || game.turn == 0)

    fun playMove(m: BgMove) {
        val side = game.turn
        val b = game.board
        val fromAbs = if (m.from == BgMove.BAR) BgMove.BAR else b.abs(side, m.from)
        val fromCount = if (m.from == BgMove.BAR) b.bar[side] else b.own(side, m.from)
        val toAbs = if (m.to == BgMove.OFF) BgMove.OFF else b.abs(side, m.to)
        game = game.play(m)
        flight = Flight((flight?.id ?: 0) + 1, side, fromAbs, fromCount, toAbs)
        selected = null
        when {
            m.hit -> { vm.feedback.play(Cue.CRASH, view); fx.shake(0.45f) }
            m.to == BgMove.OFF -> vm.feedback.play(Cue.COIN, view)
            else -> vm.feedback.play(Cue.POP, view)
        }
        game.winner?.let { w ->
            val won = w == 0
            val sum = vm.finishBackgammon(mode, won, game.points)
            result = game.points to sum
            if (won || !ai) { vm.feedback.play(Cue.BIG_WIN, view); fx.confetti(Offset(view.width / 2f, view.height * 0.35f), 110, px) } else vm.feedback.play(Cue.WRONG, view)
        }
    }

    fun roll() {
        val a = rnd.nextInt(1, 7); val b = rnd.nextInt(1, 7)
        if (game.turn == 0 && a == 6 && b == 6 && ++sixes == 2) vm.unlockSecret("boxcars")
        game = game.roll(a, b); rollTick++
        vm.feedback.play(Cue.DICE, view)
    }

    // The computer's turn: roll, think, then play its moves one by one.
    LaunchedEffect(round, game.turn, game.rolled, game.winner) {
        if (!ai || game.turn != 1 || game.winner != null) return@LaunchedEffect
        if (!game.rolled) { thinking = true; delay(650); roll(); return@LaunchedEffect }
        thinking = true
        delay(800)
        val board = game.board; val left = game.left
        val moves = withContext(Dispatchers.Default) { BgAi.choose(board, 1, left, level, rnd) }
        thinking = false
        if (moves.isEmpty()) { message = s.noMoves; delay(1200); message = null }
        for (m in moves) { if (game.winner != null) break; playMove(m); delay(480) }
        if (game.winner == null) { delay(250); game = game.endTurn() }
    }
    // A human roll with nothing to play passes by itself.
    LaunchedEffect(round, game.turn, game.rolled) {
        if (human && game.turnOver && game.undo.isEmpty()) { message = s.noMoves; delay(1400); message = null; if (game.turnOver) game = game.endTurn() }
    }

    val side = game.turn
    val legal = if (human) game.legal else emptyList()
    val sel = selected ?: if (human && game.board.bar[side] > 0 && legal.isNotEmpty()) BgMove.BAR else null
    val names = if (ai) s.computer to s.you else s.player2 to s.player1
    Box(Modifier.fillMaxSize()) {
        BackgammonScreen(
            BackgammonState(
                game, names.first, names.second, Cosmetics.equipped(p, Cosmetics.BOARD), Cosmetics.equipped(p, Cosmetics.DICE),
                selected = sel,
                targets = legal.filter { it.from == sel }.map { if (it.to == BgMove.OFF) BgMove.OFF else game.board.abs(side, it.to) }.toSet(),
                movable = legal.map { it.from }.toSet(),
                flight = flight, rollTick = rollTick,
                canRoll = human && !game.rolled, canDone = human && game.turnOver && game.undo.isNotEmpty(), canUndo = human && game.undo.isNotEmpty(),
                message = message ?: if (human && game.rolled && legal.isNotEmpty() && game.turns < 2) s.yourMove else null,
                thinking = thinking && ai && game.turn == 1,
            ),
            onTap = { tap ->
                if (human && game.rolled) {
                    val toRel = when (tap) { BgMove.OFF -> BgMove.OFF; BgMove.BAR -> null; else -> game.board.abs(side, tap) }
                    val move = if (sel != null && toRel != null) legal.filter { it.from == sel && it.to == toRel }.minByOrNull { it.die } else null
                    if (move != null) playMove(move)
                    else if (tap != BgMove.OFF) {
                        val from = if (tap == BgMove.BAR) BgMove.BAR else game.board.abs(side, tap)
                        selected = if (legal.any { it.from == from } && selected != from) from else null
                        if (selected != null) vm.feedback.play(Cue.TAP, view)
                    }
                }
            },
            onRoll = { if (human && !game.rolled) roll() },
            onDone = { if (human && game.turnOver) { game = game.endTurn(); selected = null } },
            onUndo = { game = game.undoMove(); selected = null; flight = null },
            onBack = { nav.popBackStack() },
        )
        result?.let { (points, sum) ->
            val won = game.winner == 0
            ResultOverlay(
                title = if (!ai) s.bgWinner(if (won) s.player1 else s.player2) else if (won) s.bgWin else s.bgLose,
                subtitle = s.bgPoints(points), coins = sum.coins, lines = s.rewardLines(sum),
                primary = s.playAgainSudoku, onPrimary = { round++ }, secondary = s.backToMenu, onSecondary = { nav.popBackStack() }, win = won || !ai,
            ) { if (won || !ai) HappyAbba() else Canvas(Modifier.size(80.dp)) { drawDie(center, size.minDimension * 0.6f, 1, diceTheme(Cosmetics.equipped(p, Cosmetics.DICE)), tilt = -10f) } }
        }
    }
}

@Composable
fun CollectionRoute(vm: AppViewModel, nav: NavHostController) {
    val s = LocalStrings.current
    val view = LocalView.current
    val fx = LocalFx.current
    val px = LocalDensity.current.density
    val p by vm.progress.collectAsStateWithLifecycle()
    CollectionScreen(
        CollectionState(
            p.rewards.coins,
            Cosmetics.ALL.map { c ->
                val owned = Cosmetics.owned(p, c)
                val secret = c.achievement?.let { id -> Rewards.ACHIEVEMENTS.firstOrNull { it.id == id }?.secret == true } == true
                CosmeticView(c.id, c.slot, c.price, owned, Cosmetics.equipped(p, c.slot) == c.id,
                    lockedBy = if (owned || c.achievement == null) null else if (secret) s.secretUnlock else s.unlockBy(s.achievementName(c.achievement)))
            },
        ),
        onBuy = { id -> if (vm.buyCosmetic(id) != null) { vm.feedback.play(Cue.UNLOCK, view); fx.sparkle(Offset(view.width / 2f, view.height / 2f), 26, px = px) } },
        onEquip = { vm.equipCosmetic(it); vm.feedback.play(Cue.TAP, view) },
        onBack = { nav.popBackStack() },
    )
}
